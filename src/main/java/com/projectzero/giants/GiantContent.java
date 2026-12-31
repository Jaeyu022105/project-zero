package com.projectzero.giants;

import com.projectzero.ProjectZero;
import com.projectzero.giants.titan.TitanEntity;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Supplier;

/** Giants, Cyclops, titan, their boulders, the stake and what they leave behind. Icons: tools/textures/giant_items.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GiantContent {
    private GiantContent() {}

    public static final RegistryObject<EntityType<ElementGiantEntity>> FROST_GIANT = ModEntities.ENTITIES.register("frost_giant", () -> EntityType.Builder.<ElementGiantEntity>of(ElementGiantEntity::frost, MobCategory.MONSTER)
            .sized(GiantRules.WIDTH, GiantRules.HEIGHT).eyeHeight(GiantRules.EYE).clientTrackingRange(12).updateInterval(2).build("frost_giant"));
    public static final RegistryObject<EntityType<ElementGiantEntity>> FIRE_GIANT = ModEntities.ENTITIES.register("fire_giant", () -> EntityType.Builder.<ElementGiantEntity>of(ElementGiantEntity::fire, MobCategory.MONSTER)
            .sized(GiantRules.WIDTH, GiantRules.HEIGHT).eyeHeight(GiantRules.EYE).fireImmune().clientTrackingRange(12).updateInterval(2).build("fire_giant"));
    public static final RegistryObject<EntityType<CyclopsEntity>> POLYPHEMUS = ModEntities.ENTITIES.register("polyphemus", () -> EntityType.Builder.<CyclopsEntity>of(CyclopsEntity::new, MobCategory.MISC)
            .sized(GiantRules.CYCLOPS_WIDTH, GiantRules.CYCLOPS_HEIGHT).eyeHeight(GiantRules.CYCLOPS_EYE).clientTrackingRange(16).updateInterval(2).build("polyphemus"));
    public static final RegistryObject<EntityType<TitanEntity>> KRONOS = ModEntities.ENTITIES.register("kronos", () -> EntityType.Builder.<TitanEntity>of(TitanEntity::new, MobCategory.MISC)
            .sized(9F, 22F).eyeHeight(20F).fireImmune().clientTrackingRange(16).updateInterval(2).build("kronos"));
    public static final RegistryObject<EntityType<GiantBoulderEntity>> BOULDER = ModEntities.ENTITIES.register("giant_boulder", () -> EntityType.Builder.<GiantBoulderEntity>of(GiantBoulderEntity::new, MobCategory.MISC)
            .sized(GiantRules.BOULDER_SIZE, GiantRules.BOULDER_SIZE).fireImmune().clientTrackingRange(12).updateInterval(1).build("giant_boulder"));

    public static final RegistryObject<Item> GLACIER_HEART = ModMaterials.material("glacier_heart", "tooltip.projectzero.source.frost_giant");
    public static final RegistryObject<Item> SLAG_CROWN = ModMaterials.material("slag_crown", "tooltip.projectzero.source.fire_giant");
    public static final RegistryObject<Item> CYCLOPS_EYE = ModMaterials.material("cyclops_eye", "tooltip.projectzero.source.polyphemus");
    public static final RegistryObject<Item> HOUR_OF_KRONOS = ModMaterials.material("hour_of_kronos", "tooltip.projectzero.source.kronos");
    public static final RegistryObject<Item> OLIVE_STAKE = ModItems.ITEMS.register("olive_stake", () -> new StakeItem(new Item.Properties().stacksTo(1), false));
    public static final RegistryObject<Item> GLOWING_STAKE = ModItems.ITEMS.register("glowing_stake", () -> new StakeItem(new Item.Properties().stacksTo(1), true));

    private static final List<RegistryObject<Item>> EGGS = List.of(egg("frost_giant", FROST_GIANT::get, 0x7A96B0, 0xE2FAFF), egg("fire_giant", FIRE_GIANT::get, 0x3A3032, 0xFF7A20),
            egg("polyphemus", POLYPHEMUS::get, 0xB08464, 0xD6CCB6), egg("kronos", KRONOS::get, 0x7E7468, 0xECB43E));

    private static RegistryObject<Item> egg(String id, Supplier<EntityType<? extends Mob>> type, int base, int spots) {
        return ModItems.ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties()));
    }

    public static List<Item> eggs() { return EGGS.stream().map(RegistryObject::get).toList(); }
    public static List<Item> items() { return List.of(GLACIER_HEART.get(), SLAG_CROWN.get(), CYCLOPS_EYE.get(), HOUR_OF_KRONOS.get(), OLIVE_STAKE.get(), GLOWING_STAKE.get()); }

    /** Loads the class, so that everything above is registered in time. */
    public static void init() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(FROST_GIANT.get(), ElementGiantEntity.createAttributes().build());
        event.put(FIRE_GIANT.get(), ElementGiantEntity.createAttributes().build());
        event.put(POLYPHEMUS.get(), CyclopsEntity.createAttributes().build());
        event.put(KRONOS.get(), TitanEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onPlacements(SpawnPlacementRegisterEvent event) {
        for (var type : List.of(FROST_GIANT, FIRE_GIANT)) event.register(type.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ElementGiantEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
