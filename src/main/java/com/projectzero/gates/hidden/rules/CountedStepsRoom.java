package com.projectzero.gates.hidden.rules;

import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Rule room: the **Counted Steps** ({@code counted_steps}, DESIGN-DOCUMENT.md §9). The floor is nine rows of slabs, and
 * one slab in each row will carry somebody. Every few seconds the right way lights up from the near end to the far one;
 * between that the floor looks the same everywhere. A wrong slab bites and throws whoever stood on it back to the start.
 * Once anybody has crossed, the way stays lit for the others.
 */
public final class CountedStepsRoom implements HiddenRuleRoom {
    public static final String ID = "counted_steps";
    private static final int ROWS = 9, DEPTH = 2, FIRST = 3;
    /** Where the five columns of slabs begin, and where the last one ends. */
    private static final int[] COLUMNS = {-6, -3, -1, 2, 4, 7};
    private static final int CYCLE = 170, STEP = 7, GLOW = 24;
    private static final float DAMAGE = 5F;

    @Override public String id() { return ID; }
    @Override public String crypticLineKey() { return "hidden.projectzero.room.counted_steps.cryptic"; }
    @Override public int length() { return FIRST + ROWS * DEPTH + 3; }

    @Override
    public void buildInterior(ServerLevel level, BlockPos entry, int halfWidth, int height, boolean kneelingCourt) {
        BlockState curb = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
        for (int row = 0; row < ROWS; row++) for (int c = 0; c < 5; c++) paint(level, entry, row, c, false);
        for (int dx = -(halfWidth - 1); dx <= halfWidth - 1; dx++) {
            level.setBlock(entry.offset(dx, 0, FIRST - 1), curb, 2);
            level.setBlock(entry.offset(dx, 0, FIRST + ROWS * DEPTH), curb, 2);
        }
        // Stone tally posts between the lamps: one notch more at each row.
        for (int dz = FIRST; dz < FIRST + ROWS * DEPTH; dz += 6) for (int side : new int[]{-1, 1}) {
            level.setBlock(entry.offset(side * halfWidth, 2, dz), Blocks.CHISELED_TUFF_BRICKS.defaultBlockState(), 2);
            level.setBlock(entry.offset(side * halfWidth, 4, dz), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
    }

    private static void paint(ServerLevel level, BlockPos entry, int row, int column, boolean lit) {
        BlockState plain = (row + column) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState st = lit ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : plain;
        for (int dx = COLUMNS[column]; dx < COLUMNS[column + 1]; dx++) for (int d = 0; d < DEPTH; d++) {
            BlockPos p = entry.offset(dx, 0, FIRST + row * DEPTH + d);
            if (level.getBlockState(p) != st) level.setBlock(p, st, 2);
        }
    }

    /** The one way through, the same for as long as the room stands. Neighbouring rows are never more than a column apart. */
    private static int[] way(HiddenDungeonSavedData.RoomInstance room, int slot) {
        RandomSource r = RandomSource.create(slot * 7919L + room.entryFloor.getZ());
        int[] out = new int[ROWS];
        int c = r.nextInt(5);
        for (int i = 0; i < ROWS; i++) {
            out[i] = c;
            int next = c + r.nextInt(3) - 1;
            c = next < 0 ? 1 : next > 4 ? 3 : next;
        }
        return out;
    }

    private static int column(double dx) {
        for (int c = 4; c > 0; c--) if (dx >= COLUMNS[c]) return c;
        return 0;
    }

    @Override
    public void tick(ServerLevel level, HiddenDungeonSavedData.HiddenSection section, HiddenDungeonSavedData.RoomInstance room, List<ServerPlayer> playersInside) {
        if (room.unlocked) return;
        int[] way = way(room, section.slot);
        int t = room.progressTicks++ % CYCLE;
        for (int row = 0; row < ROWS; row++) {
            if (t == row * STEP) {
                paint(level, room.entryFloor, row, way[row], true);
                level.playSound(null, room.entryFloor.offset(0, 1, FIRST + row * DEPTH), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1F, 0.8F + row * 0.08F);
            } else if (t == row * STEP + GLOW) {
                paint(level, room.entryFloor, row, way[row], false);
            }
        }
        for (ServerPlayer p : playersInside) {
            if (!p.isAlive() || p.isCreative() || p.isSpectator()) continue;
            double dz = p.getZ() - room.entryFloor.getZ() - FIRST;
            if (dz >= ROWS * DEPTH + 1) {
                for (int row = 0; row < ROWS; row++) paint(level, room.entryFloor, row, way[row], true);
                room.unlocked = true;
                HiddenDungeonSavedData.get(level).setDirty();
                level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2F, 1.2F);
                return;
            }
            if (dz < 0 || dz >= ROWS * DEPTH || p.getY() > room.entryFloor.getY() + 1.1) continue;
            int row = (int) (dz / DEPTH), column = column(p.getX() - room.entryFloor.getX());
            if (column == way[row]) continue;
            Vec3 at = p.position();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), at.x, at.y + 0.1, at.z, 40, 0.8, 0.2, 0.6, 0.15);
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.6, at.z, 12, 0.4, 0.5, 0.4, 0.04);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
            p.hurt(level.damageSources().magic(), DAMAGE);
            if (!p.isAlive()) continue;
            p.teleportTo(room.entryFloor.getX() + 0.5, room.entryFloor.getY() + 1, room.entryFloor.getZ() + 0.8);
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;
        }
    }
}
