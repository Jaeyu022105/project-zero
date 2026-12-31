package com.projectzero.land;

import com.projectzero.ProjectZero;
import com.projectzero.economy.WalletService;
import com.projectzero.network.LandPackets;
import com.projectzero.network.ModNetwork;
import com.projectzero.npc.schedule.NpcFooting;
import com.projectzero.npc.schedule.NpcPlaces;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.waypoints.WaypointSavedData;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.CivCrafts;
import com.projectzero.worldgen.town.TownJob;
import com.projectzero.worldgen.town.TownSavedData;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Land and flats for sale in every town (DESIGN-DOCUMENT §16e). The survey runs a little at a time while somebody is
 * near a town, over the land as it stands, so it also serves towns of worlds made before there were realtors; it puts
 * up the stalls, places their keepers and marks the plots.
 */
public final class LandService {
    private LandService() {}

    /** Towns whose plan is being worked out for their halls (once per server run). */
    private static final Set<String> ASKED = new HashSet<>();

    public static void clear() { ASKED.clear(); }

    // ---------------------------------------------------------------- the survey

    /** Called when a town is finished: its plan is at hand, so note the halls and flats now. */
    public static void onTownBuilt(ServerLevel level, TownSavedData.TownRecord town, SettlementPlan plan) {
        TownLand land = LandData.get(level).town(town.id());
        readPlan(land, plan);
        LandData.get(level).setDirty();
    }

    private static void readPlan(TownLand land, SettlementPlan plan) {
        land.palette = plan.palette().id();
        land.auctions.clear();
        land.arenas.clear();
        land.flats.clear();
        List<int[]> flats = new ArrayList<>();
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            int w = lot.width(), d = lot.depth();
            switch (lot.type()) {
                case AUCTION_HOUSE -> land.auctions.add(lot.toWorld(w / 2, 1, d - 4).immutable());
                case ARENA -> {
                    int field = Math.max(8, Math.min(w / 2, d / 2) - 10);
                    land.arenas.add(new TownLand.Arena(lot.toWorld(w / 2, 1, d / 2).immutable(), field,
                            lot.toWorld(w / 2 + 2, 1, d / 2 - field - 2).immutable(), lot.facing().get2DDataValue()));
                }
                case TENEMENT, APARTMENT_BLOCK -> {
                    BlockPos a = lot.toWorld(0, 0, 1), b = lot.toWorld(w - 1, 0, d - 1);
                    flats.add(new int[]{Math.min(a.getX(), b.getX()), lot.floorY(), Math.min(a.getZ(), b.getZ()),
                            Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ()), lot.type() == BuildingType.APARTMENT_BLOCK ? 1 : 0});
                }
                default -> { }
            }
        }
        BlockPos sq = plan.squareCenter;
        flats.sort(Comparator.comparingDouble(f -> Math.hypot(f[0] - sq.getX(), f[2] - sq.getZ())));
        // every third house, so the flats lie in different streets; the rest as spares
        for (int i = 0; i < flats.size() && land.flats.size() < LandRules.MAX_APARTMENTS * 3; i++) if (i % 3 == 0) land.flats.add(flats.get(i));
        land.hallsKnown = true;
    }

    /** A little work on each town somebody is near. */
    public static void tick(ServerLevel level) {
        if (level.players().isEmpty() || !Continent.isContinent(level)) return;
        LandData data = null;
        for (TownSavedData.TownRecord town : TownSavedData.get(level).all()) {
            int reach = town.radius() + 96;
            boolean near = false;
            for (ServerPlayer p : level.players()) {
                if (Math.abs(p.getX() - town.center().getX()) < reach && Math.abs(p.getZ() - town.center().getZ()) < reach) near = true;
            }
            if (!near) continue;
            if (data == null) data = LandData.get(level);
            survey(level, data, town, data.town(town.id()));
        }
    }

    private static void survey(ServerLevel level, LandData data, TownSavedData.TownRecord town, TownLand land) {
        long t = level.getGameTime();
        if (!land.hallsKnown && t % 20 == 0) findHalls(level, data, town, land);
        if (!stallsDone(level, town, land)) stalls(level, data, town, land);
        else if (!land.surveyed) for (int i = 0; i < LandRules.SURVEY_PER_TICK && !land.surveyed; i++) surveyOne(level, data, town, land);
        if (t % 20 == 0) {
            staff(level, data, town, land);
            if (!land.flats.isEmpty()) flat(level, data, town, land);
            markPlots(level, data, town);
        }
    }

    private static void surveyOne(ServerLevel level, LandData data, TownSavedData.TownRecord town, TownLand land) {
        int[] s = PlotSurvey.spot(land.cursor);
        int step = LandRules.SURVEY_STEP;
        if (s[2] * step > town.radius() + LandRules.OUTSKIRTS) {
            // round again for the spots nobody was near enough to
            if (land.looked.nextClearBit(0) < land.cursor) {
                land.cursor = 0;
                return;
            }
            land.surveyed = true;
            land.looked.clear();
            data.setDirty();
            ProjectZero.LOGGER.info("Land survey of {}: {} plots, {} flats", town.name(),
                    data.in(town.id()).stream().filter(p -> p.kind == Plot.Kind.LAND).count(),
                    data.in(town.id()).stream().filter(p -> p.kind == Plot.Kind.APARTMENT).count());
            return;
        }
        if (land.looked.get(land.cursor)) {
            land.cursor++;
            return;
        }
        int cx = town.center().getX() + s[0] * step, cz = town.center().getZ() + s[1] * step;
        int[] have = new int[LandRules.PLOT_SIZES.length];
        for (Plot p : data.in(town.id())) if (p.kind == Plot.Kind.LAND) for (int i = 0; i < have.length; i++) if (p.width() == LandRules.PLOT_SIZES[i]) have[i]++;
        boolean full = true;
        for (int i = 0; i < have.length; i++) {
            if (have[i] >= LandRules.plotCount(town.tier(), i)) continue;
            full = false;
            int size = LandRules.PLOT_SIZES[i];
            if (s[2] * step - size / 2 < LandRules.SQUARE_KEEP) continue;
            int x0 = cx - size / 2, z0 = cz - size / 2;
            int y = PlotSurvey.look(level, data, x0, z0, size);
            if (y == PlotSurvey.UNLOADED) {
                land.cursor++;
                return;
            }
            if (y == PlotSurvey.UNFIT || inPark(level, x0, z0, size) || onRailway(level, cx, cz, size)) continue;
            Plot p = new Plot(data.takeId(), town.id(), town.name(), town.tier(), Plot.Kind.LAND,
                    new BoundingBox(x0, level.getMinBuildHeight(), z0, x0 + size - 1, level.getMaxBuildHeight(), z0 + size - 1),
                    y, LandRules.plotPrice(town.tier(), size * size));
            data.add(p);
            break;
        }
        land.looked.set(land.cursor++);
        if (full) land.surveyed = true;
        data.setDirty();
    }

    /** Parks, gardens and yards of the town stay the town's, when its plan is still at hand to tell. */
    private static boolean inPark(ServerLevel level, int x0, int z0, int size) {
        SettlementPlan plan = SettlementPlanner.findCachedPlanCovering(Continent.orFirst(level), x0 + size / 2, z0 + size / 2);
        if (plan == null) return false;
        for (int x = x0; x < x0 + size; x += 3) for (int z = z0; z < z0 + size; z += 3) if (plan.tileAt(x, z) != SettlementPlan.TILE_NONE) return true;
        BoundingBox b = new BoundingBox(x0, -64, z0, x0 + size - 1, 400, z0 + size - 1);
        for (SettlementPlan.BuildingLot lot : plan.lots) if (lot.worldBounds().intersects(b)) return true;
        return false;
    }

    private static boolean onRailway(ServerLevel level, int cx, int cz, int size) {
        return !RailNetwork.known(level, cx >> 4, cz >> 4).isEmpty() && !RailNetwork.clearOfLines(level, new BlockPos(cx, 64, cz), size / 2 + 14);
    }

    // ---------------------------------------------------------------- stalls and keepers

    private static boolean stallsDone(ServerLevel level, TownSavedData.TownRecord town, TownLand land) {
        return land.stallTries >= STALL_SPOTS || land.stalls[0] != 0 && (town.tier() < 2 || land.stalls[1] != 0);
    }

    private static final int STALL_SPOTS = 1200;

    private static void stalls(ServerLevel level, LandData data, TownSavedData.TownRecord town, TownLand land) {
        for (int i = 0; i < 6; i++) {
            int[] s = PlotSurvey.spot(land.stallTries);
            int x = town.center().getX() + s[0] * 4, z = town.center().getZ() + s[1] * 4;
            if (!level.hasChunksAt(x - 12, z - 12, x + 12, z + 12)) return;
            land.stallTries++;
            data.setDirty();
            // the crystal in the middle of the square keeps its room
            if (s[2] * 4 < 12 || stallsDone(level, town, land)) continue;
            int which = land.stalls[0] == 0 ? 0 : 1;
            if (which == 1 && land.stall(0).closerToCenterThan(new BlockPos(x, land.stall(0).getY(), z).getCenter(), 14)) continue;
            BlockPos ground = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            if (Math.abs(ground.getY() - town.center().getY()) > 12) continue;
            Direction f = Stalls.roomAt(level, data, ground, town.center());
            if (f == null) continue;
            Stalls.build(level, ground, f, BiomeCivPalette.byId(palette(level, town, land)), which);
            land.stalls[which] = ground.asLong();
            land.stallFacing[which] = f.get2DDataValue();
        }
    }

    /** The town's building style; of old towns without a known plan, that of its land. */
    public static String palette(ServerLevel level, TownSavedData.TownRecord town, TownLand land) {
        if (!land.palette.isEmpty()) return land.palette;
        return BiomeCivPalette.idForBiome(level.getBiome(town.center()));
    }

    private static void staff(ServerLevel level, LandData data, TownSavedData.TownRecord town, TownLand land) {
        if (stallsDone(level, town, land)) {
            for (int i = 0; i < (town.tier() < 2 ? 1 : 2); i++) {
                if ((land.staffed & 1 << i) != 0) continue;
                BlockPos stall = land.stall(i);
                // no room for a stall anywhere: they stand on the square
                BlockPos a = stall != null ? Stalls.keeper(stall, land.stallFacing[i], 0) : town.center().offset(9 + i * 3, 1, 9);
                BlockPos b = stall != null ? Stalls.keeper(stall, land.stallFacing[i], 1) : town.center().offset(9 + i * 3, 1, 11);
                if (!level.isLoaded(a) || !level.isLoaded(b)) continue;
                float yaw = stall != null ? Direction.from2DDataValue(land.stallFacing[i]).toYRot() : 0;
                keeper(level, town.id(), i == 0 ? TownJob.REALTOR : TownJob.CURIO_DEALER, a, yaw);
                TownJob second = i == 0 ? TownJob.BUILDER : CivCrafts.jobOf(Continent.orFirst(level));
                if (second != null) keeper(level, town.id(), second, b, yaw);
                land.staffed |= 1 << i;
                data.setDirty();
            }
        }
        if (land.hallsKnown && !land.hallsStaffed) {
            for (BlockPos p : land.auctions) if (!level.isLoaded(p)) return;
            for (TownLand.Arena a : land.arenas) if (!level.isLoaded(a.master())) return;
            // one auctioneer a hall, looking to the street door
            for (BlockPos p : land.auctions) keeper(level, town.id(), TownJob.AUCTIONEER, p, 0);
            for (TownLand.Arena a : land.arenas) keeper(level, town.id(), TownJob.ARENA_MASTER, a.master(), Direction.from2DDataValue(a.facing()).toYRot());
            land.hallsStaffed = true;
            data.setDirty();
        }
    }

    private static void keeper(ServerLevel level, String townId, TownJob job, BlockPos at, float yaw) {
        TownsfolkEntity npc = ModEntities.TOWNSFOLK.get().create(level);
        if (npc == null) return;
        BlockPos stand = NpcFooting.standable(level, at) ? at : NpcFooting.nearestStandable(level, at, 6);
        if (stand == null) stand = at;
        npc.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, yaw, 0);
        npc.setYBodyRot(yaw);
        npc.setYHeadRot(yaw);
        npc.setVariant(level.random.nextInt(3));
        NpcPlaces places = new NpcPlaces(townId, stand, stand, stand, stand, null, yaw);
        npc.assignJobAndPlaces(job, places);
        TownSavedData.get(level).saveNpcPlaces(npc.getUUID(), places);
        level.addFreshEntity(npc);
    }

    // ---------------------------------------------------------------- halls and flats

    /** A town of an older world: its plan follows from the seed, but takes long to work out, so off this thread. */
    private static void findHalls(ServerLevel level, LandData data, TownSavedData.TownRecord town, TownLand land) {
        SettlementPlan cached = SettlementPlanner.findCachedPlanCovering(Continent.orFirst(level), town.center().getX(), town.center().getZ());
        if (cached != null && cached.squareCenter.closerThan(town.center(), 48)) {
            readPlan(land, cached);
            data.setDirty();
            return;
        }
        if (town.tier() < 3 || town.spawnTown()) {
            land.hallsKnown = true;
            data.setDirty();
            return;
        }
        if (!ASKED.add(level.dimension().location() + "/" + town.id())) return;
        BlockPos c = town.center();
        RailNetwork.planner().execute(() -> {
            try {
                RailNetwork.Town t = RailNetwork.nearestTown(level, town.tier(), c.getX(), c.getZ(), 0, town.radius() + 160);
                SettlementPlan plan = t == null ? null : RailNetwork.planned(level, t).map(s -> s.plan()).orElse(null);
                level.getServer().execute(() -> {
                    if (plan != null && plan.squareCenter.closerThan(c, 48)) readPlan(land, plan);
                    else land.hallsKnown = true; // built by command: nothing to go by
                    LandData.get(level).setDirty();
                });
            } catch (Exception e) {
                ProjectZero.LOGGER.warn("Land survey: no plan for {}", town.name(), e);
            }
        });
    }

    /** Looks at one house for a flat under its roof. */
    private static void flat(ServerLevel level, LandData data, TownSavedData.TownRecord town, TownLand land) {
        long have = data.in(town.id()).stream().filter(p -> p.kind == Plot.Kind.APARTMENT).count();
        if (have >= LandRules.MAX_APARTMENTS || town.tier() < 3) {
            land.flats.clear();
            data.setDirty();
            return;
        }
        for (int i = 0; i < land.flats.size(); i++) {
            int[] f = land.flats.get(i);
            if (!level.hasChunksAt(f[0], f[2], f[3], f[4])) continue;
            land.flats.remove(i);
            data.setDirty();
            int storey = topFlat(level, f);
            if (storey < 2) return;
            int y = f[1] + storey * 4;
            data.add(new Plot(data.takeId(), town.id(), town.name(), town.tier(), Plot.Kind.APARTMENT,
                    new BoundingBox(f[0], y, f[2], f[3], y + 4, f[4]), y,
                    LandRules.apartmentPrice(town.tier(), (f[3] - f[0] - 1) * (f[4] - f[2] - 1))));
            return;
        }
    }

    /** The highest storey with a floor to stand on (and, in a modern block, a ceiling: above that is the roof). */
    private static int topFlat(ServerLevel level, int[] f) {
        for (int k = 8; k >= 2; k--) {
            int floor = 0, open = 0, ceiling = 0, n = 0;
            for (int x = f[0] + 2; x <= f[3] - 2; x += 2) {
                for (int z = f[2] + 2; z <= f[4] - 2; z += 2) {
                    BlockPos p = new BlockPos(x, f[1] + k * 4, z);
                    n++;
                    if (level.getBlockState(p).isCollisionShapeFullBlock(level, p)) floor++;
                    if (!level.getBlockState(p.above(2)).isCollisionShapeFullBlock(level, p.above(2))) open++;
                    if (level.getBlockState(p.above(4)).isCollisionShapeFullBlock(level, p.above(4))) ceiling++;
                }
            }
            if (floor * 10 >= n * 7 && open * 10 >= n * 7 && (f[5] == 0 || ceiling * 10 >= n * 7)) return k;
        }
        return -1;
    }

    // ---------------------------------------------------------------- stakes and signs

    private static void markPlots(ServerLevel level, LandData data, TownSavedData.TownRecord town) {
        for (Plot p : data.in(town.id())) {
            if (p.marked || p.kind != Plot.Kind.LAND || !level.hasChunksAt(p.box.minX(), p.box.minZ(), p.box.maxX(), p.box.maxZ())) continue;
            stakes(level, p, false);
            p.marked = true;
            data.setDirty();
            return;
        }
    }

    /** Four corner stakes with a ribbon, red for sale and blue for sold, and between two of them the sale sign. */
    private static void stakes(ServerLevel level, Plot p, boolean sold) {
        BoundingBox b = p.box;
        int[][] corners = {{b.minX(), b.minZ()}, {b.maxX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.maxZ()}};
        for (int[] c : corners) stake(level, c[0], c[1], sold, false);
        stake(level, (b.minX() + b.maxX()) / 2, b.minZ(), sold, !sold);
        stake(level, (b.minX() + b.maxX()) / 2, b.maxZ(), sold, !sold);
    }

    private static void stake(ServerLevel level, int x, int z, boolean sold, boolean board) {
        BlockPos g = new BlockPos(x, PlotSurvey.ground(level, x, z), z);
        // a stake that already stands is the top of its column
        if (level.getBlockState(g).is(ModBlocks.PLOT_STAKE.get())) g = g.below();
        BlockPos p = g.above();
        BlockState there = level.getBlockState(p);
        if (g.getY() < level.getMinBuildHeight() || !PlotSurvey.firm(level, g)) return;
        if (!there.is(ModBlocks.PLOT_STAKE.get()) && !PlotSurvey.grown(there) && !there.isAir()) return;
        level.setBlock(p, ModBlocks.PLOT_STAKE.get().defaultBlockState().setValue(PlotStakeBlock.SOLD, sold).setValue(PlotStakeBlock.BOARD, board), Block.UPDATE_ALL);
    }

    // ---------------------------------------------------------------- buying and selling

    /** What the realtor answers. The caller has checked that the player is at the desk. */
    public static Component buy(ServerPlayer player, Plot p) {
        ServerLevel level = player.serverLevel();
        LandData data = LandData.get(level);
        if (data.plot(p.id) != p || p.owner != null) return Component.translatable("land.projectzero.sold_already");
        if (data.of(player.getUUID()).size() >= LandRules.MAX_PLOTS_OWNED) return Component.translatable("land.projectzero.too_many", LandRules.MAX_PLOTS_OWNED);
        if (!WalletService.charge(player, p.price)) return Component.translatable("land.projectzero.poor", p.price);
        p.owner = player.getUUID();
        p.ownerName = player.getGameProfile().getName();
        data.setDirty();
        if (p.kind == Plot.Kind.APARTMENT) moveIn(level, p, player);
        else if (level.hasChunksAt(p.box.minX(), p.box.minZ(), p.box.maxX(), p.box.maxZ())) stakes(level, p, true);
        syncTown(level, p.townId);
        com.projectzero.ui.SystemNotices.system(player, com.projectzero.ui.NoticeType.ITEM,
                Component.translatable("land.projectzero.bought", name(p), p.townName));
        return Component.translatable(p.kind == Plot.Kind.LAND ? "land.projectzero.bought.land" : "land.projectzero.bought.flat");
    }

    public static Component sell(ServerPlayer player, Plot p) {
        if (!player.getUUID().equals(p.owner)) return Component.translatable("land.projectzero.not_yours");
        ServerLevel level = player.serverLevel();
        for (var site : LandData.get(level).sites.values()) if (site.box().intersects(p.box)) return Component.translatable("land.projectzero.site_open");
        long paid = LandRules.sellBack(p.price);
        p.owner = null;
        p.ownerName = "";
        LandData.get(level).setDirty();
        WalletService.pay(player, paid);
        if (p.kind == Plot.Kind.LAND && level.hasChunksAt(p.box.minX(), p.box.minZ(), p.box.maxX(), p.box.maxZ())) stakes(level, p, false);
        syncTown(level, p.townId);
        return Component.translatable("land.projectzero.sold_back", paid);
    }

    /** The flat gets its waypoint stone, and a tenant who sleeps there finds another bed. */
    private static void moveIn(ServerLevel level, Plot p, ServerPlayer owner) {
        BoundingBox b = p.box;
        for (TownsfolkEntity f : level.getEntitiesOfClass(TownsfolkEntity.class, new net.minecraft.world.phys.AABB(p.center()).inflate(160))) {
            BlockPos home = f.npcPlaces().home();
            if (home != null && b.isInside(home)) {
                f.npcPlaces().setHome(f.npcPlaces().leisureSpot() != null ? f.npcPlaces().leisureSpot() : f.npcPlaces().workplace());
                TownSavedData.get(level).saveNpcPlaces(f.getUUID(), f.npcPlaces());
            }
        }
        if (!level.hasChunksAt(b.minX(), b.minZ(), b.maxX(), b.maxZ())) return;
        BlockPos best = null;
        double far = -1;
        for (int x = b.minX() + 1; x < b.maxX(); x++) {
            for (int z = b.minZ() + 1; z < b.maxZ(); z++) {
                BlockPos q = new BlockPos(x, p.groundY + 1, z);
                if (level.getBlockState(q).is(ModBlocks.WAYPOINT_STONE.get())) return;
                // a corner spot with a floor under it, not where the ladder or stairs come up
                if (!level.getBlockState(q).isAir() || !level.getBlockState(q.above()).isAir() || !level.getBlockState(q.below()).isCollisionShapeFullBlock(level, q.below())) continue;
                double d = q.distToCenterSqr(p.center().getCenter());
                if (d > far) {
                    far = d;
                    best = q;
                }
            }
        }
        if (best == null) return;
        level.setBlock(best, ModBlocks.WAYPOINT_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
        WaypointSavedData.get(level).add(best, Component.translatable("land.projectzero.waypoint.flat", p.ownerName, p.townName).getString(), owner.getUUID());
    }

    public static Component name(Plot p) {
        return Component.translatable(p.kind == Plot.Kind.LAND ? "land.projectzero.plot" : "land.projectzero.flat", p.id, p.width(), p.depth());
    }

    // ---------------------------------------------------------------- who may do what

    /** Whether a player may build and open things here: anywhere but on somebody else's land. */
    public static boolean mayUse(Player player, ServerLevel level, BlockPos pos) {
        Plot p = LandData.get(level).plotAt(pos);
        return p == null || p.owner == null || mayUse(player, level, p);
    }

    public static boolean mayUse(Player player, ServerLevel level, Plot p) {
        return player.getUUID().equals(p.owner) || player.isCreative() && player.hasPermissions(2)
                || p.owner != null && LandData.get(level).guests(p.owner).containsKey(player.getUUID());
    }

    /** Whether a square round a spot touches land somebody owns; gates and sealed zones keep off it. */
    public static boolean ownedNear(ServerLevel level, BlockPos center, int radius) {
        return LandData.get(level).touches(center.getX() - radius, center.getZ() - radius, center.getX() + radius, center.getZ() + radius, true);
    }

    // ---------------------------------------------------------------- what the client draws

    /** Tells a player about the plots round them, so their edges can be drawn while they hold a schematic. */
    public static void sync(ServerPlayer player) {
        List<LandPackets.PlotView> out = new ArrayList<>();
        for (Plot p : LandData.get(player.serverLevel()).plots()) {
            if (Math.abs(p.box.minX() - player.getX()) > 400 || Math.abs(p.box.minZ() - player.getZ()) > 400) continue;
            out.add(new LandPackets.PlotView(p.id, p.kind.ordinal(), p.box.minX(), p.kind == Plot.Kind.LAND ? p.groundY : p.box.minY(), p.box.minZ(),
                    p.box.maxX(), p.kind == Plot.Kind.LAND ? p.groundY + 1 : p.box.maxY(), p.box.maxZ(),
                    p.owner == null ? 0 : mayUse(player, player.serverLevel(), p) ? 1 : 2));
        }
        ModNetwork.sendToPlayer(player, new LandPackets.Plots(out));
    }

    private static void syncTown(ServerLevel level, String townId) {
        for (ServerPlayer p : level.players()) sync(p);
    }

    /** Shows one plot to a player for a while: its outline in the world and a marker on the map. */
    public static void show(ServerPlayer player, Plot p) {
        sync(player);
        ModNetwork.sendToPlayer(player, new LandPackets.Show(p.id));
    }
}
