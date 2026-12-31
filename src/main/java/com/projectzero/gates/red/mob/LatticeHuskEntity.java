package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Lattice Husk (the Underside, §28b): one of the people of the grey city, hollowed out and strung up. It rakes with the
 * hooks it has for fingers, drags whoever keeps their distance, and lets its own cable throw it down on top of them.
 * When a lamp has found somebody, husks are let down from the city overhead ({@link #comeDown}).
 */
public class LatticeHuskEntity extends WaveHostile implements Hung {
    public static final String MOB_KEY = "lattice_husk";
    private static final EntityDataAccessor<Boolean> DATA_LOWERED = SynchedEntityData.defineId(LatticeHuskEntity.class, EntityDataSerializers.BOOLEAN);
    private int lowering;

    public LatticeHuskEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 14); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(RedMobRules.HUSK_HEALTH, RedMobRules.HUSK_ATTACK, RedMobRules.HUSK_SPEED, 28)
                .add(Attributes.ARMOR, RedMobRules.HUSK_ARMOR).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOWERED, false);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 2.4, true); }
    @Override protected String styleFor(String id) { return id.equals("hook_pull") ? "haul" : id.equals("drop_slam") ? "slam" : "claw"; }
    @Override protected boolean canFightNow() { return !isLowered(); }
    @Override protected boolean canWanderNow() { return !isLowered(); }

    /** True while it is still on its way down the cable. */
    public boolean isLowered() { return entityData.get(DATA_LOWERED); }

    /** Lifts it up to {@code blocks} into the air, as far as there is room, and lets it down from there. */
    public void comeDown(int blocks) {
        int up = 0;
        AABB box = getBoundingBox();
        while (up < blocks && level().noCollision(this, box.move(0, up + 1, 0))) up++;
        if (up < 3) return;
        teleportTo(getX(), getY() + up, getZ());
        entityData.set(DATA_LOWERED, true);
        lowering = 0;
    }

    @Override
    protected void waveServerTick() {
        if (!isLowered()) return;
        if (++lowering % 12 == 0) playSound(SoundEvents.CHAIN_STEP, 0.8F, 0.6F);
        if (lowering > 2 && (onGround() || verticalCollisionBelow) || lowering > 300 || isInWater()) {
            entityData.set(DATA_LOWERED, false);
            playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.7F);
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 12, 0.4, 0.05, 0.4, 0.03);
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (!isLowered()) {
            super.travel(input);
            return;
        }
        setDeltaMovement(0, -RedMobRules.LOWER_SPEED, 0);
        move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        if (id.equals("drop_slam")) {
            Vec3 d = t.position().subtract(position());
            double flat = Math.max(0.1, Math.hypot(d.x, d.z)), push = Math.min(1.1, 0.12 + flat * 0.12);
            setDeltaMovement(d.x / flat * push, 0.5, d.z / flat * push);
            hasImpulse = true;
        } else if (id.equals("hook_pull")) {
            Vec3 from = getEyePosition(), to = t.getEyePosition();
            for (int i = 1; i < 8; i++) {
                Vec3 p = from.lerp(to, i / 8.0);
                sl.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
            }
            playSound(SoundEvents.FISHING_BOBBER_THROW, 1F, 0.6F);
        }
    }

    @Override
    public void onAttackHit(com.projectzero.combat.enemy.EnemyAttack attack, LivingEntity target) {
        if (!attack.id().equals("hook_pull")) return;
        Vec3 d = position().subtract(target.position());
        target.setDeltaMovement(target.getDeltaMovement().add(d.normalize().scale(Math.min(1.1, d.length() * 0.2))).add(0, 0.18, 0));
        target.hurtMarked = true;
    }

    @Override
    public List<Strand> strands(float partial) {
        if (!isLowered()) return List.of();
        Vec3 at = getPosition(partial);
        return List.of(new Strand(at.add(0.16, getBbHeight() * 0.82, 0), at.add(0.5, 60, 0.2), 0.07F), new Strand(at.add(-0.16, getBbHeight() * 0.82, 0), at.add(-0.5, 60, -0.2), 0.07F));
    }

    @Override public AABB getBoundingBoxForCulling() { return isLowered() ? super.getBoundingBoxForCulling().expandTowards(0, 60, 0) : super.getBoundingBoxForCulling(); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Lowered", isLowered());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_LOWERED, tag.getBoolean("Lowered"));
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.CHAIN_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.CHAIN_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.CHAIN_BREAK; }
    @Override public float getVoicePitch() { return 0.6F; }
}
