package com.projectzero.sea.ship;

import com.projectzero.registry.ModEntities;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One piece of a broken ship (DESIGN-DOCUMENT §36r). It rides the swell, lies the way the water slopes, drifts, and in the
 * end fills and goes down. A flat piece is a raft: climb onto it and paddle, slowly. Hit it apart for its planks.
 */
public class ShipWreckEntity extends Entity {
    private static final EntityDataAccessor<Integer> PIECE = SynchedEntityData.defineId(ShipWreckEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BIG = SynchedEntityData.defineId(ShipWreckEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GOING = SynchedEntityData.defineId(ShipWreckEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int SINKS_FOR = 200;

    private int age, damage;
    private double spin;
    /** Client: how it lies on the water, in radians, and how far it has gone up on end. */
    private float pitch, roll, pitchBefore, rollBefore, end, endBefore;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;

    public ShipWreckEntity(EntityType<? extends ShipWreckEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        // as with the whole ship: ridden over a trough it must not look like flying
        setNoGravity(true);
    }

    /** Breaks a ship at sea into her pieces, thrown a little apart. */
    static void scatter(ServerLevel level, ShipEntity ship) {
        Vec3 way = ship.getDeltaMovement();
        for (ShipPiece p : ShipPiece.of(ship.kind)) {
            Vec3 m = p.middle(ship.kind);
            put(level, ship, p, p == ShipPiece.MAST ? new Vec3(ship.kind.beam * 0.9, 1.5, 0) : m, way);
        }
        int loose = ship.kind == ShipKind.LONGSHIP ? 12 : 5;
        for (int i = 0; i < loose; i++) loosen(level, ship, i % 5 == 4 ? ShipPiece.BARREL : ShipPiece.PLANK);
    }

    /** Knocks one small thing off a ship that is still whole. */
    static void loosen(ServerLevel level, ShipEntity ship, ShipPiece what) {
        var r = ship.getRandom();
        double z = (r.nextDouble() - 0.5) * ship.kind.length * 0.8;
        put(level, ship, what, new Vec3((r.nextBoolean() ? 1 : -1) * (ship.halfWidth(z) + 0.7), ship.kind.side * 0.8, z), ship.getDeltaMovement());
    }

    private static void put(ServerLevel level, ShipEntity ship, ShipPiece piece, Vec3 local, Vec3 way) {
        ShipWreckEntity w = ModEntities.SHIP_WRECK.get().create(level);
        if (w == null) return;
        w.shape(piece, ship.kind == ShipKind.LONGSHIP);
        var r = ship.getRandom();
        Vec3 at = ship.world(local.x, local.y, local.z), out = at.subtract(ship.position());
        w.moveTo(at.x, at.y, at.z, ship.getYRot() + (piece.ordinal() >= ShipPiece.MAST.ordinal() ? r.nextFloat() * 360 : 0), 0);
        double far = Math.max(0.5, Math.hypot(out.x, out.z)), push = 0.05 + r.nextDouble() * 0.09;
        w.setDeltaMovement(way.x * 0.5 + out.x / far * push, 0.12 + r.nextDouble() * 0.12, way.z * 0.5 + out.z / far * push);
        w.spin = (r.nextDouble() - 0.5) * (piece.raft() ? 2.2 : 4);
        level.addFreshEntity(w);
    }

    private void shape(ShipPiece piece, boolean big) {
        entityData.set(PIECE, piece.ordinal());
        entityData.set(BIG, big);
        refreshDimensions();
    }

    public ShipPiece piece() { return ShipPiece.byOrdinal(entityData.get(PIECE)); }
    public ShipKind kind() { return entityData.get(BIG) ? ShipKind.LONGSHIP : ShipKind.FAERING; }
    public float pitch(float partial) { return Mth.lerp(partial, pitchBefore, pitch); }
    public float roll(float partial) { return Mth.lerp(partial, rollBefore, roll); }
    /** 0 lying on the water, 1 standing on end as it goes down. */
    public float onEnd(float partial) { return Mth.lerp(partial, endBefore, end); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PIECE, ShipPiece.PLANK.ordinal());
        builder.define(BIG, false);
        builder.define(GOING, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PIECE.equals(key) || BIG.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(piece().width(kind()), piece().height(kind()));
    }

    /** How deep the box lies in the water at rest. */
    private double draft() { return piece().height(kind()) * 0.45; }

    @Override
    public void tick() {
        super.tick();
        SeaService.Sea sea = SeaService.of(level());
        if (level() instanceof ServerLevel level) {
            drift(level, sea);
            return;
        }
        if (lerpSteps > 0) {
            double k = 1.0 / lerpSteps--;
            setPos(Mth.lerp(k, getX(), lerpX), Mth.lerp(k, getY(), lerpY), Mth.lerp(k, getZ(), lerpZ));
            setYRot((float) Mth.rotLerp(k, getYRot(), lerpYaw));
        }
        lie(sea);
    }

    private void drift(ServerLevel level, SeaService.Sea sea) {
        age++;
        int left = piece().floats(kind()) - age;
        if (left < -SINKS_FOR) {
            discard();
            return;
        }
        if (left < 0 && !entityData.get(GOING)) {
            entityData.set(GOING, true);
            ejectPassengers();
            level.playSound(null, blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.NEUTRAL, 1.6F, 0.6F);
        }
        Vec3 v = getDeltaMovement();
        double water = water(sea, getX(), getY(), getZ()), vy;
        boolean wet = !Double.isNaN(water) && getY() < water + 0.05;
        if (left < 0) {
            vy = Mth.lerp(0.05, v.y, -0.045);
            if (tickCount % 4 == 0) level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), Math.max(getY(), 0) + 0.4, getZ(), 3, getBbWidth() * 0.3, 0.2, getBbWidth() * 0.3, 0.02);
        } else if (wet) vy = v.y * 0.72 + (water - draft() - getY()) * 0.14;
        else vy = v.y - 0.045;
        double drag = wet ? 0.94 : onGround() ? 0.6 : 0.99, x = v.x * drag, z = v.z * drag;
        if (wet && sea != null) {
            Vec3 run = sea.swell.whirl.current(getX(), getZ());
            x += run.x * 0.06;
            z += run.z * 0.06;
        }
        if (getFirstPassenger() instanceof Player p && wet) {
            // lying on it and paddling with the hands
            float a = p.getYRot() * Mth.DEG_TO_RAD;
            double ahead = p.zza * 0.007, side = p.xxa * 0.004;
            x += -Mth.sin(a) * ahead + Mth.cos(a) * side;
            z += Mth.cos(a) * ahead + Mth.sin(a) * side;
            if (p.zza != 0 && tickCount % 16 == 0) level.playSound(null, blockPosition(), SoundEvents.PLAYER_SWIM, SoundSource.NEUTRAL, 0.4F, 1.2F);
        }
        setDeltaMovement(x, Mth.clamp(vy, -0.9, 0.6), z);
        move(MoverType.SELF, getDeltaMovement());
        spin *= wet ? 0.985 : 0.995;
        setYRot(getYRot() + (float) spin);
    }

    /** The slope of the water under it, felt on the player's own screen: nothing of this needs sending. */
    private void lie(SeaService.Sea sea) {
        pitchBefore = pitch;
        rollBefore = roll;
        endBefore = end;
        double r = Math.max(0.8, getBbWidth() * 0.6), a = Math.toRadians(getYRot()), fx = -Math.sin(a), fz = Math.cos(a);
        double n = water(sea, getX() + fx * r, getY(), getZ() + fz * r), s = water(sea, getX() - fx * r, getY(), getZ() - fz * r);
        double l = water(sea, getX() + fz * r, getY(), getZ() - fx * r), o = water(sea, getX() - fz * r, getY(), getZ() + fx * r);
        float wantP = Double.isNaN(n + s) ? 0 : (float) Math.atan2(n - s, 2 * r), wantR = Double.isNaN(l + o) ? 0 : (float) Math.atan2(l - o, 2 * r);
        // no two pieces lie alike
        float own = (getId() * 37 % 100 / 100F - 0.5F) * 0.22F;
        pitch = Mth.lerp(0.2F, pitch, Mth.clamp(wantP + own, -0.7F, 0.7F));
        roll = Mth.lerp(0.2F, roll, Mth.clamp(wantR - own * 0.7F, -0.7F, 0.7F));
        end = Mth.clamp(end + (entityData.get(GOING) ? 0.014F : -0.05F), 0F, 1F);
    }

    private double water(SeaService.Sea sea, double x, double y, double z) {
        if (sea != null && Math.abs(y - sea.cover.still()) < 40 && sea.here(x, z)) return sea.surface(x, z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 2; dy >= -2; dy--) {
            p.set(x, y + dy, z);
            FluidState f = level().getFluidState(p);
            if (f.is(FluidTags.WATER) && !level().getFluidState(p.above()).is(FluidTags.WATER)) return p.getY() + f.getHeight(level(), p);
        }
        return Double.NaN;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yRot;
        lerpSteps = 4;
    }

    // ------------------------------------------------------------------ clinging on, and taking apart

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!piece().raft() || player.isSecondaryUseActive() || player.isPassenger() || entityData.get(GOING)) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < (entityData.get(BIG) && piece() != ShipPiece.BARREL ? 2 : 1); }

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        double off = getPassengers().size() > 1 ? getPassengers().indexOf(passenger) == 0 ? 0.6 : -0.6 : 0, a = Math.toRadians(getYRot());
        return new Vec3(getX() - Math.sin(a) * off, getY() + getBbHeight(), getZ() + Math.cos(a) * off);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        passenger.resetFallDistance();
    }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) { return new Vec3(getX(), getBoundingBox().maxY + 0.05, getZ()); }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level) || isRemoved() || isInvulnerableTo(source)) return false;
        damage += (int) Math.ceil(amount);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), getX(), getY() + getBbHeight() * 0.6, getZ(), 12, getBbWidth() * 0.3, 0.15, getBbWidth() * 0.3, 0.1);
        boolean creative = source.getEntity() instanceof Player p && p.getAbilities().instabuild;
        boolean gone = creative || damage >= 3 + piece().planks(kind()) * 3;
        level.playSound(null, blockPosition(), gone ? SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR : SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, gone ? 0.6F : 1F, 0.9F);
        if (!gone) return true;
        ejectPassengers();
        if (!creative) {
            spawnAtLocation(new ItemStack(Items.SPRUCE_PLANKS, piece().planks(kind())));
            if (piece() == ShipPiece.MAST) spawnAtLocation(new ItemStack(Items.STRING, kind() == ShipKind.LONGSHIP ? 6 : 2));
            if (piece() == ShipPiece.BARREL) spawnAtLocation(random.nextInt(3) == 0 ? new ItemStack(Items.SALMON, 2) : new ItemStack(Items.BREAD, 1 + random.nextInt(2)));
        }
        discard();
        return true;
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return !entityData.get(GOING); }
    @Override public boolean isPushable() { return false; }
    @Override public float maxUpStep() { return 0.3F; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 220 * 220; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(kind() == ShipKind.LONGSHIP ? 7 : 3); }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        shape(ShipPiece.byOrdinal(tag.getInt("Piece")), tag.getBoolean("Big"));
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Piece", entityData.get(PIECE));
        tag.putBoolean("Big", entityData.get(BIG));
        tag.putInt("Age", age);
    }
}
