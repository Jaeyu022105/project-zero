package com.projectzero.registry;

import com.projectzero.city.LampPoleBlock;
import com.projectzero.city.RoadMarkingBlock;
import com.projectzero.city.StreetLightBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Supplier;

/**
 * Tier 3 city blocks (DESIGN-DOCUMENT §16j, mid-century city): asphalt roads and their markings,
 * paving, board-formed concrete, electric street lights and subway tiles. Art: {@code tools/textures/city_blocks.py}.
 */
public final class ModCity {
    private ModCity() {}

    public static void init() {}

    private static BlockBehaviour.Properties stone(MapColor color, float strength) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength, 6.0F)
                .requiresCorrectToolForDrops().sound(SoundType.STONE);
    }

    public static final RegistryObject<Block> ASPHALT = block("asphalt",
            () -> new Block(stone(MapColor.COLOR_GRAY, 1.5F)));
    public static final RegistryObject<Block> ASPHALT_SLAB = block("asphalt_slab",
            () -> new SlabBlock(stone(MapColor.COLOR_GRAY, 1.5F)));
    public static final RegistryObject<Block> ASPHALT_LINE = block("asphalt_line",
            () -> new RoadMarkingBlock(stone(MapColor.COLOR_GRAY, 1.5F)));
    public static final RegistryObject<Block> ASPHALT_CROSSING = block("asphalt_crossing",
            () -> new RoadMarkingBlock(stone(MapColor.COLOR_GRAY, 1.5F)));
    public static final RegistryObject<Block> PAVING_SLABS = block("paving_slabs",
            () -> new Block(stone(MapColor.STONE, 1.5F)));
    public static final RegistryObject<Block> PAVING_SLAB = block("paving_slab",
            () -> new SlabBlock(stone(MapColor.STONE, 1.5F)));
    public static final RegistryObject<Block> CAST_CONCRETE = block("cast_concrete",
            () -> new Block(stone(MapColor.STONE, 1.8F)));
    public static final RegistryObject<Block> LAMP_POLE = block("lamp_pole",
            () -> new LampPoleBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS)
                    .mapColor(MapColor.COLOR_GREEN).noOcclusion()));
    public static final RegistryObject<Block> STREET_LIGHT = block("street_light",
            () -> new StreetLightBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)
                    .mapColor(MapColor.COLOR_GREEN).lightLevel(s -> 15).noOcclusion()));
    public static final RegistryObject<Block> SUBWAY_TILE = block("subway_tile",
            () -> new Block(stone(MapColor.SNOW, 1.5F)));
    public static final RegistryObject<Block> SUBWAY_LINE_TILE = block("subway_line_tile",
            () -> new Block(stone(MapColor.SNOW, 1.5F)));

    /** Creative tab order. */
    public static List<RegistryObject<Block>> all() {
        return List.of(ASPHALT, ASPHALT_SLAB, ASPHALT_LINE, ASPHALT_CROSSING, PAVING_SLABS, PAVING_SLAB, CAST_CONCRETE,
                LAMP_POLE, STREET_LIGHT, SUBWAY_TILE, SUBWAY_LINE_TILE);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
