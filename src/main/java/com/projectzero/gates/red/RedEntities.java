package com.projectzero.gates.red;

import com.projectzero.ProjectZero;
import com.projectzero.gates.red.mob.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The creatures of the later red gate worlds (§28b, §29f). Models: tools/mobs/red_beasts.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RedEntities {
    private RedEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ProjectZero.MOD_ID);

    /** Called once from the mod constructor. */
    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        RedBlocks.register(modBus);
    }

    private static <T extends Monster> RegistryObject<EntityType<T>> reg(String id, EntityType.EntityFactory<T> f, float w, float h, float eye, int range) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(w, h).eyeHeight(eye).clientTrackingRange(range).build(id));
    }

    // ---------------------------------------------------------------- the Underside
    public static final RegistryObject<EntityType<LatticeHuskEntity>> LATTICE_HUSK = reg("lattice_husk", LatticeHuskEntity::new, 0.8F, 2.2F, 1.9F, 10);
    public static final RegistryObject<EntityType<LampHuskEntity>> LAMP_HUSK = reg("lamp_husk", LampHuskEntity::new, 0.8F, 2.6F, 2.2F, 10);
    public static final RegistryObject<EntityType<WireCrawlerEntity>> WIRE_CRAWLER = reg("wire_crawler", WireCrawlerEntity::new, 1.4F, 1.0F, 0.7F, 10);
    public static final RegistryObject<EntityType<SuspendedSaintEntity>> SUSPENDED_SAINT = reg("suspended_saint", SuspendedSaintEntity::new, 2.6F, 7.6F, 6.4F, 16);

    // ---------------------------------------------------------------- the Quiet After
    public static final RegistryObject<EntityType<PaleWalkerEntity>> PALE_WALKER = reg("pale_walker", PaleWalkerEntity::new, 0.8F, 2.5F, 2.1F, 10);
    public static final RegistryObject<EntityType<WireShrikeEntity>> WIRE_SHRIKE = reg("wire_shrike", WireShrikeEntity::new, 0.9F, 0.8F, 0.6F, 10);
    public static final RegistryObject<EntityType<LastKeeperEntity>> LAST_KEEPER = reg("last_keeper", LastKeeperEntity::new, 1.7F, 5.2F, 4.4F, 16);
    public static final RegistryObject<EntityType<LingeringEntity>> LINGERING = ENTITIES.register("lingering",
            () -> EntityType.Builder.of(LingeringEntity::new, MobCategory.MISC).sized(0.5F, 1.6F).eyeHeight(1.4F).fireImmune().noSave().clientTrackingRange(8).updateInterval(1).build("lingering"));

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(LATTICE_HUSK.get(), LatticeHuskEntity.createAttributes().build());
        e.put(LAMP_HUSK.get(), LampHuskEntity.createAttributes().build());
        e.put(WIRE_CRAWLER.get(), WireCrawlerEntity.createAttributes().build());
        e.put(SUSPENDED_SAINT.get(), SuspendedSaintEntity.createAttributes().build());
        e.put(PALE_WALKER.get(), PaleWalkerEntity.createAttributes().build());
        e.put(WIRE_SHRIKE.get(), WireShrikeEntity.createAttributes().build());
        e.put(LAST_KEEPER.get(), LastKeeperEntity.createAttributes().build());
        e.put(LINGERING.get(), LingeringEntity.createAttributes().build());
    }
}
