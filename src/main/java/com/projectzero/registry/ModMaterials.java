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
    // TODO(claude-art): replace placeholder item textures for scavenger_talon, sentinel_crystal_plate, and goblin/hobgoblin parts.
    public static final RegistryObject<Item> SCAVENGER_TALON = material("scavenger_talon", "tooltip.projectzero.source.rift_scavenger");
    public static final RegistryObject<Item> SENTINEL_CRYSTAL_PLATE = material("sentinel_crystal_plate", "tooltip.projectzero.source.riftbound_sentinel");
    public static final RegistryObject<Item> GOBLIN_EAR = material("goblin_ear", "tooltip.projectzero.source.goblin");
    public static final RegistryObject<Item> HEXERS_CHARM = material("hexers_charm", "tooltip.projectzero.source.goblin_hexer");
    public static final RegistryObject<Item> TOTEM_SHARD = material("totem_shard", "tooltip.projectzero.source.goblin_war_totem");
    public static final RegistryObject<Item> HOBGOBLIN_SHIELD_BOSS = material("hobgoblin_shield_boss", "tooltip.projectzero.source.hobgoblin_shieldbearer");
    public static final RegistryObject<Item> CAPTAINS_HORN = material("captains_horn", "tooltip.projectzero.source.hobgoblin_captain");
    public static final RegistryObject<Item> CLOUDSTEP_FUR = material("cloudstep_fur", "tooltip.projectzero.source.ape");
    public static final RegistryObject<Item> PILLARSTONE_PLATE = material("pillarstone_plate", "tooltip.projectzero.source.houzhan");
    // TODO(claude-art): replace placeholder item textures for slime parts.
    public static final RegistryObject<Item> MANA_GEL = material("mana_gel", "tooltip.projectzero.source.mana_slime");
    public static final RegistryObject<Item> BRINE_JELLY = material("brine_jelly", "tooltip.projectzero.source.brine_slime");
    public static final RegistryObject<Item> SULFUR_CORE = material("sulfur_core", "tooltip.projectzero.source.sulfur_slime");
    public static final RegistryObject<Item> BOG_OOZE = material("bog_ooze", "tooltip.projectzero.source.bog_slime");
    public static final RegistryObject<Item> RIME_SLIMEBALL = material("rime_slimeball", "tooltip.projectzero.source.rime_slime");
    // TODO(claude-art): replace placeholder item textures for mutated plant & Spore Mother parts.
    public static final RegistryObject<Item> SNAPJAW_PETAL = material("snapjaw_petal", "tooltip.projectzero.source.snapjaw");
    public static final RegistryObject<Item> SPITBLOOM_SAC = material("spitbloom_sac", "tooltip.projectzero.source.spitbloom");
    public static final RegistryObject<Item> THORNWALKER_BARK = material("thornwalker_bark", "tooltip.projectzero.source.thornwalker");
    public static final RegistryObject<Item> RIFT_VINE_TENDRIL = material("rift_vine_tendril", "tooltip.projectzero.source.rift_vine");
    public static final RegistryObject<Item> SPORE_MOTHER_CAP = material("spore_mother_cap", "tooltip.projectzero.source.spore_mother");
    // TODO(claude-art): replace placeholder item textures for orc, warg, and rootwalker parts.
    public static final RegistryObject<Item> ORC_TUSK = material("orc_tusk", "tooltip.projectzero.source.orc");
    public static final RegistryObject<Item> BONECALLER_FETISH = material("bonecaller_fetish", "tooltip.projectzero.source.orc_bonecaller");
    public static final RegistryObject<Item> WARG_PELT = material("warg_pelt", "tooltip.projectzero.source.warg");
    public static final RegistryObject<Item> WARBOSS_CLEAVER_SHARD = material("warboss_cleaver_shard", "tooltip.projectzero.source.orc_warboss");
    public static final RegistryObject<Item> ROOTWALKER_HEART = material("rootwalker_heart", "tooltip.projectzero.source.rootwalker");
    public static final RegistryObject<Item> MOSSBACK_AMBER = material("mossback_amber", "tooltip.projectzero.source.old_mossback");
    // TODO(claude-art): replace placeholder item textures for Duskborn and Wyvern parts.
    public static final RegistryObject<Item> DUSK_CLOTH = material("dusk_cloth", "tooltip.projectzero.source.duskborn");
    public static final RegistryObject<Item> HEXWEAVER_SIGIL = material("hexweaver_sigil", "tooltip.projectzero.source.hexweaver");
    public static final RegistryObject<Item> WYVERN_SCALE = material("wyvern_scale", "tooltip.projectzero.source.young_wyvern");
    public static final RegistryObject<Item> WYVERN_HIDE = material("wyvern_hide", "tooltip.projectzero.source.young_wyvern");
    public static final RegistryObject<Item> WYVERN_BONE = material("wyvern_bone", "tooltip.projectzero.source.young_wyvern");
    // TODO(claude-art): draw Briar Heartwood material texture (cracked dark-thorn heartwood with green-gold sap veins).
    public static final RegistryObject<Item> BRIAR_HEARTWOOD = material("briar_heartwood", "tooltip.projectzero.source.briarhold");

    public static final RegistryObject<Item> MONSTER_CRYSTAL_E = crystal("monster_crystal_e", Rarity.COMMON, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_D = crystal("monster_crystal_d", Rarity.UNCOMMON, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_C = crystal("monster_crystal_c", Rarity.UNCOMMON, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_B = crystal("monster_crystal_b", Rarity.RARE, false);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_A = crystal("monster_crystal_a", Rarity.EPIC, true);
    public static final RegistryObject<Item> MONSTER_CRYSTAL_S = crystal("monster_crystal_s", Rarity.EPIC, true);

    private static RegistryObject<Item> material(String id, String sourceKey) {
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
