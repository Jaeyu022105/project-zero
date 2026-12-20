package com.projectzero.wave.hostile;

import com.projectzero.wave.base.WaveHostile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.Level;

/**
 * Brine Scuttler (overworld, beaches): an armored crab. Blades glance off its shell (half damage), but a heavy
 * blunt blow (axe or mace) flips it onto its back for a few seconds, where it takes double damage and cannot
 * fight until it rights itself. It only fights back when attacked.
 */
public class BrineScuttlerEntity extends WaveHostile {
    public static final String MOB_KEY = "brine_scuttler";
    private int flipped;

    public BrineScuttlerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 9);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(24, 5, 0.26, 16).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.15, 1.4, false);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("shell_charge") ? "charge" : "snap";
    }

    @Override
    protected boolean canFightNow() {
        return flipped <= 0;
    }

    @Override
    protected boolean canWanderNow() {
        return flipped <= 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player p) {
            var held = p.getMainHandItem().getItem();
            boolean blunt = held instanceof AxeItem || held instanceof MaceItem;
            if (flipped > 0) {
                amount *= 2.0F;
            } else if (blunt) {
                flipped = 70;
                getNavigation().stop();
                playAction(ACT_SPECIAL, 0);
                playSound(SoundEvents.TURTLE_EGG_CRACK, 1.0F, 0.7F);
            } else {
                amount *= 0.5F;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void waveServerTick() {
        if (flipped > 0) {
            getNavigation().stop();
            if (--flipped == 0) {
                playAction(ACT_RECOVER, 12);
                playSound(SoundEvents.ARMOR_EQUIP_TURTLE.value(), 1.0F, 1.2F);
            }
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_DEATH;
    }

    @Override
    public void baseTick() {
        super.baseTick();
        setAirSupply(getMaxAirSupply());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Flipped", flipped);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flipped = tag.getInt("Flipped");
    }
}
