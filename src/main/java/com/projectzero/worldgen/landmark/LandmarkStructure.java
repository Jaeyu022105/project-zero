package com.projectzero.worldgen.landmark;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.civ.SettlementPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Landmarks (DESIGN-DOCUMENT §15b): one-off builds that stand in the wild, drawn in Python
 * ({@code tools/worldgen/landmarks.py}) and placed chunk by chunk by {@link LandmarkPiece}. The structure JSON picks
 * the template(s) and how fussy the site is:
 *
 * <ul>
 *   <li>{@code templates}: one is picked per site.</li>
 *   <li>{@code base}: {@code median} (default) sits the build on the typical ground; {@code max} lifts it to the
 *   highest ground under it, so piers reach down into dips (an arcade across a valley); {@code low} takes the lower
 *   quarter, so a sunken build cuts into the higher side of a slope instead of standing on a plinth.</li>
 *   <li>{@code max_relief}: the biggest height difference allowed under the footprint.</li>
 *   <li>{@code blend}: how many columns around the footprint ease the ground toward the build (0 to 12).</li>
 *   <li>{@code avoid}: structure sets (random spread) whose starts must not fall near the footprint, such as the
 *   World Trees, whose roots and crown would reach into it.</li>
 *   <li>{@code water_share}: the percentage of the footprint that may be river or pond, for a build that replaces all
 *   of its ground (a pit with a solid rim). The water must lie below the build's ground, so none spills in over the
 *   rim. Default 0: no water at all.</li>
 *   <li>{@code site}: {@code ground} (default) as above; {@code cliff} looks around the chunk for a steep face and hangs
 *   the build on it, its local south in the rock; {@code summit} looks for the highest ground nearby and builds on top,
 *   its local north toward the gentlest slope. {@code min_y} is the lowest ground either will take. {@code water} stands
 *   the build in a lake or the sea, y = 0 on the surface, turned so its local north end is the one nearest land.</li>
 *   <li>{@code hang}: how far over the highest ground in front of a cliff the build hangs (default 6).</li>
 * </ul>
 */
public class LandmarkStructure extends Structure {
    public static final MapCodec<LandmarkStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.STRING.listOf().fieldOf("templates").forGetter(s -> s.templates),
            Codec.STRING.optionalFieldOf("base", "median").forGetter(s -> s.baseMode),
            Codec.INT.optionalFieldOf("max_relief", 6).forGetter(s -> s.maxRelief),
            Codec.INT.optionalFieldOf("blend", 8).forGetter(s -> s.blend),
            Codec.STRING.listOf().optionalFieldOf("avoid", List.of()).forGetter(s -> s.avoid),
            Codec.INT.optionalFieldOf("water_share", 0).forGetter(s -> s.waterShare),
            Codec.STRING.optionalFieldOf("site", "ground").forGetter(s -> s.site),
            Codec.INT.optionalFieldOf("min_y", 0).forGetter(s -> s.minY),
            Codec.INT.optionalFieldOf("hang", 6).forGetter(s -> s.hang)
    ).apply(i, LandmarkStructure::new));

    private final List<String> templates;
    private final String baseMode;
    private final int maxRelief;
    private final int blend;
    private final List<String> avoid;
    private final int waterShare;
    private final String site;
    private final int minY;
    private final int hang;

    public LandmarkStructure(StructureSettings settings, List<String> templates, String baseMode, int maxRelief, int blend,
                             List<String> avoid, int waterShare, String site, int minY, int hang) {
        super(settings);
        this.templates = templates;
        this.baseMode = baseMode;
        this.maxRelief = maxRelief;
        this.blend = Math.max(0, Math.min(LandmarkTemplate.BLEND_MAX, blend));
        this.avoid = avoid;
        this.waterShare = Math.max(0, Math.min(site.equals("water") ? 80 : 50, waterShare));
        this.site = site;
        this.minY = minY;
        this.hang = hang;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (templates.isEmpty()) return Optional.empty();
        String id = templates.get(ctx.random().nextInt(templates.size()));
        LandmarkTemplate t = LandmarkTemplate.get(id);
        if (t == null) return Optional.empty();
        Rotation rot = Rotation.getRandom(ctx.random());
        ChunkPos cp = ctx.chunkPos();
        int cx = cp.getMiddleBlockX(), cz = cp.getMiddleBlockZ();
        int[] o = LandmarkPiece.originFor(cx, cz, t, rot);

        // Never in or beside a town: the spawn town is planned before its chunks exist, so ask the planner too.
        int reach = Math.max(t.width, t.depth) / 2 + blend + 16;
        for (int dx = -reach; dx <= reach; dx += reach) for (int dz = -reach; dz <= reach; dz += reach) {
            if (SettlementPlanner.findCachedPlanCovering(com.projectzero.worldgen.continent.Continent.of(ctx.chunkGenerator()), cx + dx, cz + dz) != null) return Optional.empty();
        }

        // Never where a huge build of another set could start close enough to reach in (a World Tree's roots and crown
        // spread about four chunks; a village over the rim is just as bad). Placement grids and biomes only, so a
        // skipped site is cautious rather than exact.
        if (nearAvoided(ctx, (reach + 64) / 16)) return Optional.empty();
        if (site.equals("cliff")) return onCliff(ctx, id, t, cx, cz);
        if (site.equals("summit")) return onSummit(ctx, id, t, cx, cz);
        if (site.equals("water")) return inWater(ctx, id, t, cx, cz);

        // Sample the ground under the footprint (every 8 blocks).
        List<Integer> heights = new ArrayList<>();
        List<Integer> wet = new ArrayList<>();   // water surfaces met under the footprint
        int sea = ctx.chunkGenerator().getSeaLevel();
        for (int lx = 0; lx < t.width; lx += 8) for (int lz = 0; lz < t.depth; lz += 8) {
            if (!t.inFootprint(lx, lz)) continue;
            int[] w = LandmarkPiece.toWorld(o, rot, lx, lz);
            int top = com.projectzero.worldgen.GroundHeights.top(ctx.chunkGenerator(), w[0], w[1], Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            int floor = com.projectzero.worldgen.GroundHeights.top(ctx.chunkGenerator(), w[0], w[1], Heightmap.Types.OCEAN_FLOOR_WG,
                    ctx.heightAccessor(), ctx.randomState());
            if (top > floor || top < sea) {                          // water or below sea level
                if (waterShare == 0) return Optional.empty();
                wet.add(top);
                continue;
            }
            heights.add(top);
        }
        // a big sunken build may swallow a stretch of river or a pond, as long as it is a small share of the ground
        if (wet.size() * 100 > waterShare * (wet.size() + heights.size())) return Optional.empty();
        if (heights.size() < 3) return Optional.empty();
        int[] hs = heights.stream().mapToInt(Integer::intValue).toArray();
        Arrays.sort(hs);
        if (hs[hs.length - 1] - hs[0] > maxRelief) return Optional.empty();
        int ground = switch (baseMode) {
            case "max" -> hs[hs.length - 1];
            case "min" -> hs[0];
            case "low" -> hs[hs.length / 4];   // a pit: cut into the higher side rather than build up a plinth
            default -> hs[hs.length / 2];
        };
        int baseY = ground + 1;   // template y = 0 is the first block above the ground
        // a sunken build may cut into a slope, but no deeper than this: a taller bank looks like a quarry, not a garden
        if (hs[hs.length - 1] - baseY > t.yMin + t.height + 24) return Optional.empty();
        for (int w : wet) if (w >= baseY - 1) return Optional.empty();   // would spill in
        if (baseY + t.yMin + t.height + 24 >= ctx.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        if (!roomForTowns(ctx, t, cx, cz)) return Optional.empty();
        BlockPos origin = new BlockPos(o[0], baseY, o[1]);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new LandmarkPiece(id, origin, rot, blend, false))));
    }

    /** Half the length of its biggest template, for whoever has to go round it. */
    public int room() {
        int half = 0;
        for (String id : templates) {
            LandmarkTemplate t = LandmarkTemplate.get(id);
            if (t != null) half = Math.max(half, Math.max(t.width, t.depth) / 2 + 8);
        }
        return half;
    }

    /** Footprint width from which a build also asks where towns will settle, not only where one is planned already. */
    private static final int BIG = 60;

    /** Big builds keep clear of every town that will ever settle here. Asked last: finding a town's place is slow the first time. */
    private boolean roomForTowns(GenerationContext ctx, LandmarkTemplate t, int cx, int cz) {
        int half = Math.max(t.width, t.depth) / 2;
        return half * 2 < BIG || com.projectzero.worldgen.civ.TownPrecedence.roomForBuild(cx, cz, half + blend, ctx.seed(),
                ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState());
    }

    /**
     * Open water: nearly all of the footprint is water that is neither a puddle nor deeper than the build's piers reach,
     * and of the turns that fit, the one whose local north end lies nearest the shore is used, so a bridge or a causeway
     * leads somewhere. A shore must be in reach of that end.
     */
    private Optional<GenerationStub> inWater(GenerationContext ctx, String id, LandmarkTemplate t, int cx, int cz) {
        int sea = ctx.chunkGenerator().getSeaLevel();
        Rotation best = null;
        int bestScore = Integer.MAX_VALUE;
        for (Rotation rot : TURNS) {
            int[] o = LandmarkPiece.originFor(cx, cz, t, rot);
            int land = 0, all = 0;
            for (int lz = t.depth - 1; lz >= 0 && land >= 0; lz -= 10) for (int lx = 4; lx < t.width; lx += 10) {
                if (!t.inFootprint(lx, lz)) continue;
                int[] w = LandmarkPiece.toWorld(o, rot, lx, lz);
                int floor = floorAt(ctx, w[0], w[1]);
                all++;
                if (floor < sea - maxRelief || floor > sea + 12) {      // too deep for its piers, or a hill in the way
                    land = -1;
                    break;
                }
                if (floor >= sea) land++;
            }
            if (land < 0 || land * 100 > waterShare * all) continue;
            int shore = -1;
            for (int out = 0; out <= SHORE && shore < 0; out += 8) {
                int[] w = LandmarkPiece.toWorld(o, rot, t.width / 2, -out);
                if (floorAt(ctx, w[0], w[1]) >= sea) shore = out;
            }
            if (shore >= 0 && shore < bestScore) {
                bestScore = shore;
                best = rot;
            }
        }
        if (best == null || !roomForTowns(ctx, t, cx, cz)) return Optional.empty();
        int[] o = LandmarkPiece.originFor(cx, cz, t, best);
        BlockPos origin = new BlockPos(o[0], sea, o[1]);
        Rotation rot = best;
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new LandmarkPiece(id, origin, rot, 0, false))));
    }

    /** Farthest a build in the water may end from the shore; its steps go down to the bottom over about this length. */
    private static final int SHORE = 24;

    private static int floorAt(GenerationContext ctx, int x, int z) {
        return com.projectzero.worldgen.GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                ctx.heightAccessor(), ctx.randomState());
    }

    /** Heights around the chunk's middle, every {@link #GRID} blocks, for the two mountain sites. */
    private static final int GRID = 8, REACH = 7, SIDE = REACH * 2 + 1;

    private static int[][] heightsAround(GenerationContext ctx, int cx, int cz) {
        int[][] h = new int[SIDE][SIDE];
        for (int i = 0; i < SIDE; i++) for (int j = 0; j < SIDE; j++) {
            h[i][j] = com.projectzero.worldgen.GroundHeights.top(ctx.chunkGenerator(), cx + (i - REACH) * GRID, cz + (j - REACH) * GRID,
                    Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        }
        return h;
    }

    /** The local directions of a rotated template: which way its south (into the rock) and its east point. */
    private static final Rotation[] TURNS = Rotation.values();

    /**
     * A steep face as long as the build is wide: the land in front of it must fall far enough for the halls to hang,
     * and the land behind must stand high enough to hold their backs, all along the build.
     */
    private Optional<GenerationStub> onCliff(GenerationContext ctx, String id, LandmarkTemplate t, int cx, int cz) {
        int middle = com.projectzero.worldgen.GroundHeights.top(ctx.chunkGenerator(), cx, cz, Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState());
        if (middle < minY) return Optional.empty();
        int[][] h = heightsAround(ctx, cx, cz);
        int half = (t.width / 2 - 6) / GRID, best = Integer.MIN_VALUE, bestY = 0, bi = 0, bj = 0;
        Rotation turn = Rotation.NONE;
        for (Rotation rot : TURNS) {
            int[] south = LandmarkPiece.rotate(rot, 0, 1), east = LandmarkPiece.rotate(rot, 1, 0);
            for (int i = 0; i < SIDE; i++) for (int j = 0; j < SIDE; j++) {
                // (i, j) is the build's middle; its front lies one step north of it and two, its back one step south and two
                int lowBack = Integer.MAX_VALUE, highFront = Integer.MIN_VALUE, lowFront = Integer.MAX_VALUE;
                boolean fits = true;
                for (int k = -half; k <= half && fits; k++) {
                    int fi = i + east[0] * k - south[0], fj = j + east[1] * k - south[1];
                    int bi2 = i + east[0] * k + south[0] * 2, bj2 = j + east[1] * k + south[1] * 2;
                    if (fi < 0 || fj < 0 || fi >= SIDE || fj >= SIDE || bi2 < 0 || bj2 < 0 || bi2 >= SIDE || bj2 >= SIDE) {
                        fits = false;
                        break;
                    }
                    lowBack = Math.min(lowBack, h[bi2][bj2]);
                    highFront = Math.max(highFront, h[fi][fj]);
                    lowFront = Math.min(lowFront, h[fi][fj]);
                }
                if (!fits || lowBack - highFront < hang + 8 || highFront - lowFront > 34 || lowFront < minY) continue;
                int score = lowBack - highFront - (highFront - lowFront) / 2;
                if (score > best) {
                    best = score;
                    bestY = highFront + hang;
                    bi = i;
                    bj = j;
                    turn = rot;
                }
            }
        }
        if (best == Integer.MIN_VALUE || bestY + t.yMin + t.height + 8 >= ctx.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        int[] o = LandmarkPiece.originFor(cx + (bi - REACH) * GRID, cz + (bj - REACH) * GRID, t, turn);
        BlockPos origin = new BlockPos(o[0], bestY, o[1]);
        Rotation rot = turn;
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new LandmarkPiece(id, origin, rot, 0, true))));
    }

    /** The top of the highest ground nearby, if it is a top: every way out must lead down. */
    private Optional<GenerationStub> onSummit(GenerationContext ctx, String id, LandmarkTemplate t, int cx, int cz) {
        int[][] h = heightsAround(ctx, cx, cz);
        int out = Math.max(1, (Math.max(t.width, t.depth) / 2 + GRID - 1) / GRID);
        int bi = -1, bj = -1;
        for (int i = out; i < SIDE - out; i++) for (int j = out; j < SIDE - out; j++) {
            if (bi < 0 || h[i][j] > h[bi][bj]) {
                bi = i;
                bj = j;
            }
        }
        if (bi < 0 || h[bi][bj] < minY) return Optional.empty();
        int top = h[bi][bj], gentlest = Integer.MIN_VALUE;
        Rotation turn = Rotation.NONE;
        for (Rotation rot : TURNS) {
            int[] north = LandmarkPiece.rotate(rot, 0, -1);
            int edge = h[bi + north[0] * out][bj + north[1] * out];
            if (edge > top - 3) return Optional.empty();       // the mountain goes on climbing that way
            if (edge > gentlest) {
                gentlest = edge;
                turn = rot;
            }
        }
        if (top - gentlest > maxRelief) return Optional.empty();
        // sink into the top a little, so the court is wide ground and not a table on one leg
        int baseY = top - Math.min(10, (top - gentlest) / 2) + 1;
        if (baseY + t.yMin + t.height + 24 >= ctx.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        int[] o = LandmarkPiece.originFor(cx + (bi - REACH) * GRID, cz + (bj - REACH) * GRID, t, turn);
        BlockPos origin = new BlockPos(o[0], baseY, o[1]);
        Rotation rot = turn;
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new LandmarkPiece(id, origin, rot, blend, false))));
    }

    private boolean nearAvoided(GenerationContext ctx, int range) {
        if (avoid.isEmpty()) return false;
        Registry<StructureSet> sets = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        ChunkPos cp = ctx.chunkPos();
        for (String id : avoid) {
            StructureSet set = sets.get(ResourceLocation.parse(id));
            if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement p)) continue;
            int sp = p.spacing();
            for (int gx = Math.floorDiv(cp.x - range, sp); gx <= Math.floorDiv(cp.x + range, sp); gx++) {
                for (int gz = Math.floorDiv(cp.z - range, sp); gz <= Math.floorDiv(cp.z + range, sp); gz++) {
                    ChunkPos s = p.getPotentialStructureChunk(ctx.seed(), gx * sp, gz * sp);
                    if (Math.abs(s.x - cp.x) > range || Math.abs(s.z - cp.z) > range) continue;
                    if (couldStartAt(ctx, set, s)) return true;
                }
            }
        }
        return false;
    }

    /** The other set's start counts only if its biome allows one of its structures there (a World Tree is elderwood only). */
    private static boolean couldStartAt(GenerationContext ctx, StructureSet set, ChunkPos s) {
        int x = s.getMiddleBlockX(), z = s.getMiddleBlockZ();
        int y = com.projectzero.worldgen.GroundHeights.base(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        Holder<Biome> biome = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                QuartPos.fromBlock(z), ctx.randomState().sampler());
        for (StructureSet.StructureSelectionEntry e : set.structures()) {
            if (e.structure().value().biomes().contains(biome)) return true;
        }
        return false;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.LANDMARK.get();
    }
}
