package com.projectzero.worldgen.civ.building;

import com.projectzero.worldgen.civ.*;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.io.PrintWriter;
import java.lang.reflect.*;
import java.util.*;

/**
 * Builds the old houses (OldTownHouses) one at a time on a flat field without a game, writes each to OUT/id.txt for
 * scene_preview.py, and walks through it: every bed, waypoint stone and floor must be reached from the gate without a
 * jump. Needs CityDump on the class path; see README.md.
 *
 * Args: outDir palette seed [id ...]   -Dpieces=true builds chunk by chunk as worldgen does.
 */
public final class HouseDump {
    static final Map<Long, BlockState> placed = new HashMap<>();
    static final int G = 64;

    static BlockState get(BlockPos p) {
        BlockState s = placed.get(p.asLong());
        return s != null ? s : p.getY() < G ? Blocks.DIRT.defaultBlockState() : p.getY() == G ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    public static void main(String[] a) throws Exception {
        Class<?> city = Class.forName("CityDump");
        Method boot = city.getDeclaredMethod("boot"), str = city.getDeclaredMethod("str", BlockState.class);
        boot.setAccessible(true);
        str.setAccessible(true);
        boot.invoke(null);
        LevelAccessor lvl = (LevelAccessor) Proxy.newProxyInstance(HouseDump.class.getClassLoader(), new Class<?>[]{LevelAccessor.class}, (p, m, x) -> switch (m.getName()) {
            case "getBlockState" -> get((BlockPos) x[0]);
            case "getFluidState" -> get((BlockPos) x[0]).getFluidState();
            case "isEmptyBlock" -> get((BlockPos) x[0]).isAir();
            case "getBlockEntity" -> null;
            case "setBlock" -> { placed.put(((BlockPos) x[0]).asLong(), (BlockState) x[1]); yield true; }
            case "getHeight" -> x == null ? 384 : G + 1;
            case "getMinBuildHeight" -> -64;
            case "getMaxBuildHeight" -> 320;
            case "isClientSide" -> false;
            case "getRawBrightness", "getMaxLocalRawBrightness" -> 15;
            case "getRandom" -> net.minecraft.util.RandomSource.create(1);
            case "hashCode" -> 1;
            case "equals" -> p == x[0];
            case "toString" -> "field";
            default -> { if (m.isDefault()) yield InvocationHandler.invokeDefault(p, m, x); throw new UnsupportedOperationException(m.getName()); }
        });
        BuildingKit.AUDIT_GROUND.set((x, z) -> G);
        BiomeCivPalette pal = BiomeCivPalette.byId(a[1]);
        long seed = Long.parseLong(a[2]);
        Set<String> only = new HashSet<>(Arrays.asList(a).subList(3, a.length));
        for (BuildingType t : BuildingType.values()) {
            if (!OldTownHouses.is(t) || !only.isEmpty() && !only.contains(t.id())) continue;
            placed.clear();
            var lot = new SettlementPlan.BuildingLot(0, t, "x", 0, G, 0, t.baseWidth(), t.baseDepth(), Direction.byName(System.getProperty("facing", "north")), seed);
            long t0 = System.nanoTime();
            HouseSketch h = OldTownHouses.sketch(lot, pal);
            long ms = (System.nanoTime() - t0) / 1000000;
            if (Boolean.getBoolean("pieces")) {
                BoundingBox wb = lot.worldBounds();
                for (int qx = wb.minX() >> 4; qx <= wb.maxX() >> 4; qx++) for (int qz = wb.minZ() >> 4; qz <= wb.maxZ() >> 4; qz++)
                    BuildingRecipes.build(lvl, lot, pal, new BoundingBox(qx << 4, -60, qz << 4, (qx << 4) + 15, 319, (qz << 4) + 15));
            } else BuildingRecipes.build(lvl, lot, pal, null);
            System.out.println("== " + t.id() + " " + lot.width() + "x" + lot.depth() + " high " + h.highest() + "/" + t.heightAbove() + " beds " + h.beds.size() + "/" + t.bedSlots()
                    + " stones " + h.stones.size() + " work " + (h.work != null) + " common " + (h.common != null) + " sketch " + ms + " ms");
            check(lvl, lot, h);
            try (PrintWriter w = new PrintWriter(a[0] + "/" + t.id() + ".txt")) {
                int rx = lot.worldBounds().getXSpan() / 2 + 2, rz = lot.worldBounds().getZSpan() / 2 + 2;
                for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) for (int y = G - 1; y < G + 60; y++) {
                    BlockState s = get(new BlockPos(x, y, z));
                    if (!s.isAir()) w.println(x + " " + y + " " + z + " " + str.invoke(null, s));
                    if (s.getBlock() instanceof com.projectzero.city.MillWheelBlock b) wheel(w, x, y, z, 180 - s.getValue(HorizontalDirectionalBlock.FACING).toYRot(), b.sails);
                }
            }
        }
        System.exit(0);
    }

    /** The turning parts as client.city.MillWheelClient draws them, stopped at 20 degrees. */
    static void wheel(PrintWriter w, int x, int y, int z, float yaw, boolean sails) {
        String at = "@" + x + " " + y + " " + z + " " + yaw + " ", m = " projectzero:block/";
        if (sails) for (int i = 0; i < 4; i++) {
            w.println(at + (20 + 90 * i) + " 0 -0.62 0.7" + m + "windmill_spar");
            for (int k = 0; k < 3; k++) w.println(at + (20 + 90 * i) + " 11 -0.62 " + (2.4 + 2 * k) + m + "windmill_cloth");
        } else for (int i = 0; i < 12; i++) {
            w.println(at + (20 + 30 * i) + " 0 0 3.5" + m + "water_wheel_rim");
            if (i % 2 == 0) w.println(at + (20 + 30 * i) + " 0 0 1.9" + m + "water_wheel_spoke");
        }
    }

    // -------------------------------------------------- walking

    record Node(int x, int z, int half) {}

    /** Heights (in half blocks) a walker can stand at in a column. */
    static List<Integer> stands(int x, int z, int lo, int hi) {
        List<Integer> out = new ArrayList<>();
        for (int y = lo; y <= hi; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = get(p);
            if (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof IronBarsBlock) continue;
            if (s.getBlock() instanceof LadderBlock) { out.add(2 * y); out.add(2 * y + 2); continue; }
            if (s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == Half.BOTTOM) {
                if (room(x, 2 * y + 1, z, true)) out.add(2 * y + 1);
                if (room(x, 2 * y + 2, z, true)) out.add(2 * y + 2);
                continue;
            }
            var shape = s.getCollisionShape(EmptyBlockGetter.INSTANCE, p);
            if (shape.isEmpty()) continue;
            int top = (int) Math.round((y + shape.max(Direction.Axis.Y)) * 2);
            if (room(x, top, z, false)) out.add(top);
        }
        return out;
    }

    static boolean room(int x, int half, int z, boolean thin) {
        double feet = half / 2.0, e = thin ? 0.35 : 0.2;
        AABB me = new AABB(e, feet + 0.13, e, 1 - e, feet + 1.8, 1 - e);
        for (int y = (int) Math.floor(feet); y <= (int) Math.floor(feet + 1.8); y++) {
            BlockState s = get(new BlockPos(x, y, z));
            if (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof LadderBlock) continue;
            if (y == Math.floorDiv(half, 2) && half % 2 != 0) continue;
            for (AABB b : s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) if (b.move(0, y, 0).intersects(me)) return false;
        }
        return true;
    }

    static void check(LevelAccessor lvl, SettlementPlan.BuildingLot lot, HouseSketch h) {
        BoundingBox wb = lot.worldBounds();
        int[] dl = lot.type().doorOutsideLocal(lot.width(), lot.depth());
        BlockPos gate = lot.toWorld(dl[0], 0, dl[1]);
        Set<Node> seen = new HashSet<>();
        ArrayDeque<Node> todo = new ArrayDeque<>();
        Node start = new Node(gate.getX(), gate.getZ(), 2 * G + 2);
        seen.add(start);
        todo.add(start);
        while (!todo.isEmpty()) {
            Node c = todo.poll();
            int cy = Math.floorDiv(c.half, 2);
            BlockState at = get(new BlockPos(c.x, cy, c.z)), under = get(new BlockPos(c.x, cy - 1, c.z));
            List<Node> next = new ArrayList<>();
            if (at.getBlock() instanceof LadderBlock) next.add(new Node(c.x, c.z, c.half + 2));
            if (under.getBlock() instanceof LadderBlock) next.add(new Node(c.x, c.z, c.half - 2));
            BlockState own = get(new BlockPos(c.x, Math.floorDiv(c.half - 1, 2), c.z));
            if (own.getBlock() instanceof StairBlock) {
                int y = Math.floorDiv(c.half - 1, 2);
                for (int k = 1; k <= 2; k++) if (room(c.x, 2 * y + k, c.z, true)) next.add(new Node(c.x, c.z, 2 * y + k));
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = c.x + d.getStepX(), nz = c.z + d.getStepZ();
                if (nx < wb.minX() - 1 || nz < wb.minZ() - 1 || nx > wb.maxX() + 1 || nz > wb.maxZ() + 1) continue;
                for (int half : stands(nx, nz, cy - 4, cy + 1)) {
                    if (half - c.half > 1 || c.half - half > 6) continue;
                    BlockState to = get(new BlockPos(nx, Math.floorDiv(half - 1, 2), nz));
                    if (to.getBlock() instanceof StairBlock && to.getValue(StairBlock.HALF) == Half.BOTTOM && half % 2 != 0 && d == to.getValue(StairBlock.FACING).getOpposite()) continue;
                    if (half < c.half - 1 && !room(nx, c.half, nz, false)) continue;
                    next.add(new Node(nx, nz, half));
                }
            }
            for (Node n : next) if (seen.add(n)) todo.add(n);
        }
        List<String> bad = new ArrayList<>();
        for (BlockPos p : marks(lot, h, h.beds)) if (!near(seen, p)) bad.add("bed " + local(lot, p));
        for (BlockPos p : marks(lot, h, h.stones)) if (!near(seen, p)) bad.add("waypoint " + local(lot, p));
        for (HouseSketch.Storey s : h.storeys) {
            int all = 0, hit = 0;
            StringBuilder miss = new StringBuilder();
            for (int x = s.x0; x <= s.x1; x++) for (int z = s.z0; z <= s.z1; z++) {
                if (!s.floor || !s.inside(x, z)) continue;
                BlockPos p = lot.toWorld(h.at(x), s.y0, z);
                int top = 2 * p.getY() + 2;
                if (!get(p).isSolid() || get(p).getBlock() instanceof StairBlock || !room(p.getX(), top, p.getZ(), false)) continue;
                all++;
                if (seen.contains(new Node(p.getX(), p.getZ(), top))) hit++;
                else if (miss.length() < 60) miss.append(" ").append(x).append(",").append(z);
            }
            if (all > 0 && hit < all) bad.add("floor y" + s.y0 + " (" + s.x0 + "," + s.z0 + ")-(" + s.x1 + "," + s.z1 + ") reached " + hit + " of " + all + ":" + miss);
        }
        Map<String, List<String>> loose = new TreeMap<>();
        for (int x = wb.minX(); x <= wb.maxX(); x++) for (int z = wb.minZ(); z <= wb.maxZ(); z++) for (int y = G; y < G + 60; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = get(p);
            if (s.isAir()) continue;
            boolean ok;
            try { ok = s.canSurvive(lvl, p); } catch (Throwable t) { ok = true; }
            if (ok && s.isSolid()) {
                ok = false;
                for (Direction d : Direction.values()) ok |= !get(p.relative(d)).isAir();
            }
            if (!ok && !(s.getBlock() instanceof BushBlock)) loose.computeIfAbsent(s.getBlock().getDescriptionId(), k -> new ArrayList<>()).add(local(lot, p));
        }
        loose.forEach((k, v) -> bad.add("loose " + k + " x" + v.size() + " " + v.subList(0, Math.min(4, v.size()))));
        for (String s : bad) System.out.println("   CHECK " + s);
    }

    static String local(SettlementPlan.BuildingLot lot, BlockPos p) {
        for (int x = -4; x < lot.width() + 4; x++) for (int z = -4; z < lot.depth() + 4; z++) {
            BlockPos q = lot.toWorld(x, 0, z);
            if (q.getX() == p.getX() && q.getZ() == p.getZ()) return x + "," + (p.getY() - G) + "," + z;
        }
        return p.toShortString();
    }

    static List<BlockPos> marks(SettlementPlan.BuildingLot lot, HouseSketch h, List<int[]> of) {
        List<BlockPos> out = new ArrayList<>();
        for (int[] b : of) out.add(lot.toWorld(h.at(b[0]), b[1], b[2]).immutable());
        return out;
    }

    static boolean near(Set<Node> seen, BlockPos p) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int q = -1; q <= 1; q++) if (seen.contains(new Node(p.getX() + x, p.getZ() + z, 2 * p.getY() + q))) return true;
        return false;
    }
}
