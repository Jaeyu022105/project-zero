package com.projectzero.reach.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a building into one chunk while that chunk is made. A building is drawn whole for every chunk it touches; everything
 * outside the chunk falls away, and the shapes only walk the part that lies inside. Local coordinates: the origin is the
 * building's own, turned in quarter turns, y counted from its floor.
 */
public final class Pen {
    /** The block at a local place, or null to leave what is there. */
    @FunctionalInterface
    public interface Paint { @Nullable BlockState at(int x, int y, int z); }

    private final ChunkAccess chunk;
    private final int cx0, cz0, minY, maxY;
    private int ox, oy, oz, turn;

    Pen(ChunkAccess chunk) {
        this.chunk = chunk;
        this.cx0 = chunk.getPos().getMinBlockX();
        this.cz0 = chunk.getPos().getMinBlockZ();
        this.minY = chunk.getMinBuildHeight();
        this.maxY = chunk.getMaxBuildHeight() - 1;
    }

    /** Moves the origin; {@code turn} quarter turns clockwise seen from above. */
    public Pen at(int x, int y, int z, int turn) {
        ox = x;
        oy = y;
        oz = z;
        this.turn = turn & 3;
        return this;
    }

    // ------------------------------------------------------------------ world access

    void raw(int x, int y, int z, BlockState s) {
        if (y < minY || y > maxY) return;
        LevelChunkSection sec = chunk.getSection(chunk.getSectionIndex(y));
        sec.setBlockState(x & 15, y & 15, z & 15, s, false);
        if (s.hasBlockEntity()) {
            CompoundTag t = new CompoundTag();
            t.putString("id", "DUMMY");
            t.putInt("x", x);
            t.putInt("y", y);
            t.putInt("z", z);
            chunk.setBlockEntityNbt(t);
        }
    }

    BlockState get(int x, int y, int z) {
        if (y < minY || y > maxY) return Blocks.AIR.defaultBlockState();
        return chunk.getSection(chunk.getSectionIndex(y)).getBlockState(x & 15, y & 15, z & 15);
    }

    private int wx(int x, int z) { return ox + switch (turn) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; }; }
    private int wz(int x, int z) { return oz + switch (turn) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; }; }

    private boolean inside(int wx, int wz) { return wx >= cx0 && wx < cx0 + 16 && wz >= cz0 && wz < cz0 + 16; }

    private static final Rotation[] TURNS = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    // ------------------------------------------------------------------ single blocks

    public void set(int x, int y, int z, BlockState s) {
        int wx = wx(x, z), wz = wz(x, z);
        if (inside(wx, wz)) raw(wx, oy + y, wz, turn == 0 ? s : s.rotate(TURNS[turn]));
    }

    /** A chest or barrel that fills itself from a loot table when it is opened. */
    public void loot(int x, int y, int z, BlockState s, String table) {
        int wx = wx(x, z), wz = wz(x, z);
        if (!inside(wx, wz)) return;
        raw(wx, oy + y, wz, s.rotate(TURNS[turn]));
        CompoundTag t = new CompoundTag();
        t.putString("id", String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(s.is(Blocks.BARREL)
                ? net.minecraft.world.level.block.entity.BlockEntityType.BARREL : net.minecraft.world.level.block.entity.BlockEntityType.CHEST)));
        t.putInt("x", wx);
        t.putInt("y", oy + y);
        t.putInt("z", wz);
        t.putString("LootTable", "projectzero:" + table);
        t.putLong("LootTableSeed", BlockPos.asLong(wx, oy + y, wz) * 31 + 7);
        chunk.setBlockEntityNbt(t);
    }

    // ------------------------------------------------------------------ shapes

    /** Every place of a box that lies in this chunk. */
    public void paint(int x0, int y0, int z0, int x1, int y1, int z1, Paint p) {
        int ax = wx(x0, z0), az = wz(x0, z0), bx = wx(x1, z1), bz = wz(x1, z1);
        int wx0 = Math.max(cx0, Math.min(ax, bx)), wx1 = Math.min(cx0 + 15, Math.max(ax, bx));
        int wz0 = Math.max(cz0, Math.min(az, bz)), wz1 = Math.min(cz0 + 15, Math.max(az, bz));
        y0 = Math.max(y0, minY - oy);
        y1 = Math.min(y1, maxY - oy);
        for (int wx = wx0; wx <= wx1; wx++) for (int wz = wz0; wz <= wz1; wz++) {
            int dx = wx - ox, dz = wz - oz;
            int x = switch (turn) { case 1 -> dz; case 2 -> -dx; case 3 -> -dz; default -> dx; };
            int z = switch (turn) { case 1 -> -dx; case 2 -> -dz; case 3 -> dx; default -> dz; };
            for (int y = y0; y <= y1; y++) {
                BlockState s = p.at(x, y, z);
                if (s != null) raw(wx, oy + y, wz, turn == 0 ? s : s.rotate(TURNS[turn]));
            }
        }
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) { paint(x0, y0, z0, x1, y1, z1, (x, y, z) -> s); }

    public void air(int x0, int y0, int z0, int x1, int y1, int z1) { box(x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState()); }

    /** A box's outer walls only, open above and below. */
    public void walls(int x0, int y0, int z0, int x1, int y1, int z1, Paint p) {
        paint(x0, y0, z0, x1, y1, z1, (x, y, z) -> x == x0 || x == x1 || z == z0 || z == z1 ? p.at(x, y, z) : null);
    }

    /** A round drum; {@code hollow} blocks of wall, 0 for solid. */
    public void drum(double cx, double cz, double r, int y0, int y1, double hollow, Paint p) {
        int n = (int) Math.ceil(r);
        paint((int) cx - n, y0, (int) cz - n, (int) cx + n, y1, (int) cz + n, (x, y, z) -> {
            double d = Math.hypot(x - cx, z - cz);
            return d <= r + 0.35 && (hollow <= 0 || d > r + 0.35 - hollow) ? p.at(x, y, z) : null;
        });
    }

    /** Half a ball sitting on y0; {@code hollow} as for the drum, {@code tall} stretches it upward. */
    public void dome(double cx, double cz, double r, int y0, double tall, double hollow, Paint p) {
        int n = (int) Math.ceil(r);
        paint((int) cx - n, y0, (int) cz - n, (int) cx + n, y0 + (int) Math.ceil(r * tall), (int) cz + n, (x, y, z) -> {
            double v = (y - y0) / tall, d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz) + v * v);
            return d <= r + 0.3 && (hollow <= 0 || d > r + 0.3 - hollow) ? p.at(x, y, z) : null;
        });
    }

    /** A cone or spire on y0. */
    public void cone(double cx, double cz, double r, int y0, int high, Paint p) {
        int n = (int) Math.ceil(r);
        paint((int) cx - n, y0, (int) cz - n, (int) cx + n, y0 + high, (int) cz + n, (x, y, z) ->
                Math.hypot(x - cx, z - cz) <= r * (1 - (double) (y - y0) / high) + 0.35 ? p.at(x, y, z) : null);
    }

    /** A standing ring (a wheel seen from the front along {@code z}): middle at (cx, cy), thickness in radius and depth. */
    public void wheel(double cx, double cy, int z0, int z1, double r, double thick, Paint p) {
        int n = (int) Math.ceil(r + thick);
        paint((int) cx - n, (int) cy - n, z0, (int) cx + n, (int) cy + n, z1, (x, y, z) ->
                Math.abs(Math.hypot(x - cx, y - cy) - r) <= thick ? p.at(x, y, z) : null);
    }

    /** A column with a base and a capital. */
    public void column(int x, int z, int y0, int y1, BlockState shaft, BlockState ends) {
        for (int y = y0; y <= y1; y++) set(x, y, z, y == y0 || y == y1 ? ends : shaft);
    }

    /** A thick round column, three wide, its foot and head one wider. */
    public void greatColumn(int x, int z, int y0, int y1, Paint shaft, Paint ends) {
        drum(x, z, 1.9, y0, y1, 0, shaft);
        drum(x, z, 2.9, y0, y0 + 1, 0, ends);
        drum(x, z, 2.9, y1 - 1, y1, 0, ends);
    }

    // ------------------------------------------------------------------ states

    public static BlockState stair(BlockState base, Direction up, boolean upsideDown) {
        return base.setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(BlockState base, boolean top) { return base.setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }

    public static BlockState hanging(BlockState lantern) { return lantern.setValue(LanternBlock.HANGING, true); }

    public static BlockState along(BlockState pillar, Direction.Axis axis) { return pillar.setValue(RotatedPillarBlock.AXIS, axis); }
}
