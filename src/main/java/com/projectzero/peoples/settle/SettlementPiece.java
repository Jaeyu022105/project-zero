package com.projectzero.peoples.settle;

import com.projectzero.awakening.CrystalFormation;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jetbrains.annotations.Nullable;

/** A settlement of the elves or the dwarves in the world: remembers what it is and draws the part each chunk asks for. */
public class SettlementPiece extends StructurePiece {
    public enum Kind { CITY, HAMLET, HOLD }

    private final Kind kind;
    private final BlockPos base;
    private final long seed;
    /** Height of the decks (elves). */
    private final int deck;
    private final boolean ring;
    private final Direction in;
    private volatile @Nullable Blueprint blueprint;
    private @Nullable BlockPos stone;

    public SettlementPiece(Kind kind, BlockPos base, long seed, int deck, boolean ring, Direction in) {
        super(ModStructures.SETTLEMENT_PIECE.get(), 1, box(kind, base, deck, in));
        this.kind = kind;
        this.base = base;
        this.seed = seed;
        this.deck = deck;
        this.ring = ring;
        this.in = in;
    }

    public SettlementPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.SETTLEMENT_PIECE.get(), tag);
        kind = Kind.valueOf(tag.getString("kind"));
        base = BlockPos.of(tag.getLong("base"));
        seed = tag.getLong("seed");
        deck = tag.getInt("deck");
        ring = tag.getBoolean("ring");
        in = Direction.from2DDataValue(tag.getInt("in"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("kind", kind.name());
        tag.putLong("base", base.asLong());
        tag.putLong("seed", seed);
        tag.putInt("deck", deck);
        tag.putBoolean("ring", ring);
        tag.putInt("in", in.get2DDataValue());
    }

    private static BoundingBox box(Kind kind, BlockPos b, int deck, Direction in) {
        return switch (kind) {
            case CITY -> new BoundingBox(b.getX() - 105, b.getY() - 60, b.getZ() - 105, b.getX() + 105, deck + 60, b.getZ() + 105);
            case HAMLET -> new BoundingBox(b.getX() - ElvenHamlet.REACH, b.getY() - 50, b.getZ() - ElvenHamlet.REACH, b.getX() + ElvenHamlet.REACH, deck + 24, b.getZ() + ElvenHamlet.REACH);
            case HOLD -> {
                BlockPos f = b.relative(in, -DwarvenHold.TERRACE - 24).relative(in.getClockWise(), -DwarvenHold.SIDE);
                BlockPos g = b.relative(in, DwarvenHold.LENGTH).relative(in.getClockWise(), DwarvenHold.SIDE);
                yield BoundingBox.fromCorners(f.atY(b.getY() - 80), g.atY(b.getY() + 28));
            }
        };
    }

    private Blueprint blueprint() {
        Blueprint b = blueprint;
        if (b != null) return b;
        synchronized (this) {
            if (blueprint != null) return blueprint;
            String town = kind.name().toLowerCase(java.util.Locale.ROOT) + "_" + base.getX() + "_" + base.getZ();
            switch (kind) {
                case CITY -> {
                    ElvenCity c = new ElvenCity(base, seed, deck, ring, town);
                    stone = c.stone();
                    b = c.blueprint();
                }
                case HAMLET -> b = new ElvenHamlet(base, seed, deck, town).blueprint();
                case HOLD -> b = new DwarvenHold(base, in, seed, town).blueprint();
            }
            return blueprint = b;
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        BoundingBox part = new BoundingBox(Math.max(box.minX(), boundingBox.minX()), Math.max(level.getMinBuildHeight(), boundingBox.minY()), Math.max(box.minZ(), boundingBox.minZ()),
                Math.min(box.maxX(), boundingBox.maxX()), Math.min(level.getMaxBuildHeight() - 1, boundingBox.maxY()), Math.min(box.maxZ(), boundingBox.maxZ()));
        blueprint().place(level, part);
        // the crystal of the Awakening Stone is drawn whole by the chunk it stands in; it stays inside the chunks around
        if (stone != null && box.isInside(stone.getX(), box.minY(), stone.getZ())) {
            int y = Blueprint.groundTop(level, stone.getX(), stone.getZ(), new BlockPos.MutableBlockPos());
            if (y > level.getMinBuildHeight()) CrystalFormation.place(level, stone.atY(y + 1), CrystalFormation.Size.LARGE, RandomSource.create(seed));
        }
    }
}
