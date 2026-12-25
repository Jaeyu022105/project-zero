package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.transport.track.Points;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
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
 *
 * <p>A train that comes in off the line ({@link LineTrainEntity}) asks for a platform with {@link #berth}: one of the
 * free ones at random is kept for it, whatever train usually calls there, and {@link #stand} puts it there block for
 * block. It leaves again once its passengers are off, and the platform goes back to its own timetable.
 */
public final class StationTraffic {
    private StationTraffic() {}

    private static final int EMPTY = 0, IN = 1, STOPPED = 2, OUT = 3, PASS = 4, KEPT = 5;
    private static final double ACTIVE_RADIUS = 176.0;
    private static final int IDLE_TICKS = 20 * 10;

    /** A ride waiting to leave: who goes, and what to do once they are out of sight. */
    private record Departure(List<ServerPlayer> riders, List<Integer> seats, @Nullable LineStart onLine,
                             Consumer<List<ServerPlayer>> onGone) {}

    /** Sets the train at a platform going along the line it stands on; null when it cannot (it takes the tunnel). */
    interface LineStart {
        @Nullable LineTrainEntity start(StationTemplate.Track track, long crew);
    }

    private static final class TrackState {
        /** The track with its usual train, and with the train that is on it now (a guest off the line may differ). */
        final StationTemplate.Track home;
        StationTemplate.Track tr;
        int phase = EMPTY;
        /** A train that brought passengers: it waits for them to get off, then goes. */
        boolean guest;
        long lastAboard, keptUntil;
        /** The train that left this platform along the line, until it is well clear of the station. */
        @Nullable LineTrainEntity onLine;
        /** Blocks past the lot's edge that a long train stands in, to put back when it goes. */
        final Map<BlockPos, BlockState> under = new HashMap<>();
        long nextAt;
        long stoppedAt;
        /** The moving train itself: looking it up by id fails while its chunk is only just loading. */
        @Nullable TrainEntity entity;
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
        Consumer<List<ServerPlayer>> inStopped;

        TrackState(StationTemplate.Track tr) {
            this.home = tr;
            this.tr = tr;
        }

        /** The guest has gone (or never came): back to the usual train. */
        void ownAgain() {
            tr = home;
            guest = false;
        }
    }

    private static final class Station {
        final ServerLevel level;
        final TrainStationLayout.LotGeom g;
        final StationTemplate tpl;
        final List<TrackState> tracks = new ArrayList<>();
        final RandomSource rng;
        long lastPlayerSeen;
        /** A train is coming in along the line: nothing else uses it until then. */
        long lineKeptUntil;
        /** What a player had set the points to, kept while a train that has to go another way runs over them; or -1. */
        int hand = -1;
        /** When a train may come in for a player's setting of the points; 0 while there is none. */
        long answerAt;
        boolean started;

        Station(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate tpl) {
            this.level = level;
            this.g = g;
            this.tpl = tpl;
            for (StationTemplate.Track t : tpl.tracks) tracks.add(new TrackState(t));
            this.rng = RandomSource.create(((long) g.centerX() * 31L) ^ g.centerZ() ^ level.getGameTime());
        }
    }

    /** Holds a station while a train with passengers runs in (much longer than the run takes; it ends by itself). */
    private static final TicketType<ChunkPos> GUEST_TICKET =
            TicketType.create("pz_guest_train", Comparator.comparingLong(ChunkPos::toLong), 20 * 60);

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

    /** Whether a train on the move at some station is over this box. */
    static boolean trainOver(ServerLevel level, AABB box) {
        for (Station s : STATIONS.values()) {
            if (s.level != level) continue;
            for (TrackState ts : s.tracks) {
                TrainEntity e = entity(s, ts);
                if (e == null) continue;
                if (e.over(box)) return true;
                // the station's own points stay as they are from when its train is on the way until it is over them
                if (!overPoints(s, ts.tr, e.phase())) continue;
                BlockPos tip = s.tpl.pointsTip(s.g);
                if (box.contains(tip.getCenter()) && !e.clearOf(tip)) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ the points

    /** Whether a train on this track runs over the points outside the station: in off the line, or out onto it. */
    private static boolean overPoints(Station s, StationTemplate.Track tr, byte phase) {
        return s.tpl.hasPoints() && (!tr.stops() || (phase == TrainEntity.DEPART) == tr.west);
    }

    private static void setPoints(Station s, StationTemplate.Track tr) {
        Points.set(s.level, s.tpl.pointsTip(s.g), s.tpl.routeOf(tr.index));
    }

    /** A train that does not choose its platform by the points runs over them: the player's setting comes back after it. */
    private static void keepHand(Station s) {
        int way = Points.byHand(s.level, s.tpl.pointsTip(s.g));
        if (way >= 0) s.hand = way;
    }

    /** Whether a train is on its way over the points outside the station; only one can be on that one track. */
    private static boolean throatTaken(Station s) {
        for (TrackState ts : s.tracks) {
            if (ts.onLine != null) return true;
            TrainEntity e = entity(s, ts);
            if (e != null && !e.finished() && overPoints(s, ts.tr, e.phase())) return true;
        }
        return false;
    }

    /** Whether a train leaving from this track has to let another over the points first. */
    private static boolean throatInUse(Station s, StationTemplate.Track tr) {
        return overPoints(s, tr, TrainEntity.DEPART) && (s.hand >= 0 || throatTaken(s) || byHand(s, null) != null);
    }

    /** The platform a player chose still has an empty train standing at it: the next one waits out on the line for it. */
    private static boolean chosenSoonFree(Station s, TrackState own) {
        if (!s.tpl.hasPoints()) return false;
        int way = Points.byHand(s.level, s.tpl.pointsTip(s.g));
        if (way < 0) return false;
        for (TrackState ts : s.tracks) {
            if (ts == own || !ts.home.stops() || s.tpl.routeOf(ts.home.index) != way) continue;
            if (ts.phase == IN || ts.phase == OUT) return true;
            if (ts.phase == STOPPED) return ts.departure == null && !playersAboard(s, ts);
        }
        return false;
    }

    /** The free platform a player has set the points for, other than {@code own}; null when there is none. */
    private static @Nullable TrackState byHand(Station s, @Nullable TrackState own) {
        if (!s.tpl.hasPoints()) return null;
        int way = Points.byHand(s.level, s.tpl.pointsTip(s.g));
        if (way < 0) return null;
        for (TrackState ts : s.tracks) {
            if (ts != own && ts.home.stops() && ts.phase == EMPTY && s.tpl.routeOf(ts.home.index) == way) return ts;
        }
        return null;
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
        return ts.entity != null && !ts.entity.isRemoved() ? ts.entity : null;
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
        if (s != null) for (TrackState ts : s.tracks) if (ts.home == s.tpl.trackFor(direction)) return ts.crew;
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
        ts.entity = e;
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
                int[] l = ts.tr.local(cell.x(), cell.y(), cell.z());
                if (s.tpl.localState(l[0], l[1], l[2]) == null) ts.under.putIfAbsent(p, s.level.getBlockState(p));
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
                want = want != null ? want.rotate(rot) : ts.under.getOrDefault(p, Blocks.AIR.defaultBlockState());
                if (s.level.getBlockEntity(p) != null) s.level.removeBlockEntity(p);
                s.level.setBlock(p, want, 2 | 16);
            }
        }
        ts.under.clear();
        if (s.tpl.hasPoints()) {
            // the track under a train that stood on the points: bends are more than their block states
            AABB box = volume(c, f, a).inflate(1);
            BlockPos tip = s.tpl.pointsTip(s.g);
            s.tpl.layPoints(s.level, s.g, p -> box.contains(p.getCenter()) && s.level.isLoaded(p));
            Points.refresh(s.level, tip);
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

    /** The next train in off the line comes for a player who has set the points, to the platform they chose. */
    private static void answerLever(Station s, long now) {
        if (s.hand >= 0 || !s.tpl.hasPoints() || Points.byHand(s.level, s.tpl.pointsTip(s.g)) < 0) {
            s.answerAt = 0;
            return;
        }
        if (s.answerAt == 0) s.answerAt = now + 20 * 4;
        TrackState ts = byHand(s, null);
        if (now < s.answerAt || ts == null || throatTaken(s)) return;
        for (TrackState any : s.tracks) if (any.phase == KEPT) return;
        ts.tr = guestTrack(s, ts.home, null);
        if (!overPoints(s, ts.tr, TrainEntity.ARRIVE)) {
            ts.ownAgain();
            return;
        }
        setPoints(s, ts.tr);
        spawn(s, ts, TrainEntity.ARRIVE, now, distIn(s, ts.tr));
        ts.phase = IN;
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
                if (!ts.tr.stops() || !s.level.isLoaded(anchor(s, ts.tr))) continue;
                if (ts.home.parkedBefore != null) {
                    ts.tr = ts.home.parkedBefore;
                    unsolidify(s, ts);
                    ts.tr = ts.home;
                }
                unsolidify(s, ts);
            }
            // first trains come in soon, the boarding ones first, staggered so they don't all arrive at once
            int k = 0;
            for (TrackState ts : s.tracks) {
                ts.nextAt = now + (ts.tr.boarding() ? 60 + 80 * k : 200 + s.rng.nextInt(600));
                if (ts.tr.boarding()) k++;
            }
        }
        if (s.hand >= 0 && !throatTaken(s) && s.tracks.stream().noneMatch(ts -> ts.phase == KEPT)) {
            BlockPos tip = s.tpl.pointsTip(s.g);
            if (Points.byHand(s.level, tip) < 0) Points.byHandAgain(s.level, tip, s.hand);
            s.hand = -1;
        }
        answerLever(s, now);
        for (TrackState ts : s.tracks) tickTrack(s, ts, now);
        return true;
    }

    private static boolean busy(Station s) {
        for (TrackState ts : s.tracks) {
            if (ts.departure != null || ts.phase == KEPT || ts.guest || !ts.inRiders.isEmpty() || !ts.outRiders.isEmpty()) return true;
        }
        return false;
    }

    private static void tickTrack(Station s, TrackState ts, long now) {
        StationTemplate.Track tr = ts.tr;
        switch (ts.phase) {
            case EMPTY -> {
                if (now < ts.nextAt || lineTaken(s, tr, true, now)) return;
                if (overPoints(s, tr, TrainEntity.ARRIVE)) {
                    if (s.hand >= 0 || throatTaken(s) || tr.stops() && chosenSoonFree(s, ts)) return;
                    TrackState other = tr.stops() ? byHand(s, ts) : null;
                    if (other != null) {
                        // someone pulled the lever: this train goes to the platform they chose, whatever it is
                        other.tr = guestTrack(s, other.home, tr.consistId);
                        ts.nextAt = now + 20 * (30 + s.rng.nextInt(40));
                        ts = other;
                        tr = other.tr;
                        ProjectZero.LOGGER.debug("Station at {}, {}: the lever sends a train to track {}", s.g.centerX(), s.g.centerZ(), tr.index);
                    }
                    if (!tr.stops()) keepHand(s);
                    setPoints(s, tr);
                }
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
                ts.guest = !ts.inRiders.isEmpty();
                ts.lastAboard = now;
                List<ServerPlayer> arrived = new ArrayList<>();
                java.util.Set<Integer> taken = e != null ? e.takenSeats() : java.util.Set.of();
                if (e != null) {
                    e.releasing = true;
                    for (Entity p : new ArrayList<>(e.getPassengers())) {
                        TrainRiders.Place at = e.riders().get(p);
                        int seat = e.seatIndexOf(p);
                        p.stopRiding();
                        if (p instanceof ServerPlayer sp) {
                            setDown(s, ts, sp, seat, at);
                            arrived.add(sp);
                        }
                    }
                    e.discard();
                }
                for (UUID id : ts.inRiders) {
                    // the train was lost on the way in (its land was dropped): its passengers are still here
                    if (s.level.getPlayerByUUID(id) instanceof ServerPlayer sp && !arrived.contains(sp)
                            && !(sp.getVehicle() instanceof WalkableTrain)) {
                        BlockPos to = platformSpot(s, ts, anchor(s, tr));
                        sp.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                        arrived.add(sp);
                    }
                }
                crewAboard(s, ts, taken);
                ts.entity = null;
                ts.phase = STOPPED;
                ts.stoppedAt = now;
                s.level.playSound(null, anchor(s, tr), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.7F, 1.4F);
                if (ts.inStopped != null) ts.inStopped.accept(arrived);
                ts.inStopped = null;
                ts.inRiders.clear();
            }
            case STOPPED -> {
                long dwell = now - ts.stoppedAt;
                if (dwell % 40 == 39 && ts.people != null) ts.people.keepAboard();
                if (ts.guest) {
                    // the train that brought passengers waits until the last of them is off, then a moment more
                    if (playersAboard(s, ts)) ts.lastAboard = now;
                    boolean off = dwell > 20 * 12 && now - ts.lastAboard > 20 * 6;
                    if ((off || dwell > 20 * 60 * 5) && !lineTaken(s, tr, false, now) && !throatInUse(s, tr)) leave(s, ts, now, null);
                    return;
                }
                if (ts.departure != null) {
                    // let a train that is coming in off the line pass first
                    if (lineTaken(s, tr, false, now) || throatInUse(s, tr)) return;
                    leave(s, ts, now, ts.departure);
                    ts.departure = null;
                    return;
                }
                long minDwell = tr.boarding() ? 20 * 60 : 20 * (25 + (int) (Math.abs(tr.z * 7L + tr.stop) % 20));
                if (dwell >= minDwell && !anyoneSeated(s, ts) && !lineTaken(s, tr, false, now) && !throatInUse(s, tr)) {
                    leave(s, ts, now, null);
                }
            }
            case KEPT -> {
                if (now < ts.keptUntil) return;
                ts.ownAgain();
                ts.phase = EMPTY;
                ts.nextAt = now + 200;
            }
            case OUT -> {
                if (ts.onLine != null) {
                    if (!ts.onLine.isRemoved() && ts.onLine.travelled() < 260) return;
                    ts.onLine = null;
                }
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
                            TrainService.rideOver(sp);
                            sp.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                        }
                    }
                }
                ts.entity = null;
                ts.outRiders = List.of();
                ts.crew = 0;
                ts.ownAgain();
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

    private static boolean playersAboard(Station s, TrackState ts) {
        TrainConsist c = ts.tr.consist();
        if (c == null) return false;
        for (ServerPlayer p : s.level.getEntitiesOfClass(ServerPlayer.class, volume(c, forward(s, ts.tr), anchor(s, ts.tr)))) {
            if (!p.isSpectator()) return true;
        }
        return false;
    }

    /**
     * Whether a train coming in off the line keeps this one from moving: {@code in}, it would arrive or pass, else
     * leave. Trains out of and into the carriage shed never touch the line, and one that has no platform yet keeps
     * nobody: it may be waiting for this very train to go.
     */
    private static boolean lineTaken(Station s, StationTemplate.Track tr, boolean in, long now) {
        if (s.tpl.lineEnd == null || now >= s.lineKeptUntil) return false;
        boolean coming = false;
        for (TrackState ts : s.tracks) coming |= ts.phase == KEPT;
        if (!coming) return false;
        return !tr.stops() || (in ? !tr.west : tr.west);
    }

    /** A passenger of the train that has just become blocks: into their seat, or left standing where they stand. */
    private static void setDown(Station s, TrackState ts, ServerPlayer sp, int seat, @Nullable TrainRiders.Place at) {
        if (at == null || !at.standing()) {
            sitDown(s, ts, sp, seat);
            return;
        }
        net.minecraft.world.phys.Vec3 p = TrainCrewLive.at(anchor(s, ts.tr), forward(s, ts.tr), at.x - 0.5, at.y, at.z - 0.5);
        sp.teleportTo(s.level, p.x, p.y + 0.01, p.z, sp.getYRot(), sp.getXRot());
    }

    private static void sitDown(Station s, TrackState ts, ServerPlayer sp, int seatIndex) {
        TrainConsist c = ts.tr.consist();
        if (c == null || c.seats.isEmpty()) return;
        Direction f = forward(s, ts.tr);
        StationTemplate.Seat seat = c.seats.get(Math.floorMod(seatIndex, c.seats.size()));
        int[] o = TrainConsist.offset(f, seat.x(), seat.y(), seat.z());
        BlockPos p = anchor(s, ts.tr).offset(o[0], o[1], o[2]);
        float yaw = TrainConsist.rotationFor(f).rotate(seat.look()).toYRot();
        sp.teleportTo(s.level, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, sp.getYRot(), sp.getXRot());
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
        if (overPoints(s, ts.tr, TrainEntity.DEPART)) {
            keepHand(s);
            setPoints(s, ts.tr);
        }
        LineTrainEntity line = d != null && d.onLine() != null ? d.onLine().start(ts.tr, ts.crew) : null;
        TrainEntity e = line != null ? null : spawn(s, ts, TrainEntity.DEPART, now, dist);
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
                if (line != null) {
                    line.riders.add(new TrainService.PendingPassenger(sp.getUUID(), d.seats().get(i) + 1, ts.crew));
                    line.take(sp, d.seats().get(i), null);
                } else if (e.board(sp, d.seats().get(i))) {
                    riders.add(sp);
                }
            }
            if (line != null) line.pullAway(s.level);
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
        com.projectzero.transport.block.TrainControlsBlock.soundHorn(s.level, a.above(2).getCenter(), !c.id.startsWith("emu"));
        if (line != null) {
            ts.onLine = line;      // the same train all the way: it is out of the station's hands now
            return;
        }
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
     * their view has gone dark behind the tunnel wall (the ride starts there), unless {@code onLine} takes the train
     * straight out along the line. False when the station has no live
     * boarding train standing for it: the caller falls back to the plain ride.
     */
    public static boolean depart(ServerLevel level, TrainStationLayout.LotGeom g, String direction,
                                 List<ServerPlayer> riders, List<Integer> seatNumbers,
                                 @Nullable LineStart onLine, Consumer<List<ServerPlayer>> onGone) {
        Station s = station(level, g);
        StationTemplate.Track from = s != null ? s.tpl.trackFor(direction) : null;
        if (from == null) return false;
        for (TrackState ts : s.tracks) {
            if (ts.tr != from) continue;
            if (ts.phase != STOPPED || ts.departure != null) return false;
            List<Integer> idx = new ArrayList<>();
            for (int n : seatNumbers) idx.add(Math.max(0, n - 1));
            ts.departure = new Departure(new ArrayList<>(riders), idx, onLine, onGone);
            s.lastPlayerSeen = level.getGameTime();
            return true;
        }
        return false;
    }

    /**
     * Brings riders in on a train that pulls into this station, already seated; {@code onStopped} runs when it
     * stands at the platform (they are then sat in its seats as blocks). False when no track is free: the caller
     * sets them down the old way.
     *
     * @param consistId the train they rode in, so the same one pulls in; null: whichever calls at that platform
     */
    public static boolean arrive(ServerLevel level, TrainStationLayout.LotGeom g, List<ServerPlayer> riders,
                                 List<Integer> seatNumbers, long crew, @Nullable String consistId,
                                 Consumer<List<ServerPlayer>> onStopped) {
        Station s = station(level, g);
        if (s == null || riders.isEmpty()) return false;
        long now = level.getGameTime();
        s.lastPlayerSeen = now;
        if (!s.started) {
            s.started = true;
            for (TrackState ts : s.tracks) ts.nextAt = now + 200 + s.rng.nextInt(400);
        }
        List<TrackState> free = new ArrayList<>();
        for (TrackState ts : s.tracks) if (ts.home.stops() && ts.phase == EMPTY) free.add(ts);
        if (free.isEmpty()) {
            for (TrackState ts : s.tracks) if (ts.home.stops() && ts.phase == IN && ts.inRiders.isEmpty()) free.add(ts);
        }
        if (free.isEmpty()) return false;
        TrackState pick = free.get(s.rng.nextInt(free.size()));
        TrainEntity old = entity(s, pick);
        if (old != null) old.discard();
        pick.tr = guestTrack(s, pick.home, consistId);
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
        e.goAlong();
        // the run can start a long way from the platforms: hold the land at both ends until the player is there
        for (BlockPos at : new BlockPos[]{e.blockPosition(), a, new BlockPos(g.centerX(), g.floorY(), g.centerZ())}) {
            ChunkPos hold = new ChunkPos(at);
            level.getChunk(hold.x, hold.z);
            level.getChunkSource().addRegionTicket(GUEST_TICKET, hold, 4, hold);
        }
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

    /**
     * This track with a train of kind {@code consistId} on it (null: its usual one), coaches at the same spot along
     * the platform. On a station on the line guests come in off it, so they face the carriage shed.
     */
    private static StationTemplate.Track guestTrack(Station s, StationTemplate.Track home, @Nullable String consistId) {
        TrainConsist own = home.consist(), c = consistId != null ? TrainConsist.get(consistId) : own;
        if (c == null) c = own;
        if (c == null) return home;
        boolean west = home.west && s.tpl.lineEnd == null;
        if (c == own && west == home.west) return home;
        double middle = home.west ? home.stop + coaches(own) : home.stop - coaches(own);
        int stop = (int) Math.round(west ? middle - coaches(c) : middle + coaches(c));
        int lo = s.tpl.clip[0] + 1, hi = s.tpl.clip[1] - 2;      // short of the black walls at both ends
        stop = west ? Math.max(lo, Math.min(stop, hi - c.length + 1)) : Math.min(hi, Math.max(stop, lo + c.length - 1));
        StationTemplate.Track t = new StationTemplate.Track(home.index, home.z, "guest", c.id, west, stop, home.doorsNorth, home.doorsSouth);
        t.merge = home.merge;
        return t;
    }

    /** Cells from the head to the middle of the seats. */
    private static double coaches(TrainConsist c) {
        int a = Integer.MAX_VALUE, b = Integer.MIN_VALUE;
        for (StationTemplate.Seat seat : c.seats) {
            a = Math.min(a, seat.x());
            b = Math.max(b, seat.x());
        }
        return a > b ? c.length / 2.0 : (a + b) / 2.0;
    }

    // ------------------------------------------------------------------ trains in off the line

    /**
     * Keeps a free platform, picked at random, for a train of kind {@code consistId} coming in along the line; null
     * while there is none (then an idle train is sent off to make room). Ask again until there is one, and tell
     * {@link #keepBerth} every tick that it is still wanted.
     */
    static @Nullable StationTemplate.Track berth(ServerLevel level, TrainStationLayout.LotGeom g, String consistId) {
        Station s = station(level, g);
        if (s == null || !level.isLoaded(new BlockPos(g.centerX(), g.floorY(), g.centerZ()))) return null;
        long now = level.getGameTime();
        s.lastPlayerSeen = now;
        s.lineKeptUntil = now + 100;
        if (!s.started) return null;
        List<TrackState> free = new ArrayList<>(), idle = new ArrayList<>();
        boolean leaving = false;
        for (TrackState ts : s.tracks) {
            if (!ts.home.stops()) continue;
            leaving |= ts.phase == OUT;
            if (ts.phase == EMPTY) free.add(ts);
            if (ts.phase == STOPPED && ts.departure == null && !playersAboard(s, ts)) idle.add(ts);
        }
        if (free.isEmpty()) {
            idle.removeIf(ts -> throatInUse(s, ts.tr));
            if (!leaving && !idle.isEmpty()) leave(s, idle.get(s.rng.nextInt(idle.size())), now, null);
            return null;
        }
        TrackState ts = byHand(s, null);
        if (ts == null) ts = free.get(s.rng.nextInt(free.size()));
        ts.tr = guestTrack(s, ts.home, consistId);
        ts.phase = KEPT;
        ts.keptUntil = now + 100;
        setPoints(s, ts.tr);
        return ts.tr;
    }

    /** Another platform a player has since set the points for, now kept instead of {@code kept}; null: no change. */
    static @Nullable StationTemplate.Track berthByHand(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate.Track kept,
                                                       String consistId) {
        Station s = station(level, g);
        TrackState to = s == null ? null : byHand(s, null);
        if (to == null) return null;
        giveUpBerth(level, g, kept);
        to.tr = guestTrack(s, to.home, consistId);
        to.phase = KEPT;
        to.keptUntil = level.getGameTime() + 100;
        setPoints(s, to.tr);
        return to.tr;
    }

    /** The points as the train for this platform needs them, now that it is nearly there. */
    static void holdPoints(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate.Track kept) {
        Station s = station(level, g);
        if (s != null && s.tpl.hasPoints()) setPoints(s, kept);
    }

    static void keepBerth(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate.Track track) {
        Station s = station(level, g);
        if (s == null) return;
        long now = level.getGameTime();
        s.lastPlayerSeen = now;
        s.lineKeptUntil = now + 100;
        for (TrackState ts : s.tracks) if (ts.tr == track && ts.phase == KEPT) ts.keptUntil = now + 100;
    }

    static void giveUpBerth(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate.Track track) {
        Station s = station(level, g);
        if (s != null) for (TrackState ts : s.tracks) if (ts.tr == track && ts.phase == KEPT) ts.keptUntil = 0;
    }

    /** No train of the station's own is on the line outside it. */
    static boolean lineClear(ServerLevel level, TrainStationLayout.LotGeom g) {
        Station s = station(level, g);
        if (s == null) return true;
        for (TrackState ts : s.tracks) {
            if (ts.phase == PASS || ts.phase == OUT && ts.tr.west || ts.phase == IN && !ts.tr.west) return false;
        }
        return true;
    }

    /** The train {@code t} has pulled up at the platform kept for it: it becomes blocks, its doors open. */
    static boolean stand(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate.Track track, LineTrainEntity t) {
        Station s = station(level, g);
        TrackState ts = null;
        if (s != null) for (TrackState k : s.tracks) if (k.tr == track && k.phase == KEPT) ts = k;
        TrainConsist c = track.consist();
        if (ts == null || c == null) return false;
        long now = level.getGameTime();
        s.lastPlayerSeen = now;
        ts.crew = t.crew();
        solidify(s, ts);
        java.util.Set<Integer> taken = new java.util.TreeSet<>(t.ticketSeats());
        List<ServerPlayer> arrived = new ArrayList<>();
        t.release();
        for (Entity p : new ArrayList<>(t.getPassengers())) {
            TrainRiders.Place at = t.riders().get(p);
            if (at != null && !at.standing()) taken.add(Math.floorMod(at.seat, c.seats.size()));
            p.stopRiding();
            if (p instanceof ServerPlayer sp) {
                setDown(s, ts, sp, at == null ? 0 : at.seat, at);
                arrived.add(sp);
            }
        }
        crewAboard(s, ts, taken);
        ts.phase = STOPPED;
        ts.guest = true;
        ts.stoppedAt = ts.lastAboard = now;
        level.playSound(null, anchor(s, track), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.7F, 1.4F);
        if (t.link != null) TrainService.arrived(level, t.link, arrived);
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
            ts.ownAgain();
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
