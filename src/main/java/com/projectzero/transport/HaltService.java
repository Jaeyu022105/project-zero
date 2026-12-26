package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.worldgen.rail.RailHalt;
import com.projectzero.worldgen.rail.RailLine;
import com.projectzero.worldgen.rail.RailNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The stopovers between towns ({@link RailHalt}, DESIGN-DOCUMENT §16f): which of them a train calls at, and the bell
 * that calls one for whoever stands there.
 */
final class HaltService {
    private HaltService() {}

    /** A halt on a train's way: how far along its path the head is when the train stands at the platform. */
    record Stop(RailHalt halt, double head, BlockPos middle) {}

    /** A train rung for comes in from this far off. */
    private static final double COMES_FROM = 420;
    /** Ticks before the same bell calls another train. */
    private static final long AGAIN = 20 * 90;

    private static final Map<String, Long> CALLED = new HashMap<>();
    private static final Map<UUID, Long> TOLD = new HashMap<>();

    static void clear() {
        CALLED.clear();
        ASKED.clear();
        TOLD.clear();
    }

    /** The halts along {@code leg}, in travel order. */
    static List<Stop> along(ServerLevel level, LineRide.Leg leg, int trainLength) {
        List<Stop> out = new ArrayList<>();
        RailLine line = leg.on.line();
        List<RailHalt> all = new ArrayList<>(line.halts(level));
        if (line.joins != null) for (RailHalt h : line.joins.halts(level)) if (h.cell() < line.joinIndex) all.add(h);
        for (RailHalt h : all) {
            BlockPos m = h.at(0, 0, h.y());
            int cell = LineRide.cellAt(leg.path, m);
            if (cell >= 0) out.add(new Stop(h, leg.path.distOf(cell) + trainLength / 2.0, m));
        }
        out.sort(java.util.Comparator.comparingDouble(Stop::head));
        return out;
    }

    /** Whether {@code sp} may ride from a halt to the end of the line, and has paid for it; tells them why not. */
    static boolean admit(ServerPlayer sp, RailHalt halt, TrainSavedData.TrainLink link) {
        if (sp.isCreative()) return true;
        long now = sp.level().getGameTime();
        String why = null;
        Object[] with = {};
        int from = link.destTier() > halt.line().from.tier() ? halt.line().from.tier() : halt.line().to.tier();
        var rank = AssociationService.rank(sp);
        if (!AssociationService.registered(sp) || !AssociationService.hasLicense(sp)) {
            why = "dialogue.projectzero.train.need_license";
        } else if (rank.ordinal() < TrainRules.requiredRank(from, link.destTier()).ordinal()) {
            why = "dialogue.projectzero.train.rank_too_low";
            with = new Object[]{TrainRules.requiredRank(from, link.destTier()).name(), rank.name()};
        } else {
            BlockPos m = halt.at(0, 0, halt.y());
            long fare = TrainRules.fare(from, link.destTier(),
                    Math.hypot(link.destLot().centerX() - m.getX(), link.destLot().centerZ() - m.getZ()), rank);
            if (com.projectzero.economy.WalletService.charge(sp, fare)) {
                tell(sp, "fare_paid", fare, link.destTownName());
                return true;
            }
            why = "dialogue.projectzero.train.not_enough_marks";
            with = new Object[]{fare};
        }
        if (now - TOLD.getOrDefault(sp.getUUID(), -1000L) > 60) {
            TOLD.put(sp.getUUID(), now);
            com.projectzero.ui.SystemNotices.system(sp, com.projectzero.ui.NoticeType.WARNING, Component.translatable(why, with));
        }
        return false;
    }

    static void tell(ServerPlayer sp, String key, Object... with) {
        com.projectzero.ui.SystemNotices.system(sp, com.projectzero.ui.NoticeType.QUEST,
                Component.translatable("notice.projectzero.halt." + key, with));
    }

    /** Bells rung whose line is still being looked up: that takes a while the first time after a world is opened. */
    private static final java.util.Set<BlockPos> ASKED = new java.util.HashSet<>();

    /** A bell was rung: if it is a halt's, a train is on its way. The bell itself still rings. */
    static void onBell(ServerPlayer sp, BlockPos pos) {
        ServerLevel level = sp.serverLevel();
        if (!RailHalt.bellPost(level.getBlockState(pos.below())) || ASKED.contains(pos)) return;
        if (ring(sp, level, pos, RailHalt.near(level, pos, 48))) return;
        BlockPos at = pos.immutable();
        ASKED.add(at);
        tell(sp, "ringing");
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            for (RailLine l : RailNetwork.linesNear(level, new net.minecraft.world.level.ChunkPos(at))) l.halts(level);
        }, RailNetwork.planner()).whenComplete((done, ex) -> level.getServer().execute(() -> {
            ASKED.remove(at);
            if (ex != null) ProjectZero.LOGGER.warn("Bell at {}: its line could not be looked up", at, ex);
            if (!ring(sp, level, at, RailHalt.near(level, at, 48)) && !sp.isRemoved()) tell(sp, "no_train");
        }));
    }

    private static boolean ring(ServerPlayer sp, ServerLevel level, BlockPos pos, List<RailHalt> halts) {
        for (RailHalt h : halts) {
            boolean onward = h.bell(true).equals(pos);
            if (!onward && !h.bell(false).equals(pos)) continue;
            call(sp, level, h, onward);
            return true;
        }
        return false;
    }

    private static void call(ServerPlayer sp, ServerLevel level, RailHalt h, boolean onward) {
        String key = level.dimension().location() + h.key() + onward;
        long now = level.getGameTime();
        Long last = CALLED.get(key);
        if (last != null && now - last < AGAIN && now >= last) {
            tell(sp, "coming_already");
            return;
        }
        CALLED.put(key, now);
        RailNetwork.Town town = onward ? h.line().to : h.line().from;
        TrainConsist c = TrainConsist.get(h.line().from.tier() == 1 ? "steam_country" : "steam_express");
        if (c == null) return;
        BlockPos from = sp.blockPosition();
        List<TrainSavedData.StationRecord> known = new ArrayList<>(TrainSavedData.get(level).allStations());
        List<com.projectzero.worldgen.town.TownSavedData.TownRecord> towns = new ArrayList<>(com.projectzero.worldgen.town.TownSavedData.get(level).all());
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            TrainSavedData.TrainLink link = TrainNetwork.linkToTown(level, town, from, known, towns);
            return link == null ? null : LineRide.toHalt(level, h, onward, link, c.length);
        }, RailNetwork.planner()).whenComplete((run, ex) -> level.getServer().execute(() -> {
            if (ex != null) ProjectZero.LOGGER.warn("Halt {}: no train could be sent", h.name(), ex);
            if (run == null || !LineRide.send(level, c, run, h, COMES_FROM)) {
                CALLED.remove(key);
                if (!sp.isRemoved()) tell(sp, "no_train");
                return;
            }
            if (!sp.isRemoved()) tell(sp, "coming", run.link().destTownName());
        }));
    }

    /** Where a train at a halt lets people out: nothing in the way, and something to stand on. */
    static @Nullable BlockPos footing(ServerLevel level, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y + 0.2, z);
        boolean free = level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty();
        return free && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP) ? p : null;
    }
}
