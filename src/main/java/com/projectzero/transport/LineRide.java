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

import java.util.List;

/**
 * Starts a ride on the real overland line between two towns (DESIGN-DOCUMENT §16f): behind the departure fade the
 * passengers are seated on a {@link LineTrainEntity} that has just come out of the origin town's portal, and it
 * runs through the generated land to the destination's portal, where the usual live arrival takes over.
 */
final class LineRide {
    private LineRide() {}

    /** Ticks after the fade starts before riders are moved (the screen is black by then). */
    static final int BOARD_DELAY = 28;

    /** False when the towns have no laid line between them (the caller uses the journey-dimension ride). */
    static boolean start(ServerLevel level, @Nullable TrainStationLayout.LotGeom originLot, String direction,
                         BlockPos originCentre, TrainSavedData.TrainLink link, List<TrainService.PendingPassenger> riders) {
        try {
            BlockPos dc = link.destTownCenter();
            // only a line already worked out (warmed while the riders waited): a cold search would stall the server
            RailNetwork.Match m = RailNetwork.lineBetween(level, originCentre.getX(), originCentre.getZ(), dc.getX(), dc.getZ(), false);
            if (m == null) return false;
            RailLine line = m.line();
            int n0 = line.length();
            int[] y0 = line.heights(level);
            // a line into the parent's line out goes on along that line's track to the parent's station
            RailLine up = line.joins;
            int extra = up != null ? line.joinIndex : 0;
            int n = n0 + extra;
            int[] y = new int[n], cx = new int[n], cz = new int[n];
            for (int i = 0; i < n0; i++) {
                cx[i] = line.centreX(i);
                cz[i] = line.centreZ(i);
                y[i] = y0[i];
            }
            if (up != null) {
                int[] uy = up.heights(level);
                for (int k = 0; k < extra; k++) {
                    int j = line.joinIndex - 1 - k;
                    cx[n0 + k] = up.centreX(j);
                    cz[n0 + k] = up.centreZ(j);
                    y[n0 + k] = uy[j];
                }
            }
            LinePath path = LinePath.of(cx, cz, y, m.reversed());
            TrainConsist c = consistFor(originLot, direction);
            if (c == null) return false;
            double startDist = c.length + RailLine.PORTAL_LEN + 2;
            double endDist = path.length() - RailLine.PORTAL_LEN + 4;
            // a station on the line: the station's own train runs LINE_RUN (160) blocks out along the real track
            // before the fade, so the ride picks up there, and an arrival hands over to the station's train there
            boolean fromStation = !m.reversed() ? line.stationStart() : up != null;
            boolean toStation = !m.reversed() ? up != null : line.stationStart();
            if (fromStation) startDist = Math.max(startDist, 150 + c.length);
            if (toStation) endDist = Math.min(endDist, path.length() - 150);
            if (endDist - startDist < 80) return false;

            LineTrainEntity e = new LineTrainEntity(ModEntities.LINE_TRAIN.get(), level);
            e.setConsist(c.id);
            e.path = path;
            e.link = link;
            e.riders.addAll(riders);
            e.setCrew(TrainService.crewOf(riders, level));
            e.endDist = endDist;
            e.setDist(startDist);
            e.boardAt = level.getGameTime() + BOARD_DELAY;
            Vec3 at = path.at(startDist);
            e.setPos(at.x, at.y + 1, at.z);
            // the train only ticks (and so asks for the ground ahead) in a ticking chunk: hold its first one and
            // load it now (it is at the edge of the town the riders are in), or the entity is dropped unseen
            BlockPos ap = BlockPos.containing(at);
            e.holdStart(level, startDist - 16, startDist + 48);
            level.getChunk(ap.getX() >> 4, ap.getZ() >> 4);
            if (!level.addFreshEntity(e)) return false;
            LineTrainEntity.track(e);
            if (LineTrainEntity.debug) LineTrainEntity.WATCH.add(e);
            for (TrainService.PendingPassenger r : riders) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(r.playerId());
                if (sp != null) {
                    ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(), "All aboard", TrainRules.FADE_TICKS));
                }
            }
            ProjectZero.LOGGER.info("Line ride to {}: {} blocks of line, {} riders, from {}", link.destTownName(),
                    (int) path.length(), riders.size(), BlockPos.containing(at).toShortString());
            return true;
        } catch (RuntimeException ex) {
            ProjectZero.LOGGER.error("Line ride setup failed, using the old ride", ex);
            return false;
        }
    }

    private static @Nullable TrainConsist consistFor(@Nullable TrainStationLayout.LotGeom lot, String direction) {
        StationTemplate tpl = lot != null ? StationTemplate.forGeom(lot) : null;
        if (tpl != null && tpl.live()) {
            StationTemplate.Track t = tpl.boardTrack(direction);
            if (t == null) t = tpl.boardTrack("up".equals(direction) ? "down" : "up");
            if (t != null && t.consist() != null) return t.consist();
        }
        return TrainConsist.get("steam_country");
    }
}
