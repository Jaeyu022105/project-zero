package com.projectzero.sea;

import com.projectzero.ProjectZero;
import com.projectzero.sea.mobs.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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

/**
 * Entity registrations, attributes, and spawn placements for the first sea wave and leviathans
 * (DESIGN-DOCUMENT.md §33b). Hooked from {@code ProjectZero}'s constructor.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SeaEntities {
    private SeaEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ProjectZero.MOD_ID);

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    private static <T extends net.minecraft.world.entity.Entity> RegistryObject<EntityType<T>> reg(
            String id, EntityType.EntityFactory<T> f, float w, float h, int range) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(f, MobCategory.WATER_CREATURE)
                .sized(w, h).clientTrackingRange(range).build(id));
    }

    public static final RegistryObject<EntityType<PuffbellEntity>> PUFFBELL =
            reg("puffbell", PuffbellEntity::new, 0.9F, 0.9F, 8);
    public static final RegistryObject<EntityType<LanternrayEntity>> LANTERNRAY =
            reg("lanternray", LanternrayEntity::new, 1.6F, 0.5F, 10);
    public static final RegistryObject<EntityType<SiltSnapperEntity>> SILT_SNAPPER =
            reg("silt_snapper", SiltSnapperEntity::new, 1.4F, 0.7F, 10);
    public static final RegistryObject<EntityType<KelpwardenEntity>> KELPWARDEN =
            reg("kelpwarden", KelpwardenEntity::new, 1.5F, 1.1F, 10);
    public static final RegistryObject<EntityType<PlateheadEntity>> PLATEHEAD =
            reg("platehead", PlateheadEntity::new, 2.0F, 1.4F, 10);
    public static final RegistryObject<EntityType<LampsnufferEntity>> LAMPSNUFFER =
            reg("lampsnuffer", LampsnufferEntity::new, 2.2F, 1.6F, 10);
    public static final RegistryObject<EntityType<HollowcryEntity>> HOLLOWCRY =
            reg("hollowcry", HollowcryEntity::new, SeaRules.HOLLOWCRY_HEAD_SIZE, SeaRules.HOLLOWCRY_HEAD_SIZE, 16);
    public static final RegistryObject<EntityType<MoorbackEntity>> MOORBACK =
            reg("moorback", MoorbackEntity::new, SeaRules.MOORBACK_WIDTH, SeaRules.MOORBACK_HEIGHT, 20);

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(PUFFBELL.get(), PuffbellEntity.createAttributes().build());
        e.put(LANTERNRAY.get(), LanternrayEntity.createAttributes().build());
        e.put(SILT_SNAPPER.get(), SiltSnapperEntity.createAttributes().build());
        e.put(KELPWARDEN.get(), KelpwardenEntity.createAttributes().build());
        e.put(PLATEHEAD.get(), PlateheadEntity.createAttributes().build());
        e.put(LAMPSNUFFER.get(), LampsnufferEntity.createAttributes().build());
        e.put(HOLLOWCRY.get(), HollowcryEntity.createAttributes().build());
        e.put(MOORBACK.get(), MoorbackEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent e) {
        e.register(PUFFBELL.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                PuffbellEntity::canSpawnPuffbell, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(LANTERNRAY.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LanternrayEntity::canSpawnLanternray, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(SILT_SNAPPER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SiltSnapperEntity::canSpawnSnapper, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(KELPWARDEN.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                KelpwardenEntity::canSpawnKelpwarden, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(PLATEHEAD.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                PlateheadEntity::canSpawnPlatehead, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(LAMPSNUFFER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LampsnufferEntity::canSpawnLampsnuffer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(HOLLOWCRY.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HollowcryEntity::canSpawnHollowcry, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(MOORBACK.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MoorbackEntity::canSpawnMoorback, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
