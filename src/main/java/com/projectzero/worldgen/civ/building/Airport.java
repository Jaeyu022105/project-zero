package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModSkyline;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.transport.Airliner;
import com.projectzero.transport.StationTemplate;
import com.projectzero.city.RoadMarkingBlock;
import com.projectzero.worldgen.civ.SettlementPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import static com.projectzero.worldgen.civ.building.ModernBuildings.*;

/**
 * The capital's airport (DESIGN-DOCUMENT §16f, §36d): the only way to another continent. One field, {@link #WIDTH} x
 * {@link #DEPTH}, laid out the same on every continent so that the one {@link Airliner} always fits its stand, dressed in
 * the continent's own style. Front (z = 0) toward the city:
 * <pre>
 *   z 0           fence line and gate
 *   z 2..13       terminal: check-in below, departure lounge above
 *   z 14..26      boarding bridge from the lounge to the plane's front door; hangar and control tower at the sides
 *   z 15..45      the plane on its stand, nose toward +x
 *   z 47..50      taxiway
 *   z 52..61      runway with centre line, threshold marks and edge lights
 * </pre>
 * The second continent has glass and steel (§36b), the first one the kingdom's stone, slate and timber (§36c). Flights
 * are {@code transport.FlightService}: passengers board by sitting down in the plane.
 */
public final class Airport {
    private Airport() {}

    public static final int WIDTH = 128, DEPTH = 64;
    /** Where the middle of the plane stands on the lot. */
    public static final int PLANE_X = 64, PLANE_Z = 30;
    /** Deepest hollow the field is filled over. */
    public static final int FILL = 24;

    private static final int TERM_X0 = 34, TERM_X1 = 94, TERM_Z0 = 2, TERM_Z1 = 13;
    private static final int APRON_Z1 = 46, TAXI_Z1 = 50, RUN_Z0 = 52, RUN_Z1 = 61;
    /** Storey height: puts the upper floor level with the cabin floor. */
    private static final int H = Airliner.FLOOR;

    private static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    static void build(BuildingKit.BuildCtx ctx) {
        boolean kingdom = ctx.pal.isKingdom();
        grade(ctx, WIDTH, DEPTH);
        field(ctx, kingdom);
        fence(ctx, kingdom);
        if (ctx.pal.isTemple()) { // §36e; the field, the fence and the bridge are the kingdom's
            TempleBuildings.terminal(ctx, TERM_X0, TERM_Z0, TERM_X1, TERM_Z1, H, stairX(), PLANE_X);
            rooms(ctx, Blocks.MANGROVE_SLAB, Blocks.MANGROVE_STAIRS);
            TempleBuildings.watchPagoda(ctx, 105, 9);
            TempleBuildings.hangar(ctx, 4, 28, 4, 26);
        } else if (kingdom) {
            kingdomTerminal(ctx);
            kingdomTower(ctx, 104, 7);
            kingdomHangar(ctx, 4, 28, 3, 26);
        } else {
            terminal(ctx, TERM_X0, TERM_X1, TERM_Z0, TERM_Z1);
            controlTower(ctx, 102, 5);
            hangar(ctx, 3, 29, 3, 26);
        }
        bridge(ctx, kingdom);
        Rotation rot = StationTemplate.rotationFor(ctx.lot.facing());
        Airliner.parked().forEach((p, s) -> ctx.set(PLANE_X + p.getX(), p.getY(), PLANE_Z + p.getZ(), s.rotate(rot)));
        BuildingKit.blendLotEdges(ctx, (x, z) -> 0, SettlementPlan.BuildingLot.STATION_BANK);
    }

    /** Runway, taxiway, apron and lawns. */
    private static void field(BuildingKit.BuildCtx ctx, boolean kingdom) {
        Direction.Axis along = ctx.worldAxis(Direction.Axis.X);
        BlockState asphalt = kingdom ? Blocks.POLISHED_ANDESITE.defaultBlockState() : ModCity.ASPHALT.get().defaultBlockState();
        BlockState apron = (kingdom ? Blocks.STONE_BRICKS : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
        BlockState key = kingdom ? Blocks.SMOOTH_QUARTZ.defaultBlockState()
                : ModSkyline.RUNWAY_MARKING.get().defaultBlockState().setValue(RoadMarkingBlock.AXIS, along);
        BlockState centre = kingdom ? key : ModCity.ASPHALT_LINE.get().defaultBlockState().setValue(RoadMarkingBlock.AXIS, along);
        BlockState edgeLight = (kingdom ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN).defaultBlockState();
        BlockState guide = (kingdom ? Blocks.CUT_SANDSTONE : Blocks.YELLOW_CONCRETE).defaultBlockState();
        int runMid = (RUN_Z0 + RUN_Z1) / 2, taxiMid = (APRON_Z1 + TAXI_Z1 + 1) / 2;
        for (int z = 0; z < DEPTH; z++) for (int x = 0; x < WIDTH; x++) {
            BlockState s;
            if (z >= RUN_Z0 && z <= RUN_Z1 && x >= 2 && x < WIDTH - 2) {
                boolean threshold = (x >= 4 && x <= 9) || (x >= WIDTH - 10 && x <= WIDTH - 5);
                if (z == RUN_Z0 || z == RUN_Z1) s = x % 6 == 0 ? edgeLight : asphalt;
                else if (threshold) s = (z - RUN_Z0) % 3 != 0 ? key : asphalt;
                else if (z == runMid && x > 13 && x < WIDTH - 14 && (x / 5) % 2 == 0) s = centre;
                else s = asphalt;
            } else if (z > APRON_Z1 && z < RUN_Z0 && (z <= TAXI_Z1 || x <= 14 || x >= WIDTH - 15) && x >= 2 && x < WIDTH - 2) {
                s = z == taxiMid && x % 2 == 0 ? guide : asphalt;
            } else if (z > TERM_Z1 && z <= APRON_Z1 && x >= 2 && x < WIDTH - 2) {
                // The nose wheel's guide line runs out of the stand.
                s = z == PLANE_Z && x > PLANE_X - 14 && x <= WIDTH - 12 || x == WIDTH - 12 && z >= PLANE_Z ? guide : apron;
            } else if (z < TERM_Z0 && Math.abs(x - PLANE_X) <= 3) {
                s = kingdom ? KingdomBuildings.STONE : ModCity.PAVING_SLABS.get().defaultBlockState();
            } else {
                s = Blocks.GRASS_BLOCK.defaultBlockState();
            }
            ctx.set(x, 0, z, s);
        }
    }

    private static void fence(BuildingKit.BuildCtx ctx, boolean kingdom) {
        for (int x = 0; x < WIDTH; x++) {
            if (Math.abs(x - PLANE_X) > 3) fencePost(ctx, x, 0, kingdom, Direction.Axis.X);
            fencePost(ctx, x, DEPTH - 1, kingdom, Direction.Axis.X);
        }
        for (int z = 1; z < DEPTH - 1; z++) {
            fencePost(ctx, 0, z, kingdom, Direction.Axis.Z);
            fencePost(ctx, WIDTH - 1, z, kingdom, Direction.Axis.Z);
        }
    }

    private static void fencePost(BuildingKit.BuildCtx ctx, int x, int z, boolean kingdom, Direction.Axis along) {
        if (!kingdom) {
            for (int y = 1; y <= 2; y++) ctx.set(x, y, z, pane(ctx, Blocks.IRON_BARS, along));
        } else if ((x + z) % 8 == 0) {
            for (int y = 1; y <= 2; y++) ctx.set(x, y, z, KingdomBuildings.STONE);
            ctx.set(x, 3, z, Blocks.LANTERN.defaultBlockState());
        } else {
            ctx.set(x, 1, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
    }

    /** Levels the whole field at the lot floor: cuts hills and fills hollows (and shallow water) with stone. */
    static void grade(BuildingKit.BuildCtx ctx, int w, int d) {
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            BlockPos base = ctx.world(x, 0, z);
            if (ctx.clip != null && !ctx.clip.isInside(base)) continue;
            for (int y = 1; y <= 40; y++) {
                BlockPos up = base.above(y);
                if (ctx.clip != null && !ctx.clip.isInside(up)) break;
                if (!ctx.level.getBlockState(up).isAir()) ctx.setWorld(up, Blocks.AIR.defaultBlockState());
            }
            for (int y = 1; y <= FILL; y++) {
                BlockPos down = base.below(y);
                if (ctx.clip != null && !ctx.clip.isInside(down)) break;
                BlockState cur = ctx.level.getBlockState(down);
                if (cur.isSolid() && cur.getFluidState().isEmpty()) break;
                ctx.setWorld(down, y <= 2 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
        }
    }

    /**
     * Clears what a neighbouring chunk's trees dropped on the open field after it was laid: the town tree cleanup leaves
     * logs inside a lot alone because they are usually walls, which left spruce butts lying on the runway. Hangar and
     * terminal are skipped; the plane and the bridge have no logs or plants in them.
     */
    public static void sweep(net.minecraft.server.level.ServerLevel level, SettlementPlan plan, net.minecraft.world.level.levelgen.structure.BoundingBox box) {
        SettlementPlan.BuildingLot lot = plan.firstLotOf(BuildingType.AIRPORT);
        if (lot == null || lot.width() != WIDTH || !lot.worldBounds().intersects(box)) return;
        for (int z = TERM_Z1 + 1; z < DEPTH - 1; z++) for (int x = 1; x < WIDTH - 1; x++) {
            if (x <= 30 && z <= 27) continue;
            BlockPos base = lot.toWorld(x, 0, z);
            if (base.getX() < box.minX() || base.getX() > box.maxX() || base.getZ() < box.minZ() || base.getZ() > box.maxZ()) continue;
            for (int y = 40; y >= 1; y--) {
                BlockPos p = base.above(y);
                BlockState s = level.getBlockState(p);
                if (s.isAir()) continue;
                if (s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(net.minecraft.tags.BlockTags.LEAVES)
                        || s.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock || s.getBlock() instanceof net.minecraft.world.level.block.BushBlock
                        || s.is(Blocks.VINE) || s.canBeReplaced() || s.is(net.minecraft.tags.BlockTags.FLOWERS)) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    /** The gallery from the lounge to the plane: two blocks wide inside, on piers, glazed along both sides. */
    private static void bridge(BuildingKit.BuildCtx ctx, boolean kingdom) {
        int x0 = PLANE_X + Airliner.DOOR_X0 - 1, x1 = PLANE_X + Airliner.DOOR_X1 + 1, z1 = PLANE_Z + Airliner.DOOR_Z - 1;
        BlockState frame = kingdom ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : ModSkyline.BRUSHED_STEEL.get().defaultBlockState();
        BlockState floor = kingdom ? Blocks.SPRUCE_PLANKS.defaultBlockState() : ModSkyline.TERRAZZO.get().defaultBlockState();
        Block glass = kingdom ? Blocks.GLASS_PANE : ModSkyline.CURTAIN_GLASS_PANE.get();
        for (int z = TERM_Z1; z <= z1; z++) for (int x = x0; x <= x1; x++) {
            boolean side = x == x0 || x == x1, post = (z - TERM_Z1) % 4 == 0 || z == z1;
            ctx.set(x, H, z, side ? frame : floor);
            for (int y = H + 1; y <= H + 3; y++) {
                ctx.set(x, y, z, !side ? Blocks.AIR.defaultBlockState() : post || y == H + 3 ? frame : pane(ctx, glass, Direction.Axis.Z));
            }
            if (z > TERM_Z1) ctx.set(x, H + 4, z, kingdom ? KingdomBuildings.SLATE : frame);
            if (side && (z == TERM_Z1 + 4 || z == TERM_Z1 + 12)) for (int y = 1; y < H; y++) {
                ctx.set(x, y, z, kingdom ? KingdomBuildings.STONE : frame);
            }
        }
        for (int z = TERM_Z1 + 3; z < z1; z += 4) {
            if (kingdom) ctx.set(x0 + 1, H + 3, z, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            else ctx.set(x0 + 1, H + 4, z, Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    /** Check-in counters below, rows of seats facing the plane above; the same rooms in both styles. */
    private static void rooms(BuildingKit.BuildCtx ctx, Block counter, Block seat) {
        int cx = PLANE_X;
        for (int x = TERM_X0 + 3; x <= cx + 16; x++) {
            if (Math.abs(x - cx) <= 4) continue;
            ctx.set(x, 1, TERM_Z0 + 5, top(counter));
            if (x % 4 == 0) ctx.set(x, 1, TERM_Z0 + 7, Blocks.BARREL.defaultBlockState());
        }
        BlockState chair = BuildingKit.stair(seat, ctx.worldDir(Direction.NORTH), Half.BOTTOM);
        for (int x = TERM_X0 + 3; x <= TERM_X1 - 12; x++) {
            if (x % 7 == 0 || Math.abs(x - PLANE_X - Airliner.DOOR_X0) <= 3) continue;
            ctx.set(x, H + 1, TERM_Z1 - 3, chair);
            ctx.set(x, H + 1, TERM_Z1 - 5, chair);
        }
        // Rails round the stairwell in the lounge floor.
        int sx = stairX();
        for (int x = sx; x <= sx + H - 2; x++) ctx.set(x, H + 1, TERM_Z1 - 3, pane(ctx, Blocks.IRON_BARS, Direction.Axis.X));
        borderDesk(ctx, counter);
        BuildingKit.placeWaypointStone(ctx, TERM_X1 - 3, 1, TERM_Z0 + 3);
        // Open doors onto the apron below and the bridge above.
        for (int x = cx - 1; x <= cx + 1; x++) for (int y = 1; y <= 2; y++) ctx.set(x, y, TERM_Z1, Blocks.AIR.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx + 7, 1, TERM_Z0 + 6);
    }

    /** Passport desk at the mouth of the bridge: the officer (transport.BorderControl) stands behind it, a rail keeps the lane. */
    private static void borderDesk(BuildingKit.BuildCtx ctx, Block counter) {
        int lane = PLANE_X + Airliner.DOOR_X0;
        Block rail = counter == Blocks.SMOOTH_QUARTZ_SLAB ? Blocks.IRON_BARS : counter == Blocks.MANGROVE_SLAB ? Blocks.MANGROVE_FENCE : Blocks.DARK_OAK_FENCE;
        for (int z = TERM_Z1 - 3; z <= TERM_Z1 - 2; z++) {
            ctx.set(lane + 2, H + 1, z, top(counter));
            ctx.set(lane - 1, H + 1, z, pane(ctx, rail, Direction.Axis.Z));
        }
    }

    private static int stairX() {
        return TERM_X1 - H - 4;
    }

    /** Modern terminal: two storeys of curtain glass on steel under a wavy roof. */
    private static void terminal(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1) {
        BlockState steel = ModSkyline.BRUSHED_STEEL.get().defaultBlockState();
        Facade f = new Facade(steel, steel, steel, ModSkyline.CURTAIN_GLASS_PANE.get(), 4, true);
        storey(ctx, x0, z0, x1, z1, 0, H, f, ModSkyline.TERRAZZO.get().defaultBlockState(), true);
        storey(ctx, x0, z0, x1, z1, H, H, f, ModSkyline.TERRAZZO.get().defaultBlockState(), false);
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            int bump = (int) Math.round(1.5 + 1.5 * Math.sin((x - x0) / 6.0));
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                ctx.set(x, 2 * H + bump, z, top(Blocks.SMOOTH_QUARTZ_SLAB));
                for (int y = 2 * H; y < 2 * H + bump; y++) {
                    boolean edge = z == z0 - 1 || z == z1 + 1 || x == x0 - 1 || x == x1 + 1;
                    ctx.set(x, y, z, edge ? steel : Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
        }
        for (int zs = z1 - 2; zs < z1; zs++) stairFlight(ctx, stairX(), zs, 0, H, Blocks.POLISHED_ANDESITE_STAIRS);
        for (int x = PLANE_X - 1; x <= PLANE_X + 1; x++) for (int y = 1; y <= 2; y++) ctx.set(x, y, z0, Blocks.AIR.defaultBlockState());
        rooms(ctx, Blocks.SMOOTH_QUARTZ_SLAB, Blocks.WAXED_CUT_COPPER_STAIRS);
        for (int x = x0 + 4; x <= x1 - 4; x++) if (x % 6 < 3) ctx.set(x, 3, z0 + 1, ModSkyline.LED_SCREEN.get().defaultBlockState()
                .setValue(com.projectzero.city.ScreenBlock.FACING, ctx.worldDir(Direction.SOUTH)));
        for (int x = x0 + 4; x <= x1 - 4; x += 6) {
            ceilingLight(ctx, x, H, (z0 + z1) / 2);
            ceilingLight(ctx, x, 2 * H, (z0 + z1) / 2);
        }
        for (int x = PLANE_X - 6; x <= PLANE_X + 6; x++) {
            ctx.set(x, H - 1, z0 - 1, x % 2 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ the kingdom's aerodrome

    /** Stone hall under a slate roof with a clock tower over the door, like the royal terminus. */
    private static void kingdomTerminal(BuildingKit.BuildCtx ctx) {
        int roof = KingdomBuildings.house(ctx, TERM_X0, TERM_Z0, TERM_X1, TERM_Z1, 2, H, KingdomBuildings.facade(Blocks.STONE_BRICKS, 4), stairX());
        stairFlight(ctx, stairX(), TERM_Z1 - 2, 0, H, Blocks.STONE_BRICK_STAIRS);
        KingdomBuildings.frontTower(ctx, PLANE_X, TERM_Z0, 3, roof, roof + 13, true);
        KingdomBuildings.portal(ctx, PLANE_X, TERM_Z0);
        rooms(ctx, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_STAIRS);
        for (int x = TERM_X0 + 6; x <= TERM_X1 - 6; x += 8) {
            if (Math.abs(x - PLANE_X) > 4) KingdomBuildings.banner(ctx, x, H + 3, TERM_Z0 - 1, Direction.NORTH);
        }
    }

    /** The watch tower: a round stone tower with a glazed lantern room under its cone. */
    private static void kingdomTower(BuildingKit.BuildCtx ctx, int cx, int cz) {
        int r = 3, height = 25;
        KingdomBuildings.roundTower(ctx, cx, cz, r, height, 5, Direction.NORTH);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int d2 = dx * dx + dz * dz;
            if (d2 > (r + 0.4) * (r + 0.4) || d2 <= (r - 0.6) * (r - 0.6) || dx == 0 && dz == r || Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
            for (int y = height - 4; y < height; y++) {
                ctx.set(cx + dx, y, cz + dz, pane(ctx, Blocks.YELLOW_STAINED_GLASS_PANE, Math.abs(dz) >= Math.abs(dx) ? Direction.Axis.X : Direction.Axis.Z));
            }
        }
        BuildingKit.hangLantern(ctx, cx, height - 1, cz);
        for (int y = 1; y <= 2; y++) for (int z = cz - r - 1; z < cz; z++) ctx.set(cx, y, z, Blocks.AIR.defaultBlockState());
    }

    /** Stone and timber hangar under a slate gable, open to the apron. */
    private static void kingdomHangar(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1) {
        int eaves = 8;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            ctx.set(x, 0, z, KingdomBuildings.STONE);
            boolean wall = x == x0 || x == x1 || z == z0;
            boolean post = wall && ((x == x0 || x == x1) && (z - z0) % 5 == 0 || z == z0 && (x - x0) % 6 == 0) || z == z1 && (x == x0 || x == x1);
            for (int y = 1; y <= eaves; y++) {
                BlockState s = post ? Blocks.DARK_OAK_LOG.defaultBlockState() : !wall ? Blocks.AIR.defaultBlockState()
                        : y >= 4 && y <= 6 ? pane(ctx, Blocks.GLASS_PANE, z == z0 ? Direction.Axis.X : Direction.Axis.Z) : KingdomBuildings.STONE;
                ctx.set(x, y, z, s);
            }
        }
        for (int z = z0; z <= z1; z += 5) for (int x = x0 + 1; x < x1; x++) {
            ctx.set(x, eaves, z, BuildingKit.logAxis(Blocks.DARK_OAK_LOG.defaultBlockState(), ctx.worldAxis(Direction.Axis.X)));
        }
        for (int z = z0 + 5; z < z1; z += 5) KingdomBuildings.lanterns(ctx, x0 + 4, x1 - 4, z, eaves);
        tiledGableRoof(ctx, x0, z0, x1, z1, eaves, ModStreetscape.SLATE_ROOF, KingdomBuildings.STONE);
        ctx.set(x0 + 2, 1, z0 + 1, Blocks.ANVIL.defaultBlockState());
        ctx.set(x0 + 3, 1, z0 + 1, Blocks.SMITHING_TABLE.defaultBlockState());
        for (int x = x1 - 4; x < x1; x++) ctx.set(x, 1, z0 + 1, Blocks.BARREL.defaultBlockState());
    }

    // ------------------------------------------------------------------ the modern field's tower and hangar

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
        java.util.function.IntUnaryOperator vault = x -> (int) Math.round(rise * Math.sin(Math.PI * (x - x0) / span)) + 2;
        for (int x = x0; x <= x1; x++) {
            int hgt = vault.applyAsInt(x);
            // The shell comes down to the lower neighbour's course, so the steep sides have no slits.
            int low = Math.min(hgt, Math.min(x > x0 ? vault.applyAsInt(x - 1) : 1, x < x1 ? vault.applyAsInt(x + 1) : 1) + 1);
            for (int z = z0; z <= z1; z++) {
                ctx.set(x, 0, z, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
                for (int y = 1; y <= hgt; y++) {
                    BlockState rib = z % 4 == 0 ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : steel;
                    ctx.set(x, y, z, y >= low || x == x0 || x == x1 || z == z0 ? rib : Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int x = x0 + 3; x <= x1 - 3; x += 5) ceilingLight(ctx, x, vault.applyAsInt(x), (z0 + z1) / 2);
        ctx.set(x0 + 2, 1, z0 + 1, Blocks.ANVIL.defaultBlockState());
        ctx.set(x0 + 3, 1, z0 + 1, Blocks.SMITHING_TABLE.defaultBlockState());
        ctx.set(x0 + 4, 1, z0 + 1, Blocks.BARREL.defaultBlockState());
    }
}
