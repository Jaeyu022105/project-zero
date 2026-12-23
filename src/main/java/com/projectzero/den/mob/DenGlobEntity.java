package com.projectzero.den.mob;

import com.projectzero.combat.ParryableProjectile;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * What the den monsters throw: ant acid (leaves a burning puddle), snake venom (poisons) and spirit embers (set
 * alight). It can be parried when the attack that threw it can.
 */
public class DenGlobEntity extends ThrowableItemProjectile implements ParryableProjectile {
    public enum Kind { ACID, VENOM, EMBER }

    private static final int MAX_AGE = 100;

    private Kind kind = Kind.ACID;
    private float damage = 4F;
    private boolean parryable = true;
    private int age;

    public DenGlobEntity(EntityType<? extends DenGlobEntity> type, Level level) {
        super(type, level);
    }

    public DenGlobEntity(Level level, LivingEntity shooter, Kind kind, float damage, boolean parryable) {
        super(DenEntities.GLOB.get(), shooter, level);
        this.kind = kind;
        this.damage = damage;
        this.parryable = parryable;
        setItem(new ItemStack(switch (kind) {
            case ACID -> DenBlocks.ACID_GLAND.get();
            case VENOM -> DenBlocks.ADDER_FANG.get();
            case EMBER -> Items.FIRE_CHARGE;
        }));
    }

    @Override protected Item getDefaultItem() { return DenBlocks.ACID_GLAND.get(); }
    @Override public boolean isParryable() { return parryable; }

    private ParticleOptions trail() {
        ItemStack s = getItem();
        return s.is(Items.FIRE_CHARGE) ? ParticleTypes.FLAME
                : s.is(DenBlocks.ADDER_FANG.get()) ? ParticleTypes.WITCH : ParticleTypes.SNEEZE;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 2; i++) level().addParticle(trail(), getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0, 0);
        } else if (++age > MAX_AGE) discard();
    }

    @Override
    protected boolean canHitEntity(net.minecraft.world.entity.Entity e) {
        return super.canHitEntity(e) && !(getOwner() instanceof LivingEntity o && DenBossEntity.sameSide(o, e));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide) return;
        if (hit.getEntity().hurt(damageSources().thrown(this, getOwner()), damage) && hit.getEntity() instanceof LivingEntity e) {
            switch (kind) {
                case ACID -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                case VENOM -> e.addEffect(new MobEffectInstance(MobEffects.POISON, com.projectzero.den.DenRules.VENOM_TICKS, 0));
                case EMBER -> e.igniteForSeconds(3);
            }
        }
        burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide) burst();
    }

    private void burst() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(trail(), getX(), getY(), getZ(), 16, 0.35, 0.2, 0.35, 0.04);
            sl.playSound(null, blockPosition(), kind == Kind.EMBER ? SoundEvents.FIRECHARGE_USE : SoundEvents.SLIME_SQUISH,
                    SoundSource.HOSTILE, 0.8F, kind == Kind.EMBER ? 1.3F : 0.7F);
            if (kind == Kind.ACID) {
                AreaEffectCloud puddle = new AreaEffectCloud(sl, getX(), getY(), getZ());
                if (getOwner() instanceof LivingEntity o) puddle.setOwner(o);
                puddle.setRadius(1.6F);
                puddle.setRadiusPerTick(-0.012F);
                puddle.setDuration(80);
                puddle.setWaitTime(6);
                puddle.setParticle(ParticleTypes.SNEEZE);
                puddle.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0));
                sl.addFreshEntity(puddle);
            }
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putFloat("Damage", damage);
        tag.putBoolean("Parryable", parryable);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = Kind.values()[Math.floorMod(tag.getInt("Kind"), Kind.values().length)];
        damage = tag.getFloat("Damage");
        parryable = tag.getBoolean("Parryable");
    }
}
