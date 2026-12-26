package com.projectzero.worldgen.path;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModNature;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What a continent's footpaths and airstrips are made of (DESIGN-DOCUMENT §36f). */
public enum PathStyle {
    KINGDOM, MODERN, TEMPLE, NORDIC;

    public static PathStyle of(Continent c) {
        return switch (c) {
            case FIRST -> KINGDOM;
            case SECOND -> MODERN;
            case THIRD -> TEMPLE;
            case FOURTH -> NORDIC;
        };
    }

    /** The walked ground, mixed by place so that chunks agree. */
    BlockState ground(int x, int y, int z) {
        int r = (int) (Mth.getSeed(x, y, z) >>> 20 & 15);
        Block b = switch (this) {
            case KINGDOM -> r < 9 ? Blocks.DIRT_PATH : r < 13 ? Blocks.GRAVEL : Blocks.COARSE_DIRT;
            case MODERN -> r < 11 ? Blocks.GRAVEL : r < 14 ? Blocks.COARSE_DIRT : Blocks.ANDESITE;
            case TEMPLE -> r < 6 ? Blocks.STONE_BRICKS : r < 8 ? Blocks.MOSSY_STONE_BRICKS : r < 11 ? Blocks.DIRT_PATH
                    : r < 13 ? Blocks.CRACKED_STONE_BRICKS : r < 15 ? Blocks.GRAVEL : Blocks.POLISHED_ANDESITE;
            case NORDIC -> r < 7 ? Blocks.DIRT_PATH : r < 11 ? Blocks.GRAVEL : r < 14 ? Blocks.COBBLED_DEEPSLATE : Blocks.TUFF;
        };
        return b.defaultBlockState();
    }

    BlockState step(int x, int y, int z) {
        boolean moss = (Mth.getSeed(x, y, z) >>> 20 & 3) == 0;
        Block b = switch (this) {
            case KINGDOM -> moss ? Blocks.MOSSY_COBBLESTONE_STAIRS : Blocks.COBBLESTONE_STAIRS;
            case MODERN -> Blocks.STONE_BRICK_STAIRS;
            case TEMPLE -> moss ? Blocks.MOSSY_STONE_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS;
            case NORDIC -> Blocks.COBBLED_DEEPSLATE_STAIRS;
        };
        return b.defaultBlockState();
    }

    Block plank() { return this == TEMPLE ? Blocks.MANGROVE_PLANKS : Blocks.SPRUCE_PLANKS; }

    StairBlock plankStep() { return (StairBlock) (this == TEMPLE ? Blocks.MANGROVE_STAIRS : Blocks.SPRUCE_STAIRS); }

    Block rail() { return this == TEMPLE ? Blocks.MANGROVE_FENCE : Blocks.SPRUCE_FENCE; }

    public Block post() { return this == TEMPLE ? Blocks.STRIPPED_MANGROVE_LOG : Blocks.STRIPPED_SPRUCE_LOG; }

    Block lampPost() { return this == TEMPLE ? Blocks.STONE_BRICK_WALL : rail(); }

    public BlockState lamp() {
        return (this == TEMPLE ? ModNature.SPIRIT_LANTERN.get() : Blocks.LANTERN).defaultBlockState();
    }

    public Block wall() {
        return switch (this) {
            case KINGDOM -> Blocks.SPRUCE_PLANKS;
            case MODERN -> ModStreetscape.STUCCO.get();
            case TEMPLE -> ModStreetscape.STUCCO.get();
            case NORDIC -> Blocks.DARK_OAK_PLANKS;
        };
    }

    public ModStreetscape.Roof roof() {
        return this == TEMPLE ? ModStreetscape.JADE_ROOF : this == MODERN || this == NORDIC ? ModStreetscape.SLATE_ROOF : ModStreetscape.VERMILION_ROOF;
    }

    /** A landing strip's surface. */
    public BlockState runway(int x, int z) {
        int r = (int) (Mth.getSeed(x, 0, z) >>> 20 & 15);
        Block b = switch (this) {
            case KINGDOM -> r < 10 ? Blocks.PACKED_MUD : r < 13 ? Blocks.COARSE_DIRT : Blocks.GRAVEL;
            case MODERN -> ModCity.ASPHALT.get();
            case TEMPLE -> r < 9 ? Blocks.STONE_BRICKS : r < 12 ? Blocks.POLISHED_ANDESITE : r < 14 ? Blocks.CRACKED_STONE_BRICKS : Blocks.ANDESITE;
            case NORDIC -> r < 9 ? Blocks.GRAVEL : r < 13 ? Blocks.COBBLED_DEEPSLATE : Blocks.TUFF;
        };
        return b.defaultBlockState();
    }
}
