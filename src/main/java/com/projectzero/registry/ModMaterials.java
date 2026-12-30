package com.projectzero.registry;

import com.projectzero.materials.MaterialRules;
import com.projectzero.materials.MaterialItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.RegistryObject;

/** Monster parts and rank-colored gate cores, registered in the shared item registry. */
public final class ModMaterials {
    private ModMaterials() {}

    public static void init() {}

    public static final RegistryObject<Item> BEAST_FANG = material("beast_fang", "tooltip.projectzero.source.beast");
    public static final RegistryObject<Item> BEAST_CLAW = material("beast_claw", "tooltip.projectzero.source.beast");
    public static final RegistryObject<Item> BEAST_PELT = material("beast_pelt", "tooltip.projectzero.source.beast");
    public static final RegistryObject<Item> RAW_BEAST_MEAT = ModItems.ITEMS.register("raw_beast_meat", () ->
            new MaterialItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(MaterialRules.RAW_MEAT_NUTRITION)
                    .saturationModifier(MaterialRules.RAW_MEAT_SATURATION).build()),
                    "tooltip.projectzero.source.beast"));
    public static final RegistryObject<Item> COOKED_BEAST_MEAT = ModItems.ITEMS.register("cooked_beast_meat", () ->
            new MaterialItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(MaterialRules.COOKED_MEAT_NUTRITION)
                    .saturationModifier(MaterialRules.COOKED_MEAT_SATURATION).build()),
                    "tooltip.projectzero.source.beast"));
    public static final RegistryObject<Item> SALTED_MEAT = ModItems.ITEMS.register("salted_meat", () ->
            new MaterialItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(MaterialRules.SALTED_MEAT_NUTRITION)
                    .saturationModifier(MaterialRules.SALTED_MEAT_SATURATION).build()),
                    "tooltip.projectzero.source.beast"));
    public static final RegistryObject<Item> CHITIN_PLATE = material("chitin_plate", "tooltip.projectzero.source.arachnid");
    public static final RegistryObject<Item> VENOM_GLAND = material("venom_gland", "tooltip.projectzero.source.arachnid");
    public static final RegistryObject<Item> BONE_SHARD = material("bone_shard", "tooltip.projectzero.source.undead");
    public static final RegistryObject<Item> ROTTEN_SINEW = material("rotten_sinew", "tooltip.projectzero.source.undead");
    // Icons for scavenger_talon, sentinel_crystal_plate, and goblin/hobgoblin parts: tools/textures/kit_items.py.
    public static final RegistryObject<Item> SCAVENGER_TALON = material("scavenger_talon", "tooltip.projectzero.source.rift_scavenger");
    public static final RegistryObject<Item> SENTINEL_CRYSTAL_PLATE = material("sentinel_crystal_plate", "tooltip.projectzero.source.riftbound_sentinel");
    public static final RegistryObject<Item> RUINHORN_HORN = material("ruinhorn_horn", "tooltip.projectzero.source.ruinhorn");
    public static final RegistryObject<Item> VARGHAST_FANG = material("varghast_fang", "tooltip.projectzero.source.varghast");
    public static final RegistryObject<Item> TRIMAW_COLLAR = material("trimaw_collar", "tooltip.projectzero.source.trimaw");
    public static final RegistryObject<Item> NITHRAK_SCALE = material("nithrak_scale", "tooltip.projectzero.source.nithrak");
    public static final RegistryObject<Item> COIL_SCALE = material("coil_scale", "tooltip.projectzero.source.coil_beneath");
    public static final RegistryObject<Item> GLASSWING_FIN = material("glasswing_fin", "tooltip.projectzero.source.glasswing");
    public static final RegistryObject<Item> SKY_RIVER_PEARL = material("sky_river_pearl", "tooltip.projectzero.source.rainmane");
    public static final RegistryObject<Item> WORLD_SERPENT_FANG = material("world_serpent_fang", "tooltip.projectzero.source.jormungand");
    public static final RegistryObject<Item> SIREN_PLUME = material("siren_plume", "tooltip.projectzero.source.siren");
    public static final RegistryObject<Item> HEART_OF_THE_MAELSTROM = material("heart_of_the_maelstrom", "tooltip.projectzero.source.charybdis");
    public static final RegistryObject<Item> GOBLIN_EAR = material("goblin_ear", "tooltip.projectzero.source.goblin");
    public static final RegistryObject<Item> HEXERS_CHARM = material("hexers_charm", "tooltip.projectzero.source.goblin_hexer");
    public static final RegistryObject<Item> TOTEM_SHARD = material("totem_shard", "tooltip.projectzero.source.goblin_war_totem");
    public static final RegistryObject<Item> HOBGOBLIN_SHIELD_BOSS = material("hobgoblin_shield_boss", "tooltip.projectzero.source.hobgoblin_shieldbearer");
    public static final RegistryObject<Item> CAPTAINS_HORN = material("captains_horn", "tooltip.projectzero.source.hobgoblin_captain");
    public static final RegistryObject<Item> CLOUDSTEP_FUR = material("cloudstep_fur", "tooltip.projectzero.source.ape");
    public static final RegistryObject<Item> PILLARSTONE_PLATE = material("pillarstone_plate", "tooltip.projectzero.source.houzhan");
    // Icons for slime parts: tools/textures/kit_items.py.
    public static final RegistryObject<Item> MANA_GEL = material("mana_gel", "tooltip.projectzero.source.mana_slime");
    public static final RegistryObject<Item> BRINE_JELLY = material("brine_jelly", "tooltip.projectzero.source.brine_slime");
    public static final RegistryObject<Item> SULFUR_CORE = material("sulfur_core", "tooltip.projectzero.source.sulfur_slime");
    public static final RegistryObject<Item> BOG_OOZE = material("bog_ooze", "tooltip.projectzero.source.bog_slime");
    public static final RegistryObject<Item> RIME_SLIMEBALL = material("rime_slimeball", "tooltip.projectzero.source.rime_slime");
    // Icons for mutated plant & Spore Mother parts: tools/textures/kit_items.py.
    public static final RegistryObject<Item> SNAPJAW_PETAL = material("snapjaw_petal", "tooltip.projectzero.source.snapjaw");
    public static final RegistryObject<Item> SPITBLOOM_SAC = material("spitbloom_sac", "tooltip.projectzero.source.spitbloom");
    public static final RegistryObject<Item> THORNWALKER_BARK = material("thornwalker_bark", "tooltip.projectzero.source.thornwalker");
    public static final RegistryObject<Item> RIFT_VINE_TENDRIL = material("rift_vine_tendril", "tooltip.projectzero.source.rift_vine");
    public static final RegistryObject<Item> SPORE_MOTHER_CAP = material("spore_mother_cap", "tooltip.projectzero.source.spore_mother");
    // Icons for orc, warg, and rootwalker parts: tools/textures/kit_items.py.
    public static final RegistryObject<Item> ORC_TUSK = material("orc_tusk", "tooltip.projectzero.source.orc");
    public static final RegistryObject<Item> BONECALLER_FETISH = material("bonecaller_fetish", "tooltip.projectzero.source.orc_bonecaller");
    public static final RegistryObject<Item> WARG_PELT = material("warg_pelt", "tooltip.projectzero.source.warg");
    public static final RegistryObject<Item> WARBOSS_CLEAVER_SHARD = material("warboss_cleaver_shard", "tooltip.projectzero.source.orc_warboss");
    public static final RegistryObject<Item> ROOTWALKER_HEART = material("rootwalker_heart", "tooltip.projectzero.source.rootwalker");
    public static final RegistryObject<Item> MOSSBACK_AMBER = material("mossback_amber", "tooltip.projectzero.source.old_mossback");
    // Phase 2 round 1 beast parts. Icons: tools/textures/kit_items.py.
    public static final RegistryObject<Item> GNAWER_TOOTH = material("gnawer_tooth", "tooltip.projectzero.source.crystal_gnawer");
    public static final RegistryObject<Item> LANTERN_CHITIN = material("lantern_chitin", "tooltip.projectzero.source.lantern_crawler");
    public static final RegistryObject<Item> SILKFANG_SILK = material("silkfang_silk", "tooltip.projectzero.source.silkfang");
    public static final RegistryObject<Item> LOOM_HEARTSILK = material("loom_heartsilk", "tooltip.projectzero.source.loom_matron");
    public static final RegistryObject<Item> RAMPAGER_TUSK = material("rampager_tusk", "tooltip.projectzero.source.tusked_rampager");
    public static final RegistryObject<Item> GRAVEMOTH_DUST = material("gravemoth_dust", "tooltip.projectzero.source.gravemoth");
    // Phase 2 round 2 parts. Icons: tools/textures/kit_items.py.
    public static final RegistryObject<Item> SCALEKIN_SHELL = material("scalekin_shell", "tooltip.projectzero.source.scalekin");
    public static final RegistryObject<Item> VOW_EMBER = material("vow_ember", "tooltip.projectzero.source.vowless");
    public static final RegistryObject<Item> RIME_SHARD = material("rime_shard", "tooltip.projectzero.source.rime_husk");
    public static final RegistryObject<Item> GRAVE_SALT = material("grave_salt", "tooltip.projectzero.source.salt_walker");
    // Icons for Duskborn and Wyvern parts: tools/textures/kit_items.py.
    public static final RegistryObject<Item> DUSK_CLOTH = material("dusk_cloth", "tooltip.projectzero.source.duskborn");
    public static final RegistryObject<Item> HEXWEAVER_SIGIL = material("hexweaver_sigil", "tooltip.projectzero.source.hexweaver");
    public static final RegistryObject<Item> WYVERN_SCALE = material("wyvern_scale", "tooltip.projectzero.source.young_wyvern");
    public static final RegistryObject<Item> WYVERN_HIDE = material("wyvern_hide", "tooltip.projectzero.source.young_wyvern");
    public static final RegistryObject<Item> WYVERN_BONE = material("wyvern_bone", "tooltip.projectzero.source.young_wyvern");
    // TODO(claude-art): draw dedicated 16x16 icons for drake_scale (thick armored ridge plate) and serpent_scale (iridescent storm-veined scale); currently parenting item/wyvern_scale.
    public static final RegistryObject<Item> DRAKE_SCALE = material("drake_scale", "tooltip.projectzero.source.drake");
    public static final RegistryObject<Item> SERPENT_SCALE = material("serpent_scale", "tooltip.projectzero.source.stormthread_serpent");
    // Briar Heartwood icon: tools/textures/kit_items.py.
    public static final RegistryObject<Item> BRIAR_HEARTWOOD = material("briar_heartwood", "tooltip.projectzero.source.briarhold");

    // Sea depths parts (§33b). Icons: tools/textures/sea_items.py.
    public static final RegistryObject<Item> PUFFBELL_JELLY = material("puffbell_jelly", "tooltip.projectzero.source.puffbell");
    public static final RegistryObject<Item> LANTERNRAY_WING = material("lanternray_wing", "tooltip.projectzero.source.lanternray");
    public static final RegistryObject<Item> SNAPPER_JAW = material("snapper_jaw", "tooltip.projectzero.source.silt_snapper");
    public static final RegistryObject<Item> KELPWARDEN_HIDE = material("kelpwarden_hide", "tooltip.projectzero.source.kelpwarden");
    public static final RegistryObject<Item> PLATEHEAD_HELM = material("platehead_helm", "tooltip.projectzero.source.platehead");
    public static final RegistryObject<Item> SNUFFER_EYE = material("snuffer_eye", "tooltip.projectzero.source.lampsnuffer");
    public static final RegistryObject<Item> SNUFFER_SHELL = material("snuffer_shell", "tooltip.projectzero.source.lampsnuffer");
    public static final RegistryObject<Item> HOLLOWCRY_PLATE = material("hollowcry_plate", "tooltip.projectzero.source.hollowcry");
    public static final RegistryObject<Item> HOLLOWCRY_HOOK = material("hollowcry_hook", "tooltip.projectzero.source.hollowcry");
    public static final RegistryObject<Item> HOLLOWCRY_FRILL = material("hollowcry_frill", "tooltip.projectzero.source.hollowcry");
    public static final RegistryObject<Item> BARNACLE_SHELL = material("barnacle_shell", "tooltip.projectzero.source.moorback");

    // Mire Hydra parts (§33d). Icons: tools/textures/sea_items.py.
    public static final RegistryObject<Item> HYDRA_FANG = material("hydra_fang", "tooltip.projectzero.source.mire_hydra");
    public static final RegistryObject<Item> PEAT_CRUST_PLATE = material("peat_crust_plate", "tooltip.projectzero.source.mire_hydra");
    public static final RegistryObject<Item> REGROWTH_GLAND = material("regrowth_gland", "tooltip.projectzero.source.mire_hydra");

    // Land & sky myth parts (§33e).
    // Icons: tools/textures/myth_items.py.
    public static final RegistryObject<Item> TARNMARE_MANE = material("tarnmare_mane", "tooltip.projectzero.source.tarnmare");
    public static final RegistryObject<Item> RIVER_STONE_HOOF = material("river_stone_hoof", "tooltip.projectzero.source.tarnmare");
    public static final RegistryObject<Item> GRAVE_WRAP = material("grave_wrap", "tooltip.projectzero.source.stiffwalker");
    public static final RegistryObject<Item> TALISMAN_SCRAP = material("talisman_scrap", "tooltip.projectzero.source.stiffwalker");
    public static final RegistryObject<Item> BRONZE_QUILL = material("bronze_quill", "tooltip.projectzero.source.shrikeflock");
    public static final RegistryObject<Item> SNATCHWING_FEATHER = material("snatchwing_feather", "tooltip.projectzero.source.snatchwing");
    public static final RegistryObject<Item> ONESTILT_PLUME = material("onestilt_plume", "tooltip.projectzero.source.onestilt");
    public static final RegistryObject<Item> BONE_BEAK = material("bone_beak", "tooltip.projectzero.source.onestilt");
    public static final RegistryObject<Item> HOOKWING_FEATHER = material("hookwing_feather", "tooltip.projectzero.source.hookwing");
    public static final RegistryObject<Item> HOOKED_BEAK = material("hooked_beak", "tooltip.projectzero.source.hookwing");
    public static final RegistryObject<Item> HOARDMAW_COIN_SCALE = material("hoardmaw_coin_scale", "tooltip.projectzero.source.hoardmaw");
    public static final RegistryObject<Item> MARBLE_SCALE = material("marble_scale", "tooltip.projectzero.source.marblewidow");
    public static final RegistryObject<Item> STONE_SNAKE_LOCK = material("stone_snake_lock", "tooltip.projectzero.source.marblewidow");
    public static final RegistryObject<Item> MISMANE_PELT = material("mismane_pelt", "tooltip.projectzero.source.mismane");
    public static final RegistryObject<Item> RAM_HORN = material("ram_horn", "tooltip.projectzero.source.mismane");
    public static final RegistryObject<Item> SERPENT_TAIL_FANG = material("serpent_tail_fang", "tooltip.projectzero.source.mismane");
    public static final RegistryObject<Item> CHAIN_MANE_LINK = material("chain_mane_link", "tooltip.projectzero.source.thricemaw");
    public static final RegistryObject<Item> THREE_FANG = material("three_fang", "tooltip.projectzero.source.thricemaw");

    // Weapon parts for the monster-forged weapons (§18a). Icons: tools/textures/kit_items.py.
    public static final RegistryObject<Item> HOBGOBLIN_SPEARHEAD = material("hobgoblin_spearhead", "tooltip.projectzero.source.hobgoblin_spearman");
    public static final RegistryObject<Item> SWORN_BLADE_SHARD = material("sworn_blade_shard", "tooltip.projectzero.source.vowless_sworn");
    public static final RegistryObject<Item> DUSK_EDGE = material("dusk_edge", "tooltip.projectzero.source.dusk_blade");

    public static final RegistryObject<Item> MONSTER_CRYSTAL_E = crystal("monster_crystal_e", Rarity.COMMON, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_D = crystal("monster_crystal_d", Rarity.UNCOMMON, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_C = crystal("monster_crystal_c", Rarity.UNCOMMON, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_B = crystal("monster_crystal_b", Rarity.RARE, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_A = crystal("monster_crystal_a", Rarity.EPIC, true);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_S = crystal("monster_crystal_s", Rarity.EPIC, true);

    public static RegistryObject<Item> material(String id, String sourceKey) {
        return ModItems.ITEMS.register(id,
                () -> new MaterialItem(new Item.Properties(), sourceKey));
    }

    private static RegistryObject<Item> crystal(String id, Rarity rarity, boolean glint) {
        Item.Properties base = new Item.Properties().rarity(rarity);
        Item.Properties properties = glint
                ? base.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                : base;
        return ModItems.ITEMS.register(id, () -> new MaterialItem(properties,
                "tooltip.projectzero.source.crystal." + id.substring(id.lastIndexOf('_') + 1)));
    }
}
