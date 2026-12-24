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
        /** This leg stops, or sets out, out in the open: the middle of a very long journey is left out there. */
        boolean cutEnd, cutStart;

        private Leg(Leg o) {
            path = o.path;
            start = o.start;
            end = o.end;
            startLine = o.startLine;
            endLine = o.endLine;
        }

        private Leg(LinePath path, @Nullable RailLine startLine, @Nullable RailLine endLine, int trainLength) {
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
            x[to] = LinePath.fine(i < n0 ? line.centreX(j) : up.centreX(j));
            z[to] = LinePath.fine(i < n0 ? line.centreZ(j) : up.centreZ(j));
            y[to] = i < n0 ? y0[j] : uy[j];
        }
        RailLine child = line.stationStart() ? line : null;
        return new Leg(new LinePath(x, z, y), m.reversed() ? up : child, m.reversed() ? child : up, trainLength);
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
