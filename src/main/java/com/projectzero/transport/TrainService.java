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
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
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
        /** Game time it began to wait for its line to be worked out; -1: not waiting. */
        long heldSince = -1L;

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
        /** The kind of train they rode in; null: they rode none. */
        final @Nullable String consist;

        PendingArrival(ServerLevel level, TrainSavedData.TrainLink dest, ChunkPos destChunk,
                       List<PendingPassenger> passengers, long arriveAtGameTime, @Nullable String consist) {
            this.level = level;
            this.dest = dest;
            this.destChunk = destChunk;
            this.passengers = passengers;
            this.arriveAtGameTime = arriveAtGameTime;
            this.consist = consist;
        }
    }

    private static final Map<DepartureKey, ActiveDeparture> ACTIVE_DEPARTURES = new HashMap<>();
    private static final List<OpenGate> OPEN_GATES = new ArrayList<>();
    private static final List<PendingArrival> PENDING_ARRIVALS = new ArrayList<>();

    public static void clearServerCaches() {
        HaltService.clear();
        ACTIVE_DEPARTURES.clear();
        OPEN_GATES.clear();
        PENDING_ARRIVALS.clear();
        StationTraffic.clear();
        ARRIVAL_GRACE.clear();
        GUARD_COOLDOWN.clear();
        TicketStop.clear();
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
                if (TicketStop.stopping(sp)) continue;
                if (sp.isSpectator() || sp.distanceToSqr(center.getX(), center.getY(), center.getZ()) > 72 * 72) continue;
                BlockPos feet = sp.blockPosition();
                if (sp.getVehicle() instanceof TrainSeatEntity || sp.getVehicle() instanceof WalkableTrain) continue;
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
                    // The guard whistles, walks over and has a word with them (owner 2026-12-30).
                    TicketStop.start(sp, new Platforms(level, s));
                    GUARD_COOLDOWN.put(sp.getUUID(), now + GUARD_COOLDOWN_TICKS);
                }
            }
        }
    }

    /** A station's platforms as a {@link Checkpoint}. */
    private record Platforms(ServerLevel level, TrainSavedData.StationRecord station) implements Checkpoint {
        @Override
        public String lines() {
            TownsfolkEntity g = staff();
            return g != null ? g.modernUniform() ? "train_modern" : "train" : modern(station) ? "train_modern" : "train";
        }

        @Override
        public String place() {
            return station.townName();
        }

        @Override
        public @Nullable TownsfolkEntity staff() {
            return findGuard(level, station);
        }

        @Override
        public boolean inside(ServerPlayer p) {
            StationTemplate t = StationTemplate.forGeom(station.lot());
            return t != null ? t.inPlatformZone(station.lot(), p.blockPosition()) : onPlatformSide(station.lot(), p.blockPosition());
        }

        @Override
        public boolean cleared(ServerPlayer p) {
            return TrainRules.isStationOpen(level.getDayTime()) && findValidTicketForStation(p, station.townId()) != null;
        }

        @Override
        public BlockPos outside() {
            BlockPos town = TrainStationLayout.gateTownSide(station.lot());
            Direction out = away();
            BlockPos p = town.relative(out, 2);
            return com.projectzero.npc.schedule.NpcFooting.standable(level, p) ? p : town;
        }

        @Override
        public String outsideName() {
            return "The ticket window";
        }

        @Override
        public float outsideYaw() {
            return away().toYRot();
        }

        private Direction away() {
            BlockPos town = TrainStationLayout.gateTownSide(station.lot()), platform = TrainStationLayout.gatePlatformSide(station.lot());
            return Direction.getNearest(town.getX() - platform.getX(), 0, town.getZ() - platform.getZ());
        }

        @Override
        public void openWay() {
            openGateFor(level, station);
        }

        @Override
        public List<Offer> offers(ServerPlayer p) {
            List<Offer> l = new ArrayList<>();
            if (!TrainRules.isStationOpen(level.getDayTime()) || !AssociationService.registered(p) || !AssociationService.hasLicense(p)) return l;
            HunterRank rank = AssociationService.rank(p);
            TrainSavedData.StationRecord s = TrainNetwork.ensureResolved(level, station);
            for (String dir : new String[]{"up", "down"}) {
                TrainSavedData.TrainLink link = "up".equals(dir) ? s.upLink() : s.downLink();
                if (link == null || rank.ordinal() < TrainRules.requiredRank(s.tier(), link.destTier()).ordinal()) continue;
                l.add(new Offer(dir, Component.translatable("dialogue.projectzero.stop.ticket_to", link.destTownName()),
                        TrainRules.fare(s.tier(), link.destTier(), link.distanceBlocks(), rank)));
            }
            return l;
        }

        @Override
        public void give(ServerPlayer p, String dir) {
            TrainSavedData.StationRecord s = TrainNetwork.ensureResolved(level, station);
            issueTicket(p, level, s, dir, "up".equals(dir) ? s.upLink() : s.downLink());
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
        if (liveTpl != null && liveTpl.live() && liveTpl.trackFor(direction) != null) {
            maxSeats = Math.max(1, liveTpl.trackFor(direction).seats().size());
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
                    TicketStop.start(player, new Platforms(level, s));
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
                    TicketStop.start(player, new Platforms(level, s));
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
            String direction = found.data().direction();
            if (tr != tpl.trackFor(direction)) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.translatable("notice.projectzero.train.wrong_train", found.data().destName()));
                return true;
            }
            TrainSavedData.StationRecord resolved = TrainNetwork.ensureResolved(level, s);
            TrainSavedData.TrainLink link = "up".equals(direction) ? resolved.upLink() : resolved.downLink();
            if (link == null) link = linkFromTicket(found.data());
            DepartureKey key = new DepartureKey(s.townId(), direction);
            long depDayTime = TrainRules.nextScheduledDepartureDayTime(level.getDayTime());
            TrainSavedData.TrainLink finalLink = link;
            ACTIVE_DEPARTURES.computeIfAbsent(key, k -> new ActiveDeparture(s.townId(), direction, finalLink, depDayTime));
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
        // aboard a moving train they leave it here; onPlayerLogin puts them down where it was going
        if (player.getVehicle() instanceof LineTrainEntity t) t.drop(player);
        else if (player.getVehicle() instanceof TrainEntity t) t.letGo(player);
        TicketStop.onLogout(player);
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

        if (level.dimension() == Level.OVERWORLD) LineTrainEntity.debugWatch(level);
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

        // 2b. The station guard watches the gate and the platform (and plays out any stops)
        TicketStop.tickAll(level);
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
                    RailNetwork.warmRoute(level, orec.townCenter().getX(), orec.townCenter().getZ(), dc.getX(), dc.getZ());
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
                    if (waitForLine(level, dep, seatedHolders, nowGame)) continue;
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

    /** Longest a train waits at the platform while the lines it will take are worked out, in ticks. */
    private static final long LINE_WAIT = 20L * 90L;

    /** The lines from this departure's town to its destination: null while not worked out, empty when none join them. */
    private static @Nullable List<RailNetwork.Match> route(ServerLevel level, ActiveDeparture dep) {
        TrainSavedData.StationRecord o = TrainSavedData.get(level).byTownId(dep.originTownId);
        if (o == null) return List.of();
        BlockPos dc = dep.link.destTownCenter();
        List<RailNetwork.Match> r = RailNetwork.routeIfReady(level, o.townCenter().getX(), o.townCenter().getZ(), dc.getX(), dc.getZ());
        if (r == null) RailNetwork.warmRoute(level, o.townCenter().getX(), o.townCenter().getZ(), dc.getX(), dc.getZ());
        return r;
    }

    /** True while the train has to wait at the platform because its line is still being worked out (a new world). */
    private static boolean waitForLine(ServerLevel level, ActiveDeparture dep, List<ServerPlayer> seated, long now) {
        if (route(level, dep) != null) {
            dep.heldSince = -1L;
            return false;
        }
        if (dep.heldSince < 0L) dep.heldSince = now;
        if (now - dep.heldSince > LINE_WAIT) {
            dep.heldSince = -1L;
            return false;
        }
        for (ServerPlayer sp : seated) {
            sp.displayClientMessage(Component.translatable("notice.projectzero.train.waiting_signal").withStyle(ChatFormatting.AQUA), true);
        }
        return true;
    }

    private static void departPassengers(ServerLevel level, ActiveDeparture dep, List<ServerPlayer> seated) {
        TrainSavedData.StationRecord origin = TrainSavedData.get(level).byTownId(dep.originTownId);
        if (origin != null && StationTraffic.isLive(origin.lot()) && departLive(level, dep, origin, seated)) {
            return;
        }
        // stations from before trains came and went: the ride starts behind the fade, just past the town's tunnel
        List<PendingPassenger> batch = new ArrayList<>();
        for (ServerPlayer sp : seated) {
            FoundTicket ft = findValidTicketForDeparture(sp, dep.originTownId, dep.direction);
            if (ft == null) continue;
            int seatNum = ft.data().seatNumber();
            ft.stack().shrink(1); // Ticket consumed on departure
            level.playSound(null, sp.blockPosition(), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.7F, 0.85F);
            batch.add(new PendingPassenger(sp.getUUID(), seatNum, 0));
            rememberRide(sp, level, dep.link);
        }
        if (batch.isEmpty()) return;
        preloadDestination(level, dep.link);
        rideOrArrive(level, LineRide.consistFor(origin != null ? origin.lot() : null, dep.direction), route(level, dep),
                dep.link, batch, false);
    }

    /** Sends riders along the line in the dark after a tunnel; with no line to run, straight to where they are going. */
    private static void rideOrArrive(ServerLevel level, @Nullable TrainConsist train, @Nullable List<RailNetwork.Match> route,
                                     TrainSavedData.TrainLink link, List<PendingPassenger> batch, boolean cordPulled) {
        if (LineRide.start(level, train, route, link, batch, cordPulled)) return;
        for (PendingPassenger p : batch) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(p.playerId());
            if (sp != null) ModNetwork.sendToPlayer(sp, new TrainFadePacket(link.destTownName(), "Through the tunnel", TrainRules.FADE_TICKS));
        }
        queueArrival(level, link, batch, TrainRules.TELEPORT_DELAY_TICKS, train != null ? train.id : null);
    }

    /**
     * Live stations: the train with its passengers pulls out of the platform for real. On a station on the line it
     * is the same train all the way to the other platform; out of a station with tunnels the screen fades as the
     * seats pass into the wall, and it comes out on the line.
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
        List<RailNetwork.Match> route = route(level, dep);
        boolean ok = StationTraffic.depart(level, lot, direction, riders, seats,
                (track, crew) -> LineRide.fromPlatform(level, lot, track, crew, route, link), gone -> {
            List<PendingPassenger> batch = new ArrayList<>();
            long crew = StationTraffic.crewOf(level, lot, direction);
            boolean cord = false;
            for (ServerPlayer sp : gone) {
                batch.add(new PendingPassenger(sp.getUUID(), seatOf.getOrDefault(sp.getUUID(), 1), crew));
                cord |= sp.getVehicle() instanceof TrainEntity t && t.cordPulled;
            }
            if (!batch.isEmpty()) rideOrArrive(level, LineRide.consistFor(lot, direction), route, link, batch, cord);
        });
        if (!ok) return false;
        preloadDestination(level, link);
        for (ServerPlayer sp : riders) {
            FoundTicket ft = findValidTicketForDeparture(sp, dep.originTownId, dep.direction);
            if (ft != null) ft.stack().shrink(1);   // ticket taken as the doors close
            rememberRide(sp, level, link);
            SystemNotices.system(sp, NoticeType.QUEST,
                    Component.translatable("notice.projectzero.train.departing", link.destTownName()));
        }
        return true;
    }

    // ------------------------------------------------------------------ the ride itself

    /** Where a passenger under way is going, kept on them so that a log-out mid-ride ends at the right platform. */
    private static final String RIDE_TAG = "pz_train_to";

    static void rememberRide(ServerPlayer sp, ServerLevel level, TrainSavedData.TrainLink link) {
        BlockPos p = TrainStationLayout.platformArrivalPos(link.destLot());
        net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
        t.putString("dim", level.dimension().location().toString());
        t.putLong("pos", p.asLong());
        sp.getPersistentData().put(RIDE_TAG, t);
    }

    /** A train that a player has sent to another town with the points on its way. */
    static void rerouted(ServerLevel level, TrainSavedData.TrainLink was, TrainSavedData.TrainLink now, List<ServerPlayer> riders) {
        ChunkPos c = destinationChunk(was);
        level.getChunkSource().removeRegionTicket(TRAIN_ARRIVAL_TICKET, c, ARRIVAL_TICKET_RADIUS, c);
        for (ServerPlayer sp : riders) {
            rememberRide(sp, level, now);
            SystemNotices.system(sp, NoticeType.QUEST, Component.translatable("message.projectzero.points_diverted", now.destTownName()));
        }
    }

    /** The ride has ended for this player, one way or another. */
    static void rideOver(ServerPlayer sp) {
        sp.getPersistentData().remove(RIDE_TAG);
    }

    /** Someone who left the game on a moving train finds themselves on the platform it was going to. */
    public static void onPlayerLogin(ServerPlayer sp) {
        net.minecraft.nbt.CompoundTag t = sp.getPersistentData().getCompound(RIDE_TAG);
        if (t.isEmpty()) return;
        rideOver(sp);
        BlockPos to = BlockPos.of(t.getLong("pos"));
        ServerLevel level = sp.serverLevel();
        if (!level.dimension().location().toString().equals(t.getString("dim"))) return;
        level.getChunk(to);
        BlockPos safe = findSafeArrivalSpot(level, to, 0);
        sp.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, sp.getYRot(), sp.getXRot());
        ARRIVAL_GRACE.put(sp.getUUID(), level.getGameTime() + ARRIVAL_GRACE_TICKS);
    }

    /** Passengers whose own train has just pulled up at the platform. */
    static void arrived(ServerLevel level, TrainSavedData.TrainLink link, List<ServerPlayer> passengers) {
        ensureStationRecord(level, link);
        for (ServerPlayer sp : passengers) welcome(sp, link.destTownName());
        ChunkPos c = destinationChunk(link);
        level.getChunkSource().removeRegionTicket(TRAIN_ARRIVAL_TICKET, c, ARRIVAL_TICKET_RADIUS, c);
    }

    private static void welcome(ServerPlayer sp, String destName) {
        rideOver(sp);
        ARRIVAL_GRACE.put(sp.getUUID(), sp.level().getGameTime() + ARRIVAL_GRACE_TICKS);
        SystemNotices.system(sp, NoticeType.QUEST, Component.translatable("notice.projectzero.train.arrived", destName));
        com.projectzero.guide.GuideService.bump(sp, "train_rides", 1);
    }

    /** A passenger's own steps in a moving train (TrainWalkPacket). */
    public static void onWalk(ServerPlayer sp, int rev, double x, double y, double z) {
        if (sp.getVehicle() instanceof WalkableTrain t && t.holdsRiders() && t.riders().walked(t, sp, rev, x, y, z)) t.syncPlaces();
    }

    /** A passenger right-clicked something in a moving train (TrainUsePacket). */
    public static void onUseAboard(ServerPlayer sp, BlockPos cell, Vec3 hit) {
        if (sp.getVehicle() instanceof WalkableTrain t && t.holdsRiders() && t.riders().use(t, sp, cell, hit)) t.syncPlaces();
    }

    /** The bell at the end of the cord. */
    static void ringCord(ServerLevel level, ServerPlayer by) {
        level.playSound(null, by.getX(), by.getEyeY(), by.getZ(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6F, 1.25F);
    }

    static void cordNotice(ServerPlayer sp, String key, ServerPlayer by) {
        SystemNotices.system(sp, NoticeType.QUEST,
                Component.translatable("notice.projectzero.train." + key, by.getGameProfile().getName()));
    }

    static void walkingHint(ServerPlayer sp) {
        SystemNotices.system(sp, NoticeType.QUEST, Component.translatable("notice.projectzero.train.ride_hint"));
        SystemNotices.system(sp, NoticeType.QUEST, Component.translatable("notice.projectzero.train.ride_hint_cord"));
    }

    /** Whether a moving train is over this box: the points under a train must not be thrown. */
    public static boolean trainAt(ServerLevel level, net.minecraft.world.phys.AABB box) {
        return StationTraffic.trainOver(level, box) || LineTrainEntity.trainOver(level, box);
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

    static void queueArrival(ServerLevel level, TrainSavedData.TrainLink link, List<PendingPassenger> batch, int delayTicks,
                             @Nullable String consist) {
        PENDING_ARRIVALS.add(new PendingArrival(
                level, link, destinationChunk(link), new ArrayList<>(batch), level.getGameTime() + delayTicks, consist));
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
        boolean onTheWay = false;
        try {
            ensureStationRecord(level, pa.dest);
            // Ensure destination station chunk is fully generated & loaded
            level.getChunk(pa.destChunk.x, pa.destChunk.z);
            TrainStationLayout.LotGeom destLot = pa.dest.destLot();
            if (StationTraffic.isLive(destLot) && arriveLive(pa)) {
                onTheWay = true;      // arrived() lets the station go once the train stands there
                return;
            }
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

                welcome(sp, pa.dest.destTownName());
            }
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.error("Train arrival failed for {}: {}", pa.dest.destTownName(), e.toString(), e);
        } finally {
            if (!onTheWay) {
                level.getChunkSource().removeRegionTicket(TRAIN_ARRIVAL_TICKET, pa.destChunk, ARRIVAL_TICKET_RADIUS, pa.destChunk);
            }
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
        boolean ok = StationTraffic.arrive(level, g, riders, seats, crewOf(pa.passengers, level), pa.consist, stopped -> {
            for (ServerPlayer sp : stopped) welcome(sp, destName);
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
