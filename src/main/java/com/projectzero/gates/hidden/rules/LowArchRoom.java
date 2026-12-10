package com.projectzero.gates.hidden.rules;

import com.projectzero.gates.hidden.HiddenDungeonRules;
import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Rule Room 3: **The Low Arch** (`low_arch`, DESIGN-DOCUMENT.md §9).
 * A stone arch at the far end of the hall is sealed by a heavy stone slab. It lifts only while
 * every living player in the room crouches facing the arch for 3 continuous seconds (60 ticks).
 * Standing upright near the arch while it lifts throws you back and resets the slab.
 */
public final class LowArchRoom implements HiddenRuleRoom {
    public static final String ID = "low_arch";

    @Override
    public String id() { return ID; }

    @Override
    public String crypticLineKey() { return "hidden.projectzero.room.low_arch.cryptic"; }

    @Override
    public int length() { return 22; }

    /** TODO(claude-art): restyle The Low Arch lintel, carved side piers, and descending stone slab. */
    @Override
    public void buildInterior(ServerLevel level, BlockPos entryFloor, int halfWidth, int height, boolean kneelingCourt) {
        int cx = entryFloor.getX();
        int fy = entryFloor.getY();
        int zEnd = entryFloor.getZ() + length() - 1;
        BlockState archFrame = kneelingCourt ? Blocks.POLISHED_DIORITE.defaultBlockState() : Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState slab = Blocks.POLISHED_DEEPSLATE.defaultBlockState();

        // Low carved arch piers & heavy lintel across the exit wall (passage is 3 wide x 4 tall)
        for (int dx = -halfWidth; dx <= halfWidth; dx++) {
            for (int dy = 1; dy <= height - 1; dy++) {
                boolean opening = Math.abs(dx) <= 1 && dy <= 4;
                if (opening) {
                    level.setBlock(new BlockPos(cx + dx, fy + dy, zEnd), slab, 2);
                } else {
                    level.setBlock(new BlockPos(cx + dx, fy + dy, zEnd),
                            (Math.abs(dx) == 2 || dy == 5) ? archFrame : ModBlocks.RIFT_SEAL.get().defaultBlockState(), 2);
                }
            }
        }
        // Subtle floor runner leading up to the arch
        for (int dz = 2; dz < length() - 2; dz++) {
            level.setBlock(new BlockPos(cx, fy, entryFloor.getZ() + dz), archFrame, 2);
        }
    }

    @Override
    public void tick(ServerLevel level, HiddenDungeonSavedData.HiddenSection section,
                     HiddenDungeonSavedData.RoomInstance room, List<ServerPlayer> playersInside) {
        if (room.unlocked) return;

        int cx = room.exitFloor.getX();
        int fy = room.exitFloor.getY();
        int zArch = room.exitFloor.getZ() - 1;

        List<ServerPlayer> living = playersInside.stream()
                .filter(p -> p.isAlive() && !p.isSpectator())
                .toList();
        if (living.isEmpty()) return;

        boolean allCrouchingFacing = true;
        for (ServerPlayer p : living) {
            Vec3 look = p.getLookAngle();
            double horizLen = Math.hypot(look.x, look.z);
            double dotZ = horizLen > 1.0E-4 ? look.z / horizLen : 0.0;
            boolean facingArch = dotZ >= HiddenDungeonRules.LOW_ARCH_FACE_DOT;
            boolean crouching = p.isCrouching();

            // Standing upright close to the arch while it is lifting throws the player back!
            if (!crouching && room.progressTicks > 10 && Math.abs(p.getZ() - zArch) <= 5.5) {
                p.setDeltaMovement(0.0, 0.35, -HiddenDungeonRules.LOW_ARCH_KNOCKBACK);
                p.hurtMarked = true;
                p.hurt(level.damageSources().flyIntoWall(), 4.0F);
                level.playSound(null, cx, fy + 2, zArch, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.3F, 0.55F);
                level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.0, p.getZ(), 14, 0.5, 0.4, 0.5, 0.08);
                setSlabOpenRows(level, cx, fy, zArch, 0);
                room.progressTicks = 0;
                return;
            }
            if (!crouching || !facingArch) {
                allCrouchingFacing = false;
            }
        }

        if (allCrouchingFacing) {
            room.progressTicks++;
            int rowsLifted = Math.min(4, (room.progressTicks * 4) / HiddenDungeonRules.LOW_ARCH_CROUCH_TICKS);
            setSlabOpenRows(level, cx, fy, zArch, rowsLifted);
            if (room.progressTicks % 12 == 0) {
                level.playSound(null, cx, fy + 2, zArch, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.1F, 0.6F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
                        cx + 0.5, fy + 1.5, zArch - 0.5, 10, 1.1, 0.4, 0.2, 0.08);
            }
            if (room.progressTicks >= HiddenDungeonRules.LOW_ARCH_CROUCH_TICKS) {
                room.unlocked = true;
                setSlabOpenRows(level, cx, fy, zArch, 4);
                level.playSound(null, cx, fy + 2, zArch, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.3F, 0.55F);
                HiddenDungeonSavedData.get(level).setDirty();
            }
        } else if (room.progressTicks > 0) {
            room.progressTicks = Math.max(0, room.progressTicks - 2);
            int rowsLifted = Math.min(3, (room.progressTicks * 4) / HiddenDungeonRules.LOW_ARCH_CROUCH_TICKS);
            setSlabOpenRows(level, cx, fy, zArch, rowsLifted);
        }
    }

    public static void setSlabOpenRows(ServerLevel level, int cx, int fy, int zArch, int openRows) {
        BlockState slab = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (int dy = 1; dy <= 4; dy++) {
            BlockState st = dy <= openRows ? Blocks.AIR.defaultBlockState() : slab;
            for (int dx = -1; dx <= 1; dx++) {
                level.setBlock(new BlockPos(cx + dx, fy + dy, zArch), st, 3);
            }
        }
    }
}
