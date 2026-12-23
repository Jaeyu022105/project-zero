package com.projectzero.den.mob;

import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import com.projectzero.gates.GateRank;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The train of the Lost Line. It waits out its warning unseen, then runs a straight line through everything and is
 * gone. On rails it hits hunters and monsters alike; one that Halvorn calls spares his passengers. Never saved.
 */
public class GhostTrainEntity extends Entity {
    private static final EntityDataAccessor<Boolean> RUNNING = SynchedEntityData.defineId(GhostTrainEntity.class, EntityDataSerializers.BOOLEAN);

    private Vec3 heading = new Vec3(0, 0, 1);
    private int wait = 1;
    private double left;
    private float damage;
    private @Nullable LivingEntity driver;
    private final Set<UUID> hit = new HashSet<>();

    public GhostTrainEntity(EntityType<? extends GhostTrainEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    private static GhostTrainEntity make(Level level, Vec3 from, Vec3 heading, double run, int wait) {
        GhostTrainEntity t = new GhostTrainEntity(DenEntities.GHOST_TRAIN.get(), level);
        t.heading = heading;
        t.left = run;
        t.wait = wait;
        float yaw = (float) (Mth.atan2(-heading.x, heading.z) * Mth.RAD_TO_DEG);
        t.moveTo(from.x, from.y, from.z, yaw, 0);
        return t;
    }

    /** One that follows a run of rails. */
    public static GhostTrainEntity onRails(ServerLevel level, Vec3 from, Direction along, double run, GateRank rank) {
        GhostTrainEntity t = make(level, from, Vec3.atLowerCornerOf(along.getNormal()), run, DenRules.TRAIN_WARNING_TICKS);
        t.damage = DenRules.TRAIN_MIN_DAMAGE + rank.ordinal() * DenRules.TRAIN_DAMAGE_PER_RANK;
        return t;
    }

    /** One that the conductor waves through; it hits for {@code damage} and leaves monsters alone. */
    public static GhostTrainEntity called(LivingEntity driver, Vec3 from, Vec3 heading, double run, int wait, float damage) {
        GhostTrainEntity t = make(driver.level(), from, heading, run, wait);
        t.driver = driver;
        t.damage = damage;
        return t;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(RUNNING, false); }
    public boolean isRunning() { return entityData.get(RUNNING); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        if (driver != null && !driver.isAlive()) { discard(); return; }
        if (wait > 0) {
            warn(sl);
            return;
        }
        double step = Math.min(DenRules.TRAIN_SPEED, left);
        AABB swept = carBox().expandTowards(heading.scale(step));
        setPos(position().add(heading.scale(step)));
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, swept)) strike(sl, e);
        if (tickCount % 2 == 0) sl.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1.2, getZ(), 4, 0.9, 0.8, 0.9, 0.02);
        if (tickCount % 6 == 0) playSound(SoundEvents.MINECART_RIDING, 2.0F, 0.7F);
        if ((left -= step) <= 0.01) discard();
    }

    private void warn(ServerLevel level) {
        if (wait % 4 == 0) for (double d = 0; d < left; d += 2) {
            Vec3 p = position().add(heading.scale(d));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y + 0.15, p.z, 1, 0.5, 0, 0.5, 0.0);
        }
        if (wait % 10 == 0) level.playSound(null, getX() + heading.x * left / 2, getY(), getZ() + heading.z * left / 2, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 1.5F, 0.6F);
        if (--wait > 0) return;
        entityData.set(RUNNING, true);
        level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.4F, 0.5F);
    }

    private AABB carBox() {
        double half = DenRules.TRAIN_HALF_WIDTH, nose = DenRules.TRAIN_HALF_LENGTH;
        double x = half + Math.abs(heading.x) * (nose - half), z = half + Math.abs(heading.z) * (nose - half);
        return new AABB(getX() - x, getY() - 0.2, getZ() - z, getX() + x, getY() + 2.6, getZ() + z);
    }

    private void strike(ServerLevel level, LivingEntity e) {
        if (!e.isAlive() || e.isSpectator() || e instanceof Player p && p.isCreative()) return;
        if (driver != null && DenBossEntity.sameSide(driver, e)) return;
        // The box is square to the world; the train may not be.
        Vec3 off = e.position().subtract(position());
        if (Math.abs(off.x * heading.z - off.z * heading.x) > DenRules.TRAIN_HALF_WIDTH + e.getBbWidth() * 0.5 || !hit.add(e.getUUID())) return;
        float amount = damage;
        if (driver == null) {
            boolean mob = e instanceof Mob;
            float share = !mob ? DenRules.TRAIN_PLAYER_RATIO : e.getMaxHealth() > DenRules.TRAP_BIG_HEALTH ? DenRules.TRAP_BIG_RATIO : DenRules.TRAIN_MOB_RATIO;
            amount = Math.max(damage, e.getMaxHealth() * share);
            Player by = mob ? level.getNearestPlayer(e, DenRules.TRAP_CREDIT_RANGE) : null;
            if (by != null) e.setLastHurtByPlayer(by);                       // led in front of it: the hunter's kill
        }
        if (!e.hurt(driver == null ? damageSources().flyIntoWall() : damageSources().mobAttack(driver), amount)) return;
        double side = off.x * heading.z - off.z * heading.x >= 0 ? 1 : -1;
        e.setDeltaMovement(heading.x * 0.5 + heading.z * side * 0.9, 0.5, heading.z * 0.5 - heading.x * side * 0.9);
        e.hurtMarked = true;
        level.playSound(null, e.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8F, 0.6F);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
