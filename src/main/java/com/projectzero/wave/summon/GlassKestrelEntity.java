package com.projectzero.wave.summon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Glass Kestrel (C), the scout. Spots foes ahead and marks them: marked foes glow and take more damage from the
 * owner and the owner's summons (+15%, +20%, +25% by form). Form 3 (Sun-glass Roc) marks up to three at once.
 */
public class GlassKestrelEntity extends FlyingSummon {
    public static final String MARK_TAG = "projectzero_wave:marked_until";
    public static final String MARK_BONUS = "projectzero_wave:mark_bonus";
    private int markCd = 30;

    public GlassKestrelEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return summonAttributes(0.35).add(Attributes.FLYING_SPEED, 0.9);
    }

    @Override
    public SummonSpecies species() {
        return SummonSpecies.GLASS_KESTREL;
    }

    @Override
    public String waveAttackStyle() {
        return "peck";
    }

    @Override
    protected void flyerTick(ServerPlayer owner, int form) {
        if (--markCd > 0) return;
        markCd = 60;
        int marks = form >= 3 ? 3 : 1;
        ServerLevel sl = (ServerLevel) level();
        for (LivingEntity e : SummonFx.foes(this, owner.position(), 14 + form * 4)) {
            if (marks <= 0) break;
            if (!(e instanceof net.minecraft.world.entity.monster.Enemy)) continue;
            if (e.getPersistentData().getLong(MARK_TAG) > level().getGameTime() + 40) continue;
            e.getPersistentData().putLong(MARK_TAG, level().getGameTime() + 200);
            e.getPersistentData().putFloat(MARK_BONUS, 0.10F + form * 0.05F);
            SummonFx.effect(e, MobEffects.GLOWING, 200, 0);
            SummonFx.line(sl, ParticleTypes.END_ROD, position(), e.position().add(0, e.getBbHeight(), 0), 0.6);
            marks--;
            playAction(ACT_SPECIAL, 12);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.8F);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }
}
