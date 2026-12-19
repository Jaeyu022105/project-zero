package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModSkyline;
import com.projectzero.city.RoadMarkingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import static com.projectzero.worldgen.civ.building.ModernBuildings.*;

/**
 * The capital's airport (DESIGN-DOCUMENT §16f, §16j): the only way to another continent. A {@code w} x {@code d}
 * field outside the city walls, front (z = 0) toward the city:
 * <pre>
 *   z 0           fence line and gate
 *   z 1..12       terminal (glass and steel), control tower, hangar
 *   z 13..27      apron with a parked airliner
 *   z 28..31      taxiway
 *   z 33..d-3     runway with centre line, piano-key thresholds and edge lights
 * </pre>
 * The plane is block-built scenery; boarding a real flight is the continental travel work (§16g).
 */
final class Airport {
    private Airport() {}

    private static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    static void build(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        double sz = d / 48.0; // the 120 x 40 fallback lot squeezes the bands
        int termZ1 = (int) (12 * sz), apronZ1 = (int) (27 * sz), taxiZ0 = apronZ1 + 1, taxiZ1 = (int) (31 * sz);
        int runZ0 = taxiZ1 + 2, runZ1 = d - 3;
        int runMid = (runZ0 + runZ1) / 2;

        grade(ctx, w, d);
        BlockState apron = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        BlockState asphalt = ModCity.ASPHALT.get().defaultBlockState();
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            BlockState s;
            if (z >= runZ0 && z <= runZ1) {
                boolean key = (x >= 3 && x <= 8) || (x >= w - 9 && x <= w - 4);
                boolean centre = z == runMid && x > 12 && x < w - 13 && (x / 5) % 2 == 0;
                if (key && (z - runZ0) % 3 != 2 && z != runZ0 && z != runZ1) {
                    s = ModSkyline.RUNWAY_MARKING.get().defaultBlockState()
                            .setValue(RoadMarkingBlock.AXIS, ctx.worldAxis(Direction.Axis.X));
                } else if (centre) {
                    s = ModCity.ASPHALT_LINE.get().defaultBlockState()
                            .setValue(RoadMarkingBlock.AXIS, ctx.worldAxis(Direction.Axis.X));
                } else if ((z == runZ0 || z == runZ1) && x % 6 == 0) {
                    s = Blocks.SEA_LANTERN.defaultBlockState();   // edge lights flush in the tarmac
                } else {
                    s = asphalt;
                }
            } else if (z >= taxiZ0 && z <= taxiZ1) {
                s = (z == (taxiZ0 + taxiZ1) / 2 && x % 2 == 0) ? Blocks.YELLOW_CONCRETE.defaultBlockState() : asphalt;
            } else if (z > termZ1 && z <= apronZ1) {
                s = apron;
            } else {
                s = Blocks.GRASS_BLOCK.defaultBlockState();
            }
            ctx.set(x, 0, z, s);
        }
        // Perimeter fence of iron bars, a gate in the middle of the front.
        for (int x = 0; x < w; x++) {
            if (Math.abs(x - w / 2) > 3) ctx.set(x, 1, 0, pane(ctx, Blocks.IRON_BARS, Direction.Axis.X));
            ctx.set(x, 1, d - 1, pane(ctx, Blocks.IRON_BARS, Direction.Axis.X));
        }
        for (int z = 0; z < d; z++) {
            ctx.set(0, 1, z, pane(ctx, Blocks.IRON_BARS, Direction.Axis.Z));
            ctx.set(w - 1, 1, z, pane(ctx, Blocks.IRON_BARS, Direction.Axis.Z));
        }

        int termX0 = w / 5, termX1 = termX0 + Math.min(60, w / 3);
        terminal(ctx, termX0, termX1, 1, termZ1);
        int towerX = termX1 + 6;
        controlTower(ctx, towerX, 3);
        int hangX0 = towerX + 10, hangX1 = Math.min(w - 4, hangX0 + 36);
        if (hangX1 - hangX0 >= 18) hangar(ctx, hangX0, hangX1, 2, apronZ1 - 1);
        // Paved walk from the gate to the terminal doors.
        for (int z = 0; z <= 1; z++) for (int x = w / 2 - 2; x <= w / 2 + 2; x++) ctx.set(x, 0, z, ModCity.PAVING_SLABS.get().defaultBlockState());
        for (int x = Math.min(w / 2, (termX0 + termX1) / 2); x <= Math.max(w / 2, (termX0 + termX1) / 2); x++) {
            ctx.set(x, 0, 1, ModCity.PAVING_SLABS.get().defaultBlockState());
        }
        plane(ctx, termX0 + 4, (termZ1 + apronZ1) / 2 + 1, Math.min(30, termX1 - termX0 - 6), apronZ1 - termZ1 - 2);
    }

    /** Levels the whole field at the lot floor: cuts hills, fills hollows a few blocks deep with stone. */
    private static void grade(BuildingKit.BuildCtx ctx, int w, int d) {
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            BlockPos base = ctx.world(x, 0, z);
            if (ctx.clip != null && !ctx.clip.isInside(base)) continue;
            for (int y = 1; y <= 22; y++) {
                BlockPos up = base.above(y);
                if (ctx.clip != null && !ctx.clip.isInside(up)) break;
                if (!ctx.level.getBlockState(up).isAir()) ctx.setWorld(up, Blocks.AIR.defaultBlockState());
            }
            for (int y = 1; y <= 12; y++) {
                BlockPos down = base.below(y);
                if (ctx.clip != null && !ctx.clip.isInside(down)) break;
                BlockState cur = ctx.level.getBlockState(down);
                if (cur.isSolid() && cur.getFluidState().isEmpty()) break;
                ctx.setWorld(down, y <= 2 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
        }
    }

    /** Terminal: two storeys of curtain glass on steel, a wavy roof, check-in desks, seats and a waypoint stone. */
    private static void terminal(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1) {
        BlockState steel = ModSkyline.BRUSHED_STEEL.get().defaultBlockState();
        Facade f = new Facade(steel, steel, steel, ModSkyline.CURTAIN_GLASS_PANE.get(), 4, true);
        int h = 6;
        storey(ctx, x0, z0, x1, z1, 0, h, f, ModSkyline.TERRAZZO.get().defaultBlockState(), true);
        storey(ctx, x0, z0, x1, z1, h, h, f, ModSkyline.TERRAZZO.get().defaultBlockState(), false);
        // Wave roof: a slab line rising and falling along the length.
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            int bump = (int) Math.round(1.5 + 1.5 * Math.sin((x - x0) / 6.0));
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                ctx.set(x, 2 * h + bump, z, top(Blocks.SMOOTH_QUARTZ_SLAB));
                for (int y = 2 * h; y < 2 * h + bump; y++) {
                    boolean edge = z == z0 - 1 || z == z1 + 1 || x == x0 - 1 || x == x1 + 1;
                    ctx.set(x, y, z, edge ? steel : Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
        }
        int cx = (x0 + x1) / 2;
        // Doors toward the city and toward the apron.
        for (int x = cx - 1; x <= cx + 1; x++) {
            ctx.set(x, 1, z0, Blocks.AIR.defaultBlockState());
            ctx.set(x, 2, z0, Blocks.AIR.defaultBlockState());
            ctx.set(x, 1, z1, Blocks.AIR.defaultBlockState());
            ctx.set(x, 2, z1, Blocks.AIR.defaultBlockState());
        }
        // Check-in desks along the front, rows of seats toward the apron, departure screens.
        for (int x = x0 + 3; x <= x1 - 3; x++) {
            if (Math.abs(x - cx) <= 2) continue;
            ctx.set(x, 1, z0 + 3, top(Blocks.SMOOTH_QUARTZ_SLAB));
            if (x % 4 == 0) ctx.set(x, 1, z0 + 4, Blocks.BARREL.defaultBlockState());
            if (x % 2 == 0) ctx.set(x, 1, z1 - 2, BuildingKit.stair(Blocks.WAXED_CUT_COPPER_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            if (x % 6 < 3) ctx.set(x, 4, z0 + 1, ModSkyline.LED_SCREEN.get().defaultBlockState()
                    .setValue(com.projectzero.city.ScreenBlock.FACING, ctx.worldDir(Direction.SOUTH)));
        }
        BuildingKit.placeWaypointStone(ctx, x0 + 2, 1, (z0 + z1) / 2);
        for (int x = x0 + 4; x <= x1 - 4; x += 6) {
            ceilingLight(ctx, x, h, (z0 + z1) / 2);
            ceilingLight(ctx, x, 2 * h, (z0 + z1) / 2);
        }
        stairFlight(ctx, x1 - h - 1, z1 - 1, 0, h, Blocks.POLISHED_ANDESITE_STAIRS);
        // Name band over the city doors.
        for (int x = cx - 6; x <= cx + 6; x++) {
            ctx.set(x, h - 1, z0 - 1, x % 2 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState());
        }
        ctx.markers.workSpot = ctx.world(cx + 4, 1, z0 + 4);
    }

    /** Control tower: a concrete shaft with a ladder and a glass cab on top. */
    private static void controlTower(BuildingKit.BuildCtx ctx, int x0, int z0) {
        int shaft = 26;
        BlockState concrete = ModCity.CAST_CONCRETE.get().defaultBlockState();
        for (int y = 0; y <= shaft; y++) for (int x = x0; x <= x0 + 3; x++) for (int z = z0; z <= z0 + 3; z++) {
            boolean edge = x == x0 || x == x0 + 3 || z == z0 || z == z0 + 3;
            ctx.set(x, y, z, y == 0 || edge ? concrete : Blocks.AIR.defaultBlockState());
        }
        BuildingKit.placeInteriorLadder(ctx, x0 + 1, z0 + 2, 1, shaft + 1, Direction.NORTH);
        ctx.set(x0 + 1, 1, z0, Blocks.IRON_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(x0 + 1, 2, z0, Blocks.IRON_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, ctx.worldDir(Direction.NORTH))
                .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        ctx.set(x0 + 2, 1, z0 - 1, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ButtonBlock.FACING, ctx.worldDir(Direction.NORTH)));
        int cy = shaft + 1;
        for (int x = x0 - 2; x <= x0 + 5; x++) for (int z = z0 - 2; z <= z0 + 5; z++) {
            boolean edge = x == x0 - 2 || x == x0 + 5 || z == z0 - 2 || z == z0 + 5;
            ctx.set(x, cy - 1, z, concrete);
            for (int y = cy; y <= cy + 2; y++) {
                ctx.set(x, y, z, edge ? pane(ctx, ModSkyline.CURTAIN_GLASS_PANE.get(),
                        (z == z0 - 2 || z == z0 + 5) ? Direction.Axis.X : Direction.Axis.Z) : Blocks.AIR.defaultBlockState());
            }
            ctx.set(x, cy + 3, z, edge ? ModSkyline.BRUSHED_STEEL.get().defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
        }
        ctx.set(x0 + 1, cy - 1, z0 + 2, Blocks.LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));
        for (int x = x0 - 1; x <= x0 + 4; x++) ctx.set(x, cy, z0 + 4, top(Blocks.SMOOTH_STONE_SLAB));
        ctx.set(x0 + 1, cy + 4, z0 + 1, Blocks.LIGHTNING_ROD.defaultBlockState());
        ctx.set(x0 + 2, cy + 4, z0 + 2, Blocks.RED_STAINED_GLASS.defaultBlockState());
        ctx.set(x0 + 2, cy + 3, z0 + 2, Blocks.SEA_LANTERN.defaultBlockState());
    }

    /** Hangar: a barrel-vaulted steel shed open to the apron. */
    private static void hangar(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1) {
        BlockState steel = ModSkyline.BRUSHED_STEEL.get().defaultBlockState();
        int span = x1 - x0, rise = Math.max(10, span / 3);
        for (int x = x0; x <= x1; x++) {
            double t = (x - x0) / (double) span;           // 0..1 across
            int hgt = (int) Math.round(rise * Math.sin(Math.PI * t)) + 2;
            for (int z = z0; z <= z1; z++) {
                ctx.set(x, 0, z, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
                ctx.set(x, hgt, z, (z % 4 == 0) ? ModSkyline.STEEL_BEAM.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, ctx.worldAxis(Direction.Axis.X)) : steel);
                for (int y = 1; y < hgt; y++) {
                    boolean wall = x == x0 || x == x1 || z == z0;
                    ctx.set(x, y, z, wall ? steel : Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int x = x0 + 3; x <= x1 - 3; x += 5) ceilingLight(ctx, x, (int) Math.round(rise * 0.9), (z0 + z1) / 2);
        ctx.set(x0 + 2, 1, z0 + 1, Blocks.ANVIL.defaultBlockState());
        ctx.set(x0 + 3, 1, z0 + 1, Blocks.SMITHING_TABLE.defaultBlockState());
        ctx.set(x0 + 4, 1, z0 + 1, Blocks.BARREL.defaultBlockState());
    }

    /**
     * A parked airliner, nose toward +x: a white fuselage with a window line and a blue cheat stripe, swept wings with
     * engines, a tail fin and tailplanes. {@code len} long, wings {@code span} wide, centred on {@code zc}.
     */
    private static void plane(BuildingKit.BuildCtx ctx, int x0, int zc, int len, int span) {
        if (len < 16 || span < 7) return;
        BlockState hull = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState belly = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        BlockState stripe = Blocks.BLUE_CONCRETE.defaultBlockState();
        int x1 = x0 + len - 1, y0 = 2;
        for (int x = x0; x <= x1; x++) {
            boolean nose = x >= x1 - 1, tail = x <= x0 + 2;
            for (int dz = -1; dz <= 1; dz++) for (int dy = 0; dy <= 2; dy++) {
                if ((nose || tail) && Math.abs(dz) == 1 && dy != 1) continue;
                if (x == x1 && (dz != 0 || dy == 2)) continue;
                BlockState s = dy == 0 ? belly : hull;
                if (dy == 1 && Math.abs(dz) == 1 && !nose && !tail) s = (x % 2 == 0) ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : stripe;
                if (x == x1 - 1 && dy == 2 && dz == 0) s = Blocks.BLACK_STAINED_GLASS.defaultBlockState(); // cockpit
                ctx.set(x, y0 + dy, zc + dz, s);
            }
        }
        // Landing gear.
        ctx.set(x1 - 3, 1, zc, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        int wingX = x0 + len / 2 - 2;
        ctx.set(wingX, 1, zc - 1, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        ctx.set(wingX, 1, zc + 1, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        // Swept wings: leading edge moves aft toward the tips.
        int half = span / 2;
        for (int k = 2; k <= half; k++) {
            int sweep = k / 2;
            for (int c = 0; c < 4 - k / 4 && c < 4; c++) {
                int x = wingX + 2 - sweep - c;
                ctx.set(x, y0 + 1, zc - k, top(Blocks.SMOOTH_QUARTZ_SLAB));
                ctx.set(x, y0 + 1, zc + k, top(Blocks.SMOOTH_QUARTZ_SLAB));
            }
            if (k == half / 2 + 1) {
                for (int e = 0; e < 3; e++) {
                    ctx.set(wingX + 1 - sweep - e + 1, y0, zc - k, Blocks.GRAY_CONCRETE.defaultBlockState());
                    ctx.set(wingX + 1 - sweep - e + 1, y0, zc + k, Blocks.GRAY_CONCRETE.defaultBlockState());
                }
            }
        }
        // Tail fin and tailplanes.
        for (int y = y0 + 3; y <= y0 + 7; y++) {
            for (int x = x0; x <= x0 + 3 - (y - y0 - 3) / 2; x++) ctx.set(x, y, zc, y == y0 + 7 ? stripe : hull);
        }
        for (int k = 1; k <= 4; k++) {
            ctx.set(x0 + 1, y0 + 2, zc - k - 1, top(Blocks.SMOOTH_QUARTZ_SLAB));
            ctx.set(x0 + 1, y0 + 2, zc + k + 1, top(Blocks.SMOOTH_QUARTZ_SLAB));
        }
        // Boarding stairs from the apron to the front door.
        ctx.set(x1 - 5, y0 + 1, zc - 1, Blocks.AIR.defaultBlockState());
        ctx.set(x1 - 5, y0 + 2, zc - 1, Blocks.AIR.defaultBlockState());
        ctx.set(x1 - 5, y0, zc - 2, BuildingKit.stair(Blocks.POLISHED_ANDESITE_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
        ctx.set(x1 - 5, y0 - 1, zc - 3, BuildingKit.stair(Blocks.POLISHED_ANDESITE_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
    }
}
