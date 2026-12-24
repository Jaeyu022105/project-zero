package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.economy.WalletService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTrainTicketPacket;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative train ticketing, license rank validation, guarded platform gates,
 * carriage seating, scheduled/all-aboard departures, and fade-skip arrivals (DESIGN-DOCUMENT.md §16f).
 *
 * <p>TODO(claude-text): polish all Ticket Master, Station Guard, and [System] boarding/arrival messages.
 */
public final class TrainService {
    private TrainService() {}

    /** Short-lived non-persistent chunk ticket so destination station chunks load before teleport. */
    private static final TicketType<ChunkPos> TRAIN_ARRIVAL_TICKET =
            TicketType.create("pz_train_arrival", Comparator.comparingLong(ChunkPos::toLong));
    /**
     * Warms the destination while ticket holders are still at the platform. Generating a town is heavy: done at
     * departure it froze the server for most of a minute in the owner's playtest (2026-12-19) while the client
     * kept the train rolling on its own clock, so the rider sailed through the tunnel and out into the hillside
     * before the ride could take over. Times out by itself (one minute after the last refresh).
     */
    private static final TicketType<ChunkPos> TRAIN_WARM_TICKET =
            TicketType.create("pz_train_warm", Comparator.comparingLong(ChunkPos::toLong), 20 * 60);

    private record DepartureKey(String originTownId, String direction) {}

    private static final class ActiveDeparture {
        final String originTownId;
        final String direction;
        final TrainSavedData.TrainLink link;
        long scheduledDayTime;
        long forcedDepartGameTime = -1L;
        int nextSeat = 1;
        int lastCountdownSecond = -1;

        ActiveDeparture(String originTownId, String direction, TrainSavedData.TrainLink link, long scheduledDayTime) {
            this.originTownId = originTownId;
            this.direction = direction;
            this.link = link;
            this.scheduledDayTime = scheduledDayTime;
        }
    }

    private record OpenGate(BlockPos doorBottomPos, TrainStationLayout.LotGeom geom, long closeAtGameTime) {}

    /** Players who just arrived by train may walk off the platform without a ticket (game time they lose that). */
    private static final Map<UUID, Long> ARRIVAL_GRACE = new HashMap<>();
    /** Next game time the station guard may speak to a player again. */
    private static final Map<UUID, Long> GUARD_COOLDOWN = new HashMap<>();
    private static final long ARRIVAL_GRACE_TICKS = 20L * 180L;
    private static final long GUARD_COOLDOWN_TICKS = 20L * 6L;

    /** {@code crew}: seed of the people aboard the train they ride ({@link TrainCrew}), so it is the same all the way. */
    record PendingPassenger(UUID playerId, int seatNumber, long crew) {}

    static long crewOf(List<PendingPassenger> riders, ServerLevel level) {
        long seed = riders.isEmpty() ? 0 : riders.get(0).crew();
        return seed != 0 ? seed : StationTraffic.newCrew(level.getRandom());
    }

    private static final class PendingArrival {
        final ServerLevel level;
        final TrainSavedData.TrainLink dest;
        final ChunkPos destChunk;
        final List<PendingPassenger> passengers;
        final long arriveAtGameTime;

        PendingArrival(ServerLevel level, TrainSavedData.TrainLink dest, ChunkPos destChunk,
                       List<PendingPassenger> passengers, long arriveAtGameTime) {
            this.level = level;
            this.dest = dest;
            this.destChunk = destChunk;
            this.passengers = passengers;
            this.arriveAtGameTime = arriveAtGameTime;
        }
    }

    private static final Map<DepartureKey, ActiveDeparture> ACTIVE_DEPARTURES = new HashMap<>();
    private static final List<OpenGate> OPEN_GATES = new ArrayList<>();
    private static final List<PendingArrival> PENDING_ARRIVALS = new ArrayList<>();

    public static void clearServerCaches() {
        ACTIVE_DEPARTURES.clear();
        OPEN_GATES.clear();
        PENDING_ARRIVALS.clear();
        TrainRide.clear();
        StationTraffic.clear();
        ARRIVAL_GRACE.clear();
        GUARD_COOLDOWN.clear();
        GuardCatchScene.clear();
    }

    // ------------------------------------------------------------------ NPC interactions

    /** Called when a player right-clicks a Ticket Master NPC. */
    public static void onInteractTicketMaster(ServerPlayer player, TownsfolkEntity npc) {
        ServerLevel level = player.serverLevel();
        if (!TrainRules.isStationOpen(level.getDayTime())) {
            // TODO(claude-text): polish night-closed Ticket Master line.
            player.sendSystemMessage(Component.literal("[" + npc.folkName() + " — Ticket Master] ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("dialogue.projectzero.train.closed_night")
                            .withStyle(ChatFormatting.GRAY)));
            return;
        }
        TrainSavedData.StationRecord station = TrainNetwork.findNearestStation(
                level, npc.blockPosition(), TrainRules.STATION_INTERACT_RADIUS * 2.0);
        if (station == null || !station.hasStation() || station.lot() == null) {
            // TODO(claude-text): polish no-station line.
            ModNetwork.sendToPlayer(player, new OpenTrainTicketPacket(
                    "", station != null ? station.townName() : "Outpost",
                    station != null ? station.tier() : 1,
                    false, WalletService.balance(player),
                    AssociationService.registered(player),
                    AssociationService.hasLicense(player),
                    AssociationService.rank(player).name(),
                    TrainRules.formatGameClock(TrainRules.nextScheduledDepartureDayTime(level.getDayTime())),
                    List.of()
            ));
            return;
        }

        station = TrainNetwork.ensureResolved(level, station);
        openTicketWindow(player, level, station);
    }

    /** Called when a player right-clicks a Station Guard NPC. */
    public static void onInteractStationGuard(ServerPlayer player, TownsfolkEntity npc) {
        ServerLevel level = player.serverLevel();
        TrainSavedData.StationRecord station = TrainNetwork.findNearestStation(
                level, npc.blockPosition(), TrainRules.STATION_INTERACT_RADIUS * 2.0);
        if (station == null || !station.hasStation() || station.lot() == null) {
            player.sendSystemMessage(Component.literal("[" + npc.folkName() + " — Station Guard] ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("dialogue.projectzero.train.guard_no_line")
                            .withStyle(ChatFormatting.GRAY)));
            return;
        }
        tryPassGate(player, level, station, npc.folkName());
    }

    /** Called when a player right-clicks the station's iron platform gate directly. */
    public static boolean onInteractGateBlock(ServerPlayer player, BlockPos clickedPos) {
        ServerLevel level = player.serverLevel();
        for (TrainSavedData.StationRecord s : TrainSavedData.get(level).allStations()) {
            if (!s.hasStation() || s.lot() == null) continue;
            if (isGateCell(s.lot(), clickedPos)) {
                if (onPlatformSide(s.lot(), player.blockPosition())) {
                    letOut(player, level, s);
                } else {
                    tryPassGate(player, level, s, guardName(level, s));
                }
                return true;
            }
        }
        return false;
    }

    private static void tryPassGate(ServerPlayer player, ServerLevel level,
                                    TrainSavedData.StationRecord station, String guardName) {
        if (!TrainRules.isStationOpen(level.getDayTime())) {
            player.sendSystemMessage(Component.literal("[" + guardName + "] ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("dialogue.projectzero.train.closed_night")
                            .withStyle(ChatFormatting.GRAY)));
            return;
        }
        FoundTicket found = findValidTicketForStation(player, station.townId());
        if (found == null) {
            // TODO(claude-text): polish guard refusal line.
            player.sendSystemMessage(Component.literal("[" + guardName + "] ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("dialogue.projectzero.train.guard_no_ticket")
                            .withStyle(ChatFormatting.RED)));
            level.playSound(null, TrainStationLayout.gatePos(station.lot()),
                    SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 0.85F);
            return;
        }
        openGateFor(level, station);
        player.sendSystemMessage(Component.literal("[" + guardName + "] ")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("dialogue.projectzero.train.guard_pass",
                        found.data().destName(), found.data().seatNumber())
                        .withStyle(ChatFormatting.GREEN)));
    }

    private static void openGateFor(ServerLevel level, TrainSavedData.StationRecord station) {
        BlockPos gateBottom = TrainStationLayout.gatePos(station.lot());
        setGateOpen(level, station.lot(), true);
        OPEN_GATES.removeIf(g -> g.doorBottomPos().equals(gateBottom));
        OPEN_GATES.add(new OpenGate(gateBottom, station.lot(), level.getGameTime() + TrainRules.GATE_OPEN_TICKS));
    }

    private static boolean gateIsOpen(TrainSavedData.StationRecord station) {
        BlockPos gateBottom = TrainStationLayout.gatePos(station.lot());
        for (OpenGate g : OPEN_GATES) {
            if (g.doorBottomPos().equals(gateBottom)) return true;
        }
        return false;
    }

    /** Opens or closes the platform gate: the template's own gate cells (door, flaps), or the legacy iron door. */
    private static void setGateOpen(ServerLevel level, TrainStationLayout.LotGeom geom, boolean open) {
        StationTemplate t = StationTemplate.forGeom(geom);
        if (t != null) {
            boolean door = false;
            for (StationTemplate.GateCell c : t.gate) {
                BlockPos p = geom.toWorld(c.x(), c.y(), c.z());
                if (!level.isLoaded(p)) continue;
                BlockState want = t.gateState(c, open, geom.facing());
                door |= want.getBlock() instanceof DoorBlock;
                level.setBlock(p, want, net.minecraft.world.level.block.Block.UPDATE_ALL);
            }
            BlockPos at = TrainStationLayout.gatePos(geom);
            if (door) {
                level.playSound(null, at, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                        SoundSource.BLOCKS, 0.8F, 1.0F);
            } else {
                level.playSound(null, at, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS,
                        0.6F, open ? 1.6F : 1.2F);
            }
            return;
        }
        BlockPos bottomPos = TrainStationLayout.gatePos(geom);
        BlockState st = level.getBlockState(bottomPos);
        if (st.getBlock() instanceof DoorBlock door) {
            door.setOpen(null, level, st, bottomPos, open);
        }
    }

    private static boolean isGateCell(TrainStationLayout.LotGeom geom, BlockPos pos) {
        StationTemplate t = StationTemplate.forGeom(geom);
        if (t != null) {
            for (StationTemplate.GateCell c : t.gate) {
                if (geom.toWorld(c.x(), c.y(), c.z()).equals(pos)) return true;
            }
            return false;
        }
        BlockPos gateBottom = TrainStationLayout.gatePos(geom);
        return pos.equals(gateBottom) || pos.equals(gateBottom.above());
    }

    private static boolean onPlatformSide(TrainStationLayout.LotGeom geom, BlockPos feet) {
        return feet.distSqr(TrainStationLayout.gatePlatformSide(geom)) < feet.distSqr(TrainStationLayout.gateTownSide(geom));
    }

    /** Leaving the platform needs no ticket: the guard waves arriving passengers through. */
    private static void letOut(ServerPlayer player, ServerLevel level, TrainSavedData.StationRecord station) {
        if (!gateIsOpen(station)) {
            openGateFor(level, station);
        }
        if (guardMaySpeak(player, level)) {
            guardSay(player, level, station, Component.translatable(modern(station)
                    ? "dialogue.projectzero.train.guard_exit_modern" : "dialogue.projectzero.train.guard_exit",
                    station.townName()).withStyle(ChatFormatting.GRAY));
        }
    }

    private static boolean modern(TrainSavedData.StationRecord station) {
        StationTemplate t = station.lot() != null ? StationTemplate.forGeom(station.lot()) : null;
        return t != null && StationTemplate.STATION_MODERN.equals(t.id);
    }

    private static boolean guardMaySpeak(ServerPlayer player, ServerLevel level) {
        long now = level.getGameTime();
        Long next = GUARD_COOLDOWN.get(player.getUUID());
        if (next != null && now < next) return false;
        GUARD_COOLDOWN.put(player.getUUID(), now + GUARD_COOLDOWN_TICKS);
        return true;
    }

    private static @Nullable TownsfolkEntity findGuard(ServerLevel level, TrainSavedData.StationRecord station) {
        BlockPos post = TrainStationLayout.stationGuardPos(station.lot());
        List<TownsfolkEntity> found = level.getEntitiesOfClass(TownsfolkEntity.class,
                new net.minecraft.world.phys.AABB(post).inflate(10.0),
                e -> e.job() == com.projectzero.worldgen.town.TownJob.STATION_GUARD);
        return found.isEmpty() ? null : found.get(0);
    }

    private static String guardName(ServerLevel level, TrainSavedData.StationRecord station) {
        TownsfolkEntity g = station.lot() != null ? findGuard(level, station) : null;
        return g != null ? g.folkName() : "Station Guard";
    }

    /** The station guard turns to the player and says one line in chat. */
    private static void guardSay(ServerPlayer player, ServerLevel level, TrainSavedData.StationRecord station,
                                 Component line) {
        TownsfolkEntity g = findGuard(level, station);
        if (g != null) {
            g.getLookControl().setLookAt(player, 30.0F, 30.0F);
        }
        String name = g != null ? g.folkName() : "Station Guard";
        player.sendSystemMessage(Component.literal("[" + name + " — Station Guard] ")
                .withStyle(ChatFormatting.AQUA).append(line));
    }

    /**
     * The guard watches the gate (§16f, owner 2026-12-14): walk up to it and they ask for your ticket for this
     * town, or open it when you have one; slip onto the platform without one and they walk you back out.
     * Runs twice a second for players near a station.
     */
    private static void watchGates(ServerLevel level) {
        if (level.players().isEmpty()) return;
        long now = level.getGameTime();
        ARRIVAL_GRACE.values().removeIf(t -> t < now);
        boolean open = TrainRules.isStationOpen(level.getDayTime());
        for (TrainSavedData.StationRecord s : TrainSavedData.get(level).allStations()) {
            if (!s.hasStation() || s.lot() == null) continue;
            TrainStationLayout.LotGeom g = s.lot();
            BlockPos center = new BlockPos(g.centerX(), g.floorY(), g.centerZ());
            BlockPos town = TrainStationLayout.gateTownSide(g);
            BlockPos platform = TrainStationLayout.gatePlatformSide(g);
            StationTemplate t = StationTemplate.forGeom(g);
            for (ServerPlayer sp : level.players()) {
                if (GuardCatchScene.inScene(sp)) continue;
                if (sp.isSpectator() || sp.distanceToSqr(center.getX(), center.getY(), center.getZ()) > 72 * 72) continue;
                BlockPos feet = sp.blockPosition();
                if (sp.getVehicle() instanceof TrainSeatEntity || sp.getVehicle() instanceof TrainEntity) continue;
                if (!level.isLoaded(town)) continue;
                boolean byGateTown = feet.distSqr(town) <= 5 && Math.abs(feet.getY() - town.getY()) <= 1;
                boolean byGatePlatform = feet.distSqr(platform) <= 6 && Math.abs(feet.getY() - platform.getY()) <= 1;
                if (byGatePlatform && !gateIsOpen(s) && guardMaySpeakPeek(sp, level)) {
                    letOut(sp, level, s);
                    continue;
                }
                if (byGateTown && !gateIsOpen(s)) {
                    if (!guardMaySpeak(sp, level)) continue;
                    if (!open) {
                        guardSay(sp, level, s, Component.translatable("dialogue.projectzero.train.closed_night")
                                .withStyle(ChatFormatting.GRAY));
                    } else if (findValidTicketForStation(sp, s.townId()) != null) {
                        GUARD_COOLDOWN.remove(sp.getUUID());
                        tryPassGate(sp, level, s, guardName(level, s));
                        GUARD_COOLDOWN.put(sp.getUUID(), now + GUARD_COOLDOWN_TICKS);
                    } else {
                        guardSay(sp, level, s, Component.translatable(modern(s)
                                        ? "dialogue.projectzero.train.guard_ask_ticket_modern"
                                        : "dialogue.projectzero.train.guard_ask_ticket", s.townName())
                                .withStyle(ChatFormatting.YELLOW));
                    }
                    continue;
                }
                // Sneaked past (jumped the fare gate, climbed in from the track): walk them back out.
                if (t != null && !sp.isCreative() && t.inPlatformZone(g, feet)
                        && !ARRIVAL_GRACE.containsKey(sp.getUUID())
                        && (!open || findValidTicketForStation(sp, s.townId()) == null)) {
                    // The guard catches them: a short talk, then back to the ticket side facing away (owner 2026-12-19).
                    GuardCatchScene.start(sp, level, s, findGuard(level, s), modern(s));
                    GUARD_COOLDOWN.put(sp.getUUID(), now + GUARD_COOLDOWN_TICKS);
                }
            }
        }
    }

    private static boolean guardMaySpeakPeek(ServerPlayer player, ServerLevel level) {
        Long next = GUARD_COOLDOWN.get(player.getUUID());
        return next == null || level.getGameTime() >= next;
    }

    /** Called when a player right-clicks a block; a station ticket machine opens the ticket window. */
    public static boolean onInteractTicketMachine(ServerPlayer player, BlockPos clickedPos) {
        ServerLevel level = player.serverLevel();
        for (TrainSavedData.StationRecord s : TrainSavedData.get(level).allStations()) {
            if (!s.hasStation() || s.lot() == null) continue;
            StationTemplate t = StationTemplate.forGeom(s.lot());
            if (t == null || t.machines.isEmpty()) continue;
            if (clickedPos.distSqr(new BlockPos(s.lot().centerX(), s.lot().floorY(), s.lot().centerZ())) > 40 * 40) continue;
            for (int[] m : t.machines) {
                if (!t.world(s.lot(), m).equals(clickedPos)) continue;
                if (!TrainRules.isStationOpen(level.getDayTime())) {
                    SystemNotices.system(player, NoticeType.WARNING,
                            Component.translatable("dialogue.projectzero.train.closed_night"));
                    return true;
                }
                level.playSound(null, clickedPos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5F, 1.8F);
                openTicketWindow(player, level, TrainNetwork.ensureResolved(level, s));
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Ticket window & purchase

    private static void openTicketWindow(ServerPlayer player, ServerLevel level, TrainSavedData.StationRecord station) {
        boolean registered = AssociationService.registered(player);
        boolean hasLicense = AssociationService.hasLicense(player);
        HunterRank rank = AssociationService.rank(player);
        long nextDep = TrainRules.nextScheduledDepartureDayTime(level.getDayTime());
        String nextDepStr = TrainRules.formatGameClock(nextDep);

        List<OpenTrainTicketPacket.DepartureOption> options = new ArrayList<>();
        if (station.upLink() != null) {
            options.add(buildOption(station, "up", station.upLink(), registered, hasLicense, rank, nextDepStr));
        }
        if (station.downLink() != null) {
            options.add(buildOption(station, "down", station.downLink(), registered, hasLicense, rank, nextDepStr));
        }

        ModNetwork.sendToPlayer(player, new OpenTrainTicketPacket(
                station.townId(),
                station.townName(),
                station.tier(),
                true,
                WalletService.balance(player),
                registered,
                hasLicense,
                rank.name(),
                nextDepStr,
                options
        ));
    }

    private static OpenTrainTicketPacket.DepartureOption buildOption(
            TrainSavedData.StationRecord station, String dir, TrainSavedData.TrainLink link,
            boolean registered, boolean hasLicense, HunterRank rank, String nextDepStr) {
        HunterRank req = TrainRules.requiredRank(station.tier(), link.destTier());
        long fare = TrainRules.fare(station.tier(), link.destTier(), link.distanceBlocks(), registered ? rank : null);
        String blockReason = "";
        if (!registered || !hasLicense) {
            blockReason = "Requires registered Hunter License";
        } else if (rank.ordinal() < req.ordinal()) {
            blockReason = "Requires Rank " + req.name() + " License (current: " + rank.name() + ")";
        }
        return new OpenTrainTicketPacket.DepartureOption(
                dir,
                link.destTownName(),
                link.destTier(),
                link.distanceBlocks(),
                fare,
                req.name(),
                nextDepStr,
                TrainRules.formatRideTime(link.distanceBlocks()),
                blockReason
        );
    }

    /** Server-validated ticket purchase handler (called from BuyTrainTicketPacket). */
    public static void buyTicket(ServerPlayer player, String stationTownId, String direction) {
        ServerLevel level = player.serverLevel();
        if (!TrainRules.isStationOpen(level.getDayTime())) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("dialogue.projectzero.train.closed_night"));
            return;
        }
        TrainSavedData.StationRecord station = TrainSavedData.get(level).byTownId(stationTownId);
        if (station == null || !station.hasStation() || station.lot() == null) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("dialogue.projectzero.train.no_station"));
            return;
        }
        BlockPos stationPos = new BlockPos(station.lot().centerX(), station.lot().floorY(), station.lot().centerZ());
        if (player.blockPosition().distSqr(stationPos) > (TrainRules.STATION_INTERACT_RADIUS + 16) * (TrainRules.STATION_INTERACT_RADIUS + 16)) {
            return;
        }
        station = TrainNetwork.ensureResolved(level, station);
        TrainSavedData.TrainLink link = "up".equals(direction) ? station.upLink()
                : ("down".equals(direction) ? station.downLink() : null);
        if (link == null) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("dialogue.projectzero.train.no_destination"));
            return;
        }

        // License validation using existing AssociationService (no new license system)
        if (!AssociationService.registered(player) || !AssociationService.hasLicense(player)) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("dialogue.projectzero.train.need_license"));
            return;
        }
        HunterRank rank = AssociationService.rank(player);
        HunterRank req = TrainRules.requiredRank(station.tier(), link.destTier());
        if (rank.ordinal() < req.ordinal()) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("dialogue.projectzero.train.rank_too_low", req.name(), rank.name()));
            return;
        }

        long fare = TrainRules.fare(station.tier(), link.destTier(), link.distanceBlocks(), rank);
        if (!WalletService.charge(player, fare)) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("dialogue.projectzero.train.not_enough_marks", fare));
            return;
        }

        issueTicket(player, level, station, direction, link);
    }

    /**
     * Operator shortcut: a ticket from the nearest station for {@code direction} ("up"/"down"), with no
     * license, rank, fare, opening-hours or distance checks ({@code /pz train ticket}). Returns a message
     * for the command, or null on success.
     */
    public static @org.jetbrains.annotations.Nullable String giveFreeTicket(ServerPlayer player, String direction) {
        ServerLevel level = player.serverLevel();
        TrainSavedData.StationRecord station = TrainNetwork.findNearestStation(level, player.blockPosition(), -1);
        if (station == null || !station.hasStation() || station.lot() == null) {
            return "No train station or halt near you.";
        }
        station = TrainNetwork.ensureResolved(level, station);
        TrainSavedData.TrainLink link = "up".equals(direction) ? station.upLink() : station.downLink();
        if (link == null) {
            return station.townName() + " has no " + direction + " line yet (see /pz train info).";
        }
        issueTicket(player, level, station, direction, link);
        return null;
    }

    private static void issueTicket(ServerPlayer player, ServerLevel level, TrainSavedData.StationRecord station,
                                    String direction, TrainSavedData.TrainLink link) {
        long depDayTime = TrainRules.nextScheduledDepartureDayTime(level.getDayTime());
        String resolvedTownId = station.townId();
        DepartureKey key = new DepartureKey(resolvedTownId, direction);
        ActiveDeparture dep = ACTIVE_DEPARTURES.computeIfAbsent(key,
                k -> new ActiveDeparture(resolvedTownId, direction, link, depDayTime));
        if (dep.scheduledDayTime <= level.getDayTime()) {
            dep.scheduledDayTime = depDayTime;
            dep.forcedDepartGameTime = -1L;
            dep.lastCountdownSecond = -1;
        }

        int maxSeats = TrainStationLayout.seatCount(station.lot());
        StationTemplate liveTpl = StationTemplate.forGeom(station.lot());
        if (liveTpl != null && liveTpl.live() && liveTpl.boardTrack(direction) != null) {
            maxSeats = Math.max(1, liveTpl.boardTrack(direction).seats().size());
        }
        int seatNum = ((dep.nextSeat - 1) % maxSeats) + 1;
        dep.nextSeat++;

        TrainRules.TicketData ticketData = new TrainRules.TicketData(
                dep.scheduledDayTime,
                station.townId(),
                station.townName(),
                link.destTownId(),
                link.destTownName(),
                link.destTier(),
                link.destLot().centerX(),
                link.destLot().floorY(),
                link.destLot().centerZ(),
                link.destLot().width(),
                link.destLot().depth(),
                link.destLot().facing().get2DDataValue(),
                seatNum,
                player.getUUID(),
                player.getGameProfile().getName(),
                direction,
                link.distanceBlocks()
        );
        ItemStack ticket = TrainRules.createTicketStack(ticketData);
        if (!player.getInventory().add(ticket)) {
            player.drop(ticket, false);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9F, 1.1F);
        SystemNotices.system(player, NoticeType.ITEM,
                Component.translatable("notice.projectzero.train.ticket_bought",
                        link.destTownName(), seatNum, TrainRules.formatGameClock(dep.scheduledDayTime)));
    }

    // ------------------------------------------------------------------ Boarding & sitting

    /** Called when a player right-clicks a block; mounts them if it's a carriage seat at a station. */
    public static boolean trySitInCarriage(ServerPlayer player, BlockPos clickedPos) {
        ServerLevel level = player.serverLevel();
        for (TrainSavedData.StationRecord s : TrainSavedData.get(level).allStations()) {
            if (!s.hasStation() || s.lot() == null) continue;
            StationTemplate live = StationTemplate.forGeom(s.lot());
            if (live != null && live.live()) {
                if (trySitLive(player, level, s, live, clickedPos)) return true;
                continue;
            }
            int seatNum = TrainStationLayout.seatNumberAt(s.lot(), clickedPos);
            if (seatNum < 0) continue;

            if (!TrainRules.isStationOpen(level.getDayTime())) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.translatable("dialogue.projectzero.train.closed_night"));
                return true;
            }
            FoundTicket found = findValidTicketForStation(player, s.townId());
            if (found == null) {
                if (!player.isCreative() && s.lot() != null) {
                    // Forcing your way into a train without a ticket: the guard stops you.
                    GuardCatchScene.start(player, level, s, findGuard(level, s), modern(s));
                } else {
                    SystemNotices.system(player, NoticeType.WARNING,
                            Component.translatable("dialogue.projectzero.train.need_ticket_to_board"));
                }
                return true;
            }
            // Ensure active departure exists for this ticket's direction
            TrainSavedData.StationRecord resolved = TrainNetwork.ensureResolved(level, s);
            TrainSavedData.TrainLink link = "up".equals(found.data().direction())
                    ? resolved.upLink() : resolved.downLink();
            if (link == null) {
                link = linkFromTicket(found.data());
            }
            DepartureKey key = new DepartureKey(s.townId(), found.data().direction());
            long depDayTime = TrainRules.nextScheduledDepartureDayTime(level.getDayTime());
            TrainSavedData.TrainLink finalLink = link;
            ACTIVE_DEPARTURES.computeIfAbsent(key,
                    k -> new ActiveDeparture(s.townId(), found.data().direction(), finalLink, depDayTime));

            // Seat player on invisible TrainSeatEntity looking out the carriage window
            Direction look = TrainStationLayout.seatLookDirection(s.lot(), seatNum);
            TrainSeatEntity seat = TrainSeatEntity.createAt(level, clickedPos, look.toYRot(), s.townId(), seatNum);
            level.addFreshEntity(seat);
            player.startRiding(seat, true);
            player.setYRot(look.toYRot());
            player.setYHeadRot(look.toYRot());
            SystemNotices.system(player, NoticeType.QUEST,
                    Component.translatable("notice.projectzero.train.boarded",
                            found.data().destName(), seatNum));
            return true;
        }
        return false;
    }

    /** Sitting down in a live station's boarding train (several tracks; the seat must be in your train). */
    private static boolean trySitLive(ServerPlayer player, ServerLevel level, TrainSavedData.StationRecord s,
                                      StationTemplate tpl, BlockPos clickedPos) {
        TrainStationLayout.LotGeom g = s.lot();
        for (StationTemplate.Track tr : tpl.tracks) {
            if (!tr.boarding()) continue;
            List<StationTemplate.Seat> seats = tr.seats();
            int seatNum = -1;
            for (int i = 0; i < seats.size(); i++) {
                StationTemplate.Seat st = seats.get(i);
                if (g.toWorld(st.x(), st.y(), st.z()).equals(clickedPos)) {
                    seatNum = i + 1;
                    break;
                }
            }
            if (seatNum < 0) continue;
            if (!StationTraffic.boardingTrainIn(level, g, tr.role)) return false;
            if (!TrainRules.isStationOpen(level.getDayTime())) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.translatable("dialogue.projectzero.train.closed_night"));
                return true;
            }
            FoundTicket found = findValidTicketForStation(player, s.townId());
            if (found == null) {
                if (!player.isCreative() && s.lot() != null) {
                    // Forcing your way into a train without a ticket: the guard stops you.
                    GuardCatchScene.start(player, level, s, findGuard(level, s), modern(s));
                } else {
                    SystemNotices.system(player, NoticeType.WARNING,
                            Component.translatable("dialogue.projectzero.train.need_ticket_to_board"));
                }
                return true;
            }
            if (TrainPersonEntity.seatTaken(level, clickedPos)) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.translatable("notice.projectzero.train.seat_taken"));
                return true;
            }
            if (!tr.role.equals(found.data().direction())) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.translatable("notice.projectzero.train.wrong_train", found.data().destName()));
                return true;
            }
            TrainSavedData.StationRecord resolved = TrainNetwork.ensureResolved(level, s);
            TrainSavedData.TrainLink link = "up".equals(tr.role) ? resolved.upLink() : resolved.downLink();
            if (link == null) link = linkFromTicket(found.data());
            DepartureKey key = new DepartureKey(s.townId(), tr.role);
            long depDayTime = TrainRules.nextScheduledDepartureDayTime(level.getDayTime());
            TrainSavedData.TrainLink finalLink = link;
            ACTIVE_DEPARTURES.computeIfAbsent(key, k -> new ActiveDeparture(s.townId(), tr.role, finalLink, depDayTime));
            Direction look = g.worldDir(seats.get(seatNum - 1).look());
            TrainSeatEntity seat = TrainSeatEntity.createAt(level, clickedPos, look.toYRot(), s.townId(), seatNum);
            level.addFreshEntity(seat);
            player.startRiding(seat, true);
            player.setYRot(look.toYRot());
            player.setYHeadRot(look.toYRot());
            SystemNotices.system(player, NoticeType.QUEST,
                    Component.translatable("notice.projectzero.train.boarded", found.data().destName(), seatNum));
            return true;
        }
        return false;
    }

    /** Handles disconnect while seated: dismounts &amp; discards seat without consuming ticket. */
    public static void onPlayerLogout(ServerPlayer player) {
        if (player.getVehicle() instanceof TrainSeatEntity seat) {
            player.stopRiding();
            seat.discard();
        }
        for (PendingArrival pa : PENDING_ARRIVALS) {
            pa.passengers.removeIf(p -> p.playerId().equals(player.getUUID()));
        }
        TrainRide.onLogout(player);
        GuardCatchScene.onLogout(player);
    }

    // ------------------------------------------------------------------ Server tick: gates, departures, arrivals

    public static void serverTick(ServerLevel level) {
        long nowGame = level.getGameTime();
        long nowDay = level.getDayTime();

        // 1. Auto-close platform gates after GATE_OPEN_TICKS
        if (!OPEN_GATES.isEmpty()) {
            Iterator<OpenGate> it = OPEN_GATES.iterator();
            while (it.hasNext()) {
                OpenGate g = it.next();
                if (nowGame >= g.closeAtGameTime()) {
                    if (level.isLoaded(g.doorBottomPos())) {
                        setGateOpen(level, g.geom(), false);
                    }
                    it.remove();
                }
            }
        }

        // 2. Complete pending mid-fade arrivals (chunk ticket already preloading destination)
        if (!PENDING_ARRIVALS.isEmpty()) {
            Iterator<PendingArrival> it = PENDING_ARRIVALS.iterator();
            while (it.hasNext()) {
                PendingArrival pa = it.next();
                if (pa.level != level) continue;
                if (nowGame >= pa.arriveAtGameTime) {
                    finishArrival(pa);
                    it.remove();
                }
            }
        }

        // 2a. Trains under way (sessions live in the journey dimension; ticked once, from the overworld)
        if (level.dimension() == Level.OVERWORLD) {
            TrainRide.tick(level.getServer());
            LineTrainEntity.debugWatch(level);
        }
        if (com.projectzero.worldgen.continent.Continent.isContinent(level)) {
            LineTrainEntity.tickAll(level);   // trains running the overland lines
            StationTraffic.tick(level);   // live trains coming and going at the stations players are near
        }

        // 2a. Work out the lines of stations players are near before anyone asks the ticket window (off-thread)
        if (nowGame % 200L == 37L && !level.players().isEmpty()) {
            for (TrainSavedData.StationRecord s : TrainSavedData.get(level).allStations()) {
                if (s.linksResolved() || !s.hasStation() || s.lot() == null) continue;
                BlockPos c = new BlockPos(s.lot().centerX(), s.lot().floorY(), s.lot().centerZ());
                for (ServerPlayer sp : level.players()) {
                    if (sp.blockPosition().distSqr(c) < 256 * 256) {
                        TrainNetwork.warmLinks(level, s);
                        break;
                    }
                }
            }
        }

        // 2b. The station guard watches the gate and the platform (and plays out any "caught" scenes)
        GuardCatchScene.tick(level);
        if (nowGame % 10L == 0L) {
            watchGates(level);
        }

        // 3. Check active departures once per second (20 ticks)
        if (nowGame % 20L != 0L || ACTIVE_DEPARTURES.isEmpty()) return;

        Iterator<Map.Entry<DepartureKey, ActiveDeparture>> it = ACTIVE_DEPARTURES.entrySet().iterator();
        while (it.hasNext()) {
            ActiveDeparture dep = it.next().getValue();
            List<ServerPlayer> onlineHolders = new ArrayList<>();
            List<ServerPlayer> seatedHolders = new ArrayList<>();

            for (ServerPlayer sp : level.players()) {
                FoundTicket ft = findValidTicketForDeparture(sp, dep.originTownId, dep.direction);
                if (ft == null) continue;
                onlineHolders.add(sp);
                if (sp.getVehicle() instanceof TrainSeatEntity seat
                        && dep.originTownId.equals(seat.stationTownId())) {
                    seatedHolders.add(sp);
                }
            }

            if (!onlineHolders.isEmpty() && nowGame % 100 == 0) {
                ChunkPos wc = destinationChunk(dep.link);
                level.getChunkSource().addRegionTicket(TRAIN_WARM_TICKET, wc, 2, wc);
                TrainSavedData.StationRecord orec = TrainSavedData.get(level).byTownId(dep.originTownId);
                if (orec != null) {
                    BlockPos dc = dep.link.destTownCenter();
                    com.projectzero.worldgen.rail.RailNetwork.warmLineBetween(level, orec.townCenter().getX(),
                            orec.townCenter().getZ(), dc.getX(), dc.getZ());
                }
            }
            if (onlineHolders.isEmpty()) {
                if (nowDay >= dep.scheduledDayTime) {
                    it.remove();
                }
                continue;
            }

            // Leave when EVERY online player holding a ticket for this departure is sitting, OR at scheduled time.
            boolean allAboard = !seatedHolders.isEmpty() && seatedHolders.size() == onlineHolders.size();
            if (allAboard && dep.forcedDepartGameTime < 0L) {
                long scheduledLeft = Math.max(0L, dep.scheduledDayTime - nowDay);
                long countdown = Math.min(scheduledLeft, TrainRules.COUNTDOWN_TICKS);
                dep.forcedDepartGameTime = nowGame + countdown;
            } else if (!allAboard) {
                dep.forcedDepartGameTime = -1L;
            }

            long ticksRemaining = Math.max(0L, dep.scheduledDayTime - nowDay);
            if (dep.forcedDepartGameTime >= 0L) {
                ticksRemaining = Math.min(ticksRemaining, Math.max(0L, dep.forcedDepartGameTime - nowGame));
            }

            // 10-second System notice and countdown to everyone aboard
            if (ticksRemaining <= TrainRules.COUNTDOWN_TICKS && ticksRemaining > 0L && !seatedHolders.isEmpty()) {
                int secs = (int) Math.ceil(ticksRemaining / 20.0);
                if (secs != dep.lastCountdownSecond && (secs == 10 || secs == 5 || secs <= 3)) {
                    dep.lastCountdownSecond = secs;
                    Component msg = Component.translatable("notice.projectzero.train.departing_in",
                            dep.link.destTownName(), secs);
                    for (ServerPlayer sp : seatedHolders) {
                        if (secs == 10) {
                            SystemNotices.system(sp, NoticeType.QUEST, msg);
                        } else {
                            sp.displayClientMessage(msg.copy().withStyle(ChatFormatting.AQUA), true);
                        }
                        level.playSound(null, sp.blockPosition(),
                                SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7F, secs <= 3 ? 1.3F : 1.0F);
                    }
                }
            }

            if (ticksRemaining <= 0L) {
                if (!seatedHolders.isEmpty()) {
                    departPassengers(level, dep, seatedHolders);
                }
                // Non-boarding ticket holders keep their tickets for the next departure slot
                dep.scheduledDayTime = TrainRules.nextScheduledDepartureDayTime(nowDay + 20L);
                dep.forcedDepartGameTime = -1L;
                dep.lastCountdownSecond = -1;
                if (onlineHolders.size() <= seatedHolders.size()) {
                    it.remove();
                }
            }
        }
    }

    private static void departPassengers(ServerLevel level, ActiveDeparture dep, List<ServerPlayer> seated) {
        TrainSavedData.StationRecord originRec = TrainSavedData.get(level).byTownId(dep.originTownId);
        if (originRec != null && StationTraffic.isLive(originRec.lot()) && departLive(level, dep, originRec, seated)) {
            return;
        }
        List<PendingPassenger> batch = new ArrayList<>();
        String rideLabel = TrainRules.formatRideTime(dep.link.distanceBlocks());

        for (ServerPlayer sp : seated) {
            FoundTicket ft = findValidTicketForDeparture(sp, dep.originTownId, dep.direction);
            if (ft == null) continue;
            int seatNum = ft.data().seatNumber();
            ft.stack().shrink(1); // Ticket consumed on departure
            ModNetwork.sendToPlayer(sp, new TrainFadePacket(dep.link.destTownName(), rideLabel, TrainRules.FADE_TICKS));
            level.playSound(null, sp.blockPosition(), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.7F, 0.85F);
            batch.add(new PendingPassenger(sp.getUUID(), seatNum, 0));
        }
        if (batch.isEmpty()) return;

        // The ride itself: the passengers board a moving copy of this train in the journey dimension, can
        // get up and walk the cars, and arrive when it pulls in. The destination generates meanwhile.
        preloadDestination(level, dep.link);
        TrainSavedData.StationRecord origin = TrainSavedData.get(level).byTownId(dep.originTownId);
        if (!TrainRide.start(level, origin != null ? origin.lot() : null, dep.link, batch)) {
            queueArrival(level, dep.link, batch, TrainRules.TELEPORT_DELAY_TICKS);   // no journey world: old fade-skip
        }
    }

    /**
     * Live stations: the train with its passengers pulls out of the platform for real; once their seats are
     * about to pass into the tunnel wall the screen fades and the ride (TrainRide) takes over.
     */
    private static boolean departLive(ServerLevel level, ActiveDeparture dep, TrainSavedData.StationRecord origin,
                                      List<ServerPlayer> seated) {
        List<ServerPlayer> riders = new ArrayList<>();
        List<Integer> seats = new ArrayList<>();
        Map<UUID, Integer> seatOf = new HashMap<>();
        for (ServerPlayer sp : seated) {
            FoundTicket ft = findValidTicketForDeparture(sp, dep.originTownId, dep.direction);
            if (ft == null) continue;
            int seatNum = sp.getVehicle() instanceof TrainSeatEntity se ? se.seatNumber() : ft.data().seatNumber();
            riders.add(sp);
            seats.add(seatNum);
            seatOf.put(sp.getUUID(), seatNum);
        }
        if (riders.isEmpty()) return false;
        TrainSavedData.TrainLink link = dep.link;
        TrainStationLayout.LotGeom lot = origin.lot();
        String direction = dep.direction;
        boolean ok = StationTraffic.depart(level, lot, direction, riders, seats, gone -> {
            List<PendingPassenger> batch = new ArrayList<>();
            long crew = StationTraffic.crewOf(level, lot, direction);
            for (ServerPlayer sp : gone) batch.add(new PendingPassenger(sp.getUUID(), seatOf.getOrDefault(sp.getUUID(), 1), crew));
            if (batch.isEmpty()) return;
            preloadDestination(level, link);
            // the ride runs on the real line through the real land; the journey dimension is the fallback
            if (LineRide.start(level, lot, direction, origin.townCenter(), link, batch)) return;
            if (!TrainRide.start(level, lot, direction, link, batch)) {
                for (ServerPlayer sp : gone) {
                    ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(),
                            TrainRules.formatRideTime(link.distanceBlocks()), TrainRules.FADE_TICKS));
                }
                queueArrival(level, link, batch, TrainRules.TELEPORT_DELAY_TICKS);
            }
        });
        if (!ok) return false;
        for (ServerPlayer sp : riders) {
            FoundTicket ft = findValidTicketForDeparture(sp, dep.originTownId, dep.direction);
            if (ft != null) ft.stack().shrink(1);   // ticket taken as the doors close
            SystemNotices.system(sp, NoticeType.QUEST,
                    Component.translatable("notice.projectzero.train.departing", link.destTownName()));
        }
        return true;
    }

    static final int ARRIVAL_TICKET_RADIUS = 4;

    static ChunkPos destinationChunk(TrainSavedData.TrainLink link) {
        return new ChunkPos(TrainStationLayout.platformArrivalPos(link.destLot()));
    }

    /** Keeps the destination station area generating and loaded until the arrival (removed in finishArrival). */
    static void preloadDestination(ServerLevel level, TrainSavedData.TrainLink link) {
        ChunkPos c = destinationChunk(link);
        level.getChunkSource().addRegionTicket(TRAIN_ARRIVAL_TICKET, c, ARRIVAL_TICKET_RADIUS, c);
    }

    static void queueArrival(ServerLevel level, TrainSavedData.TrainLink link, List<PendingPassenger> batch, int delayTicks) {
        PENDING_ARRIVALS.add(new PendingArrival(
                level, link, destinationChunk(link), new ArrayList<>(batch), level.getGameTime() + delayTicks));
    }

    /**
     * The guard only watches stations it knows. A destination town that was never visited (or is still
     * generating) has no record yet, which left arrivals shut in behind the platform gate; register the
     * station from the line so the gate lets them out. The town's own record replaces it once it finalizes.
     */
    private static void ensureStationRecord(ServerLevel level, TrainSavedData.TrainLink link) {
        TrainSavedData data = TrainSavedData.get(level);
        TrainStationLayout.LotGeom g = link.destLot();
        for (TrainSavedData.StationRecord s : data.allStations()) {
            if (s.lot() != null && s.lot().centerX() == g.centerX() && s.lot().centerZ() == g.centerZ()) return;
        }
        data.putStation(new TrainSavedData.StationRecord(link.destTownId(), link.destTownName(), link.destTier(),
                link.destTownCenter(), true, g, false, null, null));
    }

    private static void finishArrival(PendingArrival pa) {
        ServerLevel level = pa.level;
        try {
            ensureStationRecord(level, pa.dest);
            // Ensure destination station chunk is fully generated & loaded
            level.getChunk(pa.destChunk.x, pa.destChunk.z);
            TrainStationLayout.LotGeom destLot = pa.dest.destLot();
            if (StationTraffic.isLive(destLot) && arriveLive(pa)) return;
            int destSeats = TrainStationLayout.seatCount(destLot);

            int fallbackIdx = 0;
            for (PendingPassenger pp : pa.passengers) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(pp.playerId());
                if (sp == null || sp.isRemoved()) continue;

                if (sp.getVehicle() instanceof TrainSeatEntity oldSeat) {
                    sp.stopRiding();
                    oldSeat.discard();
                }

                int seatNum = ((pp.seatNumber() - 1) % destSeats) + 1;
                BlockPos seatBlock = TrainStationLayout.seatPos(destLot, seatNum);
                Direction look = TrainStationLayout.seatLookDirection(destLot, seatNum);

                // Ensure seat chunk is loaded, and verify headroom (fallback to safe platform spot if obstructed)
                level.getChunk(seatBlock.getX() >> 4, seatBlock.getZ() >> 4);
                boolean seatClear = level.getBlockState(seatBlock.above()).getCollisionShape(level, seatBlock.above()).isEmpty();
                if (seatClear) {
                    sp.teleportTo(level, seatBlock.getX() + 0.5, seatBlock.getY() + 0.4, seatBlock.getZ() + 0.5,
                            look.toYRot(), 0.0F);
                    TrainSeatEntity newSeat = TrainSeatEntity.createAt(
                            level, seatBlock, look.toYRot(), pa.dest.destTownId(), seatNum);
                    level.addFreshEntity(newSeat);
                    sp.startRiding(newSeat, true);
                } else {
                    BlockPos safe = findSafeArrivalSpot(level, TrainStationLayout.platformArrivalPos(destLot), fallbackIdx++);
                    sp.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, look.toYRot(), 0.0F);
                }

                ARRIVAL_GRACE.put(sp.getUUID(), level.getGameTime() + ARRIVAL_GRACE_TICKS);
                SystemNotices.system(sp, NoticeType.QUEST,
                        Component.translatable("notice.projectzero.train.arrived", pa.dest.destTownName()));
                com.projectzero.guide.GuideService.bump(sp, "train_rides", 1);
            }
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.error("Train arrival failed for {}: {}", pa.dest.destTownName(), e.toString(), e);
        } finally {
            level.getChunkSource().removeRegionTicket(TRAIN_ARRIVAL_TICKET, pa.destChunk, ARRIVAL_TICKET_RADIUS, pa.destChunk);
        }
    }

    /** Live stations: the passengers come in seated on a train that pulls into a free platform. */
    private static boolean arriveLive(PendingArrival pa) {
        ServerLevel level = pa.level;
        List<ServerPlayer> riders = new ArrayList<>();
        List<Integer> seats = new ArrayList<>();
        for (PendingPassenger pp : pa.passengers) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(pp.playerId());
            if (sp == null || sp.isRemoved()) continue;
            riders.add(sp);
            seats.add(pp.seatNumber());
        }
        if (riders.isEmpty()) return true;
        TrainStationLayout.LotGeom g = pa.dest.destLot();
        for (int dx = -1; dx <= 1; dx++) {           // the platforms and both tunnel mouths
            level.getChunk((g.centerX() >> 4) + dx * Math.max(1, g.width() / 32), g.centerZ() >> 4);
            level.getChunk(g.centerX() >> 4, (g.centerZ() >> 4) + dx * Math.max(1, g.width() / 32));
        }
        long now = level.getGameTime();
        for (ServerPlayer sp : riders) ARRIVAL_GRACE.put(sp.getUUID(), now + ARRIVAL_GRACE_TICKS);
        String destName = pa.dest.destTownName();
        boolean ok = StationTraffic.arrive(level, g, riders, seats, crewOf(pa.passengers, level), stopped -> {
            for (ServerPlayer sp : stopped) {
                ARRIVAL_GRACE.put(sp.getUUID(), level.getGameTime() + ARRIVAL_GRACE_TICKS);
                SystemNotices.system(sp, NoticeType.QUEST,
                        Component.translatable("notice.projectzero.train.arrived", destName));
                com.projectzero.guide.GuideService.bump(sp, "train_rides", 1);
            }
        });
        return ok;
    }

    /** WaypointService-style safe standing fallback if destination carriage blocks were altered. */
    static BlockPos findSafeArrivalSpot(ServerLevel level, BlockPos anchor, int offsetHint) {
        for (int dy = 0; dy <= 4; dy++) {
            for (int r = 0; r <= 4; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        BlockPos feet = anchor.offset(dx + (offsetHint % 2), dy, dz);
                        BlockState below = level.getBlockState(feet.below());
                        if (below.isSolidRender(level, feet.below())
                                && level.getBlockState(feet).isAir()
                                && level.getBlockState(feet.above()).isAir()
                                && !level.getFluidState(feet).isSource()) {
                            return feet;
                        }
                    }
                }
            }
        }
        return anchor;
    }

    // ------------------------------------------------------------------ Ticket lookup helpers

    private record FoundTicket(ItemStack stack, TrainRules.TicketData data) {}

    private static @Nullable FoundTicket findValidTicketForStation(ServerPlayer player, String originTownId) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            TrainRules.TicketData td = TrainRules.readTicket(st);
            if (td == null) continue;
            if (!td.buyerUuid().equals(player.getUUID())) continue;
            if (!td.originTownId().equals(originTownId)) continue;
            return new FoundTicket(st, td);
        }
        return null;
    }

    private static @Nullable FoundTicket findValidTicketForDeparture(ServerPlayer player, String originTownId, String direction) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            TrainRules.TicketData td = TrainRules.readTicket(st);
            if (td == null) continue;
            if (!td.buyerUuid().equals(player.getUUID())) continue;
            if (!td.originTownId().equals(originTownId)) continue;
            if (!td.direction().equals(direction)) continue;
            return new FoundTicket(st, td);
        }
        return null;
    }

    private static TrainSavedData.TrainLink linkFromTicket(TrainRules.TicketData td) {
        TrainStationLayout.LotGeom geom = new TrainStationLayout.LotGeom(
                td.destX(), td.destY(), td.destZ(),
                td.destLotW(), td.destLotD(),
                Direction.from2DDataValue(td.destLotFacing2D()),
                td.destTier() >= 2
        );
        return new TrainSavedData.TrainLink(
                td.destTownId(), td.destName(), td.destTier(),
                new BlockPos(td.destX(), td.destY(), td.destZ()), geom, td.distanceBlocks());
    }
}
