package com.projectzero.wave.hostile;

import com.projectzero.skills.SkillService;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Riftleech (dungeon): a violet leech that feeds on mana. Its latch drains mana and heals it by half of that. */
public class RiftleechEntity extends WaveHostile {
    public static final String MOB_KEY = "riftleech";
    public static final double DRAIN = 8.0;

    public RiftleechEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 8);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(18, 3, 0.26, 16);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.15, 1.2, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return "sting";
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof ServerPlayer p) {
            double have = SkillService.get(p).rawMana();
            double took = Math.min(have, DRAIN);
            if (took > 0) {
                SkillService.setMana(p, have - took);
                heal((float) took * 0.5F);
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 10, 0.3, 0.4, 0.3, 0.05);
                }
                playSound(SoundEvents.HONEY_DRINK, 0.8F, 0.6F);
            }
        }
        return hit;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.SLIME_SQUISH_SMALL;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }
}
