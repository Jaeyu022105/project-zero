package com.projectzero.worldgen.civ.building;

import com.projectzero.koi.KoiContent;
import com.projectzero.koi.KoiPond;
import com.projectzero.koi.KoiPondFeature;
import com.projectzero.registry.ModNature;
import com.projectzero.registry.ModStreetscape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;

/**
 * A town's koi garden (DESIGN-DOCUMENT §46): clipped hedges, a gravel forecourt with stepping stones, the pond with its
 * bridge ({@link KoiPond}) and, over the bridge, an open pavilion with seats facing the water.
 */
final class KoiGarden {
    private KoiGarden() {}

    static void build(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 10);
        RandomSource r = RandomSource.create(ctx.lot.variantSeed() ^ 0x401L);
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            ctx.set(x, 0, z, grass);
            ctx.set(x, -1, z, Blocks.DIRT.defaultBlockState());
        }
        // Forecourt: raked gravel, with stepping stones to the bridge and away to both sides.
        for (int x = 2; x <= w - 3; x++) for (int z = 1; z <= 3; z++) ctx.set(x, 0, z, Blocks.GRAVEL.defaultBlockState());
        BlockState step = Blocks.SMOOTH_STONE.defaultBlockState();
        for (int x = 3; x <= w - 4; x++) if (Math.abs(x - cx) > 1 && x % 2 == 1) ctx.set(x, 0, 2, step);
        for (int z = 0; z < d - 6; z++) for (int x = cx - 1; x <= cx + 1; x++) ctx.set(x, 0, z, (x + z) % 3 == 0 ? step : Blocks.STONE_BRICKS.defaultBlockState());

        BlockState hedge = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true),
                bloom = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            boolean edge = x == 0 || x == w - 1 || z == 0 || z == d - 1;
            if (edge && !(z == 0 && Math.abs(x - cx) <= 2)) ctx.set(x, 1, z, r.nextInt(6) == 0 ? bloom : hedge);
        }

        Rotation turn = switch (ctx.worldDir(Direction.NORTH)) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        int ox = (w - KoiPond.Kind.GARDEN.width) / 2, oz = 1;
        KoiPond pond = new KoiPond(KoiPond.Kind.GARDEN, new KoiPond.Site() {
            @Override
            @SuppressWarnings("deprecation")
            public void set(int x, int y, int z, BlockState s) { ctx.set(x + ox, y, z + oz, s.rotate(turn)); }

            @Override
            public int ground(int x, int z) { return 0; }
        }, ctx.lot.variantSeed());
        pond.build();

        pavilion(ctx, cx, d - 8);
        for (int x : new int[]{cx - 3, cx + 3}) ctx.set(x, 1, 1, KoiContent.POND_LANTERN.get().defaultBlockState());

        if (ctx.level instanceof ServerLevelAccessor level) {
            List<BlockPos> spots = pond.koi;
            for (int i = 0, n = 7 + r.nextInt(4); i < n && !spots.isEmpty(); i++) {
                BlockPos q = spots.get(r.nextInt(spots.size())), p = ctx.world(q.getX() + ox, q.getY(), q.getZ() + oz);
                RandomSource own = r.fork();                                  // drawn in every chunk's piece, used in one
                if (ctx.clip == null || ctx.clip.isInside(p)) KoiPondFeature.stock(level, p, own);
            }
        }
    }

    /** Six posts under a swept roof, a low deck, seats along the back and sides. */
    private static void pavilion(BuildingKit.BuildCtx ctx, int cx, int z0) {
        int x0 = cx - 3, x1 = cx + 3, z1 = z0 + 5;
        BlockState deck = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM),
                post = Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            for (int y = 1; y <= 6; y++) ctx.set(x, y, z, Blocks.AIR.defaultBlockState());
            ctx.set(x, 0, z, Blocks.STONE_BRICKS.defaultBlockState());
            ctx.set(x, 1, z, deck);
        }
        for (int x : new int[]{x0, x1}) for (int z : new int[]{z0, z1}) for (int y = 1; y <= 4; y++) ctx.set(x, y, z, post);
        for (int x = x0 + 1; x < x1; x++) {
            ctx.set(x, 1, z1, Blocks.SPRUCE_PLANKS.defaultBlockState());
            ctx.set(x, 2, z1, BuildingKit.stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
            ctx.set(x, 4, z1, TempleBuildings.lattice());
            ctx.set(x, 4, z0, x == x0 + 1 || x == x1 - 1 ? TempleBuildings.lattice() : Blocks.AIR.defaultBlockState());
        }
        ctx.set(cx, 4, z0 + 2, ModNature.SPIRIT_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, true));
        TempleBuildings.roof(ctx, x0 - 1, z0 - 1, x1 + 1, z1 + 1, 5,
                (ctx.lot.variantSeed() & 2) == 0 ? ModStreetscape.JADE_ROOF : ModStreetscape.SLATE_ROOF, -1, false);
        ctx.set(cx, 5, z0 + 2, Blocks.SPRUCE_PLANKS.defaultBlockState());
    }
}
