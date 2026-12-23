package com.projectzero.den;

import com.projectzero.ProjectZero;
import com.projectzero.den.mob.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Entity types of the den gates (DESIGN-DOCUMENT §9d). Models: tools/mobs/den_beasts.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DenEntities {
    private DenEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ProjectZero.MOD_ID);

    /** Called once from the mod constructor. */
    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        DenBlocks.register(modBus);
    }

    private static <T extends Monster> RegistryObject<EntityType<T>> reg(String id, EntityType.EntityFactory<T> f,
                                                                       float w, float h, float eye, int range) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(w, h).eyeHeight(eye)
                .clientTrackingRange(range).build(id));
    }

    public static final RegistryObject<EntityType<AmberjawEntity>> AMBERJAW_WORKER =
            reg("amberjaw_worker", AmberjawEntity::worker, 1.1F, 1.0F, 0.7F, 10);
    public static final RegistryObject<EntityType<AmberjawEntity>> AMBERJAW_SOLDIER =
            reg("amberjaw_soldier", AmberjawEntity::soldier, 1.6F, 1.6F, 1.1F, 10);
    public static final RegistryObject<EntityType<AmberjawEntity>> AMBERJAW_SPITTER =
            reg("amberjaw_spitter", AmberjawEntity::spitter, 1.3F, 1.3F, 0.9F, 10);
    public static final RegistryObject<EntityType<AmberjawDroneEntity>> AMBERJAW_DRONE =
            reg("amberjaw_drone", AmberjawDroneEntity::new, 1.1F, 1.0F, 0.7F, 10);
    public static final RegistryObject<EntityType<OssaraEntity>> OSSARA =
            reg("ossara", OssaraEntity::new, 3.8F, 5.0F, 4.0F, 16);
    public static final RegistryObject<EntityType<VeyraxEntity>> VEYRAX =
            reg("veyrax", VeyraxEntity::new, 1.2F, 3.0F, 2.6F, 16);
    public static final RegistryObject<EntityType<WebstalkerEntity>> WEBSTALKER =
            reg("webstalker", WebstalkerEntity::new, 1.4F, 1.0F, 0.7F, 10);
    public static final RegistryObject<EntityType<VelmiraEntity>> VELMIRA =
            reg("velmira", VelmiraEntity::new, 3.6F, 4.2F, 2.8F, 16);
    public static final RegistryObject<EntityType<MireAdderEntity>> MIRE_ADDER =
            reg("mire_adder", MireAdderEntity::new, 0.8F, 0.9F, 0.8F, 10);
    public static final RegistryObject<EntityType<SythraEntity>> SYTHRA =
            reg("sythra", SythraEntity::new, 2.2F, 5.4F, 4.9F, 16);
    public static final RegistryObject<EntityType<OrcDrummerEntity>> ORC_DRUMMER =
            reg("orc_drummer", OrcDrummerEntity::new, 1.2F, 2.4F, 2.0F, 10);
    public static final RegistryObject<EntityType<UrzhakEntity>> URZHAK =
            reg("urzhak", UrzhakEntity::new, 1.6F, 4.0F, 3.4F, 16);
    public static final RegistryObject<EntityType<DenGlobEntity>> GLOB = ENTITIES.register("den_glob",
            () -> EntityType.Builder.<DenGlobEntity>of(DenGlobEntity::new, MobCategory.MISC).sized(0.45F, 0.45F)
                    .clientTrackingRange(8).updateInterval(5).build("den_glob"));

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(AMBERJAW_WORKER.get(), AmberjawEntity.workerAttributes().build());
        e.put(AMBERJAW_SOLDIER.get(), AmberjawEntity.soldierAttributes().build());
        e.put(AMBERJAW_SPITTER.get(), AmberjawEntity.spitterAttributes().build());
        e.put(AMBERJAW_DRONE.get(), AmberjawDroneEntity.createAttributes().build());
        e.put(OSSARA.get(), OssaraEntity.createAttributes().build());
        e.put(VEYRAX.get(), VeyraxEntity.createAttributes().build());
        e.put(WEBSTALKER.get(), WebstalkerEntity.createAttributes().build());
        e.put(VELMIRA.get(), VelmiraEntity.createAttributes().build());
        e.put(MIRE_ADDER.get(), MireAdderEntity.createAttributes().build());
        e.put(SYTHRA.get(), SythraEntity.createAttributes().build());
        e.put(ORC_DRUMMER.get(), OrcDrummerEntity.createAttributes().build());
        e.put(URZHAK.get(), UrzhakEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent e) {
        for (var type : java.util.List.of(AMBERJAW_WORKER, AMBERJAW_SOLDIER, AMBERJAW_SPITTER)) ground(e, type.get());
        ground(e, WEBSTALKER.get());
        ground(e, MIRE_ADDER.get());
        ground(e, ORC_DRUMMER.get());
    }

    private static <T extends Monster> void ground(SpawnPlacementRegisterEvent e, EntityType<T> type) {
        e.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
