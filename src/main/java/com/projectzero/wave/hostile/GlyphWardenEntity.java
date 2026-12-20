package com.projectzero.wave.hostile;

import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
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
 * Glyph Warden (dungeon): a rune-carved stone construct around a glowing core. Strike it down and it collapses
 * into rubble, then pulls itself back together at half strength, unless the blow that dropped it was a heavy
 * blunt hit (axe, mace, or a falling critical), which cracks the core for good. It rebuilds only once.
 */
public class GlyphWardenEntity extends WaveHostile {
    public static final String MOB_KEY = "glyph_warden";
    private boolean rebuilt;
    private int rubble;

    public GlyphWardenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 16);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(44, 8, 0.23, 18).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.0, 1.8, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("glyph_sweep") ? "claw" : "slam";
    }

    @Override
    protected boolean canFightNow() {
        return rubble <= 0;
    }

    @Override
    protected boolean canWanderNow() {
        return rubble <= 0;
    }

    private static boolean coreBreaker(DamageSource source) {
        if (source.getEntity() instanceof Player p) {
            var held = p.getMainHandItem().getItem();
            return held instanceof AxeItem || held instanceof MaceItem || p.fallDistance > 0.0F && !p.onGround();
        }
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        boolean bypass = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (rubble > 0 && !bypass) return false;
        if (!rebuilt && !bypass && amount >= getHealth() && !coreBreaker(source)) {
            rebuilt = true;
            rubble = 100;
            setHealth(1.0F);
            getNavigation().stop();
            playAction(ACT_VANISH, 0);
            playSound(SoundEvents.STONE_BREAK, 1.2F, 0.6F);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 1, getZ(), 30, 0.6, 0.6, 0.6, 0.5);
            }
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void waveServerTick() {
        if (rubble > 0) {
            getNavigation().stop();
            if (--rubble == 0) {
                setHealth(getMaxHealth() * 0.5F);
                playAction(ACT_SPAWN, 24);
                playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.0F, 0.7F);
            } else if (rubble % 10 == 0 && level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 0.3, getZ(), 6, 0.4, 0.2, 0.4, 0.3);
            }
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.7F, 0.8F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Rebuilt", rebuilt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        rebuilt = tag.getBoolean("Rebuilt");
    }
}
