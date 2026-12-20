package com.projectzero.wave.hostile;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.nbt.CompoundTag;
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

/**
 * Coffer Maw (dungeon): a chest that is not a chest. It sits shut and still (HIDE) until someone comes within
 * reach or tries to open it, then springs its lid and bites. It hides again once it has lost its prey.
 */
public class CofferMawEntity extends WaveHostile {
    public static final String MOB_KEY = "coffer_maw";
    private boolean disguised = true;
    private int calmTicks;

    public CofferMawEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 12);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(34, 7, 0.27, 16).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.1, 1.4, true);
    }

    @Override
    protected boolean canFightNow() {
        return !disguised;
    }

    @Override
    protected boolean canWanderNow() {
        return false;
    }

    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        return !disguised || target.distanceToSqr(this) < 2.5 * 2.5;
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("tongue_lash") ? "snap" : "lid";
    }

    @Override
    protected void waveServerTick() {
        if (disguised) {
            if (actions.action() != ACT_HIDE) playAction(ACT_HIDE, 0);
            getNavigation().stop();
            float snap = Math.round(getYRot() / 90.0F) * 90.0F;
            setYRot(snap);
            yBodyRot = snap;
            yHeadRot = snap;
            if (getTarget() != null) wake();
        } else if (getTarget() == null) {
            if (++calmTicks > 200) {
                disguised = true;
                playAction(ACT_HIDE, 0);
            }
        } else {
            calmTicks = 0;
        }
    }

    private void wake() {
        disguised = false;
        calmTicks = 0;
        playAction(ACT_ALERT, 14);
        playSound(SoundEvents.CHEST_OPEN, 1.0F, 0.6F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (disguised) {
            if (!level().isClientSide) {
                setTarget(player);
                wake();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (disguised && !level().isClientSide) wake();
        return super.hurt(source, amount);
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.STRIKE) playSound(SoundEvents.CHEST_CLOSE, 1.0F, 0.5F);
    }

    @Override
    public boolean isPushable() {
        return !disguised;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return disguised ? null : SoundEvents.WOODEN_TRAPDOOR_OPEN;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Disguised", disguised);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        disguised = !tag.contains("Disguised") || tag.getBoolean("Disguised");
    }
}
