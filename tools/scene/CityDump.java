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
 * -Dsteep=true raises the land straight out of the water.
 */
public final class CityDump {
    static final Map<Long, BlockState> placed = new HashMap<>();
    static final Map<Block, String> modName = new IdentityHashMap<>();
    static long seed;
    static final boolean STEEP = Boolean.getBoolean("steep");
    static final String FOCUS = System.getProperty("focus", "");
    static final Continent CONTINENT = Continent.byNumber(Integer.getInteger("continent", 1));

    /** Shore along z = -60 with a wavy edge, land rising to the south in soft terraces. */
    static int floor(int x, int z) {
        double shore = -60 + 9 * Math.sin(x / 47.0 + seed) + 4 * Math.sin(x / 17.0);
        double in = z - shore;
        if (in < 0) return (int) Math.max(52, 62 + in * 0.7);
        if (STEEP) return (int) (66 + Math.min(14, in * 0.25)); // a high bank straight out of the water
        return Math.max(63, (int) (64 + Math.min(16, Math.max(0, in - 30) * 0.11) + 1.6 * Math.sin(x / 39.0 + z / 51.0)));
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
        for (String c : new String[]{"ModCity", "ModSkyline", "ModStreetscape", "ModFurniture", "ModNature", "ModTransit"}) Class.forName("com.projectzero.registry." + c).getMethod("init").invoke(null);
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
            public String paletteIdAt(int x, int z) { return CONTINENT == Continent.SECOND ? "modern" : "plains"; }
            public boolean isAllowedBiome(int x, int z) { return true; }
        };
        SettlementPlan plan = SettlementPlanner.plan(sampler, 0, 40, seed, CivilizationTierRegistry.tier(CONTINENT, tier));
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
