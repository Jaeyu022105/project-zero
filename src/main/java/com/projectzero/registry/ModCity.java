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

    /** Vanilla-style mineral block: pickaxe to drop, hardness and blast resistance near the real material. */
    private static BlockBehaviour.Properties stone(MapColor color, float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(hardness, resistance)
                .requiresCorrectToolForDrops().sound(SoundType.STONE)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASEDRUM);
    }

    // Asphalt is softer than stone (hardness 1.2, like a softer rock); paving matches stone bricks; cast concrete
    // matches vanilla concrete; glazed tiles match terracotta.
    private static BlockBehaviour.Properties asphalt() { return stone(MapColor.COLOR_GRAY, 1.2F, 4.0F); }

    public static final RegistryObject<Block> ASPHALT = block("asphalt",
            () -> new Block(asphalt()));
    public static final RegistryObject<Block> ASPHALT_SLAB = block("asphalt_slab",
            () -> new SlabBlock(asphalt()));
    public static final RegistryObject<Block> ASPHALT_LINE = block("asphalt_line",
            () -> new RoadMarkingBlock(asphalt()));
    public static final RegistryObject<Block> ASPHALT_CROSSING = block("asphalt_crossing",
            () -> new RoadMarkingBlock(asphalt()));
    public static final RegistryObject<Block> PAVING_SLABS = block("paving_slabs",
            () -> new Block(stone(MapColor.STONE, 1.5F, 6.0F)));
    public static final RegistryObject<Block> PAVING_SLAB = block("paving_slab",
            () -> new SlabBlock(stone(MapColor.STONE, 1.5F, 6.0F)));
    public static final RegistryObject<Block> CAST_CONCRETE = block("cast_concrete",
            () -> new Block(stone(MapColor.STONE, 1.8F, 1.8F)));
    public static final RegistryObject<Block> LAMP_POLE = block("lamp_pole",
            () -> new LampPoleBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS)
                    .mapColor(MapColor.COLOR_GREEN).noOcclusion()));
    public static final RegistryObject<Block> STREET_LIGHT = block("street_light",
            () -> new StreetLightBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)
                    .mapColor(MapColor.COLOR_GREEN).lightLevel(s -> 15).noOcclusion()));
    public static final RegistryObject<Block> SUBWAY_TILE = block("subway_tile",
            () -> new Block(stone(MapColor.SNOW, 1.25F, 4.2F)));
    public static final RegistryObject<Block> SUBWAY_LINE_TILE = block("subway_line_tile",
            () -> new Block(stone(MapColor.SNOW, 1.25F, 4.2F)));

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
