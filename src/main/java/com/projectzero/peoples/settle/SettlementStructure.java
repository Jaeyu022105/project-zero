package com.projectzero.peoples.settle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.GroundHeights;
import com.projectzero.worldgen.WildBuild;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Settlements of the peoples that stand on their own (DESIGN-DOCUMENT.md §48): the elves' small villages in the trees
 * of the Elderwood and the dwarves' holds in the mountains. The elves' city comes with its World Tree
 * ({@link com.projectzero.worldgen.WorldTreeStructure}).
 */
public class SettlementStructure extends WildBuild {
    public static final MapCodec<SettlementStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.STRING.xmap(s -> SettlementPiece.Kind.valueOf(s.toUpperCase(java.util.Locale.ROOT)), k -> k.name().toLowerCase(java.util.Locale.ROOT))
                    .fieldOf("kind").forGetter(s -> s.kind)
    ).apply(i, SettlementStructure::new));

    private final SettlementPiece.Kind kind;

    public SettlementStructure(StructureSettings settings, SettlementPiece.Kind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        BlockPos at = new BlockPos(cp.getMiddleBlockX(), 0, cp.getMiddleBlockZ());
        long seed = ctx.random().nextLong();
        return kind == SettlementPiece.Kind.HAMLET ? hamlet(ctx, at, seed) : hold(ctx, at, seed);
    }

    private static Optional<GenerationStub> hamlet(GenerationContext ctx, BlockPos at, long seed) {
        int base = height(ctx, at.getX(), at.getZ()), high = base, low = base;
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6, r = k % 2 == 0 ? 24 : 32;
            int h = height(ctx, Mth.floor(at.getX() + Math.cos(a) * r), Mth.floor(at.getZ() + Math.sin(a) * r));
            high = Math.max(high, h);
            low = Math.min(low, h);
        }
        if (low <= ctx.chunkGenerator().getSeaLevel() || high - low > 22) return Optional.empty();
        BlockPos b = at.atY(base);
        int deck = Math.max(high + 9, base + 12);
        return Optional.of(new GenerationStub(b, out -> out.addPiece(new SettlementPiece(SettlementPiece.Kind.HAMLET, b, seed, deck, true, Direction.NORTH))));
    }

    /** A place in a mountainside with open land in front of the gate and enough mountain over the halls. */
    private static Optional<GenerationStub> hold(GenerationContext ctx, BlockPos at, long seed) {
        int first = (int) Math.floorMod(seed, 4L), best = Integer.MIN_VALUE;
        BlockPos door = null;
        Direction into = null;
        for (int n = 0; n < 4; n++) {
            Direction in = Direction.from2DDataValue(first + n), right = in.getClockWise();
            for (int shift = -6; shift <= 6; shift += 6) {
                BlockPos d = at.relative(in, shift);
                int y = height(ctx, d.getX(), d.getZ()) + 1;
                if (y < 75 || y - DwarvenHold.DROP - 6 < ctx.heightAccessor().getMinBuildHeight() + 10) continue;
                int front = height(ctx, d.relative(in, -DwarvenHold.TERRACE)), behind = height(ctx, d.relative(in, 9));
                if (front > y + 5 || front < y - 18 || behind < y + 5) continue;
                boolean covered = true;
                for (int u = 20; u <= DwarvenHold.LENGTH - 4 && covered; u += 17) for (int v = -1; v <= 1 && covered; v++) {
                    if (u < 50 && v != 0) continue;
                    covered = height(ctx, d.relative(in, u).relative(right, v * (DwarvenHold.SIDE - 4))) >= y + (v == 0 ? 0 : -8);
                }
                if (!covered || behind - front < best) continue;
                best = behind - front;
                door = d.atY(y);
                into = in;
            }
        }
        if (door == null) return Optional.empty();
        BlockPos b = door;
        Direction in = into;
        return Optional.of(new GenerationStub(b, out -> out.addPiece(new SettlementPiece(SettlementPiece.Kind.HOLD, b, seed, 0, false, in))));
    }

    /** The city that belongs to a living World Tree: how high its decks hang and whether the land leaves room for the ring. */
    public static SettlementPiece city(GenerationContext ctx, BlockPos base, long seed) {
        int near = base.getY(), far = base.getY(), deepest = base.getY();
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI / 12;
            near = Math.max(near, height(ctx, base, a, 32));
            far = Math.max(far, Math.max(height(ctx, base, a, 64), height(ctx, base, a, 88)));
            deepest = Math.min(deepest, height(ctx, base, a, 64));
        }
        int lowest = base.getY() + ElvenCity.LOWEST, highest = base.getY() + ElvenCity.HIGHEST;
        boolean ring = far + 8 <= highest && highest - deepest < 76;
        int deck = Mth.clamp(Math.max(near + 6, ring ? far + 8 : 0), lowest, highest);
        return new SettlementPiece(SettlementPiece.Kind.CITY, base, seed, deck, ring, Direction.NORTH);
    }

    private static int height(GenerationContext ctx, BlockPos c, double a, double r) {
        return height(ctx, Mth.floor(c.getX() + Math.cos(a) * r), Mth.floor(c.getZ() + Math.sin(a) * r));
    }

    private static int height(GenerationContext ctx, BlockPos p) { return height(ctx, p.getX(), p.getZ()); }

    private static int height(GenerationContext ctx, int x, int z) {
        return GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public int halfWidth() { return kind == SettlementPiece.Kind.HAMLET ? ElvenHamlet.REACH : 120; }

    @Override
    public StructureType<?> type() { return ModStructures.SETTLEMENT.get(); }
}
