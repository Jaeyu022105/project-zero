package com.projectzero.gates.red.world;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block palette for a Red Gate fallen-civilization world (§9).
 * Swappable per world so Claude can restyle every ruin district &amp; detail layer in one place.
 * TODO(claude-art): replace placeholder quartz/calcite/copper/prismarine blocks with bespoke
 * Aurelline marble, weathered frieze, mosaic tile, and verdigris bronze blocks.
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

    // ---- Intricate v2 detail-layer variants (centralized for Claude art pass) ----

    public Block marbleStairsBlock() { return Blocks.SMOOTH_QUARTZ_STAIRS; }
    public Block marbleWallBlock() { return Blocks.DIORITE_WALL; }
    public Block verdigrisStairsBlock() { return Blocks.OXIDIZED_CUT_COPPER_STAIRS; }
    public Block verdigrisSlabBlock() { return Blocks.OXIDIZED_CUT_COPPER_SLAB; }
    public Block trimTrapdoorBlock() { return Blocks.WARPED_TRAPDOOR; }

    public BlockState mosaicTileA() { return Blocks.CYAN_GLAZED_TERRACOTTA.defaultBlockState(); }
    public BlockState mosaicTileB() { return Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA.defaultBlockState(); }
    public BlockState goldInlay() { return Blocks.RAW_GOLD_BLOCK.defaultBlockState(); }
    public BlockState domeGlass() { return Blocks.CYAN_STAINED_GLASS.defaultBlockState(); }
    public BlockState cliffRock() { return Blocks.CALCITE.defaultBlockState(); }
    public BlockState cliffRockAlt() { return Blocks.DIORITE.defaultBlockState(); }
    public BlockState floweringFoliage() { return Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState(); }
    public BlockState cherryFoliage() { return Blocks.CHERRY_LEAVES.defaultBlockState(); }
    public BlockState breakableRubble() { return Blocks.GRAVEL.defaultBlockState(); }
    public BlockState bannerTattered() { return Blocks.CYAN_BANNER.defaultBlockState(); }

    /** Noise-mixed weathered marble (smooth, brick, calcite cracks, mossy cobble/stone-brick accents). */
    public BlockState weatheredMarble(int x, int y, int z) {
        int h = Math.floorMod(x * 73428767 ^ y * 912931 ^ z * 19349663, 16);
        if (h == 0 || h == 1) return Blocks.CALCITE.defaultBlockState();
        if (h == 2) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (h == 3) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (h <= 8) return marbleBrick;
        return marble;
    }

    public BlockState weatheredMarble(RandomSource rng) {
        int r = rng.nextInt(10);
        if (r == 0) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (r == 1) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (r == 2) return Blocks.CALCITE.defaultBlockState();
        return r <= 6 ? marbleBrick : marble;
    }

    public BlockState weatheredVerdigris(int x, int y, int z) {
        int h = Math.floorMod(x * 19349 ^ y * 83492 ^ z * 49979, 8);
        if (h == 0) return Blocks.COPPER_BLOCK.defaultBlockState();
        if (h <= 2) return verdigrisAccent;
        return verdigris;
    }
}
