package com.projectzero.registry;

import com.projectzero.city.FacingPropBlock;
import com.projectzero.city.PromenadeLampPostBlock;
import com.projectzero.city.QuayRibBlock;
import com.projectzero.city.RailingBlock;
import com.projectzero.city.ShapedBlock;
import com.projectzero.city.VendingMachineBlock;
import com.projectzero.furniture.SeatBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Waterfront city blocks for Tier 3-4 (DESIGN-DOCUMENT §34, from the owner's 2026-12-22 clips): tiled roofs, stucco,
 * harbour walls, railings, promenade lamps, shop awnings, café furniture and the hilltop boardwalk.
 * Art, models, recipes and loot: {@code tools/textures/streetscape_blocks.py}.
 */
public final class ModStreetscape {
    private ModStreetscape() {}

    public static void init() {}

    private static final List<RegistryObject<Block>> ALL = new ArrayList<>();

    private static BlockBehaviour.Properties stone(MapColor color, float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(hardness, resistance)
                .requiresCorrectToolForDrops().sound(SoundType.STONE).instrument(NoteBlockInstrument.BASEDRUM);
    }

    /** Fired clay: terracotta's hardness and blast resistance. */
    private static BlockBehaviour.Properties tile(MapColor color) {
        return stone(color, 1.25F, 4.2F).sound(SoundType.DECORATED_POT);
    }

    /** Thin painted ironwork: as hard as iron bars. */
    private static BlockBehaviour.Properties iron(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(5.0F, 6.0F).requiresCorrectToolForDrops()
                .sound(SoundType.METAL).instrument(NoteBlockInstrument.IRON_XYLOPHONE).noOcclusion();
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(2.0F, 3.0F)
                .sound(SoundType.WOOD).instrument(NoteBlockInstrument.BASS).ignitedByLava();
    }

    /** Canvas on a frame: wool's hardness, burns. */
    private static BlockBehaviour.Properties canvas(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.8F).sound(SoundType.WOOL)
                .instrument(NoteBlockInstrument.GUITAR).ignitedByLava().noOcclusion();
    }

    /** One roof material: the full block, its stairs (drawn as four overlapping tile courses) and its slab. */
    public record Roof(RegistryObject<Block> full, RegistryObject<Block> stairs, RegistryObject<Block> slab) {}

    public static final Roof VERMILION_ROOF = roof("vermilion_roof_tiles", MapColor.COLOR_ORANGE);
    public static final Roof JADE_ROOF = roof("jade_roof_tiles", MapColor.WARPED_WART_BLOCK);
    public static final Roof SLATE_ROOF = roof("slate_roof_tiles", MapColor.COLOR_GRAY);
    /** The Nordic islands' roofs (DESIGN-DOCUMENT §36m); the modern cities do not use them. */
    public static final Roof TURF_ROOF = roof("turf_roof_tiles", MapColor.GRASS);
    public static final Roof SHINGLE_ROOF = roof("shingle_roof_tiles", MapColor.COLOR_BROWN);
    public static final List<Roof> ROOFS = List.of(VERMILION_ROOF, JADE_ROOF, SLATE_ROOF);

    public static final RegistryObject<Block> STUCCO = block("stucco",
            () -> new Block(stone(MapColor.QUARTZ, 1.5F, 3.0F)));
    public static final RegistryObject<Block> QUAY_CONCRETE = block("quay_concrete",
            () -> new Block(stone(MapColor.STONE, 1.8F, 6.0F)));
    public static final RegistryObject<Block> QUAY_RIB = block("quay_rib",
            () -> new QuayRibBlock(stone(MapColor.STONE, 1.8F, 6.0F).noOcclusion()));

    public static final RegistryObject<Block> PROMENADE_RAILING = block("promenade_railing",
            () -> new RailingBlock(iron(MapColor.SNOW), 1.5, 1));
    public static final RegistryObject<Block> STONE_BALUSTRADE = block("stone_balustrade",
            () -> new RailingBlock(stone(MapColor.DEEPSLATE, 1.5F, 6.0F).noOcclusion(), 3, 3));
    public static final RegistryObject<Block> PROMENADE_LAMP_POST = block("promenade_lamp_post",
            () -> new PromenadeLampPostBlock(iron(MapColor.COLOR_BLACK)));
    public static final RegistryObject<Block> PROMENADE_LANTERN = block("promenade_lantern",
            () -> new ShapedBlock(iron(MapColor.COLOR_BLACK).strength(3.5F).lightLevel(s -> 15),
                    new double[][]{{6, 0, 6, 10, 3, 10}, {4, 3, 4, 12, 13, 12}, {6, 13, 6, 10, 16, 10}}));

    private static final double[][] AWNING = {{0, 6, 1, 16, 10, 8}, {0, 9, 8, 16, 14, 16}};
    public static final RegistryObject<Block> RED_AWNING = awning("red_awning", MapColor.COLOR_RED);
    public static final RegistryObject<Block> GREEN_AWNING = awning("green_awning", MapColor.COLOR_GREEN);
    public static final RegistryObject<Block> BLUE_AWNING = awning("blue_awning", MapColor.COLOR_BLUE);
    public static final List<RegistryObject<Block>> AWNINGS = List.of(RED_AWNING, GREEN_AWNING, BLUE_AWNING);

    public static final RegistryObject<Block> CAFE_TABLE = block("cafe_table",
            () -> new ShapedBlock(iron(MapColor.COLOR_GREEN).strength(2.5F, 3.0F),
                    new double[][]{{1, 11, 1, 15, 13, 15}, {7, 0, 7, 9, 16, 9}, {4, 0, 4, 12, 1, 12}}));
    public static final RegistryObject<Block> CAFE_CHAIR = block("cafe_chair",
            () -> new SeatBlock(iron(MapColor.COLOR_GREEN).strength(2.5F, 3.0F),
                    new double[][]{{2, 0, 2, 14, 9, 14}, {2, 9, 12, 14, 18, 14}}, 9) {
                @Override
                public int getFlammability(BlockState s, BlockGetter l, BlockPos p, Direction f) { return 0; }

                @Override
                public int getFireSpreadSpeed(BlockState s, BlockGetter l, BlockPos p, Direction f) { return 0; }
            });
    private static final double[][] PARASOL = {{7, 0, 7, 9, 16, 9}, {0, 9, 0, 16, 12, 16}};
    public static final RegistryObject<Block> GREEN_PARASOL = block("green_parasol",
            () -> new ShapedBlock(canvas(MapColor.COLOR_GREEN), PARASOL));
    public static final RegistryObject<Block> OCHRE_PARASOL = block("ochre_parasol",
            () -> new ShapedBlock(canvas(MapColor.COLOR_ORANGE), PARASOL));

    public static final RegistryObject<Block> AIR_CONDITIONER = block("air_conditioner",
            () -> new FacingPropBlock(iron(MapColor.SNOW).strength(2.5F, 3.0F), new double[][]{{1, 1, 8, 15, 13, 16}}));
    public static final RegistryObject<Block> FLOWER_BOX = block("flower_box",
            () -> new FacingPropBlock(wood().noOcclusion().strength(1.0F), new double[][]{{0, 5, 9, 16, 11, 16}}));
    public static final RegistryObject<Block> VENDING_MACHINE = block("vending_machine",
            () -> new VendingMachineBlock(iron(MapColor.COLOR_RED).strength(3.0F, 6.0F).lightLevel(s -> 9), "drinks"));

    public static final RegistryObject<Block> BOARDWALK_PLANKS = block("boardwalk_planks", () -> new Block(wood()));
    public static final RegistryObject<Block> BOARDWALK_SLAB = block("boardwalk_slab", () -> new SlabBlock(wood()));
    public static final RegistryObject<Block> BOARDWALK_RAILING = block("boardwalk_railing",
            () -> new RailingBlock(wood().noOcclusion(), 3, 1.5));

    // The cargo wagon in a town's cart yard (§16a, owner 2026-12-25). Art and models: tools/textures/wagon.py.
    public static final RegistryObject<Block> WAGON_BED = block("wagon_bed",
            () -> new com.projectzero.city.WagonBedBlock(wood().noOcclusion()));
    /** Hangs on the side of the bed; {@code facing} points away from it. */
    public static final RegistryObject<Block> WAGON_WHEEL = block("wagon_wheel",
            () -> new FacingPropBlock(wood().noOcclusion(), new double[][]{{0, 0, 11, 16, 16, 14}}));
    public static final RegistryObject<Block> SMALL_WAGON_WHEEL = block("small_wagon_wheel",
            () -> new FacingPropBlock(wood().noOcclusion(), new double[][]{{0, 0, 11, 16, 16, 14}}));
    /** One of the pair of poles a horse stands between; {@code facing} points away from the bed. */
    public static final RegistryObject<Block> WAGON_SHAFT = block("wagon_shaft",
            () -> new FacingPropBlock(wood().noOcclusion(), new double[][]{{6, 6, 0, 10, 15, 16}}));
    public static final RegistryObject<Block> GRAIN_SACKS = block("grain_sacks",
            () -> new FacingPropBlock(canvas(MapColor.SAND), new double[][]{{1, 0, 2, 15, 13, 14}}));

    /** Creative tab order. */
    public static List<RegistryObject<Block>> all() {
        return ALL;
    }

    private static Roof roof(String name, MapColor color) {
        RegistryObject<Block> full = block(name, () -> new Block(tile(color)));
        String one = name.substring(0, name.length() - 1); // "..._tile"
        return new Roof(full, block(one + "_stairs", () -> new StairBlock(full.get().defaultBlockState(), tile(color))),
                block(one + "_slab", () -> new SlabBlock(tile(color))));
    }

    private static RegistryObject<Block> awning(String name, MapColor color) {
        return block(name, () -> new FacingPropBlock(canvas(color), AWNING));
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        ALL.add(b);
        return b;
    }
}
