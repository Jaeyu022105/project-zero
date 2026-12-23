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
            Codec.INT.optionalFieldOf("water_share", 0).forGetter(s -> s.waterShare)
    ).apply(i, LandmarkStructure::new));

    private final List<String> templates;
    private final String baseMode;
    private final int maxRelief;
    private final int blend;
    private final List<String> avoid;
    private final int waterShare;

    public LandmarkStructure(StructureSettings settings, List<String> templates, String baseMode, int maxRelief, int blend,
                             List<String> avoid, int waterShare) {
        super(settings);
        this.templates = templates;
        this.baseMode = baseMode;
        this.maxRelief = maxRelief;
        this.blend = Math.max(0, Math.min(LandmarkTemplate.BLEND_MAX, blend));
        this.avoid = avoid;
        this.waterShare = Math.max(0, Math.min(50, waterShare));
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
        BlockPos origin = new BlockPos(o[0], baseY, o[1]);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new LandmarkPiece(id, origin, rot, blend))));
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
