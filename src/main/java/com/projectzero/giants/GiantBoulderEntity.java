package com.projectzero.giants;

import com.projectzero.den.HoarCold;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.fx.GroundRipple;
import com.projectzero.sea.ship.ShipEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A boulder as big as a cart: torn out of the ground and held over a giant's head first, so everybody sees what is coming,
 * then thrown in a high arc. It hurts whatever stands near where it comes down and stoves in ships.
 */
public class GiantBoulderEntity extends ThrowableProjectile {
    public enum Kind {
        STONE(Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE), ICE(Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW_BLOCK),
        MAGMA(Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK, Blocks.BASALT);

        private final Block[] blocks;

        Kind(Block... blocks) { this.blocks = blocks; }

        public BlockState block(int i) { return blocks[i % blocks.length].defaultBlockState(); }
    }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(GiantBoulderEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(GiantBoulderEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double DRAG = 0.99;

    private float damage = 10F;
    private int held;

    public GiantBoulderEntity(EntityType<? extends GiantBoulderEntity> type, Level level) { super(type, level); }

    /** Takes one up; {@link #hurl} lets go of it. */
    public static GiantBoulderEntity lift(LivingEntity giant, Kind kind, float damage, Vec3 at) {
        GiantBoulderEntity b = new GiantBoulderEntity(GiantContent.BOULDER.get(), giant.level());
        b.setOwner(giant);
        b.entityData.set(KIND, (byte) kind.ordinal());
        b.entityData.set(HELD, true);
        b.damage = damage;
        b.setPos(at);
        giant.level().addFreshEntity(b);
        giant.level().playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        return b;
    }

    public Kind kind() { return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)]; }
    public boolean held() { return entityData.get(HELD); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(HELD, false);
    }

    /** Throws it so that it comes down on {@code to} after a flight that grows with the distance. */
    public void hurl(Vec3 to, Vec3 drift) {
        entityData.set(HELD, false);
        Vec3 d = to.subtract(position());
        double n = Mth.clamp(Math.hypot(d.x, d.z) / 1.35, 14, 60);
        d = d.add(drift.x * n * 0.7, 0, drift.z * n * 0.7);
        double s = (1 - Math.pow(DRAG, n)) / (1 - DRAG), fall = GiantRules.BOULDER_GRAVITY * (n - s) / (1 - DRAG);
        setDeltaMovement(d.x / s, (d.y + fall) / s, d.z / s);
        hasImpulse = true;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.WIND_CHARGE_THROW, SoundSource.HOSTILE, 3.0F, 0.4F);
    }

    @Override protected double getDefaultGravity() { return GiantRules.BOULDER_GRAVITY; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 160 * 160; }

    @Override
    public void tick() {
        if (held()) {
            baseTick();
            if (!level().isClientSide && (++held > 90 || !(getOwner() instanceof LivingEntity o) || !o.isAlive())) burst(false);
            return;
        }
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 3; i++) level().addParticle(trail(), getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0, 0, 0);
        } else if (tickCount > 260) discard();
        else if (level().getFluidState(blockPosition()).is(FluidTags.WATER)) burst(true);
    }

    private ParticleOptions trail() {
        return switch (kind()) {
            case ICE -> ParticleTypes.SNOWFLAKE;
            case MAGMA -> ParticleTypes.FLAME;
            default -> new BlockParticleOption(ParticleTypes.BLOCK, kind().block(1));
        };
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return e != getOwner() && !(e instanceof GiantBoulderEntity) && super.canHitEntity(e)
                && !(e instanceof LivingEntity && getOwner() instanceof LivingEntity o && DenBossEntity.sameSide(o, e));
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide && !isRemoved()) {
            setPos(hit.getLocation());
            burst(false);
        }
    }

    private void burst(boolean inWater) {
        if (!(level() instanceof ServerLevel sl)) return;
        double r = GiantRules.BOULDER_RADIUS;
        if (!held()) {
            for (Entity e : sl.getEntities(this, getBoundingBox().inflate(r), x -> x.isAlive() && canHitEntity(x))) {
                if (e instanceof ShipEntity ship) ship.hurt(damageSources().thrown(this, getOwner()), GiantRules.BOULDER_SHIP);
                if (!(e instanceof LivingEntity l)) continue;
                double near = 1 - Mth.clamp((l.distanceTo(this) - 1.4) / r, 0, 0.6);
                if (!l.hurt(damageSources().thrown(this, getOwner()), (float) (damage * near))) continue;
                switch (kind()) {
                    case ICE -> HoarCold.chill(l, 120);
                    case MAGMA -> l.igniteForSeconds(4);
                    default -> { }
                }
                l.knockback(1.1, getX() - l.getX(), getZ() - l.getZ());
            }
            if (!inWater) GroundRipple.send(sl, position(), 5);
        }
        for (int i = 0; i < 3; i++) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, kind().block(i)), getX(), getY() + 0.7, getZ(), 40, 1.0, 0.6, 1.0, 0.25);
        if (inWater) sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 160, 1.4, 0.8, 1.4, 0.5);
        else sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.5, getZ(), 12, 1.2, 0.3, 1.2, 0.03);
        sl.playSound(null, getX(), getY(), getZ(), inWater ? SoundEvents.GENERIC_SPLASH : SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 2.4F, 0.6F);
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Kind", entityData.get(KIND));
        tag.putFloat("Damage", damage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(KIND, tag.getByte("Kind"));
        damage = tag.getFloat("Damage");
    }
}
