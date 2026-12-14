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

    private record OpenGate(BlockPos doorBottomPos, long closeAtGameTime) {}

    private record PendingPassenger(UUID playerId, int seatNumber) {}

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
            BlockPos gateBottom = TrainStationLayout.gatePos(s.lot());
            if (clickedPos.equals(gateBottom) || clickedPos.equals(gateBottom.above())) {
                tryPassGate(player, level, s, "Station Guard");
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
        BlockPos gateBottom = TrainStationLayout.gatePos(station.lot());
        setGateOpen(level, gateBottom, true);
        OPEN_GATES.removeIf(g -> g.doorBottomPos().equals(gateBottom));
        OPEN_GATES.add(new OpenGate(gateBottom, level.getGameTime() + TrainRules.GATE_OPEN_TICKS));
        player.sendSystemMessage(Component.literal("[" + guardName + "] ")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("dialogue.projectzero.train.guard_pass",
                        found.data().destName(), found.data().seatNumber())
                        .withStyle(ChatFormatting.GREEN)));
    }

    private static void setGateOpen(ServerLevel level, BlockPos bottomPos, boolean open) {
        BlockState st = level.getBlockState(bottomPos);
        if (st.getBlock() instanceof DoorBlock door) {
            door.setOpen(null, level, st, bottomPos, open);
        }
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
            int seatNum = TrainStationLayout.seatNumberAt(s.lot(), clickedPos);
            if (seatNum < 0) continue;

            if (!TrainRules.isStationOpen(level.getDayTime())) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.translatable("dialogue.projectzero.train.closed_night"));
                return true;
            }
            FoundTicket found = findValidTicketForStation(player, s.townId());
            if (found == null) {
                SystemNotices.system(player, NoticeType.WARNING,
                        Component.translatable("dialogue.projectzero.train.need_ticket_to_board"));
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

    /** Handles disconnect while seated: dismounts &amp; discards seat without consuming ticket. */
    public static void onPlayerLogout(ServerPlayer player) {
        if (player.getVehicle() instanceof TrainSeatEntity seat) {
            player.stopRiding();
            seat.discard();
        }
        for (PendingArrival pa : PENDING_ARRIVALS) {
            pa.passengers.removeIf(p -> p.playerId().equals(player.getUUID()));
        }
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
                        setGateOpen(level, g.doorBottomPos(), false);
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
        // TODO(train-ride): replace instant fade-skip teleport with live moving carriage ride along rail route.
        List<PendingPassenger> batch = new ArrayList<>();
        String rideLabel = TrainRules.formatRideTime(dep.link.distanceBlocks());

        for (ServerPlayer sp : seated) {
            FoundTicket ft = findValidTicketForDeparture(sp, dep.originTownId, dep.direction);
            if (ft == null) continue;
            int seatNum = ft.data().seatNumber();
            ft.stack().shrink(1); // Ticket consumed on departure
            ModNetwork.sendToPlayer(sp, new TrainFadePacket(dep.link.destTownName(), rideLabel, TrainRules.FADE_TICKS));
            level.playSound(null, sp.blockPosition(), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.7F, 0.85F);
            batch.add(new PendingPassenger(sp.getUUID(), seatNum));
        }
        if (batch.isEmpty()) return;

        // Preload destination station chunk with a short-lived non-persistent ticket before teleporting
        TrainStationLayout.LotGeom destLot = dep.link.destLot();
        BlockPos destRef = TrainStationLayout.platformArrivalPos(destLot);
        ChunkPos destChunk = new ChunkPos(destRef);
        level.getChunkSource().addRegionTicket(TRAIN_ARRIVAL_TICKET, destChunk, 2, destChunk);
        PENDING_ARRIVALS.add(new PendingArrival(
                level, dep.link, destChunk, batch, level.getGameTime() + TrainRules.TELEPORT_DELAY_TICKS));
    }

    private static void finishArrival(PendingArrival pa) {
        ServerLevel level = pa.level;
        try {
            // Ensure destination station chunk is fully generated & loaded
            level.getChunk(pa.destChunk.x, pa.destChunk.z);
            TrainStationLayout.LotGeom destLot = pa.dest.destLot();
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

                SystemNotices.system(sp, NoticeType.QUEST,
                        Component.translatable("notice.projectzero.train.arrived", pa.dest.destTownName()));
                com.projectzero.guide.GuideService.bump(sp, "train_rides", 1);
            }
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.error("Train arrival failed for {}: {}", pa.dest.destTownName(), e.toString(), e);
        } finally {
            level.getChunkSource().removeRegionTicket(TRAIN_ARRIVAL_TICKET, pa.destChunk, 2, pa.destChunk);
        }
    }

    /** WaypointService-style safe standing fallback if destination carriage blocks were altered. */
    private static BlockPos findSafeArrivalSpot(ServerLevel level, BlockPos anchor, int offsetHint) {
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
