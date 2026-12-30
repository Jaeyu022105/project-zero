package com.projectzero.registry;

import com.projectzero.ProjectZero;
import com.projectzero.awakening.AwakeningClusterBlock;
import com.projectzero.awakening.AwakeningCrystalBlock;
import com.projectzero.awakening.AwakeningStoneBlock;
import com.projectzero.domain.VoidMoteBlock;
import com.projectzero.domain.VoidSeaBlock;
import com.projectzero.gates.GateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ProjectZero.MOD_ID);

    /** Two blocks tall. Unbreakable in survival: stones belong to their village. */
    public static final RegistryObject<Block> AWAKENING_STONE = BLOCKS.register("awakening_stone",
            () -> new AwakeningStoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .lightLevel(state -> 12)
                    .sound(SoundType.AMETHYST)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Building block of the big Awakening Stone formations. Translucent like glass, so the glowing
     * cores show through. Unbreakable: they belong to their village.
     */
    public static final RegistryObject<Block> AWAKENING_CRYSTAL = BLOCKS.register("awakening_crystal",
            () -> new AwakeningCrystalBlock(crystalProperties(9).noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isRedstoneConductor((state, level, pos) -> false), false));

    /** Glowing vein inside a formation: brighter, sparkles and hums. */
    public static final RegistryObject<Block> AWAKENING_CORE = BLOCKS.register("awakening_core",
            () -> new AwakeningCrystalBlock(crystalProperties(15), true));

    /** Solid crystal deep inside a formation: you see the shell, then this, never through. */
    public static final RegistryObject<Block> AWAKENING_CRYSTAL_DEEP = BLOCKS.register("awakening_crystal_deep",
            () -> new AwakeningCrystalBlock(crystalProperties(6), false));

    /** Spiky clusters on the surface of formations. */
    public static final RegistryObject<Block> AWAKENING_CLUSTER = BLOCKS.register("awakening_cluster",
            () -> new AwakeningClusterBlock(crystalProperties(7).noOcclusion().noCollission()));

    /** Mirror floor of the Reawakening sea. Glassy, always drawn at full brightness. */
    public static final RegistryObject<Block> VOID_SEA = BLOCKS.register("void_sea",
            () -> new VoidSeaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .emissiveRendering((state, level, pos) -> true)
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    /** Glowing specks hanging in the Reawakening void (and their reflections). */
    public static final RegistryObject<Block> VOID_MOTE = BLOCKS.register("void_mote",
            () -> new VoidMoteBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .noCollission()
                    .noOcclusion()
                    .emissiveRendering((state, level, pos) -> true)
                    .pushReaction(PushReaction.BLOCK)));

    /** Mineable mana crystal clusters on dungeon walls. Glow softly; drop Mana Crystals and XP. */
    public static final RegistryObject<Block> MANA_CRYSTAL = BLOCKS.register("mana_crystal",
            () -> new com.projectzero.gates.ManaCrystalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(1.5F)
                    .sound(SoundType.AMETHYST_CLUSTER)
                    .lightLevel(state -> 8)
                    .emissiveRendering((state, level, pos) -> true)
                    .noOcclusion()
                    .forceSolidOn()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    /** The empty room in a whirlpool; never placed by hand. */
    public static final RegistryObject<Block> HOLLOW_SEA = BLOCKS.register("hollow_sea",
            () -> new com.projectzero.sea.swell.HollowSeaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WATER)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .noCollission()
                    .forceSolidOff()
                    .replaceable()
                    .randomTicks()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    /** Rank-colored Gate portal block (TODO(claude-art): swirling rift visuals). */
    public static final RegistryObject<Block> GATE_PORTAL = BLOCKS.register("gate_portal",
            () -> new GateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .noCollission()
                    .noOcclusion()
                    .lightLevel(state -> 13)
                    .emissiveRendering((state, level, pos) -> true)
                    .sound(SoundType.GLASS)
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Carved piece of an ancient gate's stone ring (non-full shapes; runes glow in rank color while
     * the gate is open). Breakable like stone but drops nothing: the ruins are scenery.
     */
    public static final RegistryObject<Block> ANCIENT_GATE_STONE = BLOCKS.register("ancient_gate_stone",
            () -> new com.projectzero.gates.AncientGateStoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.5F, 9.0F)
                    .requiresCorrectToolForDrops()
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE_BRICKS)
                    .noOcclusion()
                    .lightLevel(com.projectzero.gates.AncientGateStoneBlock::lightLevel)
                    .pushReaction(PushReaction.BLOCK)));

    public static final RegistryObject<Block> WAYPOINT_STONE = BLOCKS.register("waypoint_stone",
            () -> new com.projectzero.waypoints.WaypointStoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(3.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE_BRICKS)
                    .lightLevel(state -> 7)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /** Mage robe workstation (MAGIC-COMBAT-PLAN §10h). */
    public static final RegistryObject<Block> RUNELOOM = BLOCKS.register("runeloom",
            () -> new com.projectzero.magic.armor.RuneloomBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> SKILL_WORKBENCH = BLOCKS.register("skill_workbench",
            () -> new com.projectzero.magic.tower.SkillWorkbenchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> ASSOCIATION_DESK = BLOCKS.register("association_desk",
            () -> new com.projectzero.association.AssociationDeskBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion()));

    /** Wall-mounted Hunter Association bounty board panel with 4 notices; panels on one wall join up. */
    public static final RegistryObject<Block> BOUNTY_BOARD = BLOCKS.register("bounty_board",
            () -> new com.projectzero.association.board.BountyBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).noLootTable().sound(SoundType.WOOD).noOcclusion()));

    /** Wall-mounted Hunter Association ranking board, drawn three blocks wide and two tall. */
    public static final RegistryObject<Block> RANKING_BOARD = BLOCKS.register("ranking_board",
            () -> new com.projectzero.association.board.RankingBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).noLootTable().sound(SoundType.WOOD).noOcclusion()));

    /** Association area signs (BOUNTIES, RANKINGS, RECEPTION, QUESTS, APPRAISAL, LOUNGE), wall or hanging. */
    public static final RegistryObject<Block> ASSOCIATION_SIGN = BLOCKS.register("association_sign",
            () -> new com.projectzero.association.board.AssociationSignBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion()));

    /** Unbreakable translucent barrier sealing a dungeon boss cavern's tunnel mouth during combat. TODO(claude-art) */
    public static final RegistryObject<Block> RIFT_SEAL = BLOCKS.register("rift_seal",
            () -> new com.projectzero.gates.RiftSealBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 9)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    /** Anchor post for Hanging Mist Sect NPC roles and trial markers. TODO(claude-art) */
    public static final RegistryObject<Block> SECT_POST = BLOCKS.register("sect_post",
            com.projectzero.sect.SectPostBlock::new);

    /** Overworld biome-lord lair arena centre & doorway seal marker. TODO(claude-art) */
    public static final RegistryObject<Block> LAIR_HEART = BLOCKS.register("lair_heart",
            com.projectzero.lairs.LairHeartBlock::new);
    /** The Coil's bay (§22e): what holds a sea cave up, and what lies in it when it no longer does. */
    public static final RegistryObject<Block> COIL_KEYSTONE = BLOCKS.register("coil_keystone",
            () -> new com.projectzero.mobs.coil.CoilKeystoneBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BEDROCK)
                    .noLootTable().sound(net.minecraft.world.level.block.SoundType.DEEPSLATE)
                    .lightLevel(s -> s.getValue(com.projectzero.mobs.coil.CoilKeystoneBlock.STATE) == com.projectzero.mobs.coil.CoilKeystoneBlock.State.READY ? 13 : 0)));
    public static final RegistryObject<Block> COIL_RUBBLE = BLOCKS.register("coil_rubble",
            () -> new Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BEDROCK)
                    .noLootTable().sound(net.minecraft.world.level.block.SoundType.DEEPSLATE)));
    public static final RegistryObject<Block> LAIR_SEAL_MARKER = BLOCKS.register("lair_seal_marker",
            com.projectzero.lairs.LairSealMarkerBlock::new);

    /** War-camp home anchor post for Orc warbands. TODO(claude-art) */
    /** Loom Matron's brood nest: hatches Silkfang Brood while she fights, burns away at a touch of fire. */
    public static final RegistryObject<Block> SILK_NEST = BLOCKS.register("silk_nest",
            () -> new com.projectzero.mobs.beast.SilkNestBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOL)
                    .noCollission()
                    .noOcclusion()
                    .strength(1.2F)
                    .sound(SoundType.WOOL)
                    .ignitedByLava()
                    .lightLevel(s -> 4)));

    /** Scalekin Brood-priest's egg: one hit smashes it, otherwise it hatches a young warrior. Drops nothing. */
    public static final RegistryObject<Block> SCALEKIN_EGG = BLOCKS.register("scalekin_egg",
            () -> new com.projectzero.mobs.scalekin.ScalekinEggBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .noOcclusion()
                    .instabreak()
                    .sound(SoundType.METAL)
                    .noLootTable()));

    public static final RegistryObject<Block> CAMP_POST = BLOCKS.register("camp_post",
            com.projectzero.mobs.orc.CampPostBlock::new);

    /** Hidden Ruin & Double-Dungeon trigger seal (ROADMAP item 9). TODO(claude-art) */
    public static final RegistryObject<Block> HIDDEN_SEAL = BLOCKS.register("hidden_seal",
            com.projectzero.gates.hidden.HiddenSealBlock::new);

    /** Shared Guild Chest block (DESIGN-DOCUMENT.md §23d). TODO(claude-art) */
    public static final RegistryObject<Block> GUILD_CHEST = BLOCKS.register("guild_chest",
            () -> new com.projectzero.guilds.GuildChestBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.WOOD)));

    /** Carved Aurelline mural tablet in The Drowned Colonnade (§9). TODO(claude-art) */
    public static final RegistryObject<Block> MURAL_TABLET = BLOCKS.register("mural_tablet",
            () -> new com.projectzero.gates.red.MuralTabletBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.STONE)));

    /** Unbreakable, blast-proof outer skin block family for instanced dimensions (reuses vanilla rock textures via model parents). */
    public static final RegistryObject<Block> BOUND_STONE = registerBoundStone("bound_stone", MapColor.STONE, SoundType.STONE);
    public static final RegistryObject<Block> BOUND_DEEPSLATE = registerBoundStone("bound_deepslate", MapColor.DEEPSLATE, SoundType.DEEPSLATE);
    public static final RegistryObject<Block> BOUND_TUFF = registerBoundStone("bound_tuff", MapColor.TERRACOTTA_GRAY, SoundType.TUFF);
    public static final RegistryObject<Block> BOUND_BLACKSTONE = registerBoundStone("bound_blackstone", MapColor.COLOR_BLACK, SoundType.STONE);
    public static final RegistryObject<Block> BOUND_SANDSTONE = registerBoundStone("bound_sandstone", MapColor.SAND, SoundType.STONE);
    public static final RegistryObject<Block> BOUND_PRISMARINE = registerBoundStone("bound_prismarine", MapColor.COLOR_CYAN, SoundType.STONE);
    public static final RegistryObject<Block> BOUND_PACKED_ICE = registerBoundStone("bound_packed_ice", MapColor.ICE, SoundType.GLASS);
    public static final RegistryObject<Block> BOUND_MUD_BRICKS = registerBoundStone("bound_mud_bricks", MapColor.TERRACOTTA_LIGHT_GRAY, SoundType.MUD_BRICKS);

    // ---- Wyrm Egg Blocks (§26d Task 3; TODO(claude-art) for dedicated per-kind egg models & textures) ----
    public static final RegistryObject<Block> GLOOMHOLLOW_WYVERN_EGG = BLOCKS.register("gloomhollow_wyvern_egg",
            () -> new com.projectzero.mobs.drake.WyrmEggBlock(com.projectzero.mobs.drake.WyrmKind.GLOOMHOLLOW_WYVERN));
    public static final RegistryObject<Block> REEDMIRE_WYVERN_EGG = BLOCKS.register("reedmire_wyvern_egg",
            () -> new com.projectzero.mobs.drake.WyrmEggBlock(com.projectzero.mobs.drake.WyrmKind.REEDMIRE_WYVERN));
    public static final RegistryObject<Block> RIMECREST_WYVERN_EGG = BLOCKS.register("rimecrest_wyvern_egg",
            () -> new com.projectzero.mobs.drake.WyrmEggBlock(com.projectzero.mobs.drake.WyrmKind.RIMECREST_WYVERN));
    public static final RegistryObject<Block> CRAGBACK_DRAKE_EGG = BLOCKS.register("cragback_drake_egg",
            () -> new com.projectzero.mobs.drake.WyrmEggBlock(com.projectzero.mobs.drake.WyrmKind.CRAGBACK_DRAKE));
    public static final RegistryObject<Block> CINDERHORN_DRAKE_EGG = BLOCKS.register("cinderhorn_drake_egg",
            () -> new com.projectzero.mobs.drake.WyrmEggBlock(com.projectzero.mobs.drake.WyrmKind.CINDERHORN_DRAKE));
    public static final RegistryObject<Block> STORMTHREAD_SERPENT_EGG = BLOCKS.register("stormthread_serpent_egg",
            () -> new com.projectzero.mobs.drake.WyrmEggBlock(com.projectzero.mobs.drake.WyrmKind.STORMTHREAD_SERPENT));
    public static final RegistryObject<Block> HAILWING_DRAKE_EGG = BLOCKS.register("hailwing_drake_egg",
            () -> new com.projectzero.mobs.drake.WyrmEggBlock(com.projectzero.mobs.drake.WyrmKind.HAILWING));

    // ---- Mire Hydra Drowned Temple Blocks (§33d; art: tools/textures/sea_items.py) ----
    public static final RegistryObject<Block> HYDRA_BRAZIER = BLOCKS.register("hydra_brazier",
            com.projectzero.mobs.hydra.HydraBrazierBlock::new);
    public static final RegistryObject<Block> HYDRA_CAPSTONE = BLOCKS.register("hydra_capstone",
            com.projectzero.mobs.hydra.HydraCapstoneBlock::new);

    // ---- Train parts (art: tools/textures/train_parts.py). Station templates build carriages from them.
    public static final RegistryObject<Block> COACH_PANEL_TEAK = BLOCKS.register("coach_panel_teak",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(2.0F, 3.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> COACH_WINDOW = BLOCKS.register("coach_window",
            () -> new net.minecraft.world.level.block.TransparentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(0.6F).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));
    public static final RegistryObject<Block> TRAIN_BODY = BLOCKS.register("train_body",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> TRAIN_BODY_STRIPE = BLOCKS.register("train_body_stripe",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> TRAIN_WINDOW = BLOCKS.register("train_window",
            () -> new net.minecraft.world.level.block.TransparentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(0.6F).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));
    public static final RegistryObject<Block> COACH_SEAT = BLOCKS.register("coach_seat",
            () -> new com.projectzero.transport.block.TrainPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(1.5F).sound(SoundType.WOOL).noOcclusion(), com.projectzero.transport.block.TrainPartBlock.Kind.PLUSH_SEAT));
    public static final RegistryObject<Block> TRAIN_SEAT = BLOCKS.register("train_seat",
            () -> new com.projectzero.transport.block.TrainPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .strength(1.5F).sound(SoundType.WOOL).noOcclusion(), com.projectzero.transport.block.TrainPartBlock.Kind.SEAT));
    public static final RegistryObject<Block> COACH_TABLE = BLOCKS.register("coach_table",
            () -> new com.projectzero.transport.block.TrainPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(1.5F).sound(SoundType.WOOD).noOcclusion(), com.projectzero.transport.block.TrainPartBlock.Kind.TABLE));
    public static final RegistryObject<Block> LUGGAGE_RACK = BLOCKS.register("luggage_rack",
            () -> new com.projectzero.transport.block.TrainPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(1.5F).sound(SoundType.METAL).noOcclusion(), com.projectzero.transport.block.TrainPartBlock.Kind.RACK));
    public static final RegistryObject<Block> TRAIN_CORD = BLOCKS.register("train_cord",
            () -> new com.projectzero.transport.block.TrainCordBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(0.5F).sound(SoundType.WOOL).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> TRAIN_CEILING_LIGHT = BLOCKS.register("train_ceiling_light",
            () -> new com.projectzero.transport.block.TrainPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(1.0F).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 14),
                    com.projectzero.transport.block.TrainPartBlock.Kind.CEILING_LIGHT));
    public static final RegistryObject<Block> TRAIN_BOGIE = BLOCKS.register("train_bogie",
            () -> new com.projectzero.transport.block.TrainPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(4.0F, 6.0F).sound(SoundType.METAL).noOcclusion(), com.projectzero.transport.block.TrainPartBlock.Kind.BOGIE));
    public static final RegistryObject<Block> LOCO_WHEEL = BLOCKS.register("loco_wheel",
            () -> new com.projectzero.transport.block.LocoWheelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(4.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> EMU_FRONT_AZURE = BLOCKS.register("emu_front_azure",
            () -> new com.projectzero.transport.block.TrainFrontBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .lightLevel(com.projectzero.transport.block.TrainFrontBlock::light), false));
    public static final RegistryObject<Block> EMU_FRONT_EMBER = BLOCKS.register("emu_front_ember",
            () -> new com.projectzero.transport.block.TrainFrontBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .lightLevel(com.projectzero.transport.block.TrainFrontBlock::light), false));
    public static final RegistryObject<Block> LOCO_FRONT = BLOCKS.register("loco_front",
            () -> new com.projectzero.transport.block.TrainFrontBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .lightLevel(com.projectzero.transport.block.TrainFrontBlock::light), true));
    public static final RegistryObject<Block> EMU_CAB = BLOCKS.register("emu_cab",
            () -> new com.projectzero.transport.block.TrainControlsBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false), false));
    public static final RegistryObject<Block> LOCO_CAB = BLOCKS.register("loco_cab",
            () -> new com.projectzero.transport.block.TrainControlsBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false), true));
    public static final RegistryObject<Block> DRIVER_SEAT = BLOCKS.register("driver_seat",
            () -> new com.projectzero.transport.block.TrainPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .strength(1.5F).sound(SoundType.WOOL).noOcclusion(), com.projectzero.transport.block.TrainPartBlock.Kind.DRIVER_SEAT));
    public static final RegistryObject<Block> TRAIN_SLIDING_DOOR = BLOCKS.register("train_sliding_door",
            () -> new com.projectzero.transport.block.TrainSlidingDoorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(3.0F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));

    private static RegistryObject<Block> registerBoundStone(String name, MapColor color, SoundType sound) {
        return BLOCKS.register(name, () -> new com.projectzero.instance.BoundStoneBlock(
                BlockBehaviour.Properties.of()
                        .mapColor(color)
                        .strength(-1.0F, 3600000.0F)
                        .noLootTable()
                        .sound(sound)
                        .pushReaction(PushReaction.BLOCK)));
    }

    private static BlockBehaviour.Properties crystalProperties(int light) {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_BLUE)
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .lightLevel(state -> light)
                .sound(SoundType.AMETHYST)
                .pushReaction(PushReaction.BLOCK);
    }
}
