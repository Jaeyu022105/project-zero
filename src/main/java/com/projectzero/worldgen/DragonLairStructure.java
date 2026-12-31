package com.projectzero.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

/**
 * Where the four ancient dragons lie, one on each continent (DESIGN-DOCUMENT §23f). All four are the same open ring of
 * level ground; {@link Kind} says what it is made of and how rough the land around it may be.
 * {@link DragonLairPiece} builds it. {@code /locate structure projectzero:ashkarron_caldera}.
 */
public class DragonLairStructure extends WildBuild {
    /** How far the land may rise or fall from the arena, close by and at the rim, and how deep the arena is sunk. */
    public enum Kind implements StringRepresentable {
        CALDERA("ashkarron", 10, 18, 6),
        DROWNED_CROWN("merrowgast", 9, 14, 2),
        STORM_SHELF("caelthrax", 24, 36, 1),
        LONG_WHITE("isvarth", 22, 34, 5);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        final String lord;
        final int near, far, sunk;

        Kind(String lord, int near, int far, int sunk) {
            this.lord = lord;
            this.near = near;
            this.far = far;
            this.sunk = sunk;
        }

        @Override public String getSerializedName() { return lord; }
    }

    public static final MapCodec<DragonLairStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i), Kind.CODEC.fieldOf("dragon").forGetter(s -> s.kind)).apply(i, DragonLairStructure::new));

    /** At least one way in has to be a walk, not a climb. */
    private static final int WALKABLE = 18;

    private final Kind kind;

    public DragonLairStructure(StructureSettings settings, Kind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        BlockPos middle = new BlockPos(cp.getMiddleBlockX(), 0, cp.getMiddleBlockZ());
        int sea = ctx.chunkGenerator().getSeaLevel(), surface = height(ctx, middle, 0, 0);
        if (surface < sea) return Optional.empty();
        int[] near = new int[9];
        near[8] = surface;
        for (int i = 0; i < 8; i++) near[i] = height(ctx, middle, i * Math.PI / 4, 28);
        int[] sorted = near.clone();
        Arrays.sort(sorted);
        int level = sorted[4];
        if (sorted[8] - level > kind.near || level - sorted[0] > kind.near) return Optional.empty();
        int floor = Math.max(level - kind.sunk, sea);
        double angle = 0;
        int flattest = Integer.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int off = Math.abs(height(ctx, middle, a, DragonLairPiece.RIM) - floor);
            if (off > kind.far) return Optional.empty();
            if (off < flattest) {
                flattest = off;
                angle = a;
            }
        }
        if (flattest > WALKABLE) return Optional.empty();
        double way = angle;
        return Optional.of(new GenerationStub(middle.atY(surface), b -> b.addPiece(new DragonLairPiece(kind, middle.atY(floor), way))));
    }

    private static int height(GenerationContext ctx, BlockPos middle, double angle, double r) {
        return GroundHeights.top(ctx.chunkGenerator(), Mth.floor(middle.getX() + Math.cos(angle) * r), Mth.floor(middle.getZ() + Math.sin(angle) * r),
                Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public int halfWidth() { return DragonLairPiece.RIM + 6; }

    @Override
    public StructureType<?> type() { return ModStructures.DRAGON_LAIR.get(); }
}
