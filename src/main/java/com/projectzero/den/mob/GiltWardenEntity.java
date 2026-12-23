package com.projectzero.den.mob;

import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
 * Gilt Warden (the Relic Tomb): kneels like a statue until a relic is taken, it is struck, or somebody walks right up
 * to it without sneaking. Then it fights with a halberd's reach.
 */
public class GiltWardenEntity extends WaveHostile {
    public static final String MOB_KEY = "gilt_warden";
    private boolean kneeling = true;

    public GiltWardenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 13);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.WARDEN_HEALTH, DenRules.WARDEN_ATTACK, DenRules.WARDEN_SPEED, 28)
                .add(Attributes.ARMOR, DenRules.WARDEN_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 3.2, true); }
    @Override protected boolean canFightNow() { return !kneeling; }
    @Override protected boolean canWanderNow() { return !kneeling; }
    @Override public boolean canStartAttack(LivingEntity target) { return !kneeling; }
    @Override public boolean isPushable() { return !kneeling && super.isPushable(); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "halberd_sweep" -> "sweep";
            case "halberd_fall" -> "slam";
            default -> "thrust";
        };
    }

    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        return !kneeling || !target.isShiftKeyDown() && target.distanceToSqr(this) < DenRules.WARDEN_WAKE_RANGE * DenRules.WARDEN_WAKE_RANGE;
    }

    @Override
    protected void waveServerTick() {
        if (!kneeling) return;
        if (getTarget() != null) wake(getTarget());
        else {
            getNavigation().stop();
            if (actions.action() != ACT_SLEEP) playAction(ACT_SLEEP, 0);
        }
    }

    public boolean isKneeling() { return kneeling; }

    /** Gets up and goes for {@code prey}. */
    public void wake(@Nullable LivingEntity prey) {
        if (prey != null && !(prey instanceof Player p && p.isCreative())) setTarget(prey);
        if (!kneeling) return;
        kneeling = false;
        playAction(ACT_ALERT, 14);
        playSound(SoundEvents.ARMOR_EQUIP_GOLD.value(), 1.4F, 0.5F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getEyeY(), getZ(), 12, 0.3, 0.3, 0.3, 0.02);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (kneeling && !level().isClientSide) wake(source.getEntity() instanceof LivingEntity e ? e : null);
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Kneeling", kneeling);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Kneeling")) kneeling = tag.getBoolean("Kneeling");
    }

    @Override protected SoundEvent getAmbientSound() { return kneeling ? null : SoundEvents.HUSK_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.COPPER_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.HUSK_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
