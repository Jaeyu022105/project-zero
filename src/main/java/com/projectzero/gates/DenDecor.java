package com.projectzero.gates;

import com.projectzero.den.Den;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.block.PalisadeBlock;
import com.projectzero.den.block.SilkCocoonBlock;
import com.projectzero.gates.GateDungeonArena.Cave;
import com.projectzero.gates.GateDungeonArena.Grid;
import com.projectzero.gates.GateDungeonArena.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Furnishes the caves of the den gates (DESIGN-DOCUMENT §9d) in place of the older worlds' ruins. Everything stays
 * off the middle of a room, so the fights keep their floor, and only fills cells the carver left as air.
 */
public final class DenDecor {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** The heir's egg: half-width and half-height of its amber shell, and how far from the boss cavern's wall it stands. */
    private static final int EGG_R = 3, EGG_H = 4, EGG_FROM_WALL = 8;

    private final ServerLevel level;
    private final Grid g;
    private final RandomSource random;
    private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

    private DenDecor(ServerLevel level, Grid g, RandomSource random) {
        this.level = level;
        this.g = g;
        this.random = random;
    }

    /** One fighting or side cave. */
    static void chamber(ServerLevel level, Grid g, Cave c, Den den, RandomSource random) {
        DenDecor d = new DenDecor(level, g, random);
        switch (den) {
            case AMBER_NEST -> d.nestRoom(c);
            case PALE_HOLLOW -> d.silkRoom(c);
            case SERPENT_MIRE -> d.mireRoom(c);
            case WARHOLD -> d.orcRoom(c);
        }
    }

    /** The ruler's cavern: a ring of tall things near the wall and whatever they rule from. */
    static void bossRoom(ServerLevel level, Grid g, Cave c, Den den, GateRank rank, RandomSource random) {
        DenDecor d = new DenDecor(level, g, random);
        switch (den) {
            case AMBER_NEST -> d.queenRoom(c, rank);
            case PALE_HOLLOW -> d.weaverRoom(c);
            case SERPENT_MIRE -> d.serpentRoom(c);
            case WARHOLD -> d.throneRoom(c);
        }
    }

    // ---------------------------------------------------------------- Amber Nest

    private void nestRoom(Cave c) {
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) column(spot(c, 0.45, 0.8), earth(), amber(), 1.5);
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) eggs(spot(c, 0.55, 0.85), 5 + random.nextInt(5));
        for (int i = 0; i < 2; i++) wallPatch(c, DenBlocks.BROOD_COMB.get().defaultBlockState(), 3 + random.nextInt(2));
        if (c.kind() == Kind.SIDE) larder(spot(c, 0.2, 0.6));
    }

    private void queenRoom(Cave c, GateRank rank) {
        boolean heir = hasHeir(rank);
        for (int k = 0; k < 10; k++) {
            if (heir && k == 0) continue;                                 // the egg stands here
            BlockPos at = ring(c, k * 36, c.rx() - 5);
            if (k != 2 && k != 3) column(at, earth(), amber(), 1.7);        // the exit dais lies between these two
        }
        for (int k = 0; k < 9; k++) eggs(ring(c, k * 40 + 18, c.rx() - 4 - random.nextInt(3)), 6 + random.nextInt(4));
        for (int k = 0; k < 8; k++) wallPatch(c, DenBlocks.BROOD_COMB.get().defaultBlockState(), 4 + random.nextInt(2));
        if (heir) heirEgg(c);
    }

    static boolean hasHeir(GateRank rank) { return rank.ordinal() >= GateRank.A.ordinal(); }

    /** A few egg clutches on spilled resin, taller towards the middle. */
    private void eggs(@Nullable BlockPos at, int count) {
        if (at == null) return;
        BlockState egg = DenBlocks.BROOD_EGG.get().defaultBlockState(), resin = DenBlocks.NEST_RESIN.get().defaultBlockState();
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.BROOD_COMB.get().defaultBlockState());
        if (g.solid(at.getX(), at.getY() - 1, at.getZ())) put(at.getX(), at.getY() + 1, at.getZ(), egg);
        for (int i = 0; i < count; i++) floorPut(at.getX() + random.nextInt(5) - 2, at.getZ() + random.nextInt(5) - 2, at.getY(), egg);
        for (int i = 0; i < count * 2; i++) floorPut(at.getX() + random.nextInt(7) - 3, at.getZ() + random.nextInt(7) - 3, at.getY(), resin);
    }

    /** What the workers dragged home. */
    private void larder(@Nullable BlockPos at) {
        if (at == null) return;
        BlockState[] heap = {Blocks.BONE_BLOCK.defaultBlockState(), Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.PUMPKIN.defaultBlockState(),
                Blocks.HAY_BLOCK.defaultBlockState(), Blocks.BONE_BLOCK.defaultBlockState()};
        for (int i = 0; i < 9; i++) floorPut(at.getX() + random.nextInt(4) - 2, at.getZ() + random.nextInt(4) - 2, at.getY(), heap[random.nextInt(heap.length)]);
    }

    private static BlockPos eggBase(int x, int floor, int z, int rx) { return new BlockPos(x + rx - EGG_FROM_WALL, floor + 1, z); }

    private static boolean inEgg(int dx, int dy, int dz) {
        double y = (dy - EGG_H + 0.5) / (EGG_H + 0.4);
        return (dx * dx + dz * dz) / ((EGG_R + 0.3) * (EGG_R + 0.3)) + y * y < 1;
    }

    /** The heir, still asleep: a dark shape behind amber glass. */
    private void heirEgg(Cave c) {
        BlockPos b = eggBase(c.x(), c.floor(), c.z(), c.rx());
        for (int dx = -EGG_R; dx <= EGG_R; dx++) for (int dz = -EGG_R; dz <= EGG_R; dz++) for (int dy = 0; dy < EGG_H * 2; dy++) {
            if (!inEgg(dx, dy, dz)) continue;
            boolean skin = !(inEgg(dx + 1, dy, dz) && inEgg(dx - 1, dy, dz) && inEgg(dx, dy, dz + 1) && inEgg(dx, dy, dz - 1)
                    && inEgg(dx, dy + 1, dz) && inEgg(dx, dy - 1, dz));
            BlockState s;
            if (skin) s = dy < 2 || dx == 0 && dz != 0 && dy > 5 ? DenBlocks.NEST_AMBER.get().defaultBlockState() : Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
            else if (dx == 0 && dz == 0 && dy >= 2 && dy <= 5) s = Blocks.DEEPSLATE_TILE_WALL.defaultBlockState();
            else if (dx == 0 && Math.abs(dz) == 1 && dy == 4) s = Blocks.DEEPSLATE_TILE_WALL.defaultBlockState();
            else s = Blocks.AIR.defaultBlockState();
            level.setBlock(p.set(b.getX() + dx, b.getY() + dy, b.getZ() + dz), s, FLAGS);
            g.set(b.getX() + dx, b.getY() + dy, b.getZ() + dz, (byte) 0);
        }
        for (int i = 0; i < 26; i++) floorPut(b.getX() + random.nextInt(11) - 5, b.getZ() + random.nextInt(11) - 5, b.getY(), DenBlocks.NEST_RESIN.get().defaultBlockState());
    }

    /** Shatters the heir's egg in gate {@code slot}. Returns where he stands, or null when that gate has no egg. */
    public static @Nullable BlockPos breakHeirEgg(ServerLevel level, int slot) {
        DungeonSavedData.DungeonRecord record = DungeonSavedData.get(level).record(slot);
        if (record == null) return null;
        GateDungeonArena.BossCaveInfo c = GateDungeonArena.bossCaveInfo(slot, record.size, record.sea);
        BlockPos b = eggBase(c.x(), c.floor(), c.z(), c.rx());
        boolean found = false;
        for (int dx = -EGG_R; dx <= EGG_R; dx++) for (int dz = -EGG_R; dz <= EGG_R; dz++) for (int dy = 0; dy < EGG_H * 2; dy++) {
            BlockPos at = b.offset(dx, dy, dz);
            if (!inEgg(dx, dy, dz)) continue;
            BlockState s = level.getBlockState(at);
            if (s.is(DenBlocks.NEST_AMBER.get()) || s.is(Blocks.ORANGE_STAINED_GLASS) || s.is(Blocks.DEEPSLATE_TILE_WALL)) {
                found = true;
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        if (!found) return null;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, DenBlocks.NEST_AMBER.get().defaultBlockState()),
                b.getX() + 0.5, b.getY() + EGG_H, b.getZ() + 0.5, 220, EGG_R * 0.7, EGG_H * 0.6, EGG_R * 0.7, 0.25);
        level.playSound(null, b, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        return b;
    }

    // ---------------------------------------------------------------- Pale Hollow

    private void silkRoom(Cave c) {
        BlockState bale = DenBlocks.SILK_BALE.get().defaultBlockState(), glow = DenBlocks.GLOW_SILK.get().defaultBlockState();
        for (int i = 0, n = 1 + random.nextInt(2); i < n; i++) column(spot(c, 0.5, 0.8), new BlockState[]{bale}, new BlockState[]{glow}, 1.0);
        for (int i = 0, n = 3 + random.nextInt(4); i < n; i++) hanging(spot(c, 0.1, 0.85));
        for (int i = 0, n = 3 + random.nextInt(3); i < n; i++) strand(c, 0.45);
        for (int i = 0, n = 2 + random.nextInt(3); i < n; i++) {
            BlockPos at = spot(c, 0.6, 0.9);
            if (at != null) for (int k = 0; k < 4; k++) floorPut(at.getX() + random.nextInt(4) - 2, at.getZ() + random.nextInt(4) - 2, at.getY(), cocoon(false));
        }
        for (int i = 0; i < 2; i++) wallPatch(c, bale, 2 + random.nextInt(2));
    }

    private void weaverRoom(Cave c) {
        BlockState bale = DenBlocks.SILK_BALE.get().defaultBlockState(), glow = DenBlocks.GLOW_SILK.get().defaultBlockState();
        for (int k = 0; k < 10; k++) if (k != 2 && k != 3) column(ring(c, k * 36, c.rx() - 5), new BlockState[]{bale}, new BlockState[]{glow}, 1.4);
        // Her web under the roof: spokes from the crown to the walls, tied together by rings.
        int top = c.floor() + Math.max(9, (int) (c.h() * 0.62));
        BlockState web = Blocks.COBWEB.defaultBlockState();
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6;
            for (int r = 1; r < c.rx() + 3; r++) put(c.x() + (int) Math.round(Math.cos(a) * r), top - r / 7, c.z() + (int) Math.round(Math.sin(a) * r), web);
        }
        for (int r = 5; r < c.rx(); r += 5) for (int k = 0; k < r * 8; k++) {
            double a = k * Math.PI * 2 / (r * 8), sag = 0.92 + 0.08 * Math.abs(Math.cos(a * 6));
            put(c.x() + (int) Math.round(Math.cos(a) * r * sag), top - r / 7, c.z() + (int) Math.round(Math.sin(a) * r * sag), web);
        }
        for (int k = 0; k < 7; k++) put(c.x() + k % 3 - 1, top + 1 + k / 3 % 2, c.z() + k / 3 - 1, glow);
        for (int i = 0; i < 14; i++) {
            BlockPos at = ring(c, random.nextInt(360), 5 + random.nextInt(Math.max(1, c.rx() - 8)));
            if (at == null) continue;
            int y = top - (int) (Math.hypot(at.getX() - c.x(), at.getZ() - c.z())) / 7 - 1;
            int drop = 1 + random.nextInt(3);
            for (int k = 0; k < drop; k++) put(at.getX(), y - k, at.getZ(), DenBlocks.SILK_DRAPE.get().defaultBlockState());
            if (random.nextBoolean()) put(at.getX(), y - drop, at.getZ(), cocoon(true));
        }
        for (int i = 0; i < 10; i++) hanging(ring(c, random.nextInt(360), c.rx() - 3 - random.nextInt(4)));
        for (int i = 0; i < 6; i++) wallPatch(c, bale, 3 + random.nextInt(2));
    }

    private BlockState cocoon(boolean hanging) {
        return DenBlocks.SILK_COCOON.get().defaultBlockState().setValue(SilkCocoonBlock.HANGING, hanging);
    }

    /** Threads from the roof, sometimes with a parcel at the end, never low enough to bump into. */
    private void hanging(@Nullable BlockPos at) {
        if (at == null) return;
        int roof = roof(at);
        int len = Math.min(2 + random.nextInt(4), roof - at.getY() - 4);
        if (len < 1) return;
        BlockState drape = DenBlocks.SILK_DRAPE.get().defaultBlockState();
        for (int i = 0; i < len; i++) put(at.getX(), roof - 1 - i, at.getZ(), drape);
        if (random.nextInt(3) > 0) put(at.getX(), roof - 1 - len, at.getZ(), cocoon(true));
        for (Direction d : Direction.Plane.HORIZONTAL) if (random.nextBoolean()) {
            int x = at.getX() + d.getStepX(), z = at.getZ() + d.getStepZ();
            int y = roof(new BlockPos(x, at.getY(), z));
            for (int i = 0; i < 1 + random.nextInt(2); i++) put(x, y - 1 - i, z, drape);
        }
    }

    /** A sagging rope of web from one side of the room to the other, above head height. */
    private void strand(Cave c, double spread) {
        double a = random.nextDouble() * Math.PI * 2, b = a + Math.PI * (1 - spread + random.nextDouble() * spread * 2);
        int h = c.floor() + 5 + random.nextInt(Math.max(1, c.h() - 6));
        double ax = c.x() + Math.cos(a) * c.rx(), az = c.z() + Math.sin(a) * c.rz(), bx = c.x() + Math.cos(b) * c.rx(), bz = c.z() + Math.sin(b) * c.rz();
        int n = (int) (Math.hypot(ax - bx, az - bz) * 1.5);
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n;
            int x = (int) Math.round(ax + (bx - ax) * f), z = (int) Math.round(az + (bz - az) * f);
            int y = Math.max(c.floor() + 4, h - (int) Math.round(Math.sin(f * Math.PI) * 2));
            put(x, y, z, Blocks.COBWEB.defaultBlockState());
            if (random.nextInt(6) == 0 && y > c.floor() + 5) put(x, y - 1, z, DenBlocks.SILK_DRAPE.get().defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- Serpent Mire

    private void mireRoom(Cave c) {
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) pool(spot(c, 0.25, 0.7), 2 + random.nextInt(3));
        for (int i = 0, n = 2 + random.nextInt(3); i < n; i++) serpentPillar(spot(c, 0.5, 0.85), 4 + random.nextInt(Math.max(1, c.h() - 4)), random.nextBoolean());
        coils(spot(c, 0.35, 0.65), 2 + random.nextInt(2));
        BlockPos at = spot(c, 0.6, 0.85);
        if (at != null) idol(at, c);
    }

    private void serpentRoom(Cave c) {
        for (int k = 0; k < 10; k++) if (k != 2 && k != 3) serpentPillar(ring(c, k * 36, c.rx() - 5), c.h(), true);
        for (int k = 0; k < 5; k++) pool(ring(c, k * 72 + 54, c.rx() - 9), 3);
        for (int k = 0; k < 4; k++) coils(ring(c, k * 90 + 54, c.rx() - 4), 3);
        // Two idols watch the way out.
        for (int dx = -6; dx <= 7; dx += 13) {
            BlockPos at = new BlockPos(c.x() + dx, c.floor() + 1, c.z() + c.rz() - 8);
            idol(at, c);
        }
    }

    /** A knee-deep pool let into the floor, only where rock holds it on every side. */
    private void pool(@Nullable BlockPos at, int r) {
        if (at == null) return;
        int y = at.getY() - 1;
        for (int x = at.getX() - r; x <= at.getX() + r; x++) for (int z = at.getZ() - r; z <= at.getZ() + r; z++) {
            if (Math.hypot(x - at.getX(), z - at.getZ()) > r - 0.2 + random.nextDouble() * 0.7) continue;
            if (!g.solid(x, y, z) || !g.air(x, y + 1, z) || !g.solid(x, y - 1, z)) continue;
            boolean held = true;
            for (Direction d : Direction.Plane.HORIZONTAL) held &= g.solid(x + d.getStepX(), y, z + d.getStepZ());
            if (!held) continue;
            level.setBlock(p.set(x, y, z), Blocks.WATER.defaultBlockState(), FLAGS);
            level.setBlock(p.set(x, y - 1, z), (random.nextInt(4) == 0 ? DenBlocks.MIRE_LAMP.get() : Blocks.MUD).defaultBlockState(), FLAGS);
            level.setBlock(p.set(x, y + 1, z), (random.nextInt(5) == 0 ? Blocks.LILY_PAD : Blocks.AIR).defaultBlockState(), FLAGS);
        }
    }

    /** A stone pillar with a carved band and a lamp in its crown. */
    private void serpentPillar(@Nullable BlockPos at, int h, boolean whole) {
        if (at == null) return;
        BlockState stone = DenBlocks.COIL_STONE.get().defaultBlockState(), carved = DenBlocks.COIL_CARVING.get().defaultBlockState(),
                lamp = DenBlocks.MIRE_LAMP.get().defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) floorPut(at.getX() + d.getStepX(), at.getZ() + d.getStepZ(), at.getY(), stone);
        for (int i = 0; i < h && g.air(at.getX(), at.getY() + i, at.getZ()); i++) {
            put(at.getX(), at.getY() + i, at.getZ(), i % 5 == 2 ? carved : i % 9 == 5 && whole ? lamp : stone);
        }
        // The snake winding up the shaft: eight cells to a turn, one cell up every second step.
        int turn = random.nextInt(8);
        for (int i = 0; whole && i < h * 2 - 4; i++) {
            double a = (i + turn) * Math.PI / 4;
            put(at.getX() + (int) Math.round(Math.cos(a)), at.getY() + 1 + i / 2, at.getZ() + (int) Math.round(Math.sin(a)), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        }
    }

    /** Loops of a stone snake breaking out of the floor and diving back in. */
    private void coils(@Nullable BlockPos at, int loops) {
        if (at == null) return;
        double a = random.nextDouble() * Math.PI, dx = Math.cos(a), dz = Math.sin(a);
        for (int k = 0; k < loops; k++) {
            int r = 3 - k % 2;
            double off = k * 5.5 - (loops - 1) * 2.75;
            for (int i = 0; i <= 14; i++) {
                double t = Math.PI * i / 14, along = off + Math.cos(t) * r;
                int x = at.getX() + (int) Math.round(dx * along), z = at.getZ() + (int) Math.round(dz * along);
                int y = at.getY() + (int) Math.round(Math.sin(t) * r) - 1;
                put(x, y, z, (i % 4 == 0 ? DenBlocks.COIL_CARVING : DenBlocks.COIL_STONE).get().defaultBlockState());
                put(x, y + 1, z, DenBlocks.COIL_STONE.get().defaultBlockState());
            }
        }
    }

    private void idol(BlockPos at, Cave c) {
        Direction in = Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ());
        BlockState stone = DenBlocks.COIL_STONE.get().defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) floorPut(at.getX() + dx, at.getZ() + dz, at.getY(),
                dx == 0 && dz == 0 ? DenBlocks.COIL_CARVING.get().defaultBlockState() : stone);
        put(at.getX(), at.getY() + 1, at.getZ(), DenBlocks.SERPENT_IDOL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, in));
        Direction side = in.getClockWise();
        for (int s = -1; s <= 1; s += 2) put(at.getX() + side.getStepX() * s, at.getY() + 1, at.getZ() + side.getStepZ() * s, DenBlocks.MIRE_LAMP.get().defaultBlockState());
    }

    // ---------------------------------------------------------------- Orc Warhold

    private void orcRoom(Cave c) {
        for (int i = 0, n = 1 + random.nextInt(2); i < n; i++) tent(spot(c, 0.5, 0.75));
        for (int i = 0, n = 1 + random.nextInt(2); i < n; i++) stakes(spot(c, 0.4, 0.75), c, 5 + random.nextInt(4), 2 + random.nextInt(2));
        BlockPos fire = spot(c, 0.2, 0.5);
        if (fire != null) put(fire.getX(), fire.getY(), fire.getZ(), DenBlocks.WAR_BRAZIER.get().defaultBlockState());
        for (int i = 0; i < 2; i++) bones(spot(c, 0.5, 0.9));
        if (random.nextBoolean()) drum(spot(c, 0.5, 0.85));
        banners(c, 4);
    }

    private void throneRoom(Cave c) {
        for (int k = 0; k < 8; k++) {
            BlockPos at = ring(c, k * 45 + 22, c.rx() - 6);
            if (at == null || Math.abs(at.getX() - c.x()) < 6 && at.getZ() > c.z()) continue;
            put(at.getX(), at.getY(), at.getZ(), DenBlocks.HIDE_WALL.get().defaultBlockState());
            put(at.getX(), at.getY() + 1, at.getZ(), DenBlocks.WAR_BRAZIER.get().defaultBlockState());
        }
        for (int k = 0; k < 9; k++) {
            BlockPos at = ring(c, k * 40, c.rx() - 3);
            if (at == null || Math.abs(at.getX() - c.x()) < 7 && at.getZ() > c.z()) continue;
            stakes(at, c, 7, 3 + random.nextInt(2));
        }
        banners(c, 14);
        for (int k = 0; k < 4; k++) { drum(ring(c, 150 + k * 20, c.rx() - 5)); bones(ring(c, random.nextInt(360), c.rx() - 4)); }
        throne(c);
    }

    /** The Highcaller's seat on a stepped platform against the wall away from the way out. */
    private void throne(Cave c) {
        int x0 = c.x() - c.rx() + 4, y0 = c.floor() + 1, z0 = c.z();
        BlockState hide = DenBlocks.HIDE_WALL.get().defaultBlockState(), dark = Blocks.DARK_OAK_PLANKS.defaultBlockState(), bone = Blocks.BONE_BLOCK.defaultBlockState();
        for (int step = 0; step < 2; step++) for (int dx = -2; dx <= 3 - step; dx++) for (int dz = -4 + step; dz <= 4 - step; dz++) over(x0 + dx, y0 + step, z0 + dz, dark);
        int y = y0 + 2;
        for (int dz = -1; dz <= 1; dz++) for (int dy = 0; dy < 5 - Math.abs(dz); dy++) over(x0 - 1, y + dy, z0 + dz, dz == 0 || dy == 0 ? hide : bone);
        over(x0, y, z0, hide);
        for (int s = -1; s <= 1; s += 2) { over(x0, y, z0 + s, bone); over(x0, y + 1, z0 + s, Blocks.SKELETON_SKULL.defaultBlockState()); }
        for (int s = -1; s <= 1; s += 2) for (int dy = 0; dy < 6; dy++) over(x0 - 1, y + dy, z0 + s * 3, palisade(dy == 5));
    }

    /** An A-frame of hides over poles, open at both ends. */
    private void tent(@Nullable BlockPos at) {
        if (at == null) return;
        boolean alongX = random.nextBoolean();
        BlockState hide = DenBlocks.HIDE_WALL.get().defaultBlockState();
        for (int l = -3; l <= 3; l++) for (int s = -3; s <= 3; s++) {
            int x = at.getX() + (alongX ? l : s), z = at.getZ() + (alongX ? s : l), h = 3 - Math.abs(s);
            for (int dy = 0; dy < 4; dy++) {
                boolean pole = Math.abs(l) == 3 && s == 0;
                if (pole) put(x, at.getY() + dy, z, palisade(dy == 3));
                else if (Math.abs(l) < 3 && (dy == h || dy == h - 1 && h > 0 && Math.abs(s) > 1)) put(x, at.getY() + dy, z, hide);
            }
        }
        put(at.getX(), at.getY(), at.getZ(), Blocks.BROWN_CARPET.defaultBlockState());
        put(at.getX() + (alongX ? 1 : 0), at.getY(), at.getZ() + (alongX ? 0 : 1), Blocks.BARREL.defaultBlockState());
    }

    /** A run of sharpened stakes with its broad side to the middle of the room and a gap to walk through. */
    private void stakes(@Nullable BlockPos at, Cave c, int len, int h) {
        if (at == null) return;
        double a = Math.atan2(at.getZ() - c.z(), at.getX() - c.x()) + Math.PI / 2;
        int gap = 1 + random.nextInt(Math.max(1, len - 2));
        for (int i = 0; i < len; i++) {
            if (i == gap || i == gap + 1) continue;
            int x = at.getX() + (int) Math.round(Math.cos(a) * (i - len / 2.0)), z = at.getZ() + (int) Math.round(Math.sin(a) * (i - len / 2.0));
            int y = GateDungeonArena.floorAt(g, x, z, at.getY());
            if (y == Integer.MIN_VALUE) continue;
            int top = h - random.nextInt(2);
            for (int dy = 0; dy < top; dy++) put(x, y + dy, z, palisade(dy == top - 1));
        }
    }

    private void bones(@Nullable BlockPos at) {
        if (at == null) return;
        for (int i = 0; i < 6; i++) floorPut(at.getX() + random.nextInt(4) - 2, at.getZ() + random.nextInt(4) - 2, at.getY(),
                (random.nextInt(3) == 0 ? Blocks.SKELETON_SKULL : Blocks.BONE_BLOCK).defaultBlockState());
    }

    private void drum(@Nullable BlockPos at) {
        if (at != null) put(at.getX(), at.getY(), at.getZ(), DenBlocks.WAR_DRUM.get().defaultBlockState());
    }

    private void banners(Cave c, int count) {
        for (int tries = 0; tries < count * 12 && count > 0; tries++) {
            double a = random.nextDouble() * Math.PI * 2;
            int y = c.floor() + 4 + random.nextInt(4);
            for (double r = c.rx() * 0.5; r < c.rx() * 1.3; r += 0.5) {
                int x = c.x() + (int) Math.round(Math.cos(a) * r), z = c.z() + (int) Math.round(Math.sin(a) * r);
                Direction out = Direction.getNearest(Math.cos(a), 0, Math.sin(a));
                if (!g.air(x, y, z) || !g.air(x, y - 1, z) || !g.solid(x + out.getStepX(), y, z + out.getStepZ())) continue;
                put(x, y, z, DenBlocks.WAR_BANNER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out.getOpposite()));
                count--;
                break;
            }
        }
    }

    private static BlockState palisade(boolean tip) {
        return DenBlocks.PALISADE.get().defaultBlockState().setValue(PalisadeBlock.TIP, tip);
    }

    // ---------------------------------------------------------------- shared shapes

    private static BlockState[] earth() {
        return new BlockState[]{DenBlocks.CHEWED_EARTH.get().defaultBlockState(), DenBlocks.CHEWED_EARTH.get().defaultBlockState(), DenBlocks.BROOD_COMB.get().defaultBlockState()};
    }

    private static BlockState[] amber() { return new BlockState[]{DenBlocks.NEST_AMBER.get().defaultBlockState()}; }

    /** Floor to roof, thin in the middle and flaring at both ends, with veins of {@code vein}. */
    private void column(@Nullable BlockPos at, BlockState[] body, BlockState[] vein, double flare) {
        if (at == null) return;
        int y0 = at.getY(), y1 = roof(at) - 1;
        if (y1 - y0 < 3) return;
        int turn = random.nextInt(8);
        for (int y = y0 - 1; y <= y1 + 1; y++) {
            double f = Math.abs((y - y0) / (double) (y1 - y0) * 2 - 1);
            double r = 0.75 + flare * f * f * f;
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                boolean lit = Math.floorMod(dx * 2 + dz * 3 + y + turn, 8) == 0;
                put(at.getX() + dx, y, at.getZ() + dz, lit ? vein[0] : body[random.nextInt(body.length)]);
            }
        }
    }

    /** Swaps the visible skin of a stretch of wall for {@code s}. */
    private void wallPatch(Cave c, BlockState s, int r) {
        double a = random.nextDouble() * Math.PI * 2;
        int y = c.floor() + 2 + random.nextInt(Math.max(1, c.h() / 2));
        for (double d = c.rx() * 0.6; d < c.rx() * 1.4; d += 0.5) {
            int x = c.x() + (int) Math.round(Math.cos(a) * d), z = c.z() + (int) Math.round(Math.sin(a) * d);
            if (!g.solid(x, y, z)) continue;
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dy * dy + dz * dz > r * r - random.nextInt(r + 1)) continue;
                if (g.get(x + dx, y + dy, z + dz) == 2 && !g.air(x + dx, y + dy + 1, z + dz)) level.setBlock(p.set(x + dx, y + dy, z + dz), s, FLAGS);
            }
            return;
        }
    }

    /** A floor cell between two fractions of the cave's radius, or null after a few tries. */
    private @Nullable BlockPos spot(Cave c, double from, double to) {
        for (int i = 0; i < 12; i++) {
            BlockPos at = ring(c, random.nextInt(360), (int) Math.round(c.rx() * (from + random.nextDouble() * (to - from))));
            if (at != null) return at;
        }
        return null;
    }

    private @Nullable BlockPos ring(Cave c, double degrees, int r) {
        double a = Math.toRadians(degrees);
        int x = c.x() + (int) Math.round(Math.cos(a) * r), z = c.z() + (int) Math.round(Math.sin(a) * r);
        int y = GateDungeonArena.floorAt(g, x, z, c.floor() + 1);
        return y == Integer.MIN_VALUE ? null : new BlockPos(x, y, z);
    }

    /** First cell above {@code at} that is not air. */
    private int roof(BlockPos at) {
        int y = at.getY();
        while (y < at.getY() + 64 && g.air(at.getX(), y, at.getZ())) y++;
        return y;
    }

    private void put(int x, int y, int z, BlockState s) {
        if (!g.air(x, y, z)) return;
        level.setBlock(p.set(x, y, z), s, FLAGS);
        g.set(x, y, z, (byte) 0);
    }

    /** Like {@link #put}, also over something already placed there, but never into rock. */
    private void over(int x, int y, int z, BlockState s) {
        if (g.solid(x, y, z)) return;
        level.setBlock(p.set(x, y, z), s, FLAGS);
        g.set(x, y, z, (byte) 0);
    }

    private void floorPut(int x, int z, int nearY, BlockState s) {
        int y = GateDungeonArena.floorAt(g, x, z, nearY);
        if (y != Integer.MIN_VALUE) put(x, y, z, s);
    }
}
