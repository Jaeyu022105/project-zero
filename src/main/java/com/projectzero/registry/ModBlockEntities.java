package com.projectzero.registry;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Block entity types for Project Zero. */
public final class ModBlockEntities {
    private ModBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ProjectZero.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.transport.track.TrackBendBlockEntity>> TRACK_BEND =
            BLOCK_ENTITIES.register("track_bend", () -> BlockEntityType.Builder.of(
                    com.projectzero.transport.track.TrackBendBlockEntity::new, ModTransit.TRACK_BEND.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.transport.track.SwitchStandBlockEntity>> SWITCH_STAND =
            BLOCK_ENTITIES.register("switch_stand", () -> BlockEntityType.Builder.of(
                    com.projectzero.transport.track.SwitchStandBlockEntity::new, ModTransit.SWITCH_STAND.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<GateBlockEntity>> GATE_PORTAL =
            BLOCK_ENTITIES.register("gate_portal",
                    () -> BlockEntityType.Builder.of(GateBlockEntity::new, ModBlocks.GATE_PORTAL.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.association.board.BountyBoardBlockEntity>> BOUNTY_BOARD =
            BLOCK_ENTITIES.register("bounty_board",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.association.board.BountyBoardBlockEntity::new,
                            ModBlocks.BOUNTY_BOARD.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.peoples.FolkMarkerBlockEntity>> NAME_STONE =
            BLOCK_ENTITIES.register("name_stone",
                    () -> BlockEntityType.Builder.of(com.projectzero.peoples.FolkMarkerBlockEntity::new, ModBlocks.NAME_STONE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.sect.SectPostBlockEntity>> SECT_POST =
            BLOCK_ENTITIES.register("sect_post",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.sect.SectPostBlockEntity::new,
                            ModBlocks.SECT_POST.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.lairs.LairHeartBlockEntity>> LAIR_HEART =
            BLOCK_ENTITIES.register("lair_heart",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.lairs.LairHeartBlockEntity::new,
                            ModBlocks.LAIR_HEART.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.gates.hidden.HiddenSealBlockEntity>> HIDDEN_SEAL =
            BLOCK_ENTITIES.register("hidden_seal",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.gates.hidden.HiddenSealBlockEntity::new,
                            ModBlocks.HIDDEN_SEAL.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.guilds.GuildChestBlockEntity>> GUILD_CHEST =
            BLOCK_ENTITIES.register("guild_chest",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.guilds.GuildChestBlockEntity::new,
                            ModBlocks.GUILD_CHEST.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.projectzero.mobs.drake.WyrmEggBlockEntity>> WYRM_EGG =
            BLOCK_ENTITIES.register("wyrm_egg",
                    () -> BlockEntityType.Builder.of(com.projectzero.mobs.drake.WyrmEggBlockEntity::new,
                            ModBlocks.GLOOMHOLLOW_WYVERN_EGG.get(),
                            ModBlocks.REEDMIRE_WYVERN_EGG.get(),
                            ModBlocks.RIMECREST_WYVERN_EGG.get(),
                            ModBlocks.CRAGBACK_DRAKE_EGG.get(),
                            ModBlocks.CINDERHORN_DRAKE_EGG.get(),
                            ModBlocks.STORMTHREAD_SERPENT_EGG.get(),
                            ModBlocks.HAILWING_DRAKE_EGG.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.furniture.DeskBlockEntity>> WRITING_DESK =
            BLOCK_ENTITIES.register("writing_desk",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.furniture.DeskBlockEntity::new,
                            ModFurniture.WRITING_DESK.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.city.transit.EscalatorBlockEntity>> ESCALATOR =
            BLOCK_ENTITIES.register("escalator",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.city.transit.EscalatorBlockEntity::new,
                            ModTransit.ESCALATOR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.city.transit.ElevatorBlockEntity>> ELEVATOR =
            BLOCK_ENTITIES.register("elevator",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.city.transit.ElevatorBlockEntity::new,
                            ModTransit.ELEVATOR_BASE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.city.transit.ElevatorDoorBlockEntity>> ELEVATOR_DOOR =
            BLOCK_ENTITIES.register("elevator_door",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.city.transit.ElevatorDoorBlockEntity::new,
                            ModTransit.ELEVATOR_DOOR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.projectzero.city.transit.ElevatorPanelBlockEntity>> ELEVATOR_PANEL =
            BLOCK_ENTITIES.register("elevator_panel",
                    () -> BlockEntityType.Builder.of(
                            com.projectzero.city.transit.ElevatorPanelBlockEntity::new,
                            ModTransit.ELEVATOR_PANEL.get()).build(null));
}
