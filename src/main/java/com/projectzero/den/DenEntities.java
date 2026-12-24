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

/** Entity types of the den gates (DESIGN-DOCUMENT §9d to §9f). Models: tools/mobs/den_beasts.py, den_beasts_2.py and den_beasts_3.py. */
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
    public static final RegistryObject<EntityType<PlinthguardEntity>> PLINTHGUARD =
            reg("plinthguard", PlinthguardEntity::new, 1.7F, 2.5F, 2.1F, 10);
    public static final RegistryObject<EntityType<CalliperEntity>> CALLIPER =
            reg("calliper", CalliperEntity::new, 1.2F, 1.7F, 1.0F, 10);
    public static final RegistryObject<EntityType<OrvaneEntity>> ORVANE =
            reg("orvane", OrvaneEntity::new, 1.6F, 4.2F, 3.6F, 16);
    public static final RegistryObject<EntityType<UrnlingEntity>> URNLING =
            reg("urnling", UrnlingEntity::new, 0.9F, 1.1F, 0.7F, 10);
    public static final RegistryObject<EntityType<GiltWardenEntity>> GILT_WARDEN =
            reg("gilt_warden", GiltWardenEntity::new, 1.0F, 2.5F, 2.2F, 10);
    public static final RegistryObject<EntityType<MerrakhenEntity>> MERRAKHEN =
            reg("merrakhen", MerrakhenEntity::new, 1.8F, 4.4F, 3.8F, 16);
    public static final RegistryObject<EntityType<StringlingEntity>> STRINGLING =
            reg("stringling", StringlingEntity::new, 0.7F, 1.6F, 1.35F, 10);
    public static final RegistryObject<EntityType<UnderstudyEntity>> UNDERSTUDY =
            reg("understudy", UnderstudyEntity::new, 0.8F, 2.3F, 2.0F, 10);
    public static final RegistryObject<EntityType<CorvelleEntity>> CORVELLE =
            reg("corvelle", CorvelleEntity::new, 2.0F, 4.2F, 3.6F, 16);
    public static final RegistryObject<EntityType<PalecellEntity>> PALECELL =
            reg("palecell", PalecellEntity::new, 1.2F, 1.1F, 0.6F, 10);
    public static final RegistryObject<EntityType<LashwormEntity>> LASHWORM =
            reg("lashworm", LashwormEntity::new, 1.1F, 2.2F, 1.9F, 10);
    public static final RegistryObject<EntityType<GhorrumEntity>> GHORRUM =
            reg("ghorrum", GhorrumEntity::new, 4.4F, 5.4F, 3.6F, 16);
    public static final RegistryObject<EntityType<StraplingEntity>> STRAPLING =
            reg("strapling", StraplingEntity::new, 0.7F, 2.0F, 1.75F, 10);
    public static final RegistryObject<EntityType<CablegnawEntity>> CABLEGNAW =
            reg("cablegnaw", CablegnawEntity::new, 1.1F, 1.1F, 0.8F, 10);
    public static final RegistryObject<EntityType<HalvornEntity>> HALVORN =
            reg("halvorn", HalvornEntity::new, 1.6F, 4.5F, 3.9F, 16);
    public static final RegistryObject<EntityType<SlaglingEntity>> SLAGLING =
            reg("slagling", SlaglingEntity::new, 0.8F, 1.0F, 0.8F, 10);
    public static final RegistryObject<EntityType<SpoilheapEntity>> SPOILHEAP =
            reg("spoilheap", SpoilheapEntity::new, 1.7F, 2.7F, 2.1F, 10);
    public static final RegistryObject<EntityType<BrondtEntity>> BRONDT =
            reg("brondt", BrondtEntity::new, 2.2F, 4.6F, 3.9F, 16);
    public static final RegistryObject<EntityType<NamebearerEntity>> NAMEBEARER =
            reg("namebearer", NamebearerEntity::new, 0.8F, 2.4F, 2.1F, 10);
    public static final RegistryObject<EntityType<CudgelkinEntity>> CUDGELKIN =
            reg("cudgelkin", CudgelkinEntity::new, 1.1F, 2.2F, 1.8F, 10);
    public static final RegistryObject<EntityType<HaesolEntity>> HAESOL =
            reg("haesol", HaesolEntity::new, 1.8F, 4.6F, 4.0F, 16);
    public static final RegistryObject<EntityType<StarhuskEntity>> STARHUSK =
            reg("starhusk", StarhuskEntity::new, 0.9F, 2.6F, 2.2F, 10);
    public static final RegistryObject<EntityType<VoidhoundEntity>> VOIDHOUND =
            reg("voidhound", VoidhoundEntity::new, 1.2F, 1.7F, 1.4F, 10);
    public static final RegistryObject<EntityType<AurelithEntity>> AURELITH =
            reg("aurelith", AurelithEntity::new, 1.8F, 4.9F, 4.2F, 16);
    public static final RegistryObject<EntityType<HoarkinArcherEntity>> HOARKIN_ARCHER =
            reg("hoarkin_archer", HoarkinArcherEntity::new, 0.8F, 2.3F, 2.0F, 10);
    public static final RegistryObject<EntityType<HoarkinBladeEntity>> HOARKIN_BLADE =
            reg("hoarkin_blade", HoarkinBladeEntity::new, 0.8F, 2.1F, 1.8F, 10);
    public static final RegistryObject<EntityType<SnowmawEntity>> SNOWMAW =
            reg("snowmaw", SnowmawEntity::new, 1.9F, 2.1F, 1.6F, 10);
    public static final RegistryObject<EntityType<HravaneEntity>> HRAVANE =
            reg("hravane", HravaneEntity::new, 1.8F, 4.8F, 4.0F, 16);
    public static final RegistryObject<EntityType<OathHollowEntity>> OATH_HOLLOW =
            reg("oath_hollow", OathHollowEntity::new, 0.9F, 2.4F, 2.1F, 10);
    public static final RegistryObject<EntityType<PennantHollowEntity>> PENNANT_HOLLOW =
            reg("pennant_hollow", PennantHollowEntity::new, 0.9F, 2.5F, 2.2F, 10);
    public static final RegistryObject<EntityType<CaldrithEntity>> CALDRITH =
            reg("caldrith", CaldrithEntity::new, 1.6F, 4.4F, 3.8F, 16);
    public static final RegistryObject<EntityType<CindlingEntity>> CINDLING =
            reg("cindling", CindlingEntity::new, 0.7F, 1.1F, 0.85F, 10);
    public static final RegistryObject<EntityType<PyreBailiffEntity>> PYRE_BAILIFF =
            reg("pyre_bailiff", PyreBailiffEntity::new, 0.9F, 2.5F, 2.1F, 10);
    public static final RegistryObject<EntityType<PyreCantorEntity>> PYRE_CANTOR =
            reg("pyre_cantor", PyreCantorEntity::new, 0.8F, 2.5F, 2.2F, 10);
    public static final RegistryObject<EntityType<TollkeeperEntity>> TOLLKEEPER =
            reg("tollkeeper", TollkeeperEntity::new, 1.8F, 3.1F, 2.5F, 10);
    public static final RegistryObject<EntityType<IzkarathEntity>> IZKARATH =
            reg("izkarath", IzkarathEntity::new, 1.8F, 5.0F, 4.3F, 16);
    public static final RegistryObject<EntityType<TallybackEntity>> TALLYBACK =
            reg("tallyback", TallybackEntity::new, 1.7F, 1.7F, 1.2F, 10);
    public static final RegistryObject<EntityType<GhostTrainEntity>> GHOST_TRAIN = ENTITIES.register("ghost_train",
            () -> EntityType.Builder.<GhostTrainEntity>of(GhostTrainEntity::new, MobCategory.MISC).sized(2.4F, 2.6F)
                    .noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1).build("ghost_train"));
    public static final RegistryObject<EntityType<DenGlobEntity>> GLOB = ENTITIES.register("den_glob",
            () -> EntityType.Builder.<DenGlobEntity>of(DenGlobEntity::new, MobCategory.MISC).sized(0.45F, 0.45F)
                    .clientTrackingRange(8).updateInterval(5).build("den_glob"));

    public static final RegistryObject<EntityType<com.projectzero.den.mob.GlyphShardEntity>> GLYPH_SHARD = ENTITIES.register("glyph_shard",
            () -> EntityType.Builder.<com.projectzero.den.mob.GlyphShardEntity>of(com.projectzero.den.mob.GlyphShardEntity::new, MobCategory.MISC).sized(0.5F, 1.4F)
                    .noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1).build("glyph_shard"));
    public static final RegistryObject<EntityType<com.projectzero.den.shade.FallenBossEntity>> FALLEN_BOSS = ENTITIES.register("fallen_boss",
            () -> EntityType.Builder.<com.projectzero.den.shade.FallenBossEntity>of(com.projectzero.den.shade.FallenBossEntity::new, MobCategory.MISC).sized(2.4F, 1.2F)
                    .noSummon().fireImmune().clientTrackingRange(8).updateInterval(5).build("fallen_boss"));

    /** Small den monsters that a room holds in groups rather than one by one. */
    public static boolean comesInCrowds(EntityType<?> type) {
        return type == STRINGLING.get() || type == PALECELL.get() || type == STRAPLING.get() || type == SLAGLING.get()
                || type == CINDLING.get();
    }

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
        e.put(PLINTHGUARD.get(), PlinthguardEntity.createAttributes().build());
        e.put(CALLIPER.get(), CalliperEntity.createAttributes().build());
        e.put(ORVANE.get(), OrvaneEntity.createAttributes().build());
        e.put(URNLING.get(), UrnlingEntity.createAttributes().build());
        e.put(GILT_WARDEN.get(), GiltWardenEntity.createAttributes().build());
        e.put(MERRAKHEN.get(), MerrakhenEntity.createAttributes().build());
        e.put(STRINGLING.get(), StringlingEntity.createAttributes().build());
        e.put(UNDERSTUDY.get(), UnderstudyEntity.createAttributes().build());
        e.put(CORVELLE.get(), CorvelleEntity.createAttributes().build());
        e.put(PALECELL.get(), PalecellEntity.createAttributes().build());
        e.put(LASHWORM.get(), LashwormEntity.createAttributes().build());
        e.put(GHORRUM.get(), GhorrumEntity.createAttributes().build());
        e.put(STRAPLING.get(), StraplingEntity.createAttributes().build());
        e.put(CABLEGNAW.get(), CablegnawEntity.createAttributes().build());
        e.put(HALVORN.get(), HalvornEntity.createAttributes().build());
        e.put(SLAGLING.get(), SlaglingEntity.createAttributes().build());
        e.put(SPOILHEAP.get(), SpoilheapEntity.createAttributes().build());
        e.put(BRONDT.get(), BrondtEntity.createAttributes().build());
        e.put(NAMEBEARER.get(), NamebearerEntity.createAttributes().build());
        e.put(CUDGELKIN.get(), CudgelkinEntity.createAttributes().build());
        e.put(HAESOL.get(), HaesolEntity.createAttributes().build());
        e.put(STARHUSK.get(), StarhuskEntity.createAttributes().build());
        e.put(VOIDHOUND.get(), VoidhoundEntity.createAttributes().build());
        e.put(AURELITH.get(), AurelithEntity.createAttributes().build());
        e.put(HOARKIN_ARCHER.get(), HoarkinArcherEntity.createAttributes().build());
        e.put(HOARKIN_BLADE.get(), HoarkinBladeEntity.createAttributes().build());
        e.put(SNOWMAW.get(), SnowmawEntity.createAttributes().build());
        e.put(HRAVANE.get(), HravaneEntity.createAttributes().build());
        e.put(OATH_HOLLOW.get(), OathHollowEntity.createAttributes().build());
        e.put(PENNANT_HOLLOW.get(), PennantHollowEntity.createAttributes().build());
        e.put(CALDRITH.get(), CaldrithEntity.createAttributes().build());
        e.put(CINDLING.get(), CindlingEntity.createAttributes().build());
        e.put(PYRE_BAILIFF.get(), PyreBailiffEntity.createAttributes().build());
        e.put(PYRE_CANTOR.get(), PyreCantorEntity.createAttributes().build());
        e.put(TOLLKEEPER.get(), TollkeeperEntity.createAttributes().build());
        e.put(IZKARATH.get(), IzkarathEntity.createAttributes().build());
        e.put(TALLYBACK.get(), TallybackEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent e) {
        for (var type : java.util.List.of(AMBERJAW_WORKER, AMBERJAW_SOLDIER, AMBERJAW_SPITTER)) ground(e, type.get());
        ground(e, WEBSTALKER.get());
        ground(e, MIRE_ADDER.get());
        ground(e, ORC_DRUMMER.get());
        for (var type : java.util.List.of(PLINTHGUARD, CALLIPER, URNLING, GILT_WARDEN, STRINGLING, UNDERSTUDY, PALECELL, LASHWORM,
                STRAPLING, CABLEGNAW, SLAGLING, SPOILHEAP, NAMEBEARER, CUDGELKIN, STARHUSK, VOIDHOUND,
                HOARKIN_ARCHER, HOARKIN_BLADE, SNOWMAW, OATH_HOLLOW, PENNANT_HOLLOW,
                CINDLING, PYRE_BAILIFF, PYRE_CANTOR, TOLLKEEPER, TALLYBACK)) ground(e, type.get());
    }

    private static <T extends Monster> void ground(SpawnPlacementRegisterEvent e, EntityType<T> type) {
        e.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
