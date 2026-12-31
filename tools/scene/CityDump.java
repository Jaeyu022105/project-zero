import com.projectzero.registry.ModBlocks;
import com.projectzero.worldgen.civ.*;
import com.projectzero.worldgen.civ.building.*;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.PrintWriter;
import java.lang.reflect.*;
import java.util.*;

/**
 * Plans a Tier 3-4 city on made-up coastal land and builds it with the mod's real planner, terrain builder and
 * building recipes, chunk by chunk as worldgen does, without starting a game. Prints the blocks of a square for
 * tools/scene/scene_preview.py and checks the new railings and beds. See tools/scene/README.md for how to run it.
 *
 * Args: tier seed out.txt [cx cz radius]   (cx cz default to the busiest stretch of promenade)
 * -Dcontinent=2 builds the second continent's town of that tier.
 * -Dfocus=keep centres the square on the first building of that type (BuildingType id).
 * -Dlots=true only prints how many buildings of each type the plan has; -Dpalette=taiga plans for another biome.
 * -Dsteep=true raises the land straight out of the water.
 */
public final class CityDump {
    static final Map<Long, BlockState> placed = new HashMap<>();
    static final Map<Block, String> modName = new IdentityHashMap<>();
    static long seed;
    static final boolean STEEP = Boolean.getBoolean("steep");
    static final boolean RIDGE = Boolean.getBoolean("ridge");
    static final String FOCUS = System.getProperty("focus", "");
    static final String WALK_CHECK = System.getProperty("walkCheck", "");
    static final Continent CONTINENT = Continent.byNumber(Integer.getInteger("continent", 1));

    /** Shore along z = -60 with a wavy edge, land rising to the south in soft terraces. */
    static int floor(int x, int z) {
        double shore = -60 + 9 * Math.sin(x / 47.0 + seed) + 4 * Math.sin(x / 17.0);
        double in = z - shore;
        if (in < 0) return (int) Math.max(52, 62 + in * 0.7);
        int base;
        if (STEEP) base = (int) (66 + Math.min(14, in * 0.25)); // a high bank straight out of the water
        else base = Math.max(63, (int) (64 + Math.min(16, Math.max(0, in - 30) * 0.11) + 1.6 * Math.sin(x / 39.0 + z / 51.0)));
        if (RIDGE) {
            // Optional seeded ridge behind the city (default off so Rule 6 terrain is untouched).
            double ang = (seed * 0.73) % (Math.PI * 0.7) + 0.15 * Math.PI; // southern inland arc
            double dist = 210 + (Math.abs(seed * 31) % 65);
            double rx = Math.cos(ang) * dist;
            double rz = 40 + Math.sin(ang) * dist;
            double dx = x - rx, dz = z - rz;
            // Elongated ridge running tangentially to the city so a boardwalk follows the crest.
            double tx = -Math.sin(ang), tz = Math.cos(ang);
            double along = dx * tx + dz * tz;
            double across = dx * Math.cos(ang) + dz * Math.sin(ang);
            double r = Math.hypot(along / 120.0, across / 48.0);
            if (r < 1.35) {
                double hump = Math.max(0.0, 1.0 - r / 1.35);
                base += (int) Math.round(28.0 * hump * hump);
            }
        }
        return base;
    }

    static BlockState get(BlockPos p) {
        BlockState s = placed.get(p.asLong());
        if (s != null) return s;
        int f = floor(p.getX(), p.getZ());
        if (p.getY() < f) return Blocks.DIRT.defaultBlockState();
        if (p.getY() == f) return (f < 63 ? Blocks.GRAVEL : Blocks.GRASS_BLOCK).defaultBlockState();
        return (p.getY() <= 62 ? Blocks.WATER : Blocks.AIR).defaultBlockState();
    }

    static Field field(Class<?> c, String n) throws Exception {
        for (; c != null; c = c.getSuperclass()) for (Field f : c.getDeclaredFields()) if (f.getName().equals(n)) { f.setAccessible(true); return f; }
        throw new NoSuchFieldException(n);
    }

    static void boot() throws Exception {
        var ml = net.minecraftforge.fml.loading.LoadingModList.of(List.of(), List.of(), null);
        for (Field q : ml.getClass().getDeclaredFields()) { q.setAccessible(true); if (q.getType() == List.class && q.get(ml) == null) q.set(ml, new ArrayList<>()); }
        field(net.minecraftforge.fml.loading.FMLLoader.class, "loadingModList").set(null, ml);
        Field mm = field(net.minecraftforge.fml.loading.FMLLoader.class, "moduleLayerManager");
        mm.set(null, Proxy.newProxyInstance(CityDump.class.getClassLoader(), new Class<?>[]{mm.getType()}, (p, m, a) -> Optional.of(ModuleLayer.boot())));
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        // Fluids and solidity are only filled in here; without it water reads as empty.
        for (Block b : BuiltInRegistries.BLOCK) for (BlockState s : b.getStateDefinition().getPossibleStates()) s.initCache();
        // Let the mod's own blocks be made after the registries closed, then hand them to their RegistryObjects.
        field(BuiltInRegistries.BLOCK.getClass(), "frozen").set(BuiltInRegistries.BLOCK, false);
        field(BuiltInRegistries.BLOCK.getClass(), "unregisteredIntrusiveHolders").set(BuiltInRegistries.BLOCK, new IdentityHashMap<>());
        for (String c : new String[]{"ModCity", "ModSkyline", "ModStreetscape", "ModFurniture", "ModNature", "ModTransit", "ModMill"}) Class.forName("com.projectzero.registry." + c).getMethod("init").invoke(null);
        Map<?, ?> entries = (Map<?, ?>) field(ModBlocks.BLOCKS.getClass(), "entries").get(ModBlocks.BLOCKS);
        int bad = 0;
        for (var e : entries.entrySet()) {
            try {
                Block b = (Block) ((java.util.function.Supplier<?>) e.getValue()).get();
                field(e.getKey().getClass(), "value").set(e.getKey(), b);
                modName.put(b, ((net.minecraftforge.registries.RegistryObject<?>) e.getKey()).getId().toString());
                for (BlockState s : b.getStateDefinition().getPossibleStates()) s.initCache();
            } catch (Throwable t) { bad++; }
        }
        System.err.println(modName.size() + " mod blocks made, " + bad + " skipped");
    }

    static String str(BlockState s) {
        String n = modName.getOrDefault(s.getBlock(), String.valueOf(BuiltInRegistries.BLOCK.getKey(s.getBlock())));
        StringJoiner j = new StringJoiner(",", "[", "]");
        s.getValues().forEach((k, v) -> j.add(k.getName() + "=" + v.toString().toLowerCase()));
        return s.getValues().isEmpty() ? n : n + j;
    }

    public static void main(String[] a) throws Exception {
        boot();
        int tier = Integer.parseInt(a[0]);
        seed = Long.parseLong(a[1]);
        var sampler = new SettlementPlanner.TerrainSampler() {
            public int surfaceY(int x, int z) { return Math.max(62, floor(x, z)); }
            public int oceanFloorY(int x, int z) { return floor(x, z); }
            public String paletteIdAt(int x, int z) { return CONTINENT == Continent.SECOND ? "modern" : System.getProperty("palette", "plains"); }
            public boolean isAllowedBiome(int x, int z) { return true; }
        };
        SettlementPlan plan = SettlementPlanner.plan(sampler, 0, 40, seed, CivilizationTierRegistry.tier(CONTINENT, tier));
        if (Boolean.getBoolean("lots")) {
            Map<String, Integer> n = new TreeMap<>();
            for (var lot : plan.lots) n.merge(lot.type().id(), 1, Integer::sum);
            System.err.println("tier " + tier + " seed " + seed + " lots " + plan.lots.size() + " " + n);
            System.exit(0);
        }
        LevelAccessor lvl = (LevelAccessor) Proxy.newProxyInstance(CityDump.class.getClassLoader(), new Class<?>[]{LevelAccessor.class}, (p, m, x) -> switch (m.getName()) {
            case "getBlockState" -> get((BlockPos) x[0]);
            case "getFluidState" -> get((BlockPos) x[0]).getFluidState();
            case "isEmptyBlock" -> get((BlockPos) x[0]).isAir();
            case "getBlockEntity" -> null;
            case "setBlock" -> { placed.put(((BlockPos) x[0]).asLong(), (BlockState) x[1]); yield true; }
            case "getHeight" -> {
                if (x == null) yield 384;
                int y = Math.max(62, floor((int) x[1], (int) x[2])) + 60;
                while (get(new BlockPos((int) x[1], y, (int) x[2])).isAir()) y--;
                yield y + 1;
            }
            case "getMinBuildHeight" -> -64;
            case "getMaxBuildHeight" -> 320;
            case "isClientSide" -> false;
            case "getRandom" -> net.minecraft.util.RandomSource.create(1);
            case "hashCode" -> 1;
            case "equals" -> p == x[0];
            case "toString" -> "scene";
            default -> { if (m.isDefault()) yield InvocationHandler.invokeDefault(p, m, x); throw new UnsupportedOperationException(m.getName()); }
        });
        int cx, cz, r = a.length > 5 ? Integer.parseInt(a[5]) : 56;
        if (a.length > 4) { cx = Integer.parseInt(a[3]); cz = Integer.parseInt(a[4]); } else {
            Map<Long, Integer> hits = new HashMap<>();
            for (int z = -400; z < 400; z++) for (int x = -400; x < 400; x++) if (plan.tileAt(x, z) == SettlementPlan.TILE_QUAY_PROMENADE)
                hits.merge(((long) (x >> 5) << 32) ^ ((z >> 5) & 0xffffffffL), 1, Integer::sum);
            long k = hits.isEmpty() ? 0 : Collections.max(hits.entrySet(), Map.Entry.comparingByValue()).getKey();
            cx = (int) (k >> 32) * 32 + 16; cz = (int) k * 32 + 16;
        }
        for (var lot : plan.lots) if (lot.type().id().equals(FOCUS)) {
            cx = lot.centerX(); cz = lot.centerZ();
            System.err.println("focus " + FOCUS + " at " + cx + " " + lot.floorY() + " " + cz + " facing " + lot.facing());
            break;
        }
        ThreadLocal<java.util.function.IntBinaryOperator> ground = (ThreadLocal<java.util.function.IntBinaryOperator>) field(BuildingKit.class, "AUDIT_GROUND").get(null);
        ground.set((x, z) -> floor(x, z));
        BiomeCivPalette pal = plan.palette();
        Map<String, Integer> fails = new TreeMap<>();
        for (int qx = (cx - r) >> 4; qx <= (cx + r) >> 4; qx++) for (int qz = (cz - r) >> 4; qz <= (cz + r) >> 4; qz++) {
            BoundingBox box = new BoundingBox(qx << 4, -60, qz << 4, (qx << 4) + 15, 319, (qz << 4) + 15);
            try { SettlementTerrainBuilder.placeTerrainOverlay(lvl, plan, box); } catch (Throwable t) { fails.merge("terrain " + root(t), 1, Integer::sum); }
            for (var lot : plan.lots) {
                if (Math.abs(lot.centerX() - cx) > r + 30 || Math.abs(lot.centerZ() - cz) > r + 30) continue;
                try { BuildingRecipes.build(lvl, lot, pal, box); } catch (Throwable t) { fails.merge(lot.type() + " " + root(t), 1, Integer::sum); }
            }
        }
        if ("park".equals(WALK_CHECK)) {
            SettlementPlan.BuildingLot park = plan.firstLotOf(BuildingType.LOTUS_PARK);
            if (park == null) {
                System.err.println("tier " + tier + ", seed " + seed + ", park=NONE, failures " + fails);
                System.exit(3);
            }
            BoundingBox wb = park.worldBounds();
            buildRect(lvl, plan, pal, fails, wb.minX() - 24, wb.minZ() - 24, wb.maxX() + 24, wb.maxZ() + 24);
            boolean ok = checkLotusPark(plan, park);
            System.err.println("tier " + tier + ", seed " + seed + ", parkWalk=" + (ok ? "PASS" : "FAIL") + ", failures " + fails);
            if (!ok || !fails.isEmpty()) System.exit(2);
            System.exit(0);
        }
        if ("skywalk".equals(WALK_CHECK)) {
            BlockPos lookout = SkywalkPlanner.lookoutCenter(plan);
            BlockPos swStart = SkywalkPlanner.startStreetPos(plan);
            if (lookout == null || swStart == null) {
                System.err.println("tier " + tier + ", seed " + seed + ", skywalk=NONE, failures " + fails);
                System.exit(3);
            }
            BoundingBox full = plan.fullBounds();
            buildRect(lvl, plan, pal, fails, full.minX(), full.minZ(), full.maxX(), full.maxZ());
            boolean ok = checkSkywalkWalk(plan, swStart, lookout);
            System.err.println("tier " + tier + ", seed " + seed + ", skywalkLen=" + SkywalkPlanner.lengthOf(plan)
                    + ", skywalkWalk=" + (ok ? "PASS" : "FAIL") + ", failures " + fails);
            if (!ok || !fails.isEmpty()) System.exit(2);
            System.exit(0);
        }
        if ("terrace".equals(WALK_CHECK) || "all".equals(WALK_CHECK)) {
            buildRect(lvl, plan, pal, fails, plan.mapOriginX, plan.mapOriginZ,
                    plan.mapOriginX + plan.mapSize - 1, plan.mapOriginZ + plan.mapSize - 1);
            boolean ok = checkTerracedWalk(plan);
            System.err.println("tier " + tier + ", seed " + seed + ", terraceWalk=" + (ok ? "PASS" : "FAIL") + ", failures " + fails);
            if (!ok || !fails.isEmpty()) System.exit(2);
            System.exit(0);
        }
        check(plan, cx, cz, r);
        System.err.println("tier " + tier + ", centre " + cx + " " + cz + ", " + plan.lots.size() + " lots, failures " + fails);
        try (PrintWriter w = new PrintWriter(a[2])) {
            for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) for (int y = Math.max(50, floor(x, z) - 6); y < 190; y++) {
                BlockState s = get(new BlockPos(x, y, z));
                if (!s.isAir()) w.println(x + " " + y + " " + z + " " + str(s));
            }
        }
        System.exit(0);
    }

    static String root(Throwable t) { while (t.getCause() != null) t = t.getCause(); return t + " @" + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""); }

    static void buildRect(LevelAccessor lvl, SettlementPlan plan, BiomeCivPalette pal, Map<String, Integer> fails,
                          int minX, int minZ, int maxX, int maxZ) {
        for (int qx = minX >> 4; qx <= maxX >> 4; qx++) for (int qz = minZ >> 4; qz <= maxZ >> 4; qz++) {
            BoundingBox box = new BoundingBox(qx << 4, -60, qz << 4, (qx << 4) + 15, 319, (qz << 4) + 15);
            try { SettlementTerrainBuilder.placeTerrainOverlay(lvl, plan, box); } catch (Throwable t) { fails.merge("terrain " + root(t), 1, Integer::sum); }
            for (var lot : plan.lots) {
                BoundingBox wb = lot.worldBounds();
                if (!wb.intersects(box)) continue;
                try { BuildingRecipes.build(lvl, lot, pal, box); } catch (Throwable t) { fails.merge(lot.type() + " " + root(t), 1, Integer::sum); }
            }
        }
    }

    /** Exact walkable top height(s) in column (x, z) near hintY, rejecting water, rails, fences and blocked headroom. */
    static List<Double> standHeights(int x, int z, double hintY) {
        List<Double> out = new ArrayList<>();
        int lo = (int) Math.floor(hintY) - 4;
        int hi = (int) Math.floor(hintY) + 4;
        for (int y = lo; y <= hi; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = get(p);
            if (s.isAir() || !s.getFluidState().isEmpty()) continue;
            if (s.getBlock() instanceof com.projectzero.city.RailingBlock
                    || s.getBlock() instanceof FenceBlock
                    || s.getBlock() instanceof WallBlock
                    || s.getBlock() instanceof FenceGateBlock
                    || s.getBlock() instanceof DoorBlock) continue;
            double top;
            if (s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM) {
                top = y + 0.5;
            } else if (s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM) {
                top = y + 0.5;
            } else if (s.getBlock().defaultBlockState().is(Blocks.SNOW)) {
                top = y + 0.125;
            } else if (s.isSolid()) {
                top = y + 1.0;
            } else {
                continue;
            }
            if (hasHeadroom(x, top, z)) out.add(top);
        }
        return out;
    }

    static boolean hasHeadroom(int x, double feetY, int z) {
        int y0 = (int) Math.floor(feetY + 0.05);
        int y1 = (int) Math.floor(feetY + 1.75);
        for (int y = y0; y <= y1; y++) {
            BlockState s = get(new BlockPos(x, y, z));
            if (s.isAir() || s.getBlock() instanceof net.minecraft.world.level.block.WaterlilyBlock) continue;
            if (!s.getFluidState().isEmpty()) return false;
            if (s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM && y + 0.5 <= feetY + 0.05) continue;
            if (s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM && y + 0.5 <= feetY + 0.05) continue;
            if (s.getBlock() instanceof DoorBlock) continue;
            if (s.getBlock() instanceof com.projectzero.city.FacingPropBlock) continue;
            if (s.getBlock() instanceof com.projectzero.furniture.SeatBlock) continue;
            if (s.getBlock() instanceof com.projectzero.city.RailingBlock
                    || s.getBlock() instanceof FenceBlock
                    || s.getBlock() instanceof WallBlock
                    || s.isSolid()) return false;
        }
        return true;
    }

    static boolean canStepNoJump(double fromY, double toY, BlockPos toBlock) {
        double dy = toY - fromY;
        if (dy < -2.6) return false;
        if (dy <= 0.6) return true;
        // Climbing onto a bottom stair block is two 0.5-block steps (tread at +0.5, top at +1.0).
        BlockState toState = get(toBlock);
        return dy <= 1.05 && toState.getBlock() instanceof StairBlock
                && toState.getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM;
    }

    /** BFS walkability check allowing steps up to 0.6 blocks (half slabs & stairs), never a jump. */
    static boolean canWalkNoJump(int sx, int sz, double sHintY, int gx, int gz, int radius) {
        List<Double> starts = standHeights(sx, sz, sHintY);
        if (starts.isEmpty()) {
            // Try nearest walkable block within 2 blocks of start (e.g., if crystal pedestal sits on center).
            outer:
            for (int r = 1; r <= 3; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                List<Double> cand = standHeights(sx + dx, sz + dz, sHintY);
                if (!cand.isEmpty()) { sx += dx; sz += dz; starts = cand; break outer; }
            }
        }
        if (starts.isEmpty()) return false;
        double startY = starts.stream().min(Comparator.comparingDouble(h -> Math.abs(h - sHintY))).orElseThrow();
        record Node(int x, int z, int halfY) {}
        ArrayDeque<Node> q = new ArrayDeque<>();
        Set<Node> seen = new HashSet<>();
        Node s0 = new Node(sx, sz, (int) Math.round(startY * 2));
        q.add(s0);
        seen.add(s0);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            Node cur = q.poll();
            if (cur.x == gx && cur.z == gz) return true;
            double cy = cur.halfY * 0.5;
            for (int[] d : dirs) {
                int nx = cur.x + d[0], nz = cur.z + d[1];
                if (Math.abs(nx - sx) > radius || Math.abs(nz - sz) > radius) continue;
                for (double ny : standHeights(nx, nz, cy)) {
                    BlockPos toBlock = new BlockPos(nx, (int) Math.floor(ny - 0.1), nz);
                    if (!canStepNoJump(cy, ny, toBlock)) continue;
                    // On a stair, allow leaving from either its tread (+0.5) or its upper lip (+1.0).
                    Node next = new Node(nx, nz, (int) Math.round(ny * 2));
                    if (seen.add(next)) q.add(next);
                    if (get(toBlock).getBlock() instanceof StairBlock
                            && get(toBlock).getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM) {
                        double topY = toBlock.getY() + 1.0;
                        if (hasHeadroom(nx, topY, nz)) {
                            Node topNode = new Node(nx, nz, (int) Math.round(topY * 2));
                            if (seen.add(topNode)) q.add(topNode);
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Returns an open paving tile on the Market Square, outside the Awakening Crystal setting. */
    static BlockPos squareOpenPos(SettlementPlan plan) {
        int sx = plan.squareCenter.getX(), sz = plan.squareCenter.getZ(), sy = plan.squareCenter.getY();
        int r = SettlementPlan.crystalSettingRadius(plan.tier) + 2;
        for (int[] off : new int[][]{{0, r}, {r, 0}, {0, -r}, {-r, 0}, {r, r}, {-r, r}, {r, -r}, {-r, -r}}) {
            int x = sx + off[0], z = sz + off[1];
            if (plan.tileAt(x, z) == SettlementPlan.TILE_SQUARE
                    && standHeights(x, z, sy + 1.0).stream().anyMatch(h -> Math.abs(h - sy - 1.0) <= 1.0)) {
                return new BlockPos(x, sy, z);
            }
        }
        return plan.squareCenter;
    }

    static boolean checkLotusPark(SettlementPlan plan, SettlementPlan.BuildingLot park) {
        int w = park.width(), d = park.depth(), cx = w / 2;
        BlockPos doorOut = park.toWorld(cx, 0, -1);
        BlockPos pavilion = park.toWorld(cx, 1, 13);
        // Find the nearest street tile connected to the park's front footpath.
        BlockPos street = doorOut;
        int bestD = Integer.MAX_VALUE;
        for (int dz = -24; dz <= 24; dz++) for (int dx = -24; dx <= 24; dx++) {
            int tx = doorOut.getX() + dx, tz = doorOut.getZ() + dz;
            byte t = plan.tileAt(tx, tz);
            if (t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE || t == SettlementPlan.TILE_SQUARE) {
                int dd = Math.abs(dx) + Math.abs(dz);
                if (dd < bestD) { bestD = dd; street = new BlockPos(tx, plan.heightAt(tx, tz), tz); }
            }
        }
        Set<Long> fromStreet = reachableNoJump(street.getX(), street.getZ(), street.getY() + 1.0, 48);
        boolean toPavilion = fromStreet.contains(BlockPos.asLong(pavilion.getX(), 0, pavilion.getZ()));
        Set<Long> fromPav = reachableNoJump(pavilion.getX(), pavilion.getZ(), pavilion.getY() + 1.0, 48);
        boolean toStreet = fromPav.contains(BlockPos.asLong(street.getX(), 0, street.getZ()));

        // Watertightness check: no pond water block touches air at its side or below it.
        int waterBlocks = 0, leaks = 0, lotusPads = 0, lamps = 0;
        for (int lx = 0; lx < w; lx++) for (int lz = 0; lz < d; lz++) {
            BlockPos lp = park.toWorld(lx, 1, lz);
            BlockState above = get(lp);
            if (above.is(com.projectzero.registry.ModNature.LOTUS_PAD.get())
                    || above.is(com.projectzero.registry.ModNature.FLOWERING_LOTUS.get())) lotusPads++;
            if (get(park.toWorld(lx, 5, lz)).is(com.projectzero.registry.ModStreetscape.PROMENADE_LANTERN.get())) lamps++;
            BlockPos wp = park.toWorld(lx, 0, lz);
            if (!get(wp).is(Blocks.WATER)) continue;
            waterBlocks++;
            BlockPos below = wp.below();
            if (get(below).isAir()) { leaks++; System.err.println("LEAK below water at " + wp.toShortString()); }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos side = wp.relative(dir);
                if (get(side).isAir()) { leaks++; System.err.println("LEAK side " + dir + " at " + wp.toShortString()); }
            }
        }
        System.err.println("park at " + park.centerX() + "," + park.floorY() + "," + park.centerZ()
                + " street=" + street.toShortString() + " pav=" + pavilion.toShortString()
                + " street->pav=" + toPavilion + " pav->street=" + toStreet
                + " water=" + waterBlocks + " leaks=" + leaks + " lotus=" + lotusPads + " lanterns=" + lamps);
        return toPavilion && toStreet && waterBlocks > 0 && leaks == 0 && lotusPads > 0 && lamps >= 4;
    }

    /** Prints tiles and standing heights round the reached column nearest a goal, to find the step that broke a walk. */
    static void printFrontier(SettlementPlan plan, Set<Long> reached, int gx, int gz, int gy) {
        int bx = 0, bz = 0; double best = Double.MAX_VALUE;
        for (long k : reached) {
            double d = Math.hypot(BlockPos.getX(k) - gx, BlockPos.getZ(k) - gz);
            if (d < best) { best = d; bx = BlockPos.getX(k); bz = BlockPos.getZ(k); }
        }
        System.err.println("  frontier " + bx + "," + bz + " goal " + gx + "," + gy + "," + gz);
        for (int z = bz - 5; z <= bz + 5; z++) {
            StringBuilder sb = new StringBuilder("  ");
            for (int x = bx - 6; x <= bx + 6; x++) {
                List<Double> h = standHeights(x, z, plan.heightAt(x, z) + 1.0);
                sb.append(String.format("%s%2d:%-6s", reached.contains(BlockPos.asLong(x, 0, z)) ? "*" : " ",
                        plan.tileAt(x, z), h.isEmpty() ? "-" : String.valueOf(h.get(h.size() - 1))));
            }
            System.err.println(sb);
        }
    }

    static boolean checkSkywalkWalk(SettlementPlan plan, BlockPos swStart, BlockPos lookout) {
        BlockPos sq = squareOpenPos(plan);
        int radius = plan.plannedRadius + 80;
        Set<Long> fromSq = reachableNoJump(sq.getX(), sq.getZ(), sq.getY() + 1.0, radius);
        boolean sqToStart = fromSq.contains(BlockPos.asLong(swStart.getX(), 0, swStart.getZ()));
        boolean toLookout = fromSq.contains(BlockPos.asLong(lookout.getX(), 0, lookout.getZ()));
        Set<Long> fromStart = reachableNoJump(swStart.getX(), swStart.getZ(), swStart.getY() + 1.0, radius);
        boolean startToLookout = fromStart.contains(BlockPos.asLong(lookout.getX(), 0, lookout.getZ()));
        Set<Long> fromLookout = reachableNoJump(lookout.getX(), lookout.getZ(), lookout.getY() + 1.0, radius);
        boolean lookoutToStart = fromLookout.contains(BlockPos.asLong(swStart.getX(), 0, swStart.getZ()));
        boolean toSq = fromLookout.contains(BlockPos.asLong(sq.getX(), 0, sq.getZ()));
        BoundingBox b = SkywalkPlanner.bounds(plan);
        int railOverAir = 0;
        if (b != null) {
            for (var e : placed.entrySet()) {
                BlockState s = e.getValue();
                if (!s.is(com.projectzero.registry.ModStreetscape.BOARDWALK_RAILING.get())) continue;
                BlockPos p = BlockPos.of(e.getKey());
                if (!b.isInside(p)) continue;
                if (get(p.below()).isAir()) {
                    railOverAir++;
                    System.err.println("CHECK skywalk rail over nothing at " + p.toShortString());
                }
            }
        }
        System.err.println("skywalk start=" + swStart.toShortString() + " lookout=" + lookout.toShortString()
                + " sq->start=" + sqToStart + " start->lookout=" + startToLookout
                + " lookout->start=" + lookoutToStart + " lookout->sq=" + toSq
                + " (sq->lookout=" + toLookout + ", railOverAir=" + railOverAir + ")");
        if (!sqToStart) printFrontier(plan, fromSq, swStart.getX(), swStart.getZ(), swStart.getY());
        if (!startToLookout) printFrontier(plan, fromStart, lookout.getX(), lookout.getZ(), lookout.getY());
        if (!lookoutToStart) printFrontier(plan, fromLookout, swStart.getX(), swStart.getZ(), swStart.getY());
        if (!startToLookout || !lookoutToStart) {
            Set<Long> src = !startToLookout ? fromStart : fromLookout;
            int tx = !startToLookout ? lookout.getX() : swStart.getX();
            int tz = !startToLookout ? lookout.getZ() : swStart.getZ();
            int bx = 0, bz = 0; double bd = Double.MAX_VALUE;
            for (long k : src) {
                int x = BlockPos.getX(k), z = BlockPos.getZ(k);
                double d = Math.hypot(x - tx, z - tz);
                if (d < bd) { bd = d; bx = x; bz = z; }
            }
            System.err.println("  deck break (" + (!startToLookout ? "start->lookout" : "lookout->start") + ") at (" + bx + "," + bz + ") dist=" + String.format("%.1f", bd));
        }
        return toLookout && toSq && railOverAir == 0;
    }

    static boolean checkTerracedWalk(SettlementPlan plan) {
        List<SettlementPlan.BuildingLot> terraced = new ArrayList<>();
        for (var lot : plan.lots) if ("terraced".equals(lot.district())) terraced.add(lot);
        int balustrades = 0, stairTiles = 0, wallTiles = 0;
        for (int z = plan.mapOriginZ; z < plan.mapOriginZ + plan.mapSize; z++) {
            for (int x = plan.mapOriginX; x < plan.mapOriginX + plan.mapSize; x++) {
                byte t = plan.tileAt(x, z);
                if (t == SettlementPlan.TILE_STAIR_LANE) stairTiles++;
                if (t == SettlementPlan.TILE_TERRACE_WALL) wallTiles++;
            }
        }
        for (var s : placed.values()) if (s.is(com.projectzero.registry.ModStreetscape.STONE_BALUSTRADE.get())) balustrades++;
        System.err.println("terraced lots=" + terraced.size() + ", terraceWalls=" + wallTiles
                + ", balustrades=" + balustrades + ", stairLanes=" + stairTiles);
        if (terraced.isEmpty()) return false;
        for (var lot : terraced) System.err.println("  row home at " + lot.centerX() + "," + lot.floorY() + "," + lot.centerZ() + " facing " + lot.facing());
        int ok = 0, fail = 0;
        BlockPos start = squareOpenPos(plan);
        int sx = start.getX(), sz = start.getZ(), sy = start.getY();
        Set<Long> fromSquare = reachableNoJump(sx, sz, sy + 1.0, plan.plannedRadius + 40);
        System.err.println("reachable from square (" + sx + "," + sy + "," + sz + "): " + fromSquare.size() + " columns");
        for (var lot : terraced) {
            int[] dl = lot.type().doorOutsideLocal(lot.width(), lot.depth());
            BlockPos door = lot.toWorld(dl[0], 0, dl[1]);
            boolean reached = fromSquare.contains(BlockPos.asLong(door.getX(), 0, door.getZ()));
            if (reached) ok++;
            else {
                fail++;
                Set<Long> fromDoor = reachableNoJump(door.getX(), door.getZ(), lot.floorY() + 1.0, 48);
                System.err.println("FAIL terraced door unreachable without jump: lot #" + lot.index()
                        + " door=" + door.toShortString() + " floorY=" + lot.floorY()
                        + " (door reaches " + fromDoor.size() + " cols, stands=" + standHeights(door.getX(), door.getZ(), lot.floorY() + 1.0) + ")");
                // Print the frontier nearest the square to locate the exact step break.
                if (fail == 1) {
                    int bx = door.getX(), bz = door.getZ();
                    double bestD = Double.MAX_VALUE;
                    for (long k : fromDoor) {
                        int x = BlockPos.getX(k), z = BlockPos.getZ(k);
                        double d = Math.hypot(x - sx, z - sz);
                        if (d < bestD) { bestD = d; bx = x; bz = z; }
                    }
                    System.err.println("  door frontier nearest square: (" + bx + "," + bz + ") dist=" + String.format("%.1f", bestD)
                            + " tile=" + plan.tileAt(bx, bz) + " stand=" + standHeights(bx, bz, lot.floorY() + 1.0));
                    for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                        if (dx == 0 && dz == 0) continue;
                        int nx = bx + dx, nz = bz + dz;
                        if (Math.abs(dx) + Math.abs(dz) == 1) {
                            System.err.println("    nbr (" + nx + "," + nz + ") tile=" + plan.tileAt(nx, nz)
                                    + " stand=" + standHeights(nx, nz, lot.floorY() + 1.0)
                                    + " blockAt=" + str(get(new BlockPos(nx, lot.floorY(), nz)))
                                    + " above=" + str(get(new BlockPos(nx, lot.floorY() + 1, nz))));
                        }
                    }
                    // Also print square frontier nearest door.
                    int qx = sx, qz = sz;
                    double bestQ = Double.MAX_VALUE;
                    for (long k : fromSquare) {
                        int x = BlockPos.getX(k), z = BlockPos.getZ(k);
                        double d = Math.hypot(x - door.getX(), z - door.getZ());
                        if (d < bestQ) { bestQ = d; qx = x; qz = z; }
                    }
                    System.err.println("  square frontier nearest door: (" + qx + "," + qz + ") dist=" + String.format("%.1f", bestQ)
                            + " tile=" + plan.tileAt(qx, qz) + " stand=" + standHeights(qx, qz, sy + 1.0));
                }
            }
        }
        System.err.println("terraced doors reachable=" + ok + "/" + terraced.size());
        return fail == 0;
    }

    static Set<Long> reachableNoJump(int sx, int sz, double sHintY, int radius) {
        List<Double> starts = standHeights(sx, sz, sHintY);
        if (starts.isEmpty()) {
            outer:
            for (int r = 1; r <= 3; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                List<Double> cand = standHeights(sx + dx, sz + dz, sHintY);
                if (!cand.isEmpty()) { sx += dx; sz += dz; starts = cand; break outer; }
            }
        }
        Set<Long> cols = new HashSet<>();
        if (starts.isEmpty()) return cols;
        double startY = starts.stream().min(Comparator.comparingDouble(h -> Math.abs(h - sHintY))).orElseThrow();
        record Node(int x, int z, int halfY) {}
        ArrayDeque<Node> q = new ArrayDeque<>();
        Set<Node> seen = new HashSet<>();
        Node s0 = new Node(sx, sz, (int) Math.round(startY * 2));
        q.add(s0);
        seen.add(s0);
        cols.add(BlockPos.asLong(sx, 0, sz));
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            Node cur = q.poll();
            double cy = cur.halfY * 0.5;
            for (int[] d : dirs) {
                int nx = cur.x + d[0], nz = cur.z + d[1];
                if (Math.abs(nx - sx) > radius || Math.abs(nz - sz) > radius) continue;
                for (double ny : standHeights(nx, nz, cy)) {
                    BlockPos toBlock = new BlockPos(nx, (int) Math.floor(ny - 0.1), nz);
                    if (!canStepNoJump(cy, ny, toBlock)) continue;
                    Node next = new Node(nx, nz, (int) Math.round(ny * 2));
                    if (seen.add(next)) { q.add(next); cols.add(BlockPos.asLong(nx, 0, nz)); }
                    if (get(toBlock).getBlock() instanceof StairBlock
                            && get(toBlock).getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM) {
                        double topY = toBlock.getY() + 1.0;
                        if (hasHeadroom(nx, topY, nz)) {
                            Node topNode = new Node(nx, nz, (int) Math.round(topY * 2));
                            if (seen.add(topNode)) { q.add(topNode); cols.add(BlockPos.asLong(nx, 0, nz)); }
                        }
                    }
                }
            }
        }
        return cols;
    }

    /** Lone rails, rails joined to nothing, rails with no floor, and NPC beds that are not there. */
    static void check(SettlementPlan plan, int cx, int cz, int r) throws Exception {
        Method mark = SettlementBuilder.class.getDeclaredMethod("collectMarkersFromPlan", SettlementPlan.class);
        mark.setAccessible(true);
        var markers = (Map<SettlementPlan.BuildingLot, BuildingKit.LotMarkers>) mark.invoke(null, plan);
        Map<String, Integer> n = new TreeMap<>();
        placed.forEach((k, s) -> {
            BlockPos p = BlockPos.of(k);
            String name = modName.getOrDefault(s.getBlock(), "");
            if (name.isEmpty()) return;
            n.merge(name.substring(12), 1, Integer::sum);
            if (!(s.getBlock() instanceof com.projectzero.city.RailingBlock)) return;
            if (Math.abs(p.getX() - cx) >= r - 1 || Math.abs(p.getZ() - cz) >= r - 1) return;
            int links = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (s.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d))) {
                links++;
                if (get(p.relative(d)).isAir()) n.merge("CHECK rail joined to air", 1, Integer::sum);
            }
            if (links == 0) n.merge("CHECK lone rail", 1, Integer::sum);
            if (get(p.below()).isAir()) n.merge("CHECK rail over nothing: " + str(get(p.below())), 1, Integer::sum);
        });
        for (var lot : plan.lots) if ((lot.type() == BuildingType.APARTMENT_BLOCK || lot.type() == BuildingType.SHOP_ROW)
                && Math.abs(lot.centerX() - cx) < r - 12 && Math.abs(lot.centerZ() - cz) < r - 12) {
            n.merge("lots " + lot.type(), 1, Integer::sum);
            for (BlockPos b : markers.get(lot).beds) n.merge(get(b).getBlock() instanceof BedBlock ? "beds found" : "CHECK bed missing", 1, Integer::sum);
        }
        int near = 0;
        for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) if (plan.tileAt(x, z) == SettlementPlan.TILE_QUAY_PROMENADE) near++;
        n.merge("promenade tiles planned", near, Integer::sum);
        System.err.println(n);
    }
}
