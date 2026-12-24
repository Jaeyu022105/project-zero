package com.projectzero.den;

import com.projectzero.ProjectZero;
import com.projectzero.den.block.*;
import com.projectzero.materials.MaterialItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Blocks, monster parts and spawn eggs of the den gates (DESIGN-DOCUMENT §9d and §9e), with their creative
 * tab. Textures, models and data: tools/textures/den_blocks.py and den_blocks_2.py.
 */
public final class DenBlocks {
    private DenBlocks() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ProjectZero.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ProjectZero.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ProjectZero.MOD_ID);
    private static final List<RegistryObject<Item>> SHOWN = new ArrayList<>();

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }

    private static BlockBehaviour.Properties of(MapColor color, float strength, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength).sound(sound);
    }

    // ---------------------------------------------------------------- Amber Nest
    public static final RegistryObject<Block> CHEWED_EARTH = block("chewed_earth", () -> new Block(of(MapColor.DIRT, 0.9F, SoundType.PACKED_MUD)));
    public static final RegistryObject<Block> BROOD_COMB = block("brood_comb", () -> new Block(of(MapColor.COLOR_ORANGE, 0.6F, SoundType.CORAL_BLOCK)));
    public static final RegistryObject<Block> NEST_AMBER = block("nest_amber", () -> new Block(of(MapColor.GOLD, 1.0F, SoundType.AMETHYST).lightLevel(s -> 13)));
    public static final RegistryObject<Block> NEST_RESIN = block("nest_resin", () -> new FloorPatchBlock(
            of(MapColor.COLOR_ORANGE, 0.2F, SoundType.HONEY_BLOCK).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), true));
    public static final RegistryObject<Block> BROOD_EGG = block("brood_egg", () -> new BroodEggBlock(
            of(MapColor.SAND, 0.4F, SoundType.SLIME_BLOCK).noOcclusion().lightLevel(s -> 4).pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Pale Hollow
    public static final RegistryObject<Block> WEBBED_STONE = block("webbed_stone", () -> new Block(of(MapColor.DEEPSLATE, 1.6F, SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SILK_BALE = block("silk_bale", () -> new Block(of(MapColor.WOOL, 0.8F, SoundType.WOOL)));
    public static final RegistryObject<Block> GLOW_SILK = block("glow_silk", () -> new Block(of(MapColor.COLOR_LIGHT_BLUE, 0.8F, SoundType.WOOL).lightLevel(s -> 13)));
    public static final RegistryObject<Block> SILK_COCOON = block("silk_cocoon", () -> new SilkCocoonBlock(of(MapColor.WOOL, 0.6F, SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> SILK_DRAPE = block("silk_drape", () -> new SilkDrapeBlock(
            of(MapColor.WOOL, 0.1F, SoundType.WOOL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Serpent Mire
    public static final RegistryObject<Block> COIL_STONE = block("coil_stone", () -> new Block(of(MapColor.WARPED_NYLIUM, 1.6F, SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> COIL_CARVING = block("coil_carving", () -> new Block(of(MapColor.WARPED_NYLIUM, 1.6F, SoundType.DEEPSLATE_BRICKS)
            .requiresCorrectToolForDrops().lightLevel(s -> 5)));
    public static final RegistryObject<Block> MIRE_LAMP = block("mire_lamp", () -> new Block(of(MapColor.EMERALD, 0.5F, SoundType.GLASS).lightLevel(s -> 14)));
    public static final RegistryObject<Block> SHED_SKIN = block("shed_skin", () -> new FloorPatchBlock(
            of(MapColor.SAND, 0.1F, SoundType.AZALEA_LEAVES).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), false));
    public static final RegistryObject<Block> SERPENT_IDOL = block("serpent_idol", () -> new SerpentIdolBlock(
            of(MapColor.COLOR_BROWN, 2.0F, SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 6)));

    // ---------------------------------------------------------------- Orc Warhold
    public static final RegistryObject<Block> PALISADE = block("palisade", () -> new PalisadeBlock(of(MapColor.PODZOL, 2.0F, SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> HIDE_WALL = block("hide_wall", () -> new Block(of(MapColor.COLOR_BROWN, 0.8F, SoundType.WOOL)));
    public static final RegistryObject<Block> WAR_BRAZIER = block("war_brazier", () -> new WarBrazierBlock(
            of(MapColor.METAL, 2.0F, SoundType.LANTERN).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 15)));
    public static final RegistryObject<Block> WAR_DRUM = block("war_drum", () -> new WarDrumBlock(of(MapColor.COLOR_RED, 1.5F, SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> WAR_BANNER = block("war_banner", () -> new WarBannerBlock(
            of(MapColor.COLOR_RED, 0.5F, SoundType.WOOL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Drafted Halls (this and the next three: §9e, tools/textures/den_blocks_2.py)
    public static final RegistryObject<Block> DRAFT_STONE = block("draft_stone", () -> new Block(of(MapColor.COLOR_LIGHT_GRAY, 1.6F, SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> DRAFT_TILE = block("draft_tile", () -> new Block(of(MapColor.COLOR_LIGHT_GRAY, 1.6F, SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CHALK_TILE = block("chalk_tile", () -> new Block(of(MapColor.COLOR_BLUE, 1.6F, SoundType.DEEPSLATE_TILES)
            .requiresCorrectToolForDrops().lightLevel(s -> 9)));
    public static final RegistryObject<Block> PLAN_LAMP = block("plan_lamp", () -> new Block(of(MapColor.COLOR_LIGHT_BLUE, 0.5F, SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> SPIKE_TRAP = block("spike_trap", () -> new SpikeTrapBlock(of(MapColor.METAL, 2.0F, SoundType.METAL).requiresCorrectToolForDrops()));
    public static final RegistryObject<TripTileBlock> TRIP_TILE = block("trip_tile", () -> new TripTileBlock(of(MapColor.COLOR_LIGHT_GRAY, 1.6F, SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> DART_WALL = block("dart_wall", () -> new DartWallBlock(of(MapColor.COLOR_LIGHT_GRAY, 2.0F, SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> DRAWN_WALL = block("drawn_wall", () -> new DrawnWallBlock(
            of(MapColor.COLOR_LIGHT_BLUE, 0.5F, SoundType.GLASS).noOcclusion().lightLevel(s -> 7).pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Relic Tomb
    public static final RegistryObject<Block> BURIAL_STONE = block("burial_stone", () -> new Block(of(MapColor.COLOR_CYAN, 1.8F, SoundType.POLISHED_DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> GILT_RELIEF = block("gilt_relief", () -> new Block(of(MapColor.GOLD, 1.8F, SoundType.COPPER).requiresCorrectToolForDrops().lightLevel(s -> 3)));
    public static final RegistryObject<Block> VOTIVE_LAMP = block("votive_lamp", () -> new Block(of(MapColor.GOLD, 0.5F, SoundType.LANTERN).lightLevel(s -> 15)));
    public static final RegistryObject<Block> BURIAL_URN = block("burial_urn", () -> new BurialUrnBlock(
            of(MapColor.TERRACOTTA_ORANGE, 0.2F, SoundType.DECORATED_POT).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> RELIC_PEDESTAL = block("relic_pedestal", () -> new RelicPedestalBlock(
            of(MapColor.GOLD, 2.5F, SoundType.POLISHED_DEEPSLATE).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> s.getValue(RelicPedestalBlock.TAKEN) ? 0 : 11)));

    // ---------------------------------------------------------------- Last Playhouse
    public static final RegistryObject<Block> STAGE_BOARDS = block("stage_boards", () -> new Block(of(MapColor.WOOD, 1.5F, SoundType.WOOD)));
    public static final RegistryObject<Block> VELVET_DRAPE = block("velvet_drape", () -> new Block(of(MapColor.COLOR_RED, 0.8F, SoundType.WOOL)));
    public static final RegistryObject<Block> PLAYHOUSE_PANEL = block("playhouse_panel", () -> new Block(of(MapColor.COLOR_GREEN, 1.5F, SoundType.WOOD)));
    public static final RegistryObject<Block> LIMELIGHT = block("limelight", () -> new Block(of(MapColor.SAND, 0.5F, SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> FOOTLIGHT = block("footlight", () -> new FacingBlock(
            of(MapColor.GOLD, 0.8F, SoundType.LANTERN).noOcclusion().lightLevel(s -> 13), Block.box(2, 0, 4, 14, 9, 12), true));
    public static final RegistryObject<Block> THEATRE_SEAT = block("theatre_seat", () -> new FacingBlock(
            of(MapColor.COLOR_RED, 0.8F, SoundType.WOOD).noOcclusion(), Block.box(0, 0, 1, 16, 9, 15), false));
    public static final RegistryObject<Block> HUNG_PUPPET = block("hung_puppet", () -> new ShapedBlock(
            of(MapColor.WOOD, 0.4F, SoundType.SCAFFOLDING).noCollission().noOcclusion(), Block.box(4, 0, 5, 14, 16, 11)));

    // ---------------------------------------------------------------- Swallowed Deep
    public static final RegistryObject<Block> GULLET_FLESH = block("gullet_flesh", () -> new Block(of(MapColor.CRIMSON_HYPHAE, 1.0F, SoundType.SLIME_BLOCK)));
    public static final RegistryObject<Block> PULSE_VEIN = block("pulse_vein", () -> new Block(of(MapColor.COLOR_RED, 1.0F, SoundType.SLIME_BLOCK).lightLevel(s -> 9)));
    public static final RegistryObject<Block> RIB_BONE = block("rib_bone", () -> new RotatedPillarBlock(of(MapColor.SAND, 2.0F, SoundType.BONE_BLOCK).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> BILE_SAC = block("bile_sac", () -> new Block(of(MapColor.COLOR_YELLOW, 0.6F, SoundType.HONEY_BLOCK).lightLevel(s -> 14)));
    public static final RegistryObject<Block> BILE_POOL = block("bile_pool", () -> new BilePoolBlock(
            of(MapColor.COLOR_LIGHT_GREEN, 0.2F, SoundType.HONEY_BLOCK).noCollission().noOcclusion().lightLevel(s -> 6).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> VILLI = block("villi", () -> new FloorPatchBlock(
            of(MapColor.CRIMSON_HYPHAE, 0.1F, SoundType.SLIME_BLOCK).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), false, 13));

    // ---------------------------------------------------------------- Lost Line (this and the next three: §9f, tools/textures/den_blocks_3.py)
    public static final RegistryObject<Block> STAINED_TILE = block("stained_tile", () -> new Block(
            of(MapColor.TERRACOTTA_WHITE, 1.5F, SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> PLATFORM_CONCRETE = block("platform_concrete", () -> new Block(
            of(MapColor.STONE, 1.6F, SoundType.STONE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> TUBE_LAMP = block("tube_lamp", () -> new Block(
            of(MapColor.SNOW, 0.5F, SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> GHOST_RAIL = block("ghost_rail", () -> new GhostRailBlock(
            of(MapColor.METAL, 1.8F, SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> s.getValue(GhostRailBlock.LIT) ? 10 : 0)));
    public static final RegistryObject<Block> SIGNAL_LAMP = block("signal_lamp", () -> new SignalLampBlock(
            of(MapColor.METAL, 1.5F, SoundType.LANTERN).noOcclusion().lightLevel(s -> 9)));
    public static final RegistryObject<Block> HANGING_STRAP = block("hanging_strap", () -> new ShapedBlock(
            of(MapColor.COLOR_LIGHT_GRAY, 0.4F, SoundType.CHAIN).noCollission().noOcclusion(), Block.box(6, 0, 0, 10, 16, 16)));
    public static final RegistryObject<Block> ROUTE_MAP = block("route_map", () -> new FacingBlock(
            of(MapColor.TERRACOTTA_WHITE, 1.5F, SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops().lightLevel(s -> 6), Block.box(0, 0, 0, 16, 16, 16), true));
    public static final RegistryObject<Block> HOLLOW_CARRIAGE = block("hollow_carriage", () -> new FacingBlock(
            of(MapColor.COLOR_CYAN, 1.2F, SoundType.COPPER).noOcclusion().lightLevel(s -> 7), Block.box(1, 0, 1, 15, 15, 15), true));

    // ---------------------------------------------------------------- Cold Foundry
    public static final RegistryObject<Block> SOOT_BRICK = block("soot_brick", () -> new Block(
            of(MapColor.COLOR_BLACK, 1.8F, SoundType.NETHER_BRICKS).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CAST_PLATE = block("cast_plate", () -> new Block(
            of(MapColor.METAL, 2.2F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> VAT_LAMP = block("vat_lamp", () -> new Block(
            of(MapColor.COLOR_ORANGE, 0.8F, SoundType.LANTERN).lightLevel(s -> 15)));
    public static final RegistryObject<Block> STEAM_VENT = block("steam_vent", () -> new SteamVentBlock(
            of(MapColor.METAL, 2.0F, SoundType.COPPER_GRATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> QUENCH_TROUGH = block("quench_trough", () -> new QuenchTroughBlock(
            of(MapColor.WATER, 1.5F, SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> TEMPER_ANVIL = block("temper_anvil", () -> new TemperAnvilBlock(
            of(MapColor.METAL, 3.0F, SoundType.ANVIL).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> s.getValue(TemperAnvilBlock.HOT) ? 12 : 0)));
    public static final RegistryObject<Block> BLADE_RACK = block("blade_rack", () -> new FacingBlock(
            of(MapColor.WOOD, 1.0F, SoundType.WOOD).noOcclusion(), Block.box(0, 0, 4, 16, 16, 12), true));
    public static final RegistryObject<Block> HUNG_BLADE = block("hung_blade", () -> new ShapedBlock(
            of(MapColor.METAL, 0.6F, SoundType.CHAIN).noCollission().noOcclusion(), Block.box(5, 0, 5, 11, 16, 11)));

    // ---------------------------------------------------------------- Ledger Court
    public static final RegistryObject<Block> COURT_LACQUER = block("court_lacquer", () -> new Block(
            of(MapColor.TERRACOTTA_BLACK, 1.6F, SoundType.CHERRY_WOOD)));
    public static final RegistryObject<Block> COURT_LATTICE = block("court_lattice", () -> new Block(
            of(MapColor.COLOR_RED, 1.0F, SoundType.BAMBOO_WOOD)));
    public static final RegistryObject<Block> COURT_FLAG = block("court_flag", () -> new Block(
            of(MapColor.COLOR_GRAY, 1.7F, SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> HANJI_LANTERN = block("hanji_lantern", () -> new Block(
            of(MapColor.SAND, 0.5F, SoundType.WOOL).lightLevel(s -> 15)));
    public static final RegistryObject<Block> NAME_BELL = block("name_bell", () -> new NameBellBlock(
            of(MapColor.COLOR_GREEN, 2.5F, SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5)));
    public static final RegistryObject<Block> LEDGER_DESK = block("ledger_desk", () -> new FacingBlock(
            of(MapColor.TERRACOTTA_BLACK, 1.2F, SoundType.CHERRY_WOOD).noOcclusion(), Block.box(0, 0, 2, 16, 15, 14), true));
    public static final RegistryObject<Block> SPIDER_LILY = block("spider_lily", () -> new FloorPatchBlock(
            of(MapColor.COLOR_RED, 0.0F, SoundType.GRASS).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY).lightLevel(s -> 3), false, 14));
    public static final RegistryObject<Block> NAME_SLIP = block("name_slip", () -> new FloorPatchBlock(
            of(MapColor.SAND, 0.0F, SoundType.AZALEA_LEAVES).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), false, 12));

    // ---------------------------------------------------------------- Watching Stage
    public static final RegistryObject<Block> NIGHT_STONE = block("night_stone", () -> new Block(
            of(MapColor.COLOR_BLUE, 1.9F, SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> VERSE_MARBLE = block("verse_marble", () -> new Block(
            of(MapColor.QUARTZ, 1.8F, SoundType.CALCITE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> STAR_LAMP = block("star_lamp", () -> new Block(
            of(MapColor.GOLD, 0.5F, SoundType.AMETHYST).lightLevel(s -> 15)));
    public static final RegistryObject<Block> SKY_PANE = block("sky_pane", () -> new TransparentBlock(
            of(MapColor.COLOR_PURPLE, 0.5F, SoundType.GLASS).noOcclusion().lightLevel(s -> 4)
                    .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Block> WATCHER_EYE = block("watcher_eye", () -> new Block(
            of(MapColor.COLOR_BLUE, 1.9F, SoundType.SCULK_CATALYST).requiresCorrectToolForDrops().lightLevel(s -> 8)));
    public static final RegistryObject<Block> FAVOR_PLATE = block("favor_plate", () -> new FavorPlateBlock(
            of(MapColor.GOLD, 1.8F, SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(s -> s.getValue(FavorPlateBlock.LIT) ? 13 : 0)));
    public static final RegistryObject<Block> STAR_CLUSTER = block("star_cluster", () -> new FloorPatchBlock(
            of(MapColor.GOLD, 0.0F, SoundType.AMETHYST_CLUSTER).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY).lightLevel(s -> 8), false, 13));
    public static final RegistryObject<Block> ORRERY = block("orrery", () -> new ShapedBlock(
            of(MapColor.GOLD, 1.5F, SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 9), Block.box(1, 0, 1, 15, 16, 15)));

    // ---------------------------------------------------------------- Hoarfrost Hold (this and the next: §9g, tools/textures/den_blocks_4.py)
    public static final RegistryObject<Block> RIME_STONE = block("rime_stone", () -> new Block(
            of(MapColor.ICE, 1.8F, SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> HOAR_BARK = block("hoar_bark", () -> new Block(
            of(MapColor.SNOW, 1.8F, SoundType.WOOD)));
    public static final RegistryObject<Block> RIME_TILE = block("rime_tile", () -> new Block(
            of(MapColor.ICE, 1.6F, SoundType.CALCITE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> AURORA_ICE = block("aurora_ice", () -> new Block(
            of(MapColor.EMERALD, 0.6F, SoundType.GLASS).lightLevel(s -> 14)));
    public static final RegistryObject<Block> THAW_BRAZIER = block("thaw_brazier", () -> new ThawBrazierBlock(
            of(MapColor.METAL, 2.0F, SoundType.LANTERN).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> s.getValue(ThawBrazierBlock.LIT) ? 15 : 0)));
    public static final RegistryObject<Block> ICICLE_FRINGE = block("icicle_fringe", () -> new ShapedBlock(
            of(MapColor.ICE, 0.2F, SoundType.GLASS).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), Block.box(2, 3, 2, 14, 16, 14)));
    public static final RegistryObject<Block> FROST_FERN = block("frost_fern", () -> new FloorPatchBlock(
            of(MapColor.SNOW, 0.0F, SoundType.GLASS).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), false, 13));

    // ---------------------------------------------------------------- Vacant Throne
    public static final RegistryObject<Block> VIGIL_STONE = block("vigil_stone", () -> new Block(
            of(MapColor.TERRACOTTA_BLACK, 2.0F, SoundType.POLISHED_DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> OATH_TILE = block("oath_tile", () -> new Block(
            of(MapColor.TERRACOTTA_RED, 1.8F, SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> VIGIL_LAMP = block("vigil_lamp", () -> new Block(
            of(MapColor.GOLD, 0.8F, SoundType.LANTERN).requiresCorrectToolForDrops().lightLevel(s -> 15)));
    public static final RegistryObject<Block> TORN_STANDARD = block("torn_standard", () -> new FacingBlock(
            of(MapColor.COLOR_RED, 0.4F, SoundType.WOOL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), Block.box(0, 0, 6, 16, 16, 10), true));
    public static final RegistryObject<Block> EMPTY_ARMOR = block("empty_armor", () -> new FacingBlock(
            of(MapColor.METAL, 1.5F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion(), Block.box(2, 0, 3, 14, 16, 13), true));
    public static final RegistryObject<Block> VACANT_THRONE = block("vacant_throne", () -> new FacingBlock(
            of(MapColor.TERRACOTTA_BLACK, 2.5F, SoundType.POLISHED_DEEPSLATE).requiresCorrectToolForDrops().noOcclusion(), Block.box(0, 0, 0, 16, 11, 16), true));
    public static final RegistryObject<Block> OATH_SWORD = block("oath_sword", () -> new OathSwordBlock(
            of(MapColor.METAL, 2.5F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> s.getValue(OathSwordBlock.LIT) ? 11 : 0)));

    // ---------------------------------------------------------------- the Pyrehold (§9h, tools/textures/den_blocks_5.py)
    public static final RegistryObject<Block> PYRE_BRICK = block("pyre_brick", () -> new Block(
            of(MapColor.TERRACOTTA_BROWN, 2.0F, SoundType.NETHER_BRICKS).requiresCorrectToolForDrops().lightLevel(s -> 3)));
    public static final RegistryObject<Block> PYRE_TILE = block("pyre_tile", () -> new Block(
            of(MapColor.TERRACOTTA_BLACK, 1.8F, SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> BRAND_LAMP = block("brand_lamp", () -> new Block(
            of(MapColor.COLOR_ORANGE, 1.0F, SoundType.LANTERN).requiresCorrectToolForDrops().lightLevel(s -> 15)));
    public static final RegistryObject<Block> EMBER_PANE = block("ember_pane", () -> new Block(
            of(MapColor.COLOR_ORANGE, 0.6F, SoundType.GLASS).requiresCorrectToolForDrops().lightLevel(s -> 11)));
    public static final RegistryObject<Block> TOLL_BARS = block("toll_bars", () -> new TollBarsBlock(
            of(MapColor.METAL, 12.0F, SoundType.CHAIN).requiresCorrectToolForDrops().noOcclusion().explosionResistance(1200F)));
    public static final RegistryObject<Block> PYRE_BANNER = block("pyre_banner", () -> new FacingBlock(
            of(MapColor.COLOR_BLACK, 0.4F, SoundType.WOOL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), Block.box(0, 0, 6, 16, 16, 10), true));
    public static final RegistryObject<Block> DEBTOR_CAGE = block("debtor_cage", () -> new ShapedBlock(
            of(MapColor.METAL, 1.5F, SoundType.CHAIN).requiresCorrectToolForDrops().noOcclusion(), Block.box(2, 0, 2, 14, 16, 14)));
    public static final RegistryObject<Block> HORN_CANDELABRA = block("horn_candelabra", () -> new FacingBlock(
            of(MapColor.GOLD, 1.2F, SoundType.BONE_BLOCK).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 14), Block.box(3, 0, 3, 13, 16, 13), true));
    public static final RegistryObject<Block> PYRE_THRONE = block("pyre_throne", () -> new FacingBlock(
            of(MapColor.TERRACOTTA_BLACK, 2.5F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 7), Block.box(0, 0, 0, 16, 11, 16), true));

    // ---------------------------------------------------------------- the Reckoning Ground (§24c, tools/textures/den_blocks_6.py)
    public static final RegistryObject<Block> TALLY_STONE = block("tally_stone", () -> new Block(
            of(MapColor.SAND, 1.0F, SoundType.STONE).requiresCorrectToolForDrops().lightLevel(s -> 8)));

    // ---------------------------------------------------------------- what the monsters leave
    public static final RegistryObject<Item> AMBERJAW_PLATE = part("amberjaw_plate");
    public static final RegistryObject<Item> ACID_GLAND = part("acid_gland");
    public static final RegistryObject<Item> QUEEN_AMBER = part("queen_amber");
    public static final RegistryObject<Item> HEIR_BLADE = part("heir_blade");
    public static final RegistryObject<Item> STALKER_EYE = part("stalker_eye");
    public static final RegistryObject<Item> PALE_SILK = part("pale_silk");
    public static final RegistryObject<Item> ADDER_FANG = part("adder_fang");
    public static final RegistryObject<Item> RING_SCALE = part("ring_scale");
    public static final RegistryObject<Item> DRUM_HIDE = part("drum_hide");
    public static final RegistryObject<Item> HIGHCALLER_HORN = part("highcaller_horn");
    public static final RegistryObject<Item> DRAFT_BRASS = part("draft_brass");
    public static final RegistryObject<Item> DRAFTERS_COMPASS = part("drafters_compass");
    public static final RegistryObject<Item> GILT_SHARD = part("gilt_shard");
    public static final RegistryObject<Item> KINGS_SEAL = part("kings_seal");
    public static final RegistryObject<Item> PUPPET_STRING = part("puppet_string");
    public static final RegistryObject<Item> MAESTRA_MASK = part("maestra_mask");
    public static final RegistryObject<Item> PALE_JELLY = part("pale_jelly");
    public static final RegistryObject<Item> HEART_VALVE = part("heart_valve");
    public static final RegistryObject<Item> TORN_TICKET = part("torn_ticket");
    public static final RegistryObject<Item> CONDUCTOR_LAMP = part("conductor_lamp");
    public static final RegistryObject<Item> SPOILED_BLADE = part("spoiled_blade");
    public static final RegistryObject<Item> MASTER_HAMMERHEAD = part("master_hammerhead");
    public static final RegistryObject<Item> REAPER_TASSEL = part("reaper_tassel");
    public static final RegistryObject<Item> JUDGES_BRUSH = part("judges_brush");
    public static final RegistryObject<Item> STAR_THREAD = part("star_thread");
    public static final RegistryObject<Item> FALLEN_CROWN = part("fallen_crown");
    public static final RegistryObject<Item> RIME_ARROWHEAD = part("rime_arrowhead");
    public static final RegistryObject<Item> HOAR_CROWN = part("hoar_crown");
    public static final RegistryObject<Item> HOLLOW_SIGNET = part("hollow_signet");
    public static final RegistryObject<Item> CRIMSON_CREST = part("crimson_crest");
    public static final RegistryObject<Item> CINDER_HORN = part("cinder_horn");
    public static final RegistryObject<Item> TOLL_KEY = part("toll_key");
    public static final RegistryObject<Item> PYRE_CROWN = part("pyre_crown");

    static {
        egg("amberjaw_worker", DenEntities.AMBERJAW_WORKER, 0x6E3A24, 0xF0A030);
        egg("amberjaw_soldier", DenEntities.AMBERJAW_SOLDIER, 0x4A241C, 0xF0A030);
        egg("amberjaw_spitter", DenEntities.AMBERJAW_SPITTER, 0x6E3A24, 0xA8D84A);
        egg("amberjaw_drone", DenEntities.AMBERJAW_DRONE, 0x6E3A24, 0xF4E4B8);
        egg("ossara", DenEntities.OSSARA, 0x3C1A18, 0xFFC04A);
        egg("veyrax", DenEntities.VEYRAX, 0x241A20, 0xFFB040);
        egg("webstalker", DenEntities.WEBSTALKER, 0x4A4656, 0x4ABEA4);
        egg("velmira", DenEntities.VELMIRA, 0xD8D4DC, 0x4AAED8);
        egg("mire_adder", DenEntities.MIRE_ADDER, 0x4A5E34, 0xC8B048);
        egg("sythra", DenEntities.SYTHRA, 0x1E3A40, 0x48A8FF);
        egg("orc_drummer", DenEntities.ORC_DRUMMER, 0x5A6E44, 0x9A2A24);
        egg("urzhak", DenEntities.URZHAK, 0x4E6040, 0xFF8A2A);
        egg("plinthguard", DenEntities.PLINTHGUARD, 0x7C8494, 0x66B4FF);
        egg("calliper", DenEntities.CALLIPER, 0xC4984A, 0xA2AABA);
        egg("orvane", DenEntities.ORVANE, 0x223E80, 0xF4D280);
        egg("urnling", DenEntities.URNLING, 0xAA603E, 0x2C3C42);
        egg("gilt_warden", DenEntities.GILT_WARDEN, 0xD6A440, 0x26706E);
        egg("merrakhen", DenEntities.MERRAKHEN, 0x384C4E, 0xFFE084);
        egg("stringling", DenEntities.STRINGLING, 0xC4966A, 0x3A5C82);
        egg("understudy", DenEntities.UNDERSTUDY, 0x84182C, 0xECE6DE);
        egg("corvelle", DenEntities.CORVELLE, 0x26202C, 0xB01E2E);
        egg("palecell", DenEntities.PALECELL, 0xD6CEDE, 0x9268CE);
        egg("lashworm", DenEntities.LASHWORM, 0xB24A4A, 0xCEDC46);
        egg("ghorrum", DenEntities.GHORRUM, 0x742230, 0xFF925C);
        egg("strapling", DenEntities.STRAPLING, 0x5A6470, 0xC8B488);
        egg("cablegnaw", DenEntities.CABLEGNAW, 0x3A3430, 0x58B8E8);
        egg("halvorn", DenEntities.HALVORN, 0x1E2A3C, 0xF0C860);
        egg("slagling", DenEntities.SLAGLING, 0x4A3C38, 0xFF8A30);
        egg("spoilheap", DenEntities.SPOILHEAP, 0x7A7F88, 0xA0603C);
        egg("brondt", DenEntities.BRONDT, 0x6A4A38, 0xFF9A3C);
        egg("namebearer", DenEntities.NAMEBEARER, 0x16161C, 0x7ED0E0);
        egg("cudgelkin", DenEntities.CUDGELKIN, 0xB8483C, 0xE8C048);
        egg("haesol", DenEntities.HAESOL, 0xA8202A, 0xE6B84C);
        egg("starhusk", DenEntities.STARHUSK, 0x2A3060, 0xF4D890);
        egg("voidhound", DenEntities.VOIDHOUND, 0x181430, 0xA878F0);
        egg("aurelith", DenEntities.AURELITH, 0xE8E4F4, 0xF6CC60);
        egg("hoarkin_archer", DenEntities.HOARKIN_ARCHER, 0x3E4E64, 0xBFE6FF);
        egg("hoarkin_blade", DenEntities.HOARKIN_BLADE, 0x2C3444, 0x7FD0FF);
        egg("snowmaw", DenEntities.SNOWMAW, 0xE4EEF6, 0x5C86B4);
        egg("hravane", DenEntities.HRAVANE, 0xB8C2CC, 0x4CC4FF);
        egg("oath_hollow", DenEntities.OATH_HOLLOW, 0x5A5A6A, 0xD8D8E4);
        egg("pennant_hollow", DenEntities.PENNANT_HOLLOW, 0x6A6472, 0x8C2830);
        egg("caldrith", DenEntities.CALDRITH, 0x24202A, 0xB02A34);
        egg("cindling", DenEntities.CINDLING, 0x8E3A32, 0xFFAA3C);
        egg("pyre_bailiff", DenEntities.PYRE_BAILIFF, 0x5C4C5C, 0xBA8A3A);
        egg("pyre_cantor", DenEntities.PYRE_CANTOR, 0x2C2430, 0xE2D6C0);
        egg("tollkeeper", DenEntities.TOLLKEEPER, 0x8E3A32, 0x3E3A42);
        egg("izkarath", DenEntities.IZKARATH, 0x3A3040, 0xFF922A);
        egg("tallyback", DenEntities.TALLYBACK, 0x74583F, 0x5CE0FF);
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("den", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.projectzero.den"))
            .icon(() -> new ItemStack(BROOD_EGG.get()))
            .displayItems((params, out) -> SHOWN.forEach(i -> out.accept(i.get())))
            .build());

    private static <T extends Block> RegistryObject<T> block(String id, Supplier<T> make) {
        RegistryObject<T> made = BLOCKS.register(id, make);
        SHOWN.add(ITEMS.register(id, () -> new BlockItem(made.get(), new Item.Properties())));
        return made;
    }

    private static RegistryObject<Item> part(String id) {
        RegistryObject<Item> made = ITEMS.register(id, () -> new MaterialItem(new Item.Properties(), "tooltip.projectzero.source." + id));
        SHOWN.add(made);
        return made;
    }

    private static void egg(String id, Supplier<? extends EntityType<? extends Mob>> type, int shell, int spots) {
        SHOWN.add(ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, shell, spots, new Item.Properties())));
    }
}
