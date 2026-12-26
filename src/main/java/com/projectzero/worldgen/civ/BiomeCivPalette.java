package com.projectzero.worldgen.civ;

import com.projectzero.den.DenBlocks;
import com.projectzero.registry.ModNature;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.worldgen.ModBiomes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Per-biome architectural palette for Project Zero settlements (DESIGN-DOCUMENT.md §16a).
 *
 * <p>One named factory per biome family (plains/meadow, forest edge, savanna, taiga) so Claude can
 * restyle each biome's material mix independently without touching layout or builder logic.
 * TODO(claude-art): polish material mixes, trim accents, and biome-specific shutters/roofs.
 */
public record BiomeCivPalette(
        String id,
        BlockState foundationMain,
        BlockState foundationAlt,
        BlockState retainingWall,
        BlockState frameLog,
        BlockState trimLog,
        BlockState wallPrimary,
        BlockState wallPlaster,
        BlockState wallAccent,
        BlockState floorPlanks,
        BlockState upperPlanks,
        Block roofStairsA,
        Block roofSlabA,
        Block roofStairsB,
        Block roofSlabB,
        Block roofTrimStairs,
        Block roofTrimSlab,
        Block doorBlock,
        Block shutterTrapdoor,
        Block fenceBlock,
        Block fenceGateBlock,
        Block stairStepBlock,
        Block slabStepBlock,
        BlockState roadMain,
        BlockState roadWear,
        BlockState roadCobble,
        BlockState bridgePlanks,
        BlockState bridgeFence,
        BlockState hedgeLeaves,
        BlockState treeLog,
        BlockState treeLeaves,
        BlockState flowerA,
        BlockState flowerB,
        BlockState chimneyBlock,
        BlockState chimneyWall
) {
    /** Plains & meadow style: oak timber, spruce roofs/trim, cobble & stone-brick foundations, warm plaster. TODO(claude-art) */
    public static final BiomeCivPalette PLAINS_MEADOW = new BiomeCivPalette(
            "plains_meadow",
            Blocks.COBBLESTONE.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
            Blocks.OAK_LOG.defaultBlockState(),
            Blocks.SPRUCE_LOG.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(),
            Blocks.WHITE_TERRACOTTA.defaultBlockState(),
            Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.SPRUCE_STAIRS,
            Blocks.SPRUCE_SLAB,
            Blocks.OAK_STAIRS,
            Blocks.OAK_SLAB,
            Blocks.COBBLESTONE_STAIRS,
            Blocks.COBBLESTONE_SLAB,
            Blocks.OAK_DOOR,
            Blocks.SPRUCE_TRAPDOOR,
            Blocks.OAK_FENCE,
            Blocks.OAK_FENCE_GATE,
            Blocks.COBBLESTONE_STAIRS,
            Blocks.COBBLESTONE_SLAB,
            Blocks.DIRT_PATH.defaultBlockState(),
            Blocks.COARSE_DIRT.defaultBlockState(),
            Blocks.COBBLESTONE.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.SPRUCE_FENCE.defaultBlockState(),
            Blocks.OAK_LEAVES.defaultBlockState(),
            Blocks.OAK_LOG.defaultBlockState(),
            Blocks.OAK_LEAVES.defaultBlockState(),
            Blocks.POPPY.defaultBlockState(),
            Blocks.CORNFLOWER.defaultBlockState(),
            Blocks.BRICKS.defaultBlockState(),
            Blocks.BRICK_WALL.defaultBlockState()
    );

    /** Forest edge style: spruce & dark-oak timber framing, mossy stone plinths, deep slate/spruce roofs. TODO(claude-art) */
    public static final BiomeCivPalette FOREST_EDGE = new BiomeCivPalette(
            "forest_edge",
            Blocks.COBBLESTONE.defaultBlockState(),
            Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
            Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
            Blocks.DARK_OAK_LOG.defaultBlockState(),
            Blocks.SPRUCE_LOG.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.STRIPPED_OAK_WOOD.defaultBlockState(),
            Blocks.CALCITE.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.DARK_OAK_PLANKS.defaultBlockState(),
            Blocks.DARK_OAK_STAIRS,
            Blocks.DARK_OAK_SLAB,
            Blocks.DEEPSLATE_TILE_STAIRS,
            Blocks.DEEPSLATE_TILE_SLAB,
            Blocks.SPRUCE_STAIRS,
            Blocks.SPRUCE_SLAB,
            Blocks.SPRUCE_DOOR,
            Blocks.DARK_OAK_TRAPDOOR,
            Blocks.SPRUCE_FENCE,
            Blocks.SPRUCE_FENCE_GATE,
            Blocks.STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB,
            Blocks.DIRT_PATH.defaultBlockState(),
            Blocks.PODZOL.defaultBlockState(),
            Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
            Blocks.DARK_OAK_PLANKS.defaultBlockState(),
            Blocks.DARK_OAK_FENCE.defaultBlockState(),
            Blocks.AZALEA_LEAVES.defaultBlockState(),
            Blocks.SPRUCE_LOG.defaultBlockState(),
            Blocks.SPRUCE_LEAVES.defaultBlockState(),
            Blocks.LILY_OF_THE_VALLEY.defaultBlockState(),
            Blocks.ALLIUM.defaultBlockState(),
            Blocks.COBBLESTONE.defaultBlockState(),
            Blocks.COBBLESTONE_WALL.defaultBlockState()
    );

    /** Savanna style: acacia timber, mud-brick foundations, warm terracotta & sandstone plaster. TODO(claude-art) */
    public static final BiomeCivPalette SAVANNA = new BiomeCivPalette(
            "savanna",
            Blocks.MUD_BRICKS.defaultBlockState(),
            Blocks.PACKED_MUD.defaultBlockState(),
            Blocks.MUD_BRICKS.defaultBlockState(),
            Blocks.ACACIA_LOG.defaultBlockState(),
            Blocks.STRIPPED_ACACIA_LOG.defaultBlockState(),
            Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
            Blocks.WHITE_TERRACOTTA.defaultBlockState(),
            Blocks.ORANGE_TERRACOTTA.defaultBlockState(),
            Blocks.ACACIA_PLANKS.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(),
            Blocks.ACACIA_STAIRS,
            Blocks.ACACIA_SLAB,
            Blocks.MUD_BRICK_STAIRS,
            Blocks.MUD_BRICK_SLAB,
            Blocks.SANDSTONE_STAIRS,
            Blocks.SANDSTONE_SLAB,
            Blocks.ACACIA_DOOR,
            Blocks.ACACIA_TRAPDOOR,
            Blocks.ACACIA_FENCE,
            Blocks.ACACIA_FENCE_GATE,
            Blocks.MUD_BRICK_STAIRS,
            Blocks.MUD_BRICK_SLAB,
            Blocks.DIRT_PATH.defaultBlockState(),
            Blocks.COARSE_DIRT.defaultBlockState(),
            Blocks.MUD_BRICKS.defaultBlockState(),
            Blocks.ACACIA_PLANKS.defaultBlockState(),
            Blocks.ACACIA_FENCE.defaultBlockState(),
            Blocks.ACACIA_LEAVES.defaultBlockState(),
            Blocks.ACACIA_LOG.defaultBlockState(),
            Blocks.ACACIA_LEAVES.defaultBlockState(),
            Blocks.ORANGE_TULIP.defaultBlockState(),
            Blocks.DANDELION.defaultBlockState(),
            Blocks.MUD_BRICKS.defaultBlockState(),
            Blocks.MUD_BRICK_WALL.defaultBlockState()
    );

    /** Taiga style: sturdy spruce timber, stone & deepslate footings, steep dark spruce/stone roofs. TODO(claude-art) */
    public static final BiomeCivPalette TAIGA = new BiomeCivPalette(
            "taiga",
            Blocks.COBBLESTONE.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState(),
            Blocks.SPRUCE_LOG.defaultBlockState(),
            Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.LIGHT_GRAY_TERRACOTTA.defaultBlockState(),
            Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(),
            Blocks.DEEPSLATE_BRICK_STAIRS,
            Blocks.DEEPSLATE_BRICK_SLAB,
            Blocks.SPRUCE_STAIRS,
            Blocks.SPRUCE_SLAB,
            Blocks.STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB,
            Blocks.SPRUCE_DOOR,
            Blocks.SPRUCE_TRAPDOOR,
            Blocks.SPRUCE_FENCE,
            Blocks.SPRUCE_FENCE_GATE,
            Blocks.COBBLESTONE_STAIRS,
            Blocks.COBBLESTONE_SLAB,
            Blocks.DIRT_PATH.defaultBlockState(),
            Blocks.GRAVEL.defaultBlockState(),
            Blocks.COBBLESTONE.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.SPRUCE_FENCE.defaultBlockState(),
            Blocks.SPRUCE_LEAVES.defaultBlockState(),
            Blocks.SPRUCE_LOG.defaultBlockState(),
            Blocks.SPRUCE_LEAVES.defaultBlockState(),
            Blocks.FERN.defaultBlockState(),
            Blocks.BLUE_ORCHID.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.STONE_BRICK_WALL.defaultBlockState()
    );

    /** The first continent's cities (§36c): one crown, one look. Grey stone, dark oak frames, slate roofs. */
    public static final BiomeCivPalette KINGDOM = new BiomeCivPalette(
            "kingdom",
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.POLISHED_ANDESITE.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.DARK_OAK_LOG.defaultBlockState(),
            Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.WHITE_TERRACOTTA.defaultBlockState(),
            Blocks.BRICKS.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.DEEPSLATE_TILE_STAIRS,
            Blocks.DEEPSLATE_TILE_SLAB,
            Blocks.DARK_OAK_STAIRS,
            Blocks.DARK_OAK_SLAB,
            Blocks.STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB,
            Blocks.DARK_OAK_DOOR,
            Blocks.DARK_OAK_TRAPDOOR,
            Blocks.DARK_OAK_FENCE,
            Blocks.DARK_OAK_FENCE_GATE,
            Blocks.STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB,
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState(),
            Blocks.POLISHED_ANDESITE.defaultBlockState(),
            Blocks.DARK_OAK_PLANKS.defaultBlockState(),
            Blocks.DARK_OAK_FENCE.defaultBlockState(),
            Blocks.AZALEA_LEAVES.defaultBlockState(),
            Blocks.OAK_LOG.defaultBlockState(),
            Blocks.OAK_LEAVES.defaultBlockState(),
            Blocks.CORNFLOWER.defaultBlockState(),
            Blocks.WHITE_TULIP.defaultBlockState(),
            Blocks.BRICKS.defaultBlockState(),
            Blocks.BRICK_WALL.defaultBlockState()
    );

    /** Second continent (§36): white render over smooth stone, dark tile roofs, grey metal trim. */
    public static final BiomeCivPalette MODERN = new BiomeCivPalette(
            "modern",
            Blocks.SMOOTH_STONE.defaultBlockState(),
            Blocks.POLISHED_ANDESITE.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.QUARTZ_PILLAR.defaultBlockState(),
            Blocks.POLISHED_BASALT.defaultBlockState(),
            Blocks.WHITE_CONCRETE.defaultBlockState(),
            Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(),
            Blocks.GRAY_CONCRETE.defaultBlockState(),
            Blocks.BIRCH_PLANKS.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(),
            Blocks.DEEPSLATE_TILE_STAIRS,
            Blocks.DEEPSLATE_TILE_SLAB,
            Blocks.POLISHED_BLACKSTONE_STAIRS,
            Blocks.POLISHED_BLACKSTONE_SLAB,
            Blocks.SMOOTH_QUARTZ_STAIRS,
            Blocks.SMOOTH_QUARTZ_SLAB,
            Blocks.BIRCH_DOOR,
            Blocks.SPRUCE_TRAPDOOR,
            Blocks.BIRCH_FENCE,
            Blocks.BIRCH_FENCE_GATE,
            Blocks.STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB,
            Blocks.SMOOTH_STONE.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState(),
            Blocks.POLISHED_ANDESITE.defaultBlockState(),
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Blocks.DARK_OAK_FENCE.defaultBlockState(),
            Blocks.OAK_LEAVES.defaultBlockState(),
            Blocks.OAK_LOG.defaultBlockState(),
            Blocks.OAK_LEAVES.defaultBlockState(),
            Blocks.WHITE_TULIP.defaultBlockState(),
            Blocks.AZURE_BLUET.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.STONE_BRICK_WALL.defaultBlockState()
    );

    /** Second continent, dry and autumn land: brick and pale stone, copper-brown roofs. */
    public static final BiomeCivPalette MODERN_WARM = new BiomeCivPalette(
            "modern_warm",
            Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
            Blocks.CUT_SANDSTONE.defaultBlockState(),
            Blocks.BRICKS.defaultBlockState(),
            Blocks.QUARTZ_PILLAR.defaultBlockState(),
            Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),
            Blocks.BRICKS.defaultBlockState(),
            Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
            Blocks.BROWN_CONCRETE.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(),
            Blocks.BIRCH_PLANKS.defaultBlockState(),
            Blocks.MUD_BRICK_STAIRS,
            Blocks.MUD_BRICK_SLAB,
            Blocks.DARK_OAK_STAIRS,
            Blocks.DARK_OAK_SLAB,
            Blocks.SMOOTH_SANDSTONE_STAIRS,
            Blocks.SMOOTH_SANDSTONE_SLAB,
            Blocks.DARK_OAK_DOOR,
            Blocks.DARK_OAK_TRAPDOOR,
            Blocks.DARK_OAK_FENCE,
            Blocks.DARK_OAK_FENCE_GATE,
            Blocks.BRICK_STAIRS,
            Blocks.BRICK_SLAB,
            Blocks.SMOOTH_STONE.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState(),
            Blocks.POLISHED_GRANITE.defaultBlockState(),
            Blocks.DARK_OAK_PLANKS.defaultBlockState(),
            Blocks.DARK_OAK_FENCE.defaultBlockState(),
            Blocks.OAK_LEAVES.defaultBlockState(),
            Blocks.OAK_LOG.defaultBlockState(),
            Blocks.OAK_LEAVES.defaultBlockState(),
            Blocks.ORANGE_TULIP.defaultBlockState(),
            Blocks.DANDELION.defaultBlockState(),
            Blocks.BRICKS.defaultBlockState(),
            Blocks.BRICK_WALL.defaultBlockState()
    );

    /**
     * The third continent's palettes (§36e), made on first use: they name our own blocks, and this class can load before
     * the blocks are registered.
     */
    private static final class Temple {
        /** Hamlets and temple towns: dark timber, white plaster, slate roofs with a jade one here and there. */
        public static final BiomeCivPalette TEMPLE_VALE = new BiomeCivPalette(
                "temple_vale",
                Blocks.STONE_BRICKS.defaultBlockState(),
                ModNature.LIMESTONE.get().defaultBlockState(),
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),
                Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState(),
                DenBlocks.COURT_LATTICE.get().defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                ModStreetscape.SLATE_ROOF.stairs().get(),
                ModStreetscape.SLATE_ROOF.slab().get(),
                ModStreetscape.JADE_ROOF.stairs().get(),
                ModStreetscape.JADE_ROOF.slab().get(),
                ModStreetscape.JADE_ROOF.stairs().get(),
                ModStreetscape.JADE_ROOF.slab().get(),
                Blocks.DARK_OAK_DOOR,
                Blocks.DARK_OAK_TRAPDOOR,
                Blocks.MANGROVE_FENCE,
                Blocks.MANGROVE_FENCE_GATE,
                Blocks.STONE_BRICK_STAIRS,
                Blocks.STONE_BRICK_SLAB,
                Blocks.DIRT_PATH.defaultBlockState(),
                Blocks.GRAVEL.defaultBlockState(),
                Blocks.COBBLESTONE.defaultBlockState(),
                Blocks.MANGROVE_PLANKS.defaultBlockState(),
                Blocks.MANGROVE_FENCE.defaultBlockState(),
                Blocks.AZALEA_LEAVES.defaultBlockState(),
                Blocks.CHERRY_LOG.defaultBlockState(),
                Blocks.CHERRY_LEAVES.defaultBlockState(),
                Blocks.PINK_TULIP.defaultBlockState(),
                Blocks.WHITE_TULIP.defaultBlockState(),
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.STONE_BRICK_WALL.defaultBlockState()
        );

        /** Monastery cities and the sky capital: red posts, white plaster, jade roofs. */
        public static final BiomeCivPalette TEMPLE_COURT = new BiomeCivPalette(
                "temple_court",
                Blocks.STONE_BRICKS.defaultBlockState(),
                ModNature.LIMESTONE.get().defaultBlockState(),
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState(),
                Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState(),
                DenBlocks.COURT_LATTICE.get().defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                ModStreetscape.JADE_ROOF.stairs().get(),
                ModStreetscape.JADE_ROOF.slab().get(),
                ModStreetscape.SLATE_ROOF.stairs().get(),
                ModStreetscape.SLATE_ROOF.slab().get(),
                ModStreetscape.SLATE_ROOF.stairs().get(),
                ModStreetscape.SLATE_ROOF.slab().get(),
                Blocks.DARK_OAK_DOOR,
                Blocks.DARK_OAK_TRAPDOOR,
                Blocks.MANGROVE_FENCE,
                Blocks.MANGROVE_FENCE_GATE,
                Blocks.STONE_BRICK_STAIRS,
                Blocks.STONE_BRICK_SLAB,
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.ANDESITE.defaultBlockState(),
                ModNature.LIMESTONE.get().defaultBlockState(),
                Blocks.MANGROVE_PLANKS.defaultBlockState(),
                Blocks.MANGROVE_FENCE.defaultBlockState(),
                Blocks.AZALEA_LEAVES.defaultBlockState(),
                Blocks.CHERRY_LOG.defaultBlockState(),
                Blocks.CHERRY_LEAVES.defaultBlockState(),
                Blocks.PINK_TULIP.defaultBlockState(),
                Blocks.WHITE_TULIP.defaultBlockState(),
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.STONE_BRICK_WALL.defaultBlockState()
        );
    }

    /** The fourth continent's palettes (§36k): tarred timber on dark stone. Made on first use, as the temples' are. */
    private static final class Nordic {
        /** Fishing villages and harbour towns: tarred boards, red and ochre paint, turf roofs with a shingled one here and there. */
        public static final BiomeCivPalette NORDIC_HOLM = new BiomeCivPalette(
                "nordic_holm",
                Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.TUFF_BRICKS.defaultBlockState(),
                Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.DARK_OAK_LOG.defaultBlockState(),
                Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.RED_TERRACOTTA.defaultBlockState(),
                Blocks.YELLOW_TERRACOTTA.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                ModStreetscape.TURF_ROOF.stairs().get(),
                ModStreetscape.TURF_ROOF.slab().get(),
                ModStreetscape.SHINGLE_ROOF.stairs().get(),
                ModStreetscape.SHINGLE_ROOF.slab().get(),
                Blocks.SPRUCE_STAIRS,
                Blocks.SPRUCE_SLAB,
                Blocks.DARK_OAK_DOOR,
                Blocks.SPRUCE_TRAPDOOR,
                Blocks.SPRUCE_FENCE,
                Blocks.SPRUCE_FENCE_GATE,
                Blocks.COBBLED_DEEPSLATE_STAIRS,
                Blocks.COBBLED_DEEPSLATE_SLAB,
                Blocks.DIRT_PATH.defaultBlockState(),
                Blocks.GRAVEL.defaultBlockState(),
                Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.SPRUCE_FENCE.defaultBlockState(),
                Blocks.SPRUCE_LEAVES.defaultBlockState(),
                Blocks.BIRCH_LOG.defaultBlockState(),
                Blocks.BIRCH_LEAVES.defaultBlockState(),
                Blocks.OXEYE_DAISY.defaultBlockState(),
                Blocks.CORNFLOWER.defaultBlockState(),
                Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState()
        );

        /** Cities: stone below, painted timber above, tarred shingles and turf. */
        public static final BiomeCivPalette NORDIC_HALL = new BiomeCivPalette(
                "nordic_hall",
                Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.TUFF_BRICKS.defaultBlockState(),
                Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),
                Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.RED_TERRACOTTA.defaultBlockState(),
                Blocks.YELLOW_TERRACOTTA.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                ModStreetscape.SHINGLE_ROOF.stairs().get(),
                ModStreetscape.SHINGLE_ROOF.slab().get(),
                ModStreetscape.TURF_ROOF.stairs().get(),
                ModStreetscape.TURF_ROOF.slab().get(),
                Blocks.SPRUCE_STAIRS,
                Blocks.SPRUCE_SLAB,
                Blocks.DARK_OAK_DOOR,
                Blocks.SPRUCE_TRAPDOOR,
                Blocks.SPRUCE_FENCE,
                Blocks.SPRUCE_FENCE_GATE,
                Blocks.COBBLED_DEEPSLATE_STAIRS,
                Blocks.COBBLED_DEEPSLATE_SLAB,
                Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.GRAVEL.defaultBlockState(),
                Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.SPRUCE_FENCE.defaultBlockState(),
                Blocks.SPRUCE_LEAVES.defaultBlockState(),
                Blocks.BIRCH_LOG.defaultBlockState(),
                Blocks.BIRCH_LEAVES.defaultBlockState(),
                Blocks.OXEYE_DAISY.defaultBlockState(),
                Blocks.CORNFLOWER.defaultBlockState(),
                Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState()
        );
    }

    public BlockState foundation(RandomSource rng) {
        return rng.nextInt(3) == 0 ? foundationAlt : foundationMain;
    }

    public BlockState plazaStone(RandomSource rng) {
        int roll = rng.nextInt(10);
        if (roll == 0) return retainingWall;
        if (roll <= 3) return foundationAlt;
        if (roll <= 6) return foundationMain;
        return Blocks.ANDESITE.defaultBlockState();
    }

    public BlockState roadBlock(RandomSource rng, boolean mainRoad) {
        int roll = rng.nextInt(10);
        if (mainRoad) {
            if (roll < 4) return roadCobble;
            if (roll < 7) return Blocks.GRAVEL.defaultBlockState();
            return roadMain;
        }
        if (roll < 6) return roadMain;
        if (roll < 9) return roadWear;
        return Blocks.GRAVEL.defaultBlockState();
    }

    /** Old-world cities, the first continent's kingdom and the third continent's temples: stone and lanterns, no concrete. */
    public boolean isKingdom() {
        return this == KINGDOM || isTemple() || isNordic();
    }

    /** Towns of the third continent: swept tile roofs, and their own civic buildings. */
    public boolean isTemple() {
        return id.startsWith("temple_");
    }

    /** Towns of the fourth continent. */
    public boolean isNordic() {
        return id.startsWith("nordic_");
    }

    public static BiomeCivPalette byId(String id) {
        if ("forest_edge".equals(id)) return FOREST_EDGE;
        if ("savanna".equals(id)) return SAVANNA;
        if ("taiga".equals(id)) return TAIGA;
        if ("kingdom".equals(id)) return KINGDOM;
        if ("modern".equals(id)) return MODERN;
        if ("modern_warm".equals(id)) return MODERN_WARM;
        if ("temple_vale".equals(id)) return Temple.TEMPLE_VALE;
        if ("temple_court".equals(id)) return Temple.TEMPLE_COURT;
        if ("nordic_holm".equals(id)) return Nordic.NORDIC_HOLM;
        if ("nordic_hall".equals(id)) return Nordic.NORDIC_HALL;
        return PLAINS_MEADOW;
    }

    public static BiomeCivPalette forBiome(Holder<Biome> biome) {
        return byId(idForBiome(biome));
    }

    public static String idForBiome(Holder<Biome> biome) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key == null) return "plains_meadow";
        String path = key.location().getPath();
        if (key.equals(ModBiomes.AMBERWOOD) || key.equals(ModBiomes.COPPER_STEPPE)) return "modern_warm";
        if (ModBiomes.isContinentTwo(key)) return "modern";
        if (ModBiomes.isContinentThree(key)) return "temple_vale";
        if (ModBiomes.isContinentFour(key)) return "nordic_holm";
        if (path.contains("savanna") || path.contains("baobab")) return "savanna";
        if (path.contains("taiga") || path.contains("cloud_forest") || path.contains("spruce")) return "taiga";
        if (path.contains("forest") || path.contains("elderwood") || path.contains("birch") || path.contains("grove")) {
            return "forest_edge";
        }
        return "plains_meadow";
    }
}
