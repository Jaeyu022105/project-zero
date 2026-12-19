package com.projectzero.registry;

import com.projectzero.furniture.DeskBlock;
import com.projectzero.furniture.SeatBlock;
import com.projectzero.furniture.TableBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Supplier;

/**
 * Furniture (DESIGN-DOCUMENT §17a): modelled chairs, an armchair, a joining table and a writing desk
 * with drawers. They break like the planks they are made of (axe, hardness 2, burn), and chairs can be
 * sat on. Art and models: {@code tools/textures/furniture.py}.
 */
public final class ModFurniture {
    private ModFurniture() {}

    public static void init() {}

    /** Vanilla planks: hardness 2, blast resistance 3, axe, wood sound, bass note, catches fire from lava. */
    private static BlockBehaviour.Properties wood(MapColor color, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(hardness, 3.0F).sound(SoundType.WOOD)
                .instrument(NoteBlockInstrument.BASS).ignitedByLava().noOcclusion();
    }

    /** Ladder-back chair, outline matching models/block/wooden_chair.json (facing north). */
    private static final double[][] CHAIR = {
            {1, 0, 1, 15, 9, 15},     // legs and seat
            {1, 9, 13, 15, 23, 15},   // back posts, slats and finials
    };
    /** Upholstered armchair: base and cushion, arms, tall back. */
    private static final double[][] ARMCHAIR = {
            {1, 0, 1, 15, 8, 15},
            {0, 2, 1, 3, 13, 15},
            {13, 2, 1, 16, 13, 15},
            {0, 2, 12, 16, 22, 16},
    };

    public static final RegistryObject<Block> WOODEN_CHAIR = block("wooden_chair",
            () -> new SeatBlock(wood(MapColor.WOOD, 2.0F), CHAIR, 9));
    // Cloth over a wooden frame: softer than planks, muffled like wool, still an axe block that burns.
    public static final RegistryObject<Block> CUSHIONED_ARMCHAIR = block("cushioned_armchair",
            () -> new SeatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(1.5F, 2.0F)
                    .sound(SoundType.WOOL).instrument(NoteBlockInstrument.GUITAR).ignitedByLava().noOcclusion(), ARMCHAIR, 8));
    public static final RegistryObject<Block> DINING_TABLE = block("dining_table",
            () -> new TableBlock(wood(MapColor.COLOR_BROWN, 2.0F)));
    // A chest-like piece: hardness 2.5 like a chest or barrel.
    public static final RegistryObject<Block> WRITING_DESK = block("writing_desk",
            () -> new DeskBlock(wood(MapColor.TERRACOTTA_RED, 2.5F)));

    /** Creative tab order. */
    public static List<RegistryObject<Block>> all() {
        return List.of(WOODEN_CHAIR, CUSHIONED_ARMCHAIR, DINING_TABLE, WRITING_DESK);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
