package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModCity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import static com.projectzero.worldgen.civ.building.ModernBuildings.*;

/**
 * Tier 3 city landmarks (DESIGN-DOCUMENT §16j): City Hall, the auction house and the arena. Lot space as in
 * {@link ModernBuildings}: x 0..w-1, z = 0 the front apron, the main door at (w/2, 1).
 */
final class CityLandmarks {
    private CityLandmarks() {}

    private static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    // ------------------------------------------------------------------ City Hall

    /**
     * City Hall: three pale stone storeys behind a columned portico with broad steps, a clock in the attic, a
     * copper dome over the council chamber and flags on the roof. The ground floor is the council chamber, the
     * floors above are offices.
     */
    static void cityHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int storeys = 3, h = 5, bz0 = 5;
        Facade f = new Facade(Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.POLISHED_DIORITE.defaultBlockState(),
                Blocks.QUARTZ_PILLAR.defaultBlockState(), Blocks.GLASS_PANE, 3, false);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 22);
        for (int s = 0; s < storeys; s++) {
            int yb = s * h;
            storey(ctx, 0, bz0, w - 1, d - 1, yb, h, f, s == 0 ? Blocks.POLISHED_DIORITE.defaultBlockState()
                    : Blocks.DARK_OAK_PLANKS.defaultBlockState(), false);
            if (s < storeys - 1) stairFlight(ctx, 1, d - 2, yb, h, Blocks.QUARTZ_STAIRS);
            for (int x = 4; x <= w - 5; x += 6) ceilingLight(ctx, x, yb + h, (bz0 + d) / 2);
            if (s >= 1) {
                for (int x = 3; x <= w - 4; x += 4) {
                    ctx.set(x, yb + 1, bz0 + 3, top(Blocks.DARK_OAK_SLAB));
                    ctx.set(x, yb + 1, d - 4, top(Blocks.DARK_OAK_SLAB));
                }
            }
        }
        // Council chamber: rows of benches facing a raised dais at the back, the mayor's lectern on it.
        int cx = w / 2;
        for (int z = d - 5; z <= d - 2; z++) for (int x = cx - 5; x <= cx + 5; x++) {
            ctx.set(x, 1, z, z == d - 5 ? BuildingKit.stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM)
                    : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        ctx.set(cx, 2, d - 3, Blocks.LECTERN.defaultBlockState());
        for (int z = bz0 + 3; z <= d - 8; z += 2) {
            for (int x = 3; x <= w - 4; x++) {
                if (Math.abs(x - cx) <= 1) continue; // aisle
                ctx.set(x, 1, z, BuildingKit.stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            }
        }
        ctx.markers.workSpot = ctx.world(cx, 2, d - 3);

        // Portico: steps across the front, a platform, a row of quartz columns and an entablature.
        int topY = storeys * h;
        for (int x = 0; x < w; x++) {
            ctx.set(x, 0, 0, BuildingKit.stair(Blocks.QUARTZ_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
            for (int z = 1; z < bz0; z++) ctx.set(x, 0, z, Blocks.POLISHED_DIORITE.defaultBlockState());
            for (int z = 1; z < bz0; z++) for (int y = 1; y < topY - 2; y++) ctx.set(x, y, z, Blocks.AIR.defaultBlockState());
        }
        for (int x = 2; x <= w - 3; x += 3) {
            for (int y = 1; y < topY - 2; y++) {
                ctx.set(x, y, 2, Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
            }
        }
        for (int x = 0; x < w; x++) {
            for (int z = 1; z < bz0; z++) {
                ctx.set(x, topY - 2, z, Blocks.SMOOTH_QUARTZ.defaultBlockState());
                ctx.set(x, topY - 1, z, z == 1 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
            ctx.set(x, topY - 3, 1, BuildingKit.stair(Blocks.QUARTZ_STAIRS, ctx.worldDir(Direction.SOUTH), Half.TOP));
        }
        // Main doors: a double glazed door in the middle of the front wall, a lantern each side.
        entrance(ctx, cx, bz0, 0, Blocks.DARK_OAK_DOOR, top(Blocks.SMOOTH_QUARTZ_SLAB));
        ctx.set(cx - 1, 1, bz0, Blocks.DARK_OAK_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, ctx.worldDir(Direction.SOUTH))
                .setValue(net.minecraft.world.level.block.DoorBlock.HINGE, net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT));
        ctx.set(cx - 1, 2, bz0, Blocks.DARK_OAK_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, ctx.worldDir(Direction.SOUTH))
                .setValue(net.minecraft.world.level.block.DoorBlock.HINGE, net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT)
                .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        ctx.set(cx, 0, bz0 - 1, Blocks.POLISHED_DIORITE.defaultBlockState());
        for (int x = 0; x < w; x++) ctx.set(x, topY + 3, bz0 - 1, Blocks.AIR.defaultBlockState());

        flatRoof(ctx, 0, bz0, w - 1, d - 1, topY, f);
        // Attic over the portico with the city clock.
        for (int x = cx - 5; x <= cx + 5; x++) for (int y = topY; y <= topY + 5; y++) {
            ctx.set(x, y, bz0, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        for (int v = -2; v <= 2; v++) for (int u = -2; u <= 2; u++) {
            if (Math.abs(u) == 2 && Math.abs(v) == 2) continue;
            BlockState s = (Math.abs(u) == 2 || Math.abs(v) == 2) ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                    : Blocks.WHITE_CONCRETE.defaultBlockState();
            if ((u == 0 && v >= 0 && v <= 1) || (v == 0 && u == 1)) s = Blocks.BLACK_CONCRETE.defaultBlockState();
            ctx.set(cx + u, topY + 3 + v, bz0 - 1, s);
        }
        // Dome over the council chamber, and two flags.
        BuildingKit.buildDome(ctx, cx, (bz0 + d) / 2 + 1, topY + 1, Math.min(5, (d - bz0) / 2 - 2), true);
        for (int side = -1; side <= 1; side += 2) {
            int fx = cx + side * (w / 2 - 3);
            for (int y = topY + 1; y <= topY + 8; y++) ctx.set(fx, y, bz0 + 1, Blocks.CHAIN.defaultBlockState());
            ctx.set(fx + side, topY + 8, bz0 + 1, Blocks.BLUE_WOOL.defaultBlockState());
            ctx.set(fx + 2 * side, topY + 8, bz0 + 1, Blocks.BLUE_WOOL.defaultBlockState());
            ctx.set(fx + side, topY + 7, bz0 + 1, Blocks.WHITE_WOOL.defaultBlockState());
            ctx.set(fx + 2 * side, topY + 7, bz0 + 1, Blocks.WHITE_WOOL.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ auction house

    /**
     * Auction house: an art-deco hall of cream terracotta with gold fins, tall slot windows and a stepped crown.
     * Inside: one tall sale room with rows of seats, a stage with the auctioneer's lectern and a viewing gallery.
     */
    static void auctionHouse(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int hallH = 11;
        BlockState cream = Blocks.WHITE_TERRACOTTA.defaultBlockState();
        BlockState fin = Blocks.YELLOW_TERRACOTTA.defaultBlockState();
        BlockState base = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, hallH + 14);
        for (int z = 1; z < d; z++) for (int x = 0; x < w; x++) {
            boolean edge = x == 0 || x == w - 1 || z == 1 || z == d - 1;
            ctx.set(x, 0, z, edge ? base : ModCity.PAVING_SLABS.get().defaultBlockState());
            for (int y = 1; y <= hallH; y++) {
                if (!edge) { ctx.set(x, y, z, Blocks.AIR.defaultBlockState()); continue; }
                boolean front = z == 1;
                int p = front || z == d - 1 ? x : z;
                BlockState s = y <= 1 ? base : cream;
                if (p % 4 == 2 && y >= 3 && y <= hallH - 2) {
                    s = pane(ctx, Blocks.GLASS_PANE, front || z == d - 1 ? Direction.Axis.X : Direction.Axis.Z);
                }
                if (p % 4 == 0) s = fin;
                ctx.set(x, y, z, s);
            }
        }
        // Stepped crown: three setbacks over the entrance bay, gold block at the top.
        int cx = w / 2;
        for (int k = 0; k < 4; k++) {
            int half = 5 - k;
            for (int x = cx - half; x <= cx + half; x++) {
                ctx.set(x, hallH + 1 + k, 1, k == 3 ? Blocks.GOLD_BLOCK.defaultBlockState() : cream);
                ctx.set(x, hallH + 1 + k, 2, k == 3 ? Blocks.GOLD_BLOCK.defaultBlockState() : cream);
            }
        }
        for (int x = 0; x < w; x++) {
            ctx.set(x, hallH + 1, 1, x % 4 == 0 ? fin : cream);
        }
        // Flat roof.
        for (int z = 2; z < d; z++) for (int x = 0; x < w; x++) {
            ctx.set(x, hallH + 1, z, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        // Entrance: a gilded canopy and a lit sign band.
        entrance(ctx, cx, 1, 0, Blocks.DARK_OAK_DOOR, top(Blocks.SMOOTH_STONE_SLAB));
        for (int x = cx - 3; x <= cx + 3; x++) {
            ctx.set(x, 4, 0, Blocks.GOLD_BLOCK.defaultBlockState());
            ctx.set(x, 5, 1, x % 2 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
        }
        // Sale room: stage at the back, seat rows, gallery along the sides.
        for (int x = 3; x <= w - 4; x++) for (int z = d - 5; z <= d - 2; z++) {
            ctx.set(x, 1, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        ctx.set(cx, 2, d - 3, Blocks.LECTERN.defaultBlockState());
        ctx.set(cx - 3, 2, d - 3, Blocks.DECORATED_POT.defaultBlockState());
        ctx.set(cx + 3, 2, d - 3, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
        for (int z = 4; z <= d - 8; z += 2) {
            for (int x = 2; x <= w - 3; x++) {
                if (Math.abs(x - cx) <= 1) continue;
                ctx.set(x, 1, z, BuildingKit.stair(Blocks.CRIMSON_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            }
        }
        for (int z = 3; z <= d - 3; z++) {
            for (int x : new int[]{1, 2, w - 3, w - 2}) ctx.set(x, 6, z, top(Blocks.DARK_OAK_SLAB));
            ctx.set(3, 7, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
            ctx.set(w - 4, 7, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
        BuildingKit.placeInteriorLadder(ctx, 1, d - 2, 1, 6, Direction.NORTH);
        for (int x = 4; x <= w - 5; x += 5) {
            ctx.set(x, hallH, d / 2, Blocks.CHAIN.defaultBlockState());
            ctx.set(x, hallH - 1, d / 2, Blocks.CHAIN.defaultBlockState());
            ctx.set(x, hallH - 2, d / 2, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        ctx.markers.workSpot = ctx.world(cx, 2, d - 4);
    }

    // ------------------------------------------------------------------ arena

    /**
     * Arena (ranked duels, §16j): a round stadium. A sand fighting floor ringed by a low wall, tiers of seats rising
     * outward, an outer concrete wall with arched openings, a tunnel in from the street and four floodlight masts.
     */
    static void arena(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int cx = w / 2, cz = d / 2;
        int field = Math.max(8, Math.min(cx, cz) - 10), outer = Math.min(cx, cz) - 1;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, outer - field + 14);
        boolean kingdom = ctx.pal.isKingdom(); // stone, banners and fire bowls in place of concrete and floodlights (§36c)
        BlockState concrete = (kingdom ? Blocks.STONE_BRICKS : ModCity.CAST_CONCRETE.get()).defaultBlockState();
        BlockState paving = (kingdom ? Blocks.POLISHED_ANDESITE : ModCity.PAVING_SLABS.get()).defaultBlockState();
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            double r = Math.hypot(x - cx, z - cz);
            if (r > outer + 0.5) {
                ctx.set(x, 0, z, paving);
                continue;
            }
            if (r <= field) {
                ctx.set(x, 0, z, (x + z) % 7 == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.SAND.defaultBlockState());
                ctx.set(x, -1, z, Blocks.SANDSTONE.defaultBlockState());
                continue;
            }
            int ring = (int) Math.floor(r - field);       // 0 = the barrier wall
            int outerRing = outer - field;
            ctx.set(x, 0, z, concrete);
            if (ring == 0) {
                ctx.set(x, 1, z, Blocks.POLISHED_ANDESITE.defaultBlockState());
                ctx.set(x, 2, z, Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState());
                continue;
            }
            if (ring >= outerRing) {
                // Outer wall with arches every few blocks round the ring.
                double ang = Math.atan2(z - cz, x - cx);
                boolean arch = ((int) Math.floor((ang + Math.PI) / (Math.PI * 2) * 32)) % 2 == 0;
                int wallTop = outerRing + 5;
                for (int y = 1; y <= wallTop; y++) {
                    boolean open = arch && y >= 2 && y <= 4;
                    ctx.set(x, y, z, open ? Blocks.AIR.defaultBlockState() : (y == wallTop ? Blocks.SMOOTH_STONE.defaultBlockState() : concrete));
                }
                continue;
            }
            // Seat tiers: each ring one block higher, a stair seat facing the floor on top.
            int hgt = ring + 1;
            for (int y = 1; y < hgt; y++) ctx.set(x, y, z, concrete);
            Direction toCentre = Math.abs(x - cx) > Math.abs(z - cz)
                    ? (x > cx ? Direction.WEST : Direction.EAST)
                    : (z > cz ? Direction.NORTH : Direction.SOUTH);
            ctx.set(x, hgt, z, ring % 2 == 0
                    ? BuildingKit.stair(Blocks.RED_NETHER_BRICK_STAIRS, ctx.worldDir(toCentre.getOpposite()), Half.BOTTOM)
                    : BuildingKit.stair(Blocks.SMOOTH_QUARTZ_STAIRS, ctx.worldDir(toCentre.getOpposite()), Half.BOTTOM));
        }
        // Tunnel from the front apron to the floor, lit, with gates of iron bars at the floor end.
        for (int z = 0; z <= cz - field; z++) for (int x = cx - 2; x <= cx + 2; x++) {
            ctx.set(x, 0, z, paving);
            for (int y = 1; y <= 4; y++) ctx.set(x, y, z, Blocks.AIR.defaultBlockState());
            if (Math.abs(x - cx) == 2 || z % 6 == 0) {
                ctx.set(x, 5, z, concrete);
            }
            if (Math.abs(x - cx) <= 1 && z % 6 == 3) ctx.set(x, 5, z, (kingdom ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN).defaultBlockState());
            else if (Math.abs(x - cx) <= 1) ctx.set(x, 5, z, concrete);
        }
        // Arena sign over the tunnel mouth.
        for (int x = cx - 4; x <= cx + 4; x++) {
            BlockState rim = (kingdom ? Blocks.CHISELED_STONE_BRICKS : Blocks.BLACK_CONCRETE).defaultBlockState();
            ctx.set(x, 6, 1, rim);
            ctx.set(x, 7, 1, (kingdom ? (x % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.BLUE_TERRACOTTA)
                    : x % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.RED_CONCRETE).defaultBlockState());
            ctx.set(x, 8, 1, rim);
        }
        // Floodlight masts on the four diagonals.
        int mast = outer - 1;
        for (int[] dg : new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            int mx = cx + (int) Math.round(dg[0] * mast * 0.7071), mz = cz + (int) Math.round(dg[1] * mast * 0.7071);
            int baseY = outer - field + 6;
            if (kingdom) {
                // A stone pier with a fire bowl.
                for (int y = 1; y <= baseY + 3; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    ctx.set(mx + dx, y, mz + dz, y == baseY + 3 && (dx != 0 || dz != 0)
                            ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : concrete);
                }
                ctx.set(mx, baseY + 4, mz, Blocks.CAMPFIRE.defaultBlockState());
                continue;
            }
            for (int y = 1; y <= baseY + 10; y++) ctx.set(mx, y, mz, ModCity.LAMP_POLE.get().defaultBlockState());
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                ctx.set(mx + dx, baseY + 11, mz + dz, Blocks.SEA_LANTERN.defaultBlockState());
                ctx.set(mx + dx, baseY + 12, mz + dz, Blocks.GRAY_CONCRETE.defaultBlockState());
            }
        }
        // Arena master's desk just inside the tunnel.
        ctx.set(cx + 1, 1, cz - field - 2, top(Blocks.SMOOTH_STONE_SLAB));
        ctx.markers.workSpot = ctx.world(cx, 1, cz - field - 1);
    }
}
