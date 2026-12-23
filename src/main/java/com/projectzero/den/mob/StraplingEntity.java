package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Strapling (the Lost Line): a coat, a hat and nobody inside, still holding on to the strap it was riding with. Its
 * long arm hooks a hunter and drags them into the crowd.
 */
public class StraplingEntity extends WaveHostile {
    public static final String MOB_KEY = "strapling";

    public StraplingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.STRAPLING_HEALTH, DenRules.STRAPLING_ATTACK, DenRules.STRAPLING_SPEED, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 2.2, true); }
    @Override protected String styleFor(String id) { return id.equals("crowd_push") ? "slam" : "claw"; }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (attack.id().equals("long_grab")) target.knockback(-attack.knockback(), target.getX() - getX(), target.getZ() - getZ());
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ZOMBIE_VILLAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOL_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WOOL_BREAK; }
    @Override public float getVoicePitch() { return 0.6F; }
}
