package com.projectzero.registry;

import com.projectzero.ProjectZero;
import com.projectzero.awakening.AwakeningShardItem;
import com.projectzero.awakening.ShardVesselItem;
import com.projectzero.equipment.AccessoryItem;
import com.projectzero.equipment.AccessorySlotType;
import com.projectzero.equipment.BackpackItem;
import com.projectzero.skills.SkillbookItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ProjectZero.MOD_ID);

    public static final RegistryObject<Item> AWAKENING_STONE = ITEMS.register("awakening_stone",
            () -> new BlockItem(ModBlocks.AWAKENING_STONE.get(), new Item.Properties().rarity(Rarity.EPIC)));

    /** Consumed by an Awakening Stone to reroll a job. Only gate bosses drop it (DESIGN-DOCUMENT.md §6). */
    public static final RegistryObject<Item> AWAKENING_SHARD = ITEMS.register("awakening_shard",
            () -> new AwakeningShardItem(new Item.Properties().rarity(Rarity.EPIC)));

    /** Holds one Awakening Shard and diverts half of kill XP into charging it. Icon fills by tier. */
    public static final RegistryObject<Item> SHARD_VESSEL = ITEMS.register("shard_vessel",
            () -> new ShardVesselItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    /** Teaches the skill stored in {@code projectzero:skill_id} when used. */
    public static final RegistryObject<Item> SKILLBOOK = ITEMS.register("skillbook",
            () -> new SkillbookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> AWAKENING_CRYSTAL = ITEMS.register("awakening_crystal",
            () -> new BlockItem(ModBlocks.AWAKENING_CRYSTAL.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> AWAKENING_CORE = ITEMS.register("awakening_core",
            () -> new BlockItem(ModBlocks.AWAKENING_CORE.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> AWAKENING_CRYSTAL_DEEP = ITEMS.register("awakening_crystal_deep",
            () -> new BlockItem(ModBlocks.AWAKENING_CRYSTAL_DEEP.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> AWAKENING_CLUSTER = ITEMS.register("awakening_cluster",
            () -> new BlockItem(ModBlocks.AWAKENING_CLUSTER.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> GATE_PORTAL = ITEMS.register("gate_portal",
            () -> new BlockItem(ModBlocks.GATE_PORTAL.get(), new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MANA_CRYSTAL_BLOCK = ITEMS.register("mana_crystal",
            () -> new BlockItem(ModBlocks.MANA_CRYSTAL.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    /** Mined from dungeon walls. TODO(gemini): uses (vessel fuel, crafting, trade). */
    public static final RegistryObject<Item> MANA_CRYSTAL_SHARD = ITEMS.register("mana_crystal_shard",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    /** Resets a companion's spent stat points when used from its roster screen. TODO(claude-art). */
    public static final RegistryObject<Item> BOND_CRYSTAL = ITEMS.register("bond_crystal",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> BLOOD_FIBRE = ITEMS.register("blood_fibre",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> MANA_GLASS_MIX = ITEMS.register("mana_glass_mix",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> SALT = ITEMS.register("salt",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BRINE_REED = ITEMS.register("brine_reed",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PINK_LOTUS = ITEMS.register("pink_lotus",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<BackpackItem> LEATHER_SATCHEL = ITEMS.register("leather_satchel",
            () -> new BackpackItem(9, new Item.Properties().rarity(Rarity.COMMON)));
    public static final RegistryObject<BackpackItem> HUNTERS_PACK = ITEMS.register("hunters_pack",
            () -> new BackpackItem(18, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<BackpackItem> RANK_PACK = ITEMS.register("rank_pack",
            () -> new BackpackItem(27, new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> WAYPOINT_STONE = ITEMS.register("waypoint_stone",
            () -> new com.projectzero.waypoints.WaypointStoneItem(ModBlocks.WAYPOINT_STONE.get(), new Item.Properties()));

    public static final RegistryObject<Item> REGIONAL_MAP = ITEMS.register("regional_map",
            () -> new com.projectzero.map.RegionalMapItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> HUNTERS_ROAD = ITEMS.register("hunters_road",
            com.projectzero.guide.HuntersRoadItem::new);

    public static final RegistryObject<Item> ASSOCIATION_DESK = ITEMS.register("association_desk",
            () -> new BlockItem(ModBlocks.ASSOCIATION_DESK.get(), new Item.Properties()));
    public static final RegistryObject<Item> HUNTER_LICENSE = ITEMS.register("hunter_license",
            () -> new com.projectzero.association.HunterLicenseItem(new Item.Properties().stacksTo(1)));

    // ---- Starter Accessories (icons + worn gauntlet layer done; see client/GauntletLayer) ----
    public static final RegistryObject<Item> IRON_GAUNTLETS = ITEMS.register("iron_gauntlets",
            () -> new AccessoryItem(AccessorySlotType.GAUNTLETS, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> COPPER_RING = ITEMS.register("copper_ring",
            () -> new AccessoryItem(AccessorySlotType.RING, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SILVER_RING = ITEMS.register("silver_ring",
            () -> new AccessoryItem(AccessorySlotType.RING, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GOLD_RING = ITEMS.register("gold_ring",
            () -> new AccessoryItem(AccessorySlotType.RING, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BONE_AMULET = ITEMS.register("bone_amulet",
            () -> new AccessoryItem(AccessorySlotType.AMULET, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> OBSIDIAN_EARRINGS = ITEMS.register("obsidian_earrings",
            () -> new AccessoryItem(AccessorySlotType.EARRINGS, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LEATHER_BELT = ITEMS.register("leather_belt",
            () -> new AccessoryItem(AccessorySlotType.BELT, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> HUNTER_CHARM = ITEMS.register("hunter_charm",
            () -> new AccessoryItem(AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MANA_CHARM = ITEMS.register("mana_charm",
            () -> new AccessoryItem(AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));

    // ---- Hunter Shields (DESIGN-DOCUMENT.md §12b; art from tools/textures/shields.py) ----
    public static final RegistryObject<Item> BUCKLER = ITEMS.register("buckler",
            () -> new com.projectzero.combat.HunterShieldItem(com.projectzero.combat.ShieldKind.BUCKLER, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ROUND_SHIELD = ITEMS.register("round_shield",
            () -> new com.projectzero.combat.HunterShieldItem(com.projectzero.combat.ShieldKind.ROUND, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KITE_SHIELD = ITEMS.register("kite_shield",
            () -> new com.projectzero.combat.HunterShieldItem(com.projectzero.combat.ShieldKind.KITE, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TOWER_SHIELD = ITEMS.register("tower_shield",
            () -> new com.projectzero.combat.HunterShieldItem(com.projectzero.combat.ShieldKind.TOWER, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    /** Creative/op item placing a Frontier Office Association building. */
    public static final RegistryObject<Item> ASSOCIATION_CHARTER = ITEMS.register("association_charter",
            () -> new com.projectzero.association.building.AssociationCharterItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> BOUNTY_BOARD = ITEMS.register("bounty_board",
            () -> new BlockItem(ModBlocks.BOUNTY_BOARD.get(), new Item.Properties()));

    public static final RegistryObject<Item> ASSOCIATION_SIGN = ITEMS.register("association_sign",
            () -> new BlockItem(ModBlocks.ASSOCIATION_SIGN.get(), new Item.Properties()));
    public static final RegistryObject<Item> RANKING_BOARD = ITEMS.register("ranking_board",
            () -> new BlockItem(ModBlocks.RANKING_BOARD.get(), new Item.Properties()));

    /** Paper notice pulled from a Bounty Board; stamped by the Quest Clerk to start a quest. */
    public static final RegistryObject<Item> BOUNTY_SLIP = ITEMS.register("bounty_slip",
            () -> new com.projectzero.association.board.BountySlipItem(new Item.Properties().stacksTo(1)));

    // ---- Association Staff Spawn Eggs ----
    public static final RegistryObject<Item> ASSOCIATION_RECEPTIONIST_SPAWN_EGG = ITEMS.register("association_receptionist_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_RECEPTIONIST, 0x1D4E6E, 0x3FD0FF, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_QUEST_CLERK_SPAWN_EGG = ITEMS.register("association_quest_clerk_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_QUEST_CLERK, 0x2F4F3E, 0xE5C158, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_APPRAISER_SPAWN_EGG = ITEMS.register("association_appraiser_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_APPRAISER, 0x5A3A28, 0xD4AF37, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_LOUNGE_HUNTER_SPAWN_EGG = ITEMS.register("association_lounge_hunter_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_LOUNGE_HUNTER, 0x3A3F4B, 0x9BB0C4, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_STOREKEEPER_SPAWN_EGG = ITEMS.register("association_storekeeper_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_STOREKEEPER, 0x2C4266, 0xEFE6D2, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_EXCHANGE_CLERK_SPAWN_EGG = ITEMS.register("association_exchange_clerk_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_EXCHANGE_CLERK, 0x233A3C, 0xC9A24F, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_BUTCHER_SPAWN_EGG = ITEMS.register("association_butcher_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_BUTCHER, 0x6A3A2A, 0xE6E2D8, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_TRAINER_SPAWN_EGG = ITEMS.register("association_trainer_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_TRAINER, 0x2C4266, 0x8A2F2A, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_BRIEFING_OFFICER_SPAWN_EGG = ITEMS.register("association_briefing_officer_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_BRIEFING_OFFICER, 0x17243B, 0xC8D4E0, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_ARCHIVIST_SPAWN_EGG = ITEMS.register("association_archivist_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_ARCHIVIST, 0x4A5264, 0x3FD0FF, new Item.Properties()));
    public static final RegistryObject<Item> ASSOCIATION_MASTER_SPAWN_EGG = ITEMS.register("association_master_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ASSOCIATION_MASTER, 0x17243B, 0xF0D88A, new Item.Properties()));

    // ---- Hunter's Association butchery ----
    public static final RegistryObject<Item> CARCASS_SLING = ITEMS.register("carcass_sling",
            () -> new com.projectzero.association.hall.CarcassSlingItem(new Item.Properties().durability(96)));
    public static final RegistryObject<Item> WRAPPED_CARCASS = ITEMS.register("wrapped_carcass",
            () -> new com.projectzero.association.hall.WrappedCarcassItem(new Item.Properties().stacksTo(8)));

    // ---- Hanging Mist Sect Post & Herbalist Pills ----
    public static final RegistryObject<Item> NAME_STONE = ITEMS.register("name_stone",
            () -> new BlockItem(ModBlocks.NAME_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SECT_POST = ITEMS.register("sect_post",
            () -> new BlockItem(ModBlocks.SECT_POST.get(), new Item.Properties()));
    public static final RegistryObject<Item> CLEAR_BREATH_PILL = ITEMS.register("clear_breath_pill",
            () -> new com.projectzero.sect.SectPillItem(com.projectzero.sect.SectPillItem.Kind.CLEAR_BREATH));
    public static final RegistryObject<Item> STEADY_ROOT_PILL = ITEMS.register("steady_root_pill",
            () -> new com.projectzero.sect.SectPillItem(com.projectzero.sect.SectPillItem.Kind.STEADY_ROOT));
    public static final RegistryObject<Item> LIGHT_BODY_PILL = ITEMS.register("light_body_pill",
            () -> new com.projectzero.sect.SectPillItem(com.projectzero.sect.SectPillItem.Kind.LIGHT_BODY));

    // ---- Affinity 2.0 Weapon Oils ----
    public static final RegistryObject<Item> SUN_OIL = ITEMS.register("sun_oil",
            () -> new com.projectzero.affinity.WeaponOilItem(com.projectzero.affinity.DamageTag.SUN));
    public static final RegistryObject<Item> FROST_OIL = ITEMS.register("frost_oil",
            () -> new com.projectzero.affinity.WeaponOilItem(com.projectzero.affinity.DamageTag.FROST));
    public static final RegistryObject<Item> BLIGHT_OIL = ITEMS.register("blight_oil",
            () -> new com.projectzero.affinity.WeaponOilItem(com.projectzero.affinity.DamageTag.BLIGHT));

    // ---- Lair Framework Structure Blocks (TODO(claude-art)) ----
    public static final RegistryObject<Item> LAIR_HEART = ITEMS.register("lair_heart",
            () -> new BlockItem(ModBlocks.LAIR_HEART.get(), new Item.Properties()));
    public static final RegistryObject<Item> LAIR_SEAL_MARKER = ITEMS.register("lair_seal_marker",
            () -> new BlockItem(ModBlocks.LAIR_SEAL_MARKER.get(), new Item.Properties()));

    // ---- Legendary items (our own designs, 2026-12-07) ----
    public static final RegistryObject<Item> LAKELIGHT = ITEMS.register("lakelight", com.projectzero.magic.legendary.LakelightItem::new);
    public static final RegistryObject<Item> THORNWAKE = ITEMS.register("thornwake", com.projectzero.magic.legendary.ThornwakeItem::new);
    public static final RegistryObject<Item> VOLLEY_CROWN = ITEMS.register("volley_crown", com.projectzero.magic.legendary.VolleyCrownItem::new);
    public static final RegistryObject<Item> STORMSPIRE = ITEMS.register("stormspire", com.projectzero.magic.legendary.StormspireItem::new);
    public static final RegistryObject<Item> MIRRORWALL = ITEMS.register("mirrorwall", com.projectzero.magic.legendary.MirrorwallItem::new);
    public static final RegistryObject<Item> DAWNLANCE = ITEMS.register("dawnlance", com.projectzero.magic.legendary.DawnlanceItem::new);
    public static final RegistryObject<Item> CONDENSED_RUIN_STAFF = ITEMS.register("condensed_ruin_staff", com.projectzero.magic.CondensedRuinStaffItem::new);
    public static final RegistryObject<Item> PACTBREAKER = ITEMS.register("pactbreaker", com.projectzero.magic.legendary.PactbreakerItem::new);

    // ---- Houzhan & Mist Macaque Drops ----
    public static final RegistryObject<Item> PILLARSTONE_STAFF = ITEMS.register("pillarstone_staff",
            com.projectzero.mobs.ape.PillarstoneStaffItem::new);
    public static final RegistryObject<Item> STONE_CIRCLET = ITEMS.register("stone_circlet",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FOUNDING_SCRIPTURE = ITEMS.register("founding_scripture",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> STOLEN_SECT_RELIC = ITEMS.register("stolen_sect_relic",
            () -> new Item(new Item.Properties().stacksTo(16)));

    // ---- Monk staffs and the broom (§22i: monks carry staffs and brooms, not tridents) ----
    public static final RegistryObject<Item> TRAINING_STAFF = ITEMS.register("training_staff",
            () -> new SwordItem(Tiers.WOOD, new Item.Properties().attributes(
                    SwordItem.createAttributes(Tiers.WOOD, 2, -2.6F))));
    public static final RegistryObject<Item> IRON_SHOD_STAFF = ITEMS.register("iron_shod_staff",
            () -> new SwordItem(Tiers.IRON, new Item.Properties().attributes(
                    SwordItem.createAttributes(Tiers.IRON, 2, -2.6F))));
    public static final RegistryObject<Item> BROOM = ITEMS.register("broom",
            () -> new SwordItem(Tiers.WOOD, new Item.Properties().attributes(
                    SwordItem.createAttributes(Tiers.WOOD, 0, -2.4F))));

    // ---- Spore Mother Lair Trophy ----
    public static final RegistryObject<Item> SPORE_CROWN = ITEMS.register("spore_crown",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));

    // ---- Orc War Camp & Chapter 4 Lair Trophies ----
    public static final RegistryObject<Item> CAMP_POST = ITEMS.register("camp_post",
            () -> new BlockItem(ModBlocks.CAMP_POST.get(), new Item.Properties()));
    public static final RegistryObject<Item> WARBOSS_TUSK_CHARM = ITEMS.register("warboss_tusk_charm",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MOSSBACK_HEARTWOOD = ITEMS.register("mossback_heartwood",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));

    // ---- Captain's War Horn (usable summon/ally buff crafted from captains_horn, TODO(claude-art)) ----
    public static final RegistryObject<Item> CAPTAINS_WAR_HORN = ITEMS.register("captains_war_horn",
            com.projectzero.mobs.hobgoblin.CaptainsWarHornItem::new);

    // ---- Hidden Ruin & Double-Dungeon Seal BlockItem (TODO(claude-art)) ----
    public static final RegistryObject<Item> HIDDEN_SEAL = ITEMS.register("hidden_seal",
            () -> new BlockItem(ModBlocks.HIDDEN_SEAL.get(), new Item.Properties()));

    // ---- Catalysts (MAGIC-COMBAT-PLAN §3a, §3a2) ----
    /** Apprentice wand: cheap, one hand, wand scale, off-hand free. */
    public static final RegistryObject<Item> APPRENTICE_WAND = ITEMS.register("apprentice_wand",
            () -> new com.projectzero.magic.CatalystItem(com.projectzero.magic.CatalystItem.Kind.WAND,
                    com.projectzero.magic.MagicRules.STARTER_WAND_POWER, new Item.Properties()));
    /** Apprentice mage staff: two hands, full scale. Not the monk's polearm staff. */
    public static final RegistryObject<Item> APPRENTICE_STAFF = ITEMS.register("apprentice_staff",
            () -> new com.projectzero.magic.CatalystItem(com.projectzero.magic.CatalystItem.Kind.STAFF,
                    com.projectzero.magic.MagicRules.STARTER_STAFF_POWER, new Item.Properties()));
    /** Off-hand foci for wands (MAGIC-COMBAT-PLAN §3a). */
    public static final RegistryObject<Item> APPRENTICE_TOME = ITEMS.register("apprentice_tome",
            () -> new com.projectzero.magic.FocusItem(com.projectzero.magic.FocusItem.Kind.TOME, new Item.Properties()));
    public static final RegistryObject<Item> APPRENTICE_ORB = ITEMS.register("apprentice_orb",
            () -> new com.projectzero.magic.FocusItem(com.projectzero.magic.FocusItem.Kind.ORB, new Item.Properties()));
    /** Catalyst cores: set the element of a catalyst's Strike. */
    public static final RegistryObject<Item> SUN_CORE_GEM = ITEMS.register("sun_core_gem",
            () -> new com.projectzero.magic.CoreGemItem(com.projectzero.magic.MagicElement.SUN, new Item.Properties()));
    public static final RegistryObject<Item> FROST_CORE_GEM = ITEMS.register("frost_core_gem",
            () -> new com.projectzero.magic.CoreGemItem(com.projectzero.magic.MagicElement.FROST, new Item.Properties()));
    public static final RegistryObject<Item> STORM_CORE_GEM = ITEMS.register("storm_core_gem",
            () -> new com.projectzero.magic.CoreGemItem(com.projectzero.magic.MagicElement.STORM, new Item.Properties()));
    public static final RegistryObject<Item> HEX_CORE_GEM = ITEMS.register("hex_core_gem",
            () -> new com.projectzero.magic.CoreGemItem(com.projectzero.magic.MagicElement.HEX, new Item.Properties()));
    public static final RegistryObject<Item> SOUL_CORE_GEM = ITEMS.register("soul_core_gem",
            () -> new com.projectzero.magic.CoreGemItem(com.projectzero.magic.MagicElement.SOUL, new Item.Properties()));
    public static final RegistryObject<Item> BLIGHT_CORE_GEM = ITEMS.register("blight_core_gem",
            () -> new com.projectzero.magic.CoreGemItem(com.projectzero.magic.MagicElement.BLIGHT, new Item.Properties()));
    public static final RegistryObject<Item> GEOMANCY_CORE_GEM = ITEMS.register("geomancy_core_gem",
            () -> new com.projectzero.magic.CoreGemItem(com.projectzero.magic.MagicElement.GEOMANCY, new Item.Properties()));

    // ---- Mage robes (MAGIC-COMBAT-PLAN §10h) ----
    public static final RegistryObject<Item> MAGE_HAT = ITEMS.register("mage_hat",
            () -> new com.projectzero.magic.armor.MageArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> MAGE_ROBE = ITEMS.register("mage_robe",
            () -> new com.projectzero.magic.armor.MageArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> MAGE_SKIRT = ITEMS.register("mage_skirt",
            () -> new com.projectzero.magic.armor.MageArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> MAGE_BOOTS = ITEMS.register("mage_boots",
            () -> new com.projectzero.magic.armor.MageArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS));
    public static final RegistryObject<Item> MAGE_MANTLE = ITEMS.register("mage_mantle",
            () -> new com.projectzero.magic.armor.MageGarbItem(com.projectzero.equipment.AccessorySlotType.MANTLE));
    public static final RegistryObject<Item> MAGE_CLOAK = ITEMS.register("mage_cloak",
            () -> new com.projectzero.magic.armor.MageGarbItem(com.projectzero.equipment.AccessorySlotType.CLOAK));
    /** School rune (element in a component): converts an Apprentice piece at the Runeloom. */
    public static final RegistryObject<Item> SCHOOL_RUNE = ITEMS.register("school_rune",
            () -> new com.projectzero.magic.armor.RuneItem(new Item.Properties()));
    public static final RegistryObject<Item> MANA_STITCH = ITEMS.register("mana_stitch", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SWIFTWEAVE_STITCH = ITEMS.register("swiftweave_stitch", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WARDTHREAD_STITCH = ITEMS.register("wardthread_stitch", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SCHOOL_STITCH = ITEMS.register("school_stitch",
            () -> new com.projectzero.magic.armor.RuneItem(new Item.Properties()));
    public static final RegistryObject<Item> UNPICKING_NEEDLE = ITEMS.register("unpicking_needle",
            () -> new Item(new Item.Properties().durability(32)));
    public static final RegistryObject<Item> RUNELOOM = ITEMS.register("runeloom",
            () -> new BlockItem(ModBlocks.RUNELOOM.get(), new Item.Properties()));
    public static final RegistryObject<Item> SKILL_WORKBENCH = ITEMS.register("skill_workbench",
            () -> new BlockItem(ModBlocks.SKILL_WORKBENCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRE_CHARTER = ITEMS.register("spire_charter",
            () -> new com.projectzero.magic.tower.SpireCharterItem(new Item.Properties().stacksTo(1)));

    // ---- Wyvern saddle, Wyvernhide armor, and bone weapons (§23f; TODO(claude-art)) ----
    public static final RegistryObject<Item> WYVERN_SADDLE = ITEMS.register("wyvern_saddle",
            com.projectzero.mobs.wyvern.WyvernSaddleItem::new);
    public static final RegistryObject<Item> WYVERNHIDE_HELMET = ITEMS.register("wyvernhide_helmet",
            () -> new com.projectzero.mobs.wyvern.WyvernhideArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> WYVERNHIDE_CHESTPLATE = ITEMS.register("wyvernhide_chestplate",
            () -> new com.projectzero.mobs.wyvern.WyvernhideArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> WYVERNHIDE_LEGGINGS = ITEMS.register("wyvernhide_leggings",
            () -> new com.projectzero.mobs.wyvern.WyvernhideArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> WYVERNHIDE_BOOTS = ITEMS.register("wyvernhide_boots",
            () -> new com.projectzero.mobs.wyvern.WyvernhideArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS));
    public static final RegistryObject<Item> WYVERN_BONE_SPEAR = ITEMS.register("wyvern_bone_spear",
            () -> new com.projectzero.mobs.wyvern.WyvernBoneWeaponItem(4, -2.5F, "tooltip.projectzero.wyvern_bone_spear"));
    public static final RegistryObject<Item> WYVERN_BONE_GREATSWORD = ITEMS.register("wyvern_bone_greatsword",
            () -> new com.projectzero.mobs.wyvern.WyvernBoneWeaponItem(7, -3.0F, "tooltip.projectzero.wyvern_bone_greatsword"));

    // ---- Wyrm Egg Items (§26d Task 3; TODO(claude-art) for dedicated per-kind egg icons) ----
    public static final RegistryObject<Item> GLOOMHOLLOW_WYVERN_EGG = ITEMS.register("gloomhollow_wyvern_egg",
            () -> new BlockItem(ModBlocks.GLOOMHOLLOW_WYVERN_EGG.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> REEDMIRE_WYVERN_EGG = ITEMS.register("reedmire_wyvern_egg",
            () -> new BlockItem(ModBlocks.REEDMIRE_WYVERN_EGG.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> RIMECREST_WYVERN_EGG = ITEMS.register("rimecrest_wyvern_egg",
            () -> new BlockItem(ModBlocks.RIMECREST_WYVERN_EGG.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> CRAGBACK_DRAKE_EGG = ITEMS.register("cragback_drake_egg",
            () -> new BlockItem(ModBlocks.CRAGBACK_DRAKE_EGG.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> CINDERHORN_DRAKE_EGG = ITEMS.register("cinderhorn_drake_egg",
            () -> new BlockItem(ModBlocks.CINDERHORN_DRAKE_EGG.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> STORMTHREAD_SERPENT_EGG = ITEMS.register("stormthread_serpent_egg",
            () -> new BlockItem(ModBlocks.STORMTHREAD_SERPENT_EGG.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> HAILWING_DRAKE_EGG = ITEMS.register("hailwing_drake_egg",
            () -> new BlockItem(ModBlocks.HAILWING_DRAKE_EGG.get(), new Item.Properties().stacksTo(16)));

    // ---- Sea Depths Air Items (§33a) ----
    // Icons and the helm's worn layer: tools/textures/sea_items.py.
    public static final RegistryObject<Item> TIDEGLASS_HELM = ITEMS.register("tideglass_helm",
            com.projectzero.sea.TideglassHelmItem::new);
    public static final RegistryObject<Item> EAR_WAX = ITEMS.register("ear_wax", com.projectzero.mobs.siren.EarWaxItem::new);
    public static final RegistryObject<Item> GILLROOT_DRAUGHT = ITEMS.register("gillroot_draught",
            com.projectzero.sea.GillrootDraughtItem::new);

    // ---- Mire Hydra Trophy & Arena Blocks (§33d) ----
    // elder_hydra_eye icon: tools/textures/sea_items.py.
    public static final RegistryObject<Item> ELDER_HYDRA_EYE = ITEMS.register("elder_hydra_eye",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> HYDRA_BRAZIER = ITEMS.register("hydra_brazier",
            () -> new BlockItem(ModBlocks.HYDRA_BRAZIER.get(), new Item.Properties()));
    public static final RegistryObject<Item> HYDRA_CAPSTONE = ITEMS.register("hydra_capstone",
            () -> new BlockItem(ModBlocks.HYDRA_CAPSTONE.get(), new Item.Properties()));

    // ---- Land & Sky Myth Items & Trophies (§33e) ----
    // Icons for binding_talisman, bronze_quill_arrow and the three trophies: tools/textures/myth_items.py.
    public static final RegistryObject<Item> BINDING_TALISMAN = ITEMS.register("binding_talisman",
            () -> new com.projectzero.myth.item.BindingTalismanItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> BRONZE_QUILL_ARROW = ITEMS.register("bronze_quill_arrow",
            () -> new com.projectzero.myth.item.BronzeQuillArrowItem(new Item.Properties()));
    public static final RegistryObject<Item> WIDOWS_MASK = ITEMS.register("widows_mask",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.CHARM, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MISMANE_MANTLE = ITEMS.register("mismane_mantle",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.CLOAK, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> THRICEMAW_COLLAR = ITEMS.register("thricemaw_collar",
            () -> new com.projectzero.equipment.AccessoryItem(
                    com.projectzero.equipment.AccessorySlotType.AMULET, new Item.Properties().stacksTo(1)));

    // ---- One forged weapon per weapon class (owner playtest 2026-12-14: every type its own moveset). ----
    // Forged from the parts of monsters that fight with that weapon (§18a). Models: tools/textures/blades_3d.py.
    public static final RegistryObject<Item> GNAWTOOTH = forged(com.projectzero.combat.forged.ForgedWeapon.GNAWTOOTH);
    public static final RegistryObject<Item> TUSKBREAKER = forged(com.projectzero.combat.forged.ForgedWeapon.TUSKBREAKER);
    public static final RegistryObject<Item> LINEHOLDER = forged(com.projectzero.combat.forged.ForgedWeapon.LINEHOLDER);
    public static final RegistryObject<Item> OATHKEEPER = forged(com.projectzero.combat.forged.ForgedWeapon.OATHKEEPER);
    public static final RegistryObject<Item> RIMEFANG = forged(com.projectzero.combat.forged.ForgedWeapon.RIMEFANG);
    public static final RegistryObject<Item> RAVAGERS_CLEAVER = forged(com.projectzero.combat.forged.ForgedWeapon.RAVAGERS_CLEAVER);
    public static final RegistryObject<Item> MIREREAP = forged(com.projectzero.combat.forged.ForgedWeapon.MIREREAP);
    public static final RegistryObject<Item> DUSKVEIL = forged(com.projectzero.combat.forged.ForgedWeapon.DUSKVEIL);

    private static RegistryObject<Item> forged(com.projectzero.combat.forged.ForgedWeapon weapon) {
        return ITEMS.register(weapon.id, () -> new com.projectzero.combat.forged.ForgedWeaponItem(weapon));
    }

    public static final RegistryObject<Item> IRON_DAGGER = ITEMS.register("iron_dagger",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 1, -1.0F))));
    public static final RegistryObject<Item> IRON_SHORTSWORD = ITEMS.register("iron_shortsword",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 2, -1.8F))));
    public static final RegistryObject<Item> IRON_SABRE = ITEMS.register("iron_sabre",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 3, -2.3F))));
    public static final RegistryObject<Item> IRON_KATANA = ITEMS.register("iron_katana",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 3, -2.2F))));
    public static final RegistryObject<Item> IRON_RAPIER = ITEMS.register("iron_rapier",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 2, -1.6F))));
    public static final RegistryObject<Item> IRON_SPEAR = ITEMS.register("iron_spear",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 3, -2.6F))));
    public static final RegistryObject<Item> IRON_GREATSWORD = ITEMS.register("iron_greatsword",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 6, -3.0F))));
    public static final RegistryObject<Item> IRON_GREAT_AXE = ITEMS.register("iron_great_axe",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 7, -3.3F))));
    public static final RegistryObject<Item> IRON_SCYTHE = ITEMS.register("iron_scythe",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 5, -2.9F))));
    public static final RegistryObject<Item> LEATHER_WHIP = ITEMS.register("leather_whip",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 1, -2.2F))));
    public static final RegistryObject<Item> IRON_WARHAMMER = ITEMS.register("iron_warhammer",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, new Item.Properties()
                    .attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.IRON, 7, -3.4F))));

    // ---- Thornkeep & Act III story item ----
    public static final RegistryObject<Item> STILLWATER_DRAUGHT = ITEMS.register("stillwater_draught",
            com.projectzero.story.item.StillwaterDraughtItem::new);

    /** The core gem item for {@code element}, or null for Arcane (the default, no gem). */
    public static Item coreGem(com.projectzero.magic.MagicElement element) {
        return switch (element) {
            case SUN -> SUN_CORE_GEM.get();
            case FROST -> FROST_CORE_GEM.get();
            case STORM -> STORM_CORE_GEM.get();
            case HEX -> HEX_CORE_GEM.get();
            case SOUL -> SOUL_CORE_GEM.get();
            case BLIGHT -> BLIGHT_CORE_GEM.get();
            case GEOMANCY -> GEOMANCY_CORE_GEM.get();
            default -> null;
        };
    }

    /** Guild Hall Charter & Guild Chest (DESIGN-DOCUMENT.md §23d). Charter icon: tools/textures/kit_items.py; chest block art still TODO(claude-art). */
    public static final RegistryObject<Item> GUILD_HALL_CHARTER = ITEMS.register("guild_hall_charter",
            () -> new com.projectzero.guilds.GuildHallCharterItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GUILD_CHEST = ITEMS.register("guild_chest",
            () -> new BlockItem(ModBlocks.GUILD_CHEST.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> MURAL_TABLET = ITEMS.register("mural_tablet",
            () -> new BlockItem(ModBlocks.MURAL_TABLET.get(), new Item.Properties()));

    /** Creative test wands: testing tools only, never loot. Each school's wand ships with its school. */
    public static final RegistryObject<Item> TEST_WAND_ARCANE = ITEMS.register("test_wand_arcane",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.ARCANE));
    public static final RegistryObject<Item> TEST_WAND_SUN = ITEMS.register("test_wand_sun",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.SUN));
    public static final RegistryObject<Item> TEST_WAND_FROST = ITEMS.register("test_wand_frost",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.FROST));
    public static final RegistryObject<Item> TEST_WAND_STORM = ITEMS.register("test_wand_storm",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.STORM));
    public static final RegistryObject<Item> TEST_WAND_HEX = ITEMS.register("test_wand_hex",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.HEX));
    public static final RegistryObject<Item> TEST_WAND_SOUL = ITEMS.register("test_wand_soul",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.SOUL));
    public static final RegistryObject<Item> TEST_WAND_BLIGHT = ITEMS.register("test_wand_blight",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.BLIGHT));
    public static final RegistryObject<Item> TEST_WAND_GEOMANCY = ITEMS.register("test_wand_geomancy",
            () -> new com.projectzero.magic.TestWandItem(com.projectzero.magic.MagicElement.GEOMANCY));

    // ---- Train parts
    public static final RegistryObject<Item> COACH_PANEL_TEAK = ITEMS.register("coach_panel_teak",
            () -> new BlockItem(ModBlocks.COACH_PANEL_TEAK.get(), new Item.Properties()));
    public static final RegistryObject<Item> COACH_WINDOW = ITEMS.register("coach_window",
            () -> new BlockItem(ModBlocks.COACH_WINDOW.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_BODY = ITEMS.register("train_body",
            () -> new BlockItem(ModBlocks.TRAIN_BODY.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_BODY_STRIPE = ITEMS.register("train_body_stripe",
            () -> new BlockItem(ModBlocks.TRAIN_BODY_STRIPE.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_WINDOW = ITEMS.register("train_window",
            () -> new BlockItem(ModBlocks.TRAIN_WINDOW.get(), new Item.Properties()));
    public static final RegistryObject<Item> COACH_SEAT = ITEMS.register("coach_seat",
            () -> new BlockItem(ModBlocks.COACH_SEAT.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_SEAT = ITEMS.register("train_seat",
            () -> new BlockItem(ModBlocks.TRAIN_SEAT.get(), new Item.Properties()));
    public static final RegistryObject<Item> COACH_TABLE = ITEMS.register("coach_table",
            () -> new BlockItem(ModBlocks.COACH_TABLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> LUGGAGE_RACK = ITEMS.register("luggage_rack",
            () -> new BlockItem(ModBlocks.LUGGAGE_RACK.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_CORD = ITEMS.register("train_cord",
            () -> new BlockItem(ModBlocks.TRAIN_CORD.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_CEILING_LIGHT = ITEMS.register("train_ceiling_light",
            () -> new BlockItem(ModBlocks.TRAIN_CEILING_LIGHT.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_BOGIE = ITEMS.register("train_bogie",
            () -> new BlockItem(ModBlocks.TRAIN_BOGIE.get(), new Item.Properties()));
    public static final RegistryObject<Item> LOCO_WHEEL = ITEMS.register("loco_wheel",
            () -> new BlockItem(ModBlocks.LOCO_WHEEL.get(), new Item.Properties()));
    public static final RegistryObject<Item> EMU_FRONT_AZURE = ITEMS.register("emu_front_azure",
            () -> new BlockItem(ModBlocks.EMU_FRONT_AZURE.get(), new Item.Properties()));
    public static final RegistryObject<Item> EMU_FRONT_EMBER = ITEMS.register("emu_front_ember",
            () -> new BlockItem(ModBlocks.EMU_FRONT_EMBER.get(), new Item.Properties()));
    public static final RegistryObject<Item> LOCO_FRONT = ITEMS.register("loco_front",
            () -> new BlockItem(ModBlocks.LOCO_FRONT.get(), new Item.Properties()));
    public static final RegistryObject<Item> EMU_CAB = ITEMS.register("emu_cab",
            () -> new BlockItem(ModBlocks.EMU_CAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> LOCO_CAB = ITEMS.register("loco_cab",
            () -> new BlockItem(ModBlocks.LOCO_CAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> DRIVER_SEAT = ITEMS.register("driver_seat",
            () -> new BlockItem(ModBlocks.DRIVER_SEAT.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRAIN_SLIDING_DOOR = ITEMS.register("train_sliding_door",
            () -> new net.minecraft.world.item.DoubleHighBlockItem(ModBlocks.TRAIN_SLIDING_DOOR.get(), new Item.Properties()));
    /** Rideable bicycle item (§34h); places and picks up a BicycleEntity. */
    public static final RegistryObject<Item> BICYCLE = ITEMS.register("bicycle",
            () -> new com.projectzero.city.BicycleItem(new Item.Properties().stacksTo(1)));

    /** Ships that ride the swell (§36l). */
    public static final RegistryObject<Item> FAERING = ITEMS.register("faering",
            () -> new com.projectzero.sea.ship.ShipItem(com.projectzero.sea.ship.ShipKind.FAERING, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LONGSHIP = ITEMS.register("longship",
            () -> new com.projectzero.sea.ship.ShipItem(com.projectzero.sea.ship.ShipKind.LONGSHIP, new Item.Properties().stacksTo(1)));

    /** The registered test wand for {@code element}, or null if its school has not shipped yet. */
    public static Item testWand(com.projectzero.magic.MagicElement element) {
        return switch (element) {
            case ARCANE -> TEST_WAND_ARCANE.get();
            case SUN -> TEST_WAND_SUN.get();
            case FROST -> TEST_WAND_FROST.get();
            case STORM -> TEST_WAND_STORM.get();
            case HEX -> TEST_WAND_HEX.get();
            case SOUL -> TEST_WAND_SOUL.get();
            case BLIGHT -> TEST_WAND_BLIGHT.get();
            case GEOMANCY -> TEST_WAND_GEOMANCY.get();
        };
    }
}
