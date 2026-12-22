package com.projectzero.myth;

import com.projectzero.ProjectZero;
import com.projectzero.myth.marblewidow.MarblewidowEntity;
import com.projectzero.myth.mismane.MismaneEntity;
import com.projectzero.myth.mobs.*;
import com.projectzero.myth.projectile.BronzeQuillArrowEntity;
import com.projectzero.myth.projectile.StoneSpitEntity;
import com.projectzero.myth.thricemaw.ThricemawEntity;
import com.projectzero.myth.wonders.HoardmawEntity;
import com.projectzero.myth.wonders.LorehornEntity;
import com.projectzero.myth.wonders.LumenhoofEntity;
import net.minecraft.world.entity.Entity;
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
 * Entity registrations, attributes, and natural spawn placements for Continent 1 land & sky myth beasts
 * (DESIGN-DOCUMENT.md §33e). Hooked from {@code ProjectZero}'s constructor.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MythEntities {
    private MythEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ProjectZero.MOD_ID);

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    private static <T extends Entity> RegistryObject<EntityType<T>> reg(
            String id, EntityType.EntityFactory<T> f, MobCategory cat, float w, float h, int range) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(f, cat)
                .sized(w, h).clientTrackingRange(range).build(id));
    }

    // ---- Wild myth monsters (Task 2) ----
    public static final RegistryObject<EntityType<TarnmareEntity>> TARNMARE =
            reg("tarnmare", TarnmareEntity::new, MobCategory.MONSTER, 1.4F, 1.6F, 10);
    public static final RegistryObject<EntityType<StiffwalkerEntity>> STIFFWALKER =
            reg("stiffwalker", StiffwalkerEntity::new, MobCategory.MONSTER, 0.7F, 1.95F, 10);
    public static final RegistryObject<EntityType<GravewrappedEntity>> GRAVEWRAPPED =
            reg("gravewrapped", GravewrappedEntity::new, MobCategory.MONSTER, 0.75F, 2.05F, 10);
    public static final RegistryObject<EntityType<TalismanTornEntity>> TALISMAN_TORN =
            reg("talisman_torn", TalismanTornEntity::new, MobCategory.MONSTER, 0.85F, 2.15F, 10);
    public static final RegistryObject<EntityType<ShrikeflockEntity>> SHRIKEFLOCK =
            reg("shrikeflock", ShrikeflockEntity::new, MobCategory.MONSTER, 0.9F, 1.1F, 12);
    public static final RegistryObject<EntityType<SnatchwingEntity>> SNATCHWING =
            reg("snatchwing", SnatchwingEntity::new, MobCategory.MONSTER, 0.9F, 1.4F, 12);
    public static final RegistryObject<EntityType<OnestiltEntity>> ONESTILT =
            reg("onestilt", OnestiltEntity::new, MobCategory.MONSTER, 1.0F, 2.4F, 12);
    public static final RegistryObject<EntityType<HookwingEntity>> HOOKWING =
            reg("hookwing", HookwingEntity::new, MobCategory.MONSTER, 2.0F, 2.6F, 14);

    // ---- Treasure & wonders (Task 3) ----
    public static final RegistryObject<EntityType<HoardmawEntity>> HOARDMAW =
            reg("hoardmaw", HoardmawEntity::new, MobCategory.CREATURE, 1.1F, 1.0F, 10);
    public static final RegistryObject<EntityType<LumenhoofEntity>> LUMENHOOF =
            reg("lumenhoof", LumenhoofEntity::new, MobCategory.CREATURE, 1.3F, 2.0F, 12);
    public static final RegistryObject<EntityType<LorehornEntity>> LOREHORN =
            reg("lorehorn", LorehornEntity::new, MobCategory.CREATURE, 1.5F, 2.2F, 12);

    // ---- Lair lords (Task 4) ----
    public static final RegistryObject<EntityType<MarblewidowEntity>> MARBLEWIDOW =
            reg("marblewidow", MarblewidowEntity::new, MobCategory.MONSTER, 1.6F, 3.0F, 16);
    public static final RegistryObject<EntityType<MismaneEntity>> MISMANE =
            reg("mismane", MismaneEntity::new, MobCategory.MONSTER, 2.8F, 3.8F, 16);

    // ---- Gate boss (Task 5) ----
    public static final RegistryObject<EntityType<ThricemawEntity>> THRICEMAW =
            reg("thricemaw", ThricemawEntity::new, MobCategory.MONSTER, 3.2F, 4.0F, 16);

    // ---- Projectiles ----
    public static final RegistryObject<EntityType<BronzeQuillArrowEntity>> BRONZE_QUILL_ARROW =
            ENTITIES.register("bronze_quill_arrow", () -> EntityType.Builder.<BronzeQuillArrowEntity>of(
                    BronzeQuillArrowEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(20).build("bronze_quill_arrow"));
    public static final RegistryObject<EntityType<StoneSpitEntity>> STONE_SPIT =
            ENTITIES.register("stone_spit", () -> EntityType.Builder.<StoneSpitEntity>of(
                    StoneSpitEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(10).build("stone_spit"));

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(TARNMARE.get(), TarnmareEntity.createAttributes().build());
        e.put(STIFFWALKER.get(), StiffwalkerEntity.createAttributes().build());
        e.put(GRAVEWRAPPED.get(), GravewrappedEntity.createAttributes().build());
        e.put(TALISMAN_TORN.get(), TalismanTornEntity.createAttributes().build());
        e.put(SHRIKEFLOCK.get(), ShrikeflockEntity.createAttributes().build());
        e.put(SNATCHWING.get(), SnatchwingEntity.createAttributes().build());
        e.put(ONESTILT.get(), OnestiltEntity.createAttributes().build());
        e.put(HOOKWING.get(), HookwingEntity.createAttributes().build());
        e.put(HOARDMAW.get(), HoardmawEntity.createAttributes().build());
        e.put(LUMENHOOF.get(), LumenhoofEntity.createAttributes().build());
        e.put(LOREHORN.get(), LorehornEntity.createAttributes().build());
        e.put(MARBLEWIDOW.get(), MarblewidowEntity.createAttributes().build());
        e.put(MISMANE.get(), MismaneEntity.createAttributes().build());
        e.put(THRICEMAW.get(), ThricemawEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent e) {
        e.register(TARNMARE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnWaterShore, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(STIFFWALKER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnNightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(GRAVEWRAPPED.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnNightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(TALISMAN_TORN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnNightHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(SHRIKEFLOCK.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnDayFlyer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(SNATCHWING.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnDayFlyer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(ONESTILT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnDayHostile, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(HOOKWING.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MythSpawns::canSpawnAnyTimeFlyer, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
