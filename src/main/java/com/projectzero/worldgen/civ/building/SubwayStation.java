package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModCity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Tier 3 subway station (DESIGN-DOCUMENT §16f, §16j): a street entrance with railings and a lit line marker, a
 * tiled stair down to a ticket hall, ticket gates, and a side platform with screen panels beside one track that
 * runs into dark tunnel mouths at both ends. Everything sits inside the lot (x 0..w-1, z 0..d-1, front at z 0),
 * so worldgen builds it chunk by chunk like any other lot; underground it reaches {@link #DEPTH} below the floor.
 */
public final class SubwayStation {
    private SubwayStation() {}

    /** Platform floor depth below the street, in blocks. */
    public static final int DEPTH = 13;
    public static final int WIDTH = 31;
    public static final int LENGTH = 25;

    static void build(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int pf = -DEPTH;           // platform floor y
        int ceil = pf + 6;         // hall ceiling y
        int hallZ0 = d - 9;        // hall from here to the back wall at d - 1
        int cx = w / 2;
        // The kingdom's underground is a brick vault with lanterns and iron railings (§36c); the rest is the same station.
        boolean kingdom = ctx.pal.isKingdom();
        BlockState tile = (kingdom ? Blocks.BRICKS : ModCity.SUBWAY_TILE.get()).defaultBlockState();
        BlockState band = (kingdom ? Blocks.POLISHED_ANDESITE : ModCity.SUBWAY_LINE_TILE.get()).defaultBlockState();
        BlockState shell = (kingdom ? Blocks.STONE_BRICKS : ModCity.CAST_CONCRETE.get()).defaultBlockState();
        BlockState paving = (kingdom ? Blocks.POLISHED_ANDESITE : ModCity.PAVING_SLABS.get()).defaultBlockState();
        Block pole = kingdom ? Blocks.DARK_OAK_FENCE : ModCity.LAMP_POLE.get();
        Block screen = kingdom ? Blocks.IRON_BARS : Blocks.GLASS_PANE;
        BlockState lamp = (kingdom ? Blocks.LANTERN : Blocks.SEA_LANTERN).defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // Surface: a paved station square.
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 6);
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) ctx.set(x, 0, z, paving);

        // Hall shell: concrete box, tiled inside, line band at eye height, lit ceiling.
        for (int z = hallZ0 - 1; z < d; z++) {
            for (int x = 0; x < w; x++) {
                for (int y = pf - 1; y <= ceil; y++) {
                    boolean outer = x == 0 || x == w - 1 || z == hallZ0 - 1 || z == d - 1 || y == pf - 1 || y == ceil;
                    if (outer) {
                        boolean wallFace = y > pf - 1 && y < ceil;
                        ctx.set(x, y, z, wallFace ? (y == pf + 3 ? band : tile) : shell);
                    } else {
                        ctx.set(x, y, z, y == pf ? floor : air);
                    }
                }
            }
        }
        for (int x = 3; x < w - 3; x += 4) {
            ctx.set(x, ceil, hallZ0 + 1, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            ctx.set(x, ceil, d - 4, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        }

        if (kingdom) { // haunches of the vault along both long walls
            for (int x = 1; x < w - 1; x++) {
                ctx.set(x, ceil - 1, hallZ0, BuildingKit.stair(Blocks.BRICK_STAIRS, ctx.worldDir(Direction.NORTH), Half.TOP));
                ctx.set(x, ceil - 1, d - 2, BuildingKit.stair(Blocks.BRICK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.TOP));
            }
        }

        int trackZ = d - 3;
        // Trackway along x at the back of the hall, one block below the platform: gravel bed and a rail.
        for (int x = 1; x < w - 1; x++) {
            for (int z = trackZ - 1; z <= trackZ + 1; z++) {
                ctx.set(x, pf - 1, z, Blocks.GRAVEL.defaultBlockState());
                ctx.set(x, pf - 2, z, shell);
                ctx.set(x, pf, z, z == trackZ ? Blocks.RAIL.defaultBlockState()
                        .setValue(RailBlock.SHAPE, ctx.worldAxis(Direction.Axis.X) == Direction.Axis.X
                                ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH) : air);
                ctx.set(x, pf + 1, z, air);
            }
        }
        // Tunnel mouths: dark plugs framed in concrete at both ends of the track.
        for (int x : new int[]{1, w - 2}) {
            for (int z = trackZ - 1; z <= trackZ + 1; z++) {
                for (int y = pf - 1; y <= pf + 3; y++) ctx.set(x, y, z, Blocks.BLACK_CONCRETE.defaultBlockState());
            }
            for (int z = trackZ - 2; z <= trackZ + 2; z += 4) {
                for (int y = pf; y <= pf + 4; y++) ctx.set(x, y, z, shell);
            }
            for (int z = trackZ - 2; z <= trackZ + 2; z++) ctx.set(x, pf + 4, z, shell);
        }

        // Platform edge: a yellow safety line and screen panels with door gaps every fourth block.
        int edgeZ = trackZ - 2;
        for (int x = 3; x < w - 3; x++) {
            ctx.set(x, pf, edgeZ, (kingdom ? Blocks.SMOOTH_STONE : Blocks.YELLOW_CONCRETE).defaultBlockState());
            boolean door = (x - 3) % 4 == 1 || (x - 3) % 4 == 2;
            if (!door) {
                ctx.set(x, pf + 1, edgeZ, ModernBuildings.pane(ctx, screen, Direction.Axis.X));
                ctx.set(x, pf + 2, edgeZ, ModernBuildings.pane(ctx, screen, Direction.Axis.X));
            }
        }
        // Benches along the platform's back half.
        for (int x = 4; x < w - 4; x += 6) {
            if (Math.abs(x - cx) <= 2 || Math.abs(x + 1 - cx) <= 2) continue;
            ctx.set(x, pf + 1, hallZ0 + 3, BuildingKit.stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            ctx.set(x + 1, pf + 1, hallZ0 + 3, BuildingKit.stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
        }

        // Stair from the street down to the hall: three wide, tiled walls and ceiling, one step per block.
        int sx0 = cx - 1, sx1 = cx + 1;
        int steps = DEPTH - 1;
        int z0 = 2;
        for (int k = 0; k <= steps; k++) {
            int z = z0 + k;
            int stepY = -1 - k;           // stair block level
            for (int x = sx0 - 1; x <= sx1 + 1; x++) {
                boolean side = x == sx0 - 1 || x == sx1 + 1;
                for (int y = stepY - 1; y <= Math.min(0, stepY + 4); y++) {
                    if (side) {
                        if (y <= -1) ctx.set(x, y, z, y == stepY + 2 ? band : tile);
                    } else if (y == stepY && k < steps) {
                        ctx.set(x, y, z, BuildingKit.stair(Blocks.POLISHED_ANDESITE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
                    } else if (y < stepY) {
                        ctx.set(x, y, z, shell);
                    } else {
                        ctx.set(x, y, z, k == steps && y == stepY ? floor : air);
                    }
                }
                if (!side && stepY + 4 < 0) ctx.set(x, stepY + 4, z, tile); // tiled ceiling over the stair once it is underground
                if (!side && stepY + 4 < 0 && k % 3 == 0) ctx.set(x, stepY + 4, z, x == cx ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : tile);
            }
        }
        // Bottom landing joins the hall; ticket gates across it (posts with walk-through gaps).
        int landZ = z0 + steps;
        for (int z = landZ; z < hallZ0; z++) {
            for (int x = sx0 - 1; x <= sx1 + 1; x++) {
                boolean side = x == sx0 - 1 || x == sx1 + 1;
                for (int y = pf; y <= pf + 4; y++) {
                    ctx.set(x, y, z, side ? tile : (y == pf ? floor : (y == pf + 4 ? tile : air)));
                }
                ctx.set(x, pf - 1, z, shell);
            }
        }
        for (int x = sx0 - 1; x <= sx1 + 1; x++) ctx.set(x, ceil, hallZ0 - 1, tile);
        for (int x = sx0; x <= sx1; x++) ctx.set(x, pf + 1, hallZ0 - 1, air);
        for (int x = sx0; x <= sx1; x++) ctx.set(x, pf + 2, hallZ0 - 1, air);
        for (int x = sx0; x <= sx1; x++) ctx.set(x, pf + 3, hallZ0 - 1, air);
        // Gates: a low polished post between each walkway, with a lit indicator.
        for (int x = cx - 5; x <= cx + 5; x += 2) {
            ctx.set(x, pf + 1, hallZ0 + 1, Blocks.ANDESITE_WALL.defaultBlockState());
            ctx.set(x, pf + 2, hallZ0 + 1, lamp);
        }

        // Street entrance: railings round the opening, a glass canopy, a lit line marker on a pole.
        for (int z = z0; z <= z0 + 5; z++) {
            ctx.set(sx0 - 1, 1, z, ModernBuildings.pane(ctx, Blocks.IRON_BARS, Direction.Axis.Z));
            ctx.set(sx1 + 1, 1, z, ModernBuildings.pane(ctx, Blocks.IRON_BARS, Direction.Axis.Z));
        }
        for (int x = sx0 - 1; x <= sx1 + 1; x++) ctx.set(x, 1, z0 + 6, ModernBuildings.pane(ctx, Blocks.IRON_BARS, Direction.Axis.X));
        for (int z = z0; z <= z0 + 3; z++) {
            for (int x = sx0 - 1; x <= sx1 + 1; x++) {
                ctx.set(x, 4, z, (kingdom ? Blocks.DEEPSLATE_TILES : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState());
            }
            ctx.set(sx0 - 1, 2, z, pole.defaultBlockState());
            ctx.set(sx0 - 1, 3, z, pole.defaultBlockState());
            ctx.set(sx1 + 1, 2, z, pole.defaultBlockState());
            ctx.set(sx1 + 1, 3, z, pole.defaultBlockState());
        }
        int mx = sx1 + 3;
        for (int y = 1; y <= 3; y++) ctx.set(mx, y, 1, pole.defaultBlockState());
        ctx.set(mx, 4, 1, band);
        ctx.set(mx, 5, 1, lamp);
        BuildingKit.placeLabelSign(ctx, sx0 - 3, 1, 1, Direction.NORTH, kingdom ? "Underground" : "Subway", "Line 1");
        // Square furniture: benches and planters.
        for (int x = 2; x < w - 2; x += 7) {
            if (Math.abs(x - cx) <= 3) continue;
            ctx.set(x, 1, d - 3, Blocks.POTTED_AZALEA.defaultBlockState());
            ctx.set(x + 1, 1, d - 3, ModCity.PAVING_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        ctx.markers.workSpot = ctx.world(cx + 2, pf + 1, hallZ0 + 2);
    }
}
