package com.projectzero.wave.summon;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * Bramble Golem (B), the tank. Pulls the attention of foes that go for its owner, and slams the ground to root
 * foes around it. Form 2 (Thicket Bulwark) takes 30% less damage; form 3 (Grove Colossus) mends allies near it.
 */
public class BrambleGolemEntity extends AbstractSummon {
    private int tauntCd = 40, slamCd = 80, mendCd = 100;

    public BrambleGolemEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return summonAttributes(0.24).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ARMOR, 6);
    }

    @Override
    public SummonSpecies species() {
        return SummonSpecies.BRAMBLE_GOLEM;
    }

    @Override
    public String waveAttackStyle() {
        return "slam";
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, waveForm() >= 2 ? amount * 0.7F : amount);
    }

    @Override
    protected void summonTick(ServerPlayer owner, int form) {
        ServerLevel sl = (ServerLevel) level();
        if (--tauntCd <= 0) {
            tauntCd = 100;
            boolean any = false;
            for (Mob m : level().getEntitiesOfClass(Mob.class, new AABB(blockPosition()).inflate(10),
                    m -> m.getTarget() == owner && m.isAlive())) {
                m.setTarget(this);
                any = true;
            }
            if (any) {
                playAction(ACT_ALERT, 16);
                playSound(SoundEvents.RAVAGER_ROAR, 0.6F, 1.4F);
            }
        }
        if (--slamCd <= 0 && getTarget() != null && distanceToSqr(getTarget()) < 16) {
            slamCd = 120;
            playAction(ACT_SPECIAL, 20);
            playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.6F);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()),
                    getX(), getY() + 0.1, getZ(), 40, 1.6, 0.1, 1.6, 0.1);
            float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6F;
            for (LivingEntity e : SummonFx.foes(this, position(), 3.5)) {
                SummonFx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 4);
                SummonFx.hit(this, e, dmg);
            }
        }
        if (form >= 3 && --mendCd <= 0) {
            mendCd = 100;
            for (LivingEntity e : SummonFx.allies(this, position(), 6)) {
                if (e.getHealth() < e.getMaxHealth()) SummonFx.effect(e, MobEffects.REGENERATION, 80, 0);
            }
            SummonFx.ring(sl, ParticleTypes.HAPPY_VILLAGER, position(), 3.0, 18);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.6F, 1.3F);
    }
}
