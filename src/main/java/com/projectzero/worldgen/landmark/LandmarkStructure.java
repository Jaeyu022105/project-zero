package com.projectzero.worldgen.landmark;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.civ.SettlementPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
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
 *   highest ground under it, so piers reach down into dips (an arcade across a valley).</li>
 *   <li>{@code max_relief}: the biggest height difference allowed under the footprint.</li>
 *   <li>{@code blend}: how many columns around the footprint ease the ground toward the build (0 to 12).</li>
 * </ul>
 */
public class LandmarkStructure extends Structure {
    public static final MapCodec<LandmarkStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.STRING.listOf().fieldOf("templates").forGetter(s -> s.templates),
            Codec.STRING.optionalFieldOf("base", "median").forGetter(s -> s.baseMode),
            Codec.INT.optionalFieldOf("max_relief", 6).forGetter(s -> s.maxRelief),
            Codec.INT.optionalFieldOf("blend", 8).forGetter(s -> s.blend)
    ).apply(i, LandmarkStructure::new));

    private final List<String> templates;
    private final String baseMode;
    private final int maxRelief;
    private final int blend;

    public LandmarkStructure(StructureSettings settings, List<String> templates, String baseMode, int maxRelief, int blend) {
        super(settings);
        this.templates = templates;
        this.baseMode = baseMode;
        this.maxRelief = maxRelief;
        this.blend = Math.max(0, Math.min(LandmarkTemplate.BLEND_MAX, blend));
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

        // Sample the ground under the footprint (every 8 blocks).
        List<Integer> heights = new ArrayList<>();
        int sea = ctx.chunkGenerator().getSeaLevel();
        for (int lx = 0; lx < t.width; lx += 8) for (int lz = 0; lz < t.depth; lz += 8) {
            if (!t.inFootprint(lx, lz)) continue;
            int[] w = LandmarkPiece.toWorld(o, rot, lx, lz);
            int top = ctx.chunkGenerator().getFirstOccupiedHeight(w[0], w[1], Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            int floor = ctx.chunkGenerator().getFirstOccupiedHeight(w[0], w[1], Heightmap.Types.OCEAN_FLOOR_WG,
                    ctx.heightAccessor(), ctx.randomState());
            if (top > floor || top < sea) return Optional.empty();   // water or below sea level: not here
            heights.add(top);
        }
        if (heights.size() < 3) return Optional.empty();
        int[] hs = heights.stream().mapToInt(Integer::intValue).toArray();
        Arrays.sort(hs);
        if (hs[hs.length - 1] - hs[0] > maxRelief) return Optional.empty();
        int ground = switch (baseMode) {
            case "max" -> hs[hs.length - 1];
            case "min" -> hs[0];
            default -> hs[hs.length / 2];
        };
        int baseY = ground + 1;   // template y = 0 is the first block above the ground
        if (baseY + t.yMin + t.height + 24 >= ctx.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        BlockPos origin = new BlockPos(o[0], baseY, o[1]);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new LandmarkPiece(id, origin, rot, blend))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.LANDMARK.get();
    }
}
