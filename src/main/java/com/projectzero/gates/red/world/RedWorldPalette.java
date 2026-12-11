package com.projectzero.gates.red.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block palette for a Red Gate fallen-civilization world (§9).
 * Swappable per world so Claude can restyle every ruin piece in one place.
 * TODO(claude-art): replace placeholder quartz/copper/prismarine blocks with bespoke Aurelline marble & verdigris blocks.
 */
public record RedWorldPalette(
        BlockState marble,
        BlockState marbleBrick,
        BlockState marblePillar,
        BlockState marbleTrim,
        BlockState marbleSlab,
        BlockState verdigris,
        BlockState verdigrisAccent,
        BlockState lagoonBed,
        BlockState sandBar,
        BlockState water,
        BlockState moss,
        BlockState foliage,
        BlockState bark,
        BlockState lightBlock,
        BlockState fogWall
) {
    /** Pale marble ruins + verdigris bronze + turquoise lagoon for The Drowned Colonnade (the Aurelline). */
    public static RedWorldPalette aurellineMarble() {
        return new RedWorldPalette(
                Blocks.SMOOTH_QUARTZ.defaultBlockState(),
                Blocks.QUARTZ_BRICKS.defaultBlockState(),
                Blocks.QUARTZ_PILLAR.defaultBlockState(),
                Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(),
                Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(),
                Blocks.OXIDIZED_COPPER.defaultBlockState(),
                Blocks.WEATHERED_CUT_COPPER.defaultBlockState(),
                Blocks.PRISMARINE.defaultBlockState(),
                Blocks.SAND.defaultBlockState(),
                Blocks.WATER.defaultBlockState(),
                Blocks.MOSS_BLOCK.defaultBlockState(),
                Blocks.AZALEA_LEAVES.defaultBlockState(),
                Blocks.MANGROVE_WOOD.defaultBlockState(),
                Blocks.SEA_LANTERN.defaultBlockState(),
                Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState()
        );
    }

    public static RedWorldPalette byId(String id) {
        return aurellineMarble();
    }
}
