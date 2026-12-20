package com.projectzero.wave;

import com.projectzero.ProjectZero;
import com.projectzero.wave.hostile.*;
import com.projectzero.wave.life.*;
import com.projectzero.wave.nature.*;
import com.projectzero.wave.summon.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Entity types of the mob wave (summons, lifestyle, nature, dungeon and overworld mobs). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaveEntities {
    private WaveEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ProjectZero.MOD_ID);

    /** Called once from the mod constructor. */
    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        WaveItems.register(modBus);
    }

    private static <T extends net.minecraft.world.entity.Entity> RegistryObject<EntityType<T>> reg(
            String id, EntityType.EntityFactory<T> f, MobCategory cat, float w, float h, int range) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(f, cat).sized(w, h).clientTrackingRange(range).build(id));
    }

    // summons
    public static final RegistryObject<EntityType<InklingEntity>> INKLING = reg("inkling", InklingEntity::new, MobCategory.CREATURE, 0.6F, 0.7F, 10);
    public static final RegistryObject<EntityType<SpiritHoundEntity>> SPIRIT_HOUND = reg("spirit_hound", SpiritHoundEntity::new, MobCategory.CREATURE, 0.7F, 0.9F, 10);
    public static final RegistryObject<EntityType<BrambleGolemEntity>> BRAMBLE_GOLEM = reg("bramble_golem", BrambleGolemEntity::new, MobCategory.CREATURE, 1.2F, 2.3F, 10);
    public static final RegistryObject<EntityType<LanternChoirEntity>> LANTERN_CHOIR = reg("lantern_choir", LanternChoirEntity::new, MobCategory.CREATURE, 0.8F, 0.8F, 10);
    public static final RegistryObject<EntityType<GlassKestrelEntity>> GLASS_KESTREL = reg("glass_kestrel", GlassKestrelEntity::new, MobCategory.CREATURE, 0.6F, 0.6F, 10);
    public static final RegistryObject<EntityType<MendmothSwarmEntity>> MENDMOTH_SWARM = reg("mendmoth_swarm", MendmothSwarmEntity::new, MobCategory.CREATURE, 0.8F, 0.8F, 10);
    public static final RegistryObject<EntityType<EchoKnightEntity>> ECHO_KNIGHT = reg("echo_knight", EchoKnightEntity::new, MobCategory.CREATURE, 0.7F, 2.0F, 10);
    // lifestyle
    public static final RegistryObject<EntityType<FurrowbackEntity>> FURROWBACK = reg("furrowback", FurrowbackEntity::new, MobCategory.CREATURE, 1.4F, 1.6F, 10);
    public static final RegistryObject<EntityType<DownhenEntity>> DOWNHEN = reg("downhen", DownhenEntity::new, MobCategory.CREATURE, 0.5F, 0.7F, 10);
    public static final RegistryObject<EntityType<BurrwoolEntity>> BURRWOOL = reg("burrwool", BurrwoolEntity::new, MobCategory.CREATURE, 0.9F, 1.1F, 10);
    public static final RegistryObject<EntityType<HearthkitEntity>> HEARTHKIT = reg("hearthkit", HearthkitEntity::new, MobCategory.CREATURE, 0.5F, 0.6F, 10);
    public static final RegistryObject<EntityType<PostwingEntity>> POSTWING = reg("postwing", PostwingEntity::new, MobCategory.CREATURE, 0.5F, 0.5F, 10);
    public static final RegistryObject<EntityType<GranaryNibblerEntity>> GRANARY_NIBBLER = reg("granary_nibbler", GranaryNibblerEntity::new, MobCategory.CREATURE, 0.45F, 0.4F, 8);
    public static final RegistryObject<EntityType<PackstriderEntity>> PACKSTRIDER = reg("packstrider", PackstriderEntity::new, MobCategory.CREATURE, 1.1F, 2.2F, 10);
    // nature
    public static final RegistryObject<EntityType<BrackenDoeEntity>> BRACKEN_DOE = reg("bracken_doe", BrackenDoeEntity::new, MobCategory.CREATURE, 0.9F, 1.5F, 10);
    public static final RegistryObject<EntityType<ShardhareEntity>> SHARDHARE = reg("shardhare", ShardhareEntity::new, MobCategory.CREATURE, 0.5F, 0.6F, 8);
    public static final RegistryObject<EntityType<GlowshellSnailEntity>> GLOWSHELL_SNAIL = reg("glowshell_snail", GlowshellSnailEntity::new, MobCategory.CREATURE, 0.6F, 0.6F, 8);
    public static final RegistryObject<EntityType<StiltwaderEntity>> STILTWADER = reg("stiltwader", StiltwaderEntity::new, MobCategory.CREATURE, 0.7F, 1.9F, 10);
    public static final RegistryObject<EntityType<SteamToadEntity>> STEAM_TOAD = reg("steam_toad", SteamToadEntity::new, MobCategory.CREATURE, 0.6F, 0.5F, 8);
    public static final RegistryObject<EntityType<ShootBadgerEntity>> SHOOT_BADGER = reg("shoot_badger", ShootBadgerEntity::new, MobCategory.CREATURE, 0.8F, 0.7F, 10);
    public static final RegistryObject<EntityType<GlimmerfinEntity>> GLIMMERFIN = reg("glimmerfin", GlimmerfinEntity::new, MobCategory.WATER_AMBIENT, 0.4F, 0.3F, 4);
    public static final RegistryObject<EntityType<PetalWispEntity>> PETAL_WISP = reg("petal_wisp", PetalWispEntity::new, MobCategory.AMBIENT, 0.5F, 0.5F, 8);
    public static final RegistryObject<EntityType<DriftmoteEntity>> DRIFTMOTE = reg("driftmote", DriftmoteEntity::new, MobCategory.AMBIENT, 0.3F, 0.3F, 6);
    // dungeon
    public static final RegistryObject<EntityType<CofferMawEntity>> COFFER_MAW = reg("coffer_maw", CofferMawEntity::new, MobCategory.MONSTER, 0.95F, 0.95F, 10);
    public static final RegistryObject<EntityType<DelveEelEntity>> DELVE_EEL = reg("delve_eel", DelveEelEntity::new, MobCategory.MONSTER, 0.8F, 0.8F, 10);
    public static final RegistryObject<EntityType<HushfangEntity>> HUSHFANG = reg("hushfang", HushfangEntity::new, MobCategory.MONSTER, 0.9F, 1.0F, 10);
    public static final RegistryObject<EntityType<CinderlingEntity>> CINDERLING = reg("cinderling", CinderlingEntity::new, MobCategory.MONSTER, 0.6F, 1.0F, 10);
    public static final RegistryObject<EntityType<RotspinnerEntity>> ROTSPINNER = reg("rotspinner", RotspinnerEntity::new, MobCategory.MONSTER, 1.3F, 0.9F, 10);
    public static final RegistryObject<EntityType<GlyphWardenEntity>> GLYPH_WARDEN = reg("glyph_warden", GlyphWardenEntity::new, MobCategory.MONSTER, 1.1F, 2.4F, 10);
    public static final RegistryObject<EntityType<RiftleechEntity>> RIFTLEECH = reg("riftleech", RiftleechEntity::new, MobCategory.MONSTER, 0.6F, 0.4F, 8);
    // overworld
    public static final RegistryObject<EntityType<CliffcallerHarpyEntity>> CLIFFCALLER_HARPY = reg("cliffcaller_harpy", CliffcallerHarpyEntity::new, MobCategory.MONSTER, 0.7F, 1.8F, 10);
    public static final RegistryObject<EntityType<DuskprowlerEntity>> DUSKPROWLER = reg("duskprowler", DuskprowlerEntity::new, MobCategory.MONSTER, 0.9F, 0.9F, 10);
    public static final RegistryObject<EntityType<BrineScuttlerEntity>> BRINE_SCUTTLER = reg("brine_scuttler", BrineScuttlerEntity::new, MobCategory.MONSTER, 1.0F, 0.6F, 10);
    public static final RegistryObject<EntityType<VentSkinkEntity>> VENT_SKINK = reg("vent_skink", VentSkinkEntity::new, MobCategory.MONSTER, 0.8F, 0.5F, 10);

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(INKLING.get(), InklingEntity.createAttributes().build());
        e.put(SPIRIT_HOUND.get(), SpiritHoundEntity.createAttributes().build());
        e.put(BRAMBLE_GOLEM.get(), BrambleGolemEntity.createAttributes().build());
        e.put(LANTERN_CHOIR.get(), LanternChoirEntity.createAttributes().build());
        e.put(GLASS_KESTREL.get(), GlassKestrelEntity.createAttributes().build());
        e.put(MENDMOTH_SWARM.get(), MendmothSwarmEntity.createAttributes().build());
        e.put(ECHO_KNIGHT.get(), EchoKnightEntity.createAttributes().build());
        e.put(FURROWBACK.get(), FurrowbackEntity.createAttributes().build());
        e.put(DOWNHEN.get(), DownhenEntity.createAttributes().build());
        e.put(BURRWOOL.get(), BurrwoolEntity.createAttributes().build());
        e.put(HEARTHKIT.get(), HearthkitEntity.createAttributes().build());
        e.put(POSTWING.get(), PostwingEntity.createAttributes().build());
        e.put(GRANARY_NIBBLER.get(), GranaryNibblerEntity.createAttributes().build());
        e.put(PACKSTRIDER.get(), PackstriderEntity.createAttributes().build());
        e.put(BRACKEN_DOE.get(), BrackenDoeEntity.createAttributes().build());
        e.put(SHARDHARE.get(), ShardhareEntity.createAttributes().build());
        e.put(GLOWSHELL_SNAIL.get(), GlowshellSnailEntity.createAttributes().build());
        e.put(STILTWADER.get(), StiltwaderEntity.createAttributes().build());
        e.put(STEAM_TOAD.get(), SteamToadEntity.createAttributes().build());
        e.put(SHOOT_BADGER.get(), ShootBadgerEntity.createAttributes().build());
        e.put(GLIMMERFIN.get(), GlimmerfinEntity.createAttributes().build());
        e.put(PETAL_WISP.get(), PetalWispEntity.createAttributes().build());
        e.put(DRIFTMOTE.get(), DriftmoteEntity.createAttributes().build());
        e.put(COFFER_MAW.get(), CofferMawEntity.createAttributes().build());
        e.put(DELVE_EEL.get(), DelveEelEntity.createAttributes().build());
        e.put(HUSHFANG.get(), HushfangEntity.createAttributes().build());
        e.put(CINDERLING.get(), CinderlingEntity.createAttributes().build());
        e.put(ROTSPINNER.get(), RotspinnerEntity.createAttributes().build());
        e.put(GLYPH_WARDEN.get(), GlyphWardenEntity.createAttributes().build());
        e.put(RIFTLEECH.get(), RiftleechEntity.createAttributes().build());
        e.put(CLIFFCALLER_HARPY.get(), CliffcallerHarpyEntity.createAttributes().build());
        e.put(DUSKPROWLER.get(), DuskprowlerEntity.createAttributes().build());
        e.put(BRINE_SCUTTLER.get(), BrineScuttlerEntity.createAttributes().build());
        e.put(VENT_SKINK.get(), VentSkinkEntity.createAttributes().build());
    }

    private static <T extends Mob> void ground(SpawnPlacementRegisterEvent e, EntityType<T> type,
                                               net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> rule) {
        e.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rule,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent e) {
        for (var t : java.util.List.of(FURROWBACK, DOWNHEN, BURRWOOL, GRANARY_NIBBLER, PACKSTRIDER,
                BRACKEN_DOE, SHARDHARE, GLOWSHELL_SNAIL, STILTWADER, STEAM_TOAD, SHOOT_BADGER)) {
            animal(e, t.get());
        }
        ground(e, HEARTHKIT.get(), Animal::checkAnimalSpawnRules);
        ground(e, POSTWING.get(), Mob::checkMobSpawnRules);
        ground(e, PETAL_WISP.get(), Mob::checkMobSpawnRules);
        ground(e, DRIFTMOTE.get(), Mob::checkMobSpawnRules);
        e.register(GLIMMERFIN.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterAnimal::checkSurfaceWaterAnimalSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        for (var t : java.util.List.of(COFFER_MAW, DELVE_EEL, HUSHFANG, CINDERLING, ROTSPINNER, GLYPH_WARDEN, RIFTLEECH,
                CLIFFCALLER_HARPY, DUSKPROWLER, VENT_SKINK)) {
            monster(e, t.get());
        }
        ground(e, BRINE_SCUTTLER.get(), Monster::checkAnyLightMonsterSpawnRules);
    }

    @SuppressWarnings("unchecked")
    private static void animal(SpawnPlacementRegisterEvent e, EntityType<?> type) {
        ground(e, (EntityType<Animal>) type, Animal::checkAnimalSpawnRules);
    }

    @SuppressWarnings("unchecked")
    private static void monster(SpawnPlacementRegisterEvent e, EntityType<?> type) {
        ground(e, (EntityType<Monster>) type, Monster::checkMonsterSpawnRules);
    }
}
