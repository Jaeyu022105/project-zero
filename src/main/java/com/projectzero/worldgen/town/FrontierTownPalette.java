package com.projectzero.worldgen.town;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Single centralized placeholder block palette for every Frontier Town building (DESIGN-DOCUMENT.md §16a).
 *
 * <p>TODO(claude-art): restyle frontier town materials, roofs, trims, and plaza paving here so every
 * shed, house, cottage, well, and path updates in one place.
 */
public final class FrontierTownPalette {
    private FrontierTownPalette() {}

    // Plaza & paths
    public static final BlockState PLAZA_MAIN = Blocks.COBBLESTONE.defaultBlockState();
    public static final BlockState PLAZA_TRIM = Blocks.STONE_BRICKS.defaultBlockState();
    public static final BlockState PLAZA_MOSS = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
    public static final BlockState PATH_MAIN = Blocks.DIRT_PATH.defaultBlockState();
    public static final BlockState PATH_EDGE = Blocks.COARSE_DIRT.defaultBlockState();
    public static final BlockState GROUND_FILL = Blocks.DIRT.defaultBlockState();
    public static final BlockState SURFACE_GRASS = Blocks.GRASS_BLOCK.defaultBlockState();

    // Shabby sheds
    public static final BlockState SHED_FLOOR = Blocks.PACKED_MUD.defaultBlockState();
    public static final BlockState SHED_WALL = Blocks.OAK_PLANKS.defaultBlockState();
    public static final BlockState SHED_WALL_ALT = Blocks.PACKED_MUD.defaultBlockState();
    public static final BlockState SHED_POST = Blocks.OAK_LOG.defaultBlockState();
    public static final BlockState SHED_ROOF = Blocks.SPRUCE_PLANKS.defaultBlockState();
    public static final BlockState SHED_ROOF_SLAB = Blocks.SPRUCE_SLAB.defaultBlockState();
    public static final BlockState SHED_STRAW = Blocks.HAY_BLOCK.defaultBlockState();
    public static final BlockState SHED_CRATE = Blocks.BARREL.defaultBlockState();

    // Plain houses (2 rooms)
    public static final BlockState HOUSE_FOUNDATION = Blocks.COBBLESTONE.defaultBlockState();
    public static final BlockState HOUSE_FLOOR = Blocks.OAK_PLANKS.defaultBlockState();
    public static final BlockState HOUSE_WALL = Blocks.OAK_PLANKS.defaultBlockState();
    public static final BlockState HOUSE_WALL_LOWER = Blocks.COBBLESTONE.defaultBlockState();
    public static final BlockState HOUSE_POST = Blocks.SPRUCE_LOG.defaultBlockState();
    public static final BlockState HOUSE_ROOF = Blocks.SPRUCE_STAIRS.defaultBlockState();
    public static final BlockState HOUSE_ROOF_FILL = Blocks.SPRUCE_PLANKS.defaultBlockState();
    public static final BlockState HOUSE_WINDOW = Blocks.GLASS_PANE.defaultBlockState();

    // Mentor cottage (Ysolde Varn)
    public static final BlockState COTTAGE_FOUNDATION = Blocks.COBBLESTONE.defaultBlockState();
    public static final BlockState COTTAGE_FLOOR = Blocks.SPRUCE_PLANKS.defaultBlockState();
    public static final BlockState COTTAGE_WALL = Blocks.PACKED_MUD.defaultBlockState();
    public static final BlockState COTTAGE_POST = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
    public static final BlockState COTTAGE_ROOF = Blocks.SPRUCE_STAIRS.defaultBlockState();
    public static final BlockState COTTAGE_PORCH = Blocks.OAK_SLAB.defaultBlockState();

    // Props & field
    public static final BlockState FENCE = Blocks.OAK_FENCE.defaultBlockState();
    public static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    public static final BlockState WELL_STONE = Blocks.COBBLESTONE.defaultBlockState();
    public static final BlockState WELL_WALL = Blocks.COBBLESTONE_WALL.defaultBlockState();

    // Tavern (TODO(claude-art): restyle frontier tavern timbering, hearth stone, bar counter, and upstairs rooms)
    public static final BlockState TAVERN_FLOOR = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    public static final BlockState TAVERN_UPPER_FLOOR = Blocks.SPRUCE_PLANKS.defaultBlockState();
    public static final BlockState TAVERN_WALL = Blocks.SPRUCE_PLANKS.defaultBlockState();
    public static final BlockState TAVERN_WALL_LOWER = Blocks.STONE_BRICKS.defaultBlockState();
    public static final BlockState TAVERN_POST = Blocks.DARK_OAK_LOG.defaultBlockState();
    public static final BlockState TAVERN_ROOF = Blocks.DARK_OAK_STAIRS.defaultBlockState();
    public static final BlockState TAVERN_ROOF_FILL = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    public static final BlockState TAVERN_BAR = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
    public static final BlockState TAVERN_HEARTH = Blocks.BRICKS.defaultBlockState();

    // Workplaces (TODO(claude-art): restyle forge corner and plaza market stall awnings)
    public static final BlockState FORGE_STONE = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    public static final BlockState STALL_AWNING_A = Blocks.RED_WOOL.defaultBlockState();
    public static final BlockState STALL_AWNING_B = Blocks.WHITE_WOOL.defaultBlockState();

    public static BlockState plazaStone(RandomSource r) {
        int roll = r.nextInt(10);
        if (roll == 0) return PLAZA_MOSS;
        if (roll <= 3) return PLAZA_TRIM;
        return PLAZA_MAIN;
    }

    public static BlockState shedWall(RandomSource r) {
        return r.nextInt(3) == 0 ? SHED_WALL_ALT : SHED_WALL;
    }
}
