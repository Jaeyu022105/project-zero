package com.projectzero.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;
import java.util.Optional;

/**
 * Our world-generation blocks (biomes, giant mushrooms, trees). Registered into the shared
 * {@link ModBlocks#BLOCKS} and {@link ModItems#ITEMS}; {@link #init()} only forces class loading
 * so the entries exist before the registry events fire.
 */
public final class ModNature {
    private ModNature() {}

    public static void init() {}

    /** Glowing gill layer under giant mushroom caps. */
    public static final RegistryObject<Block> GLOWCAP_GILLS = block("glowcap_gills",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.2F)
                    .sound(SoundType.WART_BLOCK).lightLevel(s -> 12)));

    /** Cap of the violet giant mushroom. */
    public static final RegistryObject<Block> VIOLET_CAP = block("violet_cap",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.2F)
                    .sound(SoundType.WOOD)));

    // ---- Skywood: the pale tree of the Skyfall Isles ----
    public static final RegistryObject<Block> SKYWOOD_LOG = block("skywood_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BIRCH_LOG)
                    .mapColor(MapColor.QUARTZ)));
    public static final RegistryObject<Block> SKYWOOD_PLANKS = block("skywood_planks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BIRCH_PLANKS)
                    .mapColor(MapColor.ICE)));
    public static final RegistryObject<Block> STRIPPED_SKYWOOD_LOG = block("stripped_skywood_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_BIRCH_LOG)
                    .mapColor(MapColor.QUARTZ)));
    public static final RegistryObject<Block> SKYWOOD_WOOD = block("skywood_wood",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_WOOD)
                    .mapColor(MapColor.QUARTZ)));
    public static final RegistryObject<Block> STRIPPED_SKYWOOD_WOOD = block("stripped_skywood_wood",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_BIRCH_WOOD)
                    .mapColor(MapColor.QUARTZ)));
    public static final RegistryObject<Block> SKYWOOD_SLAB = block("skywood_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_SLAB)));
    public static final RegistryObject<Block> SKYWOOD_STAIRS = block("skywood_stairs",
            () -> new StairBlock(SKYWOOD_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_STAIRS)));
    public static final RegistryObject<Block> SKYWOOD_FENCE = block("skywood_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_FENCE)));
    public static final RegistryObject<Block> SKYWOOD_FENCE_GATE = block("skywood_fence_gate",
            () -> new FenceGateBlock(WoodType.BIRCH, BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_FENCE_GATE)));
    public static final RegistryObject<Block> SKYWOOD_DOOR = block("skywood_door",
            () -> new DoorBlock(BlockSetType.BIRCH, BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_DOOR)));
    public static final RegistryObject<Block> SKYWOOD_TRAPDOOR = block("skywood_trapdoor",
            () -> new TrapDoorBlock(BlockSetType.BIRCH, BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_TRAPDOOR)));
    public static final RegistryObject<Block> SKYWOOD_BUTTON = block("skywood_button",
            () -> new ButtonBlock(BlockSetType.BIRCH, com.projectzero.nature.NatureRules.BUTTON_TICKS,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_BUTTON)));
    public static final RegistryObject<Block> SKYWOOD_PRESSURE_PLATE = block("skywood_pressure_plate",
            () -> new PressurePlateBlock(BlockSetType.BIRCH, BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_PRESSURE_PLATE)));
    private static final ResourceKey<ConfiguredFeature<?, ?>> SKYWOOD_TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE,
            com.projectzero.ProjectZero.id("skywood"));
    public static final RegistryObject<Block> SKYWOOD_SAPLING = block("skywood_sapling",
            () -> new SaplingBlock(new TreeGrower("skywood", Optional.of(SKYWOOD_TREE), Optional.empty(), Optional.empty()),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_SAPLING)));
    public static final RegistryObject<Block> SKYWOOD_LEAVES = block("skywood_leaves",
            () -> new net.minecraft.world.level.block.LeavesBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CHERRY_LEAVES)
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)));

    // ---- Round 3 ----
    /** Pale grey-cream limestone: Tsingy needles and karst towers. */
    public static final RegistryObject<Block> LIMESTONE = block("limestone",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CALCITE)
                    .mapColor(MapColor.TERRACOTTA_WHITE).strength(1.2F, 4F)));
    /** Baobab: thick grey-brown bottle trunks of the Baobab Savanna. */
    public static final RegistryObject<Block> BAOBAB_LOG = block("baobab_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.ACACIA_LOG)
                    .mapColor(MapColor.TERRACOTTA_GRAY)));
    public static final RegistryObject<Block> BAOBAB_PLANKS = block("baobab_planks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.ACACIA_PLANKS)
                    .mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)));
    public static final RegistryObject<Block> STRIPPED_BAOBAB_LOG = block("stripped_baobab_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_ACACIA_LOG)
                    .mapColor(MapColor.TERRACOTTA_GRAY)));
    public static final RegistryObject<Block> BAOBAB_WOOD = block("baobab_wood",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_WOOD)
                    .mapColor(MapColor.TERRACOTTA_GRAY)));
    public static final RegistryObject<Block> STRIPPED_BAOBAB_WOOD = block("stripped_baobab_wood",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_ACACIA_WOOD)
                    .mapColor(MapColor.TERRACOTTA_GRAY)));
    public static final RegistryObject<Block> BAOBAB_SLAB = block("baobab_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_SLAB)));
    public static final RegistryObject<Block> BAOBAB_STAIRS = block("baobab_stairs",
            () -> new StairBlock(BAOBAB_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_STAIRS)));
    public static final RegistryObject<Block> BAOBAB_FENCE = block("baobab_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_FENCE)));
    public static final RegistryObject<Block> BAOBAB_FENCE_GATE = block("baobab_fence_gate",
            () -> new FenceGateBlock(WoodType.ACACIA, BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_FENCE_GATE)));
    public static final RegistryObject<Block> BAOBAB_DOOR = block("baobab_door",
            () -> new DoorBlock(BlockSetType.ACACIA, BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_DOOR)));
    public static final RegistryObject<Block> BAOBAB_TRAPDOOR = block("baobab_trapdoor",
            () -> new TrapDoorBlock(BlockSetType.ACACIA, BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_TRAPDOOR)));
    public static final RegistryObject<Block> BAOBAB_BUTTON = block("baobab_button",
            () -> new ButtonBlock(BlockSetType.ACACIA, com.projectzero.nature.NatureRules.BUTTON_TICKS,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_BUTTON)));
    public static final RegistryObject<Block> BAOBAB_PRESSURE_PLATE = block("baobab_pressure_plate",
            () -> new PressurePlateBlock(BlockSetType.ACACIA, BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_PRESSURE_PLATE)));
    private static final ResourceKey<ConfiguredFeature<?, ?>> BAOBAB_TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE,
            com.projectzero.ProjectZero.id("baobab"));
    public static final RegistryObject<Block> BAOBAB_SAPLING = block("baobab_sapling",
            () -> new SaplingBlock(new TreeGrower("baobab", Optional.of(BAOBAB_TREE), Optional.empty(), Optional.empty()),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_SAPLING)));
    public static final RegistryObject<Block> BAOBAB_LEAVES = block("baobab_leaves",
            () -> new net.minecraft.world.level.block.LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_LEAVES)
                    .mapColor(MapColor.COLOR_ORANGE)));
    // ---- Round 4 ----
    /** White salt crust with hexagon cracks: Salt Mirror Flats ground. */
    public static final RegistryObject<Block> SALT_CRUST = block("salt_crust",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CALCITE)
                    .mapColor(MapColor.SNOW).strength(0.6F).sound(SoundType.TUFF)));
    /** Crystalline salt mined from the flats and formed into the salt-brick building set. */
    public static final RegistryObject<Block> SALT_BLOCK = block("salt_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE)
                    .mapColor(MapColor.SNOW).strength(0.8F).sound(SoundType.CALCITE)));
    public static final RegistryObject<Block> POLISHED_SALT = block("polished_salt",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_DIORITE)
                    .mapColor(MapColor.SNOW).strength(1.2F).sound(SoundType.CALCITE)));
    public static final RegistryObject<Block> SALT_BRICKS = block("salt_bricks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS)
                    .mapColor(MapColor.SNOW).strength(1.5F).sound(SoundType.CALCITE)));
    public static final RegistryObject<Block> SALT_BRICK_SLAB = block("salt_brick_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BRICK_SLAB)
                    .mapColor(MapColor.SNOW).strength(1.5F).sound(SoundType.CALCITE)));
    public static final RegistryObject<Block> SALT_BRICK_STAIRS = block("salt_brick_stairs",
            () -> new StairBlock(SALT_BRICKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.BRICK_STAIRS)
                    .mapColor(MapColor.SNOW).strength(1.5F).sound(SoundType.CALCITE)));
    public static final RegistryObject<Block> SALT_BRICK_WALL = block("salt_brick_wall",
            () -> new net.minecraft.world.level.block.WallBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BRICK_WALL)
                    .mapColor(MapColor.SNOW).strength(1.5F).sound(SoundType.CALCITE)));
    public static final RegistryObject<Block> BRINE_REEDS = block("brine_reeds",
            () -> new com.projectzero.nature.BrineReedBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_SEAGRASS)
                    .mapColor(MapColor.PLANT).strength(0.1F).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> REED_BASKET = block("reed_basket",
            () -> new com.projectzero.nature.ReedBasketBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL)
                    .mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.BAMBOO_WOOD).noOcclusion()));
    /** Harvestable pale culm material and the source of the Spirit Bamboo building set. */
    public static final RegistryObject<Block> SPIRIT_BAMBOO_BLOCK = block("spirit_bamboo_block",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_BLOCK)
                    .mapColor(MapColor.COLOR_LIGHT_GREEN).sound(SoundType.BAMBOO_WOOD)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_LEAVES = block("spirit_bamboo_leaves",
            () -> new net.minecraft.world.level.block.LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LEAVES)
                    .mapColor(MapColor.COLOR_LIGHT_GREEN)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_PLANKS = block("spirit_bamboo_planks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_PLANKS)
                    .mapColor(MapColor.COLOR_LIGHT_GREEN).sound(SoundType.BAMBOO_WOOD)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_SLAB = block("spirit_bamboo_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_SLAB).mapColor(MapColor.COLOR_LIGHT_GREEN)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_STAIRS = block("spirit_bamboo_stairs",
            () -> new StairBlock(SPIRIT_BAMBOO_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_STAIRS)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_FENCE = block("spirit_bamboo_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_FENCE).mapColor(MapColor.COLOR_LIGHT_GREEN)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_FENCE_GATE = block("spirit_bamboo_fence_gate",
            () -> new FenceGateBlock(WoodType.BAMBOO, BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_FENCE_GATE)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_DOOR = block("spirit_bamboo_door",
            () -> new DoorBlock(BlockSetType.BAMBOO, BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_DOOR)));
    public static final RegistryObject<Block> SPIRIT_BAMBOO_TRAPDOOR = block("spirit_bamboo_trapdoor",
            () -> new TrapDoorBlock(BlockSetType.BAMBOO, BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_TRAPDOOR)));
    /** Lotus blooms grow over pond water; flowering pads yield a dye ingredient. */
    public static final RegistryObject<Block> LOTUS_PAD = block("lotus_pad",
            () -> new net.minecraft.world.level.block.WaterlilyBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LILY_PAD)
                    .mapColor(MapColor.COLOR_LIGHT_GREEN)));
    public static final RegistryObject<Block> FLOWERING_LOTUS = block("flowering_lotus",
            () -> new net.minecraft.world.level.block.WaterlilyBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LILY_PAD)
                    .mapColor(MapColor.COLOR_PINK)));
    /** Pale paper lantern used along the Spirit Bamboo Sea's stone lanes. */
    public static final RegistryObject<Block> SPIRIT_LANTERN = block("spirit_lantern",
            () -> new net.minecraft.world.level.block.LanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)
                    .mapColor(MapColor.COLOR_LIGHT_GREEN).lightLevel(s -> 13)));
    /** A slanting sheet of light, for beams through the windows of a dark hall (§41). */
    public static final RegistryObject<Block> LIGHT_SHAFT = block("light_shaft",
            () -> new com.projectzero.nature.LightShaftBlock(BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable()
                    .noOcclusion().sound(SoundType.WOOL).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    /** Solid glowing mana crystal: Crystal Tundra outcrops. */
    public static final RegistryObject<Block> MANA_CRYSTAL_BLOCK = block("mana_crystal_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> 10).emissiveRendering((s, l, p) -> true)));
    /** Rope handrail on lashed stakes: plank bridges and cliff paths. */
    public static final RegistryObject<Block> ROPE_RAIL = block("rope_rail",
            () -> new com.projectzero.nature.RopeRailBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(1.0F, 2.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    /** Deck planks of a rope bridge, at the top or middle of the block. */
    public static final RegistryObject<Block> BRIDGE_BOARD = block("bridge_board",
            () -> new com.projectzero.nature.BridgeBoardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(1.5F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    /** Softly glowing night-firefly bush (light 6, shears/Silk Touch drop). TODO(claude-art): placeholder texture. */
    public static final RegistryObject<Block> FIREFLY_BUSH = block("firefly_bush",
            () -> new com.projectzero.worldgen.FireflyBushBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .noCollission()
                    .instabreak()
                    .lightLevel(s -> 6)
                    .sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    // ---- Bloodmoon Steppe: crimson ground cover and thornwood ----
    public static final RegistryObject<Block> BLOOD_GRASS = block("blood_grass",
            () -> new net.minecraft.world.level.block.TallGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)
                    .mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> TALL_BLOOD_GRASS = block("tall_blood_grass",
            () -> new net.minecraft.world.level.block.DoublePlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)
                    .mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> THORNWOOD_LOG = block("thornwood_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_LOG)
                    .mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> THORNWOOD_PLANKS = block("thornwood_planks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> STRIPPED_THORNWOOD_LOG = block("stripped_thornwood_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_DARK_OAK_LOG)
                    .mapColor(MapColor.TERRACOTTA_RED)));
    public static final RegistryObject<Block> STRIPPED_THORNWOOD_WOOD = block("stripped_thornwood_wood",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_DARK_OAK_WOOD)
                    .mapColor(MapColor.TERRACOTTA_RED)));
    public static final RegistryObject<Block> THORNWOOD_WOOD = block("thornwood_wood",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_WOOD)
                    .mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> THORNWOOD_SLAB = block("thornwood_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_SLAB)));
    public static final RegistryObject<Block> THORNWOOD_STAIRS = block("thornwood_stairs",
            () -> new StairBlock(THORNWOOD_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_STAIRS)));
    public static final RegistryObject<Block> THORNWOOD_FENCE = block("thornwood_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_FENCE)));
    public static final RegistryObject<Block> THORNWOOD_FENCE_GATE = block("thornwood_fence_gate",
            () -> new FenceGateBlock(WoodType.DARK_OAK, BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_FENCE_GATE)));
    public static final RegistryObject<Block> THORNWOOD_DOOR = block("thornwood_door",
            () -> new DoorBlock(BlockSetType.DARK_OAK, BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_DOOR)));
    public static final RegistryObject<Block> THORNWOOD_TRAPDOOR = block("thornwood_trapdoor",
            () -> new TrapDoorBlock(BlockSetType.DARK_OAK, BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_TRAPDOOR)));
    public static final RegistryObject<Block> THORNWOOD_THORNS = block("thornwood_thorns",
            () -> new com.projectzero.nature.ThornwoodThornsBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)
                    .mapColor(MapColor.COLOR_RED)));
    private static final ResourceKey<ConfiguredFeature<?, ?>> THORNWOOD_TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE,
            com.projectzero.ProjectZero.id("thornwood"));
    public static final RegistryObject<Block> THORNWOOD_SAPLING = block("thornwood_sapling",
            () -> new SaplingBlock(new TreeGrower("thornwood", Optional.of(THORNWOOD_TREE), Optional.empty(), Optional.empty()),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_SAPLING)));
    public static final RegistryObject<Block> THORNWOOD_LEAVES = block("thornwood_leaves",
            () -> new net.minecraft.world.level.block.LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_LEAVES)
                    .mapColor(MapColor.COLOR_RED)));

    // ---- Mana Wastes: glassed ground and living crystal moss ----
    public static final RegistryObject<Block> MANA_GLASS = block("mana_glass",
            () -> new net.minecraft.world.level.block.StainedGlassBlock(net.minecraft.world.item.DyeColor.PURPLE,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)
                    .mapColor(MapColor.COLOR_PURPLE).strength(0.4F).lightLevel(s -> 4).noOcclusion()
                    .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Block> MANA_GLASS_PANE = block("mana_glass_pane",
            () -> new net.minecraft.world.level.block.IronBarsBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE)
                    .mapColor(MapColor.COLOR_PURPLE).strength(0.3F).lightLevel(s -> 4).noOcclusion()
                    .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Block> CRYSTAL_MOSS = block("crystal_moss",
            () -> new com.projectzero.nature.CrystalMossBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.MOSS_BLOCK)
                    .mapColor(MapColor.COLOR_PURPLE).lightLevel(s -> 3)));
    public static final RegistryObject<Block> CRYSTAL_MOSS_CARPET = block("crystal_moss_carpet",
            () -> new net.minecraft.world.level.block.CarpetBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.MOSS_CARPET)
                    .mapColor(MapColor.COLOR_PURPLE).lightLevel(s -> 3)));
    public static final RegistryObject<Block> MANA_LAMP = block("mana_lamp",
            () -> new com.projectzero.nature.ManaLampBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).mapColor(MapColor.COLOR_PURPLE)
                    .strength(1.5F).lightLevel(s -> 15).sound(SoundType.AMETHYST)
                    .emissiveRendering((s, l, p) -> true).noOcclusion()));

    // ---- One plant or mineral for each remaining biome (DESIGN-DOCUMENT.md §15; art and data: tools/textures/biome_flora.py) ----
    private static BlockBehaviour.Properties flora(MapColor color, int light, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak().sound(sound)
                .lightLevel(s -> light).offsetType(BlockBehaviour.OffsetType.XZ)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }
    /** Capwood: bracket fungus on the giant stems. */
    public static final RegistryObject<Block> GLOWCAP_SHELF = block("glowcap_shelf",
            () -> new com.projectzero.nature.GlowcapShelfBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .strength(0.3F).sound(SoundType.FUNGUS).lightLevel(s -> 9).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    /** Elderwood: pale bells that open to the dark. */
    public static final RegistryObject<Block> ELFBELL = block("elfbell",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.COLOR_LIGHT_BLUE, 5, SoundType.GRASS), 4, 14));
    /** Sky Pillars: the mountain root climbers dig for. */
    public static final RegistryObject<Block> CRAGROOT = edible("cragroot",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.PLANT, 0, SoundType.GRASS), 5, 11),
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).alwaysEdible()
                    .effect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, com.projectzero.nature.NatureRules.CRAGROOT_REGEN_TICKS), 1F).build());
    /** Cloud Forest: a cup that fills with mist. */
    public static final RegistryObject<Block> DEWCUP = block("dewcup",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.COLOR_GREEN, 0, SoundType.GRASS), 4, 13));
    /** Tsingy Blade Forest: a fat-leaved plant living in the slots. */
    public static final RegistryObject<Block> BLADE_ALOE = edible("blade_aloe",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.COLOR_LIGHT_GREEN, 0, SoundType.GRASS), 6, 9),
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).alwaysEdible().fast()
                    .effect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, com.projectzero.nature.NatureRules.ALOE_FIRE_TICKS), 1F).build());
    /** Karst Tower Bay: lit bulbs on the sea floor. */
    public static final RegistryObject<Block> TIDEBULB = block("tidebulb",
            () -> new com.projectzero.nature.TidebulbBlock(flora(MapColor.COLOR_CYAN, 0, SoundType.WET_GRASS)
                    .lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED) ? 10 : 0)));
    /** Geyser Basin: sulfur grown where the steam cools. */
    public static final RegistryObject<Block> SULFUR_SPIKES = block("sulfur_spikes",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.COLOR_YELLOW, 0, SoundType.CALCITE)
                    .strength(0.4F).requiresCorrectToolForDrops(), 5, 10));
    /** Ice Cathedral: a flower of frost. */
    public static final RegistryObject<Block> RIMEBLOOM = block("rimebloom",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.ICE, 3, SoundType.GLASS), 4, 11));
    /** Crystal Tundra: cotton that seeds itself on the snow. */
    public static final RegistryObject<Block> SNOWCOTTON = block("snowcotton",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.SNOW, 0, SoundType.GRASS), 5, 13));
    /** Sunken Ruins Marsh: a gas-filled lamp on a bent stalk. */
    public static final RegistryObject<Block> MARSHLIGHT = block("marshlight",
            () -> new com.projectzero.nature.BiomeFloraBlock(flora(MapColor.COLOR_ORANGE, 11, SoundType.WET_GRASS), 4, 15));
    /** Shattered Sky Plateau: tall silver plumes. */
    public static final RegistryObject<Block> WINDPLUME = block("windplume",
            () -> new com.projectzero.nature.WindplumeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)
                    .mapColor(MapColor.QUARTZ)));

    // ---- Wild shrubs (DESIGN-DOCUMENT.md §48; art, data and where each grows: tools/textures/wild_shrubs.py) ----
    public static final RegistryObject<Block> BRACKEN = block("bracken", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.PLANT, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));
    public static final RegistryObject<Block> EMBERLEAF = block("emberleaf", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.COLOR_ORANGE, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));
    public static final RegistryObject<Block> DOGROSE = block("dogrose", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.COLOR_PINK, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));
    public static final RegistryObject<Block> MOORBELL = block("moorbell", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.COLOR_PURPLE, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));
    public static final RegistryObject<Block> SILVERBRUSH = block("silverbrush", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.TERRACOTTA_LIGHT_GREEN, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));
    public static final RegistryObject<Block> JUNIPER = block("juniper", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.WARPED_NYLIUM, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));
    public static final RegistryObject<Block> BROADFAN = block("broadfan", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.COLOR_GREEN, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));
    public static final RegistryObject<Block> MIREWILLOW = block("mirewillow", () -> new com.projectzero.nature.WildShrubBlock(flora(MapColor.COLOR_RED, 0, SoundType.AZALEA_LEAVES).ignitedByLava()));

    /** Third continent (§36e): rice in the flooded farm terraces. */
    public static final RegistryObject<Block> RICE = block("terrace_rice",
            () -> new com.projectzero.nature.TerraceRiceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS).mapColor(MapColor.PLANT)));

    /** Fourth continent (§36k): ground lava, the sand of its beaches. */
    public static final RegistryObject<Block> BLACK_SAND = block("black_sand",
            () -> new net.minecraft.world.level.block.ColoredFallingBlock(new net.minecraft.util.ColorRGBA(0x2B2A2E),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.COLOR_BLACK)));
    /** Fourth continent (§36k): loose ash and cinders on the volcanoes. */
    public static final RegistryObject<Block> CINDER = block("cinder",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.GRAVEL).mapColor(MapColor.COLOR_GRAY)));

    /** A plant that is planted when used on the ground and eaten otherwise. */
    private static RegistryObject<Block> edible(String name, Supplier<Block> make, net.minecraft.world.food.FoodProperties food) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties().food(food)));
        return b;
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
