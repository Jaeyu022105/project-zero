package com.projectzero.worldgen.rail;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModSkyline;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a stretch of railway is built of (DESIGN-DOCUMENT §16f): the country line's mossy cobble and timber, the main
 * line's dressed stone, the city line's concrete and steel, each in the stone of the land it crosses.
 */
enum RailStyle {
    COUNTRY(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS, Blocks.COBBLESTONE_WALL, Blocks.STONE_BRICK_SLAB, Blocks.SPRUCE_LOG),
    COUNTRY_WET(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE_WALL, Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.DARK_OAK_LOG),
    MAIN(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICK_WALL, Blocks.POLISHED_ANDESITE_SLAB, Blocks.SPRUCE_LOG),
    MAIN_WET(Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.MOSSY_STONE_BRICK_WALL, Blocks.POLISHED_ANDESITE_SLAB, Blocks.DARK_OAK_LOG),
    COLD(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICK_WALL, Blocks.POLISHED_DEEPSLATE_SLAB, Blocks.SPRUCE_LOG),
    SAND(Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE_WALL, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.ACACIA_LOG),
    RED_SAND(Blocks.CUT_RED_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.RED_SANDSTONE_WALL, Blocks.SMOOTH_RED_SANDSTONE_SLAB, Blocks.ACACIA_LOG),
    CITY(null, null, Blocks.SMOOTH_STONE, null, Blocks.SMOOTH_STONE_SLAB, Blocks.SPRUCE_LOG);

    private final Block body, worn, trim, parapet, cap, log;

    RailStyle(Block body, Block worn, Block trim, Block parapet, Block cap, Block log) {
        this.body = body;
        this.worn = worn;
        this.trim = trim;
        this.parapet = parapet;
        this.cap = cap;
        this.log = log;
    }

    static RailStyle of(ServerLevel level, int tier, String biome) {
        Continent land = Continent.orFirst(level);
        if (tier >= 3 && land != Continent.THIRD || land == Continent.SECOND) return CITY; // the temple cities keep to masonry
        if (biome.contains("badlands") || biome.contains("mesa")) return RED_SAND;
        if (biome.contains("desert") || biome.contains("dune")) return SAND;
        if (biome.contains("frozen") || biome.contains("snowy") || biome.contains("ice") || biome.contains("jagged")) return COLD;
        boolean wet = biome.contains("swamp") || biome.contains("jungle") || biome.contains("river") || biome.contains("dark")
                || biome.contains("old_growth") || biome.contains("ocean") || biome.contains("bamboo");
        return tier == 1 ? (wet ? COUNTRY_WET : COUNTRY) : (wet ? MAIN_WET : MAIN);
    }

    boolean modern() {
        return this == CITY;
    }

    /** Timber trestles suit wooded country, not sand. */
    boolean timber() {
        return this == COUNTRY || this == COUNTRY_WET || this == COLD;
    }

    /** Masonry at a spot: mostly sound, some of it worn, always the same at the same place. */
    BlockState body(int x, int y, int z) {
        if (this == CITY) return ModCity.CAST_CONCRETE.get().defaultBlockState();
        int h = (x * 73428767) ^ (y * 912931) ^ (z * 42317861);
        h = (h ^ (h >>> 13)) * 0x5bd1e995;
        return (((h >>> 15) & 255) < (this == COUNTRY || this == SAND || this == RED_SAND ? 70 : 38) ? worn : body).defaultBlockState();
    }

    BlockState trim() {
        return trim.defaultBlockState();
    }

    BlockState parapet() {
        return (this == CITY ? ModStreetscape.PROMENADE_RAILING.get() : parapet).defaultBlockState();
    }

    BlockState cap() {
        return cap.defaultBlockState();
    }

    BlockState log() {
        return log.defaultBlockState();
    }

    BlockState steel() {
        return ModSkyline.STEEL_BEAM.get().defaultBlockState();
    }
}
