package com.projectzero.worldgen.rail;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModSkyline;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * What a stretch of railway is built of (DESIGN-DOCUMENT §16f): the country line's mossy cobble and timber, the main
 * line's dressed stone, the city line's concrete and steel, each in the stone of the land it crosses.
 */
enum RailStyle {
    COUNTRY(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS, Blocks.COBBLESTONE_WALL, Blocks.STONE_BRICK_SLAB, Blocks.SPRUCE_LOG, Blocks.STONE_BRICK_STAIRS),
    COUNTRY_WET(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE_WALL, Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.DARK_OAK_LOG, Blocks.MOSSY_STONE_BRICK_STAIRS),
    MAIN(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICK_WALL, Blocks.POLISHED_ANDESITE_SLAB, Blocks.SPRUCE_LOG, Blocks.POLISHED_ANDESITE_STAIRS),
    MAIN_WET(Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.MOSSY_STONE_BRICK_WALL, Blocks.POLISHED_ANDESITE_SLAB, Blocks.DARK_OAK_LOG, Blocks.POLISHED_ANDESITE_STAIRS),
    COLD(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICK_WALL, Blocks.POLISHED_DEEPSLATE_SLAB, Blocks.SPRUCE_LOG, Blocks.POLISHED_DEEPSLATE_STAIRS),
    SAND(Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE_WALL, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.ACACIA_LOG, Blocks.SMOOTH_SANDSTONE_STAIRS),
    RED_SAND(Blocks.CUT_RED_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.RED_SANDSTONE_WALL, Blocks.SMOOTH_RED_SANDSTONE_SLAB, Blocks.ACACIA_LOG, Blocks.SMOOTH_RED_SANDSTONE_STAIRS),
    CITY(null, null, Blocks.SMOOTH_STONE, null, Blocks.SMOOTH_STONE_SLAB, Blocks.SPRUCE_LOG, Blocks.POLISHED_ANDESITE_STAIRS);

    private final Block body, worn, trim, parapet, cap, log, stair;

    RailStyle(Block body, Block worn, Block trim, Block parapet, Block cap, Block log, Block stair) {
        this.body = body;
        this.worn = worn;
        this.trim = trim;
        this.parapet = parapet;
        this.cap = cap;
        this.log = log;
        this.stair = stair;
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

    /**
     * Masonry at a spot: mostly sound, worn in patches a few blocks across and here and there a single stone, always
     * the same at the same place. Evenly sprinkled it looked like noise, not like a wall (2026-12-27).
     */
    BlockState body(int x, int y, int z) {
        if (this == CITY) return ModCity.CAST_CONCRETE.get().defaultBlockState();
        int stone = hash(x, y, z) & 255;
        double patch = patch(x, y, z);
        boolean rough = this == COUNTRY || this == COUNTRY_WET;
        if (patch > (rough ? 0.60 : 0.68)) return (stone < 200 ? worn : body).defaultBlockState();
        if (rough && patch < 0.36 && stone < 190) return trim.defaultBlockState();        // where it was mended with cut stone
        return (stone < 16 ? worn : body).defaultBlockState();
    }

    /** Smooth noise from 0 to 1, in lumps some five blocks wide and three high. */
    static double patch(int x, int y, int z) {
        double fx = x / 5.0, fy = y / 3.0, fz = z / 5.0, out = 0;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy), iz = (int) Math.floor(fz);
        for (int c = 0; c < 8; c++) {
            int a = c & 1, b = c >> 1 & 1, d = c >> 2;
            double w = (a == 0 ? 1 - fx + ix : fx - ix) * (b == 0 ? 1 - fy + iy : fy - iy) * (d == 0 ? 1 - fz + iz : fz - iz);
            out += w * (hash(ix + a, iy + b, iz + d) & 1023) / 1023.0;
        }
        return out;
    }

    static int hash(int x, int y, int z) {
        int h = (x * 73428767) ^ (y * 912931) ^ (z * 42317861);
        h = (h ^ (h >>> 13)) * 0x5bd1e995;
        return h >>> 12;
    }

    /** A step of the trim stone; its full side towards {@code tall}, hung from above when {@code hanging}. */
    BlockState stair(Direction tall, boolean hanging) {
        return stair.defaultBlockState().setValue(StairBlock.FACING, tall).setValue(StairBlock.HALF, hanging ? Half.TOP : Half.BOTTOM);
    }

    /** What the hoops of an undersea tube are cast of: green copper on the old lines, steel in the city. */
    BlockState hoop() {
        return this == CITY ? steel() : (this == SAND || this == RED_SAND ? Blocks.WAXED_EXPOSED_COPPER
                : Blocks.WAXED_WEATHERED_COPPER).defaultBlockState();
    }

    /** Whether ivy takes to it: not in deserts, frost or on the city's concrete. */
    boolean overgrown() {
        return this == COUNTRY || this == COUNTRY_WET || this == MAIN || this == MAIN_WET;
    }

    boolean wet() {
        return this == COUNTRY_WET || this == MAIN_WET;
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
