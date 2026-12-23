package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Amberjaws on foot (DESIGN-DOCUMENT §9d, the Amber Nest): workers that swarm, big-headed soldiers that charge and
 * spitters that lob acid from the back. All of them climb walls, and hurting one leaves an alarm scent that turns
 * every ant nearby on whoever did it.
 */
public class AmberjawEntity extends WaveHostile {
    private final Caste caste;

    public enum Caste { WORKER, SOLDIER, SPITTER }

    private AmberjawEntity(EntityType<? extends Monster> type, Level level, Caste caste, String key, int xp) {
        super(type, level, key, xp);
        this.caste = caste;
        // The base constructor ran registerGoals before the caste was known.
        double speed = caste == Caste.SOLDIER ? 1.1 : 1.2;
        double distance = caste == Caste.SPITTER ? 9.0 : caste == Caste.SOLDIER ? 2.4 : 1.6;
        if (!level.isClientSide) standardGoals(speed, distance, true);
    }

    public static AmberjawEntity worker(EntityType<AmberjawEntity> type, Level level) {
        return new AmberjawEntity(type, level, Caste.WORKER, "amberjaw_worker", 6);
    }

    public static AmberjawEntity soldier(EntityType<AmberjawEntity> type, Level level) {
        return new AmberjawEntity(type, level, Caste.SOLDIER, "amberjaw_soldier", 14);
    }

    public static AmberjawEntity spitter(EntityType<AmberjawEntity> type, Level level) {
        return new AmberjawEntity(type, level, Caste.SPITTER, "amberjaw_spitter", 10);
    }

    public static AttributeSupplier.Builder workerAttributes() {
        return hostileAttributes(DenRules.WORKER_HEALTH, DenRules.WORKER_ATTACK, DenRules.WORKER_SPEED, 24);
    }

    public static AttributeSupplier.Builder soldierAttributes() {
        return hostileAttributes(DenRules.SOLDIER_HEALTH, DenRules.SOLDIER_ATTACK, DenRules.SOLDIER_SPEED, 24)
                .add(Attributes.ARMOR, DenRules.SOLDIER_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    public static AttributeSupplier.Builder spitterAttributes() {
        return hostileAttributes(DenRules.SPITTER_HEALTH, DenRules.SPITTER_ATTACK, DenRules.SPITTER_SPEED, 28);
    }

    public Caste caste() {
        return caste;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable() {
        return horizontalCollision && caste != Caste.SOLDIER;
    }

    @Override
    protected String styleFor(String attackId) {
        return switch (attackId) {
            case "ram" -> "charge";
            case "acid_spit" -> "spit";
            default -> "snap";
        };
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.STRIKE && attackId.equals("acid_spit") && getTarget() != null) {
            Vec3 from = getEyePosition().add(getLookAngle().multiply(0.8, 0, 0.8));
            Vec3 d = getTarget().getEyePosition().add(0, -0.4, 0).subtract(from);
            DenGlobEntity glob = new DenGlobEntity(level(), this, DenGlobEntity.Kind.ACID,
                    (float) getAttributeValue(Attributes.ATTACK_DAMAGE), true);
            glob.setPos(from);
            glob.shoot(d.x, d.y + Math.hypot(d.x, d.z) * 0.12, d.z, 1.15F, 2F);
            level().addFreshEntity(glob);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && source.getEntity() instanceof LivingEntity foe) raiseAlarm(this, foe);
        return hit;
    }

    /** The alarm scent: every idle Amberjaw in range joins in. */
    static void raiseAlarm(WaveHostile ant, LivingEntity foe) {
        if (DenBossEntity.sameSide(ant, foe) || !ant.canAttack(foe)) return;
        for (WaveHostile mate : ant.level().getEntitiesOfClass(WaveHostile.class, ant.getBoundingBox().inflate(DenRules.ALARM_RANGE),
                m -> m != ant && isAmberjaw(m) && m.getTarget() == null && m.canAttack(foe))) {
            mate.setTarget(foe);
            mate.playAction(ACT_ALERT, 14);
        }
    }

    public static boolean isAmberjaw(net.minecraft.world.entity.Entity e) {
        return e instanceof AmberjawEntity || e instanceof AmberjawDroneEntity || e instanceof OssaraEntity || e instanceof VeyraxEntity;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_EGG_CRACK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return caste == Caste.SOLDIER ? 0.6F : caste == Caste.SPITTER ? 0.8F : 1.1F; }
}
