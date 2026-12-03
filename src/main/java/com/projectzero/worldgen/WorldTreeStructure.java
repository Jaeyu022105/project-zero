package com.projectzero.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * The World Trees: rare colossal trees, far too big for a feature, so they are structures drawn chunk by
 * chunk ({@link WorldTreePiece}, shape in {@link WorldTreeShape}). The living one grows in the Elderwood
 * ({@code /locate structure projectzero:world_tree}); a petrified dead one stands in the Mana Wastes
 * ({@code /locate structure projectzero:dead_world_tree}).
 */
public class WorldTreeStructure extends Structure {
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
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX(), z = cp.getMiddleBlockZ();
        int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (y <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty();
        if (y > WorldTreeShape.MAX_TOP - 160) return Optional.empty();   // no room under the sky for the crown
        BlockPos base = new BlockPos(x, y, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(base, builder -> builder.addPiece(new WorldTreePiece(base, seed, dead))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.WORLD_TREE.get();
    }
}
