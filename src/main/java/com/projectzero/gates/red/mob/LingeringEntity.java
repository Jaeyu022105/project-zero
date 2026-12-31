package com.projectzero.gates.red.mob;

import com.projectzero.wave.WaveActionState;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * The Lingering (the Quiet After, §29f): the last memory of whoever lived there. She stands at the edge of what one
 * hunter sees and is gone when they turn round. Only somebody who stops moving hears her.
 */
public class LingeringEntity extends PathfinderMob implements WaveAnimated {
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(LingeringEntity.class, EntityDataSerializers.INT);
    /** Ticks a hunter has to stand still before she comes. */
    private static final int STILL_TICKS = 70;
    private static final int STAYS = 20 * 45;

    private final WaveActionState actions = new WaveActionState(this, DATA_ACTION);
    private @Nullable UUID watched;
    private @Nullable Vec3 stoodAt;
    private @Nullable Consumer<ServerPlayer> speak;
    private int still, seen, leaving = -1, spoke = -1;

    public LingeringEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        WaveActionState.define(builder, DATA_ACTION);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (actions != null) actions.onSynced(key);
    }

    /** @param words what she does when somebody has stood still long enough */
    public void appearTo(ServerPlayer player, Consumer<ServerPlayer> words) {
        watched = player.getUUID();
        speak = words;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel sl)) return;
        actions.serverTick();
        if (leaving >= 0) {
            if (leaving-- == 0) discard();
            return;
        }
        ServerPlayer p = watched == null ? null : sl.getServer().getPlayerList().getPlayer(watched);
        if (p == null || p.level() != sl || !p.isAlive() || distanceTo(p) > 48 || tickCount > STAYS) {
            leave(sl);
            return;
        }
        double dx = p.getX() - getX(), dz = p.getZ() - getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90F;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;

        still = stoodAt != null && stoodAt.distanceToSqr(p.position()) < 0.01 ? still + 1 : 0;
        stoodAt = p.position();
        if (spoke >= 0) {
            if (++spoke > 130 || spoke > 40 && still == 0) leave(sl);
            return;
        }
        if (still >= STILL_TICKS) {
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 spot = p.position().add(look.scale(2.8));
            sl.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.8, getZ(), 30, 0.3, 0.6, 0.3, 0.01);
            if (sl.noCollision(this, getBoundingBox().move(spot.subtract(position())))) teleportTo(spot.x, spot.y, spot.z);
            sl.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.8, getZ(), 40, 0.4, 0.8, 0.4, 0.01);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 0.7F);
            actions.set(ACT_SALUTE, 40);
            spoke = 0;
            if (speak != null) speak.accept(p);
            return;
        }
        // Looked straight at, or walked up to, she is gone.
        boolean eyes = p.getLookAngle().dot(getEyePosition().subtract(p.getEyePosition()).normalize()) > 0.93 && p.hasLineOfSight(this);
        seen = eyes ? seen + 1 : 0;
        if (seen > 14 || distanceTo(p) < 5) leave(sl);
    }

    private void leave(ServerLevel level) {
        leaving = 12;
        actions.set(ACT_VANISH, 0);
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.8, getZ(), 40, 0.3, 0.7, 0.3, 0.02);
    }

    @Override public int waveAction() { return actions.action(); }
    @Override public float waveActionTime(float partial) { return actions.time(partial); }
    @Override public boolean hurt(DamageSource source, float amount) { return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount); }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity e) {}
    @Override public boolean canBeHitByProjectile() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
}
