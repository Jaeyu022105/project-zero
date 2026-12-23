package com.projectzero.gates;

import com.projectzero.den.Den;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenRules;
import com.projectzero.den.block.GhostRailBlock;
import com.projectzero.den.block.PalisadeBlock;
import com.projectzero.den.block.SilkCocoonBlock;
import com.projectzero.den.block.TemperAnvilBlock;
import com.projectzero.gates.GateDungeonArena.Cave;
import com.projectzero.gates.GateDungeonArena.Grid;
import com.projectzero.gates.GateDungeonArena.Kind;
import com.projectzero.gates.GateDungeonArena.Layout;
import com.projectzero.gates.GateDungeonArena.Tunnel;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Furnishes the caves of the den gates (DESIGN-DOCUMENT §9d to §9h) in place of the older worlds' ruins. Everything stays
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
            case DRAFTED_HALLS -> d.draftRoom(c);
            case RELIC_TOMB -> d.tombRoom(c);
            case LAST_PLAYHOUSE -> d.theatre(c);
            case SWALLOWED_DEEP -> d.stomach(c);
            case LOST_LINE -> d.stationRoom(c);
            case COLD_FOUNDRY -> d.forgeRoom(c);
            case LEDGER_COURT -> d.courtRoom(c);
            case WATCHING_STAGE -> d.stageRoom(c);
            case HOARFROST_HOLD -> d.hoarRoom(c);
            case VACANT_THRONE -> d.vigilRoom(c);
            case PYREHOLD -> d.pyreRoom(c);
        }
    }

    /** The ways between the rooms of the newer dens: trap corridors, urn-lined halls, carpets, a ribbed throat and so on. */
    static void passages(ServerLevel level, Grid g, Layout layout, Den den, RandomSource random) {
        if (den.ordinal() < Den.DRAFTED_HALLS.ordinal()) return;
        DenDecor d = new DenDecor(level, g, random);
        for (Tunnel t : layout.tunnels()) {
            List<Step> way = d.walk(layout, t);
            switch (den) {
                case DRAFTED_HALLS -> d.trapWay(way, t.w(), t.a().kind() == Kind.ENTRANCE);
                case RELIC_TOMB -> d.urnWay(way, t.w());
                case LAST_PLAYHOUSE -> d.carpetWay(way, t.w());
                case LOST_LINE -> d.guideWay(way);
                case COLD_FOUNDRY -> d.ventWay(way, t.w(), t.a().kind() == Kind.ENTRANCE);
                case LEDGER_COURT -> d.lilyWay(way, t.w());
                case WATCHING_STAGE -> d.starWay(way, t.w());
                case HOARFROST_HOLD -> d.frostWay(way, t.w());
                case VACANT_THRONE -> d.vigilWay(way, t.w());
                case PYREHOLD -> d.pyreStair(way, t.w());
                default -> d.ribWay(way, t.w() + 2);
            }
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
            case DRAFTED_HALLS -> d.draftHall(c);
            case RELIC_TOMB -> d.kingsHall(c);
            case LAST_PLAYHOUSE -> d.grandStage(c);
            case SWALLOWED_DEEP -> d.heartRoom(c);
            case LOST_LINE -> d.terminus(c);
            case COLD_FOUNDRY -> d.greatForge(c);
            case LEDGER_COURT -> d.tenthCourt(c);
            case WATCHING_STAGE -> d.finale(c);
            case HOARFROST_HOLD -> d.winterHall(c);
            case VACANT_THRONE -> d.emptyThrone(c);
            case PYREHOLD -> d.pyreCourt(c);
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

    // ---------------------------------------------------------------- the ways between rooms (§9e)

    /** One pace along a passage: where, and which way it runs. */
    private record Step(double x, double z, double dx, double dz, int floor) {}

    /** The middle line of a tunnel from one room's edge to the other's. */
    private List<Step> walk(Layout layout, Tunnel t) {
        List<Step> out = new ArrayList<>();
        double[] xs = {t.a().x(), t.bendX(), t.b().x()}, zs = {t.a().z(), t.bendZ(), t.b().z()};
        for (int leg = 0; leg < 2; leg++) {
            double dx = xs[leg + 1] - xs[leg], dz = zs[leg + 1] - zs[leg], len = Math.max(1, Math.hypot(dx, dz));
            for (int i = 0; i < len; i++) {
                double x = xs[leg] + dx / len * i, z = zs[leg] + dz / len * i;
                boolean inside = false;
                for (Cave c : layout.caves()) inside |= Math.hypot(x - c.x(), z - c.z()) < c.reach() * 1.12 + 1;
                boolean stair = Math.abs(t.a().floor() - t.b().floor()) == DenRules.STOREY_RISE;
                int y = GateDungeonArena.floorAt(g, (int) Math.round(x), (int) Math.round(z), stair ? Math.min(t.a().floor(), t.b().floor()) + 1 : (t.a().floor() + t.b().floor()) / 2 + 1);
                if (!inside && y != Integer.MIN_VALUE) out.add(new Step(x, z, dx / len, dz / len, y));
            }
        }
        return out;
    }

    /** Swaps a floor cell for {@code s}, {@code side} blocks to the right of a step. */
    private void tileBeside(Step at, double side, BlockState s) {
        tile((int) Math.round(at.x - at.dz * side), (int) Math.round(at.z + at.dx * side), at.floor, s);
    }

    private void trapWay(List<Step> way, int w, boolean first) {
        BlockState chalk = DenBlocks.CHALK_TILE.get().defaultBlockState(), spike = DenBlocks.SPIKE_TRAP.get().defaultBlockState();
        for (Step s : way) tileBeside(s, 0, chalk);
        if (first || way.size() < 12) return;                       // the first corridor only shows the line
        int at = way.size() / 3;
        for (int i = at; i < at + 4 && i < way.size(); i++) for (double side = -w + 1.5; side <= w - 1.5; side += 0.5) tileBeside(way.get(i), side, spike);
        Step trip = way.get(Math.min(way.size() - 1, way.size() * 2 / 3));
        for (double side = -w + 1; side <= w - 1; side += 2) tileBeside(trip, side, DenBlocks.TRIP_TILE.get().defaultBlockState());
        for (int k = -1; k <= 1; k++) for (int s = -1; s <= 1; s += 2) {
            dart(trip.x + trip.dx * k * 2, trip.floor + 1, trip.z + trip.dz * k * 2, -trip.dz * s, trip.dx * s, w + 3);
        }
    }

    private void urnWay(List<Step> way, int w) {
        for (int i = 0; i < way.size(); i++) {
            Step s = way.get(i);
            tileBeside(s, 0, (i % 6 == 0 ? DenBlocks.VOTIVE_LAMP : DenBlocks.BURIAL_STONE).get().defaultBlockState());
            if (i % 3 != 1) continue;
            for (int k = -1; k <= 1; k += 2) if (random.nextInt(3) > 0) {
                floorPut((int) Math.round(s.x - s.dz * k * (w - 1)), (int) Math.round(s.z + s.dx * k * (w - 1)), s.floor, DenBlocks.BURIAL_URN.get().defaultBlockState());
            }
        }
    }

    private void carpetWay(List<Step> way, int w) {
        for (int i = 0; i < way.size(); i++) {
            Step s = way.get(i);
            for (double side = -1; side <= 1; side += 0.5) floorPut((int) Math.round(s.x - s.dz * side), (int) Math.round(s.z + s.dx * side), s.floor, Blocks.RED_CARPET.defaultBlockState());
            if (i % 7 != 3) continue;
            for (int k = -1; k <= 1; k += 2) floorPut((int) Math.round(s.x - s.dz * k * (w - 1)), (int) Math.round(s.z + s.dx * k * (w - 1)), s.floor,
                    DenBlocks.FOOTLIGHT.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(-s.dz * k, 0, s.dx * k)));
        }
    }

    private void guideWay(List<Step> way) {
        for (Step s : way) tileBeside(s, 0, com.projectzero.registry.ModTransit.TACTILE_GUIDE.get().defaultBlockState());
    }

    /** Iron plates down the middle, and once a row of vents from wall to wall. */
    private void ventWay(List<Step> way, int w, boolean first) {
        for (Step s : way) for (double side = -1; side <= 1; side += 0.5) tileBeside(s, side, DenBlocks.CAST_PLATE.get().defaultBlockState());
        if (first || way.size() < 12) return;
        for (int i = way.size() / 2; i < way.size() / 2 + 2; i++) for (double side = -w + 1.5; side <= w - 1.5; side += 0.5) tileBeside(way.get(i), side, DenBlocks.STEAM_VENT.get().defaultBlockState());
    }

    private void lilyWay(List<Step> way, int w) {
        for (int i = 0; i < way.size(); i++) {
            Step s = way.get(i);
            if (i % 8 == 4) for (int k = -1; k <= 1; k += 2) tileBeside(s, k * (w - 1.5), DenBlocks.HANJI_LANTERN.get().defaultBlockState());
            for (int k = -1; k <= 1; k += 2) if (random.nextInt(4) > 0) {
                floorPut((int) Math.round(s.x - s.dz * k * (w - 1)), (int) Math.round(s.z + s.dx * k * (w - 1)), s.floor, DenBlocks.SPIDER_LILY.get().defaultBlockState());
            }
        }
    }

    private void starWay(List<Step> way, int w) {
        for (int i = 0; i < way.size(); i++) {
            Step s = way.get(i);
            for (double side = -1; side <= 1; side += 0.5) tileBeside(s, side, (i % 7 == 3 && side == 0 ? DenBlocks.STAR_LAMP : DenBlocks.VERSE_MARBLE).get().defaultBlockState());
            if (random.nextInt(4) == 0) floorPut((int) Math.round(s.x - s.dz * (w - 1)), (int) Math.round(s.z + s.dx * (w - 1)), s.floor, DenBlocks.STAR_CLUSTER.get().defaultBlockState());
        }
    }

    /** Hoops of bone that hold the throat open. */
    private void ribWay(List<Step> way, int r) {
        for (int i = 2; i < way.size(); i += 6) {
            Step s = way.get(i);
            for (int k = 0; k <= 36; k++) {
                double a = Math.PI * k / 36;
                rib(s.x - s.dz * Math.cos(a) * r, s.floor + Math.sin(a) * (r + 2) - 0.5, s.z + s.dx * Math.cos(a) * r);
            }
        }
    }

    /** One cell of a rib, pushed out to the wall: it lines the flesh and never hangs in the way. */
    private void rib(double x, double y, double z) {
        int bx = (int) Math.round(x), by = (int) Math.round(y), bz = (int) Math.round(z);
        BlockState bone = DenBlocks.RIB_BONE.get().defaultBlockState();
        if (g.get(bx, by, bz) == 2) level.setBlock(p.set(bx, by, bz), bone, FLAGS);
        else if (touchesRock(bx, by, bz)) put(bx, by, bz, bone);
    }

    private boolean touchesRock(int x, int y, int z) {
        for (Direction d : Direction.values()) if (g.solid(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ())) return true;
        return false;
    }

    // ---------------------------------------------------------------- Drafted Halls

    private void draftRoom(Cave c) {
        BlockState chalk = DenBlocks.CHALK_TILE.get().defaultBlockState();
        // The plan of the room, still on its floor: two axes and a square.
        int q = (int) (Math.min(c.rx(), c.rz()) * 0.6);
        for (int i = -c.rx(); i <= c.rx(); i++) tile(c.x() + i, c.z(), c.floor() + 1, chalk);
        for (int i = -c.rz(); i <= c.rz(); i++) tile(c.x(), c.z() + i, c.floor() + 1, chalk);
        for (int i = -q; i <= q; i++) for (int s = -1; s <= 1; s += 2) {
            tile(c.x() + i, c.z() + s * q, c.floor() + 1, chalk);
            tile(c.x() + s * q, c.z() + i, c.floor() + 1, chalk);
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) pillar(c.x() + sx * q, c.z() + sz * q, c.floor() + 1,
                DenBlocks.DRAFT_STONE.get().defaultBlockState(), DenBlocks.DRAFT_TILE.get().defaultBlockState(), DenBlocks.PLAN_LAMP.get().defaultBlockState());
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) spikes(spot(c, 0.2, 0.7), 2 + random.nextInt(2));
        for (int i = 0, n = 3 + random.nextInt(3); i < n; i++) {
            BlockPos at = spot(c, 0.15, 0.75);
            if (at != null) tile(at.getX(), at.getZ(), at.getY(), DenBlocks.TRIP_TILE.get().defaultBlockState());
        }
        for (int i = 0; i < 8; i++) {
            Direction d = Direction.from2DDataValue(i % 4);
            double off = (random.nextDouble() * 1.2 - 0.6) * c.rx();
            dart(c.x() + d.getStepZ() * off, c.floor() + 2, c.z() + d.getStepX() * off, d.getStepX(), d.getStepZ(), c.rx() + 4);
        }
        for (int i = 0, n = 2 + random.nextInt(3); i < n; i++) partition(spot(c, 0.4, 0.8), 4 + random.nextInt(4), 3 + random.nextInt(2));
    }

    /** Orvane's rotunda: a compass rose as wide as the hall, columns, and the plans of rooms he never built. */
    private void draftHall(Cave c) {
        BlockState chalk = DenBlocks.CHALK_TILE.get().defaultBlockState();
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8;
            for (double r = k % 2 == 0 ? 10 : 16; r < c.rx(); r += 0.5) hallTile(c, a, r, chalk);
        }
        for (int r : new int[]{12, 18}) for (int k = 0; k < r * 8; k++) hallTile(c, k * Math.PI * 2 / (r * 8), r, chalk);
        for (int k = 0; k < 12; k++) {
            BlockPos at = ring(c, k * 30 + 15, c.rx() - 4);
            if (at == null || nearExit(c, at)) continue;
            pillar(at.getX(), at.getZ(), at.getY(), DenBlocks.DRAFT_STONE.get().defaultBlockState(), DenBlocks.DRAFT_TILE.get().defaultBlockState(), DenBlocks.PLAN_LAMP.get().defaultBlockState());
        }
        for (int k = 0; k < 6; k++) spikes(ring(c, k * 60 + 20, c.rx() - 8), 2);
        for (int k = 0; k < 5; k++) partition(ring(c, k * 72 + 200, c.rx() - 3), 5, 5);
    }

    private void hallTile(Cave c, double a, double r, BlockState s) {
        if (r > 6 && r < 9.5) return;                                // the rank ring stays readable
        tile(c.x() + (int) Math.round(Math.cos(a) * r), c.z() + (int) Math.round(Math.sin(a) * r), c.floor() + 1, s);
    }

    /** Spike plates like a chessboard: there is always a way between them. */
    private void spikes(@Nullable BlockPos at, int r) {
        if (at == null) return;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if ((dx + dz & 1) == 0) {
            tile(at.getX() + dx, at.getZ() + dz, at.getY(), DenBlocks.SPIKE_TRAP.get().defaultBlockState());
        }
    }

    /** From a point in the room straight to the wall: puts a dart face there, looking back. */
    private void dart(double x, int y, double z, double dx, double dz, int reach) {
        Direction out = Direction.getNearest(dx, 0, dz);
        for (double r = 0; r < reach + 4; r += 0.5) {
            int bx = (int) Math.round(x + dx * r), bz = (int) Math.round(z + dz * r);
            if (g.air(bx, y, bz)) continue;
            if (g.get(bx, y, bz) == 2 && g.air(bx - out.getStepX(), y, bz - out.getStepZ())) {
                level.setBlock(p.set(bx, y, bz), DenBlocks.DART_WALL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out.getOpposite()), FLAGS);
            }
            return;
        }
    }

    /** A free-standing piece of wall, its last blocks not laid yet. */
    private void partition(@Nullable BlockPos at, int len, int h) {
        if (at == null) return;
        boolean alongX = random.nextBoolean();
        for (int i = 0; i < len; i++) for (int dy = 0; dy < h - (i == len - 1 ? 2 : i == len - 2 ? 1 : 0); dy++) {
            put(at.getX() + (alongX ? i - len / 2 : 0), at.getY() + dy, at.getZ() + (alongX ? 0 : i - len / 2),
                    (dy == h - 1 ? DenBlocks.DRAFT_TILE : DenBlocks.DRAFT_STONE).get().defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- Relic Tomb

    private void tombRoom(Cave c) {
        BlockState stone = DenBlocks.BURIAL_STONE.get().defaultBlockState(), gilt = DenBlocks.GILT_RELIEF.get().defaultBlockState(), lamp = DenBlocks.VOTIVE_LAMP.get().defaultBlockState();
        band(c, 4, gilt, 3);
        // Two rows of columns.
        boolean alongX = random.nextBoolean();
        int side = Math.max(4, (int) (c.rx() * 0.5));
        for (int i = -1; i <= 1; i++) for (int s = -1; s <= 1; s += 2) {
            int along = (int) Math.round(i * c.rx() * 0.55);
            pillar(c.x() + (alongX ? along : s * side), c.z() + (alongX ? s * side : along), c.floor() + 1, stone, gilt, lamp);
        }
        if (c.kind() == Kind.SIDE || random.nextInt(5) < 3) relic(new BlockPos(c.x(), c.floor() + 1, c.z()));
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) coffin(spot(c, 0.55, 0.8));
        for (int i = 0, n = 4 + random.nextInt(3); i < n; i++) urns(spot(c, 0.7, 0.92), 3 + random.nextInt(4));
    }

    private void kingsHall(Cave c) {
        BlockState stone = DenBlocks.BURIAL_STONE.get().defaultBlockState(), gilt = DenBlocks.GILT_RELIEF.get().defaultBlockState(), lamp = DenBlocks.VOTIVE_LAMP.get().defaultBlockState();
        band(c, 5, gilt, 2);
        band(c, 9, gilt, 4);
        for (int k = 0; k < 12; k++) {
            BlockPos at = ring(c, k * 30 + 15, c.rx() - 5);
            if (at != null && !nearExit(c, at)) pillar(at.getX(), at.getZ(), at.getY(), stone, gilt, lamp);
        }
        for (int k = 0; k < 14; k++) {
            BlockPos at = ring(c, k * 26 + 4, c.rx() - 2);
            if (at != null && !nearExit(c, at)) urns(at, 4 + random.nextInt(4));
        }
        // The niche he was walled into, broken open from inside, with what is left of the wall in front of it.
        int x0 = c.x() - c.rx() + 3, y0 = c.floor() + 1;
        for (int dz = -4; dz <= 4; dz++) for (int dx = -1; dx <= 2; dx++) over(x0 + dx, y0, c.z() + dz, stone);
        for (int dz = -3; dz <= 3; dz++) for (int dy = 1; dy < 8; dy++) {
            boolean edge = Math.abs(dz) == 3 || dy == 7;
            over(x0 - 1, y0 + dy, c.z() + dz, edge ? gilt : Math.abs(dz) <= 1 && dy < 6 ? Blocks.BLACK_CONCRETE.defaultBlockState() : stone);
        }
        for (int dz = -3; dz <= 3; dz++) if (Math.abs(dz) == 3 || random.nextBoolean()) for (int dy = 1; dy < 2 + Math.abs(dz) + random.nextInt(2); dy++) over(x0 + 1, y0 + dy, c.z() + dz, stone);
        for (int i = 0; i < 12; i++) floorPut(x0 + 4 + random.nextInt(4), c.z() + random.nextInt(9) - 4, y0, stone);
        for (int s = -1; s <= 1; s += 2) relic(new BlockPos(c.x() - c.rx() + 8, y0, c.z() + s * 9));
    }

    /** A relic on its stand, on a low gilt step, with a lamp let into each corner. */
    private void relic(BlockPos at) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2, rim = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
            tile(at.getX() + dx, at.getZ() + dz, at.getY(), (corner ? DenBlocks.VOTIVE_LAMP : rim ? DenBlocks.GILT_RELIEF : DenBlocks.BURIAL_STONE).get().defaultBlockState());
        }
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.RELIC_PEDESTAL.get().defaultBlockState());
    }

    private void urns(@Nullable BlockPos at, int count) {
        if (at == null) return;
        for (int i = 0; i < count; i++) floorPut(at.getX() + random.nextInt(4) - 2, at.getZ() + random.nextInt(4) - 2, at.getY(), DenBlocks.BURIAL_URN.get().defaultBlockState());
    }

    /** A stone coffin, sometimes with its lid pushed aside. */
    private void coffin(@Nullable BlockPos at) {
        if (at == null) return;
        boolean alongX = random.nextBoolean(), open = random.nextInt(3) == 0;
        for (int l = -1; l <= 2; l++) for (int s = 0; s <= 1; s++) {
            int x = at.getX() + (alongX ? l : s), z = at.getZ() + (alongX ? s : l);
            put(x, at.getY(), z, DenBlocks.BURIAL_STONE.get().defaultBlockState());
            if (!open || l > 0) put(x, at.getY() + 1, z, (l == -1 || l == 2 ? DenBlocks.GILT_RELIEF.get() : Blocks.POLISHED_DEEPSLATE_SLAB).defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- Last Playhouse

    /** A small house: stage at one end, seats facing it, an aisle down the middle. */
    private void theatre(Cave c) {
        curtains(c, 5);
        Direction to = Direction.from2DDataValue(random.nextInt(4)), side = to.getClockWise();
        int edge = (int) (c.rx() * 0.38), half = (int) (c.rx() * 0.62);
        BlockState boards = DenBlocks.STAGE_BOARDS.get().defaultBlockState(), drape = DenBlocks.VELVET_DRAPE.get().defaultBlockState();
        for (int d = edge; d <= c.rx(); d++) for (int s = -half; s <= half; s++) {
            int x = c.x() + to.getStepX() * d + side.getStepX() * s, z = c.z() + to.getStepZ() * d + side.getStepZ() * s;
            if (!g.air(x, c.floor() + 1, z)) continue;
            level.setBlock(p.set(x, c.floor() + 1, z), boards, FLAGS);
            g.set(x, c.floor() + 1, z, (byte) 2);                                       // a floor of its own to stand on
            if (d == edge && Math.floorMod(s, 3) == 0) put(x, c.floor() + 2, z, DenBlocks.FOOTLIGHT.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, to));
            // The curtain, drawn to both sides.
            if (d == edge + 2 && Math.abs(s) >= half - 2) for (int y = c.floor() + 2; g.air(x, y, z); y++) put(x, y, z, drape);
            else if (d == edge + 2) { int roof = roof(new BlockPos(x, c.floor() + 2, z)); if (roof - c.floor() > 6) put(x, roof - 1, z, drape); }
            if (d == edge + 4 && Math.floorMod(s, 4) == 1) puppet(x, z, c.floor() + 2);
        }
        BlockState seat = DenBlocks.THEATRE_SEAT.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, to);
        for (int d = -(int) (c.rx() * 0.75); d < edge - 3; d++) for (int s = -half; s <= half; s++) {
            int x = c.x() + to.getStepX() * d + side.getStepX() * s, z = c.z() + to.getStepZ() * d + side.getStepZ() * s;
            if (Math.abs(s) <= 1) floorPut(x, z, c.floor() + 1, Blocks.RED_CARPET.defaultBlockState());
            else if (Math.floorMod(d, 4) == 0 && Math.abs(s) > 3 && random.nextInt(6) > 0) floorPut(x, z, c.floor() + 1, seat);
        }
    }

    /** Corvelle's own stage: a round of boards under the lights, the house all around it. */
    private void grandStage(Cave c) {
        curtains(c, 3);
        for (int r = c.rx() - 3; r > c.rx() - 8; r -= 2) for (int k = 0; k < r * 6; k++) {
            double a = k * Math.PI * 2 / (r * 6);
            int x = c.x() + (int) Math.round(Math.cos(a) * r), z = c.z() + (int) Math.round(Math.sin(a) * r);
            if (Math.abs(x - c.x()) < 7 || random.nextInt(7) == 0) continue;            // aisles to the way in and the way out
            Direction in = Direction.getNearest(c.x() - x, 0, c.z() - z);
            floorPut(x, z, c.floor() + 1, DenBlocks.THEATRE_SEAT.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, in));
        }
        for (int k = 0; k < 24; k++) {
            BlockPos at = ring(c, k * 15, c.rx() - 10);
            if (at != null) put(at.getX(), at.getY(), at.getZ(), DenBlocks.FOOTLIGHT.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ())));
        }
        for (int z = c.z() - c.rz(); z <= c.z() + c.rz() - 11; z++) if (Math.abs(z - c.z()) > 9) for (int dx = -1; dx <= 1; dx++) floorPut(c.x() + dx, z, c.floor() + 1, Blocks.RED_CARPET.defaultBlockState());
        for (int i = 0; i < 26; i++) {
            BlockPos at = ring(c, random.nextInt(360), 3 + random.nextInt(c.rx() - 5));
            if (at != null) puppet(at.getX(), at.getZ(), at.getY());
        }
    }

    /** Stripes of velvet from floor to roof, every {@code step} cells along the wall. */
    private void curtains(Cave c, int step) {
        BlockState drape = DenBlocks.VELVET_DRAPE.get().defaultBlockState();
        skin(c, (x, y, z) -> Math.floorMod(x + z, step * 2) < step ? drape : null);
    }

    /** A puppet on a long string, well above anybody's head. */
    private void puppet(int x, int z, int floor) {
        int roof = roof(new BlockPos(x, floor, z)), len = Math.min(1 + random.nextInt(5), roof - floor - 5);
        if (len < 1) return;
        for (int i = 1; i < len; i++) put(x, roof - i, z, Blocks.CHAIN.defaultBlockState());
        put(x, roof - len, z, DenBlocks.HUNG_PUPPET.get().defaultBlockState());
    }

    // ---------------------------------------------------------------- Swallowed Deep

    private void stomach(Cave c) {
        ribs(c, 6 + random.nextInt(3));
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) bile(spot(c, 0.25, 0.75), 2 + random.nextInt(2));
        for (int i = 0; i < 3; i++) wallPatch(c, DenBlocks.PULSE_VEIN.get().defaultBlockState(), 2 + random.nextInt(2));
        for (int i = 0; i < 2; i++) wallPatch(c, DenBlocks.BILE_SAC.get().defaultBlockState(), 2);
        BlockState[] flesh = {DenBlocks.GULLET_FLESH.get().defaultBlockState()}, vein = {DenBlocks.PULSE_VEIN.get().defaultBlockState()};
        for (int i = 0, n = 1 + random.nextInt(2); i < n; i++) column(spot(c, 0.5, 0.8), flesh, vein, 1.6);
        for (int i = 0; i < 3; i++) villi(spot(c, 0.4, 0.9));
    }

    private void heartRoom(Cave c) {
        ribs(c, 12);
        BlockState vein = DenBlocks.PULSE_VEIN.get().defaultBlockState();
        for (int k = 0; k < 9; k++) {                                                    // everything in here is fed from the middle
            double a = k * Math.PI * 2 / 9 + 0.2;
            for (double r = 3; r < c.rx(); r += 0.4) {
                double bend = a + 0.22 * Math.sin(r * 0.45 + k);
                if (r < 6 || r > 9) tile(c.x() + (int) Math.round(Math.cos(bend) * r), c.z() + (int) Math.round(Math.sin(bend) * r), c.floor() + 1, vein);
            }
        }
        for (int k = 0; k < 7; k++) {
            BlockPos at = ring(c, k * 51 + 12, c.rx() - 5);
            if (at != null && !nearExit(c, at)) bile(at, 2 + k % 2);
        }
        for (int i = 0; i < 10; i++) wallPatch(c, vein, 2 + random.nextInt(3));
        for (int i = 0; i < 7; i++) wallPatch(c, DenBlocks.BILE_SAC.get().defaultBlockState(), 2);
        for (int i = 0; i < 8; i++) villi(ring(c, random.nextInt(360), c.rx() - 3));
    }

    /** Ribs from the floor up the wall and over, meeting near the crown. */
    private void ribs(Cave c, int count) {
        double turn = random.nextDouble();
        for (int k = 0; k < count; k++) {
            double a = (k + turn) * Math.PI * 2 / count;
            for (int i = 0; i <= 90; i++) {
                double t = i / 90.0 * 1.35, y = c.floor() + Math.sin(t) * c.h(), r0 = Math.cos(t);
                // Follow the wall wherever the cave's wobble has put it.
                for (double r = r0 * c.rx() * 0.6; r < c.rx() * 1.35; r += 0.5) {
                    int x = c.x() + (int) Math.round(Math.cos(a) * r), z = c.z() + (int) Math.round(Math.sin(a) * r), yy = (int) Math.round(y);
                    if (g.air(x, yy, z)) continue;
                    int bx = c.x() + (int) Math.round(Math.cos(a) * (r - 0.8)), bz = c.z() + (int) Math.round(Math.sin(a) * (r - 0.8));
                    if (g.solid(x, yy, z)) put(bx, yy, bz, DenBlocks.RIB_BONE.get().defaultBlockState());
                    break;
                }
            }
        }
    }

    private void bile(@Nullable BlockPos at, int r) {
        if (at == null) return;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (Math.hypot(dx, dz) <= r - 0.3 + random.nextDouble() * 0.8) {
            tile(at.getX() + dx, at.getZ() + dz, at.getY(), DenBlocks.GULLET_FLESH.get().defaultBlockState());
            floorPut(at.getX() + dx, at.getZ() + dz, at.getY(), DenBlocks.BILE_POOL.get().defaultBlockState());
        }
    }

    private void villi(@Nullable BlockPos at) {
        if (at == null) return;
        for (int i = 0; i < 12; i++) floorPut(at.getX() + random.nextInt(6) - 3, at.getZ() + random.nextInt(6) - 3, at.getY(), DenBlocks.VILLI.get().defaultBlockState());
    }

    // ---------------------------------------------------------------- Lost Line

    private void stationRoom(Cave c) {
        band(c, 4, DenBlocks.ROUTE_MAP.get().defaultBlockState(), 9);
        band(c, 2, com.projectzero.registry.ModBlocks.TRAIN_BODY_STRIPE.get().defaultBlockState(), 1);
        boolean alongX = random.nextBoolean();
        int off = (random.nextBoolean() ? 1 : -1) * (int) Math.round(c.rx() * 0.3);
        track(c, alongX, off);
        // The platform on the wider side: columns, benches, and now and then a carriage that never left.
        int s = off > 0 ? -1 : 1;
        for (int i = -1; i <= 1; i++) {
            int along = (int) Math.round(i * c.rx() * 0.5), across = s * (int) Math.round(c.rx() * 0.35);
            pillar(c.x() + (alongX ? along : across), c.z() + (alongX ? across : along), c.floor() + 1, DenBlocks.PLATFORM_CONCRETE.get().defaultBlockState(),
                    DenBlocks.STAINED_TILE.get().defaultBlockState(), DenBlocks.TUBE_LAMP.get().defaultBlockState());
        }
        Direction toTrack = alongX ? (s > 0 ? Direction.NORTH : Direction.SOUTH) : (s > 0 ? Direction.WEST : Direction.EAST);
        for (int i = -(int) (c.rx() * 0.6); i <= c.rx() * 0.6; i++) if (Math.floorMod(i, 5) < 3) {
            int across = s * (int) Math.round(c.rx() * 0.6);
            floorPut(c.x() + (alongX ? i : across), c.z() + (alongX ? across : i), c.floor() + 1,
                    com.projectzero.registry.ModBlocks.TRAIN_SEAT.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, toTrack));
        }
        if (c.kind() == Kind.SIDE || random.nextInt(3) == 0) carriage(c, alongX, s * (int) Math.round(c.rx() * 0.78), 9);
    }

    /** The end of the line: a track down each side of Halvorn's hall, and the trains that stopped here for good. */
    private void terminus(Cave c) {
        band(c, 5, DenBlocks.ROUTE_MAP.get().defaultBlockState(), 7);
        band(c, 2, com.projectzero.registry.ModBlocks.TRAIN_BODY_STRIPE.get().defaultBlockState(), 1);
        for (int side = -1; side <= 1; side += 2) {
            track(c, false, side * 12);
            carriage(c, false, side * (c.rx() - 4), 15);
        }
        for (int k = 0; k < 12; k++) {
            BlockPos at = ring(c, k * 30 + 15, c.rx() - 7);
            if (at == null || nearExit(c, at) || Math.abs(Math.abs(at.getX() - c.x()) - 12) < 4) continue;
            pillar(at.getX(), at.getZ(), at.getY(), DenBlocks.PLATFORM_CONCRETE.get().defaultBlockState(), DenBlocks.STAINED_TILE.get().defaultBlockState(), DenBlocks.TUBE_LAMP.get().defaultBlockState());
        }
    }

    /** One line of rails from wall to wall, a yellow strip on either side of it and a signal at both ends. */
    private void track(Cave c, boolean alongX, int off) {
        BlockState rail = DenBlocks.GHOST_RAIL.get().defaultBlockState().setValue(GhostRailBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        BlockState strip = com.projectzero.registry.ModTransit.TACTILE_STOP.get().defaultBlockState();
        int from = Integer.MAX_VALUE, to = Integer.MIN_VALUE, half = c.rx() + 3;
        for (int i = -half; i <= half; i++) {
            int x = c.x() + (alongX ? i : off), z = c.z() + (alongX ? off : i);
            if (!g.air(x, c.floor() + 1, z)) continue;
            tile(x, z, c.floor() + 1, rail);
            for (int k = -1; k <= 1; k += 2) {
                tile(x + (alongX ? 0 : k), z + (alongX ? k : 0), c.floor() + 1, Blocks.TUFF.defaultBlockState());
                tile(x + (alongX ? 0 : 2 * k), z + (alongX ? 2 * k : 0), c.floor() + 1, strip);
            }
            from = Math.min(from, i);
            to = Math.max(to, i);
        }
        if (to - from < 6) return;
        for (int end = 0; end < 2; end++) {
            int i = end == 0 ? from + 2 : to - 2, k = end == 0 ? 3 : -3;
            Direction face = alongX ? (end == 0 ? Direction.EAST : Direction.WEST) : (end == 0 ? Direction.SOUTH : Direction.NORTH);
            floorPut(c.x() + (alongX ? i : off + k), c.z() + (alongX ? off + k : i), c.floor() + 1, DenBlocks.SIGNAL_LAMP.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face));
        }
    }

    /** A carriage left standing along one side of the room, its doors open towards the middle. */
    private void carriage(Cave c, boolean alongX, int off, int len) {
        BlockState body = com.projectzero.registry.ModBlocks.TRAIN_BODY.get().defaultBlockState(), stripe = com.projectzero.registry.ModBlocks.TRAIN_BODY_STRIPE.get().defaultBlockState(),
                glass = com.projectzero.registry.ModBlocks.TRAIN_WINDOW.get().defaultBlockState(), roof = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        int in = off > 0 ? -1 : 1;
        for (int i = -len / 2; i <= len / 2; i++) for (int w = -1; w <= 1; w++) for (int y = 1; y <= 4; y++) {
            boolean end = Math.abs(i) == len / 2, wall = end || w != 0, door = w == in && Math.floorMod(i, 6) == 0;
            BlockState s = y == 4 ? roof : !wall || door ? null : y == 2 && !(end && w != 0) ? glass : y == 3 ? stripe : body;
            if (s != null && random.nextInt(14) > 0) put(c.x() + (alongX ? i : off + w), c.floor() + y, c.z() + (alongX ? off + w : i), s);
        }
    }

    // ---------------------------------------------------------------- Cold Foundry

    private void forgeRoom(Cave c) {
        band(c, 3, DenBlocks.CAST_PLATE.get().defaultBlockState(), 1);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) if (random.nextInt(4) > 0) {
            int q = (int) (c.rx() * 0.58);
            pillar(c.x() + sx * q, c.z() + sz * q, c.floor() + 1, DenBlocks.SOOT_BRICK.get().defaultBlockState(), DenBlocks.CAST_PLATE.get().defaultBlockState(), DenBlocks.VAT_LAMP.get().defaultBlockState());
        }
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) vents(spot(c, 0.2, 0.65), 1 + random.nextInt(2));
        vat(spot(c, 0.6, 0.8));
        for (int i = 0; i < 2; i++) troughs(spot(c, 0.45, 0.8), 2);
        for (int i = 0, n = 3 + random.nextInt(3); i < n; i++) rack(c, ring(c, random.nextInt(360), (int) (c.rx() * 0.88)), 2 + random.nextInt(2));
        if (c.kind() == Kind.SIDE || random.nextInt(3) == 0) anvil(new BlockPos(c.x(), c.floor() + 1, c.z()));
        for (int i = 0; i < 8; i++) blade(spot(c, 0.1, 0.9));
    }

    /** Brondt's hall: the dead furnace he came out of, and water within reach on every side. */
    private void greatForge(Cave c) {
        BlockState brick = DenBlocks.SOOT_BRICK.get().defaultBlockState(), plate = DenBlocks.CAST_PLATE.get().defaultBlockState(), glow = DenBlocks.VAT_LAMP.get().defaultBlockState();
        band(c, 4, plate, 1);
        band(c, 8, plate, 3);
        for (int k = 0; k < 12; k++) {
            BlockPos at = ring(c, k * 30 + 15, c.rx() - 4);
            if (at != null && !nearExit(c, at)) pillar(at.getX(), at.getZ(), at.getY(), brick, plate, glow);
        }
        for (int k = 0; k < 6; k++) troughs(ring(c, k * 60 + 30, c.rx() - 8), 3);
        for (int k = 0; k < 6; k++) vents(ring(c, k * 60, c.rx() - 10), 1);
        for (int k = 0; k < 10; k++) rack(c, ring(c, k * 36 + 4, c.rx() - 2), 3);
        for (int k = 0; k < 3; k++) vat(ring(c, k * 47 + 210, c.rx() - 6));
        for (int k = 0; k < 24; k++) blade(ring(c, random.nextInt(360), 4 + random.nextInt(Math.max(1, c.rx() - 6))));
        // The furnace: a stepped hearth against the wall, its mouth open to the room.
        int x0 = c.x() - c.rx() + 4, y0 = c.floor() + 1;
        for (int dz = -4; dz <= 4; dz++) for (int dx = -2; dx <= 1; dx++) for (int dy = 0; dy < 10 - Math.abs(dz) - Math.max(0, dx) * 2; dy++) {
            boolean mouth = dx >= 0 && Math.abs(dz) <= 1 && dy >= 1 && dy <= 3;
            if (mouth && dx == 1) continue;
            over(x0 + dx, y0 + dy, c.z() + dz, mouth ? glow : dy % 4 == 3 || Math.abs(dz) == 4 ? plate : brick);
        }
        anvil(new BlockPos(x0 + 4, y0, c.z() + 5));
        anvil(new BlockPos(x0 + 4, y0, c.z() - 5));
    }

    /** Vents in a chessboard, let into iron plate. */
    private void vents(@Nullable BlockPos at, int r) {
        if (at == null) return;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) tile(at.getX() + dx, at.getZ() + dz, at.getY(),
                ((dx + dz & 1) == 0 ? DenBlocks.STEAM_VENT : DenBlocks.CAST_PLATE).get().defaultBlockState());
    }

    private void troughs(@Nullable BlockPos at, int len) {
        if (at == null) return;
        boolean alongX = random.nextBoolean();
        for (int i = 0; i < len; i++) floorPut(at.getX() + (alongX ? i : 0), at.getZ() + (alongX ? 0 : i), at.getY(), DenBlocks.QUENCH_TROUGH.get().defaultBlockState());
    }

    /** A pouring vat of iron, still glowing at the rim. */
    private void vat(@Nullable BlockPos at) {
        if (at == null) return;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 2.4) continue;
            for (int dy = 0; dy < 4; dy++) if (dy == 0 ? d < 1.6 : dy < 3 || d > 1.5) put(at.getX() + dx, at.getY() + dy, at.getZ() + dz,
                    (dy == 2 && d < 1.5 ? DenBlocks.VAT_LAMP : DenBlocks.CAST_PLATE).get().defaultBlockState());
        }
    }

    /** Racks of blades, facing the middle of the room. */
    private void rack(Cave c, @Nullable BlockPos at, int len) {
        if (at == null || nearExit(c, at)) return;
        Direction in = Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ()), side = in.getClockWise();
        for (int i = 0; i < len; i++) {
            int x = at.getX() + side.getStepX() * i, z = at.getZ() + side.getStepZ() * i;
            if (g.air(x, at.getY() + 1, z)) floorPut(x, z, at.getY(), DenBlocks.BLADE_RACK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, in));
        }
    }

    /** An anvil the heat has not left yet, on a plate of iron. */
    private void anvil(BlockPos at) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) tile(at.getX() + dx, at.getZ() + dz, at.getY(), DenBlocks.CAST_PLATE.get().defaultBlockState());
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.TEMPER_ANVIL.get().defaultBlockState().setValue(TemperAnvilBlock.HOT, true)
                .setValue(HorizontalDirectionalBlock.FACING, Direction.from2DDataValue(random.nextInt(4))));
    }

    /** A blade on a chain, above everybody's head. */
    private void blade(@Nullable BlockPos at) {
        if (at == null) return;
        int roof = roof(at), len = Math.min(1 + random.nextInt(4), roof - at.getY() - 4);
        for (int i = 1; i < len; i++) put(at.getX(), roof - i, at.getZ(), Blocks.CHAIN.defaultBlockState());
        if (len >= 1) put(at.getX(), roof - len, at.getZ(), DenBlocks.HUNG_BLADE.get().defaultBlockState());
    }

    // ---------------------------------------------------------------- Ledger Court

    private void courtRoom(Cave c) {
        BlockState lacquer = DenBlocks.COURT_LACQUER.get().defaultBlockState(), lattice = DenBlocks.COURT_LATTICE.get().defaultBlockState(), lantern = DenBlocks.HANJI_LANTERN.get().defaultBlockState();
        skin(c, (x, y, z) -> y >= c.floor() + 2 && y <= c.floor() + 4 && Math.floorMod(x + z, 5) > 1 ? lattice : null);
        int q = (int) (c.rx() * 0.55);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) pillar(c.x() + sx * q, c.z() + sz * q, c.floor() + 1, lacquer, lattice, lantern);
        for (int i = 0, n = 3 + random.nextInt(2); i < n; i++) lilies(spot(c, 0.4, 0.9), 10 + random.nextInt(8));
        for (int i = 0, n = 2 + random.nextInt(3); i < n; i++) desk(c, spot(c, 0.6, 0.85));
        for (int i = 0, n = 1 + random.nextInt(2); i < n; i++) screen(spot(c, 0.4, 0.7));
        if (c.kind() == Kind.SIDE || random.nextInt(3) > 0) bell(c, spot(c, 0.25, 0.5));
    }

    /** Haesol's court: the bench against the wall, the red field in front of it, and four bells. */
    private void tenthCourt(Cave c) {
        BlockState lacquer = DenBlocks.COURT_LACQUER.get().defaultBlockState(), lattice = DenBlocks.COURT_LATTICE.get().defaultBlockState(), lantern = DenBlocks.HANJI_LANTERN.get().defaultBlockState();
        skin(c, (x, y, z) -> y >= c.floor() + 2 && y <= c.floor() + 6 && Math.floorMod(x + z, 6) > 1 ? lattice : null);
        for (int k = 0; k < 10; k++) {                                                    // one column for each of the ten courts
            BlockPos at = ring(c, k * 36, c.rx() - 5);
            if (at != null && !nearExit(c, at)) pillar(at.getX(), at.getZ(), at.getY(), lacquer, lattice, lantern);
        }
        for (int k = 0; k < 4; k++) bell(c, ring(c, k * 90 + 45, c.rx() - 9));
        int x0 = c.x() - c.rx() + 4, y0 = c.floor() + 1;
        for (int dz = -6; dz <= 6; dz++) {
            for (int dx = 0; dx <= 2; dx++) over(x0 + dx, y0, c.z() + dz, lacquer);
            for (int dy = 1; dy < 7; dy++) over(x0 - 1, y0 + dy, c.z() + dz, Math.abs(dz) == 6 || dy == 6 ? lacquer : Math.abs(dz) == 3 && dy == 4 ? lantern : lattice);
            if (Math.abs(dz) <= 3) over(x0 + 2, y0 + 1, c.z() + dz, DenBlocks.LEDGER_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        }
        for (int k = 0; k < 14; k++) lilies(ring(c, random.nextInt(360), c.rx() - 3 - random.nextInt(5)), 16);
        for (int i = 0; i < 60; i++) {
            BlockPos at = ring(c, random.nextInt(360), 10 + random.nextInt(Math.max(1, c.rx() - 11)));
            if (at != null) floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.NAME_SLIP.get().defaultBlockState());
        }
    }

    private void bell(Cave c, @Nullable BlockPos at) {
        if (at == null) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) tile(at.getX() + dx, at.getZ() + dz, at.getY(),
                (dx != 0 && dz != 0 ? DenBlocks.HANJI_LANTERN : DenBlocks.COURT_LACQUER).get().defaultBlockState());
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.NAME_BELL.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ())));
    }

    private void lilies(@Nullable BlockPos at, int count) {
        if (at == null) return;
        for (int i = 0; i < count; i++) floorPut(at.getX() + random.nextInt(7) - 3, at.getZ() + random.nextInt(7) - 3, at.getY(), DenBlocks.SPIDER_LILY.get().defaultBlockState());
    }

    private void desk(Cave c, @Nullable BlockPos at) {
        if (at == null) return;
        Direction in = Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ());
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.LEDGER_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, in));
        for (int i = 0; i < 6; i++) floorPut(at.getX() + random.nextInt(5) - 2, at.getZ() + random.nextInt(5) - 2, at.getY(), DenBlocks.NAME_SLIP.get().defaultBlockState());
    }

    /** A free-standing lattice screen: something to hide behind when a name is being read. */
    private void screen(@Nullable BlockPos at) {
        if (at == null) return;
        boolean alongX = random.nextBoolean();
        for (int i = -2; i <= 2; i++) for (int dy = 0; dy < 4; dy++) put(at.getX() + (alongX ? i : 0), at.getY() + dy, at.getZ() + (alongX ? 0 : i),
                (dy == 0 || dy == 3 || Math.abs(i) == 2 ? DenBlocks.COURT_LACQUER : DenBlocks.COURT_LATTICE).get().defaultBlockState());
    }

    // ---------------------------------------------------------------- Watching Stage

    private void stageRoom(Cave c) {
        BlockState marble = DenBlocks.VERSE_MARBLE.get().defaultBlockState();
        eyes(c, 24);
        int r = (int) (Math.min(c.rx(), c.rz()) * 0.62);
        for (int k = 0; k < r * 8; k++) {
            double a = k * Math.PI * 2 / (r * 8);
            tile(c.x() + (int) Math.round(Math.cos(a) * r), c.z() + (int) Math.round(Math.sin(a) * r), c.floor() + 1, marble);
        }
        for (int k = 0, n = 5 + random.nextInt(3); k < n; k++) broken(ring(c, k * 360.0 / n + 20, (int) (c.rx() * 0.75)));
        double turn = random.nextDouble() * 360;
        for (int k = 0; k < 3; k++) favor(ring(c, turn + k * 120, (int) (c.rx() * 0.42)));
        for (int i = 0, n = 2 + random.nextInt(2); i < n; i++) panes(spot(c, 0.4, 0.8));
        for (int i = 0; i < 4; i++) clusters(spot(c, 0.5, 0.92));
        if (c.kind() == Kind.SIDE) orrery(new BlockPos(c.x(), c.floor() + 1, c.z()));
    }

    /** Aurelith's stage: rings of marble, columns under star lamps, and an audience in every wall. */
    private void finale(Cave c) {
        BlockState marble = DenBlocks.VERSE_MARBLE.get().defaultBlockState(), night = DenBlocks.NIGHT_STONE.get().defaultBlockState(), lamp = DenBlocks.STAR_LAMP.get().defaultBlockState();
        eyes(c, 11);
        for (int r : new int[]{11, 12, 18}) for (int k = 0; k < r * 8; k++) hallTile(c, k * Math.PI * 2 / (r * 8), r, marble);
        for (int k = 0; k < 12; k++) for (double r = 12; r < 18; r += 0.5) hallTile(c, k * Math.PI / 6, r, marble);
        for (int k = 0; k < 12; k++) {
            BlockPos at = ring(c, k * 30 + 15, c.rx() - 4);
            if (at != null && !nearExit(c, at)) pillar(at.getX(), at.getZ(), at.getY(), marble, night, lamp);
        }
        for (int k = 0; k < 6; k++) favor(ring(c, k * 60, 14));
        for (int k = 0; k < 4; k++) {
            BlockPos at = ring(c, k * 90 + 40, c.rx() - 8);
            if (at != null) orrery(at);
        }
        for (int k = 0; k < 9; k++) panes(ring(c, k * 40 + 5, c.rx() - 6));
        for (int k = 0; k < 14; k++) clusters(ring(c, random.nextInt(360), c.rx() - 3));
    }

    /** Eyes in the walls, about one wall block in {@code every}, higher up more often. */
    private void eyes(Cave c, int every) {
        BlockState eye = DenBlocks.WATCHER_EYE.get().defaultBlockState();
        skin(c, (x, y, z) -> y > c.floor() + 2 && random.nextInt(every) == 0 ? eye : null);
    }

    /** A column of marble that stops short of the roof. */
    private void broken(@Nullable BlockPos at) {
        if (at == null) return;
        int h = 2 + random.nextInt(5);
        for (int y = 0; y < h; y++) put(at.getX(), at.getY() + y, at.getZ(), (y == 1 && h > 3 ? DenBlocks.STAR_LAMP : DenBlocks.VERSE_MARBLE).get().defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) put(at.getX() + d.getStepX(), at.getY(), at.getZ() + d.getStepZ(), DenBlocks.VERSE_MARBLE.get().defaultBlockState());
    }

    private void favor(@Nullable BlockPos at) {
        if (at == null) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) tile(at.getX() + dx, at.getZ() + dz, at.getY(),
                (dx == 0 && dz == 0 ? DenBlocks.FAVOR_PLATE : DenBlocks.VERSE_MARBLE).get().defaultBlockState());
    }

    /** Pieces of sky standing about like flats behind a stage. */
    private void panes(@Nullable BlockPos at) {
        if (at == null) return;
        boolean alongX = random.nextBoolean();
        for (int i = -1; i <= 1; i++) for (int dy = 0; dy < 4 - Math.abs(i + random.nextInt(2)); dy++) {
            put(at.getX() + (alongX ? i : 0), at.getY() + dy, at.getZ() + (alongX ? 0 : i), DenBlocks.SKY_PANE.get().defaultBlockState());
        }
    }

    private void clusters(@Nullable BlockPos at) {
        if (at == null) return;
        for (int i = 0; i < 5; i++) floorPut(at.getX() + random.nextInt(5) - 2, at.getZ() + random.nextInt(5) - 2, at.getY(), DenBlocks.STAR_CLUSTER.get().defaultBlockState());
    }

    private void orrery(BlockPos at) {
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.VERSE_MARBLE.get().defaultBlockState());
        put(at.getX(), at.getY() + 1, at.getZ(), DenBlocks.ORRERY.get().defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) tile(at.getX() + d.getStepX(), at.getZ() + d.getStepZ(), at.getY(), DenBlocks.STAR_LAMP.get().defaultBlockState());
    }

    // ---------------------------------------------------------------- Hoarfrost Hold

    private void hoarRoom(Cave c) {
        BlockState bark = DenBlocks.HOAR_BARK.get().defaultBlockState(), tile = DenBlocks.RIME_TILE.get().defaultBlockState(), ice = DenBlocks.AURORA_ICE.get().defaultBlockState();
        skin(c, (x, y, z) -> Math.floorMod(x + z, 6) < 2 ? bark : y > c.floor() + 2 && y < c.floor() + 6 && random.nextInt(26) == 0 ? ice : null);
        int r = (int) (Math.min(c.rx(), c.rz()) * 0.5);
        for (int k = 0; k < r * 8; k++) hallTile(c, k * Math.PI * 2 / (r * 8), r, tile);
        double turn = random.nextDouble() * 360;
        for (int k = 0; k < 2; k++) brazier(ring(c, turn + k * 180, r));
        for (int i = 0, n = 3 + random.nextInt(2); i < n; i++) hoarTree(spot(c, 0.55, 0.85));
        for (int i = 0, n = 6 + random.nextInt(5); i < n; i++) icicles(spot(c, 0.1, 0.9));
        for (int i = 0; i < 4; i++) ferns(spot(c, 0.4, 0.92), 6);
        for (int i = 0; i < 3; i++) drift(spot(c, 0.6, 0.95));
    }

    /** Hravane's hall: a ring of old birches, four braziers a run apart, and a seat grown out of the roots. */
    private void winterHall(Cave c) {
        BlockState bark = DenBlocks.HOAR_BARK.get().defaultBlockState(), tile = DenBlocks.RIME_TILE.get().defaultBlockState(), ice = DenBlocks.AURORA_ICE.get().defaultBlockState();
        skin(c, (x, y, z) -> Math.floorMod(x + z, 7) < 3 ? bark : y > c.floor() + 3 && random.nextInt(18) == 0 ? ice : null);
        for (int r : new int[]{9, 10, 16}) for (int k = 0; k < r * 8; k++) hallTile(c, k * Math.PI * 2 / (r * 8), r, tile);
        for (int k = 0; k < 6; k++) for (double r = 0; r < 16; r += 0.5) hallTile(c, k * Math.PI / 3, r, tile);      // one great snowflake
        for (int k = 0; k < 12; k++) {
            BlockPos at = ring(c, k * 30 + 15, c.rx() - 4);
            if (at != null && !nearExit(c, at)) hoarTree(at);
        }
        for (int k = 0; k < 4; k++) brazier(ring(c, k * 90 + 45, 13));
        int x0 = c.x() - c.rx() + 4, y0 = c.floor() + 1;
        for (int dz = -4; dz <= 4; dz++) {
            for (int dx = 0; dx <= 3 - Math.abs(dz) / 2; dx++) over(x0 + dx, y0, c.z() + dz, bark);
            int high = 9 - Math.abs(dz) - Math.floorMod(dz, 2) * 2;
            for (int dy = 1; dy < high; dy++) over(x0 - 1, y0 + dy, c.z() + dz, dy == high - 1 ? ice : bark);
        }
        over(x0 + 1, y0 + 1, c.z(), DenBlocks.RIME_TILE.get().defaultBlockState());
        for (int dz = -1; dz <= 1; dz += 2) for (int dy = 1; dy < 3; dy++) over(x0 + 1, y0 + dy, c.z() + dz, bark);
        for (int k = 0; k < 40; k++) icicles(ring(c, random.nextInt(360), random.nextInt(Math.max(1, c.rx() - 2))));
        for (int k = 0; k < 14; k++) ferns(ring(c, random.nextInt(360), c.rx() - 3 - random.nextInt(4)), 7);
        for (int k = 0; k < 7; k++) drift(ring(c, random.nextInt(360), c.rx() - 3));
    }

    private void frostWay(List<Step> way, int w) {
        for (int i = 0; i < way.size(); i++) {
            Step s = way.get(i);
            tileBeside(s, 0, DenBlocks.RIME_TILE.get().defaultBlockState());
            if (i == way.size() / 2 && way.size() > 9) brazier(new BlockPos((int) Math.round(s.x - s.dz * (w - 1)), s.floor, (int) Math.round(s.z + s.dx * (w - 1))));
            for (int k = -1; k <= 1; k += 2) if (random.nextInt(3) == 0) {
                floorPut((int) Math.round(s.x - s.dz * k * (w - 1)), (int) Math.round(s.z + s.dx * k * (w - 1)), s.floor, DenBlocks.FROST_FERN.get().defaultBlockState());
            }
            if (i % 2 == 0) icicles(new BlockPos((int) Math.round(s.x + s.dz * (random.nextInt(3) - 1)), s.floor, (int) Math.round(s.z + s.dx * (random.nextInt(3) - 1))));
        }
    }

    private void brazier(@Nullable BlockPos at) {
        if (at == null) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) tile(at.getX() + dx, at.getZ() + dz, at.getY(), DenBlocks.HOAR_BARK.get().defaultBlockState());
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.THAW_BRAZIER.get().defaultBlockState());
    }

    /** A birch that grew up through the hall and took a piece of the roof with it: roots, a leaning trunk, bare boughs. */
    private void hoarTree(@Nullable BlockPos at) {
        if (at == null) return;
        BlockState bark = DenBlocks.HOAR_BARK.get().defaultBlockState();
        int top = roof(at), lean = random.nextInt(4);
        Direction to = Direction.from2DDataValue(lean);
        for (int y = at.getY(); y < top; y++) {
            int off = (y - at.getY()) / 5;
            put(at.getX() + to.getStepX() * off, y, at.getZ() + to.getStepZ() * off, bark);
            if ((y - at.getY()) % 5 == 4) put(at.getX() + to.getStepX() * (off + 1), y, at.getZ() + to.getStepZ() * (off + 1), bark);
            if (y - at.getY() > 3 && random.nextInt(3) == 0) {
                Direction b = Direction.from2DDataValue(random.nextInt(4));
                for (int i = 1; i <= 1 + random.nextInt(2); i++) put(at.getX() + to.getStepX() * off + b.getStepX() * i, y + i / 2, at.getZ() + to.getStepZ() * off + b.getStepZ() * i, bark);
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            put(at.getX() + d.getStepX(), at.getY(), at.getZ() + d.getStepZ(), bark);
            if (random.nextBoolean()) put(at.getX() + d.getStepX(), at.getY() + 1, at.getZ() + d.getStepZ(), bark);
        }
    }

    private void icicles(@Nullable BlockPos at) {
        if (at == null) return;
        BlockPos up = new BlockPos(at.getX(), roof(at) - 1, at.getZ());
        if (up.getY() - at.getY() > 2 && g.solid(up.getX(), up.getY() + 1, up.getZ())) put(up.getX(), up.getY(), up.getZ(), DenBlocks.ICICLE_FRINGE.get().defaultBlockState());
    }

    private void ferns(@Nullable BlockPos at, int count) {
        if (at == null) return;
        for (int i = 0; i < count; i++) floorPut(at.getX() + random.nextInt(5) - 2, at.getZ() + random.nextInt(5) - 2, at.getY(), DenBlocks.FROST_FERN.get().defaultBlockState());
    }

    /** Snow blown into a corner, a layer thinner with every step. */
    private void drift(@Nullable BlockPos at) {
        if (at == null) return;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int deep = 6 - (int) (Math.hypot(dx, dz) * 1.8) + random.nextInt(2);
            if (deep > 0) floorPut(at.getX() + dx, at.getZ() + dz, at.getY(), Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, Math.min(7, deep)));
        }
    }

    // ---------------------------------------------------------------- Vacant Throne

    private void vigilRoom(Cave c) {
        BlockState stone = DenBlocks.VIGIL_STONE.get().defaultBlockState(), oath = DenBlocks.OATH_TILE.get().defaultBlockState(), lamp = DenBlocks.VIGIL_LAMP.get().defaultBlockState();
        band(c, 3, lamp, 7);
        int q = (int) (c.rx() * 0.6);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) pillar(c.x() + sx * q, c.z() + sz * q, c.floor() + 1, stone, Blocks.POLISHED_BLACKSTONE.defaultBlockState(), lamp);
        int r = Math.max(4, (int) (Math.min(c.rx(), c.rz()) * 0.42));                      // where they duel
        for (int k = 0; k < r * 8; k++) for (int w = 0; w < 2; w++) hallTile(c, k * Math.PI * 2 / (r * 8), r - w, oath);
        BlockPos hilt = ring(c, random.nextInt(360), r + 1);
        if (hilt != null) sword(c, hilt);
        for (int k = 0; k < 8; k++) if (random.nextInt(4) > 0) armor(c, ring(c, k * 45 + 22, c.rx() - 2));
        standards(c, 5);
    }

    /** Caldrith's hall: a red way from the door to the empty seat, suits of armour on both sides, one ring for the duel. */
    private void emptyThrone(Cave c) {
        BlockState stone = DenBlocks.VIGIL_STONE.get().defaultBlockState(), oath = DenBlocks.OATH_TILE.get().defaultBlockState(), lamp = DenBlocks.VIGIL_LAMP.get().defaultBlockState(), trim = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        band(c, 3, lamp, 5);
        band(c, 8, lamp, 9);
        for (double r = 0; r < c.rx(); r += 0.5) if (r < 6.5 || r > 10 && r < 12) for (int k = 0; k < r * 9; k++) hallTile(c, k * Math.PI * 2 / (r * 9), r, oath);
        for (int k = 0; k < 12; k++) {
            BlockPos at = ring(c, k * 30 + 15, c.rx() - 4);
            if (at != null && !nearExit(c, at)) pillar(at.getX(), at.getZ(), at.getY(), stone, trim, lamp);
        }
        int x0 = c.x() - c.rx() + 4, y0 = c.floor() + 1;
        for (int dx = 0; dx <= 7; dx++) for (int dz = -5; dz <= 5; dz++) {
            int high = dx < 3 ? 2 : dx < 5 ? 1 : 0;
            if (Math.abs(dz) > 5 - dx / 3) continue;
            for (int y = 0; y < high; y++) over(x0 + dx, y0 + y, c.z() + dz, stone);
        }
        for (int dx = 3; dx <= 5; dx += 2) for (int dz = -2; dz <= 2; dz++) over(x0 + dx, y0 + (dx == 3 ? 1 : 0), c.z() + dz,
                Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.WEST));
        for (int dz = -5; dz <= 5; dz++) for (int dy = 2; dy < 11 - Math.abs(dz); dy++) over(x0 - 1, y0 + dy, c.z() + dz, Math.abs(dz) == 3 && dy == 5 ? lamp : stone);
        over(x0 + 1, y0 + 2, c.z(), DenBlocks.VACANT_THRONE.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        for (int s = -1; s <= 1; s += 2) {
            over(x0, y0 + 9, c.z() + s * 2, DenBlocks.TORN_STANDARD.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
            over(x0 + 2, y0 + 2, c.z() + s * 3, DenBlocks.EMPTY_ARMOR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        }
        for (int x = x0 + 6; x < c.x() - 1; x++) for (int dz = -1; dz <= 1; dz++) floorPut(x, c.z() + dz, y0, Blocks.RED_CARPET.defaultBlockState());
        for (int k = 0; k < 24; k++) {
            BlockPos at = ring(c, k * 15 + 7, c.rx() - 2);
            if (at != null && !nearExit(c, at) && at.getX() > x0 + 6) armor(c, at);
        }
        standards(c, 12);
    }

    private void vigilWay(List<Step> way, int w) {
        for (int i = 0; i < way.size(); i++) {
            Step s = way.get(i);
            for (double side = -1; side <= 1; side += 0.5) floorPut((int) Math.round(s.x - s.dz * side), (int) Math.round(s.z + s.dx * side), s.floor, Blocks.RED_CARPET.defaultBlockState());
            if (i % 6 != 3) continue;
            for (int k = -1; k <= 1; k += 2) {
                tileBeside(s, k * (w - 1.5), DenBlocks.VIGIL_LAMP.get().defaultBlockState());
                floorPut((int) Math.round(s.x - s.dz * k * (w - 1)), (int) Math.round(s.z + s.dx * k * (w - 1)), s.floor,
                        DenBlocks.EMPTY_ARMOR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(s.dz * k, 0, -s.dx * k)));
            }
        }
    }

    private void sword(Cave c, BlockPos at) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) tile(at.getX() + dx, at.getZ() + dz, at.getY(), (dx != 0 && dz != 0 ? DenBlocks.VIGIL_LAMP : DenBlocks.VIGIL_STONE).get().defaultBlockState());
        floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.OATH_SWORD.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ())));
    }

    private void armor(Cave c, @Nullable BlockPos at) {
        if (at != null) floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.EMPTY_ARMOR.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ())));
    }

    /** Standards hung from the roof; two cells of cloth, so only where a tall man can still walk under them. */
    private void standards(Cave c, int count) {
        for (int i = 0; i < count; i++) {
            BlockPos at = ring(c, i * 360.0 / count, (int) (c.rx() * 0.72));
            if (at == null) continue;
            int top = roof(at) - 1;
            if (top - at.getY() > 4) put(at.getX(), top, at.getZ(), DenBlocks.TORN_STANDARD.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ())));
        }
    }

    // ---------------------------------------------------------------- Pyrehold

    private void pyreRoom(Cave c) {
        BlockState brick = DenBlocks.PYRE_BRICK.get().defaultBlockState(), trim = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), lamp = DenBlocks.BRAND_LAMP.get().defaultBlockState(), pane = DenBlocks.EMBER_PANE.get().defaultBlockState();
        band(c, 1, trim, 1);
        windows(c, pane, 3, 6, 9);
        flags(c);
        int q = (int) (c.rx() * 0.62);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) pillar(c.x() + sx * q, c.z() + sz * q, c.floor() + 1, brick, trim, lamp);
        int r = Math.max(4, (int) (Math.min(c.rx(), c.rz()) * 0.4));
        for (int k = 0; k < r * 8; k++) hallTile(c, k * Math.PI * 2 / (r * 8), r, pane);
        for (int k = 0; k < r * 8; k++) hallTile(c, k * Math.PI * 2 / (r * 8), r + 1, trim);
        double turn = random.nextInt(90);
        for (int k = 0; k < 4; k++) candles(c, ring(c, turn + k * 90, c.rx() - 3));
        for (int k = 0; k < 10; k++) if (random.nextInt(4) > 0) onWall(c, k * 36 + 18, 4, DenBlocks.PYRE_BANNER.get().defaultBlockState());
        for (int i = 0, n = 2 + random.nextInt(3); i < n; i++) cage(spot(c, 0.3, 0.75));
    }

    /**
     * Izkarath's court: a ring of pillars, a seven-pointed brand burning in the floor, tall windows with the fire behind
     * them, cages over everything, and his seat on five steps between two horns of black stone.
     */
    private void pyreCourt(Cave c) {
        BlockState brick = DenBlocks.PYRE_BRICK.get().defaultBlockState(), trim = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), lamp = DenBlocks.BRAND_LAMP.get().defaultBlockState(), pane = DenBlocks.EMBER_PANE.get().defaultBlockState();
        band(c, 1, trim, 1);
        band(c, 2, trim, 2);
        windows(c, pane, 4, 11, 11);
        flags(c);
        int star = Math.min(16, c.rx() - 8);
        for (int k = 0; k < 7; k++) {
            double a = k * Math.PI * 2 / 7, b = (k + 3) * Math.PI * 2 / 7;
            for (double f = 0; f <= 1; f += 0.02) tile(c.x() + (int) Math.round((Math.cos(a) * (1 - f) + Math.cos(b) * f) * star), c.z() + (int) Math.round((Math.sin(a) * (1 - f) + Math.sin(b) * f) * star), c.floor() + 1, pane);
        }
        for (int k = 0; k < star * 9; k++) for (int w = 0; w < 2; w++) hallTile(c, k * Math.PI * 2 / (star * 9), star + w, w == 0 ? pane : trim);
        for (int k = 0; k < 14; k++) {
            BlockPos at = ring(c, k * 360.0 / 14 + 12.8, c.rx() - 4);
            if (at != null && !nearExit(c, at) && at.getX() > c.x() - c.rx() + 9) pillar(at.getX(), at.getZ(), at.getY(), brick, trim, lamp);
        }
        int x0 = c.x() - c.rx() + 4, y0 = c.floor() + 1;
        for (int dx = -1; dx <= 9; dx++) for (int dz = -7; dz <= 7; dz++) {
            int high = dx < 2 ? 4 : 5 - (dx + 1) / 2;
            if (high <= 0 || Math.abs(dz) > 7 - Math.max(0, dx - 4) / 2) continue;
            for (int y = 0; y < high; y++) {
                boolean edge = y == high - 1 && dx >= 2 && dx % 2 == 0 && Math.abs(dz) < 6;
                over(x0 + dx, y0 + y, c.z() + dz, edge ? Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.WEST) : y == high - 1 ? DenBlocks.PYRE_TILE.get().defaultBlockState() : brick);
            }
        }
        over(x0, y0 + 4, c.z(), DenBlocks.PYRE_THRONE.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        for (int dz = -4; dz <= 4; dz++) for (int dy = 4; dy < 13 - Math.abs(dz); dy++) over(x0 - 1, y0 + dy, c.z() + dz, dy > 5 && Math.abs(dz) < 2 && dy < 11 ? pane : trim);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 26; i++) {                                 // the horns curl up and back in over the seat
                double a = i / 25.0 * 2.5;
                int hz = c.z() + s * (int) Math.round(3 + Math.sin(a) * 6), hy = y0 + 4 + (int) Math.round((1 - Math.cos(a)) * 6);
                over(x0, hy, hz, i > 21 ? lamp : trim);
                if (i < 14) over(x0 + 1, hy, hz, trim);
            }
            over(x0 + 1, y0 + 4, c.z() + s * 2, DenBlocks.HORN_CANDELABRA.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        }
        for (int k = 0; k < 12; k++) if (k % 3 != 0) candles(c, ring(c, k * 30, c.rx() - 7));
        for (int k = 0; k < 28; k++) onWall(c, k * 360.0 / 28 + 6, k % 2 == 0 ? 5 : 8, DenBlocks.PYRE_BANNER.get().defaultBlockState());
        for (int k = 0; k < 11; k++) cage(ring(c, k * 33 + 9, (int) (c.rx() * 0.66)));
    }

    /** The steps of a stair, a lamp in the wall side every few blocks and somebody in a cage over the middle of it. */
    private void pyreStair(List<Step> way, int w) {
        for (Step s : way) {
            Direction up = Direction.getNearest(s.dx, 0, s.dz), over = up.getAxis() == Direction.Axis.X ? Direction.getNearest(0, 0, s.dz) : Direction.getNearest(s.dx, 0, 0);
            for (double side = -w - 1; side <= w + 1; side += 0.5) {
                int x = (int) Math.round(s.x - s.dz * side), z = (int) Math.round(s.z + s.dx * side), y = GateDungeonArena.floorAt(g, x, z, s.floor);
                if (y == Integer.MIN_VALUE) continue;
                for (Direction d : new Direction[]{up, over}) {                  // the second for a stair that runs askew
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (d == over && Math.abs(up.getAxis() == Direction.Axis.X ? s.dz : s.dx) < 0.2 || !g.solid(nx, y, nz) || g.solid(nx, y + 1, nz)) continue;
                    put(x, y, z, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, d));
                    break;
                }
            }
        }
        for (int i = 3; i < way.size(); i += 5) for (int k = -1; k <= 1; k += 2) tileBeside(way.get(i), k * (w - 1.2), DenBlocks.BRAND_LAMP.get().defaultBlockState());
    }

    /** The horned ring on every other flag of every third row. */
    private void flags(Cave c) {
        int r = (int) (c.reach() * 1.2);
        for (int x = c.x() - r; x <= c.x() + r; x++) for (int z = c.z() - r; z <= c.z() + r; z++) {
            if (Math.floorMod(x, 3) == 0 && Math.floorMod(z, 3) == 0 && g.air(x, c.floor() + 1, z)) tile(x, z, c.floor() + 1, DenBlocks.PYRE_TILE.get().defaultBlockState());
        }
    }

    /** Tall panes set into the wall, two wide, every {@code step} blocks. */
    private void windows(Cave c, BlockState pane, int from, int to, int step) {
        skin(c, (x, y, z) -> y >= c.floor() + from && y <= c.floor() + to && Math.floorMod(x + z, step) < 2 ? pane : null);
    }

    private void candles(Cave c, @Nullable BlockPos at) {
        if (at != null) floorPut(at.getX(), at.getZ(), at.getY(), DenBlocks.HORN_CANDELABRA.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(c.x() - at.getX(), 0, c.z() - at.getZ())));
    }

    /** Against the wall in direction {@code degrees}, facing into the room. */
    private void onWall(Cave c, double degrees, int up, BlockState s) {
        double a = Math.toRadians(degrees), dx = Math.cos(a), dz = Math.sin(a);
        Direction out = Direction.getNearest(dx, 0, dz);
        int y = c.floor() + up;
        for (double r = c.reach() * 0.5; r < c.reach() * 1.4; r += 0.5) {
            int x = c.x() + (int) Math.round(dx * r), z = c.z() + (int) Math.round(dz * r);
            if (!g.solid(x + out.getStepX(), y, z + out.getStepZ())) continue;
            put(x, y, z, s.setValue(HorizontalDirectionalBlock.FACING, out.getOpposite()));
            return;
        }
    }

    /** A cage on a chain, never lower than a tall demon can walk under. */
    private void cage(@Nullable BlockPos at) {
        if (at == null) return;
        int top = roof(at), low = at.getY() + 5;
        if (top - low < 2 || !g.solid(at.getX(), top, at.getZ())) return;
        int hang = Math.max(low, top - 3 - random.nextInt(5));
        for (int y = hang + 1; y < top; y++) put(at.getX(), y, at.getZ(), Blocks.CHAIN.defaultBlockState());
        put(at.getX(), hang, at.getZ(), DenBlocks.DEBTOR_CAGE.get().defaultBlockState());
    }

    // ---------------------------------------------------------------- shared shapes

    private static boolean nearExit(Cave c, BlockPos at) { return Math.abs(at.getX() - c.x()) < 7; }

    /** Swaps the floor under the first free cell at (x, z) for {@code s}; never the rock under something placed there. */
    private void tile(int x, int z, int nearY, BlockState s) {
        int y = GateDungeonArena.floorAt(g, x, z, nearY);
        if (y != Integer.MIN_VALUE && g.get(x, y - 1, z) == 2) level.setBlock(p.set(x, y - 1, z), s, FLAGS);
    }

    /** A square column with a broad foot and head and a lamp set into its shaft. */
    private void pillar(int x, int z, int nearY, BlockState shaft, BlockState trim, BlockState lamp) {
        int y0 = GateDungeonArena.floorAt(g, x, z, nearY);
        if (y0 == Integer.MIN_VALUE) return;
        int top = roof(new BlockPos(x, y0, z)) - 1;
        for (int y = y0; y <= top; y++) {
            put(x, y, z, y == y0 + 3 ? lamp : (y - y0) % 5 == 1 ? trim : shaft);
            if (y != y0 && y != top) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) put(x + dx, y, z + dz, trim);
        }
    }

    private interface Skin { @Nullable BlockState at(int x, int y, int z); }

    /** Repaints the wall cells of a room that can be seen from inside it. */
    private void skin(Cave c, Skin paint) {
        int r = (int) (c.reach() * 1.2) + 2;
        for (int x = c.x() - r; x <= c.x() + r; x++) for (int z = c.z() - r; z <= c.z() + r; z++) for (int y = c.floor() + 1; y <= c.floor() + c.h(); y++) {
            if (g.get(x, y, z) != 2 || !(g.air(x + 1, y, z) || g.air(x - 1, y, z) || g.air(x, y, z + 1) || g.air(x, y, z - 1))) continue;
            BlockState s = paint.at(x, y, z);
            if (s != null) level.setBlock(p.set(x, y, z), s, FLAGS);
        }
    }

    /** A course of {@code s} round the room, {@code up} blocks above its floor, one block in {@code step}. */
    private void band(Cave c, int up, BlockState s, int step) {
        skin(c, (x, y, z) -> y == c.floor() + up && Math.floorMod(x + z, step) == 0 ? s : null);
    }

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
