package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.network.LineTrainPathPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.transport.track.Points;
import com.projectzero.worldgen.rail.RailLine;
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
 * the curves. Riders sit in the consist's seats, or get up with shift and walk about ({@link TrainRiders}); the bell
 * cord skips the rest of the ride for everyone aboard.
 *
 * <p>Between two stations on the line it is the same train all the way: it stands at one platform as blocks, pulls out
 * as this entity, runs the line and pulls up at a free platform of the other station, where {@link StationTraffic}
 * turns it into blocks again. Only a line that ends in a tunnel at a town's edge, or a change onto another line, goes
 * through a moment of darkness.
 */
public class LineTrainEntity extends Entity implements WalkableTrain {
    private static final EntityDataAccessor<String> CONSIST = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DIST = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.FLOAT);
    /** The people aboard ({@link TrainCrew}): their seed, the riders' seats and when the conductor's round began. */
    private static final EntityDataAccessor<Long> CREW = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> TICKETS = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> ROUND = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.STRING);

    /** The side doors that stand open at a stopover: 0 none, 1 those of consist row 0, 2 those of row 4. */
    private static final EntityDataAccessor<Integer> DOORS = SynchedEntityData.defineId(LineTrainEntity.class, EntityDataSerializers.INT);

    /** Held while the train needs a chunk (added and taken away by the train itself; re-adding does not refresh a timed ticket). */
    private static final TicketType<ChunkPos> AHEAD_TICKET =
            TicketType.create("pz_line_train", Comparator.comparingLong(ChunkPos::toLong));


    /** Cruising speed, blocks per tick (18 blocks a second). */
    static final double CRUISE = 0.9;
    static final double ACCEL = 0.012, BRAKE = 0.05;
    /** Braking for a platform or a signal, blocks per tick squared: a gentle stop over some 65 blocks. */
    private static final double EASE = 0.006;
    /** The screen is black this long after a fade starts ({@link TrainRules#FADE_TICKS} long, and the cord's). */
    private static final int FADE_BLACK = 20, CORD_BLACK = 26, CORD_FADE = 110;
    /** The train asks for a platform this far out, waits this far out until it has one, and skips to this far out. */
    private static final double ASK_AT = 900, SIGNAL = 215, SKIP_TO = 105;
    /** Ticks it waits for a platform, or for the ground to skip to, before it sets everyone down another way. */
    private static final int PATIENCE = 20 * 90, CORD_PATIENCE = 20 * 45;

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
    List<LineRide.Leg> legs = List.of();
    private int legNo;
    @Nullable TrainSavedData.TrainLink link;
    final List<TrainService.PendingPassenger> riders = new ArrayList<>();
    private final Set<UUID> remount = new HashSet<>();
    /** Chunks this train holds a ticket on. */
    private final Set<Long> held = new HashSet<>();
    private double head, speed;
    long boardAt = -1, cordAt = -1;
    private long lastTicket = -100, darkAt = -1;
    /** Ticks spent waiting for a platform, or for the next line's ground. */
    private int waited;
    boolean fromPlatform;
    private boolean boarded, releasing, hadRiders;
    private int stalledTicks;
    private @Nullable TicketCheck tickets;
    /** What happens once the screen is black: on to the next line, close to the destination, or off the train. */
    private enum Dark { NEXT_LINE, SKIP, SET_DOWN }
    private Dark dark = Dark.SET_DOWN;
    /** The platform kept for this train at the destination. */
    private StationTemplate.@Nullable Track berth;
    private double signal;
    private boolean noPlatform;

    private final TrainRiders places = new TrainRiders();

    // ---- client state
    private double distPrev, distNow;
    /** Client: the train did not glide this tick, so its riders must not either, or their view falls behind it. */
    private boolean jumped;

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
        builder.define(DOORS, 0);
    }

    public @Nullable TrainConsist consist() {
        String id = entityData.get(CONSIST);
        return id.isEmpty() ? null : TrainConsist.get(id);
    }

    private LineRide.Leg leg() {
        return legs.get(legNo);
    }

    private boolean lastLeg() {
        return legNo == legs.size() - 1;
    }

    /** Holds the chunks the train starts in (its first tick asks for the rest). */
    void holdStart(ServerLevel level) {
        Set<Long> want = new HashSet<>();
        along(want, leg().path, head - trainLength() - 16, head + 48);
        hold(level, want);
    }

    private int trainLength() {
        TrainConsist c = consist();
        return c != null ? c.length : 32;
    }

    private static void along(Set<Long> want, LinePath p, double from, double to) {
        for (double d = Math.max(0, from); d <= Math.min(p.length(), to); d += 8) {
            want.add(new ChunkPos(BlockPos.containing(p.at(d))).toLong());
        }
    }

    /** Holds exactly these chunks from now on (with the train's own tickets, which do not time out under it). */
    private void hold(ServerLevel level, Set<Long> want) {
        for (long k : want) {
            if (held.add(k)) {
                ChunkPos c = new ChunkPos(k);
                level.getChunkSource().addRegionTicket(AHEAD_TICKET, c, 2, c);
            }
        }
        for (java.util.Iterator<Long> it = held.iterator(); it.hasNext(); ) {
            long k = it.next();
            if (want.contains(k)) continue;
            ChunkPos c = new ChunkPos(k);
            level.getChunkSource().removeRegionTicket(AHEAD_TICKET, c, 2, c);
            it.remove();
        }
    }

    void setHead(double d) {
        head = d;
        entityData.set(DIST, (float) d);
    }

    /** How far this train has come from where it set out, on its first line. */
    double travelled() {
        return legNo > 0 ? Double.MAX_VALUE : head - legs.get(0).start;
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
        return level().isClientSide() ? CLIENT_PATHS.get(getId()) : legs.isEmpty() ? null : leg().path;
    }

    public static void receivePath(int entityId, int keep, int[] x, int[] z, int[] y) {
        if (keep > 0) CLIENT_PATHS.computeIfPresent(entityId, (k, p) -> keep <= p.size() ? p.withTail(keep, x, z, y) : p);
        else if (x.length >= 2) CLIENT_PATHS.put(entityId, new LinePath(x, z, y));
    }

    private void sendPath(ServerPlayer player) {
        LinePath p = path();
        if (p != null) ModNetwork.sendToPlayer(player, new LineTrainPathPacket(getId(), 0, p.fineX, p.fineZ, p.railY));
    }

    /** Everyone who sees this train gets its new path ({@code keep}: only what follows that many cells). */
    private void sendPath(ServerLevel level, int keep) {
        LinePath p = leg().path;
        LineTrainPathPacket m = new LineTrainPathPacket(getId(), keep, java.util.Arrays.copyOfRange(p.fineX, keep, p.size()),
                java.util.Arrays.copyOfRange(p.fineZ, keep, p.size()), java.util.Arrays.copyOfRange(p.railY, keep, p.size()));
        for (ServerPlayer sp : level.players()) if (watchers.contains(sp.getUUID())) ModNetwork.sendToPlayer(sp, m);
    }

    private final Set<UUID> watchers = new HashSet<>();

    /** Distance of the train's head along the path, between the last two ticks. */
    public double distAt(float partialTick) {
        if (!level().isClientSide()) return entityData.get(DIST);
        return Mth.lerp(partialTick, distPrev, distNow);
    }

    // ------------------------------------------------------------------ geometry

    /** Where the train's cars lie with the head at distance {@code head}; null while the path or the train is unknown. */
    public TrainCars.@Nullable OnLine cars(double head) {
        LinePath p = path();
        TrainConsist c = consist();
        return p == null || c == null ? null : TrainCars.onLine(c, p, head);
    }

    // ------------------------------------------------------------------ the riders

    @Override
    public TrainRiders riders() { return places; }

    @Override
    public boolean holdsRiders() { return !releasing && !isRemoved(); }

    @Override
    public double @Nullable [] world(double x, double y, double z) {
        // The client draws a rider between where this put them last tick and this tick, and LineTrainRenderer draws
        // the train between distPrev and distNow the same way, so the rider goes at distNow. (TrainEntity puts its
        // riders a tick ahead because its renderer runs ahead on the clock; copying that here sat riders a tick's
        // run ahead of their seat, into the table, owner playtest 2026-12-21.)
        TrainCars.OnLine cars = cars(level().isClientSide() ? distNow : entityData.get(DIST));
        return cars == null ? null : cars.at(x, y, z);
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
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide() && places.get(passenger) == null) places.seat(passenger, getPassengers().size() - 1);
        syncPlaces();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide()) return;
        // shift never gets here (TrainEvents turns it into standing up); something else took them off: a death, a
        // teleport, or another mod's dismount. Someone still by the train is put back where they were.
        if (holdsRiders() && passenger instanceof ServerPlayer) remount.add(passenger.getUUID());
        syncPlaces();
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!places.position(this, passenger, move)) super.positionRider(passenger, move);
        if (level().isClientSide() && jumped) {
            passenger.xo = passenger.xOld = passenger.getX();
            passenger.yo = passenger.yOld = passenger.getY();
            passenger.zo = passenger.zOld = passenger.getZ();
        }
    }

    @Override
    public boolean shouldRiderSit() { return !TrainRiders.drawnStanding; }

    /** Seats a passenger, or puts them on their feet where they already were on the train that brought them here. */
    void take(ServerPlayer sp, int seat, @Nullable TrainRiders.Place on) {
        if (on != null) places.put(sp, on);
        else places.seat(sp, seat);
        if (!sp.startRiding(this, true)) ProjectZero.LOGGER.warn("Line train: {} could not get aboard", sp.getName().getString());
        syncPlaces();
    }

    /** Takes a player off for good: they logged out, or something carried them off. */
    void drop(ServerPlayer sp) {
        releasing = true;
        if (sp.getVehicle() == this) sp.stopRiding();
        releasing = false;
        remount.remove(sp.getUUID());
        places.forget(sp);
        riders.removeIf(r -> r.playerId().equals(sp.getUUID()));
        syncPlaces();
    }

    @Override
    public void pullCord(ServerPlayer by) {
        ServerLevel level = (ServerLevel) level();
        TrainService.ringCord(level, by);
        if (link == null || cordAt >= 0 || darkAt >= 0) return;
        if (lastLeg() && berth != null && leg().end - head < SKIP_TO + 140) {
            for (ServerPlayer sp : riderPlayers(level)) TrainService.cordNotice(sp, "cord_nearly_there", by);
            return;
        }
        cordAt = level.getGameTime();
        for (ServerPlayer sp : riderPlayers(level)) TrainService.cordNotice(sp, "cord_pulled", by);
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

    /** Whether a train on its way along a line is over this box. */
    static boolean trainOver(ServerLevel level, net.minecraft.world.phys.AABB box) {
        for (LineTrainEntity e : ACTIVE) {
            if (e.level() != level || e.isRemoved() || e.legs.isEmpty()) continue;
            LinePath p = e.leg().path;
            for (double d = Math.max(0, e.head - e.trainLength()); d <= e.head + POINTS_HELD; d += 4) if (box.contains(p.at(d))) return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            distPrev = distNow;
            distNow = entityData.get(DIST);
            // a new line, or skipped ahead in the dark: nothing to glide between
            jumped = tickCount <= 1 || Math.abs(distNow - distPrev) > 8;
            if (jumped) distPrev = distNow;
            return;
        }
        step();
    }

    private void step() {
        ServerLevel level = (ServerLevel) level();
        if (steppedAt == level.getGameTime()) return;
        steppedAt = level.getGameTime();
        if (legs.isEmpty() || link == null) {
            discard();
            return;
        }
        long now = level.getGameTime();
        LineRide.Leg leg = leg();
        double look = Math.min(leg.end, head + 40 + speed * 60);
        if (now - lastTicket >= 10) {
            lastTicket = now;
            askForGround(level, look);
        }
        if (!boarded) {
            Vec3 start = leg.path.at(head);
            setPos(start.x, start.y + 1, start.z);
            if (now >= boardAt && (level.isPositionEntityTicking(BlockPos.containing(start)) || now >= boardAt + 200)) board(level);
            else if (now >= boardAt && (now - boardAt) % 10 == 0) {
                // the land here is still loading: the screen stays black until they are aboard
                for (ServerPlayer sp : riderPlayers(level)) {
                    ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(), "All aboard", TrainRules.FADE_TICKS));
                }
            }
            return;
        }
        tickRiders(level);
        if ((hadRiders || !calledTo.isEmpty() && pastHalts.containsAll(calledTo)) && riders.isEmpty() && haltAt < 0 && (cordAt >= 0 || darkAt >= 0 || !seen(level))) {
            discard();       // everyone logged out or was carried off: nobody is left to take anywhere
            return;
        }
        if (tickets != null) {
            for (ServerPlayer sp : riderPlayers(level)) {
                if (sp.getVehicle() == this) tickets.tick(sp, places.homeSeat(sp), (int) round(0), link.destTownName());
            }
        }
        if (now % 5 == 0 && darkAt < 0) points(level);
        if (lastLeg() || cordAt >= 0) askForPlatform(level, now);
        if (darkAt >= 0) {
            if (now - darkAt >= (dark == Dark.SKIP ? CORD_BLACK : FADE_BLACK)) {
                darkAt = -1;
                if (inTheDark(level)) return;
            }
        } else if (cordAt >= 0) {
            tryCord(level, now);
        }
        if (haltAt >= 0) atHalt(level, now);
        else shove(level);
        if (drive(level, look)) return;

        Vec3 h = path().at(head);
        setPos(h.x, h.y + 1, h.z);
        if (debug && now % 400 == 0) {
            ProjectZero.LOGGER.info("Line train {}: line {}/{}, {}/{} blocks at {}, speed {}, platform {}, here ticking {}, mspt {}", getId(),
                    legNo + 1, legs.size(), (int) head, (int) leg().end, BlockPos.containing(h).toShortString(),
                    String.format("%.2f", speed), berth != null, level.isPositionEntityTicking(BlockPos.containing(h)),
                    String.format("%.1f", level.getServer().getAverageTickTimeNanos() / 1.0e6));
        }
        if (speed > 0.05 && (now % 26 == 0 || now % 26 == 5)) {
            level.playSound(null, BlockPos.containing(h), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.AMBIENT,
                    0.35F, 0.6F);
        }
    }

    /**
     * Holds every chunk the train is in or will reach before the next time (it has to stay entity-ticking, or the
     * train stops the moment its head crosses into one that is not, and can never ask again), and the places it is
     * about to be taken to in the dark.
     */
    private void askForGround(ServerLevel level, double look) {
        Set<Long> want = new HashSet<>();
        int len = trainLength();
        LineRide.Leg leg = leg();
        along(want, leg.path, head - len - 16, look + 32);
        if (!lastLeg() && leg.end - head < 700) {
            LineRide.Leg next = legs.get(legNo + 1);
            along(want, next.path, next.start - len - 16, next.start + 64);
        }
        LineRide.Leg last = legs.get(legs.size() - 1);
        if (cordAt >= 0 || darkAt >= 0 || lastLeg() && last.end - head < ASK_AT) {
            along(want, last.path, last.end - SKIP_TO - len - 60, last.end + 8);
            // and the station itself, so its trains run and a platform can be found
            TrainStationLayout.LotGeom g = link.destLot();
            for (int x = 0; x < g.width(); x += 12) {
                for (int z = 0; z < g.depth(); z += 12) want.add(new ChunkPos(g.toWorld(x, 0, z)).toLong());
            }
        }
        hold(level, want);
        if (debugView > 0) {
            ChunkPos here = chunkPosition();
            if (!here.equals(viewAt)) {
                if (viewAt != null) level.getChunkSource().removeRegionTicket(AHEAD_TICKET, viewAt, debugView, viewAt);
                level.getChunkSource().addRegionTicket(AHEAD_TICKET, here, debugView, here);
                viewAt = here;
            }
        }
    }

    /** Whether the last line runs onto the tracks of the station it ends at, so the train can pull up at a platform. */
    private boolean endsAtPlatform() {
        if (noPlatform) return false;
        RailLine line = legs.get(legs.size() - 1).endLine;
        return line != null && LineRide.meet(link.destLot(), StationTemplate.forGeom(link.destLot()), line) != null;
    }

    /** Within reach of the station: asks for a free platform until there is one, then keeps it and the line clear. */
    private void askForPlatform(ServerLevel level, long now) {
        LineRide.Leg last = legs.get(legs.size() - 1);
        if (noPlatform || cordAt < 0 && darkAt < 0 && last.end - head > ASK_AT) return;
        if (!endsAtPlatform()) {
            noPlatform = true;
            return;
        }
        TrainStationLayout.LotGeom g = link.destLot();
        if (berth != null) {
            StationTraffic.keepBerth(level, g, berth);
            if (!lastLeg() || darkAt >= 0) return;
            double out = last.path.distOf(berthKeep) - head;
            StationTemplate.Track other = out > POINTS_HELD ? StationTraffic.berthByHand(level, g, berth, entityData.get(CONSIST)) : null;
            if (other != null) {
                berth = null;
                toPlatform(level, last, g, other, lineOnly);
            } else if (out <= POINTS_HELD && out > 0) {
                StationTraffic.holdPoints(level, g, berth);
            }
            return;
        }
        if (now % 10 != 0) return;
        StationTemplate.Track t = StationTraffic.berth(level, g, entityData.get(CONSIST));
        if (t == null) return;
        toPlatform(level, last, g, t, last.path);
    }

    /** Carries {@code line}, the last leg's own path without any track in the station, on to the platform {@code t}. */
    private void toPlatform(ServerLevel level, LineRide.Leg last, TrainStationLayout.LotGeom g, StationTemplate.Track t, LinePath line) {
        LineRide.Berthed b = LineRide.intoStation(line, last.endLine, g, StationTemplate.forGeom(g), t);
        if (b == null) {
            StationTraffic.giveUpBerth(level, g, t);
            noPlatform = true;
            return;
        }
        lineOnly = line;
        berthKeep = b.keep();
        last.path = b.path();
        last.end = b.stop();
        signal = last.path.distOf(b.keep()) - SIGNAL;
        berth = t;
        if (lastLeg()) sendPath(level, b.keep());
        if (debug) ProjectZero.LOGGER.info("Line train {} has the platform at track z {} (stop {})", getId(), t.z, t.stop);
    }

    // ------------------------------------------------------------------ points on the way

    /** Points are set this far ahead, and from {@link #POINTS_HELD} on nobody can throw them under the train. */
    private static final double POINTS_SET = 92, POINTS_HELD = 34, POINTS_LOOK = 900;
    /** The last line's path without the track into the station, and how much of it the way to the platform keeps. */
    private @Nullable LinePath lineOnly;
    private int berthKeep;
    /** The other way at the points ahead, being worked out in case a player has set them for it. */
    private final Map<BlockPos, java.util.concurrent.CompletableFuture<LineRide.Detour>> detours = new java.util.HashMap<>();

    /**
     * Sets the points ahead for this train's way. Where it could go either way and a player has set them for the
     * other one, it goes there.
     */
    private void points(ServerLevel level) {
        LineRide.Leg leg = leg();
        for (LineRide.Fork f : LineRide.forks(level, leg, head, POINTS_LOOK)) {
            int cell = LineRide.cellAt(leg.path, f.tip());
            if (cell < 0) continue;
            double out = leg.path.distOf(cell) - head;
            if (out < -trainLength() || leg.path.distOf(cell) > leg.end) continue;
            boolean choice = f.facing() && cordAt < 0;
            if (choice && out > POINTS_HELD) detours.computeIfAbsent(f.tip(), t -> LineRide.detour(level, f, position(), trainLength()));
            if (out > POINTS_SET) continue;
            int hand = Points.byHand(level, f.tip());
            if (choice && out > POINTS_HELD && hand >= 0 && hand != f.route()) {
                var other = detours.get(f.tip());
                if (!other.isDone()) continue;          // not worked out yet: there is still time
                if (divert(level, f, other)) return;
            }
            if (debug && hand >= 0 && hand != f.route()) {
                ProjectZero.LOGGER.info("Line train {}: points at {} set by hand for {}, taken for {} (choice {}, {} blocks out)", getId(),
                        f.tip().toShortString(), hand, f.route(), choice, (int) out);
            }
            if (out > 0 || f.facing()) Points.set(level, f.tip(), f.route());
        }
    }

    /** Off the other way at the points {@code f}, to the town that line leads to. */
    private boolean divert(ServerLevel level, LineRide.Fork f, java.util.concurrent.CompletableFuture<LineRide.Detour> found) {
        LineRide.Detour d;
        try {
            d = found.join();
        } catch (RuntimeException ex) {
            ProjectZero.LOGGER.warn("Line train: the other way at {} could not be worked out", f.tip().toShortString(), ex);
            return false;
        }
        List<LineRide.Leg> other = d == null ? null : LineRide.over(leg(), d, f.tip());
        if (other == null || link == null) {
            if (debug) ProjectZero.LOGGER.info("Line train {}: no way over the points at {}: {}", getId(), f.tip().toShortString(),
                    d == null ? "no station there" : "the lines do not meet");
            return false;
        }
        if (berth != null) StationTraffic.giveUpBerth(level, link.destLot(), berth);
        berth = null;
        noPlatform = false;
        waited = 0;
        List<LineRide.Leg> on = new ArrayList<>(legs.subList(0, legNo));
        on.addAll(other);
        legs = on;
        TrainSavedData.TrainLink was = link;
        link = d.link();
        Points.set(level, f.tip(), 1 - f.route());
        sendPath(level, LineRide.cellAt(leg().path, f.tip()) + 1);
        TrainService.rerouted(level, was, link, riderPlayers(level));
        ProjectZero.LOGGER.info("Line train {} sent to {} instead of {} by the points at {}", getId(), link.destTownName(), was.destTownName(),
                f.tip().toShortString());
        return true;
    }

    /** One tick of driving. True when the train is gone (it stands at its platform as blocks, or set everyone down). */
    private boolean drive(ServerLevel level, double look) {
        LineRide.Leg leg = leg();
        LinePath p = leg.path;
        Vec3 ahead = p.at(look), near = p.at(Math.min(leg.end, head + 20));
        boolean ready = level.isPositionEntityTicking(BlockPos.containing(ahead))
                && level.isPositionEntityTicking(BlockPos.containing(near));
        double left = leg.end - head, target = ready ? CRUISE : 0.0;
        boolean toPlatform = lastLeg() && !noPlatform && leg.endLine != null;
        if (toPlatform) {
            boolean clear = berth != null && StationTraffic.lineClear(level, link.destLot());
            double stopAt = berth != null ? signal : p.length() - SIGNAL;
            if (!clear && head < stopAt + 12) {
                target = Math.min(target, Math.sqrt(2 * EASE * 3 * Math.max(0, stopAt - head)));
                if (stopAt - head < 1 && darkAt < 0 && ++waited > PATIENCE) {
                    noPlatform = true;                 // nothing gets free: set them down the short way
                    goDark(level, Dark.SET_DOWN, "Arriving", TrainRules.FADE_TICKS);
                }
            } else if (berth != null) {
                target = Math.min(target, Math.max(0.02, Math.sqrt(2 * EASE * left)));
            }
        } else if (left < 120 && !leg.cutEnd) {
            target = Math.min(target, Math.max(0.3, CRUISE * left / 120));     // ease into the far tunnel
        }
        HaltService.Stop stop = cordAt < 0 && darkAt < 0 ? nextStop(level) : null;
        if (haltAt >= 0) target = 0;
        else if (stop != null) {
            double out = stop.head() - head;
            target = Math.min(target, Math.max(0.02, Math.sqrt(2 * EASE * Math.max(0, out))));
            if (out < 0.03) {
                target = speed = 0;
                pullUp(level, stop);
            }
        }
        speed = speed < target ? Math.min(target, speed + ACCEL) : Math.max(target, speed - BRAKE);
        stalledTicks = speed < 0.01 && waited == 0 && haltAt < 0 ? stalledTicks + 1 : 0;
        setHead(Math.min(leg.end, head + speed));
        left = leg.end - head;
        if (toPlatform && berth != null) {
            if (left > 0.01) return false;
            return StationTraffic.stand(level, link.destLot(), berth, this) && gone();
        }
        if (darkAt >= 0) return false;
        if (left < (leg.cutEnd ? 40 : 8) && !lastLeg()) {
            LineRide.Leg next = legs.get(legNo + 1);
            if (level.isPositionEntityTicking(BlockPos.containing(next.path.at(next.start))) || ++waited > PATIENCE / 3) {
                goDark(level, Dark.NEXT_LINE, leg.cutEnd ? "Many miles later" : "Changing lines", TrainRules.FADE_TICKS);
            }
        } else if (left < 8 && !toPlatform || stalledTicks > 20 * 60) {
            // into the tunnel at the edge of the town (or stuck a minute on ground that never came)
            goDark(level, Dark.SET_DOWN, "Arriving", TrainRules.FADE_TICKS);
        }
        return false;
    }

    // ------------------------------------------------------------------ stopovers

    /** Ticks a train stands at a halt, and before it leaves: the whistle, and the doors. */
    private static final int STAND = 440, WHISTLE = 110, SHUT = 36;
    /** The halts on the way, worked out for this path. */
    private List<HaltService.Stop> stops = List.of();
    private @Nullable LinePath stopsOf;
    /** Halts this train has been at or passes by, and the ones it was rung for. */
    private final Set<String> pastHalts = new HashSet<>(), calledTo = new HashSet<>();
    private HaltService.@Nullable Stop halt;
    private long haltAt = -1;
    /** Who got off here with a ticket for the whole way, and when: they may get back on. */
    private final Map<UUID, Long> steppedOff = new java.util.HashMap<>();

    void callAt(String halt) {
        calledTo.add(halt);
    }

    /**
     * The next halt this train calls at. A country train calls at all of them, a faster one only where it was rung for
     * and halfway through a long run without a stop: elsewhere it runs through with a whistle.
     */
    private HaltService.@Nullable Stop nextStop(ServerLevel level) {
        LineRide.Leg leg = leg();
        if (stopsOf != leg.path) {
            RailLine line = leg.on.line();
            if (!line.readyOrAsk(level) || line.joins != null && !line.joins.readyOrAsk(level)) return null;
            stopsOf = leg.path;
            stops = HaltService.along(level, leg, trainLength());
        }
        String kind = entityData.get(CONSIST);
        for (HaltService.Stop s : stops) {
            String key = s.halt().key();
            if (s.head() < head - 0.5 || pastHalts.contains(key)) continue;
            double room = speed * speed / (2 * EASE);        // it brakes a tick behind, so the last blocks never come out even
            if (s.head() < leg.start + 60 && !calledTo.contains(key) || s.head() - head < room * 0.9 - 3 || s.head() > leg.end - SIGNAL) {
                pastHalts.add(key);
                continue;
            }
            if (calledTo.contains(key) || kind.equals("steam_country")) return s;
            if (calledTo.isEmpty() && !restedOnce && s.head() - leg.start > (leg.end - leg.start) * 0.3) return s;
            if (s.head() - head < 90) {
                pastHalts.add(key);
                whistle(level, s.middle());
            }
        }
        return null;
    }

    /** A fast train makes one stop on the way. */
    private boolean restedOnce;

    private void whistle(ServerLevel level, BlockPos at) {
        level.playSound(null, at, com.projectzero.registry.ModSounds.TRAIN_WHISTLE.get(), SoundSource.NEUTRAL, 2.0F, 1.0F);
    }

    private void pullUp(ServerLevel level, HaltService.Stop stop) {
        halt = stop;
        haltAt = level.getGameTime();
        restedOnce = true;
        setHead(stop.head());
        double[] t = path().tangent(head - trainLength() / 2.0);
        net.minecraft.core.Direction out = stop.halt().out();
        // consist row 4 lies to the left of the way the train runs
        entityData.set(DOORS, t[1] * out.getStepX() - t[0] * out.getStepZ() > 0 ? 2 : 1);
        level.playSound(null, stop.middle(), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.9F);
        for (ServerPlayer sp : riderPlayers(level)) HaltService.tell(sp, "arrived", stop.halt().name(), STAND / 20);
    }

    private void atHalt(ServerLevel level, long now) {
        long left = haltAt + STAND - now;
        if (left == WHISTLE) {
            whistle(level, halt.middle());
            for (ServerPlayer sp : level.players()) {
                if (steppedOff.containsKey(sp.getUUID()) && sp.distanceToSqr(this) < 200 * 200) HaltService.tell(sp, "leaving", WHISTLE / 20);
            }
        }
        if (left > SHUT) letIn(level, now);
        else if (openDoors() != 0) {
            entityData.set(DOORS, 0);
            level.playSound(null, halt.middle(), SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        if (left > 0 && cordAt < 0) return;
        entityData.set(DOORS, 0);
        pastHalts.add(halt.halt().key());
        steppedOff.clear();
        halt = null;
        haltAt = -1;
    }

    @Override
    public int openDoors() { return entityData.get(DOORS); }

    @Override
    public boolean stepOff(ServerPlayer sp) {
        TrainRiders.Place p = places.get(sp);
        if (p == null || openDoors() == 0 || !(level() instanceof ServerLevel level) || halt == null) return false;
        double[] w = world(p.x, 1.0, openDoors() == 1 ? -0.9 : 5.9);
        if (w == null || HaltService.footing(level, w[0], w[1], w[2]) == null) return false;
        steppedOff.put(sp.getUUID(), level.getGameTime());
        drop(sp);
        TrainService.rideOver(sp);
        sp.teleportTo(level, w[0], w[1] + 0.01, w[2], sp.getYRot(), sp.getXRot());
        HaltService.tell(sp, "stepped_off", halt.halt().name());
        return true;
    }

    /** Whoever stands in the way of the moving train, or walks into its side, is pushed out beside it. */
    private void shove(ServerLevel level) {
        TrainConsist c = consist();
        if (c == null) return;
        TrainCars.OnLine cars = null;
        for (ServerPlayer sp : level.players()) {
            if (sp.isSpectator() || sp.isPassenger() || !sp.isAlive() || sp.distanceToSqr(this) > (c.length + 12.0) * (c.length + 12)) continue;
            if (cars == null && (cars = cars(head)) == null) return;
            for (int at = 0; at < c.length; at += 2) {
                double[] o = cars.at(at, 1, 0), e = cars.at(at + 1, 1, 0), i = cars.at(at, 1, 1);
                double px = sp.getX() - o[0], pz = sp.getZ() - o[2];
                double x = px * (e[0] - o[0]) + pz * (e[2] - o[2]), in = px * (i[0] - o[0]) + pz * (i[2] - o[2]);
                if (x < 0 || x > 2 || in < 0 || in > 5 || sp.getY() - o[1] > 2.5 || sp.getY() - o[1] < -2) continue;
                double[] near = cars.at(at + x, 1, in < 2.5 ? -0.6 : 5.6), far = cars.at(at + x, 1, in < 2.5 ? 5.6 : -0.6);
                double[] to = level.noCollision(sp, sp.getBoundingBox().move(near[0] - sp.getX(), 0, near[2] - sp.getZ())) ? near : far;
                if (level.noCollision(sp, sp.getBoundingBox().move(to[0] - sp.getX(), 0, to[2] - sp.getZ()))) {
                    sp.teleportTo(level, to[0], sp.getY(), to[2], sp.getYRot(), sp.getXRot());
                }
                break;
            }
        }
    }

    /** Whoever walks into an open doorway gets aboard; nobody walks in through the wall of the train. */
    private void letIn(ServerLevel level, long now) {
        TrainConsist c = consist();
        TrainCars.OnLine cars = cars(head);
        if (c == null || cars == null) return;
        int open = openDoors();
        for (ServerPlayer sp : level.players()) {
            if (sp.isSpectator() || sp.isPassenger() || !sp.isAlive() || sp.distanceToSqr(this) > 90 * 90) continue;
            double[] o = cars.at(0, 1, open == 1 ? 0 : 5), e = cars.at(1, 1, open == 1 ? 0 : 5), i = cars.at(0, 1, open == 1 ? 1 : 4);
            double px = sp.getX() - o[0], pz = sp.getZ() - o[2];
            double x = px * (e[0] - o[0]) + pz * (e[2] - o[2]), in = px * (i[0] - o[0]) + pz * (i[2] - o[2]);
            if (Math.abs(sp.getY() - o[1]) > 1.2 || x < 0 || x > c.length || in < -0.05 || in > 5.2) continue;
            int door = -1;
            for (int d = (int) x - 1; d <= (int) x + 1; d++) {
                if (TrainBox.doorway(c, open, d + 0.5, open == 1 ? 0.5 : 4.5) && Math.abs(d + 0.5 - x) < 1.0) door = d;
            }
            Long off = steppedOff.get(sp.getUUID());
            if (door >= 0 && in < 1.3 && (off == null || now - off > 15) && (off != null || HaltService.admit(sp, halt.halt(), link))
                    && aboard(level, sp, c, door, open)) {
                steppedOff.remove(sp.getUUID());
                continue;
            }
            double[] back = cars.at(x, 1, open == 1 ? -0.7 : 5.7);
            sp.teleportTo(level, back[0], sp.getY(), back[2], sp.getYRot(), sp.getXRot());
        }
    }

    private boolean aboard(ServerLevel level, ServerPlayer sp, TrainConsist c, int door, int open) {
        Set<Integer> taken = new HashSet<>();
        for (TrainCrew.Member m : TrainCrew.of(c, crew(), ticketSeats()).members) taken.add(m.seat());
        for (Entity e : getPassengers()) taken.add(places.homeSeat(e));
        int seat = 0;
        while (seat < c.seats.size() && taken.contains(seat)) seat++;
        if (seat >= c.seats.size()) {
            HaltService.tell(sp, "full");
            return false;
        }
        TrainRiders.Place on = new TrainRiders.Place();
        on.home = seat;
        on.seat = -1;
        on.x = door + 0.5;
        on.y = 1.0;
        on.z = 2.5;
        for (double in : new double[]{1.4, 1.9, 2.5}) {
            double z = open == 1 ? in : 5 - in;
            if (TrainBox.free(c, TrainBox.person(on.x, on.y, z).deflate(0.04), open)) {
                on.z = z;
                break;
            }
        }
        riders.add(new TrainService.PendingPassenger(sp.getUUID(), seat + 1, crew()));
        hadRiders = true;
        take(sp, seat, on);
        TrainService.rememberRide(sp, level, link);
        HaltService.tell(sp, "boarded", link.destTownName());
        TrainService.walkingHint(sp);
        return true;
    }

    /** Whether anyone is near enough to see the train go. */
    private boolean seen(ServerLevel level) {
        for (ServerPlayer sp : level.players()) if (sp.distanceToSqr(this) < 260 * 260) return true;
        return false;
    }

    private void goDark(ServerLevel level, Dark what, String label, int ticks) {
        dark = what;
        darkAt = level.getGameTime();
        for (ServerPlayer sp : riderPlayers(level)) ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(), label, ticks));
    }

    /** The cord was pulled: as soon as the far end is ready the screen goes dark and the train is there. */
    private void tryCord(ServerLevel level, long now) {
        LineRide.Leg last = legs.get(legs.size() - 1);
        boolean late = now - cordAt > CORD_PATIENCE;
        if (!noPlatform && !late) {
            if (berth == null || !StationTraffic.lineClear(level, link.destLot())) return;
            if (!level.isPositionEntityTicking(BlockPos.containing(last.path.at(last.end - SKIP_TO)))) return;
            goDark(level, Dark.SKIP, "Skipping ahead", CORD_FADE);
        } else if (late || level.isPositionEntityTicking(TrainStationLayout.platformArrivalPos(link.destLot()))) {
            noPlatform = true;
            goDark(level, Dark.SET_DOWN, "Skipping ahead", TrainRules.FADE_TICKS);
        }
        if (darkAt >= 0) cordAt = -1;
    }

    /** The screen is black now. True when the train is gone. */
    private boolean inTheDark(ServerLevel level) {
        switch (dark) {
            case NEXT_LINE -> {
                legNo++;
                waited = 0;
                setHead(leg().start);
                speed = leg().cutStart ? CRUISE : CRUISE * 0.5;
                sendPath(level, 0);
            }
            case SKIP -> {
                boolean other = !lastLeg();
                legNo = legs.size() - 1;
                waited = 0;
                setHead(Math.max(other ? 0 : head, leg().end - SKIP_TO));
                speed = CRUISE;
                if (other) sendPath(level, 0);
            }
            default -> {
                setDown(level);
                return true;
            }
        }
        lastTicket = level.getGameTime();
        askForGround(level, Math.min(leg().end, head + 100));
        return false;
    }

    private List<ServerPlayer> riderPlayers(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (TrainService.PendingPassenger r : riders) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
            if (sp != null && !sp.isRemoved()) out.add(sp);
        }
        return out;
    }

    /** Riders carried over from the tunnel run get aboard behind the fade. */
    private void board(ServerLevel level) {
        for (TrainService.PendingPassenger r : riders) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
            if (sp == null || sp.isRemoved()) continue;
            TrainRiders.Place on = sp.getVehicle() instanceof WalkableTrain t ? t.riders().get(sp) : null;
            if (sp.getVehicle() instanceof TrainEntity t) t.letGo(sp);
            else if (sp.getVehicle() != null) sp.stopRiding();
            Vec3 at = path().at(head);
            sp.teleportTo(level, at.x, at.y + 1, at.z, sp.getYRot(), sp.getXRot());
            take(sp, r.seatNumber() - 1, on);
        }
        pullAway(level);
    }

    /** Everyone who comes along is aboard. */
    void pullAway(ServerLevel level) {
        boarded = true;
        hadRiders = !riders.isEmpty();
        speed = 0.0;   // from rest (it used to jump straight to half speed)
        TrainConsist c = consist();
        if (c != null && !c.seats.isEmpty()) {
            Set<Integer> booked = new java.util.TreeSet<>();
            for (Entity e : getPassengers()) booked.add(Math.floorMod(places.homeSeat(e), c.seats.size()));
            entityData.set(TICKETS, TrainCrew.pack(booked));
            entityData.set(ROUND, level.getGameTime());
            tickets = new TicketCheck(TrainCrew.of(c, crew(), ticketSeats()), c);
        }
        level.playSound(null, BlockPos.containing(path().at(head)), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.7F, 0.8F);
        for (ServerPlayer sp : riderPlayers(level)) TrainService.walkingHint(sp);
    }

    private void tickRiders(ServerLevel level) {
        if (remount.isEmpty()) return;
        List<UUID> back = new ArrayList<>(remount);
        remount.clear();
        for (UUID id : back) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(id);
            if (sp == null || !riders.stream().anyMatch(r -> r.playerId().equals(id))) continue;
            double reach = trainLength() + 48;
            if (sp.isAlive() && sp.getVehicle() == null && sp.level() == level && sp.distanceToSqr(this) < reach * reach) {
                sp.startRiding(this, true);
            } else {
                drop(sp);
                TrainService.rideOver(sp);
            }
        }
    }

    /** Lets everyone off behind the fade; the station brings them in on a train of its own out of its tunnel. */
    private void setDown(ServerLevel level) {
        List<TrainService.PendingPassenger> batch = new ArrayList<>();
        for (TrainService.PendingPassenger r : riders) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
            if (sp == null) continue;
            TrainRiders.Place p = places.get(sp);
            batch.add(new TrainService.PendingPassenger(r.playerId(), (p == null ? 0 : p.standing() ? p.home : p.seat) + 1, crew()));
        }
        releasing = true;
        ejectPassengers();
        riders.clear();
        if (!batch.isEmpty()) TrainService.queueArrival(level, link, batch, 0, entityData.get(CONSIST));
        gone();
    }

    /** The passengers have been let off. */
    private boolean gone() {
        if (debug) ProjectZero.LOGGER.info("Line train {} arrived", getId());
        riders.clear();
        releasing = true;
        ejectPassengers();
        discard();
        return true;
    }

    /** Hands the passengers over to the train of blocks that takes this one's place. */
    void release() {
        releasing = true;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        watchers.add(player.getUUID());
        sendPath(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        watchers.remove(player.getUUID());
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
            TrainService.queueArrival((ServerLevel) level(), link, left, 0, entityData.get(CONSIST));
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
