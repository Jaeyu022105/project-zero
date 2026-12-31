package com.projectzero.transport;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.continent.ContinentProgress;
import com.projectzero.continent.ContinentRules;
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
import com.projectzero.worldgen.rail.RailNetwork;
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
 * at departure, so getting up again costs nothing. An airport flies to the continents next to its own. The plane lands at
 * a capital only for passengers who have all been there; before that it comes down at the small {@link Airstrip} by a
 * hamlet, whose plane only flies home (§36f, owner 2026-12-26). A seated passenger who uses a seat again picks the next of
 * the places the plane can go. The flight itself is {@link FlightRide}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FlightService {
    private FlightService() {}

    public static final long FARE = 600L;
    /** Without the seals of §16g (gamerule continentSeals off) flying out needs this rank; flying back only a license. */
    public static final HunterRank OUTBOUND_RANK = HunterRank.C;
    private static final int COUNTDOWN_TICKS = 20 * 15;
    private static final int SEARCH_CHUNKS = 4000;

    /** A plane with somebody in it. {@code departAt} is -1 until its route is known. */
    private static final class Boarding {
        long departAt = -1;
        boolean free;
        /** Lands at the capital whoever is aboard. */
        boolean anywhere;
        /** Where this plane is bound for. */
        Way to;

        Boarding(Way to) {
            this.to = to;
        }
    }

    /** One of the places a plane can go: a continent's capital, or the strip by a hamlet there. */
    private record Way(int continent, boolean strip) {
        Component text() {
            return Component.translatable(strip ? "flight.projectzero.strip" : "flight.projectzero.capital",
                    Component.translatable("continent.projectzero." + continent));
        }
    }

    private static final Map<String, Boarding> BOARDING = new HashMap<>();
    /** Airports whose route is being worked out off the server thread, and those that turned out to have none. */
    private static final Set<String> SEARCHING = new HashSet<>(), NO_ROUTE = new HashSet<>();

    private static String key(ServerLevel level, AirportSavedData.Airport a) {
        return level.dimension().location() + "|" + a.townId();
    }

    private static String key(ServerLevel level, AirportSavedData.Airport a, Way to) {
        return key(level, a) + "|" + to.continent() + (to.strip() ? "s" : "");
    }

    /** The continents a plane flies to from here: the next one first, then the one before. */
    private static int[] neighbours(ServerLevel level) {
        int here = Continent.orFirst(level).number(), last = Continent.values().length;
        return here == 1 ? new int[]{2} : here == last ? new int[]{here - 1} : new int[]{here + 1, here - 1};
    }

    /** Where this plane can go with these passengers aboard, the best first. */
    private static List<Way> ways(ServerLevel level, AirportSavedData.Airport a, List<ServerPlayer> riders) {
        List<Way> l = new ArrayList<>();
        if (a.strip()) {
            for (AirportSavedData.Route r : a.routes()) l.add(new Way(r.continent(), r.strip()));
            return l;
        }
        for (int c : neighbours(level)) {
            if (known(riders, c)) l.add(new Way(c, false));
            l.add(new Way(c, true));
        }
        return l;
    }

    private static boolean known(List<ServerPlayer> riders, int continent) {
        for (ServerPlayer p : riders) if (!CapitalsVisited.has(p, continent)) return false;
        return true;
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
    static BlockPos lounge(AirportSavedData.Route at) {
        return at.strip() ? Airstrip.arrivals(at.lot()) : lounge(at.lot());
    }

    private static BlockPos lounge(TrainStationLayout.LotGeom lot) {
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
                known != null ? known.routes() : List.of()));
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
     * Works out where the plane of {@code a} lands: at the capital nearest the middle of the other continent, or at the
     * strip by the hamlet nearest it. Planning a capital takes seconds, so it runs off the server thread.
     */
    private static void findRoute(ServerLevel level, AirportSavedData.Airport a, Way to) {
        String key = key(level, a, to);
        if (a.to(to.continent(), to.strip()) != null || NO_ROUTE.contains(key) || !SEARCHING.add(key)) return;
        ServerLevel there = levelOf(level, to.continent());
        if (there == null || there == level) {
            SEARCHING.remove(key);
            NO_ROUTE.add(key);
            return;
        }
        CompletableFuture.supplyAsync(() -> to.strip() ? Airstrip.find(there) : nearestAirport(there, BlockPos.ZERO), RailNetwork.planner())
                .whenComplete((route, ex) -> level.getServer().execute(() -> {
                    SEARCHING.remove(key);
                    if (ex != null) ProjectZero.LOGGER.warn("Flights: no route worked out from {}", a.townName(), ex);
                    if (route == null) {
                        NO_ROUTE.add(key);
                        return;
                    }
                    AirportSavedData data = AirportSavedData.get(level);
                    AirportSavedData.Airport now = data.at(a.lot());
                    if (now != null) data.put(now.with(route));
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
        if (!Continent.isContinent(level)) return false;
        if (player.getVehicle() != null) return turnRound(player, level, pos);
        for (AirportSavedData.Airport a : AirportSavedData.get(level).all()) {
            int seat = seatAt(a.lot(), pos);
            if (seat < 0) continue;
            if (!level.getEntitiesOfClass(TrainSeatEntity.class, new net.minecraft.world.phys.AABB(pos)).isEmpty()) return true;
            Boarding b = BOARDING.get(key(level, a));
            List<Way> ways = ways(level, a, List.of(player));
            if (ways.isEmpty()) return true;
            Way to = b != null ? b.to : ways.get(0);
            Component refusal = refusal(player, level, a, to.continent(), company(level, a));
            if (refusal != null) {
                SystemNotices.system(player, NoticeType.WARNING, refusal);
                return true;
            }
            if (BorderControl.refuseSeat(player, level, a)) return true;
            sit(player, level, pos, a.lot(), seatId(a), seat);
            if (b == null) BOARDING.put(key(level, a), new Boarding(to));
            findRoute(level, a, to);
            SystemNotices.system(player, NoticeType.QUEST, BorderControl.hasPass(player, a)
                    ? Component.translatable("notice.projectzero.flight.boarded_pass", seat + 1) : Component.translatable("notice.projectzero.flight.boarded", seat + 1, FARE));
            if (to.strip()) {
                SystemNotices.system(player, NoticeType.QUEST, Component.translatable("notice.projectzero.flight.to_strip",
                        Component.translatable("continent.projectzero." + to.continent())));
            }
            if (ways.size() > 1) {
                SystemNotices.system(player, NoticeType.QUEST, Component.translatable("notice.projectzero.flight.can_turn", to.text()));
            }
            return true;
        }
        return false;
    }

    /** A seated passenger uses a seat of their plane: it is bound for the next of the places it can go from now on. */
    private static boolean turnRound(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!(player.getVehicle() instanceof TrainSeatEntity own)) return false;
        for (AirportSavedData.Airport a : AirportSavedData.get(level).all()) {
            if (!own.stationTownId().equals(seatId(a)) || seatAt(a.lot(), pos) < 0) continue;
            List<Way> ways = ways(level, a, seated(level, a));
            Boarding b = BOARDING.get(key(level, a));
            if (b == null || ways.size() < 2) return true;
            b.to = ways.get((ways.indexOf(b.to) + 1) % ways.size());
            b.departAt = -1;
            findRoute(level, a, b.to);
            for (ServerPlayer p : seated(level, a)) {
                SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.flight.turned", b.to.text()));
            }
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
    private static @Nullable Component refusal(ServerPlayer player, ServerLevel level, AirportSavedData.Airport from, int to, List<ServerPlayer> company) {
        if (player.isCreative()) return null;
        if (!AssociationService.registered(player) || !AssociationService.hasLicense(player)) {
            return Component.translatable("dialogue.projectzero.flight.need_license");
        }
        Component barred = barred(player, level, to, company);
        if (barred != null) return barred;
        // A boarding pass is paid for; without one the fare is taken in the plane, or the border officer steps in.
        if (!BorderControl.hasPass(player, from) && BorderControl.officer(level, from) == null && WalletService.balance(player) < FARE) return Component.translatable("dialogue.projectzero.train.not_enough_marks", FARE);
        return null;
    }

    /** What still keeps this player off the continent, whatever their money: the seal of the one before it (§16k), or a C rank where seals are off. */
    private static @Nullable Component barred(ServerPlayer player, ServerLevel level, int to, List<ServerPlayer> company) {
        if (to <= Continent.orFirst(level).number()) return null;
        if (level.getGameRules().getBoolean(ContinentRules.RULE_SEALS)) {
            if (ContinentProgress.open(player, to) || withSomebody(company, to)) return null;
            ContinentRules need = ContinentRules.byNumber(to - 1);
            int[] at = ContinentProgress.progress(player, need);
            return Component.translatable(need.bossTypes().isEmpty() ? "dialogue.projectzero.flight.need_seal_gates" : "dialogue.projectzero.flight.need_seal",
                    need.title(), at[0], at[1]);
        }
        HunterRank rank = AssociationService.rank(player);
        return rank.ordinal() >= OUTBOUND_RANK.ordinal() ? null
                : Component.translatable("dialogue.projectzero.flight.rank_too_low", OUTBOUND_RANK.name(), rank.name());
    }

    /** What an airport here would say to this player about flying to a continent, alone; null when they may. */
    public static @Nullable Component seal(ServerPlayer player, int to) { return barred(player, player.serverLevel(), to, List.of(player)); }

    /** A guest may fly along with somebody who has earned the way (§16i); the bosses there stay locked to them. */
    private static boolean withSomebody(List<ServerPlayer> company, int to) {
        for (ServerPlayer p : company) if (ContinentProgress.open(p, to)) return true;
        return false;
    }

    /** The players at this airport, who may fly together. */
    private static List<ServerPlayer> company(ServerLevel level, AirportSavedData.Airport a) {
        BlockPos plane = a.lot().toWorld(Airport.PLANE_X, 2, Airport.PLANE_Z);
        return level.getPlayers(p -> !p.isSpectator() && p.blockPosition().closerThan(plane, 96));
    }

    /** Why no plane from here takes this player, money aside, or null when one does. */
    static @Nullable Component mayNotFly(ServerPlayer player, ServerLevel level, AirportSavedData.Airport a) {
        if (player.isCreative()) return null;
        if (!AssociationService.registered(player) || !AssociationService.hasLicense(player)) {
            return Component.translatable("dialogue.projectzero.flight.need_license");
        }
        Component why = null;
        List<ServerPlayer> company = company(level, a);
        for (Way w : ways(level, a, List.of(player))) {
            Component barred = barred(player, level, w.continent(), company);
            if (barred == null) return null;
            why = barred;
        }
        return why;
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
        if (!b.to.strip() && !a.strip() && !b.anywhere && !known(riders, b.to.continent())) {
            // somebody sat down who has not been to that capital yet: they all go in by the strip
            b.to = new Way(b.to.continent(), true);
            b.departAt = -1;
            findRoute(level, a, b.to);
            for (ServerPlayer p : riders) SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.flight.turned", b.to.text()));
        }
        AirportSavedData.Route route = a.to(b.to.continent(), b.to.strip());
        if (route == null) {
            if (b.to.strip() && NO_ROUTE.contains(key(level, a, b.to))) {       // no level ground by any hamlet: the capital after all
                b.to = new Way(b.to.continent(), false);
                b.anywhere = true;
                findRoute(level, a, b.to);
                return false;
            }
            if (NO_ROUTE.contains(key(level, a, b.to))) {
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
                p.displayClientMessage(Component.translatable(route.strip() ? "notice.projectzero.flight.countdown_strip"
                        : "notice.projectzero.flight.countdown", route.townName(), Component.translatable("continent.projectzero." + route.continent()), left / 20), true);
            }
            return false;
        }
        List<ServerPlayer> flying = new ArrayList<>();
        for (ServerPlayer p : riders) {
            Component refusal = b.free ? null : refusal(p, level, a, b.to.continent(), riders);
            if (refusal != null) {
                p.stopRiding();
                SystemNotices.system(p, NoticeType.WARNING, refusal);
            } else {
                flying.add(p);
            }
        }
        if (flying.isEmpty()) return true;
        ServerLevel there = levelOf(level, route.continent());
        if (there == null || !FlightRide.start(level, a, route, there, flying)) {
            for (ServerPlayer p : flying) {
                p.stopRiding();
                SystemNotices.system(p, NoticeType.WARNING, Component.translatable("notice.projectzero.flight.no_route"));
            }
            return true;
        }
        for (ServerPlayer p : flying) if (!b.free && !p.isCreative() && !BorderControl.usePass(p, a)) WalletService.charge(p, FARE);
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
     * {@code /pz airport fly}: sits you in the nearest known plane and leaves at once, with no fare or rank;
     * a continent's number after it picks between two flights, and {@code capital} or {@code strip} where it lands there
     * (without either it goes where you may land by the rules).
     */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("airport")
                        .then(Commands.literal("tp").executes(ctx -> teleport(ctx.getSource())))
                        .then(Commands.literal("fly").executes(ctx -> fly(ctx.getSource(), 0, null))
                                .then(Commands.argument("continent", IntegerArgumentType.integer(1, Continent.values().length))
                                        .executes(ctx -> fly(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "continent"), null))
                                        .then(Commands.literal("capital").executes(ctx -> fly(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "continent"), false)))
                                        .then(Commands.literal("strip").executes(ctx -> fly(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "continent"), true)))))));
    }

    private static int teleport(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getLevel();
        BlockPos from = player.blockPosition();
        src.sendSuccess(() -> Component.literal("Looking for the nearest capital, this can take a minute..."), false);
        CompletableFuture.supplyAsync(() -> nearestAirport(level, from), RailNetwork.planner())
                .whenComplete((route, ex) -> level.getServer().execute(() -> {
                    if (ex != null) ProjectZero.LOGGER.warn("Airport search failed", ex);
                    if (route == null) {
                        src.sendFailure(Component.literal("No capital with an airport found on this continent."));
                        return;
                    }
                    remember(level, route, null);
                    if (player.isRemoved()) return;
                    BlockPos p = lounge(route);
                    level.getChunk(p.getX() >> 4, p.getZ() >> 4);
                    BlockPos safe = TrainService.findSafeArrivalSpot(level, p, 0);
                    player.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, player.getYRot(), 0.0F);
                    src.sendSuccess(() -> Component.literal("Airport of " + route.townName() + ". The plane is over the bridge."), false);
                }));
        return 1;
    }

    private static int fly(CommandSourceStack src, int to, @Nullable Boolean strip) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getLevel();
        AirportSavedData.Airport best = null;
        double bestD = 256.0 * 256.0;
        for (AirportSavedData.Airport a : AirportSavedData.get(level).all()) {
            double d = planeToWorld(a.lot(), 0, 0, 0).distSqr(player.blockPosition());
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
        List<Way> ways = new ArrayList<>(ways(level, best, List.of(player)));
        if (strip != null && !best.strip()) for (int c : neighbours(level)) ways.add(new Way(c, strip));
        Way bound = ways.stream().filter(w -> (to == 0 || w.continent() == to) && (strip == null || w.strip() == strip)).findFirst().orElse(null);
        if (bound == null) {
            src.sendFailure(Component.literal("No plane flies there from here."));
            return 0;
        }
        Boarding b = new Boarding(bound);
        b.free = true;
        b.anywhere = strip != null;
        BOARDING.put(key(level, best), b);
        NO_ROUTE.remove(key(level, best, bound));
        findRoute(level, best, bound);
        return 1;
    }

    /** Stores an airport found from afar before its town is finalized; {@code back} is where its plane should fly. */
    static void remember(ServerLevel level, AirportSavedData.Route found, @Nullable AirportSavedData.Route back) {
        AirportSavedData data = AirportSavedData.get(level);
        AirportSavedData.Airport known = data.at(found.lot());
        if (known == null) data.put(new AirportSavedData.Airport(found.townId(), found.townName(), found.lot(), List.of()).with(back));
        else if (back != null) data.put(known.with(back));
    }
}
