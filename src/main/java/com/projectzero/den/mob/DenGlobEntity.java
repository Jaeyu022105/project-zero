package com.projectzero.den.mob;

import com.projectzero.combat.ParryableProjectile;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import com.projectzero.den.HoarCold;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * What the den monsters throw: ant acid (leaves a burning puddle), snake venom (poisons), spirit embers (set
 * alight), and the darts, grave goods, spoiled blades and stars of the built dens (which only hit hard), and Hoarkin arrows (chill). A dart from a wall has no owner and
 * hits monsters too. It can be parried when the attack that threw it can.
 */
public class DenGlobEntity extends ThrowableItemProjectile implements ParryableProjectile {
    public enum Kind { ACID, VENOM, EMBER, DART, RELIC, BLADE, STAR, FROST, HAMMER, SPEAR, QUILL, FOXFIRE, FEATHER }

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
        setItem(look(kind));
    }

    /** Something shot by a wall, not by a monster. */
    public DenGlobEntity(Level level, Kind kind, float damage) {
        super(DenEntities.GLOB.get(), level);
        this.kind = kind;
        this.damage = damage;
        setItem(look(kind));
    }

    /** Aims one straight at {@code t}, {@code turn} degrees to the side, with enough lift for its fall. */
    public static void shootAt(LivingEntity shooter, LivingEntity t, Kind kind, net.minecraft.world.phys.Vec3 from, float turn, float damage, float speed) {
        net.minecraft.world.phys.Vec3 d = t.position().add(0, t.getBbHeight() * 0.55, 0).subtract(from);
        double ticks = Math.hypot(d.x, d.z) / speed;
        d = d.add(0, 0.015 * ticks * ticks, 0).yRot(turn * net.minecraft.util.Mth.DEG_TO_RAD);
        DenGlobEntity glob = new DenGlobEntity(shooter.level(), shooter, kind, damage, true);
        glob.setPos(from);
        glob.shoot(d.x, d.y, d.z, speed, 0.6F);
        shooter.level().addFreshEntity(glob);
    }

    private static ItemStack look(Kind kind) {
        return new ItemStack(switch (kind) {
            case ACID -> DenBlocks.ACID_GLAND.get();
            case VENOM -> DenBlocks.ADDER_FANG.get();
            case EMBER -> Items.FIRE_CHARGE;
            case DART -> Items.ARROW;
            case RELIC -> DenBlocks.GILT_SHARD.get();
            case BLADE -> DenBlocks.SPOILED_BLADE.get();
            case STAR -> DenBlocks.STAR_THREAD.get();
            case FROST -> DenBlocks.RIME_ARROWHEAD.get();
            case HAMMER -> com.projectzero.gods.GodContent.THUNDER_HAMMERHEAD.get();
            case SPEAR -> com.projectzero.gods.GodContent.WAR_GODS_SPEARHEAD.get();
            case QUILL -> com.projectzero.lords.LordContent.STONE_NEEDLE.get();
            case FOXFIRE -> com.projectzero.lords.LordContent.FOXFIRE_WICK.get();
            case FEATHER -> com.projectzero.lords.LordContent.STORM_PINION.get();
        });
    }

    @Override protected Item getDefaultItem() { return DenBlocks.ACID_GLAND.get(); }
    @Override public boolean isParryable() { return parryable; }

    private ParticleOptions trail() {
        ItemStack s = getItem();
        if (s.is(com.projectzero.lords.LordContent.FOXFIRE_WICK.get())) return ParticleTypes.SOUL_FIRE_FLAME;
        if (s.is(com.projectzero.lords.LordContent.STORM_PINION.get())) return ParticleTypes.ELECTRIC_SPARK;
        if (s.is(com.projectzero.lords.LordContent.STONE_NEEDLE.get())) return ParticleTypes.CRIT;
        return s.is(Items.FIRE_CHARGE) ? ParticleTypes.FLAME : s.is(Items.ARROW) ? ParticleTypes.CRIT
                : s.is(DenBlocks.SPOILED_BLADE.get()) || s.is(com.projectzero.gods.GodContent.WAR_GODS_SPEARHEAD.get()) ? ParticleTypes.CRIT
                : s.is(com.projectzero.gods.GodContent.THUNDER_HAMMERHEAD.get()) ? ParticleTypes.ELECTRIC_SPARK : s.is(DenBlocks.STAR_THREAD.get()) ? ParticleTypes.END_ROD
                : s.is(DenBlocks.RIME_ARROWHEAD.get()) ? ParticleTypes.SNOWFLAKE
                : s.is(DenBlocks.GILT_SHARD.get()) ? ParticleTypes.WAX_ON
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
        float amount = damage;
        if (getOwner() == null && hit.getEntity() instanceof Mob m) {
            // A trap takes its share of a monster's health, whatever the gate's rank has made of it.
            amount = Math.max(damage, m.getMaxHealth() * (m.getMaxHealth() > DenRules.TRAP_BIG_HEALTH ? DenRules.TRAP_BIG_RATIO : DenRules.DART_MOB_RATIO));
            m.setLastHurtByPlayer(level().getNearestPlayer(m, DenRules.TRAP_CREDIT_RANGE));
        }
        if (hit.getEntity().hurt(damageSources().thrown(this, getOwner()), amount) && hit.getEntity() instanceof LivingEntity e) {
            switch (kind) {
                case ACID -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                case VENOM -> e.addEffect(new MobEffectInstance(MobEffects.POISON, DenRules.VENOM_TICKS, 0));
                case EMBER -> e.igniteForSeconds(3);
                case FOXFIRE -> e.igniteForSeconds(2);
                case FROST -> HoarCold.chill(e, DenRules.FROST_ARROW_COLD);
                case HAMMER -> e.knockback(1.4, getX() - e.getX(), getZ() - e.getZ());
                case DART, RELIC, BLADE, STAR, SPEAR, QUILL, FEATHER -> { }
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
            sl.playSound(null, blockPosition(), switch (kind) {
                case EMBER, FOXFIRE -> SoundEvents.FIRECHARGE_USE;
                case QUILL -> SoundEvents.POINTED_DRIPSTONE_BREAK;
                case FEATHER -> SoundEvents.TRIDENT_HIT_GROUND;
                case DART -> SoundEvents.ARROW_HIT;
                case RELIC, STAR, FROST -> SoundEvents.AMETHYST_CLUSTER_BREAK;
                case BLADE -> SoundEvents.TRIDENT_HIT_GROUND;
                default -> SoundEvents.SLIME_SQUISH;
            }, SoundSource.HOSTILE, 0.8F, kind == Kind.ACID || kind == Kind.VENOM ? 0.7F : 1.3F);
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
