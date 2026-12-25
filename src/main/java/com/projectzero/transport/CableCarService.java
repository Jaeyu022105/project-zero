package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.network.CableLinesPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.den.DenBlocks;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModNature;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.worldgen.QuietBuild;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.civ.building.BuildingRecipes;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.TownSavedData;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Cable cars from the third continent's temple towns and cities up to a peak near them (DESIGN-DOCUMENT §36f). The station
 * at the town's edge is part of its plan; once somebody comes there the line is worked out off the server thread, and the
 * station on the peak and the pylons are built one after the other. A passenger sits down in the car and it leaves,
 * free of charge; the other one comes the opposite way at the same time.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CableCarService {
    private CableCarService() {}

    private static final int COUNTDOWN = 20 * 6, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, TRIES = 6;

    private static final Map<CableLine, Long> LEAVING = new HashMap<>();
    private static final Set<CableLine> SEARCHING = new HashSet<>();

    // ------------------------------------------------------------------ lines

    /** Called when a town is finalized: remembers its cable car station, if it has one. */
    public static void registerStation(ServerLevel level, TownSavedData.TownRecord town, SettlementPlan plan) {
        SettlementPlan.BuildingLot lot = plan.firstLotOf(BuildingType.CABLE_STATION);
        if (lot == null) return;
        CableSavedData data = CableSavedData.get(level);
        if (data.lines.containsKey(town.id())) return;
        data.lines.put(town.id(), CableLine.of(town.id(), town.name(), lot));
        data.setDirty();
    }

    private static void findSummit(ServerLevel level, CableLine line) {
        if (!SEARCHING.add(line)) return;
        List<int[]> not = List.copyOf(line.not);
        CompletableFuture.supplyAsync(() -> {
            SettlementPlanner.TerrainSampler land = SettlementPlanner.fromGenerator(level.getChunkSource().getGenerator(), level,
                    level.getChunkSource().randomState());
            int[] top = CableSites.summit(land, line.valley.getX(), line.valley.getZ(), line.valley.getY(), line.up, not);
            if (top == null) return null;
            CableLine found = new CableLine(line.id, line.town, line.up, line.valley);
            found.summit = new BlockPos(top[0], top[2] - 2, top[1]);
            double[][] m = found.mouths();
            found.pylons.addAll(CableSites.pylons(land, m[0], m[1]));
            return found;
        }, RailNetwork.planner()).whenComplete((found, ex) -> level.getServer().execute(() -> {
            SEARCHING.remove(line);
            if (ex != null) ProjectZero.LOGGER.warn("Cable car of {}: no line worked out", line.town, ex);
            if (found == null) {
                line.given = true;
                ProjectZero.LOGGER.info("Cable car of {}: nothing to climb to", line.town);
            } else {
                line.summit = found.summit;
                line.pylons.addAll(found.pylons);
            }
            CableSavedData.get(level).setDirty();
        }));
    }

    /** The next piece of a line that is being built, once its land is there. True when something changed. */
    private static boolean build(ServerLevel level, CableLine line) {
        boolean station = line.built == 0;
        double[] p = station ? null : line.pylons.get(line.built - 1);
        BlockPos at = station ? line.summit : BlockPos.containing(p[0], p[1], p[2]);
        ChunkPos c = new ChunkPos(at);
        level.getChunkSource().addRegionTicket(SkyCraftEntity.TICKET, c, 3, c);
        int r = station ? 32 : 8;
        for (int x = -r; x <= r; x += 8) for (int z = -r; z <= r; z += 8) if (!level.hasChunkAt(at.offset(x, 0, z))) return false;
        if (station) {
            SettlementPlan.BuildingLot lot = CableLine.lot(line.summit, line.up, "summit");
            if (taken(level, lot.worldBounds())) {
                level.getChunkSource().removeRegionTicket(SkyCraftEntity.TICKET, c, 3, c);
                line.not.add(new int[]{line.summit.getX(), line.summit.getZ()});
                line.summit = null;
                line.pylons.clear();
                line.given = line.not.size() >= TRIES;
                return true;
            }
            QuietBuild.run(() -> {
                BuildingRecipes.build(level, lot, BiomeCivPalette.byId("temple_court"), lot.worldBounds());
                footing(level, lot);
            });
        } else {
            QuietBuild.run(() -> pylon(level, line, p));
        }
        level.getChunkSource().removeRegionTicket(SkyCraftEntity.TICKET, c, 3, c);
        line.built++;
        if (line.open()) {
            ProjectZero.LOGGER.info("Cable car of {}: open to {} with {} pylons", line.town, line.summit.toShortString(), line.pylons.size());
            for (ServerPlayer q : level.players()) send(q);
        }
        return true;
    }

    /** Whether an old temple or anything else that was built there first stands on this ground. */
    private static boolean taken(ServerLevel level, BoundingBox box) {
        for (int cx = box.minX() - 8 >> 4; cx <= box.maxX() + 8 >> 4; cx++) for (int cz = box.minZ() - 8 >> 4; cz <= box.maxZ() + 8 >> 4; cz++) {
            for (StructureStart s : level.structureManager().startsForStructure(new ChunkPos(cx, cz), x -> true)) {
                if (s.isValid() && s.getBoundingBox().inflatedBy(8).intersects(box)) return true;
            }
        }
        return false;
    }

    /** Solid rock under the whole terrace, however steep the peak is. */
    private static void footing(ServerLevel level, SettlementPlan.BuildingLot lot) {
        for (int x = 0; x < CableLine.WIDTH; x++) for (int z = -9; z < CableLine.DEPTH; z++) {
            BlockPos top = lot.toWorld(x, 0, z);
            boolean edge = x == 0 || x == CableLine.WIDTH - 1 || z == -9 || z == CableLine.DEPTH - 1;
            for (int y = 1; y < 90; y++) {
                BlockPos q = top.below(y);
                if (sturdy(level, q)) {
                    if (y > 24 || !level.getBlockState(q).is(Blocks.DIRT)) break;
                    continue;
                }
                level.setBlock(q, (edge && (x + z + y) % 7 != 0 ? Blocks.STONE_BRICKS : Blocks.STONE).defaultBlockState(), FLAGS);
            }
        }
    }

    private static boolean sturdy(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isSolid() && s.getFluidState().isEmpty() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS);
    }

    private static void pylon(ServerLevel level, CableLine line, double[] at) {
        int x = Mth.floor(at[0]), z = Mth.floor(at[2]), rope = Mth.floor(at[1]);
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)).below();
        while (ground.getY() > level.getMinBuildHeight() + 1 && !sturdy(level, ground)) ground = ground.below();
        BlockState post = Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState(), beam = DenBlocks.COURT_LACQUER.get().defaultBlockState();
        int g = ground.getY();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {        // a stone foot down into the slope
            boolean round = Math.abs(dx) == 2 && Math.abs(dz) == 2;
            int high = Math.max(Math.abs(dx), Math.abs(dz)) == 2 ? 2 : 4;
            for (int y = g + high; y > g - 14; y--) {
                BlockPos q = new BlockPos(x + dx, y, z + dz);
                if (y <= g && sturdy(level, q)) break;
                if (!round) level.setBlock(q, (y == g + high ? ModNature.LIMESTONE.get() : Blocks.STONE_BRICKS).defaultBlockState(), FLAGS);
            }
        }
        for (int y = g + 5; y <= rope + 3; y++) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                boolean mid = dx == 0 && dz == 0, corner = dx != 0 && dz != 0;
                if (corner) continue;
                level.setBlock(new BlockPos(x + dx, y, z + dz), mid ? beam : (y - g) % 8 == 0 ? beam : post, FLAGS);
            }
        }
        double[] a = line.mouths()[0], b = line.mouths()[1];
        double len = Math.hypot(b[0] - a[0], b[2] - a[2]), sx = -(b[2] - a[2]) / len, sz = (b[0] - a[0]) / len;
        BlockState lamp = ModNature.SPIRIT_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (double t = -7; t <= 7; t += 0.5) {
            BlockPos q = BlockPos.containing(at[0] + sx * t, rope + 2, at[2] + sz * t);
            level.setBlock(q, beam, FLAGS);
            if (Math.abs(t) == 7) level.setBlock(q.below(), lamp, FLAGS);
            if (Math.abs(t) == CableLine.LANE) level.setBlock(q.below(), Blocks.IRON_BLOCK.defaultBlockState(), FLAGS);
        }
        BlockState tile = ModStreetscape.JADE_ROOF.full().get().defaultBlockState(), slab = ModStreetscape.JADE_ROOF.slab().get().defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean rim = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
            level.setBlock(new BlockPos(x + dx, rope + 4, z + dz), rim ? slab : tile, FLAGS);
        }
        level.setBlock(new BlockPos(x, rope + 5, z), Blocks.GOLD_BLOCK.defaultBlockState(), FLAGS);
        level.setBlock(new BlockPos(x, rope + 6, z), Blocks.LIGHTNING_ROD.defaultBlockState(), FLAGS);
    }

    static void send(ServerPlayer p) {
        List<CableLine> open = new ArrayList<>();
        for (CableLine c : CableSavedData.get(p.serverLevel()).lines.values()) if (c.open()) open.add(c);
        ModNetwork.sendToPlayer(p, CableLinesPacket.of(open));
    }

    // ------------------------------------------------------------------ cars in their stations

    static BlockPos cell(CableLine line, BlockPos bay, TrainConsist car, int x, int y, int z) {
        int[] o = TrainConsist.offset(line.up, x - car.anchor[0], y, z - car.anchor[1]);
        return bay.offset(o[0], o[1], o[2]);
    }

    static void moor(ServerLevel level, CableLine line, boolean top, int side, boolean clear) {
        TrainConsist car = TrainConsist.get(CableLine.CAR);
        if (car == null) return;
        BlockPos bay = line.bay(top, side);
        for (int pass = 0; pass < 2; pass++) {
            for (TrainConsist.Cell c : car.cells()) {
                if (c.state().canOcclude() == (pass == 0) == clear) continue;       // solids first in, last out
                level.setBlock(cell(line, bay, car, c.x(), c.y(), c.z()),
                        clear ? Blocks.AIR.defaultBlockState() : c.state().rotate(TrainConsist.rotationFor(line.up)), FLAGS);
            }
        }
    }

    /** Each rope's car stands where it should, also in a station that was not loaded when it came or went. */
    private static void settle(ServerLevel level, CableLine line) {
        TrainConsist car = TrainConsist.get(CableLine.CAR);
        if (car == null) return;
        StationTemplate.Seat s = car.seats.get(0);
        for (int side = -1; side <= 1; side += 2) {
            boolean up = line.rightUp == side > 0, moving = CableCarEntity.moving(level, line, side);
            for (boolean top : new boolean[]{false, true}) {
                BlockPos bay = line.bay(top, side);
                if (!level.isLoaded(bay.relative(line.up, 5)) || !level.isLoaded(bay.relative(line.up, -5))) continue;
                boolean here = level.getBlockState(cell(line, bay, car, s.x(), s.y(), s.z())).is(ModBlocks.TRAIN_SEAT.get());
                boolean want = !moving && up == top;
                if (here != want) moor(level, line, top, side, !want);
            }
        }
    }

    private static String seatId(CableLine line, int side) {
        return "cable:" + line.id + ":" + side;
    }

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
        TrainConsist car = TrainConsist.get(CableLine.CAR);
        if (car == null) return false;
        for (CableLine line : CableSavedData.get(level).lines.values()) {
            if (!line.open()) continue;
            for (int side = -1; side <= 1; side += 2) {
                BlockPos bay = line.bay(line.rightUp == side > 0, side);
                if (bay.distSqr(pos) > 100 || CableCarEntity.moving(level, line, side)) continue;
                for (int i = 0; i < car.seats.size(); i++) {
                    StationTemplate.Seat s = car.seats.get(i);
                    if (!cell(line, bay, car, s.x(), s.y(), s.z()).equals(pos)) continue;
                    if (player.getVehicle() instanceof TrainSeatEntity own) {
                        if (own.stationTownId().equals(seatId(line, side))) return true;
                        player.stopRiding();
                    }
                    if (level.getEntitiesOfClass(TrainSeatEntity.class, new AABB(pos)).isEmpty()) {
                        SkyCraftEntity.sit(player, level, pos, line.up.toYRot(), seatId(line, side), i);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private static List<ServerPlayer> seated(ServerLevel level, CableLine line, int side) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.getVehicle() instanceof TrainSeatEntity s && s.stationTownId().equals(seatId(line, side))) l.add(p);
        }
        return l;
    }

    // ------------------------------------------------------------------ every tick

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || level.players().isEmpty()) return;
        CableCarEntity.tickAll(level);
        long now = level.getGameTime();
        if (now % 5 != 0) return;
        CableSavedData data = CableSavedData.get(level);
        for (CableLine line : data.lines.values()) {
            if (line.given) continue;
            if (line.summit == null) {
                findSummit(level, line);
            } else if (!line.open()) {
                if (build(level, line)) data.setDirty();
            } else {
                if (now % 10 == 0) settle(level, line);
                board(level, data, line, now);
            }
        }
    }

    private static void board(ServerLevel level, CableSavedData data, CableLine line, long now) {
        List<ServerPlayer> right = seated(level, line, 1), left = seated(level, line, -1);
        if (right.isEmpty() && left.isEmpty()) {
            LEAVING.remove(line);
            return;
        }
        if (CableCarEntity.moving(level, line, 1) || CableCarEntity.moving(level, line, -1)) return;
        long at = LEAVING.computeIfAbsent(line, l -> now + COUNTDOWN);
        if (now < at) {
            if ((at - now) % 20 == 0) for (int side = -1; side <= 1; side += 2) {
                String to = line.rightUp == side > 0 ? "cable.projectzero.valley" : "cable.projectzero.summit";
                for (ServerPlayer p : side > 0 ? right : left) {
                    p.displayClientMessage(Component.translatable("notice.projectzero.cable.countdown", Component.translatable(to, line.town), (at - now) / 20), true);
                }
            }
            return;
        }
        LEAVING.remove(line);
        boolean was = line.rightUp;
        line.rightUp = !was;
        data.setDirty();
        go(level, line, 1, !was, right);
        go(level, line, -1, was, left);
    }

    /** One car leaves for the top or the bottom with whoever is sitting in it. */
    private static void go(ServerLevel level, CableLine line, int side, boolean top, List<ServerPlayer> riders) {
        BlockPos bay = line.bay(!top, side), platform = line.platform(!top);
        Map<ServerPlayer, Integer> seats = new HashMap<>();
        for (ServerPlayer p : riders) seats.put(p, p.getVehicle() instanceof TrainSeatEntity s ? s.seatNumber() - 1 : 0);
        AABB inside = new AABB(bay).inflate(2.4).expandTowards(0, 3, 0);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, inside)) {
            if (!seats.containsKey(p) && !p.isSpectator()) p.teleportTo(platform.getX() + 0.5, platform.getY(), platform.getZ() + 0.5);
        }
        for (ServerPlayer p : riders) p.stopRiding();
        CableCarEntity e = CableCarEntity.launch(level, line, side, top);
        if (level.isLoaded(bay.relative(line.up, 5)) && level.isLoaded(bay.relative(line.up, -5))) moor(level, line, !top, side, true);
        seats.forEach((p, seat) -> {
            e.take(p, seat);
            TrainService.walkingHint(p);
        });
    }

    // ------------------------------------------------------------------ players come and go

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) send(p);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) send(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) send(p);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (CableCarEntity e : CableCarEntity.ACTIVE) {
            for (net.minecraft.world.entity.Entity p : List.copyOf(e.getPassengers())) if (p instanceof ServerPlayer sp) e.drop(sp);
            e.discard();
        }
        CableCarEntity.ACTIVE.clear();
        LEAVING.clear();
        SEARCHING.clear();
    }

    // ------------------------------------------------------------------ op commands

    /** {@code /pz cablecar tp}: to the platform in the nearest known town that has a cable car, and says where its line goes. */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("cablecar").then(Commands.literal("tp").executes(ctx -> teleport(ctx.getSource())))));
    }

    private static int teleport(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getLevel();
        CableLine best = null;
        for (CableLine c : CableSavedData.get(level).lines.values()) {
            if (best == null || c.valley.distSqr(player.blockPosition()) < best.valley.distSqr(player.blockPosition())) best = c;
        }
        if (best == null) {
            src.sendFailure(Component.literal("No town with a cable car has been visited here yet."));
            return 0;
        }
        BlockPos p = best.platform(false);
        player.teleportTo(level, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, best.up.toYRot(), 0);
        String to = best.open() ? "open to " + best.summit.toShortString() + ", " + best.pylons.size() + " pylons" : best.given ? "no peak to climb" : "being built";
        String town = best.town;
        src.sendSuccess(() -> Component.literal("Cable car of " + town + ": " + to), false);
        return 1;
    }
}
