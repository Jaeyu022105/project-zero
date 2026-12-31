package com.projectzero.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * The World Trees: rare colossal trees, far too big for a feature, so they are structures drawn chunk by
 * chunk ({@link WorldTreePiece}, shape in {@link WorldTreeShape}). The living one grows in the Elderwood
 * ({@code /locate structure projectzero:world_tree}); a petrified dead one stands in the Mana Wastes
 * ({@code /locate structure projectzero:dead_world_tree}), with Nithrak's Root Hollow under it ({@link RootHollowPiece}).
 */
public class WorldTreeStructure extends WildBuild {
    public static final MapCodec<WorldTreeStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.BOOL.optionalFieldOf("dead", false).forGetter(s -> s.dead)
    ).apply(i, WorldTreeStructure::new));

    /** True for the petrified dead tree (Mana Wastes), false for the living one (Elderwood). */
    private final boolean dead;

    public WorldTreeStructure(StructureSettings settings, boolean dead) {
        super(settings);
        this.dead = dead;
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX(), z = cp.getMiddleBlockZ();
        int y = GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (y <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty();
        if (y > WorldTreeShape.MAX_TOP - 160) return Optional.empty();   // no room under the sky for the crown
        BlockPos base = new BlockPos(x, y, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(base, builder -> {
            builder.addPiece(new WorldTreePiece(base, seed, dead));
            if (dead) hollow(ctx, base, seed).ifPresent(builder::addPiece);
            else builder.addPiece(com.projectzero.peoples.settle.SettlementStructure.city(ctx, base, seed));
        }));
    }

    /** The Root Hollow, if some side of the tree has ground its burrow can be dug down through. */
    private static Optional<RootHollowPiece> hollow(GenerationContext ctx, BlockPos base, long seed) {
        // deep enough for a solid roof under the lowest ground above it; the wastes are steep
        int lowest = base.getY();
        for (int i = 0; i < 12; i++) {
            lowest = Math.min(lowest, height(ctx, base, i * Math.PI / 6, RootHollowPiece.FLOOR_RADIUS));
            lowest = Math.min(lowest, height(ctx, base, i * Math.PI / 6, RootHollowPiece.FLOOR_RADIUS * 0.5) + 14);
        }
        int bottom = Math.min(base.getY() - RootHollowPiece.DEPTH, lowest - RootHollowPiece.ROOF_AT_WALL);
        if (bottom - 8 <= ctx.heightAccessor().getMinBuildHeight()) return Optional.empty();
        int first = (int) Math.floorMod(seed, 24L);
        for (int n = 0; n < 48; n++) {
            double angle = ((first + n) % 24) * Math.PI / 12;
            int dir = n < 24 ? 1 : -1;
            int mouth = height(ctx, base, angle, RootHollowPiece.BURROW_RADIUS);
            double length = RootHollowPiece.burrowLength(mouth - bottom);
            if (mouth <= ctx.chunkGenerator().getSeaLevel() + 1 || length > RootHollowPiece.BURROW_LONGEST) continue;
            boolean covered = true;
            for (double along = 30; along <= length && covered; along += 14) {
                double floor = Mth.lerp(along / length, mouth, bottom);
                covered = height(ctx, base, angle + dir * along / RootHollowPiece.BURROW_RADIUS, RootHollowPiece.BURROW_RADIUS) > floor + 10;
            }
            if (covered) return Optional.of(new RootHollowPiece(base.atY(bottom), mouth, angle, dir));
        }
        return Optional.empty();
    }

    private static int height(GenerationContext ctx, BlockPos base, double angle, double r) {
        return GroundHeights.top(ctx.chunkGenerator(), Mth.floor(base.getX() + Math.cos(angle) * r), Mth.floor(base.getZ() + Math.sin(angle) * r),
                Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
    }

    /** True for the living tree, where the elves have their city. */
    public boolean settled() { return !dead; }

    @Override
    public int halfWidth() { return WorldTreeShape.REACH; }

    @Override
    public StructureType<?> type() {
        return ModStructures.WORLD_TREE.get();
    }
}
