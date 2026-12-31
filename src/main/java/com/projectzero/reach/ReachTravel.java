package com.projectzero.reach;

import com.projectzero.fx.GroundRipple;
import com.projectzero.reach.world.ReachMap;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;

/** Into the hidden realms and out again. */
public final class ReachTravel {
    private ReachTravel() {}

    /** On a player who is still falling into the Under Reach. */
    static final String FALLING = "pz_reach_falling";
    private static final String HOME = "home";

    /** A plane or a person arrives the hard way. {@code dest} is where the flight was bound for; the way home leads there. */
    public static void crash(ServerPlayer p, Realm realm, CompoundTag dest) {
        if (!dest.isEmpty()) ReachProgress.data(p).put(HOME, dest.copy());
        enter(p, realm);
    }

    /** To the place where people arrive in a realm. */
    public static void enter(ServerPlayer p, Realm realm) {
        ServerLevel to = p.server.getLevel(realm.level);
        if (to == null) return;
        if (p.getVehicle() != null) p.stopRiding();
        ReachMap.Site s = ReachMap.arrival(realm);
        if (realm == Realm.UPPER) {
            int k = Math.floorMod(p.getId(), 5);
            BlockPos at = new BlockPos(s.x() + 9 + k, s.y() + 1, s.z() - 14 - k % 2 * 2);
            to.getChunk(at.getX() >> 4, at.getZ() >> 4);
            p.teleportTo(to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 60F, 8F);
            p.setHealth(Math.max(1, p.getHealth() * 0.6F));
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
        } else {
            to.getChunk(s.x() >> 4, s.z() >> 4);
            p.getPersistentData().putBoolean(FALLING, true);
            p.teleportTo(to, s.x() + 0.5 + p.getRandom().nextInt(5) - 2, s.y() + 62, s.z() + 0.5 + p.getRandom().nextInt(5) - 2, p.getYRot(), 60F);
        }
        p.setDeltaMovement(0, 0, 0);
        p.resetFallDistance();
        boolean first = ReachProgress.arrive(p, realm);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.reach.arrive." + realm.id + (first ? "" : ".again")));
    }

    /** The end of the fall: a crater, and less left of whoever made it. */
    static void tickFall(ServerPlayer p) {
        if (!p.getPersistentData().getBoolean(FALLING)) return;
        p.resetFallDistance();
        ServerLevel l = p.serverLevel();
        l.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 3, 0.2, 0.4, 0.2, 0.02);
        if (!p.onGround() && !p.isInWater() && !p.isInLava()) return;
        p.getPersistentData().remove(FALLING);
        p.setHealth(Math.max(1, p.getHealth() * 0.45F));
        GroundRipple.send(l, p.position(), 10);
        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 0.6F);
        l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.getX(), p.getY() + 0.3, p.getZ(), 60, 2, 0.4, 2, 0.03);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, false));
    }

    /** Back to the world the flight left: out of the sky over it, or up out of its ground. */
    public static void goHome(ServerPlayer p, Realm from) {
        CompoundTag home = ReachProgress.data(p).getCompound(HOME);
        ResourceLocation id = home.isEmpty() ? null : ResourceLocation.tryParse(home.getString("Level"));
        ServerLevel to = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        BlockPos at;
        if (to == null) {
            to = p.server.overworld();
            at = p.getRespawnPosition() != null && p.getRespawnDimension().equals(to.dimension()) ? p.getRespawnPosition() : to.getSharedSpawnPos();
        } else at = BlockPos.of(home.getLong("Pos"));
        to.getChunk(at.getX() >> 4, at.getZ() >> 4);
        if (p.getVehicle() != null) p.stopRiding();
        int ground = to.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
        p.resetFallDistance();
        if (from == Realm.UPPER) {
            p.teleportTo(to, at.getX() + 0.5, Math.min(to.getMaxBuildHeight() - 6, ground + 140), at.getZ() + 0.5, p.getYRot(), 40F);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60, 0, false, false));
        } else {
            p.teleportTo(to, at.getX() + 0.5, ground + 0.5, at.getZ() + 0.5, p.getYRot(), -10F);
            p.setDeltaMovement(0, 0.9, 0);
            p.hurtMarked = true;
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 6, 0, false, false));
            to.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.getX() + 0.5, ground + 0.5, at.getZ() + 0.5, 50, 1, 0.5, 1, 0.05);
            to.playSound(null, at.getX(), ground, at.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.4F, 0.6F);
        }
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.reach.home." + from.id));
    }
}
