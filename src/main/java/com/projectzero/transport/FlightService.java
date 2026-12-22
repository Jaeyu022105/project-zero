package com.projectzero.transport;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.economy.WalletService;
import com.projectzero.registry.ModBlocks;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.civ.CivilizationSiteIndex;
import com.projectzero.worldgen.civ.CivilizationStructure;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.building.Airport;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Flights between the continents (DESIGN-DOCUMENT §16f, §16g, §36d). A passenger walks through the terminal and over
 * the bridge, sits down in the plane, and after a short countdown everyone seated takes off together: the fare is taken
 * at departure, so getting up again costs nothing. The flight itself is {@link FlightRide}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FlightService {
    private FlightService() {}

    public static final long FARE = 600L;
    /** Flying out to a further continent needs the rank that brings a hunter to the capital; flying back only a license. */
    // TODO(seals): §16g asks for the current continent's seal on the license; use it here once seals exist.
    public static final HunterRank OUTBOUND_RANK = HunterRank.C;
    private static final int COUNTDOWN_TICKS = 20 * 15;
    private static final int SEARCH_CHUNKS = 4000;

    /** A plane with somebody in it. {@code departAt} is -1 until its route is known. */
    private static final class Boarding {
        long departAt = -1;
        boolean free;
    }

    private static final Map<String, Boarding> BOARDING = new HashMap<>();
    /** Airports whose route is being worked out off the server thread, and those that turned out to have none. */
    private static final Set<String> SEARCHING = new HashSet<>(), NO_ROUTE = new HashSet<>();

    private static String key(ServerLevel level, AirportSavedData.Airport a) {
        return level.dimension().location() + "|" + a.townId();
    }

    private static String seatId(AirportSavedData.Airport a) {
        return "airport:" + a.townId();
    }

    // ------------------------------------------------------------------ geometry

    /** World position of a point of the plane standing on this airport. */
    static BlockPos planeToWorld(TrainStationLayout.LotGeom lot, int x, int y, int z) {
        return lot.toWorld(Airport.PLANE_X + x, y, Airport.PLANE_Z + z);
    }

    /** Where passengers are put if the plane is not there: the lounge end of the boarding bridge. */
    static BlockPos lounge(TrainStationLayout.LotGeom lot) {
        return lot.toWorld(Airport.PLANE_X + Airliner.DOOR_X0, Airliner.FLOOR + 1, 15);
    }

    private static int seatAt(TrainStationLayout.LotGeom lot, BlockPos pos) {
        int[] l = lot.toLocal(pos);
        Airliner.Seat at = new Airliner.Seat(l[0] - Airport.PLANE_X, l[1], l[2] - Airport.PLANE_Z);
        return Airliner.SEATS.indexOf(at);
    }

    // ------------------------------------------------------------------ registering airports and routes

    /** Called when a town is finalized: remembers its airport, if it has one. */
    public static void registerAirport(ServerLevel level, TownSavedData.TownRecord town, SettlementPlan plan) {
        SettlementPlan.BuildingLot lot = plan.firstLotOf(BuildingType.AIRPORT);
        if (lot == null || lot.width() != Airport.WIDTH || !Continent.isContinent(level)) return;
        AirportSavedData data = AirportSavedData.get(level);
        AirportSavedData.Airport known = data.byTown(town.id());
        data.put(new AirportSavedData.Airport(town.id(), town.name(), TrainStationLayout.LotGeom.fromLot(lot),
                known != null ? known.route() : null));
    }

    private static @Nullable AirportSavedData.Route nearestAirport(ServerLevel level, BlockPos from) {
        Continent continent = Continent.of(level);
        if (continent == null) return null;
        CivilizationStructure.EvaluatedSite site = CivilizationSiteIndex.findNearestSite(level, 4, from, SEARCH_CHUNKS, plan -> {
            SettlementPlan.BuildingLot l = plan.firstLotOf(BuildingType.AIRPORT);
            return l != null && l.width() == Airport.WIDTH;
        });
        if (site == null) return null;
        String id = "worldgen_t4_" + site.startChunk().x + "_" + site.startChunk().z;
        return new AirportSavedData.Route(continent.number(), id, site.townName(),
                TrainStationLayout.LotGeom.fromLot(site.plan().firstLotOf(BuildingType.AIRPORT)));
    }

    private static @Nullable ServerLevel levelOf(ServerLevel any, int continent) {
        Continent c = Continent.byNumber(continent);
        return c == null ? null : any.getServer().getLevel(c.dimension());
    }

    /**
     * Works out where the plane of {@code a} flies: the capital nearest the middle of the next continent (the last one
     * flies back to the first). Planning a capital takes seconds, so it runs off the server thread.
     */
    private static void findRoute(ServerLevel level, AirportSavedData.Airport a) {
        String key = key(level, a);
        if (a.route() != null || NO_ROUTE.contains(key) || !SEARCHING.add(key)) return;
        int here = Continent.orFirst(level).number();
        ServerLevel there = levelOf(level, here >= Continent.values().length ? 1 : here + 1);
        if (there == null || there == level) {
            SEARCHING.remove(key);
            NO_ROUTE.add(key);
            return;
        }
        CompletableFuture.supplyAsync(() -> nearestAirport(there, BlockPos.ZERO), net.minecraft.Util.backgroundExecutor())
                .whenComplete((route, ex) -> level.getServer().execute(() -> {
                    SEARCHING.remove(key);
                    if (ex != null) ProjectZero.LOGGER.warn("Flights: no route worked out from {}", a.townName(), ex);
                    if (route == null) {
                        NO_ROUTE.add(key);
                        return;
                    }
                    AirportSavedData data = AirportSavedData.get(level);
                    AirportSavedData.Airport now = data.at(a.lot());
                    if (now != null && now.route() == null) data.put(now.withRoute(route));
                }));
    }

    // ------------------------------------------------------------------ boarding

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(ModBlocks.TRAIN_SEAT.get())) return;
        // The click still reaches the server; without this the client also used what was in hand (the guide book opened).
        if (event.getLevel().isClientSide() && !event.getEntity().isShiftKeyDown()) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (trySit(player, event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean trySit(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (!Continent.isContinent(level) || player.getVehicle() != null) return false;
        for (AirportSavedData.Airport a : AirportSavedData.get(level).all()) {
            int seat = seatAt(a.lot(), pos);
            if (seat < 0) continue;
            if (!level.getEntitiesOfClass(TrainSeatEntity.class, new net.minecraft.world.phys.AABB(pos)).isEmpty()) return true;
            Component refusal = refusal(player, level, a);
            if (refusal != null) {
                SystemNotices.system(player, NoticeType.WARNING, refusal);
                return true;
            }
            sit(player, level, pos, a.lot(), seatId(a), seat);
            BOARDING.computeIfAbsent(key(level, a), k -> new Boarding());
            findRoute(level, a);
            SystemNotices.system(player, NoticeType.QUEST, Component.translatable("notice.projectzero.flight.boarded", seat + 1, FARE));
            return true;
        }
        return false;
    }

    static void sit(ServerPlayer player, ServerLevel level, BlockPos pos, TrainStationLayout.LotGeom lot, String id, int seat) {
        float yaw = lot.worldDir(Direction.EAST).toYRot();
        TrainSeatEntity e = TrainSeatEntity.createAt(level, pos, yaw, id, seat + 1);
        level.addFreshEntity(e);
        player.startRiding(e, true);
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
    }

    /** Why this player may not fly from here, or null. Money is checked again when the plane leaves. */
    private static @Nullable Component refusal(ServerPlayer player, ServerLevel level, AirportSavedData.Airport a) {
        if (player.isCreative()) return null;
        if (!AssociationService.registered(player) || !AssociationService.hasLicense(player)) {
            return Component.translatable("dialogue.projectzero.flight.need_license");
        }
        int here = Continent.orFirst(level).number();
        boolean outbound = a.route() != null ? a.route().continent() > here : here < Continent.values().length;
        HunterRank rank = AssociationService.rank(player);
        if (outbound && rank.ordinal() < OUTBOUND_RANK.ordinal()) {
            return Component.translatable("dialogue.projectzero.flight.rank_too_low", OUTBOUND_RANK.name(), rank.name());
        }
        if (WalletService.balance(player) < FARE) return Component.translatable("dialogue.projectzero.train.not_enough_marks", FARE);
        return null;
    }

    private static List<ServerPlayer> seated(ServerLevel level, AirportSavedData.Airport a) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.getVehicle() instanceof TrainSeatEntity s && s.stationTownId().equals(seatId(a))) l.add(p);
        }
        return l;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level)) return;
        if (level.dimension() == net.minecraft.world.level.Level.OVERWORLD) FlightRide.tick(level.getServer());
        if (BOARDING.isEmpty() || !Continent.isContinent(level)) return;
        for (AirportSavedData.Airport a : AirportSavedData.get(level).all()) {
            Boarding b = BOARDING.get(key(level, a));
            if (b != null && tickBoarding(level, a, b)) BOARDING.remove(key(level, a));
        }
    }

    /** True when nobody is waiting any more. */
    private static boolean tickBoarding(ServerLevel level, AirportSavedData.Airport a, Boarding b) {
        List<ServerPlayer> riders = seated(level, a);
        if (riders.isEmpty()) return true;
        long now = level.getGameTime();
        if (a.route() == null) {
            if (NO_ROUTE.contains(key(level, a))) {
                for (ServerPlayer p : riders) {
                    p.stopRiding();
                    SystemNotices.system(p, NoticeType.WARNING, Component.translatable("notice.projectzero.flight.no_route"));
                }
                return true;
            }
            if (now % 40 == 0) for (ServerPlayer p : riders) {
                p.displayClientMessage(Component.translatable("notice.projectzero.flight.planning"), true);
            }
            return false;
        }
        if (b.departAt < 0) b.departAt = now + (b.free ? 40 : COUNTDOWN_TICKS);
        long left = b.departAt - now;
        if (left > 0) {
            if (left % 20 == 0) for (ServerPlayer p : riders) {
                p.displayClientMessage(Component.translatable("notice.projectzero.flight.countdown", a.route().townName(),
                        Component.translatable("continent.projectzero." + a.route().continent()), left / 20), true);
            }
            return false;
        }
        List<ServerPlayer> flying = new ArrayList<>();
        for (ServerPlayer p : riders) {
            Component refusal = b.free ? null : refusal(p, level, a);
            if (refusal != null) {
                p.stopRiding();
                SystemNotices.system(p, NoticeType.WARNING, refusal);
            } else {
                flying.add(p);
            }
        }
        if (flying.isEmpty()) return true;
        ServerLevel there = levelOf(level, a.route().continent());
        if (there == null || !FlightRide.start(level, a, there, flying)) {
            for (ServerPlayer p : flying) {
                p.stopRiding();
                SystemNotices.system(p, NoticeType.WARNING, Component.translatable("notice.projectzero.flight.no_route"));
            }
            return true;
        }
        for (ServerPlayer p : flying) if (!b.free && !p.isCreative()) WalletService.charge(p, FARE);
        level.playSound(null, planeToWorld(a.lot(), 0, 6, 0), SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT, 1.0F, 0.6F);
        return true;
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        FlightRide.shutDown(event.getServer());
        BOARDING.clear();
        SEARCHING.clear();
        NO_ROUTE.clear();
    }

    // ------------------------------------------------------------------ op commands

    /**
     * {@code /pz airport tp}: to the lounge of the nearest capital's airport on this continent.
     * {@code /pz airport fly}: sits you in the nearest known plane and leaves at once, with no fare or rank.
     */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("airport")
                        .then(Commands.literal("tp").executes(ctx -> teleport(ctx.getSource())))
                        .then(Commands.literal("fly").executes(ctx -> fly(ctx.getSource())))));
    }

    private static int teleport(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getLevel();
        BlockPos from = player.blockPosition();
        src.sendSuccess(() -> Component.literal("Looking for the nearest capital, this can take a minute..."), false);
        CompletableFuture.supplyAsync(() -> nearestAirport(level, from), net.minecraft.Util.backgroundExecutor())
                .whenComplete((route, ex) -> level.getServer().execute(() -> {
                    if (ex != null) ProjectZero.LOGGER.warn("Airport search failed", ex);
                    if (route == null) {
                        src.sendFailure(Component.literal("No capital with an airport found on this continent."));
                        return;
                    }
                    remember(level, route, null);
                    if (player.isRemoved()) return;
                    BlockPos p = lounge(route.lot());
                    level.getChunk(p.getX() >> 4, p.getZ() >> 4);
                    BlockPos safe = TrainService.findSafeArrivalSpot(level, p, 0);
                    player.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, player.getYRot(), 0.0F);
                    src.sendSuccess(() -> Component.literal("Airport of " + route.townName() + ". The plane is over the bridge."), false);
                }));
        return 1;
    }

    private static int fly(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getLevel();
        AirportSavedData.Airport best = null;
        double bestD = 256.0 * 256.0;
        for (AirportSavedData.Airport a : AirportSavedData.get(level).all()) {
            double d = lounge(a.lot()).distSqr(player.blockPosition());
            if (d < bestD) {
                bestD = d;
                best = a;
            }
        }
        if (best == null) {
            src.sendFailure(Component.literal("No airport within 256 blocks. Use /pz airport tp first."));
            return 0;
        }
        if (player.getVehicle() != null) player.stopRiding();
        Airliner.Seat s = Airliner.SEATS.get(0);
        BlockPos at = planeToWorld(best.lot(), s.x(), s.y(), s.z());
        player.teleportTo(level, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, player.getYRot(), 0.0F);
        sit(player, level, at, best.lot(), seatId(best), 0);
        BOARDING.computeIfAbsent(key(level, best), k -> new Boarding()).free = true;
        NO_ROUTE.remove(key(level, best));
        findRoute(level, best);
        return 1;
    }

    /** Stores an airport found from afar before its town is finalized; {@code back} is where its plane should fly. */
    static void remember(ServerLevel level, AirportSavedData.Route found, @Nullable AirportSavedData.Route back) {
        AirportSavedData data = AirportSavedData.get(level);
        AirportSavedData.Airport known = data.at(found.lot());
        if (known == null) data.put(new AirportSavedData.Airport(found.townId(), found.townName(), found.lot(), back));
        else if (known.route() == null && back != null) data.put(known.withRoute(back));
    }
}
