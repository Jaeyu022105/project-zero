package com.projectzero.den.mob;

import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Urnling (the Relic Tomb): one of the urns is not an urn. It keeps its lid shut until somebody stands next to it,
 * touches it or takes a relic nearby, then goes for the ankles.
 */
public class UrnlingEntity extends WaveHostile {
    public static final String MOB_KEY = "urnling";
    private boolean shut = true;

    public UrnlingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 7);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.URNLING_HEALTH, DenRules.URNLING_ATTACK, DenRules.URNLING_SPEED, 20).add(Attributes.ARMOR, 4);
    }

    @Override protected void registerGoals() { standardGoals(1.2, 1.4, true); }
    @Override protected boolean canFightNow() { return !shut; }
    @Override protected boolean canWanderNow() { return !shut; }
    @Override public boolean canStartAttack(LivingEntity target) { return !shut; }
    @Override public boolean isPushable() { return !shut && super.isPushable(); }
    @Override protected String styleFor(String id) { return "lid"; }

    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        return !shut || target.distanceToSqr(this) < DenRules.URNLING_WAKE_RANGE * DenRules.URNLING_WAKE_RANGE;
    }

    @Override
    protected void waveServerTick() {
        if (!shut) return;
        if (getTarget() != null) wake(getTarget());
        else {
            getNavigation().stop();
            if (actions.action() != ACT_HIDE) playAction(ACT_HIDE, 0);
        }
    }

    /** Opens the lid and goes for {@code prey}. */
    public void wake(@Nullable LivingEntity prey) {
        if (prey != null && !(prey instanceof Player p && p.isCreative())) setTarget(prey);
        if (!shut) return;
        shut = false;
        playAction(ACT_ALERT, 10);
        playSound(SoundEvents.DECORATED_POT_INSERT_FAIL, 1.2F, 0.6F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!shut) return super.mobInteract(player, hand);
        if (!level().isClientSide) wake(player);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (shut && !level().isClientSide) wake(source.getEntity() instanceof LivingEntity e ? e : null);
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Shut", shut);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Shut")) shut = tag.getBoolean("Shut");
    }

    @Override protected SoundEvent getAmbientSound() { return shut ? null : SoundEvents.DECORATED_POT_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DECORATED_POT_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.DECORATED_POT_SHATTER; }
    @Override public float getVoicePitch() { return 0.8F; }
}
