package com.projectzero.koi;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** Koi, their food and bucket, and the pond blocks (DESIGN-DOCUMENT §46). Art and data: tools/textures/koi_pond.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class KoiContent {
    private KoiContent() {}

    public static final TagKey<Item> KOI_FOOD = ItemTags.create(ProjectZero.id("koi_food"));

    public static final RegistryObject<EntityType<KoiEntity>> KOI = ModEntities.ENTITIES.register("koi",
            () -> EntityType.Builder.of(KoiEntity::new, MobCategory.WATER_AMBIENT).sized(0.55F, 0.38F).eyeHeight(0.22F).clientTrackingRange(5).build("koi"));

    public static final RegistryObject<Item> KOI_FEED = ModItems.ITEMS.register("koi_feed", () -> new KoiFeedItem(new Item.Properties()));
    /** What a thrown handful turns into on the water. Never held by a player, so it is in no tab and no recipe. */
    public static final RegistryObject<Item> KOI_PELLET = ModItems.ITEMS.register("koi_pellet", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> KOI_BUCKET = ModItems.ITEMS.register("koi_bucket", () -> new KoiBucketItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KOI_SPAWN_EGG = ModItems.ITEMS.register("koi_spawn_egg",
            () -> new ForgeSpawnEggItem(KOI, 0xF0ECE2, 0xD63E18, new Item.Properties()));

    private static final VoxelShape LANTERN = Shapes.or(Block.box(3, 0, 3, 13, 6, 13), Block.box(4, 6, 4, 12, 11, 12), Block.box(1, 11, 1, 15, 14, 15), Block.box(6, 14, 6, 10, 16, 10));

    /** A low, wide-roofed stone lantern on curved legs, made to be seen over water. */
    public static final RegistryObject<Block> POND_LANTERN = block("pond_lantern", () -> new PondBlocks.Wet(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(1.8F, 6F).requiresCorrectToolForDrops().sound(SoundType.STONE).noOcclusion().lightLevel(s -> 12), LANTERN, LANTERN));
    /** Rounded stones, for pond floors and dry stream beds. */
    public static final RegistryObject<Block> RIVER_PEBBLES = block("river_pebbles", () -> new PondBlocks.Pebbles(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(0.4F).sound(SoundType.GRAVEL).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> BAMBOO_TIPPER = block("bamboo_tipper", () -> new PondBlocks.Tipper(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT).strength(0.8F).sound(SoundType.BAMBOO_WOOD).noOcclusion()));

    public static final RegistryObject<BlockEntityType<PondBlocks.TipperEntity>> TIPPER_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("bamboo_tipper",
            () -> BlockEntityType.Builder.of(PondBlocks.TipperEntity::new, BAMBOO_TIPPER.get()).build(null));

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    /** Called from the mod constructor before the registers fire, so this class has added its entries to them. */
    public static void init() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(KOI.get(), KoiEntity.createAttributes().build());
    }
}
