package com.projectzero.worldgen.path;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.QuietBuild;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.landmark.LandmarkPiece;
import com.projectzero.worldgen.landmark.LandmarkStructure;
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.town.TownSavedData;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Footpaths over open land (DESIGN-DOCUMENT §36f). On the third continent a hamlet has nothing but a path to the nearest
 * temple town, and an old temple nothing but a path down into the valley or to a town close by (owner 2026-12-26: "for old
 * temples only a pathway"). A path is worked out off the server thread when its hamlet or temple comes to be, and laid
 * chunk by chunk as the land it crosses loads, well before anybody can see it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Footpaths {
    private Footpaths() {}

    private static final int TOWN_REACH = 6000, TEMPLE_TO_TOWN = 1400, CHUNKS_A_TURN = 3;

    private static final class Data extends SavedData {
        final Map<String, Footpath> paths = new LinkedHashMap<>();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "projectzero_footpaths");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag l = new ListTag();
            for (Footpath p : paths.values()) l.add(p.save());
            tag.put("Paths", l);
            return tag;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            ListTag l = tag.getList("Paths", Tag.TAG_COMPOUND);
            for (int i = 0; i < l.size(); i++) {
                Footpath p = Footpath.load(l.getCompound(i));
                d.paths.put(p.id, p);
            }
            return d;
        }
    }

    private static final Set<String> PLANNING = new HashSet<>();

    // ------------------------------------------------------------------ asking for one

    /** Has a path worked out and laid, once. {@code way} runs off the server thread. */
    private static void ask(ServerLevel level, String id, boolean arch, Supplier<int @Nullable [][]> way) {
        Data data = Data.get(level);
        String key = level.dimension().location() + "|" + id;
        if (data.paths.containsKey(id) || !PLANNING.add(key)) return;
        PathStyle style = PathStyle.of(Continent.orFirst(level));
        CompletableFuture.supplyAsync(() -> {
            long t = System.nanoTime();
            int[][] w = way.get();
            ProjectZero.LOGGER.info("Footpath {}: worked out in {} ms", id, (System.nanoTime() - t) / 1_000_000L);
            return w;
        }, RailNetwork.planner()).whenComplete((w, ex) -> level.getServer().execute(() -> {
            PLANNING.remove(key);
            if (ex != null) ProjectZero.LOGGER.warn("Footpath {}: no way worked out", id, ex);
            int[][] a = w == null ? new int[3][0] : w;
            data.paths.put(id, Footpath.fresh(id, style, arch, a[0], a[1], a[2]));
            data.setDirty();
            if (a[0].length > 0) ProjectZero.LOGGER.info("Footpath {}: {} blocks from {},{} to {},{}", id, a[0].length,
                    a[0][0], a[2][0], a[0][a[0].length - 1], a[2][a[0].length - 1]);
        }));
    }

    /** The way from a to b, round every landmark. */
    private static int @Nullable [][] way(ServerLevel level, SettlementPlanner.TerrainSampler land, int ax, int az, int bx, int bz, FootpathRoute.Closed closed) {
        int room = 240;
        long t = System.nanoTime();
        List<BoundingBox> builds = OldBuilds.near(level, Math.min(ax, bx) - room, Math.min(az, bz) - room, Math.max(ax, bx) + room, Math.max(az, bz) + room);
        long t2 = System.nanoTime();
        int[][] way = FootpathRoute.find(land, ax, az, bx, bz, (x, z) -> {
            for (BoundingBox b : builds) if (x >= b.minX() - 6 && x <= b.maxX() + 6 && z >= b.minZ() - 6 && z <= b.maxZ() + 6) return true;
            return closed.at(x, z);
        });
        ProjectZero.LOGGER.debug("Footpath: {} landmarks in {} ms, way in {} ms", builds.size(), (t2 - t) / 1_000_000L, (System.nanoTime() - t2) / 1_000_000L);
        return way;
    }

    private static SettlementPlanner.TerrainSampler land(ServerLevel level) {
        return SettlementPlanner.fromGenerator(level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState());
    }

    /** A path from a point to the nearest hamlet, up to its outermost street on that side. */
    public static void toHamlet(ServerLevel level, String id, int x, int z) {
        ask(level, id, false, () -> {
            RailNetwork.Town t = RailNetwork.nearestTown(level, 1, x, z, 0, TOWN_REACH);
            FrontierTownStructure.Site hamlet = t == null ? null : RailNetwork.planned(level, t).orElse(null);
            if (hamlet == null) return null;
            int[] street = street(hamlet.plan(), x, z);
            return way(level, land(level), x, z, street[0], street[1], houses(hamlet.plan()));
        });
    }

    /** Called when a town is finalized: a hamlet on the third continent gets its path to the nearest temple town. */
    public static void registerHamlet(ServerLevel level, TownSavedData.TownRecord town, SettlementPlan plan) {
        if (Continent.of(level) != Continent.THIRD || town.tier() != 1) return;
        BlockPos c = town.center();
        ask(level, "hamlet:" + c.getX() + "_" + c.getZ(), false, () -> {
            double from = 0;
            for (int tried = 0; tried < 4; tried++) {
                RailNetwork.Town to = RailNetwork.nearestTown(level, 2, c.getX(), c.getZ(), from, TOWN_REACH);
                if (to == null) return null;
                FrontierTownStructure.Site site = RailNetwork.planned(level, to).orElse(null);
                if (site != null) {
                    int[] a = street(plan, to.x(), to.z()), b = street(site.plan(), a[0], a[1]);
                    FootpathRoute.Closed here = houses(plan), there = houses(site.plan());
                    return way(level, land(level), a[0], a[1], b[0], b[1], (x, z) -> here.at(x, z) || there.at(x, z));
                }
                from = Math.hypot(to.x() - c.getX(), to.z() - c.getZ()) + 1;
            }
            return null;
        });
    }

    /** The street, road or square of a town nearest to a point outside it. */
    private static int[] street(SettlementPlan plan, int x, int z) {
        int cx = plan.squareCenter.getX(), cz = plan.squareCenter.getZ(), r = plan.plannedRadius + 40;
        int[] best = {cx, cz};
        double least = Double.MAX_VALUE;
        for (int wx = cx - r; wx <= cx + r; wx += 2) for (int wz = cz - r; wz <= cz + r; wz += 2) {
            byte t = plan.tileAt(wx, wz);
            if (t != SettlementPlan.TILE_APPROACH_ROAD && t != SettlementPlan.TILE_MAIN_ROAD && t != SettlementPlan.TILE_LANE) continue;
            double d = Math.hypot(wx - x, wz - z) + (t == SettlementPlan.TILE_LANE ? 24 : 0);
            if (d < least) {
                least = d;
                best = new int[]{wx, wz};
            }
        }
        return best;
    }

    private static FootpathRoute.Closed houses(SettlementPlan plan) {
        int r = plan.plannedRadius + 24;
        return (x, z) -> {
            if (Math.abs(x - plan.squareCenter.getX()) > r * 2 || Math.abs(z - plan.squareCenter.getZ()) > r * 2) return false;
            if (plan.tileAt(x, z) != SettlementPlan.TILE_NONE) return true;
            for (SettlementPlan.BuildingLot l : plan.lots) {
                var b = l.worldBounds();
                if (x >= b.minX() - 3 && x <= b.maxX() + 3 && z >= b.minZ() - 3 && z <= b.maxZ() + 3) return true;
            }
            return false;
        };
    }

    // ------------------------------------------------------------------ old temples

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || Continent.of(level) != Continent.THIRD) return;
        if (!(event.getChunk() instanceof LevelChunk chunk) || chunk.getAllStarts().isEmpty()) return;
        for (var e : chunk.getAllStarts().entrySet()) {
            StructureStart s = e.getValue();
            if (!(e.getKey() instanceof LandmarkStructure) || !s.isValid()) continue;
            for (StructurePiece piece : s.getPieces()) {
                if (!(piece instanceof LandmarkPiece temple)) continue;
                ChunkPos c = chunk.getPos();
                level.getServer().execute(() -> ask(level, "temple:" + c.x + "_" + c.z, true, () -> fromTemple(level, temple)));
            }
        }
    }

    private static int @Nullable [][] fromTemple(ServerLevel level, LandmarkPiece temple) {
        SettlementPlanner.TerrainSampler land = land(level);
        List<LandmarkPiece.Door> doors = temple.doors();
        BoundingBox box = temple.getBoundingBox();
        int cx = box.getCenter().getX(), cz = box.getCenter().getZ();
        FrontierTownStructure.Site town = null;
        double least = TEMPLE_TO_TOWN;
        for (int tier = 1; tier <= 2; tier++) {
            RailNetwork.Town t = RailNetwork.nearestTown(level, tier, cx, cz, 0, (int) least);
            if (t == null) continue;
            FrontierTownStructure.Site site = RailNetwork.planned(level, t).orElse(null);
            if (site == null) continue;
            town = site;
            least = Math.hypot(t.x() - cx, t.z() - cz);
        }
        int[] to = town != null ? street(town.plan(), cx, cz) : valley(land, doors.get(0), cx, cz);
        if (to == null) return null;
        LandmarkPiece.Door door = doors.get(0);
        for (LandmarkPiece.Door d : doors) {                 // the side that looks that way
            if (d.dx() * (to[0] - cx) + d.dz() * (to[1] - cz) > door.dx() * (to[0] - cx) + door.dz() * (to[1] - cz)) door = d;
        }
        int x = door.x(), z = door.z();
        if (temple.hasSteps()) {                             // where its own steps meet the slope
            int out = 0;
            while (out < 39 && land.surfaceY(x + door.dx() * out, z + door.dz() * out) < door.y() - out) out++;
            x += door.dx() * (out + 1);
            z += door.dz() * (out + 1);
        }
        FootpathRoute.Closed houses = town != null ? houses(town.plan()) : (a, b) -> false;
        return way(level, land, x, z, to[0], to[1], houses);
    }

    /** Low, level, dry ground within a walk of a temple. */
    private static int @Nullable [] valley(SettlementPlanner.TerrainSampler land, LandmarkPiece.Door door, int cx, int cz) {
        int[] best = null;
        double bestScore = Double.MAX_VALUE;
        for (int far = 180; far <= 480; far += 50) for (int k = 0; k < 20; k++) {
            double a = k * Math.PI / 10;
            int x = cx + (int) Math.round(Math.cos(a) * far), z = cz + (int) Math.round(Math.sin(a) * far);
            if (land.isWater(x, z)) continue;
            int y = land.surfaceY(x, z);
            int uneven = Math.max(Math.abs(land.surfaceY(x + 8, z) - land.surfaceY(x - 8, z)), Math.abs(land.surfaceY(x, z + 8) - land.surfaceY(x, z - 8)));
            double front = (door.dx() * Math.cos(a) + door.dz() * Math.sin(a)) * 25;
            double score = y + uneven * 3 + far * 0.12 - front;
            if (score < bestScore) {
                bestScore = score;
                best = new int[]{x, z};
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ laying them


    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || level.getGameTime() % 5 != 0 || !Continent.isContinent(level) || level.players().isEmpty()) return;
        Data data = Data.get(level);
        int turns = CHUNKS_A_TURN;
        for (Footpath p : data.paths.values()) {
            if (p.left.isEmpty() || turns == 0) continue;
            LongArrayList ready = new LongArrayList();
            for (long c : p.left) if (ready.size() < turns && ready(level, ChunkPos.getX(c), ChunkPos.getZ(c))) ready.add(c);
            for (long c : ready) {
                p.left.remove(c);
                QuietBuild.run(() -> FootpathBuilder.lay(level, p, new ChunkPos(c)));
                turns--;
                data.setDirty();
            }
        }
    }

    private static boolean ready(ServerLevel level, int cx, int cz) {
        var chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) return false;
        // the game still turns blocks to their neighbours here, and would make the path's corner steps plain ones
        for (var marks : chunk.getPostProcessing()) if (marks != null && !marks.isEmpty()) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (level.getChunkSource().getChunkNow(cx + dx, cz + dz) == null) return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PLANNING.clear();
    }

    /**
     * {@code /pz paths}: the footpaths known on this continent and where they start and end.
     * {@code /pz paths tp <number> <percent>}: onto one of them, looking along it.
     * {@code /pz paths walk}: walks every stretch that is loaded, both ways, without jumping, and says where that fails.
     */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2)).then(Commands.literal("paths").executes(ctx -> {
            ServerLevel level = ctx.getSource().getLevel();
            Data data = Data.get(level);
            StringBuilder b = new StringBuilder(data.paths.size() + " footpaths");
            int number = 0;
            for (Footpath p : data.paths.values()) {
                int n = p.x.length;
                b.append('\n').append(++number).append(". ").append(p.id).append(": ");
                if (n == 0) b.append("no way, or laid whole");
                else b.append(n).append(" blocks, ").append(p.x[0]).append(' ').append(p.y[0]).append(' ').append(p.z[0]).append(" to ")
                        .append(p.x[n - 1]).append(' ').append(p.y[n - 1]).append(' ').append(p.z[n - 1]).append(", ").append(p.left.size()).append(" chunks left");
            }
            ctx.getSource().sendSuccess(() -> Component.literal(b.toString()), false);
            return data.paths.size();
        }).then(Commands.literal("walk").executes(ctx -> {
            ServerLevel level = ctx.getSource().getLevel();
            StringBuilder b = new StringBuilder();
            int walked = 0, stuck = 0;
            for (Footpath p : Data.get(level).paths.values()) {
                for (int way = 0; way < 2; way++) {
                    double y = Double.NaN;
                    for (int k = 0; k + 1 < p.x.length; k++) {
                        int i = way == 0 ? k : p.x.length - 1 - k, j = way == 0 ? i + 1 : i - 1;
                        if (p.left.contains(ChunkPos.asLong(p.x[i] >> 4, p.z[i] >> 4)) || p.left.contains(ChunkPos.asLong(p.x[j] >> 4, p.z[j] >> 4))
                                || !ready(level, p.x[i] >> 4, p.z[i] >> 4)) {
                            y = Double.NaN;
                            continue;
                        }
                        if (Double.isNaN(y)) y = p.y[i] + 1;
                        walked++;
                        for (int s = 1; s <= 5; s++) {
                            double to = stepTo(level, p.x[i] + 0.5 + (p.x[j] - p.x[i]) * s / 5.0, y, p.z[i] + 0.5 + (p.z[j] - p.z[i]) * s / 5.0);
                            if (!Double.isNaN(to)) {
                                y = to;
                                continue;
                            }
                            if (stuck++ < 12) b.append("\nstuck on ").append(p.id).append(way == 0 ? " out" : " back").append(" at ")
                                    .append(p.x[j]).append(' ').append((int) y).append(' ').append(p.z[j]).append(" on ").append(level.getBlockState(
                                            BlockPos.containing(p.x[j], y - 0.1, p.z[j])).getBlock().getName().getString()).append(", ahead ").append(level.getBlockState(
                                            BlockPos.containing(p.x[j], y + 0.9, p.z[j])).getBlock().getName().getString()).append(", path at ").append(p.y[j]).append(' ').append(why(level, p.x[i] + 0.5 + (p.x[j] - p.x[i]) * s / 5.0, y, p.z[i] + 0.5 + (p.z[j] - p.z[i]) * s / 5.0));
                            y = Double.NaN;
                            break;
                        }
                    }
                }
            }
            String said = "Walked " + walked + " blocks, stuck " + stuck + " times" + b;
            ctx.getSource().sendSuccess(() -> Component.literal(said), false);
            return stuck;
        })).then(Commands.literal("tp").then(Commands.argument("number", IntegerArgumentType.integer(1))
                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    List<Footpath> all = List.copyOf(Data.get(level).paths.values());
                    int k = IntegerArgumentType.getInteger(ctx, "number") - 1;
                    if (k >= all.size() || all.get(k).x.length < 2) {
                        ctx.getSource().sendFailure(Component.literal("No such path, or it lies whole and its course is forgotten."));
                        return 0;
                    }
                    Footpath p = all.get(k);
                    int i = Math.min(p.x.length - 2, p.x.length * IntegerArgumentType.getInteger(ctx, "percent") / 100), j = Math.min(p.x.length - 1, i + 8);
                    float yaw = (float) Math.toDegrees(Math.atan2(p.x[i] - p.x[j], p.z[j] - p.z[i]));
                    ctx.getSource().getPlayerOrException().teleportTo(level, p.x[i] + 0.5, p.y[i] + 1, p.z[i] + 0.5, yaw, 10);
                    return 1;
                }))))));
    }

    /** Where a player who walks to (x, z) from height y stands then, or NaN if they would have to jump or can't pass. */
    private static double stepTo(ServerLevel level, double x, double y, double z) {
        AABB feet = new AABB(x - 0.3, y - 3, z - 0.3, x + 0.3, y + 0.6, z + 0.3);
        double top = Double.NEGATIVE_INFINITY;
        for (VoxelShape s : level.getBlockCollisions(null, feet)) for (AABB a : s.toAabbs()) {
            if (a.intersects(feet) && a.maxY <= y + 0.6001) top = Math.max(top, a.maxY);
        }
        if (top == Double.NEGATIVE_INFINITY) return Double.NaN;
        return level.noCollision(new AABB(x - 0.3, top + 0.001, z - 0.3, x + 0.3, top + 1.8, z + 0.3)) ? top : Double.NaN;
    }

    private static String why(ServerLevel level, double x, double y, double z) {
        StringBuilder b = new StringBuilder(String.format("from %.2f:", y));
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(x - 0.3, y - 1.01, z - 0.3), BlockPos.containing(x + 0.3, y + 2, z + 0.3))) {
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) b.append(' ').append(p.getY()).append('=').append(level.getBlockState(p).getBlock().getDescriptionId().replaceFirst(".*\\.", ""));
        }
        return b.toString();
    }
}
