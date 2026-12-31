package com.projectzero.registry;

import com.projectzero.city.MillWheelBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

/** The turning parts of the mill houses (DESIGN-DOCUMENT §50). Art and data: tools/textures/mill_wheels.py. */
public final class ModMill {
    private ModMill() {}

    public static final RegistryObject<Block> WINDMILL_SAILS = wheel("windmill_sails", true);
    public static final RegistryObject<Block> WATER_WHEEL = wheel("water_wheel", false);

    public static final RegistryObject<BlockEntityType<MillWheelBlock.Entity>> WHEEL_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("mill_wheel",
            () -> BlockEntityType.Builder.of(MillWheelBlock.Entity::new, WINDMILL_SAILS.get(), WATER_WHEEL.get()).build(null));

    private static RegistryObject<Block> wheel(String name, boolean sails) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, () -> new MillWheelBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD).strength(2F, 3F).sound(SoundType.WOOD).noOcclusion(), sails));
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties().stacksTo(16)));
        return b;
    }

    public static void init() {}
}
