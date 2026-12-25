package com.projectzero.transport;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.registry.ModEntities;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * An airship under way over the real land (DESIGN-DOCUMENT §36f). It goes straight up from its dock, turns and flies to
 * the other city, rising over whatever stands in the way, and comes straight down onto the dock there, where
 * {@link AirshipDock} turns it into blocks again. Passengers sit, or get up and walk the deck, exactly as on a moving
 * train ({@link TrainRiders}); the bell skips the rest of the flight for everyone aboard.
 */
public class AirshipEntity extends Entity implements WalkableTrain {
    private static final EntityDataAccessor<String> SHIP = SynchedEntityData.defineId(AirshipEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(AirshipEntity.class, EntityDataSerializers.STRING);
    /** The way the head points, degrees. Finer than an entity's own turn: a long ship shook with that. */
    private static final EntityDataAccessor<Float> HEADING = SynchedEntityData.defineId(AirshipEntity.class, EntityDataSerializers.FLOAT);

    private static final TicketType<ChunkPos> TICKET = TicketType.create("pz_airship", Comparator.comparingLong(ChunkPos::toLong));

    /** Blocks a tick: along, up and down; and how fast it gathers way and loses it. */
    private static final double CRUISE = 0.9, CLIMB = 0.38, SINK = 0.3, GATHER = 0.006, EASE = 0.005;
    private static final float TURN = 0.9F;
    /** Keeps this far over the land ahead (looked at this far out), never flies lower than this or higher than that. */
    private static final int CLEAR = 24, LOOK = 176, LOWEST = 236, HIGHEST = 565;
    private static final int CORD_BLACK = 26, CORD_FADE = 110, PATIENCE = 20 * 60;

    private enum Leg { UP, OVER, DOWN, AWAY }

    static final List<AirshipEntity> ACTIVE = new CopyOnWriteArrayList<>();

    // ---- server
    private Leg leg = Leg.UP;
    /** Where it is bound; null for an empty ship that only makes room. */
    AirshipSavedData.@Nullable Stop to;
    private final Set<Long> held = new HashSet<>();
    private final Set<UUID> remount = new HashSet<>();
    private double speed, rise, need = LOWEST;
    private long steppedAt = Long.MIN_VALUE, startedAt, cordAt = -1, darkAt = -1;
    private boolean releasing, carries;
    private int waited;

    // ---- client
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float headingBefore, headingNow;
    private boolean jumped = true;

    private final TrainRiders places = new TrainRiders();

    public AirshipEntity(EntityType<? extends AirshipEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHIP, "");
        builder.define(SEATS, "");
        builder.define(HEADING, 0.0F);
    }

    // ------------------------------------------------------------------ setting out

    private static AirshipEntity launch(ServerLevel level, String ship, Vec3 at, float yaw, AirshipSavedData.@Nullable Stop to, Leg leg) {
        AirshipEntity e = new AirshipEntity(ModEntities.AIRSHIP.get(), level);
        e.entityData.set(SHIP, ship);
        e.entityData.set(HEADING, yaw);
        e.setPos(at);
        e.to = to;
        e.leg = leg;
        e.startedAt = level.getGameTime();
        e.holdGround(level);
        level.addFreshEntity(e);
        ACTIVE.add(e);
        return e;
    }

    /** The moored ship of {@code dock} casts off for {@code to}, or empty and out of the way when that is null. */
    static @Nullable AirshipEntity castOff(ServerLevel level, TrainStationLayout.LotGeom dock, AirshipSavedData.@Nullable Stop to) {
        TrainConsist ship = AirshipDock.moored(level, dock);
        if (ship == null) return null;
        AirshipEntity e = launch(level, ship.id, AirshipDock.berth(dock), AirshipDock.yaw(dock), to, to == null ? Leg.AWAY : Leg.UP);
        AirshipDock.castOff(level, dock, ship);
        return e;
    }

    /** An empty ship comes in over the roofs to lie at a dock that has none. */
    static void comeHome(ServerLevel level, AirshipSavedData.Stop dock) {
        Vec3 berth = AirshipDock.berth(dock.lot());
        Vec3 back = Vec3.directionFromRotation(0, AirshipDock.yaw(dock.lot())).scale(-150);
        launch(level, AirshipDock.homeShip(dock.lot().centerX(), dock.lot().centerZ()),
                new Vec3(berth.x + back.x, Math.max(LOWEST, berth.y + 70), berth.z + back.z), AirshipDock.yaw(dock.lot()), dock, Leg.OVER);
    }

    /** Whether some ship is on its way to this dock. */
    static boolean inbound(ServerLevel level, TrainStationLayout.LotGeom dock) {
        for (AirshipEntity e : ACTIVE) if (e.level() == level && !e.isRemoved() && e.to != null && e.to.sameDock(dock)) return true;
        return false;
    }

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

    /** The angle that turns the ship's own frame (head toward -x) onto a heading. */
    private static double angle(float yaw) {
        return Math.toRadians(90.0F - yaw);
    }

    @Override
    public double @Nullable [] world(double x, double y, double z) {
        TrainConsist c = consist();
        if (c == null || c.anchor == null) return null;
        double a = angle(level().isClientSide() ? headingNow : entityData.get(HEADING));
        double[] w = TrainRiders.toWorld(x - c.anchor[0] - 0.5, z - c.anchor[1] - 0.5, a);
        return new double[]{getX() + w[0], getY() + y, getZ() + w[1], a};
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
        // shift never gets here (TrainEvents turns it into standing up): put whoever is still by the ship back aboard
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

    void take(ServerPlayer p, int seat) {
        places.seat(p, seat);
        carries = true;
        p.startRiding(this, true);
        if (to != null) AirshipService.rememberFlight(p, to);
        syncPlaces();
    }

    /** Someone who left the game: they find themselves on the pier they were flying to when they come back. */
    void drop(ServerPlayer p) {
        releasing = true;
        p.stopRiding();
        releasing = false;
        remount.remove(p.getUUID());
        places.forget(p);
        syncPlaces();
    }

    private List<ServerPlayer> aboard() {
        List<ServerPlayer> l = new ArrayList<>();
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) l.add(p);
        return l;
    }

    @Override
    public void pullCord(ServerPlayer by) {
        ServerLevel level = (ServerLevel) level();
        TrainService.ringCord(level, by);
        if (to == null || cordAt >= 0) return;
        boolean near = leg == Leg.DOWN;
        if (!near) cordAt = level.getGameTime();
        for (ServerPlayer p : aboard()) TrainService.cordNotice(p, near ? "cord_nearly_there" : "cord_pulled", by);
    }

    // ------------------------------------------------------------------ flying

    static void tickAll(ServerLevel level) {
        for (AirshipEntity e : ACTIVE) {
            if (e.isRemoved()) ACTIVE.remove(e);
            else if (e.level() == level) e.step(level);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            step(level);
            return;
        }
        headingBefore = headingNow;
        float want = entityData.get(HEADING);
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

    private void step(ServerLevel level) {
        long now = level.getGameTime();
        if (steppedAt == now) return;
        steppedAt = now;
        if (now % 10 == 0) {
            holdGround(level);
            need = clearance(level);
        }
        for (Iterator<UUID> it = remount.iterator(); it.hasNext(); ) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(it.next());
            it.remove();
            if (p != null && p.isAlive() && p.level() == level && p.distanceToSqr(this) < 64 * 64) p.startRiding(this, true);
            else if (p != null) places.forget(p);
            syncPlaces();
        }
        if (carries && getPassengers().isEmpty()) {
            discard();
            return;
        }
        if (cordAt >= 0 && to != null && skip(level, now)) return;
        switch (leg) {
            case UP -> up();
            case OVER -> over(level);
            case DOWN -> down(level, now);
            case AWAY -> {
                climb(getY() + 40);
                go(Vec3.directionFromRotation(0, entityData.get(HEADING)), now - startedAt > 160 ? 0.7 : 0);
                if (now - startedAt > 20 * 40) discard();
            }
        }
        if (now % 90 == 0) level.playSound(null, blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT, 0.25F, 0.5F);
        if (now % 40 == 0 && leg != Leg.AWAY && to != null) {
            Vec3 d = AirshipDock.berth(to.lot()).subtract(position());
            for (ServerPlayer p : aboard()) {
                p.displayClientMessage(Component.translatable("notice.projectzero.airship.on_the_way", to.townName(), (int) d.horizontalDistance()), true);
            }
        }
    }

    private void climb(double want) {
        double gap = want - getY(), v = Mth.clamp(gap * 0.025, -SINK, CLIMB);
        rise += Mth.clamp(v - rise, -0.012, 0.012);
        setPos(getX(), getY() + rise, getZ());
    }

    private void go(Vec3 way, double most) {
        speed = speed < most ? Math.min(most, speed + GATHER) : Math.max(most, speed - 0.02);
        setPos(getX() + way.x * speed, getY(), getZ() + way.z * speed);
    }

    private void turn(float want) {
        float yaw = entityData.get(HEADING);
        entityData.set(HEADING, Mth.wrapDegrees(yaw + Mth.clamp(Mth.wrapDegrees(want - yaw) * 0.05F, -TURN, TURN)));
    }

    /** Straight up until it is over everything between it and the open sky. */
    private void up() {
        climb(need + 6);
        if (getY() > need - 8) leg = Leg.OVER;
    }

    private void over(ServerLevel level) {
        if (to == null) {
            discard();
            return;
        }
        Vec3 berth = AirshipDock.berth(to.lot());
        double dx = berth.x - getX(), dz = berth.z - getZ(), far = Math.hypot(dx, dz);
        climb(need);
        boolean near = far < 90;
        turn(near ? AirshipDock.yaw(to.lot()) : (float) Math.toDegrees(Math.atan2(-dx, dz)));
        if (far < 0.6) {
            speed = 0;
            setPos(berth.x, getY(), berth.z);
            leg = Leg.DOWN;
            waited = 0;
            return;
        }
        // slower while it is still too low for what is ahead, and at a stop where the land ahead is not there yet
        double low = Mth.clamp(1.0 - (need - 4 - getY()) / 22.0, 0.0, 1.0);
        Vec3 way = new Vec3(dx / far, 0, dz / far);
        double most = Math.min(CRUISE * low, Math.max(0.04, Math.sqrt(2 * EASE * far)));
        BlockPos next = BlockPos.containing(getX() + way.x * 40, getY(), getZ() + way.z * 40);
        if (!level.hasChunkAt(next)) most = 0;
        if (speed > far) speed = far;
        go(way, most);
    }

    private void down(ServerLevel level, long now) {
        if (to == null) return;
        Vec3 berth = AirshipDock.berth(to.lot());
        turn(AirshipDock.yaw(to.lot()));
        boolean free = AirshipDock.loaded(level, to.lot());
        if (free && AirshipDock.moored(level, to.lot()) != null) {
            free = false;
            // the ship lying there makes room, unless its own passengers are about to leave with it
            if (!AirshipService.boarding(level, to.lot()) || waited > PATIENCE) castOff(level, to.lot(), null);
        }
        boolean clear = free && ACTIVE.stream().noneMatch(o -> o != this && o.level() == level && !o.isRemoved()
                && Math.abs(o.getX() - berth.x) < 60 && Math.abs(o.getZ() - berth.z) < 60 && o.getY() < getY() && o.getY() > berth.y - 5);
        double left = getY() - berth.y;
        if (!clear && left < 70) {
            waited++;
            rise = 0;
            return;
        }
        double v = Math.min(SINK, Math.max(0.03, Math.sqrt(2 * 0.0025 * left)));
        rise += Mth.clamp(-v - rise, -0.012, 0.03);
        setPos(berth.x, Math.max(berth.y, getY() + rise), berth.z);
        if (left > 0.02 || Math.abs(Mth.wrapDegrees(AirshipDock.yaw(to.lot()) - entityData.get(HEADING))) > 0.5F && waited++ < 200) return;
        land(level);
    }

    private void land(ServerLevel level) {
        AirshipSavedData.Stop stop = to;
        TrainConsist ship = consist();
        if (stop == null || ship == null) return;
        List<ServerPlayer> people = aboard();
        List<TrainRiders.Place> where = new ArrayList<>();
        for (ServerPlayer p : people) where.add(places.get(p));
        releasing = true;
        ejectPassengers();
        AirshipDock.moor(level, stop.lot(), ship);
        for (int i = 0; i < people.size(); i++) {
            ServerPlayer p = people.get(i);
            TrainRiders.Place at = where.get(i);
            if (at != null && !at.standing()) {
                StationTemplate.Seat s = ship.seats.get(Math.floorMod(at.seat, ship.seats.size()));
                AirshipService.sit(p, level, AirshipDock.world(stop.lot(), ship, s.x(), s.y(), s.z()), stop.lot(), "airship:arrived", at.seat);
            } else {
                double[] w = at == null ? null : world(at.x, at.y, at.z);
                BlockPos pier = AirshipDock.pier(stop.lot());
                if (w != null) p.teleportTo(w[0], w[1] + 0.05, w[2]);
                else p.teleportTo(pier.getX() + 0.5, pier.getY(), pier.getZ() + 0.5);
            }
            AirshipService.flightOver(p);
            SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.airship.arrived", stop.townName()));
        }
        level.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6F, 0.8F);
        AirshipService.landed(level, stop);
        discard();
    }

    /** The bell was rung: once the far dock is there the screen goes dark, and the ship is above it. True while dark. */
    private boolean skip(ServerLevel level, long now) {
        if (darkAt < 0) {
            if (leg == Leg.DOWN) {
                cordAt = -1;
                return false;
            }
            if (!AirshipDock.loaded(level, to.lot())) return false;
            darkAt = now;
            for (ServerPlayer p : aboard()) ModNetwork.sendToPlayer(p, new TrainFadePacket(to.townName(), "Fair wind", CORD_FADE));
            return true;
        }
        if (now - darkAt < CORD_BLACK) return true;
        Vec3 berth = AirshipDock.berth(to.lot());
        speed = rise = 0;
        setPos(berth.x, berth.y + 62, berth.z);
        entityData.set(HEADING, AirshipDock.yaw(to.lot()));
        leg = Leg.DOWN;
        waited = 0;
        cordAt = darkAt = -1;
        return false;
    }

    // ------------------------------------------------------------------ the land below

    /** How high it has to be for what stands ahead, from the land that is loaded there. */
    private double clearance(ServerLevel level) {
        if (to == null) return LOWEST;
        Vec3 berth = AirshipDock.berth(to.lot());
        double dx = berth.x - getX(), dz = berth.z - getZ(), far = Math.max(1, Math.hypot(dx, dz));
        dx /= far;
        dz /= far;
        double most = Math.max(LOWEST, berth.y + 60);
        for (int d = 0; d <= Math.min(LOOK, far); d += 8) {
            for (int side = -16; side <= 16; side += 8) {
                int x = Mth.floor(getX() + dx * d - dz * side), z = Mth.floor(getZ() + dz * d + dx * side);
                if (level.hasChunk(x >> 4, z >> 4)) most = Math.max(most, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + CLEAR);
            }
        }
        return Math.min(HIGHEST, most);
    }

    private void holdGround(ServerLevel level) {
        Set<Long> want = new HashSet<>();
        want.add(chunkPosition().toLong());
        if (to != null) {
            Vec3 way = AirshipDock.berth(to.lot()).subtract(position());
            double far = way.horizontalDistance();
            if (leg == Leg.OVER || leg == Leg.UP) {
                for (int d = 24; d <= Math.min(LOOK, far); d += 24) {
                    want.add(new ChunkPos(BlockPos.containing(getX() + way.x / far * d, 0, getZ() + way.z / far * d)).toLong());
                }
            }
            if (far < 500 || cordAt >= 0) {
                for (int x = 0; x < AirshipDock.WIDTH; x += 16) {
                    for (int z = 0; z < AirshipDock.DEPTH; z += 16) want.add(new ChunkPos(to.lot().toWorld(x, 0, z)).toLong());
                }
            }
        }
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
            for (long k : held) level.getChunkSource().removeRegionTicket(TICKET, new ChunkPos(k), 2, new ChunkPos(k));
            held.clear();
        }
        super.remove(reason);
    }

    // ------------------------------------------------------------------ an entity as big as a ship

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 42, getY() - 10, getZ() - 42, getX() + 42, getY() + 42, getZ() + 42);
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
