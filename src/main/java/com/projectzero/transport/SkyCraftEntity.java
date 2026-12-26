package com.projectzero.transport;

import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * What an airship and a cable car have in common (DESIGN-DOCUMENT §36f): one {@link TrainConsist} in the air, steered by
 * the middle of its deck, with passengers who sit or walk about in it exactly as on a moving train ({@link TrainRiders}).
 */
public abstract class SkyCraftEntity extends Entity implements WalkableTrain {
    private static final EntityDataAccessor<String> SHIP = SynchedEntityData.defineId(SkyCraftEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(SkyCraftEntity.class, EntityDataSerializers.STRING);
    /** The way the head points, degrees. Finer than an entity's own turn: a long ship shook with that. */
    private static final EntityDataAccessor<Float> HEADING = SynchedEntityData.defineId(SkyCraftEntity.class, EntityDataSerializers.FLOAT);

    static final TicketType<ChunkPos> TICKET = TicketType.create("pz_sky_craft", Comparator.comparingLong(ChunkPos::toLong));

    // ---- server
    private final Set<Long> held = new HashSet<>();
    private final Set<UUID> remount = new HashSet<>();
    private long steppedAt = Long.MIN_VALUE;
    private boolean releasing;

    // ---- client
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float headingBefore, headingNow;
    private boolean jumped = true;

    protected final TrainRiders places = new TrainRiders();

    protected SkyCraftEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** One tick of the flight, on the server. */
    protected abstract void fly(ServerLevel level, long now);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHIP, "");
        builder.define(SEATS, "");
        builder.define(HEADING, 0.0F);
    }

    protected void setShip(String id) { entityData.set(SHIP, id); }

    protected float heading() { return entityData.get(HEADING); }

    protected void setHeading(float yaw) { entityData.set(HEADING, yaw); }

    // ------------------------------------------------------------------ the riders

    @Override
    public @Nullable TrainConsist consist() {
        String id = entityData.get(SHIP);
        return id.isEmpty() ? null : TrainConsist.get(id);
    }

    @Override
    public TrainRiders riders() { return places; }

    @Override
    public boolean holdsRiders() { return !releasing && !isRemoved(); }

    @Override
    public long crew() { return 0L; }

    @Override
    public Set<Integer> ticketSeats() { return Set.of(); }

    /** The angle that turns the craft's own frame (head toward -x) onto a heading. */
    private static double angle(float yaw) {
        return Math.toRadians(90.0F - yaw);
    }

    @Override
    public double @Nullable [] world(double x, double y, double z) {
        TrainConsist c = consist();
        if (c == null || c.anchor == null) return null;
        double a = angle(level().isClientSide() ? headingNow : heading());
        double[] w = TrainRiders.toWorld(x - c.anchor[0] - 0.5, z - c.anchor[1] - 0.5, a);
        double u = x - c.anchor[0] - 0.5, v = z - c.anchor[1] - 0.5;
        return new double[]{getX() + w[0], getY() + y + sway(0, 1F) - u * sway(1, 1F) + v * sway(2, 1F), getZ() + w[1], a};
    }

    /** Client: what the craft is lifted by (0), how far its head is up (1) and its side toward +z (2), in radians: only ships at sea have any. */
    public float sway(int i, float partialTick) {
        return 0;
    }

    /** Client: the heading as it is drawn between two ticks, as the same angle {@link #world} gives. */
    public double drawnAngle(float partialTick) {
        return angle(Mth.rotLerp(partialTick, headingBefore, headingNow));
    }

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
    protected boolean canAddPassenger(Entity passenger) {
        TrainConsist c = consist();
        return c != null && getPassengers().size() < Math.max(1, c.seats.size());
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide()) return;
        // shift never gets here (TrainEvents turns it into standing up): put whoever is still by the craft back aboard
        if (holdsRiders() && passenger instanceof ServerPlayer) remount.add(passenger.getUUID());
        syncPlaces();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (!places.position(this, passenger, move)) super.positionRider(passenger, move);
        if (level().isClientSide() && jumped) {
            passenger.xo = passenger.xOld = passenger.getX();
            passenger.yo = passenger.yOld = passenger.getY();
            passenger.zo = passenger.zOld = passenger.getZ();
        }
    }

    @Override
    public boolean shouldRiderSit() { return !TrainRiders.drawnStanding; }

    /** Someone who left the game: they find themselves where they were going when they come back. */
    void drop(ServerPlayer p) {
        releasing = true;
        p.stopRiding();
        releasing = false;
        remount.remove(p.getUUID());
        places.forget(p);
        syncPlaces();
    }

    protected List<ServerPlayer> aboard() {
        List<ServerPlayer> l = new ArrayList<>();
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) l.add(p);
        return l;
    }

    /**
     * The craft has come to rest where {@code moor} puts it down as blocks: whoever sat sits on in the same seat, whoever
     * stood stands where they stood. The entity is gone after this.
     */
    protected void setDown(ServerLevel level, Runnable moor, Function<StationTemplate.Seat, BlockPos> seatAt, float yaw, String seatId,
                           BlockPos platform, Component notice) {
        TrainConsist ship = consist();
        List<ServerPlayer> people = aboard();
        List<TrainRiders.Place> where = new ArrayList<>();
        for (ServerPlayer p : people) where.add(places.get(p));
        releasing = true;
        ejectPassengers();
        moor.run();
        for (int i = 0; i < people.size(); i++) {
            ServerPlayer p = people.get(i);
            TrainRiders.Place at = where.get(i);
            if (ship != null && at != null && !at.standing()) {
                sit(p, level, seatAt.apply(ship.seats.get(Math.floorMod(at.seat, ship.seats.size()))), yaw, seatId, at.seat);
            } else {
                double[] w = at == null ? null : world(at.x, at.y, at.z);
                if (w != null) p.teleportTo(w[0], w[1] + 0.05, w[2]);
                else p.teleportTo(platform.getX() + 0.5, platform.getY(), platform.getZ() + 0.5);
            }
            tripOver(p);
            SystemNotices.system(p, NoticeType.QUEST, notice);
        }
        discard();
    }

    /** Sits a player down on a seat of a moored craft. */
    static void sit(ServerPlayer p, ServerLevel level, BlockPos pos, float yaw, String id, int seat) {
        p.teleportTo(pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5);
        TrainSeatEntity e = TrainSeatEntity.createAt(level, pos, yaw, id, seat + 1);
        level.addFreshEntity(e);
        p.startRiding(e, true);
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
    }

    // ------------------------------------------------------------------ leaving the game on the way

    private static final String TAG_TRIP = "pz_sky_trip";

    static void rememberTrip(ServerPlayer p, BlockPos platform) {
        CompoundTag t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putLong("pos", platform.asLong());
        p.getPersistentData().put(TAG_TRIP, t);
    }

    static void tripOver(ServerPlayer p) {
        p.getPersistentData().remove(TAG_TRIP);
    }

    /** Back in the game after leaving it on the way: they stand on the platform they were bound for. */
    static void finishTrip(ServerPlayer p) {
        CompoundTag t = p.getPersistentData().getCompound(TAG_TRIP);
        tripOver(p);
        if (t.isEmpty() || !p.level().dimension().location().toString().equals(t.getString("dim"))) return;
        BlockPos at = BlockPos.of(t.getLong("pos"));
        p.serverLevel().getChunk(at);
        p.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
    }

    // ------------------------------------------------------------------ moving

    /** Once a tick, from the entity's own tick or, where entities don't tick, from the level's. */
    void step(ServerLevel level) {
        long now = level.getGameTime();
        if (steppedAt == now) return;
        steppedAt = now;
        for (Iterator<UUID> it = remount.iterator(); it.hasNext(); ) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(it.next());
            it.remove();
            if (p != null && p.isAlive() && p.level() == level && p.distanceToSqr(this) < 64 * 64) p.startRiding(this, true);
            else if (p != null) places.forget(p);
            syncPlaces();
        }
        fly(level, now);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            step(level);
            return;
        }
        headingBefore = headingNow;
        float want = heading();
        jumped = tickCount <= 1 || lerpSteps > 0 && position().distanceToSqr(lerpX, lerpY, lerpZ) > 32 * 32;
        if (jumped) {
            headingBefore = headingNow = want;
            if (lerpSteps > 0) setPos(lerpX, lerpY, lerpZ);
            lerpSteps = 0;
            setOldPosAndRot();
            return;
        }
        headingNow += Mth.wrapDegrees(want - headingNow) / 3.0F;
        if (lerpSteps > 0) {
            setPos(getX() + (lerpX - getX()) / lerpSteps, getY() + (lerpY - getY()) / lerpSteps, getZ() + (lerpZ - getZ()) / lerpSteps);
            lerpSteps--;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpSteps = 3;
    }

    /** Keeps exactly these chunks loaded from now on. */
    protected void hold(ServerLevel level, Set<Long> want) {
        for (long k : want) {
            if (held.add(k)) level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(k), 2, new ChunkPos(k));
        }
        for (Iterator<Long> it = held.iterator(); it.hasNext(); ) {
            long k = it.next();
            if (want.contains(k)) continue;
            level.getChunkSource().removeRegionTicket(TICKET, new ChunkPos(k), 2, new ChunkPos(k));
            it.remove();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            releasing = true;
            hold(level, Set.of());
        }
        super.remove(reason);
    }

    // ------------------------------------------------------------------ an entity as big as a ship

    @Override
    public AABB getBoundingBoxForCulling() {
        TrainConsist c = consist();
        double r = c == null ? 42 : Math.max(c.length, c.width) * 0.7 + 1;
        return new AABB(getX() - r, getY() - 10, getZ() - r, getX() + r, getY() + (c == null ? 42 : c.height + 2), getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return true; }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean isAttackable() { return false; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
