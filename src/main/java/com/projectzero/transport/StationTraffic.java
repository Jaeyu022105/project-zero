package com.projectzero.transport;

import com.projectzero.ProjectZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Live trains at a station (DESIGN-DOCUMENT §16f, 2026-12-19). Each track of a live-train template
 * ({@link StationTemplate#live()}) runs its own little timetable while a player is near:
 *
 * <pre>
 *   EMPTY --(a while)--> IN (a TrainEntity brakes out of the tunnel) --> STOPPED (real blocks, doors open)
 *        <--(gone)------ OUT (the train pulls out into the far tunnel) <--(dwell, or the departure)--
 *   through tracks: EMPTY --> PASS (runs straight through at line speed) --> EMPTY
 * </pre>
 *
 * A stopped train is placed block for block (walk in, sit down, look around) and taken away again, cell by cell
 * back to the template, when it leaves. Trains appear and disappear behind the tunnels' black back walls (the
 * renderer clips them there), so nobody sees one spawn. The boarding tracks wait for ticket holders who sit
 * down; {@link TrainService} sends them off with {@link #depart} and brings arrivals in with {@link #arrive}.
 */
public final class StationTraffic {
    private StationTraffic() {}

    private static final int EMPTY = 0, IN = 1, STOPPED = 2, OUT = 3, PASS = 4;
    private static final double ACTIVE_RADIUS = 176.0;
    private static final int IDLE_TICKS = 20 * 10;

    /** A ride waiting to leave: who goes, and what to do once they are out of sight. */
    private record Departure(List<ServerPlayer> riders, List<Integer> seats, Consumer<List<ServerPlayer>> onGone) {}

    private static final class TrackState {
        final StationTemplate.Track tr;
        int phase = EMPTY;
        long nextAt;
        long stoppedAt;
        @Nullable UUID entity;
        boolean solid;
        /** The people aboard: the same ones from the tunnel to the platform and out again (TrainCrew). */
        long crew;
        @Nullable TrainCrewLive people;
        @Nullable Departure departure;
        long fadeAt = -1;
        List<ServerPlayer> outRiders = List.of();
        /** Latest game time the departing train waits, at the end of its run, for the ride to collect riders. */
        long outEndsBy;
        Consumer<List<ServerPlayer>> outGone;
        List<UUID> inRiders = new ArrayList<>();
        List<Integer> inSeats = new ArrayList<>();
        Consumer<List<ServerPlayer>> inStopped;

        TrackState(StationTemplate.Track tr) {
            this.tr = tr;
        }
    }

    private static final class Station {
        final ServerLevel level;
        final TrainStationLayout.LotGeom g;
        final StationTemplate tpl;
        final List<TrackState> tracks = new ArrayList<>();
        final RandomSource rng;
        long lastPlayerSeen;
        boolean started;

        Station(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate tpl) {
            this.level = level;
            this.g = g;
            this.tpl = tpl;
            for (StationTemplate.Track t : tpl.tracks) tracks.add(new TrackState(t));
            this.rng = RandomSource.create(((long) g.centerX() * 31L) ^ g.centerZ() ^ level.getGameTime());
        }
    }

    private static final Map<String, Station> STATIONS = new HashMap<>();

    private static String key(ServerLevel level, TrainStationLayout.LotGeom g) {
        return level.dimension().location() + "@" + g.centerX() + "," + g.centerZ();
    }

    public static boolean isLive(@Nullable TrainStationLayout.LotGeom g) {
        if (g == null) return false;
        StationTemplate t = StationTemplate.forGeom(g);
        return t != null && t.live() && t.clip != null;
    }

    private static @Nullable Station station(ServerLevel level, TrainStationLayout.LotGeom g) {
        if (!isLive(g)) return null;
        return STATIONS.computeIfAbsent(key(level, g), k -> new Station(level, g, StationTemplate.forGeom(g)));
    }

    public static void clear() {
        STATIONS.clear();
    }

    // ------------------------------------------------------------------ the track frame

    private static Direction forward(Station s, StationTemplate.Track tr) {
        return s.g.worldDir(tr.west ? Direction.WEST : Direction.EAST);
    }

    /** World block of consist cell (0, 0, 0) when the train stands at the platform. */
    private static BlockPos anchor(Station s, StationTemplate.Track tr) {
        int[] p = tr.local(0, 0, 0);
        return s.g.toWorld(p[0], p[1], p[2]);
    }

    private static int clipLo(Station s, Direction f) {
        BlockPos a = s.g.toWorld(s.tpl.clip[0], 0, 0), b = s.g.toWorld(s.tpl.clip[1], 0, 0);
        return Math.min(TrainEntity.along(f, a.getX(), a.getZ()), TrainEntity.along(f, b.getX(), b.getZ()));
    }

    private static int clipHi(Station s, Direction f) {
        BlockPos a = s.g.toWorld(s.tpl.clip[0], 0, 0), b = s.g.toWorld(s.tpl.clip[1], 0, 0);
        return Math.max(TrainEntity.along(f, a.getX(), a.getZ()), TrainEntity.along(f, b.getX(), b.getZ()));
    }

    /** How far back the head starts so the whole train is still behind the entry wall. */
    private static double distIn(Station s, StationTemplate.Track tr) {
        Direction f = forward(s, tr);
        BlockPos a = anchor(s, tr);
        return Math.max(4, TrainEntity.along(f, a.getX(), a.getZ()) - clipLo(s, f) + 1);
    }

    /** How far the train runs until its tail is behind the exit wall. */
    private static double distOut(Station s, StationTemplate.Track tr) {
        Direction f = forward(s, tr);
        BlockPos a = anchor(s, tr);
        TrainConsist c = tr.consist();
        int len = c != null ? c.length : 32;
        return Math.max(4, clipHi(s, f) - TrainEntity.along(f, a.getX(), a.getZ()) + len + 1);
    }

    private static @Nullable TrainEntity entity(Station s, TrackState ts) {
        if (ts.entity == null) return null;
        Entity e = s.level.getEntity(ts.entity);
        return e instanceof TrainEntity t && !t.isRemoved() ? t : null;
    }

    static long newCrew(RandomSource rng) {
        long seed = rng.nextLong();
        return seed == 0 ? 1 : seed;
    }

    /** Fills the standing train with its people, except the seats players came in on. */
    private static void crewAboard(Station s, TrackState ts, java.util.Set<Integer> taken) {
        TrainConsist c = ts.tr.consist();
        if (c == null) return;
        ts.people = new TrainCrewLive(s.level, c, ts.crew, taken, forward(s, ts.tr), anchor(s, ts.tr), ts.tr.role, "");
    }

    private static void crewOff(TrackState ts) {
        if (ts.people != null) ts.people.discard();
        ts.people = null;
    }

    /** Seed of the people aboard the {@code direction} train, 0 when there is none. */
    static long crewOf(ServerLevel level, TrainStationLayout.LotGeom g, String direction) {
        Station s = station(level, g);
        if (s != null) for (TrackState ts : s.tracks) if (ts.tr.role.equals(direction)) return ts.crew;
        return 0;
    }

    private static TrainEntity spawn(Station s, TrackState ts, byte phase, long start, double dist) {
        Direction f = forward(s, ts.tr);
        TrainEntity e = TrainEntity.create(s.level, ts.tr.consistId, anchor(s, ts.tr), f, phase, start, dist,
                clipLo(s, f), clipHi(s, f));
        int[] mg = ts.tr.merge;
        if (mg != null) {
            // the bend onto the line's track, as world along coordinates and a sideways shift
            BlockPos a = s.g.toWorld(mg[0], 0, ts.tr.z), b = s.g.toWorld(mg[1], 0, ts.tr.z);
            BlockPos c = s.g.toWorld(mg[0], 0, ts.tr.z + mg[2]);
            Direction side = f.getClockWise();
            int lat = (c.getX() - a.getX()) * side.getStepX() + (c.getZ() - a.getZ()) * side.getStepZ();
            e.setMerge(TrainEntity.along(f, a.getX(), a.getZ()), TrainEntity.along(f, b.getX(), b.getZ()), lat);
        }
        if (phase != TrainEntity.DEPART) {
            if (ts.crew == 0) ts.crew = newCrew(s.rng);
        }
        e.setCrew(ts.crew);
        s.level.addFreshEntity(e);
        ts.entity = e.getUUID();
        return e;
    }

    // ------------------------------------------------------------------ blocks of a standing train

    private static void solidify(Station s, TrackState ts) {
        TrainConsist c = ts.tr.consist();
        if (c == null) return;
        Direction f = forward(s, ts.tr);
        BlockPos a = anchor(s, ts.tr);
        boolean z0 = ts.tr.west ? ts.tr.doorsNorth : ts.tr.doorsSouth;
        boolean z4 = ts.tr.west ? ts.tr.doorsSouth : ts.tr.doorsNorth;
        clearVolume(s, ts, c, f, a);
        // solids first, then everything that hangs on them
        for (int pass = 0; pass < 2; pass++) {
            for (TrainConsist.Cell cell : c.cells()) {
                boolean attached = !cell.state().canOcclude();
                if ((pass == 1) != attached) continue;
                int[] o = TrainConsist.offset(f, cell.x(), cell.y(), cell.z());
                BlockPos p = a.offset(o[0], o[1], o[2]);
                if (!s.level.isLoaded(p)) continue;
                s.level.setBlock(p, TrainConsist.worldState(cell, f, z0, z4), 2 | 16);
            }
        }
        ts.solid = true;
    }

    /** Puts every cell the train stood in back the way the station template has it. */
    private static void unsolidify(Station s, TrackState ts) {
        TrainConsist c = ts.tr.consist();
        ts.solid = false;
        if (c == null) return;
        Direction f = forward(s, ts.tr);
        BlockPos a = anchor(s, ts.tr);
        net.minecraft.world.level.block.Rotation rot = StationTemplate.rotationFor(s.g.facing());
        for (int pass = 0; pass < 2; pass++) {
            for (TrainConsist.Cell cell : c.cells()) {
                boolean attached = !cell.state().canOcclude();
                if ((pass == 0) != attached) continue;          // attached blocks go first
                int[] o = TrainConsist.offset(f, cell.x(), cell.y(), cell.z());
                BlockPos p = a.offset(o[0], o[1], o[2]);
                if (!s.level.isLoaded(p)) continue;
                int[] l = ts.tr.local(cell.x(), cell.y(), cell.z());
                BlockState want = s.tpl.localState(l[0], l[1], l[2]);
                if (want == null) want = Blocks.AIR.defaultBlockState();
                if (s.level.getBlockEntity(p) != null) s.level.removeBlockEntity(p);
                s.level.setBlock(p, want.rotate(rot), 2 | 16);
            }
        }
    }

    private static AABB volume(TrainConsist c, Direction f, BlockPos a) {
        int[] o1 = TrainConsist.offset(f, 0, -1, 0);
        int[] o2 = TrainConsist.offset(f, c.length - 1, 6, 4);
        return new AABB(Math.min(o1[0], o2[0]), o1[1], Math.min(o1[2], o2[2]),
                Math.max(o1[0], o2[0]) + 1, o2[1] + 1, Math.max(o1[2], o2[2]) + 1).move(a);
    }

    /** Anyone standing where the train is about to be (or was) steps onto the nearest platform. */
    private static void clearVolume(Station s, TrackState ts, TrainConsist c, Direction f, BlockPos a) {
        AABB box = volume(c, f, a);
        for (LivingEntity e : s.level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e.getVehicle() != null) continue;
            BlockPos to = platformSpot(s, ts, e.blockPosition());
            e.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        }
    }

    private static BlockPos platformSpot(Station s, TrackState ts, BlockPos near) {
        int[] l = s.g.toLocal(near);
        int x = Math.max(s.tpl.clip[0] + 3, Math.min(s.tpl.clip[1] - 3, l[0]));
        if (ts.tr.doorsNorth) return s.g.toWorld(x, 1, ts.tr.z - 2);
        if (ts.tr.doorsSouth) return s.g.toWorld(x, 1, ts.tr.z + 6);
        return TrainStationLayout.platformArrivalPos(s.g);
    }

    // ------------------------------------------------------------------ the timetable

    public static void tick(ServerLevel level) {
        if (STATIONS.isEmpty() && level.getGameTime() % 40 != 0) return;
        long now = level.getGameTime();
        if (now % 40 == 0) discover(level);
        Iterator<Station> it = STATIONS.values().iterator();
        while (it.hasNext()) {
            Station s = it.next();
            if (s.level != level) continue;
            try {
                if (!tickStation(s, now)) {
                    shutDown(s);
                    it.remove();
                }
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.error("Station traffic failed at {}, {}", s.g.centerX(), s.g.centerZ(), e);
                shutDown(s);
                it.remove();
            }
        }
    }

    /** Wakes the stations players are near. */
    private static void discover(ServerLevel level) {
        if (!com.projectzero.worldgen.continent.Continent.isContinent(level)) return;
        for (TrainSavedData.StationRecord r : TrainSavedData.get(level).allStations()) {
            if (!r.hasStation() || r.lot() == null || !isLive(r.lot())) continue;
            if (STATIONS.containsKey(key(level, r.lot()))) continue;
            if (playerNear(level, r.lot())) station(level, r.lot());
        }
    }

    private static boolean playerNear(ServerLevel level, TrainStationLayout.LotGeom g) {
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - g.centerX(), dz = p.getZ() - g.centerZ();
            if (dx * dx + dz * dz < ACTIVE_RADIUS * ACTIVE_RADIUS) return true;
        }
        return false;
    }

    /** False when the station can go to sleep. */
    private static boolean tickStation(Station s, long now) {
        BlockPos center = new BlockPos(s.g.centerX(), s.g.floorY(), s.g.centerZ());
        if (!s.level.isLoaded(center)) return busy(s);
        if (playerNear(s.level, s.g)) s.lastPlayerSeen = now;
        else if (now - s.lastPlayerSeen > IDLE_TICKS && !busy(s)) return false;
        if (!s.started) {
            s.started = true;
            // a train left standing by a crash or an unloaded chunk goes first (the template has empty tracks)
            for (TrackState ts : s.tracks) {
                if (ts.tr.stops() && s.level.isLoaded(anchor(s, ts.tr))) unsolidify(s, ts);
            }
            // first trains come in soon, the boarding ones first, staggered so they don't all arrive at once
            int k = 0;
            for (TrackState ts : s.tracks) {
                ts.nextAt = now + (ts.tr.boarding() ? 60 + 80 * k : 200 + s.rng.nextInt(600));
                if (ts.tr.boarding()) k++;
            }
        }
        for (TrackState ts : s.tracks) tickTrack(s, ts, now);
        return true;
    }

    private static boolean busy(Station s) {
        for (TrackState ts : s.tracks) {
            if (ts.departure != null || !ts.inRiders.isEmpty() || !ts.outRiders.isEmpty()) return true;
        }
        return false;
    }

    private static void tickTrack(Station s, TrackState ts, long now) {
        StationTemplate.Track tr = ts.tr;
        switch (ts.phase) {
            case EMPTY -> {
                if (now < ts.nextAt) return;
                if (tr.stops()) {
                    spawn(s, ts, TrainEntity.ARRIVE, now, distIn(s, tr));
                    ts.phase = IN;
                    s.level.playSound(null, anchor(s, tr), SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.8F, 0.7F);
                } else {
                    spawn(s, ts, TrainEntity.PASS, now, Math.max(distIn(s, tr), distOut(s, tr)));
                    ts.phase = PASS;
                }
            }
            case IN -> {
                TrainEntity e = entity(s, ts);
                if (e != null && !e.finished()) return;
                // the train has stopped: swap the picture for the real thing
                solidify(s, ts);
                List<ServerPlayer> arrived = new ArrayList<>();
                java.util.Set<Integer> taken = e != null ? e.takenSeats() : java.util.Set.of();
                if (e != null) {
                    e.releasing = true;
                    for (Entity p : new ArrayList<>(e.getPassengers())) {
                        int seat = e.seatIndexOf(p);
                        p.stopRiding();
                        if (p instanceof ServerPlayer sp) {
                            sitDown(s, ts, sp, seat);
                            arrived.add(sp);
                        }
                    }
                    e.discard();
                }
                crewAboard(s, ts, taken);
                ts.entity = null;
                ts.phase = STOPPED;
                ts.stoppedAt = now;
                s.level.playSound(null, anchor(s, tr), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.7F, 1.4F);
                if (ts.inStopped != null) ts.inStopped.accept(arrived);
                ts.inStopped = null;
                ts.inRiders.clear();
                ts.inSeats.clear();
            }
            case STOPPED -> {
                long dwell = now - ts.stoppedAt;
                if (dwell % 40 == 39 && ts.people != null) ts.people.keepAboard();
                if (ts.departure != null) {
                    leave(s, ts, now, ts.departure);
                    ts.departure = null;
                    return;
                }
                long minDwell = tr.boarding() ? 20 * 60 : 20 * (25 + (int) (Math.abs(tr.z * 7L + tr.stop) % 20));
                if (dwell >= minDwell && !anyoneSeated(s, ts)) {
                    leave(s, ts, now, null);
                }
            }
            case OUT -> {
                TrainEntity e = entity(s, ts);
                if (ts.fadeAt >= 0 && now >= ts.fadeAt) {
                    ts.fadeAt = -1;
                    List<ServerPlayer> still = new ArrayList<>();
                    for (ServerPlayer sp : ts.outRiders) if (!sp.isRemoved()) still.add(sp);
                    if (ts.outGone != null) ts.outGone.accept(still);
                    ts.outGone = null;
                }
                if (e != null && !e.finished()) return;
                if (ts.outGone != null) {
                    // the run is over before the fade fired (a stalled server): hand the riders on now
                    ts.fadeAt = -1;
                    List<ServerPlayer> still = new ArrayList<>();
                    for (ServerPlayer sp : ts.outRiders) if (!sp.isRemoved()) still.add(sp);
                    ts.outGone.accept(still);
                    ts.outGone = null;
                }
                if (e != null) {
                    // Riders stay in their seats (behind the fade) until the ride takes them; dropping them here
                    // left one standing in the hillside past the tunnel (owner playtest 2026-12-19).
                    boolean waiting = false;
                    for (Entity p : e.getPassengers()) waiting |= ts.outRiders.contains(p);
                    if (waiting && now < ts.outEndsBy) return;
                    e.releasing = true;
                    List<Entity> left = new ArrayList<>(e.getPassengers());
                    e.ejectPassengers();
                    e.discard();
                    // anyone the ride never collected goes back to the platform, never into the ground
                    for (Entity p : left) {
                        if (p instanceof ServerPlayer sp && !sp.isRemoved() && sp.level() == s.level) {
                            BlockPos to = TrainStationLayout.platformArrivalPos(s.g);
                            sp.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                        }
                    }
                }
                ts.entity = null;
                ts.outRiders = List.of();
                ts.crew = 0;
                ts.phase = EMPTY;
                ts.nextAt = now + (tr.boarding() ? 20 * (8 + s.rng.nextInt(10)) : 20 * (20 + s.rng.nextInt(50)));
            }
            case PASS -> {
                TrainEntity e = entity(s, ts);
                if (e != null && !e.finished()) return;
                if (e != null) e.discard();
                ts.entity = null;
                ts.crew = 0;
                ts.phase = EMPTY;
                ts.nextAt = now + 20 * (45 + s.rng.nextInt(75));
            }
            default -> { }
        }
    }

    private static boolean anyoneSeated(Station s, TrackState ts) {
        TrainConsist c = ts.tr.consist();
        if (c == null) return false;
        AABB box = volume(c, forward(s, ts.tr), anchor(s, ts.tr)).inflate(0.5);
        for (TrainSeatEntity seat : s.level.getEntitiesOfClass(TrainSeatEntity.class, box)) {
            if (!seat.getPassengers().isEmpty()) return true;
        }
        return false;
    }

    private static void sitDown(Station s, TrackState ts, ServerPlayer sp, int seatIndex) {
        TrainConsist c = ts.tr.consist();
        if (c == null || c.seats.isEmpty()) return;
        Direction f = forward(s, ts.tr);
        StationTemplate.Seat seat = c.seats.get(Math.floorMod(seatIndex, c.seats.size()));
        int[] o = TrainConsist.offset(f, seat.x(), seat.y(), seat.z());
        BlockPos p = anchor(s, ts.tr).offset(o[0], o[1], o[2]);
        float yaw = TrainConsist.rotationFor(f).rotate(seat.look()).toYRot();
        sp.teleportTo(s.level, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, yaw, 0.0F);
        TrainSeatEntity e = TrainSeatEntity.createAt(s.level, p, yaw, "", seatIndex + 1);
        s.level.addFreshEntity(e);
        sp.startRiding(e, true);
    }

    /** The doors close and the train pulls out, carrying {@code d}'s riders (if any). */
    private static void leave(Station s, TrackState ts, long now, @Nullable Departure d) {
        TrainConsist c = ts.tr.consist();
        if (c == null) return;
        Direction f = forward(s, ts.tr);
        BlockPos a = anchor(s, ts.tr);
        double dist = distOut(s, ts.tr);
        crewOff(ts);
        TrainEntity e = spawn(s, ts, TrainEntity.DEPART, now, dist);
        List<ServerPlayer> riders = new ArrayList<>();
        if (d != null) {
            for (int i = 0; i < d.riders().size(); i++) {
                ServerPlayer sp = d.riders().get(i);
                if (sp.isRemoved() || sp.level() != s.level) continue;
                if (sp.getVehicle() instanceof TrainSeatEntity seat) {
                    sp.stopRiding();
                    seat.discard();
                } else if (sp.getVehicle() != null) {
                    sp.stopRiding();
                }
                if (e.board(sp, d.seats().get(i))) riders.add(sp);
            }
        }
        // everyone else aboard (sitting without a ticket for this train, or just looking round) steps off
        AABB box = volume(c, f, a).inflate(0.5);
        for (TrainSeatEntity seat : s.level.getEntitiesOfClass(TrainSeatEntity.class, box)) {
            for (Entity p : new ArrayList<>(seat.getPassengers())) p.stopRiding();
            seat.discard();
        }
        clearVolume(s, ts, c, f, a);
        unsolidify(s, ts);
        ts.phase = OUT;
        ts.outRiders = riders;
        s.level.playSound(null, a, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.9F, 1.2F);
        s.level.playSound(null, a, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.4F);
        if (d != null) {
            // the screen fades just before the first rider's seat would pass into the tunnel wall
            double first = Double.MAX_VALUE;
            int hi = clipHi(s, f);
            for (ServerPlayer sp : riders) {
                BlockPos seat = e.seatBlock(e.seatIndexOf(sp));
                if (seat == null) continue;
                double o = hi - 1 - TrainEntity.along(f, seat.getX(), seat.getZ());
                first = Math.min(first, TrainEntity.timeAtOffset(TrainEntity.DEPART, dist, o));
            }
            if (first == Double.MAX_VALUE) first = 60;
            ts.fadeAt = now + (long) Math.max(16, Math.min(200, first - 16));
            ts.outEndsBy = now + (long) TrainEntity.duration(TrainEntity.DEPART, dist) + 200;
            ts.outGone = d.onGone();
            if (riders.isEmpty()) {
                ts.fadeAt = now;
            }
        }
    }

    // ------------------------------------------------------------------ the ride's ends

    /** The boarding train's state for a direction: true while it stands at the platform. */
    public static boolean boardingTrainIn(ServerLevel level, TrainStationLayout.LotGeom g, String direction) {
        Station s = station(level, g);
        if (s == null) return true;
        for (TrackState ts : s.tracks) {
            if (ts.tr.role.equals(direction)) return ts.phase == STOPPED;
        }
        return false;
    }

    /**
     * Sends the {@code direction} train away with these riders (seat numbers 1-based). {@code onGone} runs once
     * their view has gone dark behind the tunnel wall (the ride starts there). False when the station has no live
     * boarding train standing for it: the caller falls back to the plain ride.
     */
    public static boolean depart(ServerLevel level, TrainStationLayout.LotGeom g, String direction,
                                 List<ServerPlayer> riders, List<Integer> seatNumbers,
                                 Consumer<List<ServerPlayer>> onGone) {
        Station s = station(level, g);
        if (s == null) return false;
        for (TrackState ts : s.tracks) {
            if (!ts.tr.role.equals(direction)) continue;
            if (ts.phase != STOPPED || ts.departure != null) return false;
            List<Integer> idx = new ArrayList<>();
            for (int n : seatNumbers) idx.add(Math.max(0, n - 1));
            ts.departure = new Departure(new ArrayList<>(riders), idx, onGone);
            s.lastPlayerSeen = level.getGameTime();
            return true;
        }
        return false;
    }

    /**
     * Brings riders in on a train that pulls into this station, already seated; {@code onStopped} runs when it
     * stands at the platform (they are then sat in its seats as blocks). False when no track is free: the caller
     * sets them down the old way.
     */
    public static boolean arrive(ServerLevel level, TrainStationLayout.LotGeom g, List<ServerPlayer> riders,
                                 List<Integer> seatNumbers, long crew, Consumer<List<ServerPlayer>> onStopped) {
        Station s = station(level, g);
        if (s == null || riders.isEmpty()) return false;
        long now = level.getGameTime();
        s.lastPlayerSeen = now;
        if (!s.started) {
            s.started = true;
            for (TrackState ts : s.tracks) ts.nextAt = now + 200 + s.rng.nextInt(400);
        }
        TrackState pick = null;
        for (int pass = 0; pass < 3 && pick == null; pass++) {
            for (TrackState ts : s.tracks) {
                if (!ts.tr.stops()) continue;
                boolean free = ts.phase == EMPTY || (pass == 2 && ts.phase == IN && ts.inRiders.isEmpty());
                // on a station on the line, arrivals come in off the line (east-bound), not out of the carriage shed
                boolean fromLine = s.tpl.lineEnd == null || !ts.tr.west;
                boolean preferred = pass == 0 ? !ts.tr.boarding() && fromLine : pass == 1 ? fromLine : true;
                if (free && preferred) {
                    pick = ts;
                    break;
                }
            }
        }
        if (pick == null) return false;
        TrainEntity old = entity(s, pick);
        if (old != null) old.discard();
        StationTemplate.Track tr = pick.tr;
        TrainConsist c = tr.consist();
        if (c == null || c.seats.isEmpty()) return false;
        Direction f = forward(s, tr);
        double dist = distIn(s, tr);
        // start the run part-way, so the first rider comes out of the tunnel just as the screen clears
        int lo = clipLo(s, f);
        double firstT = Double.MAX_VALUE;
        List<Integer> idx = new ArrayList<>();
        for (int n : seatNumbers) idx.add(Math.floorMod(n - 1, c.seats.size()));
        BlockPos a = anchor(s, tr);
        for (int i : idx) {
            StationTemplate.Seat seat = c.seats.get(i);
            int[] o = TrainConsist.offset(f, seat.x(), seat.y(), seat.z());
            int seatAlong = TrainEntity.along(f, a.getX() + o[0], a.getZ() + o[2]);
            firstT = Math.min(firstT, TrainEntity.timeAtOffset(TrainEntity.ARRIVE, dist, lo + 1 - seatAlong));
        }
        long start = now + 22 - (long) Math.max(0, firstT);
        pick.crew = crew;      // the people they rode with (0: someone else)
        TrainEntity e = spawn(s, pick, TrainEntity.ARRIVE, Math.min(now, start), dist);
        pick.phase = IN;
        pick.inStopped = onStopped;
        for (int i = 0; i < riders.size(); i++) {
            ServerPlayer sp = riders.get(i);
            if (sp.getVehicle() != null) sp.stopRiding();
            sp.teleportTo(level, e.getX(), e.getY(), e.getZ(), sp.getYRot(), sp.getXRot());
            if (e.board(sp, idx.get(i))) {
                pick.inRiders.add(sp.getUUID());
                Direction look = e.seatLook(idx.get(i));
                if (look != null) {
                    sp.setYRot(look.toYRot());
                    sp.setYHeadRot(look.toYRot());
                }
            }
        }
        level.playSound(null, a, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.8F, 0.7F);
        return true;
    }

    private static void shutDown(Station s) {
        for (TrackState ts : s.tracks) {
            TrainEntity e = entity(s, ts);
            if (e != null) {
                e.releasing = true;
                e.ejectPassengers();
                e.discard();
            }
            crewOff(ts);
            if (ts.solid && s.level.isLoaded(anchor(s, ts.tr))) unsolidify(s, ts);
            ts.solid = false;
        }
    }

    /** Server stopping: put every standing train back into the template so nothing is saved half-built. */
    public static void shutDownAll() {
        for (Station s : STATIONS.values()) {
            try {
                shutDown(s);
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("Station traffic shutdown failed", e);
            }
        }
        STATIONS.clear();
    }
}
