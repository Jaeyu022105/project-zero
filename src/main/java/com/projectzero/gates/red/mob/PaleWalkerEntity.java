package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pale Walker (the Quiet After, §29f): a coat and a straw hat with wheat where the face was. It goes on mowing its field
 * and pays nobody any mind until they come close; sneaking past is easy.
 */
public class PaleWalkerEntity extends WaveHostile {
    public static final String MOB_KEY = "pale_walker";

    public PaleWalkerEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 15); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(RedMobRules.WALKER_HEALTH, RedMobRules.WALKER_ATTACK, RedMobRules.WALKER_SPEED, 30)
                .add(Attributes.ARMOR, RedMobRules.WALKER_ARMOR).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 3.4, true); }
    @Override protected String styleFor(String id) { return id.equals("long_cut") ? "slam" : "sweep"; }
    @Override protected boolean wantsToHunt(LivingEntity t) { return distanceTo(t) < RedMobRules.WALKER_NOTICE * (t.isCrouching() ? 0.45 : 1); }

    /** What the scythe has touched fades a little: the arm grows heavy. */
    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (attack.id().equals("long_cut")) target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.CROP_BREAK, 0.4F, 0.6F); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.AZALEA_LEAVES_HIT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.GRASS_BREAK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WOOL_BREAK; }
    @Override public float getVoicePitch() { return 0.5F; }
}
