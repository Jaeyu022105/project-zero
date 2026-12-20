package com.projectzero.mobs.vowless;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Vowless Lancer (C-rank, roster round 2): a knight with a long lance and a pennon. From range it levels the
 * lance and runs a couched charge ({@code lance_charge}) in a straight line, skewering whoever is in the way;
 * it does not turn mid-run, so sidestep it. Up close it thrusts ({@code lance_thrust}) with a long reach.
 */
public class VowlessLancerEntity extends AbstractVowlessKnightEntity {
    public static final String MOB_KEY = "vowless_lancer";

    private int chargeTicks;
    private Vec3 chargeDir = Vec3.ZERO;
    private final Set<Integer> chargeHits = new HashSet<>();

    public VowlessLancerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 28);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, VowlessRules.LANCER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, VowlessRules.LANCER_ATTACK)
                .add(Attributes.ARMOR, VowlessRules.LANCER_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, VowlessRules.LANCER_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void addCombatGoals() {
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 3.2, 0.2F) {
            @Override public boolean canUse() { return chargeTicks <= 0 && !isSaluting() && isChampion() && super.canUse(); }
            @Override public boolean canContinueToUse() { return chargeTicks <= 0 && !isSaluting() && isChampion() && super.canContinueToUse(); }
        });
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return chargeTicks <= 0 && super.canStartAttack(target);
    }

    @Override
    public boolean applyLungeDuringAttack(EnemyAttack attack) {
        return !"lance_charge".equals(attack.id());
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if ("lance_charge".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            float yaw = this.getYRot() * Mth.DEG_TO_RAD;
            chargeDir = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            chargeTicks = VowlessRules.LANCER_CHARGE_TICKS;
            chargeHits.clear();
            this.playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.2F, 0.6F);
        }
    }

    @Override
    protected void knightServerTick() {
        if (chargeTicks <= 0 || !(this.level() instanceof ServerLevel sLevel)) {
            super.knightServerTick();
            return;
        }
        chargeTicks--;
        setBeastState(STATE_CHARGING);
        double speed = VowlessRules.LANCER_CHARGE_SPEED;
        this.setDeltaMovement(chargeDir.x * speed, this.getDeltaMovement().y, chargeDir.z * speed);
        this.hasImpulse = true;
        this.setYRot((float) (Mth.atan2(chargeDir.z, chargeDir.x) * Mth.RAD_TO_DEG) - 90F);
        this.yBodyRot = this.getYRot();
        if (this.tickCount % 3 == 0) {
            sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.getBlockStateOn()),
                    this.getX(), this.getY() + 0.1, this.getZ(), 4, 0.3, 0.05, 0.3, 0.1);
        }
        float dmg = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * VowlessRules.LANCER_CHARGE_DAMAGE_MULT;
        Vec3 tip = this.position().add(chargeDir.scale(1.6)).add(0, 1.2, 0);
        for (LivingEntity v : sLevel.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(tip, tip).inflate(0.9),
                e -> e != this && e.isAlive() && !(e instanceof AbstractVowlessKnightEntity) && !chargeHits.contains(e.getId()))) {
            chargeHits.add(v.getId());
            if (v.hurt(this.damageSources().mobAttack(this), dmg)) {
                v.knockback(1.1, -chargeDir.x, -chargeDir.z);
                v.hurtMarked = true;
                sLevel.playSound(null, v.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 1.2F, 0.7F);
            }
        }
        if (this.horizontalCollision) {
            chargeTicks = 0;
            this.setDeltaMovement(-chargeDir.x * 0.2, 0.1, -chargeDir.z * 0.2);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 0.7F);
        }
    }

    @Override public String debugLabel() { return "Vowless Lancer"; }
}
