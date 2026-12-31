package com.projectzero.reach.world;

import com.projectzero.reach.ReachBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What a realm builds with. The same plans come out white and domed above, black and spiked below. */
public final class Look {
    public final boolean above;
    public final BlockState wall, plain, tile, pillar, stairs, slab, ground, light, glass, accent, ruin, cloth, wood;

    private Look(boolean above) {
        this.above = above;
        wall = st(above ? ReachBlocks.VIGIL_BRICKS.get() : ReachBlocks.CINDER_BRICKS.get());
        plain = st(above ? ReachBlocks.VIGIL_MARBLE.get() : ReachBlocks.CINDER_ROCK.get());
        tile = st(above ? ReachBlocks.VIGIL_TILES.get() : ReachBlocks.CINDER_TILES.get());
        pillar = st(above ? ReachBlocks.VIGIL_PILLAR.get() : ReachBlocks.CINDER_PILLAR.get());
        stairs = st(above ? ReachBlocks.VIGIL_STAIRS.get() : ReachBlocks.CINDER_STAIRS.get());
        slab = st(above ? ReachBlocks.VIGIL_SLAB.get() : ReachBlocks.CINDER_SLAB.get());
        ground = st(above ? ReachBlocks.CLOUDTURF.get() : ReachBlocks.ASHEN_SOIL.get());
        light = st(above ? ReachBlocks.HALO_LAMP.get() : ReachBlocks.EMBER_VEIN.get());
        glass = st(above ? Blocks.YELLOW_STAINED_GLASS_PANE : Blocks.ORANGE_STAINED_GLASS_PANE);
        accent = st(above ? Blocks.GOLD_BLOCK : Blocks.CHISELED_POLISHED_BLACKSTONE);
        ruin = st(above ? Blocks.CALCITE : Blocks.BLACKSTONE);
        cloth = st(above ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        wood = st(above ? Blocks.BIRCH_PLANKS : Blocks.DARK_OAK_PLANKS);
    }

    private static BlockState st(Block b) { return b.defaultBlockState(); }

    private static Look up, down;
    public static synchronized Look of(boolean above) {
        if (up == null) {
            up = new Look(true);
            down = new Look(false);
        }
        return above ? up : down;
    }

    public BlockState stair(Direction rises, boolean upsideDown) { return Pen.stair(stairs, rises, upsideDown); }
    public BlockState step(boolean top) { return Pen.slab(slab, top); }
    public BlockState lantern(boolean hanging) {
        return above ? st(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, hanging)
                : ReachBlocks.SOOT_LANTERN.get().defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, hanging);
    }
    /** A pane that joins along an axis. */
    public BlockState pane(Direction.Axis along) {
        return glass.setValue(IronBarsBlock.EAST, along == Direction.Axis.X).setValue(IronBarsBlock.WEST, along == Direction.Axis.X)
                .setValue(IronBarsBlock.NORTH, along == Direction.Axis.Z).setValue(IronBarsBlock.SOUTH, along == Direction.Axis.Z);
    }
    /** Walls that have stood a long time: some stones plain, a few gone to rubble. */
    public BlockState worn(int x, int y, int z) {
        double h = Hash.of(x, y, z, 7);
        return h < 0.12 ? plain : h < 0.17 ? ruin : wall;
    }
}
