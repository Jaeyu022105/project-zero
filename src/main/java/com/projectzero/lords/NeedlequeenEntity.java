package com.projectzero.lords;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenGlobEntity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Needlequeen of the Tsingy: a cliff beast with a tail full of stone spines. It runs up the walls of its slot canyon,
 * hangs there shooting, and drops on whoever stood still.
 */
public class NeedlequeenEntity extends LordEntity {
    private static final EntityDataAccessor<Boolean> CLINGING = SynchedEntityData.defineId(NeedlequeenEntity.class, EntityDataSerializers.BOOLEAN);
    private int cling;
    private @Nullable Vec3 wall;

    public NeedlequeenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, LordRules.Lord.NEEDLEQUEEN, BossEvent.BossBarColor.WHITE);
        addPart("head", 1.9F, 1.8F, 1.1F, 2.6, 2.0);
        addPart("tail", 2.4F, 3.2F, 0.9F, -2.6, 3.4);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(CLINGING, false); }
    /** Hanging on a wall, head up. */
    public boolean clinging() { return entityData.get(CLINGING); }

    @Override protected SoundEvent roar() { return SoundEvents.WARDEN_ROAR; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.POINTED_DRIPSTONE_DRIP_WATER; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 1.35F; }
    @Override protected boolean busy() { return cling > 0 || super.busy(); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "claw_rake" -> "claw";
            case "tail_smash" -> "sting";
            case "spine_volley", "spine_rain" -> "sting";
            case "wall_run" -> "pounce";
            case "tail_whirl" -> "sweep";
            default -> "bite";
        };
    }

    private Vec3 tailTip() { return position().add(facing().scale(-1.2)).add(0, 6.2, 0); }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "tail_smash" -> slamRound(sl, position().add(facing().scale(5)), 3.4, 1.2, 0.9, null);
            case "spine_volley" -> volley(DenGlobEntity.Kind.QUILL, tailTip(), two ? 7 : 5, 9F, 0.6, 1.9F);
            case "spine_rain" -> {
                for (int i = 0; i < (two ? 20 : 13); i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 15;
                    mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.5, 20 + i * 2, 0.8, ParticleTypes.CRIT, null,
                            p -> sl.sendParticles(ParticleTypes.CRIT, p.x, p.y + 2, p.z, 20, 0.2, 2, 0.2, 0.1));
                }
                for (LivingEntity e : foes(position(), 26, 10)) mark(e.position(), 1.7, 22, 0.8, ParticleTypes.CRIT, null, null);
            }
            case "wall_run" -> {
                Vec3 spot = findWall();
                if (spot == null) {
                    volley(DenGlobEntity.Kind.QUILL, tailTip(), 5, 12F, 0.6, 1.9F);
                    return;
                }
                leap(spot, 16, 1.5, l -> {
                    cling = LordRules.CLING_TICKS;
                    setNoGravity(true);
                    entityData.set(CLINGING, true);
                });
            }
            default -> { }
        }
    }

    /** A steep face within reach, high enough to look down from. */
    private @Nullable Vec3 findWall() {
        Vec3 from = position().add(0, 6.5, 0), best = null;
        double bestFar = Double.MAX_VALUE;
        double start = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 16; i++) {
            Vec3 dir = new Vec3(Math.cos(start + i * Math.PI / 8), 0, Math.sin(start + i * Math.PI / 8));
            var hit = level().clip(new ClipContext(from, from.add(dir.scale(LordRules.WALL_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.MISS) continue;
            double far = hit.getLocation().distanceTo(from);
            if (far < 5 || far >= bestFar) continue;
            bestFar = far;
            best = hit.getLocation().subtract(dir.scale(1.9)).add(0, -1.2, 0);
            wall = hit.getLocation();
        }
        return best;
    }

    @Override
    protected void lordTick(ServerLevel level) {
        if (cling <= 0) return;
        cling--;
        LivingEntity t = getTarget();
        setDeltaMovement(Vec3.ZERO);
        if (wall != null) faceTo(wall);
        if (com.projectzero.combat.PoiseService.isStaggered(this) || t == null) {
            letGo();
            return;
        }
        if (cling % 14 == 6) {
            cry(SoundEvents.TRIDENT_THROW.value(), 1.6F, 0.7F);
            volley(DenGlobEntity.Kind.QUILL, position().add(0, 3.5, 0), bossPhase() >= 2 ? 5 : 3, 10F, 0.55, 1.9F);
        }
        if (cling == 0) {
            letGo();
            Vec3 to = t.position();
            mark(to, 3.6, 20, 0, ParticleTypes.CRIT, null, null);
            leap(to, 20, 2.0, l -> slamRound(l, position(), 4.6, 1.3, 1.1, null));
        }
    }

    private void letGo() {
        cling = 0;
        wall = null;
        setNoGravity(false);
        entityData.set(CLINGING, false);
    }

    @Override public void resetFight() { letGo(); super.resetFight(); }
    @Override public void die(DamageSource s) { super.die(s); if (dead) letGo(); }
}
