package com.projectzero.sea.ship;

import com.projectzero.mobs.flight.WindField;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/**
 * A ship that rides the swell (DESIGN-DOCUMENT §36l; the owner's sea clip). The hull reads the height of the water at
 * points along both its sides, and each point pushes up by how deep it lies: so the ship climbs a wave, tips over the
 * crest and slams down behind it without any of that being animated. The helmsman's own game moves it, as with a boat,
 * and the server follows; an empty one drifts on the server.
 *
 * <p>Its position is the bottom of the keel amidships.
 */
public class ShipEntity extends Entity {
    private static final EntityDataAccessor<Float> SAIL = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RUDDER = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);
    /** The last blow: its push in x and z, and in y how far it throws her over. The number after it tells one blow from the next. */
    private static final EntityDataAccessor<org.joml.Vector3f> BLOW = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> BLOWS = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);

    /** The hull is felt at this many places from stern to stem, on both sides. */
    private static final int ALONG = 7;
    private static final double GRAVITY = 0.04;
    /** Drag of the water on heaving, and on pitching and rolling. */
    private static final double HEAVE_DRAG = 0.14, TILT_DRAG = 0.10;

    public final ShipKind kind;
    private final ShipPart[] parts;

    // ---- the side that moves it
    private double speed, slip;
    /** Way over the ground that isn't her own: a blow, a current. */
    private double driftX, driftZ;
    private int blowsFelt;
    /** Radians: head up, left side up; and how fast they change. */
    private double pitch, roll, pitchBefore, rollBefore, pitchSpeed, rollSpeed;
    private double heave;
    private final double[] waterBefore = new double[ALONG * 2];
    private boolean floatedBefore;
    private double bowDry;
    private int keyThrottle, keySteer;
    private float sail, sailBefore, rudder, rudderBefore;

    // ---- every other side
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw, lerpPitch;

    /** Set on the client: spray, foam and shaking where a hull meets the sea. No client class is named here. */
    public interface Effects {
        void slam(ShipEntity ship, Vec3 at, double force);

        void tick(ShipEntity ship);
    }

    public static @Nullable Effects effects;

    public ShipEntity(EntityType<? extends ShipEntity> type, Level level, ShipKind kind) {
        super(type, level);
        this.kind = kind;
        this.blocksBuilding = true;
        // the game takes anything ridden through the air for a cheat's flying; a ship on a crest is over empty blocks
        this.setNoGravity(true);
        int n = kind.length > 8 ? 5 : 0;
        parts = new ShipPart[n];
        for (int i = 0; i < n; i++) parts[i] = new ShipPart(this, (i - (n - 1) / 2.0) * kind.length / (n + 0.5), (float) kind.beam, (float) kind.side + 0.6F);
        // room for the parts' own numbers, as the game does for its dragon
        if (n > 0) setId(ENTITY_COUNTER.getAndAdd(n + 1) + 1);
        entityData.set(HEALTH, (float) kind.health);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SAIL, 0F);
        builder.define(RUDDER, 0F);
        builder.define(ROLL, 0F);
        builder.define(HEALTH, 1F);
        builder.define(BLOW, new org.joml.Vector3f());
        builder.define(BLOWS, 0);
    }

    /** Server: something great hits the ship or the sea beside her. {@code over} throws her on her side, away from the push. */
    public void shove(Vec3 push, double over) {
        entityData.set(BLOW, new org.joml.Vector3f((float) push.x, (float) over, (float) push.z));
        entityData.set(BLOWS, entityData.get(BLOWS) + 1);
    }

    private void feelBlow() {
        int n = entityData.get(BLOWS);
        if (n == blowsFelt) return;
        // a ship seen for the first time was not hit just now
        boolean fresh = tickCount > 2;
        blowsFelt = n;
        if (!fresh) return;
        org.joml.Vector3f b = entityData.get(BLOW);
        driftX += b.x;
        driftZ += b.z;
        double a = Math.toRadians(getYRot()), left = b.x * Math.cos(a) + b.z * Math.sin(a);
        rollSpeed -= Math.signum(left == 0 ? 1 : left) * b.y * kind.lively;
        heave += b.y * 0.8;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() { return parts.length > 0; }

    @Override
    public PartEntity<?>[] getParts() { return parts; }

    // ------------------------------------------------------------------ what others may ask

    public float sail(float partial) { return Mth.lerp(partial, sailBefore, sail); }

    /** -1 hard right to 1 hard left. */
    public float rudder(float partial) { return Mth.lerp(partial, rudderBefore, rudder); }

    public double pitch(float partial) { return Mth.lerp(partial, pitchBefore, pitch); }

    public double roll(float partial) { return Mth.lerp(partial, rollBefore, roll); }

    public double speed() { return speed; }

    /** World place of a point of the ship: x to the left, y up from the keel, z ahead. */
    public Vec3 world(double x, double y, double z) {
        double cr = Math.cos(roll), sr = Math.sin(roll), cp = Math.cos(pitch), sp = Math.sin(pitch);
        double x1 = x * cr - y * sr, y1 = x * sr + y * cr;
        double y2 = y1 * cp + z * sp, z2 = z * cp - y1 * sp;
        double a = Math.toRadians(getYRot()), c = Math.cos(a), s = Math.sin(a);
        return new Vec3(getX() + x1 * c - z2 * s, getY() + y2, getZ() + x1 * s + z2 * c);
    }

    /** How the wind stands to the ship: 1 from right behind, -1 in the teeth. */
    public double following() {
        Vec3 w = WindField.direction(level()), f = Vec3.directionFromRotation(0, getYRot());
        return w.x * f.x + w.z * f.z;
    }

    /** Half the width of the hull at z, for the shape of the wake and the pull of the water. */
    public double halfWidth(double z) {
        double s = Math.abs(z) / (kind.length * 0.5);
        return s >= 1 ? 0 : kind.beam * 0.5 * (1 - Math.pow(s, 2.6));
    }

    // ------------------------------------------------------------------ the helm

    /** From the helmsman's own game, and from their packet on the server. */
    public void steer(int throttle, int turn) {
        keyThrottle = Mth.clamp(throttle, -1, 1);
        keySteer = Mth.clamp(turn, -1, 1);
    }

    /** What the helmsman's game worked out, for everyone else to see. */
    public void told(float sail, float rudder, float roll) {
        entityData.set(SAIL, Mth.clamp(sail, 0F, 1F));
        entityData.set(RUDDER, Mth.clamp(rudder, -1F, 1F));
        entityData.set(ROLL, Mth.clamp(roll, -1.4F, 1.4F));
    }

    public float toldRoll() { return (float) roll; }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity l ? l : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < kind.seats.length && !(passenger instanceof ShipEntity);
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        Vec3 s = kind.seats[Mth.clamp(getPassengers().indexOf(passenger), 0, kind.seats.length - 1)];
        return world(s.x, s.y, s.z);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        passenger.resetFallDistance();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // the nearest side with something to stand on, or else into the water beside the hull
        for (double out : new double[]{1.0, 2.0}) {
            for (int side = -1; side <= 1; side += 2) {
                for (int dy = 2; dy >= -1; dy--) {
                    Vec3 p = world(side * (kind.beam * 0.5 + out), 0, 0);
                    BlockPos at = BlockPos.containing(p.x, getY() + dy, p.z);
                    double floor = level().getBlockFloorHeight(at);
                    if (floor >= 0 && floor < 1 && level().getFluidState(at).isEmpty()) {
                        Vec3 to = new Vec3(p.x, at.getY() + floor, p.z);
                        if (level().noCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(to))) return to;
                    }
                }
            }
        }
        return world(kind.beam * 0.5 + 0.6, kind.draft, 0);
    }

    // ------------------------------------------------------------------ a tick at sea

    @Override
    public void tick() {
        super.tick();
        pitchBefore = pitch;
        rollBefore = roll;
        sailBefore = sail;
        rudderBefore = rudder;
        boolean helm = getControllingPassenger() instanceof Player;
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            if (!helm) keyThrottle = keySteer = 0;
            handle(helm);
            feelBlow();
            sailOn();
            setXRot((float) -Math.toDegrees(pitch));
            if (!level().isClientSide()) told(sail, rudder, (float) roll);
        } else {
            double x = getX(), z = getZ();
            if (level().isClientSide()) follow();
            else pitch = -Math.toRadians(getXRot());
            sail = Mth.lerp(0.3F, sail, entityData.get(SAIL));
            rudder = Mth.lerp(0.3F, rudder, entityData.get(RUDDER));
            roll = Mth.lerp(0.35, roll, entityData.get(ROLL));
            Vec3 f = Vec3.directionFromRotation(0, getYRot());
            double went = level().isClientSide() ? (getX() - x) * f.x + (getZ() - z) * f.z : (getX() - xo) * f.x + (getZ() - zo) * f.z;
            double before = speed;
            if (Math.abs(went) < 3) speed = Mth.lerp(0.4, speed, went);
            if (helm) ram(before);
        }
        for (ShipPart part : parts) {
            Vec3 p = world(0, 0, part.along);
            part.setPos(p.x, p.y, p.z);
            part.xo = part.xOld = p.x;
            part.yo = part.yOld = p.y;
            part.zo = part.zOld = p.z;
        }
        if (level().isClientSide() && effects != null) effects.tick(this);
        if (level() instanceof ServerLevel && getPassengers().isEmpty() && tickCount % 40 == 0 && entityData.get(HEALTH) < kind.health) {
            entityData.set(HEALTH, Math.min(kind.health, entityData.get(HEALTH) + 1));
        }
    }

    private void follow() {
        if (lerpSteps <= 0) return;
        double k = 1.0 / lerpSteps;
        setPos(Mth.lerp(k, getX(), lerpX), Mth.lerp(k, getY(), lerpY), Mth.lerp(k, getZ(), lerpZ));
        setYRot((float) Mth.rotLerp(k, getYRot(), lerpYaw));
        pitch = Mth.lerp(k, pitch, -Math.toRadians(lerpPitch));
        lerpSteps--;
    }

    /** Sail, rudder and oars. The sail stays as it is set; the rudder comes back by itself. */
    private void handle(boolean helm) {
        float rate = kind == ShipKind.FAERING ? 0.035F : 0.02F;
        // a siren's song has its own idea of where to go, and wants every inch of sail for it
        float turnKey = keySteer;
        int sailKey = keyThrottle;
        if (helm && getControllingPassenger() instanceof Player at) {
            float hold = com.projectzero.mobs.siren.SirenSong.hold(at);
            if (hold > 0) turnKey = com.projectzero.mobs.siren.SirenSong.wheel(at, position(), getYRot(), keySteer);
            if (hold > com.projectzero.mobs.siren.SirenRules.SAIL_HOLD) sailKey = 1;
        }
        if (sailKey > 0) sail = Math.min(1F, sail + rate);
        else if (sailKey < 0 || !helm) sail = Math.max(0F, sail - rate);
        rudder += Mth.clamp(turnKey - rudder, -0.08F, 0.08F);

        double wind = 0.72 + 0.28 * following();
        double want = kind.speed * sail * wind;
        // with the sail down and the key held the oars back her off
        if (sailKey < 0 && sail <= 0F) want = -kind.speed * 0.22;
        speed += (want - speed) * kind.gather * (want < speed && sail <= 0F ? 1.6 : 1.0);
        // downhill she runs, uphill she labours
        speed -= Math.sin(pitch) * GRAVITY * 0.32;
        speed = Mth.clamp(speed, -kind.speed * 0.4, kind.speed * 1.35);
        slip *= 0.9;

        double way = Mth.clamp(speed / (kind.speed * 0.45), -1, 1);
        // a little turning by the oars even when she lies still
        float turn = (float) (-rudder * kind.turn * (Math.abs(way) < 0.18 ? 0.18 : way));
        if (turn != 0F) swing(turn);
    }

    private void swing(float turn) {
        int touching = aground();
        setYRot(getYRot() + turn);
        if (aground() > touching) {
            // her end would swing into the rocks
            setYRot(getYRot() - turn);
            return;
        }
        for (Entity e : getPassengers()) {
            e.setYRot(e.getYRot() + turn);
            e.setYHeadRot(e.getYHeadRot() + turn);
        }
    }

    private void sailOn() {
        SeaService.Sea sea = SeaService.of(level());
        double push = 0, lift = 0, tip = 0, lean = 0, drag = 0, zz = 0, xx = 0;
        int wet = 0;
        double deepest = 0;
        for (int i = 0; i < ALONG; i++) {
            double z = ((i + 0.5) / ALONG - 0.5) * kind.length * 0.94;
            for (int side = 0; side < 2; side++) {
                double x = (side == 0 ? 0.62 : -0.62) * Math.max(0.25, halfWidth(z));
                int k = i * 2 + side;
                Vec3 p = world(x, 0, z);
                double water = water(sea, p.x, p.y, p.z), deep = water - p.y;
                double rise = floatedBefore && !Double.isNaN(waterBefore[k]) && !Double.isNaN(water) ? Mth.clamp(water - waterBefore[k], -0.5, 0.5) : 0;
                waterBefore[k] = water;
                zz += z * z;
                xx += x * x;
                double f = Double.isNaN(deep) ? 0 : Mth.clamp(deep / kind.draft, 0, 2.6);
                if (f > 0) {
                    wet++;
                    deepest = Math.max(deepest, f);
                    double own = heave + pitchSpeed * z + rollSpeed * x;
                    // the water only holds what is in it, and pushes back on whatever drives into it
                    double part = Math.min(1, f);
                    f -= (own - rise) * HEAVE_DRAG / GRAVITY * part;
                    drag += part;
                }
                push += f;
                tip += f * z;
                lean += f * x;
                if (i == ALONG - 1 && side == 0) bow(deep, p);
            }
        }
        int n = ALONG * 2;
        floatedBefore = wet > 0;
        lift = GRAVITY * (push / n - 1);
        heave = Mth.clamp(heave + lift, -1.6, 0.9);
        pitchSpeed += GRAVITY * tip / zz * 0.9;
        rollSpeed += GRAVITY * lean / xx * 0.35 * kind.lively;
        double soak = drag / n;
        // the wind lays her over, more across it and with the sail up; the keel brings her back
        Vec3 w = WindField.direction(level());
        double a = Math.toRadians(getYRot()), across = w.x * Math.cos(a) + w.z * Math.sin(a);
        double heel = -across * sail * 0.10 * WindField.strength(level(), getY()) - rudder * speed / kind.speed * 0.09;
        rollSpeed += (heel - roll) * 0.012;
        pitchSpeed *= 1 - TILT_DRAG * soak;
        rollSpeed *= 1 - TILT_DRAG * (0.35 + 0.65 * soak);
        pitch = Mth.clamp(pitch + pitchSpeed, -0.95, 0.95);
        roll = Mth.clamp(roll + rollSpeed, -0.8, 0.8);
        if (wet == 0) speed *= 0.998;

        double f = Math.cos(pitch) * speed;
        // the water of a whirlpool takes her along, and turns her with it
        Vec3 run = sea == null || wet == 0 ? Vec3.ZERO : sea.swell.whirl.current(getX(), getZ());
        double runX = driftX + run.x, runZ = driftZ + run.z;
        if (run != Vec3.ZERO) swing((float) (Math.signum(run.x * Math.cos(a) + run.z * Math.sin(a)) * -run.length() * 1.1));
        setDeltaMovement(-Math.sin(a) * f + runX, heave, Math.cos(a) * f + runZ);
        driftX *= 0.94;
        driftZ *= 0.94;
        if (blocked(getDeltaMovement())) {
            driftX = driftZ = 0;
            if (Math.abs(speed) > 0.18) {
                level().playLocalSound(getX(), getY(), getZ(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.NEUTRAL, 0.6F, 0.6F, false);
            }
            speed *= -0.25;
            setDeltaMovement(-Math.sin(a) * speed, heave, Math.cos(a) * speed);
        }
        double y = getY();
        move(MoverType.SELF, getDeltaMovement());
        if (verticalCollision) {
            heave = 0;
            // lying on the ground she comes upright and stays where she is
            pitch *= 0.9;
            roll *= 0.9;
            pitchSpeed *= 0.5;
            rollSpeed *= 0.5;
            if (wet < n / 2) speed *= 0.8;
        }
        if (horizontalCollision) speed *= 0.5;
    }

    /** The stem coming down into the sea after it was out of it. */
    private void bow(double deep, Vec3 at) {
        double down = -(heave + pitchSpeed * kind.length * 0.45);
        if (Double.isNaN(deep) || deep < -0.15) bowDry = Math.min(20, bowDry + 1);
        else {
            if (bowDry >= 2 && down > 0.09 && level().isClientSide() && effects != null) effects.slam(this, at, Math.min(1, (down - 0.05) * 3));
            bowDry = 0;
        }
    }

    /** The water's surface near this height: the swell at sea, the top of the block elsewhere; NaN where there is none. */
    private double water(SeaService.@Nullable Sea sea, double x, double y, double z) {
        if (sea != null && Math.abs(y - sea.cover.still()) < 40 && sea.here(x, z)) return sea.surface(x, z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 2; dy >= -2; dy--) {
            p.set(x, y + dy, z);
            FluidState f = level().getFluidState(p);
            if (f.is(FluidTags.WATER) && !level().getFluidState(p.above()).is(FluidTags.WATER)) return p.getY() + f.getHeight(level(), p);
        }
        return Double.NaN;
    }

    /** Whether the hull, longer than the box the game moves, would go into the land. An end that lies in it already may only come out. */
    private boolean blocked(Vec3 by) {
        double a = Math.toRadians(getYRot()), ahead = by.z * Math.cos(a) - by.x * Math.sin(a);
        for (int i = 0; i < HULL_POINTS; i++) {
            Vec3 p = hullPoint(i);
            if (solid(p)) {
                if (((i >> 1) - 2) * ahead > 0) return true;
            } else if (solid(p.add(by.x, 0, by.z))) return true;
        }
        return false;
    }

    private static final int HULL_POINTS = 10;

    /** Points along the hull's side at the waterline, from stern to stem, left and right by turns. */
    private Vec3 hullPoint(int i) {
        double z = ((i >> 1) / 4.0 - 0.5) * kind.length * 0.96;
        return world(((i & 1) * 2 - 1) * halfWidth(z) * 0.9, kind.draft + 0.15, z);
    }

    private boolean solid(Vec3 p) {
        BlockPos at = BlockPos.containing(p);
        return !level().getBlockState(at).getCollisionShape(level(), at).isEmpty();
    }

    /** How many points of the hull lie in the land. */
    private int aground() {
        int n = 0;
        for (int i = 0; i < HULL_POINTS; i++) if (solid(hullPoint(i))) n++;
        return n;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yRot;
        lerpPitch = xRot;
        lerpSteps = 4;
    }

    @Override
    public double lerpTargetX() { return lerpSteps > 0 ? lerpX : getX(); }

    @Override
    public double lerpTargetY() { return lerpSteps > 0 ? lerpY : getY(); }

    @Override
    public double lerpTargetZ() { return lerpSteps > 0 ? lerpZ : getZ(); }

    @Override
    public float lerpTargetYRot() { return lerpSteps > 0 ? (float) lerpYaw : getYRot(); }

    @Override
    public float lerpTargetXRot() { return lerpSteps > 0 ? (float) lerpPitch : getXRot(); }

    // ------------------------------------------------------------------ boarding and breaking

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isPassenger()) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive()) {
            if (!getPassengers().isEmpty()) return InteractionResult.PASS;
            ItemStack stack = new ItemStack(kind.item());
            if (!player.getInventory().add(stack)) spawnAtLocation(stack);
            discard();
            return InteractionResult.CONSUME;
        }
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || isRemoved() || isInvulnerableTo(source) || amount <= 0) return false;
        if (source.getEntity() != null && hasPassenger(source.getEntity())) return false;
        float left = entityData.get(HEALTH) - amount;
        boolean creative = source.getEntity() instanceof Player p && p.getAbilities().instabuild;
        level().playSound(null, blockPosition(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.NEUTRAL, 0.5F, 0.8F + random.nextFloat() * 0.2F);
        if (left > 0 && !creative) {
            entityData.set(HEALTH, left);
            if (amount >= LOOSENS && level() instanceof ServerLevel level) ShipWreckEntity.loosen(level, this, ShipPiece.PLANK);
            return true;
        }
        breakUp(!creative && source.getEntity() instanceof Player);
        return true;
    }

    private boolean afloat() {
        return !Double.isNaN(water(SeaService.of(level()), getX(), getY() + kind.draft, getZ()));
    }

    /** Server: driven onto rocks at speed. The helmsman's own game stops her, so the server sees only that she stood still. */
    private void ram(double before) {
        if (ramRest > 0) ramRest--;
        if (before < RAM_SPEED || Math.abs(speed) > before * 0.45 || ramRest > 0 || !(level() instanceof ServerLevel level)) return;
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(1.2);
        for (int i = 6; i < HULL_POINTS; i++) {
            if (!solid(hullPoint(i)) && !solid(hullPoint(i).add(ahead))) continue;
            ramRest = 30;
            level.playSound(null, blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 1F, 0.5F);
            hurt(damageSources().flyIntoWall(), (float) (before * RAM_DAMAGE));
            return;
        }
    }

    /** A blow this hard knocks a plank off her; ways over the ground (blocks a tick) that break wood, and the damage for each. */
    private static final float LOOSENS = 6;
    private static final double RAM_SPEED = 0.24, RAM_DAMAGE = 42;
    private int ramRest;

    /** The ship goes to pieces. Whoever is aboard is in the water. */
    public void breakUp(boolean keep) {
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        ejectPassengers();
        int n = (int) (kind.length * 5);
        for (int i = 0; i < n; i++) {
            double z = (random.nextDouble() - 0.5) * kind.length;
            Vec3 p = world((random.nextDouble() * 2 - 1) * halfWidth(z), kind.side * random.nextDouble(), z);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), p.x, p.y, p.z, 4, 0.2, 0.3, 0.2, 0.15);
        }
        level.playSound(null, blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 1.2F, 0.6F);
        // taken apart by hand on land she can be carried off; lost at sea she is only wood on the water
        if (keep && !afloat()) spawnAtLocation(kind.item());
        else ShipWreckEntity.scatter(level, this);
        discard();
    }

    /** The hull is open: whoever looks over the rail into it still means the ship. */
    @Override
    public float getPickRadius() { return 0.5F; }

    @Override
    public ItemStack getPickResult() { return new ItemStack(kind.item()); }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean canBeCollidedWith() { return false; }

    @Override
    public float maxUpStep() { return 0.4F; }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = kind.length * 0.6 + 1;
        return new AABB(getX() - r, getY() - r * 0.5, getZ() - r, getX() + r, getY() + r + 4, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 320 * 320; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Health")) entityData.set(HEALTH, tag.getFloat("Health"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Health", entityData.get(HEALTH));
    }
}
