package com.projectzero.transport;

import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A train pulling into or out of a station (DESIGN-DOCUMENT §16f, live trains). One entity draws the whole consist.
 *
 * <p>The entity itself never moves: it stands at the train's stopping place and both sides work out how far
 * along the track the train is from the game time ({@link #offsetAt}), so the motion is perfectly smooth and costs
 * no position packets. Passengers ride it in its seats or on their feet ({@link TrainRiders}). A train that has
 * stopped is swapped for real blocks by {@link StationTraffic}, so people walk through it like any building; while
 * it moves it is this entity. It is only drawn between its two clip columns, the black back walls of the station's
 * tunnels, which is where trains appear and disappear: nobody ever sees one spawn.
 */
public class TrainEntity extends Entity implements WalkableTrain {
    public static final byte ARRIVE = 0, DEPART = 1, PASS = 2;
    /** Line speed in blocks per tick (14 blocks a second, the same as the journey). */
    public static final double SPEED = 0.7;

    private static final EntityDataAccessor<String> CONSIST = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<BlockPos> ANCHOR = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Direction> FORWARD = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> DIST = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CLIP_LO = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CLIP_HI = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
    /** The bend onto the line's track (stations on the line): from along A0 to A1 the train shifts LAT blocks sideways. */
    private static final EntityDataAccessor<Integer> MERGE_A0 = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MERGE_A1 = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MERGE_LAT = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
    /** The server's game time, written every tick: the client never runs the train ahead of the last one it saw. */
    private static final EntityDataAccessor<Long> SERVER_NOW = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.LONG);
    /** Where each passenger is ({@link TrainRiders#encode}). */
    private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.STRING);

    /** Seed of the people aboard ({@link TrainCrew}); 0: nobody. */
    private static final EntityDataAccessor<Long> CREW = SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.LONG);

    /** Set by the station while it lets passengers off on purpose (otherwise a rider who comes off is put back). */
    boolean releasing;
    private final List<UUID> remount = new ArrayList<>();
    private final TrainRiders places = new TrainRiders();
    /** A passenger pulled the cord while the train was still pulling out: the ride along the line skips at once. */
    boolean cordPulled;

    public TrainEntity(EntityType<? extends TrainEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static TrainEntity create(ServerLevel level, String consist, BlockPos anchor, Direction forward, byte phase,
                                     long start, double dist, int clipLo, int clipHi) {
        TrainEntity e = new TrainEntity(ModEntities.TRAIN.get(), level);
        e.entityData.set(CONSIST, consist);
        e.entityData.set(ANCHOR, anchor);
        e.entityData.set(FORWARD, forward);
        e.entityData.set(PHASE, phase);
        e.entityData.set(START, start);
        e.entityData.set(DIST, (float) dist);
        e.entityData.set(CLIP_LO, clipLo);
        e.entityData.set(CLIP_HI, clipHi);
        e.setPos(anchor.getX() + 0.5, anchor.getY() + 1.0, anchor.getZ() + 0.5);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CONSIST, "");
        builder.define(ANCHOR, BlockPos.ZERO);
        builder.define(FORWARD, Direction.WEST);
        builder.define(PHASE, ARRIVE);
        builder.define(START, 0L);
        builder.define(DIST, 0.0F);
        builder.define(CLIP_LO, Integer.MIN_VALUE);
        builder.define(CLIP_HI, Integer.MAX_VALUE);
        builder.define(MERGE_A0, 0);
        builder.define(MERGE_A1, 0);
        builder.define(MERGE_LAT, 0);
        builder.define(SEATS, "");
        builder.define(SERVER_NOW, 0L);
        builder.define(CREW, 0L);
    }

    // ------------------------------------------------------------------ the motion

    public String consistId() { return entityData.get(CONSIST); }
    public @Nullable TrainConsist consist() { return TrainConsist.get(consistId()); }
    public BlockPos anchor() { return entityData.get(ANCHOR); }
    public Direction forward() { return entityData.get(FORWARD); }
    public byte phase() { return entityData.get(PHASE); }
    public int clipLo() { return entityData.get(CLIP_LO); }
    public int clipHi() { return entityData.get(CLIP_HI); }
    public double dist() { return entityData.get(DIST); }

    /**
     * Sets the bend onto the line's track: between along coordinates {@code a0} and {@code a1} the train eases
     * {@code lat} blocks over toward {@link Direction#getClockWise()} of its forward direction (negative: the other
     * way), so a train on a side track runs on along the line instead of off the end of its rails.
     */
    public void setMerge(int a0, int a1, int lat) {
        entityData.set(MERGE_A0, a0);
        entityData.set(MERGE_A1, a1);
        entityData.set(MERGE_LAT, lat);
    }

    public void setCrew(long seed) { entityData.set(CREW, seed); }
    public long crew() { return entityData.get(CREW); }

    /** Consist seats the riders sit in or have booked: nobody else is put there. */
    public java.util.Set<Integer> takenSeats() {
        java.util.Set<Integer> out = new java.util.TreeSet<>();
        TrainConsist c = consist();
        if (c == null || c.seats.isEmpty()) return out;
        for (Entity p : getPassengers()) {
            TrainRiders.Place at = places.get(p);
            if (at == null) continue;
            out.add(Math.floorMod(at.home, c.seats.size()));
            if (!at.standing()) out.add(Math.floorMod(at.seat, c.seats.size()));
        }
        return out;
    }

    @Override
    public java.util.Set<Integer> ticketSeats() { return takenSeats(); }

    public boolean merges() { return entityData.get(MERGE_LAT) != 0 && !entityData.get(MERGE_A0).equals(entityData.get(MERGE_A1)); }

    /** Sideways shift (blocks, toward the clockwise side of forward) at a world along coordinate. */
    public double lateralAt(double along) {
        if (!merges()) return 0;
        double a0 = entityData.get(MERGE_A0), a1 = entityData.get(MERGE_A1);
        double t = Math.max(0.0, Math.min(1.0, (along - a0) / (a1 - a0)));
        return entityData.get(MERGE_LAT) * t * t * (3.0 - 2.0 * t);
    }

    /** How the car at consist point (x, z) stands off a straight train whose head is at {@code front} ({@link TrainCars#inStation}). */
    public double[] lean(double front, double x, double z) {
        TrainConsist c = consist();
        return c == null ? new double[3] : TrainCars.inStation(this, c, front, x, z);
    }

    /** Ticks the whole phase takes. */
    public static double duration(byte phase, double dist) {
        return phase == PASS ? 2.0 * dist / SPEED : 2.0 * dist / SPEED;
    }

    /** Signed distance along {@link #forward()} from the stopping place, {@code t} ticks into a phase. */
    public static double offset(byte phase, double dist, double t) {
        double T = duration(phase, dist);
        if (T <= 0) return 0;
        double u = Math.max(0.0, Math.min(1.0, t / T));
        return switch (phase) {
            case ARRIVE -> -dist * (1.0 - u) * (1.0 - u);     // braking to a stand at the platform
            case DEPART -> dist * u * u;                        // pulling away
            default -> -dist + 2.0 * dist * u;                 // running straight through at line speed
        };
    }

    /** Ticks into a phase at which the train is {@code o} blocks along (inverse of {@link #offset}). */
    public static double timeAtOffset(byte phase, double dist, double o) {
        double T = duration(phase, dist);
        if (dist <= 0) return 0;
        return switch (phase) {
            case ARRIVE -> T * (1.0 - Math.sqrt(Math.max(0.0, Math.min(1.0, -o / dist))));
            case DEPART -> T * Math.sqrt(Math.max(0.0, Math.min(1.0, o / dist)));
            default -> T * Math.max(0.0, Math.min(1.0, (o + dist) / (2.0 * dist)));
        };
    }

    public double elapsed(float partialTick) {
        long now = level().getGameTime();
        if (level().isClientSide()) {
            // A server that stalls (a town generating) stops sending time, but the client's clock runs on: hold
            // the train where the server last had it, so riders never pass into the tunnel ahead of the fade.
            long seen = entityData.get(SERVER_NOW);
            if (seen > 0 && now > seen + 2) return seen + 2 - entityData.get(START);
        }
        return now - entityData.get(START) + partialTick;
    }

    public double offsetAt(float partialTick) {
        return offset(phase(), dist(), elapsed(partialTick));
    }

    public boolean finished() {
        return elapsed(0) >= duration(phase(), dist());
    }

    /** Along-track coordinate of a world block (x or z, signed so it grows in the direction of travel). */
    public static int along(Direction forward, int x, int z) {
        return x * forward.getStepX() + z * forward.getStepZ();
    }

    /** Whether any of the train is over this box now (what is still behind the clip walls does not count). */
    boolean over(AABB box) {
        TrainConsist c = consist();
        if (c == null) return false;
        Direction f = forward(), p = f.getClockWise();
        BlockPos a = anchor();
        double at = along(f, a.getX(), a.getZ()) + offsetAt(0.0F);
        for (int k = 0; k <= c.length; k += 4) {
            double along = at - k;
            if (along < clipLo() || along > clipHi()) continue;
            double lat = lateralAt(along) - 2.0, on = along - along(f, a.getX(), a.getZ());     // the train's middle row
            if (box.contains(a.getX() + 0.5 + f.getStepX() * on + p.getStepX() * lat, box.getCenter().y,
                    a.getZ() + 0.5 + f.getStepZ() * on + p.getStepZ() * lat)) return true;
        }
        return false;
    }

    /** Whether the last of the train has passed this block. */
    boolean clearOf(BlockPos p) {
        TrainConsist c = consist();
        Direction f = forward();
        BlockPos a = anchor();
        return c == null || along(f, a.getX(), a.getZ()) + offsetAt(0.0F) - c.length > along(f, p.getX(), p.getZ()) + 2;
    }

    // ------------------------------------------------------------------ riding

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        TrainConsist c = consist();
        return c != null && getPassengers().size() < Math.max(1, c.seats.size());
    }

    /** World position (block) of consist seat {@code i} when the train stands at its stop. */
    public @Nullable BlockPos seatBlock(int i) {
        TrainConsist c = consist();
        if (c == null || c.seats.isEmpty()) return null;
        StationTemplate.Seat s = c.seats.get(Math.floorMod(i, c.seats.size()));
        int[] o = TrainConsist.offset(forward(), s.x(), s.y(), s.z());
        return anchor().offset(o[0], o[1], o[2]);
    }

    /** Which way a sitter in consist seat {@code i} looks, for a train running {@code forward}. */
    public @Nullable Direction seatLook(int i) {
        TrainConsist c = consist();
        if (c == null || c.seats.isEmpty()) return null;
        Direction local = c.seats.get(Math.floorMod(i, c.seats.size())).look();
        return TrainConsist.rotationFor(forward()).rotate(local);
    }

    /** Seats a passenger in consist seat {@code seatIndex} (0-based). */
    public boolean board(Entity passenger, int seatIndex) {
        places.seat(passenger, seatIndex);
        if (!passenger.startRiding(this, true)) {
            places.forget(passenger);
            return false;
        }
        syncPlaces();
        return true;
    }

    /** Lets one rider off without putting them back. */
    void letGo(Entity passenger) {
        boolean was = releasing;
        releasing = true;
        passenger.stopRiding();
        releasing = was;
    }

    @Override
    public TrainRiders riders() { return places; }

    @Override
    public boolean holdsRiders() { return !releasing && !isRemoved(); }

    @Override
    public boolean shouldRiderSit() { return !TrainRiders.drawnStanding; }

    @Override
    public void syncPlaces() {
        if (!level().isClientSide()) entityData.set(SEATS, places.encode(getPassengers()));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SEATS.equals(key) && level().isClientSide()) places.decode(entityData.get(SEATS));
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        syncPlaces();
    }

    public int seatIndexOf(Entity passenger) {
        TrainRiders.Place p = places.get(passenger);
        return p == null ? 0 : p.standing() ? p.home : p.seat;
    }

    @Override
    public double @Nullable [] world(double x, double y, double z) {
        if (consist() == null) return null;
        // the client draws the rider one tick behind its position (it lerps from the last one), so place them a
        // tick ahead there: otherwise a seated rider visibly slid back through the carriage at speed
        double o = offsetAt(level().isClientSide() ? 1.0F : 0.0F);
        Direction f = forward(), p = f.getClockWise();
        Vec3 at = TrainCrewLive.at(anchor(), f, x - 0.5, y, z - 0.5);
        double along = f.getStepX() * (at.x - 0.5) + f.getStepZ() * (at.z - 0.5) + o;
        double[] lean = lean(along + x, x, z);
        double cos = Math.cos(lean[2]), sin = Math.sin(lean[2]);
        double tx = f.getStepX() * cos + p.getStepX() * sin, tz = f.getStepZ() * cos + p.getStepZ() * sin;
        double on = o + lean[0], lat = lean[1];
        return new double[]{at.x + f.getStepX() * on + p.getStepX() * lat, at.y, at.z + f.getStepZ() * on + p.getStepZ() * lat,
                Math.atan2(tz, -tx)};
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!places.position(this, passenger, move)) super.positionRider(passenger, move);
    }

    @Override
    public void pullCord(ServerPlayer by) {
        TrainService.ringCord((ServerLevel) level(), by);
        boolean leaving = phase() == DEPART;
        if (leaving && cordPulled) return;
        cordPulled = leaving;
        for (Entity e : getPassengers()) {
            if (e instanceof ServerPlayer sp) TrainService.cordNotice(sp, leaving ? "cord_pulled" : "cord_nearly_there", by);
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide()) return;
        // whoever comes off a moving train is put back where they were: there is nowhere to step off to
        if (holdsRiders() && passenger instanceof Player
                && passenger.level() == level() && passenger.distanceToSqr(this) < 160 * 160) {
            remount.add(passenger.getUUID());
        } else {
            places.forget(passenger);
        }
        syncPlaces();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        entityData.set(SERVER_NOW, level().getGameTime());
        if (!getPassengers().isEmpty()) goAlong();
        if (!remount.isEmpty()) {
            for (UUID id : remount) {
                Player p = level().getPlayerByUUID(id);
                if (p != null && p.isAlive() && p.getVehicle() == null && p.level() == level()) {
                    p.startRiding(this, true);
                }
            }
            remount.clear();
        }
        // nothing outlives its run by long: the station removes it, this is only the safety net
        if (elapsed(0) > duration(phase(), dist()) + 200 && getPassengers().isEmpty()) {
            discard();
        }
    }

    /**
     * With passengers the entity itself runs along with the train. Everything is drawn and placed from the anchor, so
     * nobody sees the difference, but the game only shows a player entities near them and only ticks land near them: a
     * train that comes in from the far end of a long station track lost its passengers when it waited at the stop.
     */
    void goAlong() {
        Direction f = forward();
        double o = offsetAt(0.0F);
        BlockPos a = anchor();
        setPos(a.getX() + 0.5 + f.getStepX() * o, a.getY() + 1.0, a.getZ() + 0.5 + f.getStepZ() * o);
    }

    // ------------------------------------------------------------------ an entity that is only a picture

    @Override
    public AABB getBoundingBoxForCulling() {
        TrainConsist c = consist();
        double r = (c != null ? c.length : 64) + dist() + 8 + Math.abs(entityData.get(MERGE_LAT));
        BlockPos a = anchor();
        return new AABB(a.getX() - r, a.getY() - 3, a.getZ() - r, a.getX() + r, a.getY() + 10, a.getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 320.0 * 320.0;
    }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean canBeCollidedWith() { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean isAttackable() { return false; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
