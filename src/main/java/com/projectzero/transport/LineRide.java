package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.registry.ModEntities;
import com.projectzero.worldgen.rail.RailLine;
import com.projectzero.worldgen.rail.RailNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Works out what a train runs along between two towns (DESIGN-DOCUMENT §16f) and sets it going. Where a station
 * stands on its town's line the train leaves from the platform itself and pulls up at the other one; where the line
 * ends in a tunnel at the town's edge the change between the two happens in the dark.
 */
final class LineRide {
    private LineRide() {}

    /** Ticks after the fade starts before riders are moved (the screen is black by then). */
    static final int BOARD_DELAY = 28;
    /** How far out of a station the station's own trains are drawn along the line (StationTemplate clip). */
    private static final int STATION_OUT = 150;

    /** One line of the route, in travel order, and where along it the train's head begins and ends. */
    static final class Leg {
        LinePath path;
        double start, end;
        /** The town line whose station end this leg sets out from / runs into; null: a tunnel at the town's edge. */
        final @Nullable RailLine startLine, endLine;
        /** The town line it runs along, and which way. */
        final RailNetwork.Match on;
        /** This leg stops, or sets out, out in the open: the middle of a very long journey is left out there. */
        boolean cutEnd, cutStart;

        private Leg(Leg o) {
            path = o.path;
            start = o.start;
            end = o.end;
            startLine = o.startLine;
            endLine = o.endLine;
            on = o.on;
        }

        private Leg(RailNetwork.Match on, LinePath path, @Nullable RailLine startLine, @Nullable RailLine endLine, int trainLength) {
            this.on = on;
            this.path = path;
            this.startLine = startLine;
            this.endLine = endLine;
            start = trainLength + (startLine != null ? STATION_OUT : RailLine.PORTAL_LEN + 2);
            end = path.length() - (endLine != null ? STATION_OUT : RailLine.PORTAL_LEN - 4);
        }
    }

    private static Leg leg(ServerLevel level, RailNetwork.Match m, int trainLength) {
        RailLine line = m.line();
        int[] y0 = line.heights(level);
        // a line into the parent's line out goes on along that line's track to the parent's station
        RailLine up = line.joins;
        int n0 = line.length(), n = n0 + (up != null ? line.joinIndex : 0);
        int[] uy = up != null ? up.heights(level) : null;
        int[] x = new int[n], z = new int[n], y = new int[n];
        for (int i = 0; i < n; i++) {
            int to = m.reversed() ? n - 1 - i : i;
            int j = i < n0 ? i : line.joinIndex - 1 - (i - n0);
            x[to] = (int) Math.round(LinePath.FINE * (i < n0 ? line.middleX(j) : up.middleX(j)));
            z[to] = (int) Math.round(LinePath.FINE * (i < n0 ? line.middleZ(j) : up.middleZ(j)));
            y[to] = i < n0 ? y0[j] : uy[j];
        }
        RailLine child = line.stationStart() ? line : null;
        return new Leg(m, new LinePath(x, z, y), m.reversed() ? up : child, m.reversed() ? child : up, trainLength);
    }

    // ------------------------------------------------------------------ the points on the way

    /**
     * A set of points on the way, where another line runs into this one: the way this train goes over them, and
     * whether it comes to them from the side where it could go either way.
     */
    record Fork(RailLine child, BlockPos tip, int route, boolean facing) {}

    /** The points along {@code leg} within {@code reach} of the train's head. */
    static List<Fork> forks(ServerLevel level, Leg leg, double head, double reach) {
        List<Fork> out = new ArrayList<>();
        RailLine line = leg.on.line(), up = line.joins;
        Vec3 at = leg.path.at(head), far = leg.path.at(head + reach);
        java.util.Set<RailLine> near = new java.util.LinkedHashSet<>();
        for (Vec3 v : new Vec3[]{at, far}) near.addAll(RailNetwork.knownOrAsk(level, ((int) Math.floor(v.x)) >> 4, ((int) Math.floor(v.z)) >> 4));
        for (RailLine c : near) {
            if (c.joins == null) continue;
            boolean here = same(c.joins, line), own = same(c, line);
            if (!here && (up == null || !same(c.joins, up))) continue;
            if (!here && !own && c.joinIndex >= line.joinIndex) continue;     // beyond where this one leaves it
            int j = c.joinIndex, x = c.joins.centreX(j), z = c.joins.centreZ(j);
            if (Math.abs(x - at.x) > reach || Math.abs(z - at.z) > reach) continue;
            if (!c.joins.readyOrAsk(level)) continue;       // looked at again every tick, long before the train is there
            // lines run from their own town out; the branch parts from the parent's line in that direction
            out.add(new Fork(c, new BlockPos(x, c.joins.heights(level)[j], z), own ? 1 : 0,
                    here ? !leg.on.reversed() : leg.on.reversed()));
        }
        return out;
    }

    /** The first town's line is worked out twice, for its plan and for the network: the same line in two objects. */
    private static boolean same(RailLine a, RailLine b) {
        return a == b || a.length() == b.length() && a.centreX(0) == b.centreX(0) && a.centreZ(0) == b.centreZ(0)
                && a.centreX(a.length() - 1) == b.centreX(b.length() - 1) && a.centreZ(a.length() - 1) == b.centreZ(b.length() - 1);
    }

    /** Where the train goes instead when the points lie the other way: the leg from their tip on, and the town there. */
    record Detour(Leg leg, TrainSavedData.TrainLink link) {}

    /** Works out the other way at a set of points, off the server thread. */
    static java.util.concurrent.CompletableFuture<Detour> detour(ServerLevel level, Fork fork, Vec3 from, int trainLength) {
        RailLine to = fork.route() == 0 ? fork.child() : fork.child().joins;
        RailNetwork.Match m = new RailNetwork.Match(to, fork.route() == 0);
        RailNetwork.Town town = fork.route() == 0 ? to.from : to.to;
        List<TrainSavedData.StationRecord> known = new ArrayList<>(TrainSavedData.get(level).allStations());
        List<com.projectzero.worldgen.town.TownSavedData.TownRecord> towns = new ArrayList<>(com.projectzero.worldgen.town.TownSavedData.get(level).all());
        return java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            TrainSavedData.TrainLink link = TrainNetwork.linkToTown(level, town, BlockPos.containing(from), known, towns);
            return link == null ? null : new Detour(leg(level, m, trainLength), link);
        }, RailNetwork.planner());
    }

    /** The cell of a path that lies in the middle of this column, or -1. */
    static int cellAt(LinePath p, BlockPos at) {
        int x = LinePath.fine(at.getX()), z = LinePath.fine(at.getZ());
        for (int i = 0; i < p.size(); i++) if (p.fineX[i] == x && p.fineZ[i] == z) return i;
        return -1;
    }

    /**
     * {@code now} up to the tip of the points and the detour from there on; null when the two do not meet there. The
     * middle of a very long detour is left out like that of any journey.
     */
    static @Nullable List<Leg> over(Leg now, Detour d, BlockPos tip) {
        LinePath a = now.path, b = d.leg().path;
        int i = cellAt(a, tip), j = cellAt(b, tip);
        if (i < 0 || j < 0) return null;
        Leg out = new Leg(d.leg());
        out.path = a.withTail(i + 1, Arrays.copyOfRange(b.fineX, j + 1, b.size()), Arrays.copyOfRange(b.fineZ, j + 1, b.size()),
                Arrays.copyOfRange(b.railY, j + 1, b.size()));
        out.start = now.start;
        out.end = out.path.length() - (b.length() - d.leg().end);
        double tipAt = a.distOf(i);
        if (out.end - tipAt < END_RUN * 2.5) return List.of(out);
        Leg back = new Leg(d.leg());
        back.start = back.end - END_RUN;
        back.cutStart = true;
        out.end = tipAt + END_RUN;
        out.cutEnd = true;
        return List.of(out, back);
    }

    /**
     * Longest ride at either end of a journey, blocks (under four minutes at line speed). Towns that hang on
     * different capitals are joined only by way of both, tens of thousands of blocks round: such a journey runs this
     * far out, goes dark for a moment, and comes back this far from where it is going.
     */
    private static final double END_RUN = 4000;

    /** The legs of a ride, or null when there is no line on the way long enough for a train. */
    private static @Nullable List<Leg> legs(ServerLevel level, List<RailNetwork.Match> route, int trainLength) {
        List<Leg> all = new ArrayList<>();
        double total = 0;
        for (RailNetwork.Match m : route) {
            Leg l = leg(level, m, trainLength);
            if (l.end - l.start < 80) continue;      // two towns wall to wall: nothing to see between them
            all.add(l);
            total += l.end - l.start;
        }
        if (all.isEmpty()) return null;
        if (total < END_RUN * 2.5) return all;
        List<Leg> out = new ArrayList<>(), back = new ArrayList<>();
        double left = END_RUN;
        for (int i = 0; i < all.size() && left > 200; i++) {
            Leg l = new Leg(all.get(i));
            if (l.end - l.start > left) {
                l.end = l.start + left;
                l.cutEnd = true;
            }
            left -= l.end - l.start;
            out.add(l);
        }
        left = END_RUN;
        for (int i = all.size() - 1; i >= 0 && left > 200; i--) {
            Leg l = new Leg(all.get(i));
            if (l.end - l.start > left) {
                l.start = l.end - left;
                l.cutStart = true;
            }
            left -= l.end - l.start;
            back.add(0, l);
        }
        out.addAll(back);
        return out;
    }

    // ------------------------------------------------------------------ the track between platform and line

    /** Track cells from inside a station out to its line, up to the line's cell {@code lineIndex} (not included). */
    record Lead(int[] x, int[] z, int[] y, int lineIndex) {
        Lead turned() {
            int n = x.length;
            int[] rx = new int[n], rz = new int[n], ry = new int[n];
            for (int i = 0; i < n; i++) {
                rx[i] = x[n - 1 - i];
                rz[i] = z[n - 1 - i];
                ry[i] = y[n - 1 - i];
            }
            return new Lead(rx, rz, ry, lineIndex);
        }
    }

    /** Where the station's track runs onto {@code line}: {local x, line cell}; null when this lot is not on it. */
    static int @Nullable [] meet(TrainStationLayout.LotGeom g, @Nullable StationTemplate tpl, RailLine line) {
        if (tpl == null || tpl.lineEnd == null) return null;
        for (int x = 0; x >= -24; x--) {
            BlockPos w = g.toWorld(x, 0, tpl.lineEnd[1] + 2);
            for (int i = 0; i < Math.min(40, line.length()); i++) {
                if (line.centreX(i) == w.getX() && line.centreZ(i) == w.getZ()) return new int[]{x, i};
            }
        }
        return null;
    }

    /** The track of {@code tr} from local x {@code fromX} out to the line, bend included. */
    static @Nullable Lead lead(TrainStationLayout.LotGeom g, StationTemplate tpl, StationTemplate.Track tr, RailLine line, int fromX) {
        int[] meet = meet(g, tpl, line);
        if (meet == null || fromX <= meet[0]) return null;
        int n = fromX - meet[0];
        int[] x = new int[n], z = new int[n], y = new int[n];
        for (int k = 0; k < n; k++) {
            int lx = fromX - k;
            BlockPos a = g.toWorld(lx, 0, tr.z + 2), b = g.toWorld(lx, 0, tr.z + 3);
            double over = 0;
            if (tr.merge != null) {
                double t = Math.max(0, Math.min(1, (tr.merge[0] - lx) / (double) (tr.merge[0] - tr.merge[1])));
                over = tr.merge[2] * t * t * (3 - 2 * t);
            }
            int fine = (int) Math.round(over * LinePath.FINE);
            x[k] = LinePath.fine(a.getX()) + fine * (b.getX() - a.getX());
            z[k] = LinePath.fine(a.getZ()) + fine * (b.getZ() - a.getZ());
            y[k] = g.floorY() - 1;
        }
        return new Lead(x, z, y, meet[1]);
    }

    /**
     * Carries a path that runs into {@code line}'s station on to the platform of {@code tr}: the new path, how many
     * of the old cells it keeps, and the distance at which the train stands at its stop.
     */
    record Berthed(LinePath path, int keep, double stop) {}

    static @Nullable Berthed intoStation(LinePath path, RailLine line, TrainStationLayout.LotGeom g, StationTemplate tpl,
                                         StationTemplate.Track tr) {
        int past = 4;                               // a little track past the head, for its direction there
        Lead out = lead(g, tpl, tr, line, tr.stop + past);
        if (out == null) return null;
        Lead in = out.turned();
        int keep = path.size() - out.lineIndex();
        LinePath p = path.withTail(keep, in.x(), in.z(), in.y());
        return new Berthed(p, keep, p.distOf(p.size() - 1 - past) + 0.5);
    }

    // ------------------------------------------------------------------ setting out

    /**
     * Starts a ride behind the departure fade: the passengers are seated on a train that has just come out of the
     * origin town's tunnel. False when the line cannot be run (the caller sets them down at the destination).
     */
    static boolean start(ServerLevel level, @Nullable TrainConsist c, @Nullable List<RailNetwork.Match> route,
                         TrainSavedData.TrainLink link, List<TrainService.PendingPassenger> riders, boolean cordPulled) {
        if (c == null || route == null || route.isEmpty()) return false;
        try {
            List<Leg> legs = legs(level, route, c.length);
            if (legs == null) return false;
            LineTrainEntity e = train(level, c, legs, link, TrainService.crewOf(riders, level), legs.get(0).start);
            e.riders.addAll(riders);
            e.boardAt = level.getGameTime() + BOARD_DELAY;
            if (!launch(level, e)) return false;
            if (cordPulled) e.cordAt = level.getGameTime();
            for (TrainService.PendingPassenger r : riders) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
                if (sp != null) ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(), "All aboard", TrainRules.FADE_TICKS));
            }
            return true;
        } catch (RuntimeException ex) {
            ProjectZero.LOGGER.error("Line ride setup failed", ex);
            return false;
        }
    }

    /**
     * The train that stands at a platform, about to pull out along the line it stands on. Null when this station's
     * track does not run onto the route's line (then it leaves through its tunnel, see {@link #start}).
     */
    static @Nullable LineTrainEntity fromPlatform(ServerLevel level, TrainStationLayout.LotGeom g, StationTemplate.Track tr, long crew,
                                                  @Nullable List<RailNetwork.Match> route, TrainSavedData.TrainLink link) {
        TrainConsist c = tr.consist();
        StationTemplate tpl = StationTemplate.forGeom(g);
        if (c == null || tpl == null || !tr.west || route == null || route.isEmpty()) return null;
        try {
            List<Leg> legs = legs(level, route, c.length);
            if (legs == null || legs.get(0).startLine == null) return null;
            Leg first = legs.get(0);
            int behind = 4;
            int tail = tr.stop + c.length - 1 + behind;
            Lead out = lead(g, tpl, tr, first.startLine, tail);
            if (out == null) return null;
            LinePath p = first.path;
            int drop = out.lineIndex(), n = p.size() - drop;
            int[] x = new int[n], z = new int[n], y = new int[n];
            System.arraycopy(p.fineX, drop, x, 0, n);
            System.arraycopy(p.fineZ, drop, z, 0, n);
            System.arraycopy(p.railY, drop, y, 0, n);
            double before = p.length();
            first.path = new LinePath(out.x(), out.z(), out.y()).withTail(out.x().length, x, z, y);
            first.end += first.path.length() - before;
            first.start = first.path.distOf(tail - tr.stop) + 0.5;
            LineTrainEntity e = train(level, c, legs, link, crew, first.start);
            e.fromPlatform = true;
            return launch(level, e) ? e : null;
        } catch (RuntimeException ex) {
            ProjectZero.LOGGER.error("Line ride setup failed", ex);
            return null;
        }
    }

    /** The way of a train that was rung for at a halt, on to the town at that end of the line. */
    record Called(List<Leg> legs, TrainSavedData.TrainLink link) {}

    static @Nullable Called toHalt(ServerLevel level, com.projectzero.worldgen.rail.RailHalt halt, boolean onward,
                                   TrainSavedData.TrainLink link, int trainLength) {
        Leg l = leg(level, new RailNetwork.Match(halt.line(), !onward), trainLength);
        for (HaltService.Stop s : HaltService.along(level, l, trainLength)) {
            if (!s.halt().key().equals(halt.key())) continue;
            if (l.end - s.head() < END_RUN * 2.5) return new Called(List.of(l), link);
            Leg back = new Leg(l);
            back.start = back.end - END_RUN;
            back.cutStart = true;
            l.end = s.head() + END_RUN;
            l.cutEnd = true;
            return new Called(List.of(l, back), link);
        }
        return null;
    }

    /** Sends an empty train to a halt, from {@code out} blocks down the line. */
    static boolean send(ServerLevel level, TrainConsist c, Called run, com.projectzero.worldgen.rail.RailHalt halt, double out) {
        Leg l = run.legs().get(0);
        for (HaltService.Stop s : HaltService.along(level, l, c.length)) {
            if (!s.halt().key().equals(halt.key())) continue;
            l.start = Math.max(l.start, s.head() - out);
            LineTrainEntity e = train(level, c, run.legs(), run.link(), level.getRandom().nextLong(), l.start);
            e.callAt(halt.key());
            return launch(level, e);
        }
        return false;
    }

    private static LineTrainEntity train(ServerLevel level, TrainConsist c, List<Leg> legs, TrainSavedData.TrainLink link,
                                         long crew, double head) {
        LineTrainEntity e = new LineTrainEntity(ModEntities.LINE_TRAIN.get(), level);
        e.setConsist(c.id);
        e.setCrew(crew);
        e.link = link;
        e.legs = legs;
        e.setHead(head);
        return e;
    }

    private static boolean launch(ServerLevel level, LineTrainEntity e) {
        LineRide.Leg first = e.legs.get(0);
        Vec3 at = first.path.at(first.start);
        e.setPos(at.x, at.y + 1, at.z);
        // the train only ticks (and so asks for the ground ahead) in a ticking chunk: hold its first ones and load
        // the one it is in now (at the edge of the town the riders are in), or the entity is dropped unseen
        e.holdStart(level);
        level.getChunk(BlockPos.containing(at));
        if (!level.addFreshEntity(e)) return false;
        LineTrainEntity.track(e);
        if (LineTrainEntity.debug) LineTrainEntity.WATCH.add(e);
        double total = 0;
        for (Leg l : e.legs) total += l.end - l.start;
        ProjectZero.LOGGER.info("Line ride to {}: {} blocks over {} line(s), from {}{}", e.link.destTownName(), (int) total,
                e.legs.size(), BlockPos.containing(at).toShortString(), e.fromPlatform ? " (platform)" : "");
        return true;
    }

    /** The train that leaves a station in this direction. */
    static @Nullable TrainConsist consistFor(@Nullable TrainStationLayout.LotGeom lot, String direction) {
        StationTemplate tpl = lot != null ? StationTemplate.forGeom(lot) : null;
        StationTemplate.Track t = tpl != null && tpl.live() ? tpl.trackFor(direction) : null;
        return t != null && t.consist() != null ? t.consist() : TrainConsist.get("steam_country");
    }
}
