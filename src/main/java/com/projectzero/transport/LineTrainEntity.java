package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.network.LineTrainPathPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The train that carries passengers between towns along the real overland rail line, through real generated land
 * (DESIGN-DOCUMENT §16f; Russell chose this over the old picture scenery, 2026-12-19).
 *
 * <p>The server runs it along a {@link LinePath} (the line's centre cells): it only drives on while the chunks ahead
 * are loaded and ticking, so it never runs off the edge of the generated world, and it asks for them ahead of time
 * with a short-lived ticket. Clients get the path once ({@link LineTrainPathPacket}) and the distance along it
 * every tick, and draw each block column of the consist at its own place on the path, so the train bends round
 * the curves. Riders sit in the consist's seats; sneaking skips the rest of the ride.
 */
public class LineTrainEntity extends Entity {
    private static final EntityDataAccessor<String> CONSIST = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DIST = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.FLOAT);
    /** The people aboard ({@link TrainCrew}): their seed, the riders' seats and when the conductor's round began. */
    private static final EntityDataAccessor<Long> CREW = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> TICKETS = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> ROUND = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.STRING);

    /** Held while the train needs a chunk (added and taken away by the train itself; re-adding does not refresh a timed ticket). */
    private static final TicketType<ChunkPos> AHEAD_TICKET =
            TicketType.create("pz_line_train", Comparator.comparingLong(ChunkPos::toLong));


    /** Cruising speed, blocks per tick (18 blocks a second). */
    static final double CRUISE = 0.9;
    static final double ACCEL = 0.012, BRAKE = 0.05;
    /** The screen is black from about here (ticks after a fade starts) until the fade lifts. */
    static final int FADE_BLACK = 16;

    /** Client: paths by entity id (the packet can arrive before or after the entity). */
    private static final Map<Integer, LinePath> CLIENT_PATHS = new ConcurrentHashMap<>();

    /** Logs progress every 10 s (set by /pz train linetest). */
    static boolean debug;
    /** Debug: chunks round the train held as a rider's view would load them (/pz train linetest <radius>). */
    static int debugView;
    private @Nullable ChunkPos viewAt;
    static final List<LineTrainEntity> WATCH = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Debug: from the level tick, whether each test train is still ticking and why not. */
    static void debugWatch(ServerLevel level) {
        if (!debug || level.getGameTime() % 1200 != 0) return;
        for (LineTrainEntity e : WATCH) {
            if (e.level() != level) continue;
            ChunkPos c = e.chunkPosition();
            ProjectZero.LOGGER.info("Watch line train {}: removed {} ({}), tickCount {}, chunk {}, entityTicking {}, inRange {}, held {}, loaded {}",
                    e.getId(), e.isRemoved(), e.getRemovalReason(), e.tickCount, c, level.isPositionEntityTicking(e.blockPosition()),
                    level.getChunkSource().chunkMap.getDistanceManager().inEntityTickingRange(c.toLong()),
                    e.held.contains(c.toLong()), level.hasChunk(c.x, c.z));
            if (e.isRemoved()) WATCH.remove(e);
        }
    }

    // ---- server state
    @Nullable LinePath path;
    @Nullable TrainSavedData.TrainLink link;
    final List<TrainService.PendingPassenger> riders = new ArrayList<>();
    private final Map<UUID, Integer> seatOf = new HashMap<>();
    private final Set<UUID> remount = new HashSet<>();
    private final Map<UUID, Long> skipping = new HashMap<>();
    /** Chunks this train holds a ticket on. */
    private final Set<Long> held = new HashSet<>();
    double speed;
    double endDist;
    long boardAt = -1, arriveFadeAt = -1, lastTicket = -100;
    boolean boarded, releasing;
    private int stalledTicks;
    private @Nullable TicketCheck tickets;

    // ---- client state
    private double distPrev, distNow;

    public LineTrainEntity(EntityType<? extends LineTrainEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CONSIST, "");
        builder.define(DIST, 0.0F);
        builder.define(SEATS, "");
        builder.define(CREW, 0L);
        builder.define(TICKETS, "");
        builder.define(ROUND, Long.MAX_VALUE);
    }

    public @Nullable TrainConsist consist() {
        String id = entityData.get(CONSIST);
        return id.isEmpty() ? null : TrainConsist.get(id);
    }

    /**
     * Holds the chunks the train starts in, with its own tickets (a timed start ticket expiring under the train
     * stopped it dead in the test world, even with its own ticket on the same chunk).
     */
    void holdStart(ServerLevel level, double from, double to) {
        LinePath p = path;
        if (p == null) return;
        for (double d = Math.max(0, from); d <= to; d += 8) {
            long k = new ChunkPos(BlockPos.containing(p.at(d))).toLong();
            if (held.add(k)) {
                ChunkPos c = new ChunkPos(k);
                level.getChunkSource().addRegionTicket(AHEAD_TICKET, c, 2, c);
            }
        }
    }

    void setDist(double d) {
        entityData.set(DIST, (float) d);
    }

    void setConsist(String id) {
        entityData.set(CONSIST, id);
    }

    void setCrew(long seed) {
        entityData.set(CREW, seed);
    }

    public long crew() { return entityData.get(CREW); }

    /** Consist seats of everyone who boarded with a ticket; fixed for the whole ride, so the conductor's round is too. */
    public Set<Integer> ticketSeats() { return TrainCrew.unpack(entityData.get(TICKETS)); }

    /** Ticks into the conductor's round. */
    public double round(float partialTick) {
        long from = entityData.get(ROUND);
        return from == Long.MAX_VALUE ? -1 : level().getGameTime() - from + partialTick;
    }

    /** The path this train runs on (the server's own, or the one the client was sent). */
    public @Nullable LinePath path() {
        return level().isClientSide() ? CLIENT_PATHS.get(getId()) : path;
    }

    public static void receivePath(int entityId, int[] x, int[] z, int[] y) {
        if (x.length < 2) return;
        CLIENT_PATHS.put(entityId, new LinePath(x, z, y));
    }

    /** Distance of the train's head along the path, between the last two ticks. */
    public double distAt(float partialTick) {
        if (!level().isClientSide()) return entityData.get(DIST);
        return Mth.lerp(partialTick, distPrev, distNow);
    }

    // ------------------------------------------------------------------ geometry

    /**
     * World position of consist cell (cx, cy, cz)'s bottom centre with the head at distance {@code head}, and the
     * yaw angle (radians, about +y) that turns the consist's local frame (forward = -x) onto the path.
     */
    public static double[] place(LinePath p, double head, double cx, double cy, double cz) {
        double d = head - cx - 0.5;
        Vec3 c = p.at(d);
        double[] t = p.tangent(d);
        double lx = t[1], lz = -t[0];          // the forward direction's left (counter-clockwise)
        double side = cz - 2.0;                // consist rows z 0..4, the rails' centre is row 2
        double yaw = Math.atan2(t[1], -t[0]);
        return new double[]{c.x + lx * side, c.y + 1.0 + cy, c.z + lz * side, yaw};
    }

    public int seatIndexOf(Entity passenger) {
        if (!level().isClientSide()) return seatOf.getOrDefault(passenger.getUUID(), 0);
        String[] parts = entityData.get(SEATS).split(",");
        int i = getPassengers().indexOf(passenger);
        if (i >= 0 && i < parts.length) {
            try {
                return Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return Math.max(0, i);
    }

    private void syncSeats() {
        if (level().isClientSide()) return;
        StringBuilder b = new StringBuilder();
        List<Entity> ps = getPassengers();
        for (int k = 0; k < ps.size(); k++) {
            if (k > 0) b.append(',');
            b.append(seatOf.getOrDefault(ps.get(k).getUUID(), k));
        }
        entityData.set(SEATS, b.toString());
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        TrainConsist c = consist();
        return c != null && getPassengers().size() < Math.max(1, c.seats.size());
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        syncSeats();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        syncSeats();
        if (level().isClientSide() || releasing || isRemoved() || !(passenger instanceof ServerPlayer sp)) return;
        if (!skipping.containsKey(sp.getUUID())) {
            // sneaking off a moving train: skip the rest of the ride instead (the screen fades, you arrive)
            skipping.put(sp.getUUID(), level().getGameTime());
            if (link != null) {
                ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(), "Skipping ahead", TrainRules.FADE_TICKS));
            }
        }
        remount.add(sp.getUUID());
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        LinePath p = path();
        TrainConsist c = consist();
        if (p == null || c == null || c.seats.isEmpty()) {
            super.positionRider(passenger, move);
            return;
        }
        StationTemplate.Seat s = c.seats.get(Math.floorMod(seatIndexOf(passenger), c.seats.size()));
        // The client draws a rider between where this put them last tick and this tick, and LineTrainRenderer draws
        // the train between distPrev and distNow the same way, so the seat goes at distNow. (TrainEntity puts its
        // riders a tick ahead because its renderer runs ahead on the clock; copying that here sat riders a tick's
        // run ahead of their seat, into the table, owner playtest 2026-12-21.)
        double head = level().isClientSide() ? distNow : entityData.get(DIST);
        double[] w = place(p, head, s.x(), s.y(), s.z());
        Vec3 att = passenger.getVehicleAttachmentPoint(this);
        move.accept(passenger, w[0] - att.x, w[1] + 0.43 - att.y, w[2] - att.z);
    }

    // ------------------------------------------------------------------ the run

    /** Trains on the move, driven from the level tick (an entity's own tick stopped for good on some chunk crossings). */
    private static final List<LineTrainEntity> ACTIVE = new java.util.concurrent.CopyOnWriteArrayList<>();
    private long steppedAt = Long.MIN_VALUE;

    static void track(LineTrainEntity e) {
        ACTIVE.add(e);
    }

    /** Called once a tick per level (TrainService): every train in it runs one step. */
    static void tickAll(ServerLevel level) {
        if (ACTIVE.isEmpty()) return;
        for (LineTrainEntity e : ACTIVE) {
            if (e.isRemoved()) {
                ACTIVE.remove(e);
                continue;
            }
            if (e.level() == level) e.step();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            distPrev = distNow;
            distNow = entityData.get(DIST);
            if (tickCount <= 1) distPrev = distNow;
            return;
        }
        step();
    }

    private void step() {
        ServerLevel level = (ServerLevel) level();
        if (steppedAt == level.getGameTime()) return;
        steppedAt = level.getGameTime();
        LinePath p = path;
        if (p == null || link == null) {
            discard();
            return;
        }
        long now = level.getGameTime();
        double dist = entityData.get(DIST);
        if (debug && dist == 0) ProjectZero.LOGGER.info("Line train {} ticking at {}", getId(), blockPosition().toShortString());

        // ask for the ground ahead, and only drive on while it is there
        double look = Math.min(endDist, dist + 40 + speed * 60);
        Vec3 ahead = p.at(look);
        BlockPos ap = BlockPos.containing(ahead.x, ahead.y, ahead.z);
        if (now - lastTicket >= 10) {
            // every chunk the train is in, or will reach before the next refresh, has to stay entity-ticking, or
            // the train stops ticking the moment its head crosses into one that is not (and can never ask again)
            lastTicket = now;
            Set<Long> want = new HashSet<>();
            double from = Math.max(0, dist - 16), to = Math.min(endDist + 8, look + 32);
            for (double d = from; d <= to; d += 8) want.add(new ChunkPos(BlockPos.containing(p.at(d))).toLong());
            for (long k : want) {
                if (held.add(k)) {
                    ChunkPos c = new ChunkPos(k);
                    level.getChunkSource().addRegionTicket(AHEAD_TICKET, c, 2, c);
                }
            }
            for (java.util.Iterator<Long> it = held.iterator(); it.hasNext(); ) {
                long k = it.next();
                if (!want.contains(k)) {
                    ChunkPos c = new ChunkPos(k);
                    level.getChunkSource().removeRegionTicket(AHEAD_TICKET, c, 2, c);
                    it.remove();
                }
            }
        }
        if (debugView > 0) {
            ChunkPos here = chunkPosition();
            if (!here.equals(viewAt)) {
                if (viewAt != null) level.getChunkSource().removeRegionTicket(AHEAD_TICKET, viewAt, debugView, viewAt);
                level.getChunkSource().addRegionTicket(AHEAD_TICKET, here, debugView, here);
                viewAt = here;
            }
        }
        boolean ready = level.isPositionEntityTicking(ap)
                && level.isPositionEntityTicking(BlockPos.containing(p.at(Math.min(endDist, dist + 20))));

        if (!boarded) {
            Vec3 start = p.at(dist);
            if (now >= boardAt && (level.isPositionEntityTicking(BlockPos.containing(start)) || now >= boardAt + 200)) {
                board(level);
                boarded = true;
                speed = 0.0;   // pull away from rest (it used to jump straight to half speed)
            }
            setPos(start.x, start.y + 1, start.z);
            return;
        }

        tickRiders(level, now);
        if (tickets != null && link != null) {
            for (ServerPlayer sp : riderPlayers(level)) {
                if (sp.getVehicle() == this) tickets.tick(sp, seatIndexOf(sp), (int) round(0), link.destTownName());
            }
        }

        if (arriveFadeAt < 0) {
            double target = ready ? CRUISE : 0.0;
            // ease into the far portal
            double left = endDist - dist;
            if (left < 120) target = Math.min(target, Math.max(0.3, CRUISE * left / 120));
            speed = speed < target ? Math.min(target, speed + ACCEL) : Math.max(target, speed - BRAKE);
            stalledTicks = speed < 0.01 ? stalledTicks + 1 : 0;
            dist = Math.min(endDist, dist + speed);
            entityData.set(DIST, (float) dist);
            if (dist >= endDist - 8 || stalledTicks > 20 * 60) {
                // into the destination's portal hill (or stuck a minute on ground that never came): fade and arrive
                arriveFadeAt = now;
                for (ServerPlayer sp : riderPlayers(level)) {
                    ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(), "Arriving", TrainRules.FADE_TICKS));
                }
            }
        } else {
            dist = Math.min(endDist, dist + Math.max(0.2, speed * 0.9));
            entityData.set(DIST, (float) dist);
            if (now - arriveFadeAt >= FADE_BLACK + 4) {
                finish(level, riders);
                return;
            }
        }
        Vec3 h = p.at(dist);
        setPos(h.x, h.y + 1, h.z);
        if (debug && now % 400 == 0) {
            ProjectZero.LOGGER.info("Line train {}: {}/{} blocks at {}, speed {}, ground ahead {}, here ticking {}, mspt {}", getId(), (int) dist,
                    (int) endDist, BlockPos.containing(h).toShortString(), String.format("%.2f", speed), ready,
                    level.isPositionEntityTicking(BlockPos.containing(h)),
                    String.format("%.1f", level.getServer().getAverageTickTimeNanos() / 1.0e6));
        }
        if (now % 26 == 0 || now % 26 == 5) {
            level.playSound(null, BlockPos.containing(h), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.AMBIENT,
                    0.35F, 0.6F);
        }
    }

    private List<ServerPlayer> riderPlayers(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (TrainService.PendingPassenger r : riders) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
            if (sp != null && !sp.isRemoved()) out.add(sp);
        }
        return out;
    }

    private void board(ServerLevel level) {
        TrainConsist c = consist();
        double dist = entityData.get(DIST);
        LinePath p = path;
        for (TrainService.PendingPassenger r : riders) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
            if (sp == null || sp.isRemoved()) continue;
            if (sp.getVehicle() != null) sp.stopRiding();
            int seat = c == null || c.seats.isEmpty() ? 0 : Math.floorMod(r.seatNumber() - 1, c.seats.size());
            seatOf.put(sp.getUUID(), seat);
            float yaw = 0;
            Vec3 at = p.at(dist);
            if (c != null && !c.seats.isEmpty()) {
                StationTemplate.Seat s = c.seats.get(seat);
                double[] w = place(p, dist, s.x(), s.y(), s.z());
                at = new Vec3(w[0], w[1] + 0.43, w[2]);
                // the seat's look turned with the train: local west is forward
                double lx = s.look().getStepX(), lz = s.look().getStepZ();
                double wx = lx * Math.cos(w[3]) + lz * Math.sin(w[3]);
                double wz = -lx * Math.sin(w[3]) + lz * Math.cos(w[3]);
                yaw = (float) (Math.toDegrees(Math.atan2(-wx, wz)));
            }
            sp.teleportTo(level, at.x, at.y, at.z, yaw, 0.0F);
            if (!sp.startRiding(this, true)) {
                ProjectZero.LOGGER.warn("Line train: {} could not take a seat", sp.getName().getString());
            }
        }
        syncSeats();
        if (c != null && !c.seats.isEmpty()) {
            entityData.set(TICKETS, TrainCrew.pack(new java.util.TreeSet<>(seatOf.values())));
            entityData.set(ROUND, level.getGameTime());
            tickets = new TicketCheck(TrainCrew.of(c, crew(), ticketSeats()), c);
        }
        level.playSound(null, BlockPos.containing(p.at(dist)), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.7F, 0.8F);
    }

    private void tickRiders(ServerLevel level, long now) {
        if (!remount.isEmpty()) {
            for (UUID id : remount) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(id);
                if (sp != null && sp.isAlive() && sp.getVehicle() == null && sp.level() == level) sp.startRiding(this, true);
            }
            remount.clear();
        }
        if (skipping.isEmpty()) return;
        List<TrainService.PendingPassenger> gone = new ArrayList<>();
        for (Map.Entry<UUID, Long> e : new ArrayList<>(skipping.entrySet())) {
            if (now - e.getValue() < FADE_BLACK + 4) continue;
            for (TrainService.PendingPassenger r : riders) if (r.playerId().equals(e.getKey())) gone.add(r);
        }
        if (!gone.isEmpty()) {
            for (TrainService.PendingPassenger r : gone) skipping.remove(r.playerId());
            finish(level, gone);
        }
    }

    /** Lets these riders off behind the fade and sends them on to the destination station. */
    private void finish(ServerLevel level, List<TrainService.PendingPassenger> who) {
        List<TrainService.PendingPassenger> batch = new ArrayList<>(who);
        releasing = true;
        for (TrainService.PendingPassenger r : batch) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
            if (sp != null && sp.getVehicle() == this) sp.stopRiding();
            seatOf.remove(r.playerId());
            remount.remove(r.playerId());
        }
        releasing = false;
        riders.removeAll(batch);
        if (link != null && !batch.isEmpty()) TrainService.queueArrival(level, link, batch, 0);
        syncSeats();
        if (riders.isEmpty()) {
            if (debug) ProjectZero.LOGGER.info("Line train {} arrived", getId());
            releasing = true;
            ejectPassengers();
            discard();
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        LinePath p = path;
        if (p != null) ModNetwork.sendToPlayer(player, new LineTrainPathPacket(getId(), p.cellX, p.cellZ, p.cellY));
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        if (debug && !level().isClientSide()) {
            ProjectZero.LOGGER.info("Line train {} left the world: {} at {}", getId(), getRemovalReason(), blockPosition().toShortString());
        }
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        CLIENT_PATHS.remove(getId());
    }

    private void releaseChunks() {
        if (level() instanceof ServerLevel sl) {
            for (long k : held) {
                ChunkPos c = new ChunkPos(k);
                sl.getChunkSource().removeRegionTicket(AHEAD_TICKET, c, 2, c);
            }
        }
        held.clear();
        if (viewAt != null && level() instanceof ServerLevel sl) sl.getChunkSource().removeRegionTicket(AHEAD_TICKET, viewAt, debugView, viewAt);
        viewAt = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        releaseChunks();
        if (debug && !level().isClientSide()) ProjectZero.LOGGER.info("Line train {} removed: {}", getId(), reason);
        // a server stopping or the chunk unloading mid-ride: nobody is left in the field
        if (!level().isClientSide() && !riders.isEmpty() && link != null) {
            List<TrainService.PendingPassenger> left = new ArrayList<>(riders);
            riders.clear();
            releasing = true;
            TrainService.queueArrival((ServerLevel) level(), link, left, 0);
        }
        super.remove(reason);
    }

    // ------------------------------------------------------------------ an entity that is only a picture

    @Override
    public AABB getBoundingBoxForCulling() {
        TrainConsist c = consist();
        double r = (c != null ? c.length : 64) + 8;
        return new AABB(getX() - r, getY() - 6, getZ() - r, getX() + r, getY() + 12, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 384.0 * 384.0;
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
