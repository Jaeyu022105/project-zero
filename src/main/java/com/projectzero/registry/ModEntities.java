package com.projectzero.registry;

import com.projectzero.ProjectZero;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.association.npc.StaffRole;
import com.projectzero.combat.enemy.SlingStoneEntity;
import com.projectzero.domain.JobCardEntity;
import com.projectzero.mobs.goblin.GoblinCutterEntity;
import com.projectzero.mobs.goblin.GoblinHexerEntity;
import com.projectzero.mobs.goblin.GoblinRules;
import com.projectzero.mobs.goblin.GoblinSlingerEntity;
import com.projectzero.mobs.goblin.GoblinTotemBearerEntity;
import com.projectzero.mobs.goblin.GoblinWarTotemEntity;
import com.projectzero.mobs.hobgoblin.HobgoblinCaptainEntity;
import com.projectzero.mobs.hobgoblin.HobgoblinRules;
import com.projectzero.mobs.hobgoblin.HobgoblinShieldbearerEntity;
import com.projectzero.mobs.hobgoblin.HobgoblinSpearmanEntity;
import com.projectzero.mobs.scavenger.RiftScavengerEntity;
import com.projectzero.mobs.scavenger.ScavengerRules;
import com.projectzero.mobs.sentinel.RiftboundSentinelEntity;
import com.projectzero.mobs.sentinel.SentinelRules;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    private ModEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ProjectZero.MOD_ID);

    /** Spell bolts (Mana Bolt, split shot, reflected bolts): MAGIC-COMBAT-PLAN §9d. */
    public static final RegistryObject<EntityType<com.projectzero.magic.SpellProjectileEntity>> SPELL_PROJECTILE =
            ENTITIES.register("spell_projectile",
                    () -> EntityType.Builder.<com.projectzero.magic.SpellProjectileEntity>of(
                                    com.projectzero.magic.SpellProjectileEntity::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build("spell_projectile"));

    /** A floating job card in the Library domain. Never saved, never summoned by hand. */
    public static final RegistryObject<EntityType<JobCardEntity>> JOB_CARD = ENTITIES.register("job_card",
            () -> EntityType.Builder.<JobCardEntity>of(JobCardEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.2F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSummon()
                    .build("job_card"));

    /** Invisible carriage seat entity for sitting in parked trains (§16f). No model, discards when empty. */
    public static final RegistryObject<EntityType<com.projectzero.transport.TrainSeatEntity>> TRAIN_SEAT =
            ENTITIES.register("train_seat",
                    () -> EntityType.Builder.<com.projectzero.transport.TrainSeatEntity>of(
                                    com.projectzero.transport.TrainSeatEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .noSummon()
                            .build("train_seat"));

    /** Rideable single-seat bicycle (§34h); works in every dimension. */
    public static final RegistryObject<EntityType<com.projectzero.city.BicycleEntity>> BICYCLE =
            ENTITIES.register("bicycle",
                    () -> EntityType.Builder.<com.projectzero.city.BicycleEntity>of(
                                    com.projectzero.city.BicycleEntity::new, MobCategory.MISC)
                            .sized(0.8F, 1.1F)
                            .clientTrackingRange(10)
                            .updateInterval(2)
                            .build("bicycle"));

    /** A small open boat that rides the swell (§36l). */
    public static final RegistryObject<EntityType<com.projectzero.sea.ship.ShipEntity>> FAERING =
            ENTITIES.register("faering",
                    () -> EntityType.Builder.<com.projectzero.sea.ship.ShipEntity>of((t, l) -> new com.projectzero.sea.ship.ShipEntity(t, l,
                                    com.projectzero.sea.ship.ShipKind.FAERING), MobCategory.MISC)
                            .sized(1.7F, 1.1F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .build("faering"));
    /** A dragon-headed longship for nine (§36l). */
    public static final RegistryObject<EntityType<com.projectzero.sea.ship.ShipEntity>> LONGSHIP =
            ENTITIES.register("longship",
                    () -> EntityType.Builder.<com.projectzero.sea.ship.ShipEntity>of((t, l) -> new com.projectzero.sea.ship.ShipEntity(t, l,
                                    com.projectzero.sea.ship.ShipKind.LONGSHIP), MobCategory.MISC)
                            .sized(4.2F, 2.4F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .build("longship"));

    /** Invisible seat a player rides while sitting on a chair (furniture); never saved. */
    public static final RegistryObject<EntityType<com.projectzero.furniture.SeatEntity>> FURNITURE_SEAT =
            ENTITIES.register("furniture_seat",
                    () -> EntityType.Builder.<com.projectzero.furniture.SeatEntity>of(
                                    com.projectzero.furniture.SeatEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .updateInterval(20)
                            .noSummon()
                            .noSave()
                            .build("furniture_seat"));

    /** A whole train pulling into or out of a station (§16f live trains); drawn from its consist, never saved. */
    public static final RegistryObject<EntityType<com.projectzero.transport.LineTrainEntity>> LINE_TRAIN =
            ENTITIES.register("line_train",
                    () -> EntityType.Builder.<com.projectzero.transport.LineTrainEntity>of(
                                    com.projectzero.transport.LineTrainEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(16)
                            .updateInterval(2)
                            .build("line_train"));
    /** A ferry between two harbours of the fourth continent (§36m); drawn from its consist, never saved. */
    public static final RegistryObject<EntityType<com.projectzero.transport.FerryEntity>> FERRY =
            ENTITIES.register("ferry",
                    () -> EntityType.Builder.<com.projectzero.transport.FerryEntity>of(
                                    com.projectzero.transport.FerryEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("ferry"));
    /** An airship between two cities of the third continent (§36f); drawn from its consist, never saved. */
    public static final RegistryObject<EntityType<com.projectzero.transport.AirshipEntity>> AIRSHIP =
            ENTITIES.register("airship",
                    () -> EntityType.Builder.<com.projectzero.transport.AirshipEntity>of(
                                    com.projectzero.transport.AirshipEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("airship"));
    /** A cable car between a town and a peak (§36f); like the airship. */
    public static final RegistryObject<EntityType<com.projectzero.transport.CableCarEntity>> CABLE_CAR =
            ENTITIES.register("cable_car",
                    () -> EntityType.Builder.<com.projectzero.transport.CableCarEntity>of(
                                    com.projectzero.transport.CableCarEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(14)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build("cable_car"));
    public static final RegistryObject<EntityType<com.projectzero.transport.TrainEntity>> TRAIN =
            ENTITIES.register("train",
                    () -> EntityType.Builder.<com.projectzero.transport.TrainEntity>of(
                                    com.projectzero.transport.TrainEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(16)
                            .updateInterval(20)
                            .noSummon()
                            .build("train"));

    public static final RegistryObject<EntityType<AssociationStaffEntity>> ASSOCIATION_RECEPTIONIST =
            registerStaff("association_receptionist", StaffRole.RECEPTIONIST);
    public static final RegistryObject<EntityType<AssociationStaffEntity>> ASSOCIATION_QUEST_CLERK =
            registerStaff("association_quest_clerk", StaffRole.QUEST_CLERK);
    public static final RegistryObject<EntityType<AssociationStaffEntity>> ASSOCIATION_APPRAISER =
            registerStaff("association_appraiser", StaffRole.APPRAISER);
    public static final RegistryObject<EntityType<AssociationStaffEntity>> ASSOCIATION_LOUNGE_HUNTER =
            registerStaff("association_lounge_hunter", StaffRole.LOUNGE_HUNTER);

    public static final RegistryObject<EntityType<RiftboundSentinelEntity>> RIFTBOUND_SENTINEL =
            ENTITIES.register("riftbound_sentinel",
                    () -> EntityType.Builder.<RiftboundSentinelEntity>of(RiftboundSentinelEntity::new, MobCategory.MONSTER)
                            .sized(SentinelRules.HITBOX_WIDTH, SentinelRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("riftbound_sentinel"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.ruinhorn.RuinhornEntity>> RUINHORN =
            ENTITIES.register("ruinhorn",
                    () -> EntityType.Builder.<com.projectzero.mobs.ruinhorn.RuinhornEntity>of(
                                    com.projectzero.mobs.ruinhorn.RuinhornEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.ruinhorn.RuinhornRules.HITBOX_WIDTH, com.projectzero.mobs.ruinhorn.RuinhornRules.HITBOX_HEIGHT)
                            .clientTrackingRange(12)
                            .build("ruinhorn"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.varghast.VarghastEntity>> VARGHAST =
            ENTITIES.register("varghast",
                    () -> EntityType.Builder.<com.projectzero.mobs.varghast.VarghastEntity>of(
                                    com.projectzero.mobs.varghast.VarghastEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.varghast.VarghastRules.HITBOX_WIDTH, com.projectzero.mobs.varghast.VarghastRules.HITBOX_HEIGHT)
                            .clientTrackingRange(16)
                            .fireImmune()
                            .build("varghast"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.trimaw.TrimawEntity>> TRIMAW =
            ENTITIES.register("trimaw",
                    () -> EntityType.Builder.<com.projectzero.mobs.trimaw.TrimawEntity>of(
                                    com.projectzero.mobs.trimaw.TrimawEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.trimaw.TrimawRules.HITBOX_WIDTH, com.projectzero.mobs.trimaw.TrimawRules.HITBOX_HEIGHT)
                            .clientTrackingRange(12)
                            .fireImmune()
                            .build("trimaw"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.nithrak.NithrakEntity>> NITHRAK =
            ENTITIES.register("nithrak",
                    () -> EntityType.Builder.<com.projectzero.mobs.nithrak.NithrakEntity>of(
                                    com.projectzero.mobs.nithrak.NithrakEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.nithrak.NithrakRules.HEAD_SIZE, com.projectzero.mobs.nithrak.NithrakRules.HEAD_HEIGHT)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .fireImmune()
                            .build("nithrak"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.glasswing.GlasswingEntity>> GLASSWING =
            ENTITIES.register("glasswing",
                    () -> EntityType.Builder.<com.projectzero.mobs.glasswing.GlasswingEntity>of(
                                    com.projectzero.mobs.glasswing.GlasswingEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.glasswing.GlasswingRules.HITBOX_WIDTH, com.projectzero.mobs.glasswing.GlasswingRules.HITBOX_HEIGHT)
                            .clientTrackingRange(14)
                            .updateInterval(1)
                            .build("glasswing"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.rainmane.RainmaneEntity>> RAINMANE =
            ENTITIES.register("rainmane",
                    () -> EntityType.Builder.<com.projectzero.mobs.rainmane.RainmaneEntity>of(
                                    com.projectzero.mobs.rainmane.RainmaneEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.rainmane.RainmaneRules.HEAD_SIZE, com.projectzero.mobs.rainmane.RainmaneRules.HEAD_HEIGHT)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .fireImmune()
                            .build("rainmane"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.jormungand.JormungandEntity>> JORMUNGAND =
            ENTITIES.register("jormungand",
                    () -> EntityType.Builder.<com.projectzero.mobs.jormungand.JormungandEntity>of(
                                    com.projectzero.mobs.jormungand.JormungandEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.jormungand.JormungandRules.HEAD_SIZE, com.projectzero.mobs.jormungand.JormungandRules.HEAD_HEIGHT)
                            .clientTrackingRange(20)
                            .updateInterval(1)
                            .fireImmune()
                            .build("jormungand"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.charybdis.CharybdisEntity>> CHARYBDIS =
            ENTITIES.register("charybdis",
                    () -> EntityType.Builder.<com.projectzero.mobs.charybdis.CharybdisEntity>of(
                                    com.projectzero.mobs.charybdis.CharybdisEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.charybdis.CharybdisRules.BODY_WIDTH, com.projectzero.mobs.charybdis.CharybdisRules.BODY_HEIGHT)
                            .clientTrackingRange(20)
                            .updateInterval(1)
                            .fireImmune()
                            .build("charybdis"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.charybdis.MaelstromStoneEntity>> MAELSTROM_STONE =
            ENTITIES.register("maelstrom_stone",
                    () -> EntityType.Builder.<com.projectzero.mobs.charybdis.MaelstromStoneEntity>of(
                                    com.projectzero.mobs.charybdis.MaelstromStoneEntity::new, MobCategory.MISC)
                            .sized(2.6F, 2.6F)
                            .clientTrackingRange(16)
                            .updateInterval(10)
                            .noSave()
                            .build("maelstrom_stone"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.siren.SirenEntity>> SIREN =
            ENTITIES.register("siren",
                    () -> EntityType.Builder.<com.projectzero.mobs.siren.SirenEntity>of(
                                    com.projectzero.mobs.siren.SirenEntity::new, MobCategory.MONSTER)
                            .sized(1.1F, 2.7F)
                            .eyeHeight(2.3F)
                            .clientTrackingRange(12)
                            .updateInterval(2)
                            .build("siren"));

    public static final RegistryObject<EntityType<com.projectzero.training.TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITIES.register("training_dummy",
                    () -> EntityType.Builder.<com.projectzero.training.TrainingDummyEntity>of(
                                    com.projectzero.training.TrainingDummyEntity::new, MobCategory.MISC)
                            .sized(0.8F, 2.0F)
                            .clientTrackingRange(8)
                            .build("training_dummy"));

    public static final RegistryObject<EntityType<com.projectzero.training.YardMasterEntity>> YARD_MASTER =
            ENTITIES.register("yard_master",
                    () -> EntityType.Builder.<com.projectzero.training.YardMasterEntity>of(
                                    com.projectzero.training.YardMasterEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(10)
                            .build("yard_master"));

    public static final RegistryObject<EntityType<RiftScavengerEntity>> RIFT_SCAVENGER =
            ENTITIES.register("rift_scavenger",
                    () -> EntityType.Builder.<RiftScavengerEntity>of(RiftScavengerEntity::new, MobCategory.MONSTER)
                            .sized(ScavengerRules.HITBOX_WIDTH, ScavengerRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("rift_scavenger"));

    public static final RegistryObject<EntityType<SlingStoneEntity>> SLING_STONE =
            ENTITIES.register("sling_stone",
                    () -> EntityType.Builder.<SlingStoneEntity>of(SlingStoneEntity::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(6)
                            .updateInterval(10)
                            .build("sling_stone"));

    public static final RegistryObject<EntityType<GoblinCutterEntity>> GOBLIN_CUTTER =
            ENTITIES.register("goblin_cutter",
                    () -> EntityType.Builder.<GoblinCutterEntity>of(GoblinCutterEntity::new, MobCategory.MONSTER)
                            .sized(GoblinRules.HITBOX_WIDTH, GoblinRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("goblin_cutter"));

    public static final RegistryObject<EntityType<GoblinSlingerEntity>> GOBLIN_SLINGER =
            ENTITIES.register("goblin_slinger",
                    () -> EntityType.Builder.<GoblinSlingerEntity>of(GoblinSlingerEntity::new, MobCategory.MONSTER)
                            .sized(GoblinRules.HITBOX_WIDTH, GoblinRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("goblin_slinger"));

    public static final RegistryObject<EntityType<GoblinHexerEntity>> GOBLIN_HEXER =
            ENTITIES.register("goblin_hexer",
                    () -> EntityType.Builder.<GoblinHexerEntity>of(GoblinHexerEntity::new, MobCategory.MONSTER)
                            .sized(GoblinRules.HITBOX_WIDTH, GoblinRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("goblin_hexer"));

    public static final RegistryObject<EntityType<GoblinTotemBearerEntity>> GOBLIN_TOTEM_BEARER =
            ENTITIES.register("goblin_totem_bearer",
                    () -> EntityType.Builder.<GoblinTotemBearerEntity>of(GoblinTotemBearerEntity::new, MobCategory.MONSTER)
                            .sized(GoblinRules.HITBOX_WIDTH, GoblinRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("goblin_totem_bearer"));

    public static final RegistryObject<EntityType<GoblinWarTotemEntity>> GOBLIN_WAR_TOTEM =
            ENTITIES.register("goblin_war_totem",
                    () -> EntityType.Builder.<GoblinWarTotemEntity>of(GoblinWarTotemEntity::new, MobCategory.MISC)
                            .sized(0.5F, 1.3F)
                            .clientTrackingRange(8)
                            .build("goblin_war_totem"));

    public static final RegistryObject<EntityType<HobgoblinShieldbearerEntity>> HOBGOBLIN_SHIELDBEARER =
            ENTITIES.register("hobgoblin_shieldbearer",
                    () -> EntityType.Builder.<HobgoblinShieldbearerEntity>of(HobgoblinShieldbearerEntity::new, MobCategory.MONSTER)
                            .sized(HobgoblinRules.HITBOX_WIDTH, HobgoblinRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("hobgoblin_shieldbearer"));

    public static final RegistryObject<EntityType<HobgoblinSpearmanEntity>> HOBGOBLIN_SPEARMAN =
            ENTITIES.register("hobgoblin_spearman",
                    () -> EntityType.Builder.<HobgoblinSpearmanEntity>of(HobgoblinSpearmanEntity::new, MobCategory.MONSTER)
                            .sized(HobgoblinRules.HITBOX_WIDTH, HobgoblinRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("hobgoblin_spearman"));

    public static final RegistryObject<EntityType<HobgoblinCaptainEntity>> HOBGOBLIN_CAPTAIN =
            ENTITIES.register("hobgoblin_captain",
                    () -> EntityType.Builder.<HobgoblinCaptainEntity>of(HobgoblinCaptainEntity::new, MobCategory.MONSTER)
                            .sized(HobgoblinRules.HITBOX_WIDTH, HobgoblinRules.HITBOX_HEIGHT)
                            .clientTrackingRange(10)
                            .build("hobgoblin_captain"));

    public static final RegistryObject<EntityType<com.projectzero.magic.tower.SpireMageEntity>> SPIRE_MAGE =
            ENTITIES.register("spire_mage",
                    () -> EntityType.Builder.<com.projectzero.magic.tower.SpireMageEntity>of(
                                    com.projectzero.magic.tower.SpireMageEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(10)
                            .build("spire_mage"));

    public static final RegistryObject<EntityType<com.projectzero.sect.SectMemberEntity>> SECT_MEMBER =
            ENTITIES.register("sect_member",
                    () -> EntityType.Builder.<com.projectzero.sect.SectMemberEntity>of(
                                    com.projectzero.sect.SectMemberEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(10)
                            .build("sect_member"));

    public static final RegistryObject<EntityType<com.projectzero.sect.MistWraithEntity>> MIST_WRAITH =
            ENTITIES.register("mist_wraith",
                    () -> EntityType.Builder.<com.projectzero.sect.MistWraithEntity>of(
                                    com.projectzero.sect.MistWraithEntity::new, MobCategory.MONSTER)
                            .sized(0.65F, 1.85F)
                            .clientTrackingRange(10)
                            .build("mist_wraith"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.ape.MistMacaqueEntity>> MIST_MACAQUE =
            ENTITIES.register("mist_macaque",
                    () -> EntityType.Builder.<com.projectzero.mobs.ape.MistMacaqueEntity>of(
                                    com.projectzero.mobs.ape.MistMacaqueEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.ape.ApeRules.MACAQUE_WIDTH, com.projectzero.mobs.ape.ApeRules.MACAQUE_HEIGHT)
                            .clientTrackingRange(10)
                            .build("mist_macaque"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.ape.HouzhanEntity>> HOUZHAN =
            ENTITIES.register("houzhan",
                    () -> EntityType.Builder.<com.projectzero.mobs.ape.HouzhanEntity>of(
                                    com.projectzero.mobs.ape.HouzhanEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.ape.ApeRules.HOUZHAN_WIDTH, com.projectzero.mobs.ape.ApeRules.HOUZHAN_HEIGHT)
                            .clientTrackingRange(12)
                            .build("houzhan"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.ape.MistDoubleEntity>> MIST_DOUBLE =
            ENTITIES.register("mist_double",
                    () -> EntityType.Builder.<com.projectzero.mobs.ape.MistDoubleEntity>of(
                                    com.projectzero.mobs.ape.MistDoubleEntity::new, MobCategory.MISC)
                            .sized(0.8F, 2.0F)
                            .clientTrackingRange(10)
                            .build("mist_double"));

    // ---- Slimes with Cores (§22f) ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.slime.ManaSlimeEntity>> MANA_SLIME =
            ENTITIES.register("mana_slime",
                    () -> EntityType.Builder.<com.projectzero.mobs.slime.ManaSlimeEntity>of(
                                    com.projectzero.mobs.slime.ManaSlimeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.slime.SlimeRules.sizeForTier(2), com.projectzero.mobs.slime.SlimeRules.sizeForTier(2))
                            .clientTrackingRange(10)
                            .build("mana_slime"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.slime.BrineSlimeEntity>> BRINE_SLIME =
            ENTITIES.register("brine_slime",
                    () -> EntityType.Builder.<com.projectzero.mobs.slime.BrineSlimeEntity>of(
                                    com.projectzero.mobs.slime.BrineSlimeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.slime.SlimeRules.sizeForTier(2), com.projectzero.mobs.slime.SlimeRules.sizeForTier(2))
                            .clientTrackingRange(10)
                            .build("brine_slime"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.slime.SulfurSlimeEntity>> SULFUR_SLIME =
            ENTITIES.register("sulfur_slime",
                    () -> EntityType.Builder.<com.projectzero.mobs.slime.SulfurSlimeEntity>of(
                                    com.projectzero.mobs.slime.SulfurSlimeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.slime.SlimeRules.sizeForTier(2), com.projectzero.mobs.slime.SlimeRules.sizeForTier(2))
                            .clientTrackingRange(10)
                            .build("sulfur_slime"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.slime.BogSlimeEntity>> BOG_SLIME =
            ENTITIES.register("bog_slime",
                    () -> EntityType.Builder.<com.projectzero.mobs.slime.BogSlimeEntity>of(
                                    com.projectzero.mobs.slime.BogSlimeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.slime.SlimeRules.sizeForTier(2), com.projectzero.mobs.slime.SlimeRules.sizeForTier(2))
                            .clientTrackingRange(10)
                            .build("bog_slime"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.slime.RimeSlimeEntity>> RIME_SLIME =
            ENTITIES.register("rime_slime",
                    () -> EntityType.Builder.<com.projectzero.mobs.slime.RimeSlimeEntity>of(
                                    com.projectzero.mobs.slime.RimeSlimeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.slime.SlimeRules.sizeForTier(2), com.projectzero.mobs.slime.SlimeRules.sizeForTier(2))
                            .clientTrackingRange(10)
                            .build("rime_slime"));

    // ---- Phase 2 round 1 gate beasts (roster round 1, §22f) ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.beast.CrystalGnawerEntity>> CRYSTAL_GNAWER =
            ENTITIES.register("crystal_gnawer",
                    () -> EntityType.Builder.<com.projectzero.mobs.beast.CrystalGnawerEntity>of(
                                    com.projectzero.mobs.beast.CrystalGnawerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.beast.BeastRules.GNAWER_WIDTH, com.projectzero.mobs.beast.BeastRules.GNAWER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("crystal_gnawer"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.beast.LanternCrawlerEntity>> LANTERN_CRAWLER =
            ENTITIES.register("lantern_crawler",
                    () -> EntityType.Builder.<com.projectzero.mobs.beast.LanternCrawlerEntity>of(
                                    com.projectzero.mobs.beast.LanternCrawlerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.beast.BeastRules.CRAWLER_WIDTH, com.projectzero.mobs.beast.BeastRules.CRAWLER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("lantern_crawler"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.beast.SilkfangBroodEntity>> SILKFANG_BROOD =
            ENTITIES.register("silkfang_brood",
                    () -> EntityType.Builder.<com.projectzero.mobs.beast.SilkfangBroodEntity>of(
                                    com.projectzero.mobs.beast.SilkfangBroodEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.beast.BeastRules.BROOD_WIDTH, com.projectzero.mobs.beast.BeastRules.BROOD_HEIGHT)
                            .clientTrackingRange(10)
                            .build("silkfang_brood"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.beast.LoomMatronEntity>> LOOM_MATRON =
            ENTITIES.register("loom_matron",
                    () -> EntityType.Builder.<com.projectzero.mobs.beast.LoomMatronEntity>of(
                                    com.projectzero.mobs.beast.LoomMatronEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.beast.BeastRules.MATRON_WIDTH, com.projectzero.mobs.beast.BeastRules.MATRON_HEIGHT)
                            .clientTrackingRange(10)
                            .build("loom_matron"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.beast.TuskedRampagerEntity>> TUSKED_RAMPAGER =
            ENTITIES.register("tusked_rampager",
                    () -> EntityType.Builder.<com.projectzero.mobs.beast.TuskedRampagerEntity>of(
                                    com.projectzero.mobs.beast.TuskedRampagerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.beast.BeastRules.RAMPAGER_WIDTH, com.projectzero.mobs.beast.BeastRules.RAMPAGER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("tusked_rampager"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.beast.GravemothEntity>> GRAVEMOTH =
            ENTITIES.register("gravemoth",
                    () -> EntityType.Builder.<com.projectzero.mobs.beast.GravemothEntity>of(
                                    com.projectzero.mobs.beast.GravemothEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.beast.BeastRules.MOTH_WIDTH, com.projectzero.mobs.beast.BeastRules.MOTH_HEIGHT)
                            .clientTrackingRange(10)
                            .build("gravemoth"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.beast.WebSnareEntity>> WEB_SNARE =
            ENTITIES.register("web_snare",
                    () -> EntityType.Builder.<com.projectzero.mobs.beast.WebSnareEntity>of(
                                    com.projectzero.mobs.beast.WebSnareEntity::new, MobCategory.MISC)
                            .sized(0.4F, 0.4F)
                            .clientTrackingRange(8)
                            .updateInterval(4)
                            .build("web_snare"));

    // ---- Phase 2 round 2 (roster round 2, §22f): Scalekin, Vowless Knights, Rime Husk, Salt-walker ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.scalekin.ScalekinWarriorEntity>> SCALEKIN_WARRIOR =
            ENTITIES.register("scalekin_warrior",
                    () -> EntityType.Builder.<com.projectzero.mobs.scalekin.ScalekinWarriorEntity>of(
                                    com.projectzero.mobs.scalekin.ScalekinWarriorEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.scalekin.ScalekinRules.WARRIOR_WIDTH, com.projectzero.mobs.scalekin.ScalekinRules.WARRIOR_HEIGHT)
                            .clientTrackingRange(10)
                            .build("scalekin_warrior"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.scalekin.ScalekinSpitterEntity>> SCALEKIN_SPITTER =
            ENTITIES.register("scalekin_spitter",
                    () -> EntityType.Builder.<com.projectzero.mobs.scalekin.ScalekinSpitterEntity>of(
                                    com.projectzero.mobs.scalekin.ScalekinSpitterEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.scalekin.ScalekinRules.SPITTER_WIDTH, com.projectzero.mobs.scalekin.ScalekinRules.SPITTER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("scalekin_spitter"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.scalekin.ScalekinBroodPriestEntity>> SCALEKIN_BROOD_PRIEST =
            ENTITIES.register("scalekin_brood_priest",
                    () -> EntityType.Builder.<com.projectzero.mobs.scalekin.ScalekinBroodPriestEntity>of(
                                    com.projectzero.mobs.scalekin.ScalekinBroodPriestEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.scalekin.ScalekinRules.PRIEST_WIDTH, com.projectzero.mobs.scalekin.ScalekinRules.PRIEST_HEIGHT)
                            .clientTrackingRange(10)
                            .build("scalekin_brood_priest"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.vowless.VowlessSwornEntity>> VOWLESS_SWORN =
            ENTITIES.register("vowless_sworn",
                    () -> EntityType.Builder.<com.projectzero.mobs.vowless.VowlessSwornEntity>of(
                                    com.projectzero.mobs.vowless.VowlessSwornEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.vowless.VowlessRules.KNIGHT_WIDTH, com.projectzero.mobs.vowless.VowlessRules.KNIGHT_HEIGHT)
                            .clientTrackingRange(10)
                            .build("vowless_sworn"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.vowless.VowlessLancerEntity>> VOWLESS_LANCER =
            ENTITIES.register("vowless_lancer",
                    () -> EntityType.Builder.<com.projectzero.mobs.vowless.VowlessLancerEntity>of(
                                    com.projectzero.mobs.vowless.VowlessLancerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.vowless.VowlessRules.KNIGHT_WIDTH, com.projectzero.mobs.vowless.VowlessRules.KNIGHT_HEIGHT)
                            .clientTrackingRange(10)
                            .build("vowless_lancer"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.vowless.VowlessBanneretEntity>> VOWLESS_BANNERET =
            ENTITIES.register("vowless_banneret",
                    () -> EntityType.Builder.<com.projectzero.mobs.vowless.VowlessBanneretEntity>of(
                                    com.projectzero.mobs.vowless.VowlessBanneretEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.vowless.VowlessRules.KNIGHT_WIDTH, com.projectzero.mobs.vowless.VowlessRules.KNIGHT_HEIGHT)
                            .clientTrackingRange(10)
                            .build("vowless_banneret"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.undead.RimeHuskEntity>> RIME_HUSK =
            ENTITIES.register("rime_husk",
                    () -> EntityType.Builder.<com.projectzero.mobs.undead.RimeHuskEntity>of(
                                    com.projectzero.mobs.undead.RimeHuskEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.undead.UndeadRules.HUSK_WIDTH, com.projectzero.mobs.undead.UndeadRules.HUSK_HEIGHT)
                            .clientTrackingRange(10)
                            .build("rime_husk"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.undead.SaltWalkerEntity>> SALT_WALKER =
            ENTITIES.register("salt_walker",
                    () -> EntityType.Builder.<com.projectzero.mobs.undead.SaltWalkerEntity>of(
                                    com.projectzero.mobs.undead.SaltWalkerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.undead.UndeadRules.SALT_WIDTH, com.projectzero.mobs.undead.UndeadRules.SALT_HEIGHT)
                            .clientTrackingRange(10)
                            .build("salt_walker"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.scalekin.BrineSpitEntity>> BRINE_SPIT =
            ENTITIES.register("brine_spit",
                    () -> EntityType.Builder.<com.projectzero.mobs.scalekin.BrineSpitEntity>of(
                                    com.projectzero.mobs.scalekin.BrineSpitEntity::new, MobCategory.MISC)
                            .sized(0.35F, 0.35F)
                            .clientTrackingRange(8)
                            .updateInterval(4)
                            .build("brine_spit"));

    // ---- Mutated Plants & The Spore Mother (§22f & §22d) ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.plant.SnapjawEntity>> SNAPJAW =
            ENTITIES.register("snapjaw",
                    () -> EntityType.Builder.<com.projectzero.mobs.plant.SnapjawEntity>of(
                                    com.projectzero.mobs.plant.SnapjawEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.plant.PlantRules.SNAPJAW_WIDTH, com.projectzero.mobs.plant.PlantRules.SNAPJAW_HEIGHT)
                            .clientTrackingRange(10)
                            .build("snapjaw"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.plant.SpitbloomEntity>> SPITBLOOM =
            ENTITIES.register("spitbloom",
                    () -> EntityType.Builder.<com.projectzero.mobs.plant.SpitbloomEntity>of(
                                    com.projectzero.mobs.plant.SpitbloomEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.plant.PlantRules.SPITBLOOM_WIDTH, com.projectzero.mobs.plant.PlantRules.SPITBLOOM_HEIGHT)
                            .clientTrackingRange(10)
                            .build("spitbloom"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.plant.ThornwalkerEntity>> THORNWALKER =
            ENTITIES.register("thornwalker",
                    () -> EntityType.Builder.<com.projectzero.mobs.plant.ThornwalkerEntity>of(
                                    com.projectzero.mobs.plant.ThornwalkerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.plant.PlantRules.THORNWALKER_WIDTH, com.projectzero.mobs.plant.PlantRules.THORNWALKER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("thornwalker"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.plant.RiftVineEntity>> RIFT_VINE =
            ENTITIES.register("rift_vine",
                    () -> EntityType.Builder.<com.projectzero.mobs.plant.RiftVineEntity>of(
                                    com.projectzero.mobs.plant.RiftVineEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.plant.PlantRules.RIFT_VINE_WIDTH, com.projectzero.mobs.plant.PlantRules.RIFT_VINE_HEIGHT)
                            .clientTrackingRange(10)
                            .build("rift_vine"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.plant.SporeMotherEntity>> SPORE_MOTHER =
            ENTITIES.register("spore_mother",
                    () -> EntityType.Builder.<com.projectzero.mobs.plant.SporeMotherEntity>of(
                                    com.projectzero.mobs.plant.SporeMotherEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.plant.PlantRules.SPORE_MOTHER_WIDTH, com.projectzero.mobs.plant.PlantRules.SPORE_MOTHER_HEIGHT)
                            .clientTrackingRange(12)
                            .build("spore_mother"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.plant.PoisonSeedEntity>> POISON_SEED =
            ENTITIES.register("poison_seed",
                    () -> EntityType.Builder.<com.projectzero.mobs.plant.PoisonSeedEntity>of(
                                    com.projectzero.mobs.plant.PoisonSeedEntity::new, MobCategory.MISC)
                            .sized(0.28F, 0.28F)
                            .clientTrackingRange(8)
                            .updateInterval(4)
                            .build("poison_seed"));

    // ---- Orcs, Wargs & The Orc Warboss (§22f & §22d) ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.orc.OrcBruteEntity>> ORC_BRUTE =
            ENTITIES.register("orc_brute",
                    () -> EntityType.Builder.<com.projectzero.mobs.orc.OrcBruteEntity>of(
                                    com.projectzero.mobs.orc.OrcBruteEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.orc.OrcRules.BRUTE_WIDTH, com.projectzero.mobs.orc.OrcRules.BRUTE_HEIGHT)
                            .clientTrackingRange(10)
                            .build("orc_brute"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.orc.OrcRavagerEntity>> ORC_RAVAGER =
            ENTITIES.register("orc_ravager",
                    () -> EntityType.Builder.<com.projectzero.mobs.orc.OrcRavagerEntity>of(
                                    com.projectzero.mobs.orc.OrcRavagerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.orc.OrcRules.RAVAGER_WIDTH, com.projectzero.mobs.orc.OrcRules.RAVAGER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("orc_ravager"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.orc.OrcBonecallerEntity>> ORC_BONECALLER =
            ENTITIES.register("orc_bonecaller",
                    () -> EntityType.Builder.<com.projectzero.mobs.orc.OrcBonecallerEntity>of(
                                    com.projectzero.mobs.orc.OrcBonecallerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.orc.OrcRules.BONECALLER_WIDTH, com.projectzero.mobs.orc.OrcRules.BONECALLER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("orc_bonecaller"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.orc.WargEntity>> WARG =
            ENTITIES.register("warg",
                    () -> EntityType.Builder.<com.projectzero.mobs.orc.WargEntity>of(
                                    com.projectzero.mobs.orc.WargEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.orc.OrcRules.WARG_WIDTH, com.projectzero.mobs.orc.OrcRules.WARG_HEIGHT)
                            .clientTrackingRange(10)
                            .build("warg"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.orc.WargRiderEntity>> WARG_RIDER =
            ENTITIES.register("warg_rider",
                    () -> EntityType.Builder.<com.projectzero.mobs.orc.WargRiderEntity>of(
                                    com.projectzero.mobs.orc.WargRiderEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.orc.OrcRules.RIDER_WIDTH, com.projectzero.mobs.orc.OrcRules.RIDER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("warg_rider"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.orc.OrcWarbossEntity>> ORC_WARBOSS =
            ENTITIES.register("orc_warboss",
                    () -> EntityType.Builder.<com.projectzero.mobs.orc.OrcWarbossEntity>of(
                                    com.projectzero.mobs.orc.OrcWarbossEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.orc.OrcRules.WARBOSS_WIDTH, com.projectzero.mobs.orc.OrcRules.WARBOSS_HEIGHT)
                            .clientTrackingRange(12)
                            .build("orc_warboss"));

    // ---- Rootwalkers & Old Mossback (§22f & §22d) ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.rootwalker.RootwalkerEntity>> ROOTWALKER =
            ENTITIES.register("rootwalker",
                    () -> EntityType.Builder.<com.projectzero.mobs.rootwalker.RootwalkerEntity>of(
                                    com.projectzero.mobs.rootwalker.RootwalkerEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.rootwalker.RootwalkerRules.ROOTWALKER_WIDTH, com.projectzero.mobs.rootwalker.RootwalkerRules.ROOTWALKER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("rootwalker"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.rootwalker.OldMossbackEntity>> OLD_MOSSBACK =
            ENTITIES.register("old_mossback",
                    () -> EntityType.Builder.<com.projectzero.mobs.rootwalker.OldMossbackEntity>of(
                                    com.projectzero.mobs.rootwalker.OldMossbackEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.rootwalker.RootwalkerRules.MOSSBACK_WIDTH, com.projectzero.mobs.rootwalker.RootwalkerRules.MOSSBACK_HEIGHT)
                            .clientTrackingRange(12)
                            .build("old_mossback"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.rootwalker.RootBoulderEntity>> ROOT_BOULDER =
            ENTITIES.register("root_boulder",
                    () -> EntityType.Builder.<com.projectzero.mobs.rootwalker.RootBoulderEntity>of(
                                    com.projectzero.mobs.rootwalker.RootBoulderEntity::new, MobCategory.MISC)
                            .sized(0.55F, 0.55F)
                            .clientTrackingRange(10)
                            .updateInterval(4)
                            .build("root_boulder"));

    // ---- Duskborn & Young Wyvern (§22f) ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.duskborn.DuskBladeEntity>> DUSK_BLADE =
            ENTITIES.register("dusk_blade",
                    () -> EntityType.Builder.<com.projectzero.mobs.duskborn.DuskBladeEntity>of(
                                    com.projectzero.mobs.duskborn.DuskBladeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.duskborn.DuskbornRules.BLADE_WIDTH, com.projectzero.mobs.duskborn.DuskbornRules.BLADE_HEIGHT)
                            .clientTrackingRange(10)
                            .build("dusk_blade"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.duskborn.DuskSpellbladeEntity>> DUSKBORN_SPELLBLADE =
            ENTITIES.register("duskborn_spellblade",
                    () -> EntityType.Builder.<com.projectzero.mobs.duskborn.DuskSpellbladeEntity>of(
                                    com.projectzero.mobs.duskborn.DuskSpellbladeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.duskborn.DuskbornRules.BLADE_WIDTH, com.projectzero.mobs.duskborn.DuskbornRules.BLADE_HEIGHT)
                            .clientTrackingRange(10)
                            .build("duskborn_spellblade"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.magus.RiftMagusEntity>> RIFT_MAGUS =
            ENTITIES.register("rift_magus",
                    () -> EntityType.Builder.<com.projectzero.mobs.magus.RiftMagusEntity>of(
                                    com.projectzero.mobs.magus.RiftMagusEntity::new, MobCategory.MONSTER)
                            .sized(0.7F, 1.95F)
                            .clientTrackingRange(12)
                            .build("rift_magus"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.duskborn.DuskArcherEntity>> DUSK_ARCHER =
            ENTITIES.register("dusk_archer",
                    () -> EntityType.Builder.<com.projectzero.mobs.duskborn.DuskArcherEntity>of(
                                    com.projectzero.mobs.duskborn.DuskArcherEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.duskborn.DuskbornRules.ARCHER_WIDTH, com.projectzero.mobs.duskborn.DuskbornRules.ARCHER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("dusk_archer"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.duskborn.HexweaverEntity>> HEXWEAVER =
            ENTITIES.register("hexweaver",
                    () -> EntityType.Builder.<com.projectzero.mobs.duskborn.HexweaverEntity>of(
                                    com.projectzero.mobs.duskborn.HexweaverEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.duskborn.DuskbornRules.HEXWEAVER_WIDTH, com.projectzero.mobs.duskborn.DuskbornRules.HEXWEAVER_HEIGHT)
                            .clientTrackingRange(10)
                            .build("hexweaver"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.duskborn.DuskWardenEntity>> DUSK_WARDEN =
            ENTITIES.register("dusk_warden",
                    () -> EntityType.Builder.<com.projectzero.mobs.duskborn.DuskWardenEntity>of(
                                    com.projectzero.mobs.duskborn.DuskWardenEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.duskborn.DuskbornRules.WARDEN_WIDTH, com.projectzero.mobs.duskborn.DuskbornRules.WARDEN_HEIGHT)
                            .clientTrackingRange(10)
                            .build("dusk_warden"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.duskborn.DuskBoltEntity>> DUSK_BOLT =
            ENTITIES.register("dusk_bolt",
                    () -> EntityType.Builder.<com.projectzero.mobs.duskborn.DuskBoltEntity>of(
                                    com.projectzero.mobs.duskborn.DuskBoltEntity::new, MobCategory.MISC)
                            .sized(0.30F, 0.30F)
                            .clientTrackingRange(8)
                            .updateInterval(4)
                            .build("dusk_bolt"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.wyvern.YoungWyvernEntity>> YOUNG_WYVERN =
            ENTITIES.register("young_wyvern",
                    () -> EntityType.Builder.<com.projectzero.mobs.wyvern.YoungWyvernEntity>of(
                                    com.projectzero.mobs.wyvern.YoungWyvernEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.wyvern.WyvernRules.WYVERN_WIDTH, com.projectzero.mobs.wyvern.WyvernRules.WYVERN_HEIGHT)
                            .clientTrackingRange(12)
                            .build("young_wyvern"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.wyvern.WyvernBoltEntity>> WYVERN_BOLT =
            ENTITIES.register("wyvern_bolt",
                    () -> EntityType.Builder.<com.projectzero.mobs.wyvern.WyvernBoltEntity>of(
                                    com.projectzero.mobs.wyvern.WyvernBoltEntity::new, MobCategory.MISC)
                            .sized(0.45F, 0.45F)
                            .clientTrackingRange(10)
                            .updateInterval(4)
                            .build("wyvern_bolt"));

    // ---- Wild Wyverns, Drakes & Sky Serpents (§26d) ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.GloomhollowWyvernEntity>> GLOOMHOLLOW_WYVERN =
            ENTITIES.register("gloomhollow_wyvern",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.GloomhollowWyvernEntity>of(
                                    com.projectzero.mobs.drake.GloomhollowWyvernEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.GLOOMHOLLOW_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.GLOOMHOLLOW_HEIGHT)
                            .clientTrackingRange(12)
                            .build("gloomhollow_wyvern"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.ReedmireWyvernEntity>> REEDMIRE_WYVERN =
            ENTITIES.register("reedmire_wyvern",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.ReedmireWyvernEntity>of(
                                    com.projectzero.mobs.drake.ReedmireWyvernEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.REEDMIRE_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.REEDMIRE_HEIGHT)
                            .clientTrackingRange(12)
                            .build("reedmire_wyvern"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.RimecrestWyvernEntity>> RIMECREST_WYVERN =
            ENTITIES.register("rimecrest_wyvern",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.RimecrestWyvernEntity>of(
                                    com.projectzero.mobs.drake.RimecrestWyvernEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.RIMECREST_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.RIMECREST_HEIGHT)
                            .clientTrackingRange(14)
                            .build("rimecrest_wyvern"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.HailwingDrakeEntity>> HAILWING_DRAKE =
            ENTITIES.register("hailwing_drake",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.HailwingDrakeEntity>of(
                                    com.projectzero.mobs.drake.HailwingDrakeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.HAILWING_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.HAILWING_HEIGHT)
                            .clientTrackingRange(14)
                            .build("hailwing_drake"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.CragbackDrakeEntity>> CRAGBACK_DRAKE =
            ENTITIES.register("cragback_drake",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.CragbackDrakeEntity>of(
                                    com.projectzero.mobs.drake.CragbackDrakeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.CRAGBACK_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.CRAGBACK_HEIGHT)
                            .clientTrackingRange(14)
                            .build("cragback_drake"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.CinderhornDrakeEntity>> CINDERHORN_DRAKE =
            ENTITIES.register("cinderhorn_drake",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.CinderhornDrakeEntity>of(
                                    com.projectzero.mobs.drake.CinderhornDrakeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.CINDERHORN_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.CINDERHORN_HEIGHT)
                            .fireImmune()
                            .clientTrackingRange(16)
                            .build("cinderhorn_drake"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.SuncowlDrakeEntity>> SUNCOWL_DRAKE =
            ENTITIES.register("suncowl_drake",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.SuncowlDrakeEntity>of(
                                    com.projectzero.mobs.drake.SuncowlDrakeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.SUNCOWL_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.SUNCOWL_HEIGHT)
                            .clientTrackingRange(16)
                            .build("suncowl_drake"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.BellmaneDrakeEntity>> BELLMANE_DRAKE =
            ENTITIES.register("bellmane_drake",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.BellmaneDrakeEntity>of(
                                    com.projectzero.mobs.drake.BellmaneDrakeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.BELLMANE_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.BELLMANE_HEIGHT)
                            .clientTrackingRange(16)
                            .build("bellmane_drake"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.SkerryfinDrakeEntity>> SKERRYFIN_DRAKE =
            ENTITIES.register("skerryfin_drake",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.SkerryfinDrakeEntity>of(
                                    com.projectzero.mobs.drake.SkerryfinDrakeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.SKERRYFIN_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.SKERRYFIN_HEIGHT)
                            .clientTrackingRange(16)
                            .build("skerryfin_drake"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.KilnheartDrakeEntity>> KILNHEART_DRAKE =
            ENTITIES.register("kilnheart_drake",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.KilnheartDrakeEntity>of(
                                    com.projectzero.mobs.drake.KilnheartDrakeEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.KILNHEART_WIDTH,
                                    com.projectzero.mobs.drake.WyrmRules.KILNHEART_HEIGHT)
                            .fireImmune()
                            .clientTrackingRange(16)
                            .build("kilnheart_drake"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.drake.StormthreadSerpentEntity>> STORMTHREAD_SERPENT =
            ENTITIES.register("stormthread_serpent",
                    () -> EntityType.Builder.<com.projectzero.mobs.drake.StormthreadSerpentEntity>of(
                                    com.projectzero.mobs.drake.StormthreadSerpentEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.drake.WyrmRules.SERPENT_HEAD_SIZE,
                                    com.projectzero.mobs.drake.WyrmRules.SERPENT_HEAD_SIZE)
                            .clientTrackingRange(18)
                            .build("stormthread_serpent"));

    // ---- Vashra, the Mire Hydra (§33d): B-rank Sunken Ruins Marsh biome lord ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.hydra.MireHydraEntity>> MIRE_HYDRA =
            ENTITIES.register("mire_hydra",
                    () -> EntityType.Builder.<com.projectzero.mobs.hydra.MireHydraEntity>of(
                                    com.projectzero.mobs.hydra.MireHydraEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.hydra.HydraRules.BODY_WIDTH,
                                    com.projectzero.mobs.hydra.HydraRules.BODY_HEIGHT)
                            .clientTrackingRange(16)
                            .build("mire_hydra"));

    // ---- Mythic Giants (§25): overworld open-arena bosses, never spawned in gate dungeons ----
    public static final RegistryObject<EntityType<com.projectzero.mobs.giant.MonolithGiantEntity>> MONOLITH_GIANT =
            ENTITIES.register("monolith_giant",
                    () -> EntityType.Builder.<com.projectzero.mobs.giant.MonolithGiantEntity>of(
                                    com.projectzero.mobs.giant.MonolithGiantEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.giant.GiantRules.MONOLITH_WIDTH,
                                    com.projectzero.mobs.giant.GiantRules.MONOLITH_HEIGHT)
                            .clientTrackingRange(16)
                            .build("monolith_giant"));

    public static final RegistryObject<EntityType<com.projectzero.mobs.giant.SkyridgeColossusEntity>> SKYRIDGE_COLOSSUS =
            ENTITIES.register("skyridge_colossus",
                    () -> EntityType.Builder.<com.projectzero.mobs.giant.SkyridgeColossusEntity>of(
                                    com.projectzero.mobs.giant.SkyridgeColossusEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.mobs.giant.GiantRules.COLOSSUS_WIDTH,
                                    com.projectzero.mobs.giant.GiantRules.COLOSSUS_HEIGHT)
                            .clientTrackingRange(20)
                            .build("skyridge_colossus"));

    // ---- Frontier Town residents & Story Mentor (§16a, §24b) ----
    public static final RegistryObject<EntityType<com.projectzero.worldgen.town.TownsfolkEntity>> TOWNSFOLK =
            ENTITIES.register("townsfolk",
                    () -> EntityType.Builder.<com.projectzero.worldgen.town.TownsfolkEntity>of(
                                    com.projectzero.worldgen.town.TownsfolkEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(10)
                            .build("townsfolk"));

    /** Passengers, conductor and engine crew of a standing train (transport/TrainCrewLive). */
    public static final RegistryObject<EntityType<com.projectzero.transport.TrainPersonEntity>> TRAIN_PERSON =
            ENTITIES.register("train_person",
                    () -> EntityType.Builder.<com.projectzero.transport.TrainPersonEntity>of(
                                    com.projectzero.transport.TrainPersonEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(6)
                            .updateInterval(2)
                            .noSummon()
                            .build("train_person"));

    public static final RegistryObject<EntityType<com.projectzero.story.npc.MentorEntity>> MENTOR =
            ENTITIES.register("mentor",
                    () -> EntityType.Builder.<com.projectzero.story.npc.MentorEntity>of(
                                    com.projectzero.story.npc.MentorEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(10)
                            .build("mentor"));

    public static final RegistryObject<EntityType<com.projectzero.story.npc.StoryHunterEntity>> STORY_HUNTER =
            ENTITIES.register("story_hunter",
                    () -> EntityType.Builder.<com.projectzero.story.npc.StoryHunterEntity>of(
                                    com.projectzero.story.npc.StoryHunterEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(12)
                            .build("story_hunter"));

    public static final RegistryObject<EntityType<com.projectzero.guilds.NpcGuildMemberEntity>> NPC_GUILD_MEMBER =
            ENTITIES.register("npc_guild_member",
                    () -> EntityType.Builder.<com.projectzero.guilds.NpcGuildMemberEntity>of(
                                    com.projectzero.guilds.NpcGuildMemberEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(12)
                            .build("npc_guild_member"));

    public static final RegistryObject<EntityType<com.projectzero.guilds.AshenRogueEntity>> ASHEN_ROGUE =
            ENTITIES.register("ashen_rogue",
                    () -> EntityType.Builder.<com.projectzero.guilds.AshenRogueEntity>of(
                                    com.projectzero.guilds.AshenRogueEntity::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(12)
                            .build("ashen_rogue"));

    // ---- Red Gate Worlds: The Drowned Colonnade (§9, ROADMAP item 14) ----
    public static final RegistryObject<EntityType<com.projectzero.gates.red.mob.HollowChoristerEntity>> HOLLOW_CHORISTER =
            ENTITIES.register("hollow_chorister",
                    () -> EntityType.Builder.<com.projectzero.gates.red.mob.HollowChoristerEntity>of(
                                    com.projectzero.gates.red.mob.HollowChoristerEntity::new, MobCategory.MONSTER)
                            .sized(0.75F, 2.2F)
                            .clientTrackingRange(12)
                            .build("hollow_chorister"));

    public static final RegistryObject<EntityType<com.projectzero.gates.red.mob.BrineLancerEntity>> BRINE_LANCER =
            ENTITIES.register("brine_lancer",
                    () -> EntityType.Builder.<com.projectzero.gates.red.mob.BrineLancerEntity>of(
                                    com.projectzero.gates.red.mob.BrineLancerEntity::new, MobCategory.MONSTER)
                            .sized(0.65F, 1.95F)
                            .clientTrackingRange(12)
                            .build("brine_lancer"));

    public static final RegistryObject<EntityType<com.projectzero.gates.red.mob.GullWraithEntity>> GULL_WRAITH =
            ENTITIES.register("gull_wraith",
                    () -> EntityType.Builder.<com.projectzero.gates.red.mob.GullWraithEntity>of(
                                    com.projectzero.gates.red.mob.GullWraithEntity::new, MobCategory.MONSTER)
                            .sized(0.75F, 0.85F)
                            .clientTrackingRange(14)
                            .build("gull_wraith"));

    public static final RegistryObject<EntityType<com.projectzero.gates.red.mob.LastMagistrateEntity>> LAST_MAGISTRATE =
            ENTITIES.register("last_magistrate",
                    () -> EntityType.Builder.<com.projectzero.gates.red.mob.LastMagistrateEntity>of(
                                    com.projectzero.gates.red.mob.LastMagistrateEntity::new, MobCategory.MONSTER)
                            .sized(1.3F, 3.6F)
                            .clientTrackingRange(16)
                            .build("last_magistrate"));

    public static final RegistryObject<EntityType<com.projectzero.gates.proving.ProvingShadeEntity>> PROVING_SHADE =
            ENTITIES.register("proving_shade",
                    () -> EntityType.Builder.<com.projectzero.gates.proving.ProvingShadeEntity>of(
                                    com.projectzero.gates.proving.ProvingShadeEntity::new, MobCategory.MONSTER)
                            .sized(0.65F, 1.95F)
                            .clientTrackingRange(14)
                            .build("proving_shade"));

    // ---- Hidden Dungeon Guardians (§9, §24b) ----
    public static final RegistryObject<EntityType<com.projectzero.gates.hidden.StoneStatueEntity>> STONE_STATUE =
            ENTITIES.register("stone_statue",
                    () -> EntityType.Builder.<com.projectzero.gates.hidden.StoneStatueEntity>of(
                                    com.projectzero.gates.hidden.StoneStatueEntity::new, MobCategory.MONSTER)
                            .sized(0.95F, 2.55F)
                            .clientTrackingRange(12)
                            .build("stone_statue"));

    public static final RegistryObject<EntityType<com.projectzero.gates.hidden.HiddenWardenEntity>> HIDDEN_WARDEN =
            ENTITIES.register("hidden_warden",
                    () -> EntityType.Builder.<com.projectzero.gates.hidden.HiddenWardenEntity>of(
                                    com.projectzero.gates.hidden.HiddenWardenEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.gates.hidden.HiddenDungeonRules.WARDEN_WIDTH,
                                    com.projectzero.gates.hidden.HiddenDungeonRules.WARDEN_HEIGHT)
                            .clientTrackingRange(16)
                            .build("hidden_warden"));

    public static final RegistryObject<EntityType<com.projectzero.towers.boss.BriarholdEntity>> BRIARHOLD =
            ENTITIES.register("briarhold",
                    () -> EntityType.Builder.<com.projectzero.towers.boss.BriarholdEntity>of(
                                    com.projectzero.towers.boss.BriarholdEntity::new, MobCategory.MONSTER)
                            .sized(com.projectzero.towers.TowerRules.BRIARHOLD_WIDTH,
                                    com.projectzero.towers.TowerRules.BRIARHOLD_HEIGHT)
                            .clientTrackingRange(16)
                            .build("briarhold"));

    private static RegistryObject<EntityType<AssociationStaffEntity>> registerStaff(String name, StaffRole role) {
        return ENTITIES.register(name,
                () -> EntityType.Builder.<AssociationStaffEntity>of((t, l) -> new AssociationStaffEntity(t, l, role), MobCategory.CREATURE)
                        .sized(0.6F, 1.8F)
                        .clientTrackingRange(10)
                        .build(name));
    }

    @SubscribeEvent
    public static void onEntityAttributes(EntityAttributeCreationEvent event) {
        var attrs = AssociationStaffEntity.createAttributes().build();
        event.put(ASSOCIATION_RECEPTIONIST.get(), attrs);
        event.put(ASSOCIATION_QUEST_CLERK.get(), attrs);
        event.put(ASSOCIATION_APPRAISER.get(), attrs);
        event.put(ASSOCIATION_LOUNGE_HUNTER.get(), attrs);
        event.put(RIFTBOUND_SENTINEL.get(), RiftboundSentinelEntity.createAttributes().build());
        event.put(RUINHORN.get(), com.projectzero.mobs.ruinhorn.RuinhornEntity.createAttributes().build());
        event.put(TRIMAW.get(), com.projectzero.mobs.trimaw.TrimawEntity.createAttributes().build());
        event.put(VARGHAST.get(), com.projectzero.mobs.varghast.VarghastEntity.createAttributes().build());
        event.put(NITHRAK.get(), com.projectzero.mobs.nithrak.NithrakEntity.createAttributes().build());
        event.put(GLASSWING.get(), com.projectzero.mobs.glasswing.GlasswingEntity.createAttributes().build());
        event.put(RAINMANE.get(), com.projectzero.mobs.rainmane.RainmaneEntity.createAttributes().build());
        event.put(JORMUNGAND.get(), com.projectzero.mobs.jormungand.JormungandEntity.createAttributes().build());
        event.put(SIREN.get(), com.projectzero.mobs.siren.SirenEntity.createAttributes().build());
        event.put(CHARYBDIS.get(), com.projectzero.mobs.charybdis.CharybdisEntity.createAttributes().build());
        event.put(TRAINING_DUMMY.get(), com.projectzero.training.TrainingDummyEntity.createAttributes().build());
        event.put(YARD_MASTER.get(), com.projectzero.training.YardMasterEntity.createAttributes().build());
        event.put(RIFT_SCAVENGER.get(), RiftScavengerEntity.createAttributes().build());
        event.put(GOBLIN_CUTTER.get(), GoblinCutterEntity.createAttributes().build());
        event.put(GOBLIN_SLINGER.get(), GoblinSlingerEntity.createAttributes().build());
        event.put(GOBLIN_HEXER.get(), GoblinHexerEntity.createAttributes().build());
        event.put(GOBLIN_TOTEM_BEARER.get(), GoblinTotemBearerEntity.createAttributes().build());
        event.put(HOBGOBLIN_SHIELDBEARER.get(), HobgoblinShieldbearerEntity.createAttributes().build());
        event.put(HOBGOBLIN_SPEARMAN.get(), HobgoblinSpearmanEntity.createAttributes().build());
        event.put(HOBGOBLIN_CAPTAIN.get(), HobgoblinCaptainEntity.createAttributes().build());
        event.put(SECT_MEMBER.get(), com.projectzero.sect.SectMemberEntity.createAttributes().build());
        event.put(SPIRE_MAGE.get(), com.projectzero.magic.tower.SpireMageEntity.createAttributes().build());
        event.put(MIST_WRAITH.get(), com.projectzero.sect.MistWraithEntity.createAttributes().build());
        event.put(MIST_MACAQUE.get(), com.projectzero.mobs.ape.MistMacaqueEntity.createAttributes().build());
        event.put(HOUZHAN.get(), com.projectzero.mobs.ape.HouzhanEntity.createAttributes().build());
        event.put(MIST_DOUBLE.get(), com.projectzero.mobs.ape.MistDoubleEntity.createAttributes().build());
        event.put(MANA_SLIME.get(), com.projectzero.mobs.slime.AbstractCoreSlimeEntity.createAttributes(com.projectzero.mobs.slime.SlimeKind.MANA).build());
        event.put(BRINE_SLIME.get(), com.projectzero.mobs.slime.AbstractCoreSlimeEntity.createAttributes(com.projectzero.mobs.slime.SlimeKind.BRINE).build());
        event.put(SULFUR_SLIME.get(), com.projectzero.mobs.slime.AbstractCoreSlimeEntity.createAttributes(com.projectzero.mobs.slime.SlimeKind.SULFUR).build());
        event.put(BOG_SLIME.get(), com.projectzero.mobs.slime.AbstractCoreSlimeEntity.createAttributes(com.projectzero.mobs.slime.SlimeKind.BOG).build());
        event.put(RIME_SLIME.get(), com.projectzero.mobs.slime.AbstractCoreSlimeEntity.createAttributes(com.projectzero.mobs.slime.SlimeKind.RIME).build());
        event.put(CRYSTAL_GNAWER.get(), com.projectzero.mobs.beast.CrystalGnawerEntity.createAttributes().build());
        event.put(LANTERN_CRAWLER.get(), com.projectzero.mobs.beast.LanternCrawlerEntity.createAttributes().build());
        event.put(SILKFANG_BROOD.get(), com.projectzero.mobs.beast.SilkfangBroodEntity.createAttributes().build());
        event.put(LOOM_MATRON.get(), com.projectzero.mobs.beast.LoomMatronEntity.createAttributes().build());
        event.put(TUSKED_RAMPAGER.get(), com.projectzero.mobs.beast.TuskedRampagerEntity.createAttributes().build());
        event.put(GRAVEMOTH.get(), com.projectzero.mobs.beast.GravemothEntity.createAttributes().build());
        event.put(SCALEKIN_WARRIOR.get(), com.projectzero.mobs.scalekin.ScalekinWarriorEntity.createAttributes().build());
        event.put(SCALEKIN_SPITTER.get(), com.projectzero.mobs.scalekin.ScalekinSpitterEntity.createAttributes().build());
        event.put(SCALEKIN_BROOD_PRIEST.get(), com.projectzero.mobs.scalekin.ScalekinBroodPriestEntity.createAttributes().build());
        event.put(VOWLESS_SWORN.get(), com.projectzero.mobs.vowless.VowlessSwornEntity.createAttributes().build());
        event.put(VOWLESS_LANCER.get(), com.projectzero.mobs.vowless.VowlessLancerEntity.createAttributes().build());
        event.put(VOWLESS_BANNERET.get(), com.projectzero.mobs.vowless.VowlessBanneretEntity.createAttributes().build());
        event.put(RIME_HUSK.get(), com.projectzero.mobs.undead.RimeHuskEntity.createAttributes().build());
        event.put(SALT_WALKER.get(), com.projectzero.mobs.undead.SaltWalkerEntity.createAttributes().build());
        event.put(SNAPJAW.get(), com.projectzero.mobs.plant.SnapjawEntity.createAttributes().build());
        event.put(SPITBLOOM.get(), com.projectzero.mobs.plant.SpitbloomEntity.createAttributes().build());
        event.put(THORNWALKER.get(), com.projectzero.mobs.plant.ThornwalkerEntity.createAttributes().build());
        event.put(RIFT_VINE.get(), com.projectzero.mobs.plant.RiftVineEntity.createAttributes().build());
        event.put(SPORE_MOTHER.get(), com.projectzero.mobs.plant.SporeMotherEntity.createAttributes().build());
        event.put(ORC_BRUTE.get(), com.projectzero.mobs.orc.OrcBruteEntity.createAttributes().build());
        event.put(ORC_RAVAGER.get(), com.projectzero.mobs.orc.OrcRavagerEntity.createAttributes().build());
        event.put(ORC_BONECALLER.get(), com.projectzero.mobs.orc.OrcBonecallerEntity.createAttributes().build());
        event.put(WARG.get(), com.projectzero.mobs.orc.WargEntity.createAttributes().build());
        event.put(WARG_RIDER.get(), com.projectzero.mobs.orc.WargRiderEntity.createAttributes().build());
        event.put(ORC_WARBOSS.get(), com.projectzero.mobs.orc.OrcWarbossEntity.createAttributes().build());
        event.put(ROOTWALKER.get(), com.projectzero.mobs.rootwalker.RootwalkerEntity.createAttributes().build());
        event.put(OLD_MOSSBACK.get(), com.projectzero.mobs.rootwalker.OldMossbackEntity.createAttributes().build());
        event.put(DUSK_BLADE.get(), com.projectzero.mobs.duskborn.DuskBladeEntity.createAttributes().build());
        event.put(DUSKBORN_SPELLBLADE.get(), com.projectzero.mobs.duskborn.DuskSpellbladeEntity.createAttributes().build());
        event.put(RIFT_MAGUS.get(), com.projectzero.mobs.magus.RiftMagusEntity.createAttributes().build());
        event.put(DUSK_ARCHER.get(), com.projectzero.mobs.duskborn.DuskArcherEntity.createAttributes().build());
        event.put(HEXWEAVER.get(), com.projectzero.mobs.duskborn.HexweaverEntity.createAttributes().build());
        event.put(DUSK_WARDEN.get(), com.projectzero.mobs.duskborn.DuskWardenEntity.createAttributes().build());
        event.put(YOUNG_WYVERN.get(), com.projectzero.mobs.wyvern.YoungWyvernEntity.createAttributes().build());
        event.put(GLOOMHOLLOW_WYVERN.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.GLOOMHOLLOW_WYVERN).build());
        event.put(REEDMIRE_WYVERN.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.REEDMIRE_WYVERN).build());
        event.put(RIMECREST_WYVERN.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.RIMECREST_WYVERN).build());
        event.put(HAILWING_DRAKE.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.HAILWING).build());
        event.put(CRAGBACK_DRAKE.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.CRAGBACK_DRAKE).build());
        event.put(CINDERHORN_DRAKE.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.CINDERHORN_DRAKE).build());
        event.put(SUNCOWL_DRAKE.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.SUNCOWL_DRAKE).build());
        event.put(BELLMANE_DRAKE.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.BELLMANE_DRAKE).build());
        event.put(SKERRYFIN_DRAKE.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.SKERRYFIN_DRAKE).build());
        event.put(KILNHEART_DRAKE.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.KILNHEART_DRAKE).build());
        event.put(STORMTHREAD_SERPENT.get(), com.projectzero.mobs.drake.AbstractWyrmEntity.attributesFor(com.projectzero.mobs.drake.WyrmKind.STORMTHREAD_SERPENT).build());
        event.put(MIRE_HYDRA.get(), com.projectzero.mobs.hydra.MireHydraEntity.createAttributes().build());
        event.put(MONOLITH_GIANT.get(), com.projectzero.mobs.giant.MonolithGiantEntity.createAttributes().build());
        event.put(SKYRIDGE_COLOSSUS.get(), com.projectzero.mobs.giant.SkyridgeColossusEntity.createAttributes().build());
        event.put(TOWNSFOLK.get(), com.projectzero.worldgen.town.TownsfolkEntity.createAttributes().build());
        event.put(TRAIN_PERSON.get(), com.projectzero.worldgen.town.TownsfolkEntity.createAttributes().build());
        event.put(MENTOR.get(), com.projectzero.story.npc.MentorEntity.createAttributes().build());
        event.put(STORY_HUNTER.get(), com.projectzero.story.npc.StoryHunterEntity.createAttributes().build());
        event.put(NPC_GUILD_MEMBER.get(), com.projectzero.guilds.NpcGuildMemberEntity.createAttributes().build());
        event.put(ASHEN_ROGUE.get(), com.projectzero.guilds.AshenRogueEntity.createAttributes().build());
        event.put(STONE_STATUE.get(), com.projectzero.gates.hidden.StoneStatueEntity.createAttributes().build());
        event.put(HIDDEN_WARDEN.get(), com.projectzero.gates.hidden.HiddenWardenEntity.createAttributes().build());
        event.put(BRIARHOLD.get(), com.projectzero.towers.boss.BriarholdEntity.createAttributes().build());
        event.put(HOLLOW_CHORISTER.get(), com.projectzero.gates.red.mob.HollowChoristerEntity.createAttributes().build());
        event.put(BRINE_LANCER.get(), com.projectzero.gates.red.mob.BrineLancerEntity.createAttributes().build());
        event.put(GULL_WRAITH.get(), com.projectzero.gates.red.mob.GullWraithEntity.createAttributes().build());
        event.put(LAST_MAGISTRATE.get(), com.projectzero.gates.red.mob.LastMagistrateEntity.createAttributes().build());
        event.put(PROVING_SHADE.get(), com.projectzero.gates.proving.ProvingShadeEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) {
        event.register(GOBLIN_CUTTER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GOBLIN_SLINGER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GOBLIN_HEXER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GOBLIN_TOTEM_BEARER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(MIST_MACAQUE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.Mob::checkMobSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        for (EntityType<?> slimeType : java.util.List.of(
                MANA_SLIME.get(), BRINE_SLIME.get(), SULFUR_SLIME.get(), BOG_SLIME.get(), RIME_SLIME.get())) {
            @SuppressWarnings("unchecked")
            EntityType<com.projectzero.mobs.slime.AbstractCoreSlimeEntity> st =
                    (EntityType<com.projectzero.mobs.slime.AbstractCoreSlimeEntity>) slimeType;
            event.register(st,
                    net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    net.minecraft.world.entity.Mob::checkMobSpawnRules,
                    net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
        event.register(CRYSTAL_GNAWER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LANTERN_CRAWLER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SILKFANG_BROOD.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(TUSKED_RAMPAGER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GRAVEMOTH.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SCALEKIN_WARRIOR.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SCALEKIN_SPITTER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SCALEKIN_BROOD_PRIEST.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(RIME_HUSK.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SALT_WALKER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SNAPJAW.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.Mob::checkMobSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SPITBLOOM.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.Mob::checkMobSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(THORNWALKER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ORC_BRUTE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ORC_RAVAGER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ORC_BONECALLER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(WARG.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(WARG_RIDER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMonsterSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ROOTWALKER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMobSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(YOUNG_WYVERN.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMobSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(MONOLITH_GIANT.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMobSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SKYRIDGE_COLOSSUS.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::checkLargeMobSpawnRules,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GLOOMHOLLOW_WYVERN.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.GloomhollowWyvernEntity::canSpawnGloomhollow,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(REEDMIRE_WYVERN.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.ReedmireWyvernEntity::canSpawnReedmire,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(RIMECREST_WYVERN.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.RimecrestWyvernEntity::canSpawnRimecrest,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(HAILWING_DRAKE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.HailwingDrakeEntity::canSpawnHailwing,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CRAGBACK_DRAKE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.CragbackDrakeEntity::canSpawnCragback,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CINDERHORN_DRAKE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.CinderhornDrakeEntity::canSpawnCinderhorn,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SUNCOWL_DRAKE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.SuncowlDrakeEntity::canSpawnSuncowl,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BELLMANE_DRAKE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.BellmaneDrakeEntity::canSpawnBellmane,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SKERRYFIN_DRAKE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.SkerryfinDrakeEntity::canSpawnSkerryfin,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(KILNHEART_DRAKE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.KilnheartDrakeEntity::canSpawnKilnheart,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(STORMTHREAD_SERPENT.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.projectzero.mobs.drake.StormthreadSerpentEntity::canSpawnStormthread,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    /** Ensures scaled large monsters only spawn naturally where their full hitbox fits without clipping cliffs. */
    private static boolean checkLargeMonsterSpawnRules(
            EntityType<? extends net.minecraft.world.entity.monster.Monster> type,
            net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType,
            net.minecraft.core.BlockPos pos,
            net.minecraft.util.RandomSource random) {
        if (!net.minecraft.world.entity.monster.Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)) {
            return false;
        }
        return level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
    }

    /** Ensures scaled large non-darkness mobs (Rootwalkers, Wyverns, giants) have full clearance before spawning. */
    public static boolean checkLargeMobSpawnRules(
            EntityType<? extends net.minecraft.world.entity.Mob> type,
            net.minecraft.world.level.LevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType,
            net.minecraft.core.BlockPos pos,
            net.minecraft.util.RandomSource random) {
        if (!net.minecraft.world.entity.Mob.checkMobSpawnRules(type, level, spawnType, pos, random)) {
            return false;
        }
        return level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
    }
}
