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
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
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
 * Airships between the third continent's cities (DESIGN-DOCUMENT §36f) and ferries between the fourth's harbours (§36m). A passenger walks up through the dock's hall,
 * over the gangway and sits down aboard; after a short countdown the ship leaves with everyone seated, and the fare is
 * taken then. Using a seat again while seated picks the next city it could fly to. The flight is {@link AirshipEntity}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AirshipService {
    private AirshipService() {}

    private static final int COUNTDOWN = 20 * 15, SEARCH_CHUNKS = 2600, NEAR = 170, HOME_AFTER = 20 * 40;
    /** Docks closer than this are the same city's. */
    private static final double MIN_TRIP = 600;

    private static final class Boarding {
        int route;
        long departAt = -1;
        boolean free;
    }

    private static final Map<String, Boarding> BOARDING = new HashMap<>();
    private static final Set<String> SEARCHING = new HashSet<>();
    /** When a dock was last seen without a ship. */
    private static final Map<String, Long> EMPTY_SINCE = new HashMap<>();

    private static String key(ServerLevel level, TrainStationLayout.LotGeom lot) {
        return level.dimension().location() + "|" + lot.centerX() + "|" + lot.centerZ();
    }

    private static String msg(net.minecraft.world.level.Level level, String key) {
        return "notice.projectzero." + AirshipDock.Kind.of(level).name + "." + key;
    }

    private static String seatId(TrainStationLayout.LotGeom lot) {
        return "airship:" + lot.centerX() + ":" + lot.centerZ();
    }

    // ------------------------------------------------------------------ docks and their flights

    private static @Nullable SettlementPlan.BuildingLot dockOf(SettlementPlan plan) {
        SettlementPlan.BuildingLot harbour = plan.firstLotOf(BuildingType.FERRY_DOCK);
        return harbour != null ? harbour : plan.firstLotOf(BuildingType.AIRSHIP_DOCK);
    }

    /** Called when a town is finalized: remembers its dock, if it has one. */
    public static void registerDock(ServerLevel level, TownSavedData.TownRecord town, SettlementPlan plan) {
        SettlementPlan.BuildingLot lot = dockOf(plan);
        if (lot == null || !Continent.isContinent(level)) return;
        AirshipSavedData.get(level).put(new AirshipSavedData.Dock(new AirshipSavedData.Stop(town.id(), town.name(), town.tier(),
                TrainStationLayout.LotGeom.fromLot(lot)), null));
    }

    private static AirshipSavedData.Stop stop(CivilizationStructure.EvaluatedSite site) {
        return new AirshipSavedData.Stop("worldgen_t" + site.tierNumber() + "_" + site.startChunk().x + "_" + site.startChunk().z,
                site.townName(), site.tierNumber(), TrainStationLayout.LotGeom.fromLot(dockOf(site.plan())));
    }

    private static @Nullable AirshipSavedData.Stop nearest(ServerLevel level, int tier, BlockPos from, List<AirshipSavedData.Stop> not) {
        CivilizationStructure.EvaluatedSite site = CivilizationSiteIndex.findNearestSite(level, tier, from, SEARCH_CHUNKS, plan -> {
            SettlementPlan.BuildingLot l = dockOf(plan);
            return l != null && Math.hypot(l.centerX() - from.getX(), l.centerZ() - from.getZ()) > MIN_TRIP
                    && not.stream().noneMatch(s -> s.lot().centerX() == l.centerX() && s.lot().centerZ() == l.centerZ());
        });
        return site == null ? null : stop(site);
    }

    /** The two nearest monastery cities and the nearest sky capital, nearest first. Slow: off the server thread. */
    private static List<AirshipSavedData.Stop> routes(ServerLevel level, BlockPos from) {
        if (AirshipDock.Kind.of(level) == AirshipDock.Kind.SEA) return ferryRoutes(level, from);
        List<AirshipSavedData.Stop> out = new ArrayList<>();
        for (int tier : new int[]{3, 3, 4}) {
            AirshipSavedData.Stop s = nearest(level, tier, from, out);
            if (s != null) out.add(s);
        }
        out.sort(java.util.Comparator.comparingDouble(s -> Math.hypot(s.lot().centerX() - from.getX(), s.lot().centerZ() - from.getZ())));
        return out;
    }

    /** The two nearest harbour towns, the nearest city and the nearest capital that deep water leads to, each with its course. */
    private static List<AirshipSavedData.Stop> ferryRoutes(ServerLevel level, BlockPos from) {
        SeaLanes.Ground ground = SeaLanes.ground(level);
        AirshipSavedData.Dock here = null;
        for (AirshipSavedData.Dock d : AirshipSavedData.get(level).all()) if (centre(d.stop().lot()).distSqr(from) < 100) here = d;
        List<AirshipSavedData.Stop> out = new ArrayList<>(), seen = new ArrayList<>();
        for (int tier : new int[]{2, 2, 3, 4}) for (int go = 0; go < 3; go++) {
            AirshipSavedData.Stop s = nearest(level, tier, from, seen);
            if (s == null) break;
            seen.add(s);
            if (here == null) {         // only looking for a harbour (/pz airship tp)
                out.add(s);
                break;
            }
            net.minecraft.world.phys.Vec3 a = FerryEntity.roads(level, here.stop().lot()), b = FerryEntity.roads(level, s.lot());
            int[] way = SeaLanes.course(com.projectzero.mobs.charybdis.MaelstromWaters.avoided(level, ground), (int) a.x, (int) a.z, (int) b.x, (int) b.z);
            if (way == null) continue;
            out.add(s.by(way));
            break;
        }
        out.sort(java.util.Comparator.comparingDouble(s -> Math.hypot(s.lot().centerX() - from.getX(), s.lot().centerZ() - from.getZ())));
        return out;
    }

    private static BlockPos centre(TrainStationLayout.LotGeom g) {
        return new BlockPos(g.centerX(), g.floorY(), g.centerZ());
    }

    private static void findRoutes(ServerLevel level, AirshipSavedData.Dock dock) {
        String key = key(level, dock.stop().lot());
        if (dock.routes() != null || !SEARCHING.add(key)) return;
        CompletableFuture.supplyAsync(() -> routes(level, centre(dock.stop().lot())), RailNetwork.planner())
                .whenComplete((found, ex) -> level.getServer().execute(() -> {
                    SEARCHING.remove(key);
                    if (ex != null) ProjectZero.LOGGER.warn("Airships: no flights worked out from {}", dock.stop().townName(), ex);
                    AirshipSavedData data = AirshipSavedData.get(level);
                    AirshipSavedData.Dock now = data.at(dock.stop().lot());
                    if (now != null) data.put(new AirshipSavedData.Dock(now.stop(), found == null ? List.of() : found));
                }));
    }

    /** A ship has come in: its dock is known from now on, also where nobody has walked through the city yet. */
    static void landed(ServerLevel level, AirshipSavedData.Stop at) {
        AirshipSavedData data = AirshipSavedData.get(level);
        if (data.at(at.lot()) == null) data.put(new AirshipSavedData.Dock(at, null));
        EMPTY_SINCE.remove(key(level, at.lot()));
    }

    static boolean boarding(ServerLevel level, TrainStationLayout.LotGeom lot) {
        return BOARDING.containsKey(key(level, lot));
    }

    // ------------------------------------------------------------------ boarding

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(ModBlocks.TRAIN_SEAT.get())) return;
        if (trySit(player, event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean trySit(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        for (AirshipSavedData.Dock d : AirshipSavedData.get(level).all()) {
            TrainStationLayout.LotGeom lot = d.stop().lot();
            if (centre(lot).distSqr(pos) > 70 * 70) continue;
            TrainConsist ship = AirshipDock.moored(level, lot);
            int seat = ship == null ? -1 : seatAt(ship, lot, pos);
            if (seat < 0) continue;
            Boarding b = BOARDING.computeIfAbsent(key(level, lot), k -> new Boarding());
            if (player.getVehicle() instanceof TrainSeatEntity own) {
                if (own.stationTownId().equals(seatId(lot))) next(level, d, b);
                else {
                    player.stopRiding();            // still in the seat they came in: from here on it is a new flight
                    SkyCraftEntity.sit(player, level, pos, AirshipDock.yaw(lot), seatId(lot), seat);
                    tell(player, d, b);
                }
                return true;
            }
            if (!level.getEntitiesOfClass(TrainSeatEntity.class, new AABB(pos)).isEmpty()) return true;
            if (!player.isCreative() && (!AssociationService.registered(player) || !AssociationService.hasLicense(player))) {
                SystemNotices.system(player, NoticeType.WARNING, Component.translatable("dialogue.projectzero.train.need_license"));
                return true;
            }
            SkyCraftEntity.sit(player, level, pos, AirshipDock.yaw(lot), seatId(lot), seat);
            findRoutes(level, d);
            tell(player, d, b);
            return true;
        }
        return false;
    }

    private static int seatAt(TrainConsist ship, TrainStationLayout.LotGeom lot, BlockPos pos) {
        for (int i = 0; i < ship.seats.size(); i++) {
            StationTemplate.Seat s = ship.seats.get(i);
            if (AirshipDock.world(lot, ship, s.x(), s.y(), s.z()).equals(pos)) return i;
        }
        return -1;
    }

    /** Where the ship is bound and what that costs, for one passenger. */
    private static void tell(ServerPlayer p, AirshipSavedData.Dock d, Boarding b) {
        List<AirshipSavedData.Stop> routes = d.routes();
        if (routes == null || routes.isEmpty()) return;
        AirshipSavedData.Stop to = routes.get(b.route % routes.size());
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable(msg(p.level(), "bound"), to.townName(), fare(p, d.stop(), to)));
        if (routes.size() > 1) SystemNotices.system(p, NoticeType.QUEST, Component.translatable(msg(p.level(), "can_change")));
    }

    private static void next(ServerLevel level, AirshipSavedData.Dock d, Boarding b) {
        if (d.routes() == null || d.routes().size() < 2) return;
        b.route = (b.route + 1) % d.routes().size();
        b.departAt = -1;
        for (ServerPlayer p : seated(level, d.stop().lot())) tell(p, d, b);
    }

    private static long fare(ServerPlayer p, AirshipSavedData.Stop from, AirshipSavedData.Stop to) {
        double far = Math.hypot(from.lot().centerX() - to.lot().centerX(), from.lot().centerZ() - to.lot().centerZ());
        return TrainRules.fare(from.tier(), to.tier(), far, AssociationService.registered(p) ? AssociationService.rank(p) : null);
    }

    private static @Nullable Component refusal(ServerPlayer p, AirshipSavedData.Stop from, AirshipSavedData.Stop to) {
        if (p.isCreative()) return null;
        if (!AssociationService.registered(p) || !AssociationService.hasLicense(p)) {
            return Component.translatable("dialogue.projectzero.train.need_license");
        }
        HunterRank rank = AssociationService.rank(p), need = TrainRules.requiredRank(from.tier(), to.tier());
        if (rank.ordinal() < need.ordinal()) return Component.translatable("dialogue.projectzero.train.rank_too_low", need.name(), rank.name());
        long fare = fare(p, from, to);
        return WalletService.balance(p) < fare ? Component.translatable("dialogue.projectzero.train.not_enough_marks", fare) : null;
    }

    private static List<ServerPlayer> seated(ServerLevel level, TrainStationLayout.LotGeom lot) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.getVehicle() instanceof TrainSeatEntity s && s.stationTownId().equals(seatId(lot))) l.add(p);
        }
        return l;
    }

    // ------------------------------------------------------------------ every tick

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || !Continent.isContinent(level)) return;
        AirshipEntity.tickAll(level);
        long now = level.getGameTime();
        if (!BOARDING.isEmpty()) {
            for (AirshipSavedData.Dock d : AirshipSavedData.get(level).all()) {
                Boarding b = BOARDING.get(key(level, d.stop().lot()));
                if (b != null && tickBoarding(level, d, b, now)) BOARDING.remove(key(level, d.stop().lot()));
            }
        }
        if (now % 40 == 11 && !level.players().isEmpty()) for (AirshipSavedData.Dock d : AirshipSavedData.get(level).all()) watch(level, d, now);
    }

    /** A dock somebody is near: its flights are worked out ahead of time, and an empty one gets a ship again. */
    private static void watch(ServerLevel level, AirshipSavedData.Dock d, long now) {
        TrainStationLayout.LotGeom lot = d.stop().lot();
        BlockPos c = centre(lot);
        if (level.players().stream().noneMatch(p -> p.blockPosition().distSqr(c) < NEAR * NEAR)) return;
        findRoutes(level, d);
        String key = key(level, lot);
        if (!AirshipDock.loaded(level, lot)) return;
        if (AirshipDock.moored(level, lot) != null || AirshipEntity.inbound(level, lot)) {
            EMPTY_SINCE.remove(key);
        } else if (now - EMPTY_SINCE.computeIfAbsent(key, k -> now) > HOME_AFTER) {
            EMPTY_SINCE.remove(key);
            AirshipEntity.comeHome(level, d.stop());
        }
    }

    /** True when nobody is waiting any more. */
    private static boolean tickBoarding(ServerLevel level, AirshipSavedData.Dock d, Boarding b, long now) {
        AirshipSavedData.Stop here = d.stop();
        List<ServerPlayer> riders = seated(level, here.lot());
        if (riders.isEmpty()) return true;
        List<AirshipSavedData.Stop> routes = d.routes();
        if (routes == null) {
            if (now % 40 == 0) for (ServerPlayer p : riders) p.displayClientMessage(Component.translatable(msg(level, "planning")), true);
            return false;
        }
        if (routes.isEmpty()) {
            for (ServerPlayer p : riders) {
                p.stopRiding();
                SystemNotices.system(p, NoticeType.WARNING, Component.translatable(msg(level, "no_route")));
            }
            return true;
        }
        AirshipSavedData.Stop to = routes.get(b.route % routes.size());
        if (!b.free && level.isThundering() && AirshipDock.Kind.of(level) == AirshipDock.Kind.SEA) {    // no ferry puts out in a storm
            b.departAt = -1;
            if (now % 40 == 0) for (ServerPlayer p : riders) p.displayClientMessage(Component.translatable(msg(level, "storm"), to.townName()), true);
            return false;
        }
        if (b.departAt < 0) b.departAt = now + (b.free ? 40 : COUNTDOWN);
        long left = b.departAt - now;
        if (left > 0) {
            if (left % 20 == 0) for (ServerPlayer p : riders) {
                p.displayClientMessage(Component.translatable(msg(level, "countdown"), to.townName(), fare(p, here, to), left / 20), true);
            }
            return false;
        }
        depart(level, here, to, riders, b.free);
        return true;
    }

    private static void depart(ServerLevel level, AirshipSavedData.Stop here, AirshipSavedData.Stop to, List<ServerPlayer> riders, boolean free) {
        TrainConsist ship = AirshipDock.moored(level, here.lot());
        if (ship == null) return;
        Map<ServerPlayer, Integer> going = new java.util.LinkedHashMap<>();
        for (ServerPlayer p : riders) {
            Component no = free ? null : refusal(p, here, to);
            int seat = p.getVehicle() instanceof TrainSeatEntity s ? s.seatNumber() - 1 : 0;
            if (no != null) {
                p.stopRiding();
                SystemNotices.system(p, NoticeType.WARNING, no);
            } else {
                going.put(p, seat);
            }
        }
        if (going.isEmpty()) return;
        int deck = AirshipDock.Kind.of(level).deck;
        // whoever only looked round the deck is put back on the pier before it goes
        BlockPos a = here.lot().toWorld(0, deck - 6, AirshipDock.PIER_END),
                b = here.lot().toWorld(AirshipDock.WIDTH - 1, deck + 40, AirshipDock.DEPTH - 1), pier = AirshipDock.pier(level, here.lot());
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, AABB.encapsulatingFullBlocks(a, b))) {
            if (!going.containsKey(p) && !p.isSpectator()) p.teleportTo(pier.getX() + 0.5, pier.getY(), pier.getZ() + 0.5);
        }
        for (ServerPlayer p : going.keySet()) p.stopRiding();
        AirshipEntity e = AirshipEntity.castOff(level, here.lot(), to);
        if (e == null) return;
        going.forEach((p, seat) -> {
            if (!free && !p.isCreative()) WalletService.charge(p, fare(p, here, to));
            e.take(p, seat);
            TrainService.walkingHint(p);
        });
        level.playSound(null, e.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6F, 0.8F);
    }

    // ------------------------------------------------------------------ leaving mid-flight

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) SkyCraftEntity.finishTrip(p);
    }

    /** Gone for good while aboard: nothing to go back to. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) SkyCraftEntity.tripOver(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.getVehicle() instanceof SkyCraftEntity ship) ship.drop(p);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (AirshipEntity e : AirshipEntity.ACTIVE) {
            for (net.minecraft.world.entity.Entity p : List.copyOf(e.getPassengers())) if (p instanceof ServerPlayer sp) e.drop(sp);
            e.discard();
        }
        AirshipEntity.ACTIVE.clear();
        BOARDING.clear();
        SEARCHING.clear();
        EMPTY_SINCE.clear();
    }

    // ------------------------------------------------------------------ op commands

    /**
     * {@code /pz airship tp}: to the pier of the nearest city with a dock. {@code /pz airship fly}: seats you in the ship
     * of the nearest known dock and leaves at once, with no fare or rank. {@code /pz ferry tp} and {@code /pz ferry sail}
     * are the same on the fourth continent.
     */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("airship")
                        .then(Commands.literal("tp").executes(ctx -> teleport(ctx.getSource())))
                        .then(Commands.literal("fly").executes(ctx -> fly(ctx.getSource()))))
                .then(Commands.literal("ferry")
                        .then(Commands.literal("tp").executes(ctx -> teleport(ctx.getSource())))
                        .then(Commands.literal("sail").executes(ctx -> fly(ctx.getSource())))));
    }

    private static int teleport(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getLevel();
        BlockPos from = player.blockPosition();
        src.sendSuccess(() -> Component.literal("Looking for the nearest town with a dock, this can take a minute..."), false);
        CompletableFuture.supplyAsync(() -> routes(level, from), RailNetwork.planner()).whenComplete((found, ex) -> level.getServer().execute(() -> {
            if (ex != null) ProjectZero.LOGGER.warn("Airship search failed", ex);
            if (found == null || found.isEmpty() || player.isRemoved()) {
                src.sendFailure(Component.literal("No town with a dock found."));
                return;
            }
            AirshipSavedData.Stop s = found.get(0);
            landed(level, s);
            BlockPos pier = AirshipDock.pier(level, s.lot());
            level.getChunk(pier);
            player.teleportTo(level, pier.getX() + 0.5, pier.getY(), pier.getZ() + 0.5, AirshipDock.yaw(s.lot()) - 90, 0.0F);
            src.sendSuccess(() -> Component.literal("Dock of " + s.townName() + "."), false);
        }));
        return 1;
    }

    private static int fly(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getLevel();
        AirshipSavedData.Dock best = null;
        for (AirshipSavedData.Dock d : AirshipSavedData.get(level).all()) {
            if (AirshipDock.moored(level, d.stop().lot()) == null) continue;
            if (best == null || centre(d.stop().lot()).distSqr(player.blockPosition()) < centre(best.stop().lot()).distSqr(player.blockPosition())) best = d;
        }
        if (best == null) {
            src.sendFailure(Component.literal("No ship lies at a dock near you. Use /pz airship tp or /pz ferry tp first."));
            return 0;
        }
        TrainStationLayout.LotGeom lot = best.stop().lot();
        TrainConsist ship = AirshipDock.moored(level, lot);
        StationTemplate.Seat s = ship.seats.get(0);
        player.stopRiding();
        SkyCraftEntity.sit(player, level, AirshipDock.world(lot, ship, s.x(), s.y(), s.z()), AirshipDock.yaw(lot), seatId(lot), 0);
        findRoutes(level, best);
        Boarding b = new Boarding();
        b.free = true;
        BOARDING.put(key(level, lot), b);
        return 1;
    }
}
