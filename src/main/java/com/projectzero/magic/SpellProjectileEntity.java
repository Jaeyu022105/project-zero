package com.projectzero.magic;

import com.projectzero.combat.ParryableProjectile;
import com.projectzero.fx.Fx;
import com.projectzero.registry.ModEntities;
import com.projectzero.skills.HitJuice;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * A data-driven spell projectile (Mana Bolt, split shot, reflected bolts; later every school's
 * bolts). Straight flight, no gravity, white core and element rim drawn by
 * {@code SpellProjectileRenderer}. Server decides every hit.
 */
public class SpellProjectileEntity extends Projectile implements ParryableProjectile {
    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(SpellProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(SpellProjectileEntity.class, EntityDataSerializers.FLOAT);

    private float damage = 2.0F;
    private float poise = 1.0F;
    private int pierce;
    private int maxLife = 30;
    private int life;
    private final Set<Integer> struck = new HashSet<>();

    /** Set by {@link #reflect} so the hit that triggered it does not also consume the bolt. */
    private boolean reflected;

    public SpellProjectileEntity(EntityType<? extends SpellProjectileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static SpellProjectileEntity create(Level level, Entity owner, MagicElement element, float size,
                                               float damage, float poise, int pierce, int maxLife) {
        SpellProjectileEntity p = new SpellProjectileEntity(ModEntities.SPELL_PROJECTILE.get(), level);
        p.setOwner(owner);
        p.entityData.set(ELEMENT, element.ordinal());
        p.entityData.set(SIZE, size);
        p.damage = damage;
        p.poise = poise;
        p.pierce = pierce;
        p.maxLife = maxLife;
        return p;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ELEMENT, 0);
        builder.define(SIZE, 0.25F);
    }

    public MagicElement element() {
        return MagicElement.byId(entityData.get(ELEMENT));
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public float damage() {
        return damage;
    }

    @Override
    public boolean isParryable() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 vel = getDeltaMovement();
        if (!level().isClientSide()) {
            if (++life > maxLife) {
                fizzle();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                this.onHit(hit);
                if (isRemoved()) return;
            }
        } else {
            // Trail: a few motes in the element rim, short and sharp (§9d).
            MagicElement el = element();
            level().addParticle(Fx.mote(el.edge, 0.6F + size()), getX(), getY(), getZ(), 0, 0, 0);
            if (tickCount % 2 == 0) {
                level().addParticle(Fx.glow(el.core, 0.4F + size()), getX() - vel.x * 0.5, getY() - vel.y * 0.5,
                        getZ() - vel.z * 0.5, 0, 0, 0);
            }
        }
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        ProjectileUtil.rotateTowardsMovement(this, 1.0F);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target) || struck.contains(target.getId())) return false;
        if (getOwner() instanceof ServerPlayer caster) return MagicDamage.canHit(caster, target);
        return target instanceof LivingEntity;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide()) return;
        Entity target = result.getEntity();
        struck.add(target.getId());
        if (target instanceof LivingEntity living) {
            if (getOwner() instanceof ServerPlayer caster) {
                MagicDamage.hit(caster, living, damage, poise, element(), this, HitJuice.Weight.LIGHT);
            } else {
                living.hurt(damageSources().indirectMagic(this, getOwner()), damage);
            }
        }
        // A Perfect Ward sent the bolt back during this hit: it keeps flying, owned by the warder.
        if (reflected) {
            reflected = false;
            return;
        }
        burst();
        if (pierce-- <= 0) discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide()) return;
        setPos(result.getLocation());
        burst();
        discard();
    }

    /** Sends this bolt back the way it came, owned by {@code reflector}, at {@code mult} damage (Perfect Ward). */
    public void reflect(Entity reflector, Vec3 dir, double mult) {
        setOwner(reflector);
        reflected = true;
        damage = (float) (damage * mult);
        struck.clear();
        life = 0;
        double speed = Math.max(1.2, getDeltaMovement().length());
        setDeltaMovement(dir.normalize().scale(speed));
        hasImpulse = true;
    }

    private void burst() {
        if (!(level() instanceof ServerLevel sl)) return;
        MagicElement el = element();
        sl.sendParticles(Fx.shard(el.edge, 0.9F), getX(), getY(), getZ(), 6, 0.08, 0.08, 0.08, 0.12);
        sl.sendParticles(Fx.rune(el.edge, 0.7F), getX(), getY(), getZ(), 2, 0.1, 0.1, 0.1, 0.02);
        sl.sendParticles(Fx.glow(el.core, 1.0F + size()), getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        // TODO(sound): our own crystal ping per element.
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    private void fizzle() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(Fx.mote(element().edge, 0.7F), getX(), getY(), getZ(), 4, 0.1, 0.1, 0.1, 0.02);
        }
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 96 * 96;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Element", entityData.get(ELEMENT));
        tag.putFloat("Size", size());
        tag.putFloat("Damage", damage);
        tag.putFloat("Poise", poise);
        tag.putInt("Pierce", pierce);
        tag.putInt("MaxLife", maxLife);
        tag.putInt("Life", life);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ELEMENT, tag.getInt("Element"));
        entityData.set(SIZE, tag.getFloat("Size"));
        damage = tag.getFloat("Damage");
        poise = tag.getFloat("Poise");
        pierce = tag.getInt("Pierce");
        maxLife = tag.getInt("MaxLife");
        life = tag.getInt("Life");
    }
}
