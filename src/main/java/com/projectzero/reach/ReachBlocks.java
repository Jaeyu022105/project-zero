package com.projectzero.reach;

import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The stone, ground and lights of the hidden realms and the parts of the plane that can be got at (§16h). Textures: tools/textures/reach_blocks.py. */
public final class ReachBlocks {
    private ReachBlocks() {}

    private static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    private static BlockBehaviour.Properties stone(MapColor c, float hard, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(hard, 6.0F).requiresCorrectToolForDrops().sound(sound);
    }

    private static <T extends Block> RegistryObject<T> block(String id, Supplier<T> make) {
        RegistryObject<T> b = ModBlocks.BLOCKS.register(id, make);
        ITEMS.add(ModItems.ITEMS.register(id, () -> new BlockItem(b.get(), new Item.Properties())));
        return b;
    }

    // ---- the Upper Reach
    public static final RegistryObject<Block> VIGIL_MARBLE = block("vigil_marble", () -> new Block(stone(MapColor.QUARTZ, 2.0F, SoundType.CALCITE)));
    public static final RegistryObject<Block> VIGIL_BRICKS = block("vigil_bricks", () -> new Block(stone(MapColor.QUARTZ, 2.0F, SoundType.CALCITE)));
    /** Floor tiles with a thin gold inlay. */
    public static final RegistryObject<Block> VIGIL_TILES = block("vigil_tiles", () -> new Block(stone(MapColor.GOLD, 2.0F, SoundType.CALCITE)));
    public static final RegistryObject<RotatedPillarBlock> VIGIL_PILLAR = block("vigil_pillar", () -> new RotatedPillarBlock(stone(MapColor.QUARTZ, 2.0F, SoundType.CALCITE)));
    public static final RegistryObject<StairBlock> VIGIL_STAIRS = block("vigil_stairs", () -> new StairBlock(VIGIL_BRICKS.get().defaultBlockState(), stone(MapColor.QUARTZ, 2.0F, SoundType.CALCITE)));
    public static final RegistryObject<SlabBlock> VIGIL_SLAB = block("vigil_slab", () -> new SlabBlock(stone(MapColor.QUARTZ, 2.0F, SoundType.CALCITE)));
    public static final RegistryObject<Block> CLOUDTURF = block("cloudturf", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.6F).sound(SoundType.MOSS)));
    public static final RegistryObject<Block> CLOUDSTONE = block("cloudstone", () -> new Block(stone(MapColor.CLAY, 1.6F, SoundType.CALCITE)));
    public static final RegistryObject<Block> GILDED_CLOUDSTONE = block("gilded_cloudstone", () -> new Block(stone(MapColor.GOLD, 2.4F, SoundType.CALCITE)));
    /** Cloud packed until it holds a weight. Nobody is hurt by falling on it. */
    public static final RegistryObject<Block> CLOUDBANK = block("cloudbank", () -> new CloudbankBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.2F).sound(SoundType.WOOL)));
    public static final RegistryObject<LeavesBlock> HALOLEAF = block("haloleaf", () -> new LeavesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.2F).randomTicks()
            .sound(SoundType.CHERRY_LEAVES).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> HALO_LAMP = block("halo_lamp", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15)));
    /** Light that falls like water. Whoever stands in it can rise with it or sink. */
    public static final RegistryObject<DraftBlock> LIGHTFALL = block("lightfall", () -> new DraftBlock(false, BlockBehaviour.Properties.of().mapColor(MapColor.NONE).noCollission().noOcclusion()
            .strength(0.3F).sound(SoundType.AMETHYST).lightLevel(s -> 12).pushReaction(PushReaction.DESTROY)));

    // ---- the Under Reach
    public static final RegistryObject<Block> CINDER_ROCK = block("cinder_rock", () -> new Block(stone(MapColor.COLOR_BLACK, 2.2F, SoundType.BASALT)));
    public static final RegistryObject<Block> CINDER_BRICKS = block("cinder_bricks", () -> new Block(stone(MapColor.COLOR_BLACK, 2.4F, SoundType.NETHER_BRICKS)));
    public static final RegistryObject<Block> CINDER_TILES = block("cinder_tiles", () -> new Block(stone(MapColor.TERRACOTTA_BLACK, 2.4F, SoundType.NETHER_BRICKS)));
    /** Black stone bound with iron straps. */
    public static final RegistryObject<RotatedPillarBlock> CINDER_PILLAR = block("cinder_pillar", () -> new RotatedPillarBlock(stone(MapColor.COLOR_BLACK, 2.6F, SoundType.NETHERITE_BLOCK)));
    public static final RegistryObject<StairBlock> CINDER_STAIRS = block("cinder_stairs", () -> new StairBlock(CINDER_BRICKS.get().defaultBlockState(), stone(MapColor.COLOR_BLACK, 2.4F, SoundType.NETHER_BRICKS)));
    public static final RegistryObject<SlabBlock> CINDER_SLAB = block("cinder_slab", () -> new SlabBlock(stone(MapColor.COLOR_BLACK, 2.4F, SoundType.NETHER_BRICKS)));
    public static final RegistryObject<Block> ASHEN_SOIL = block("ashen_soil", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.6F).sound(SoundType.SOUL_SAND)));
    /** Rock with the fire still running in it: it lights the ground and burns whoever stands on it upright. */
    public static final RegistryObject<Block> EMBER_VEIN = block("ember_vein", () -> new EmberVeinBlock(stone(MapColor.FIRE, 2.2F, SoundType.BASALT).lightLevel(s -> 9).emissiveRendering((s, l, p) -> false)));
    public static final RegistryObject<LanternBlock> SOOT_LANTERN = block("soot_lantern", () -> new LanternBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn()
            .strength(3.5F).sound(SoundType.LANTERN).lightLevel(s -> 13).noOcclusion().pushReaction(PushReaction.DESTROY)));
    /** Hot air with sparks in it, strong enough to carry a person. */
    public static final RegistryObject<DraftBlock> UPDRAFT = block("updraft", () -> new DraftBlock(true, BlockBehaviour.Properties.of().mapColor(MapColor.NONE).noCollission().noOcclusion()
            .strength(0.3F).sound(SoundType.FROGLIGHT).lightLevel(s -> 6).pushReaction(PushReaction.DESTROY)));

    // ---- both towers
    /** The doorway between two floors. Which one it leads to depends on where it stands ({@link ReachTowers}). */
    public static final RegistryObject<FloorGateBlock> VIGIL_GATE = block("vigil_gate", () -> new FloorGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).noCollission()
            .strength(-1F, 3600000F).noLootTable().sound(SoundType.AMETHYST).lightLevel(s -> 13)));
    public static final RegistryObject<FloorGateBlock> CINDER_GATE = block("cinder_gate", () -> new FloorGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).noCollission()
            .strength(-1F, 3600000F).noLootTable().sound(SoundType.AMETHYST).lightLevel(s -> 10)));

    // ---- the plane
    public static final RegistryObject<CockpitDoorBlock> COCKPIT_DOOR = block("cockpit_door", () -> new CockpitDoorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(-1F, 3600000F).noLootTable().sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<PlanePartBlock> FLIGHT_YOKE = block("flight_yoke", () -> new PlanePartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(-1F, 3600000F).noLootTable().sound(SoundType.METAL).noOcclusion().lightLevel(s -> 5)));
    public static final RegistryObject<PlanePartBlock> CABIN_HATCH = block("cabin_hatch", () -> new PlanePartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(-1F, 3600000F).noLootTable().sound(SoundType.METAL)));

    public static List<Item> items() { return ITEMS.stream().map(RegistryObject::get).toList(); }

    public static void init() {}
}
