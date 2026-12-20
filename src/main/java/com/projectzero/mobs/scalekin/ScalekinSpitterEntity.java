package com.projectzero.mobs.scalekin;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Scalekin Spitter (C-rank, roster round 2): a lean, long-necked Scalekin with a swollen brine sac at the throat.
 * It hangs back about {@link ScalekinRules#SPITTER_KEEP_DISTANCE} blocks and spits stinging brine
 * ({@code brine_spit}, Slowness and Weakness); if you close in it lashes with its tail ({@code tail_lash}).
 */
public class ScalekinSpitterEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "scalekin_spitter";

    public ScalekinSpitterEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 18);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, ScalekinRules.SPITTER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ScalekinRules.SPITTER_ATTACK)
                .add(Attributes.ARMOR, ScalekinRules.SPITTER_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, ScalekinRules.SPITTER_SPEED)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, ScalekinRules.SPITTER_KEEP_DISTANCE, 0.45F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, ScalekinWarriorEntity.class,
                ScalekinSpitterEntity.class, ScalekinBroodPriestEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.TURTLE_AMBIENT_LAND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }
    @Override public float getVoicePitch() { return 0.85F; }
    @Override public String debugLabel() { return "Scalekin Spitter"; }
}
