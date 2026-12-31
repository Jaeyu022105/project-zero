package com.projectzero.gates.hidden.rules;

import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.skills.SkillFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rule room: the **Last Light** ({@code last_light}, DESIGN-DOCUMENT.md §9). The hall is black, and one light goes through
 * it at its own pace, from side to side and with a rest here and there. Whoever is in the dark for more than a moment is
 * eaten at by it. When nobody walks with the light, it goes back to wait at the door.
 */
public final class LastLightRoom implements HiddenRuleRoom {
    public static final String ID = "last_light";
    private static final int SAFE = 3, WALK = 640, GRACE = 30, ALONE = 80;
    private static final double RADIUS = 2.9;
    private static final float DAMAGE = 3F;
    /** Ticks each player has spent in the dark, and each room's light without company. */
    private static final Map<UUID, Integer> DARK = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Integer> LEFT = new ConcurrentHashMap<>();

    public static void clearCaches() {
        DARK.clear();
        LEFT.clear();
    }

    @Override public String id() { return ID; }
    @Override public String crypticLineKey() { return "hidden.projectzero.room.last_light.cryptic"; }
    @Override public int length() { return 28; }

    @Override
    public void buildInterior(ServerLevel level, BlockPos entry, int halfWidth, int height, boolean kneelingCourt) {
        for (int dz = SAFE; dz < length() - SAFE; dz++) for (int dx = -(halfWidth - 1); dx <= halfWidth - 1; dx++) {
            BlockState st = Math.floorMod(dx * 7 + dz * 13, 11) < 2 ? Blocks.SCULK.defaultBlockState() : Math.floorMod(dx + dz, 2) == 0 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            level.setBlock(entry.offset(dx, 0, dz), st, 2);
        }
        // Dead lamps that nobody will light again: a chain and an empty bracket.
        for (int dz = 6; dz < length() - 4; dz += 8) for (int side : new int[]{-1, 1}) {
            for (int dy = height - 1; dy >= height - 3; dy--) level.setBlock(entry.offset(side * 4, dy, dz), Blocks.CHAIN.defaultBlockState(), 2);
            level.setBlock(entry.offset(side * 4, height - 4, dz), Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState(), 2);
        }
        for (int dz : new int[]{1, length() - 2}) for (int side : new int[]{-1, 1}) {
            level.setBlock(entry.offset(side * halfWidth, 4, dz), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
    }

    /** Where the light is after {@code t} ticks of walking. It stands still for a while on every fourth part of the way. */
    private static Vec3 light(HiddenDungeonSavedData.RoomInstance room, int t, int length) {
        double part = Math.min(t, WALK) / (WALK / 4.0), whole = Math.floor(part), in = Math.min(1, (part - whole) / 0.78);
        double along = Math.min(1, (whole + in) / 4);
        return new Vec3(room.entryFloor.getX() + 0.5 + Math.sin(along * Math.PI * 3.5) * 3.6, room.entryFloor.getY() + 2.6,
                room.entryFloor.getZ() + SAFE + 0.5 + along * (length - SAFE * 2 - 1));
    }

    @Override
    public void tick(ServerLevel level, HiddenDungeonSavedData.HiddenSection section, HiddenDungeonSavedData.RoomInstance room, List<ServerPlayer> playersInside) {
        if (room.unlocked) return;
        Vec3 light = light(room, room.progressTicks, length());
        boolean company = false;
        for (ServerPlayer p : playersInside) {
            if (!p.isAlive() || p.isSpectator()) continue;
            boolean lit = Math.hypot(p.getX() - light.x, p.getZ() - light.z) <= RADIUS;
            company |= lit;
            double dz = p.getZ() - room.entryFloor.getZ();
            if (lit || p.isCreative() || dz < SAFE || dz > length() - SAFE) {
                DARK.remove(p.getUUID());
                continue;
            }
            int dark = DARK.merge(p.getUUID(), 1, Integer::sum);
            if (dark == GRACE / 2) level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.4F, 1.2F);
            if (dark < GRACE || (dark - GRACE) % 16 != 0) continue;
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false));
            p.hurt(level.damageSources().magic(), DAMAGE);
            level.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 1, p.getZ(), 14, 0.4, 0.7, 0.4, 0.02);
            level.playSound(null, p.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
        int before = room.progressTicks;
        if (company) {
            LEFT.remove(room.entryFloor);
            room.progressTicks++;
        } else if (room.progressTicks > 0 && LEFT.merge(room.entryFloor, 1, Integer::sum) > ALONE) {
            room.progressTicks = Math.max(0, room.progressTicks - 6);
        }
        show(level, room, light, before);
        if (room.progressTicks >= WALK) {
            // The light goes out over the far door, and the hall has nothing left to guard.
            room.unlocked = true;
            HiddenDungeonSavedData.get(level).setDirty();
            level.playSound(null, light.x, light.y, light.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4F, 1.4F);
            for (int dz = SAFE; dz < length(); dz += 5) level.setBlock(room.entryFloor.offset(0, 6, dz), lamp(), 2);
        }
    }

    private static BlockState lamp() { return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12); }

    private void show(ServerLevel level, HiddenDungeonSavedData.RoomInstance room, Vec3 light, int t) {
        BlockPos now = BlockPos.containing(light), old = BlockPos.containing(light(room, room.progressTicks, length()));
        if (!now.equals(old) || level.getBlockState(now).isAir()) {
            if (level.getBlockState(now).is(Blocks.LIGHT)) level.setBlock(now, Blocks.AIR.defaultBlockState(), 3);
            if (level.getBlockState(old).isAir()) level.setBlock(old, lamp(), 3);
        }
        level.sendParticles(ParticleTypes.END_ROD, light.x, light.y, light.z, 2, 0.08, 0.08, 0.08, 0.004);
        level.sendParticles(SkillFx.dust(0xFFE9B0, 2.2F), light.x, light.y, light.z, 3, 0.16, 0.16, 0.16, 0);
        if (level.getGameTime() % 5 == 0) SkillFx.ring(level, new Vec3(light.x, room.entryFloor.getY() + 1.08, light.z), RADIUS, SkillFx.dust(0xFFD98A, 1.1F));
        if (level.getGameTime() % 30 == 0) level.playSound(null, light.x, light.y, light.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.6F);
    }
}
