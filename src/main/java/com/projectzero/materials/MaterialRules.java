package com.projectzero.materials;

import com.projectzero.registry.ModMaterials;
import com.projectzero.gates.GateRank;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.Map;

/** All drop, food, and future sell-value tuning for monster materials. */
public final class MaterialRules {
    private MaterialRules() {}

    public static final float BEAST_FANG_CHANCE = 0.30F;
    public static final float BEAST_CLAW_CHANCE = 0.30F;
    public static final float BEAST_PELT_CHANCE = 0.35F;
    public static final float BEAST_MEAT_CHANCE = 0.40F;
    public static final float CHITIN_CHANCE = 0.35F;
    public static final float VENOM_GLAND_CHANCE = 0.20F;
    public static final float BONE_SHARD_CHANCE = 0.35F;
    public static final float ROTTEN_SINEW_CHANCE = 0.30F;
    public static final float SCAVENGER_TALON_CHANCE = 0.45F;
    public static final float SENTINEL_CRYSTAL_PLATE_CHANCE = 0.85F;
    public static final float GOBLIN_EAR_CHANCE = 0.45F;
    public static final float HEXERS_CHARM_CHANCE = 0.40F;
    public static final float HOBGOBLIN_SHIELD_BOSS_CHANCE = 0.50F;
    public static final float CAPTAINS_HORN_CHANCE = 0.85F;
    public static final float CLOUDSTEP_FUR_CHANCE = 0.45F;
    public static final float PILLARSTONE_PLATE_CHANCE = 0.85F;
    public static final float SLIME_PART_CHANCE = 0.50F;
    public static final float PLANT_PART_CHANCE = 0.45F;
    public static final float SPORE_MOTHER_CAP_CHANCE = 0.85F;
    public static final float ORC_PART_CHANCE = 0.50F;
    public static final float BOSS_PART_CHANCE = 0.85F;
    /** Parts of a monster's own weapon. A weapon takes three, so about eight kills at the lowest rank. */
    public static final float WEAPON_PART_CHANCE = 0.40F;
    public static final float LOOTING_CHANCE_PER_LEVEL = 0.025F;
    public static final float MAX_LOOTING_BONUS = 0.15F;
    public static final float MAX_PART_CHANCE = 0.70F;
    public static final int BASE_PART_ROLLS = 1;
    public static final int EXTRA_PART_ROLLS_PER_RANK = 1;
    public static final float PART_CHANCE_PER_RANK = 0.04F;
    public static final int MINIMUM_DROP_COUNT = 1;
    public static final int MAXIMUM_DROP_COUNT = 1;
    public static final int CRYSTAL_DROP_BASE_PERCENT = 20;
    public static final int CRYSTAL_DROP_PERCENT_PER_RANK = 8;
    public static final int MAX_CRYSTAL_DROP_PERCENT = 60;
    public static final int BOSS_CRYSTAL_DROP_COUNT = 1;
    public static final int RAW_MEAT_NUTRITION = 3;
    public static final float RAW_MEAT_SATURATION = 0.3F;
    public static final int COOKED_MEAT_NUTRITION = 9;
    public static final float COOKED_MEAT_SATURATION = 0.9F;
    /** Salted raw meat keeps as a portable preserved ration and feeds better than uncooked meat. */
    public static final int SALTED_MEAT_NUTRITION = 6;
    public static final float SALTED_MEAT_SATURATION = 0.6F;

    public record PartDrop(RegistryObject<Item> item, float chance) {}

    private static final List<PartDrop> BEAST_DROPS = List.of(
            new PartDrop(ModMaterials.BEAST_FANG, BEAST_FANG_CHANCE),
            new PartDrop(ModMaterials.BEAST_CLAW, BEAST_CLAW_CHANCE),
            new PartDrop(ModMaterials.BEAST_PELT, BEAST_PELT_CHANCE),
            new PartDrop(ModMaterials.RAW_BEAST_MEAT, BEAST_MEAT_CHANCE));
    private static final List<PartDrop> ARACHNID_DROPS = List.of(
            new PartDrop(ModMaterials.CHITIN_PLATE, CHITIN_CHANCE),
            new PartDrop(ModMaterials.VENOM_GLAND, VENOM_GLAND_CHANCE));
    private static final List<PartDrop> SKELETON_DROPS =
            List.of(new PartDrop(ModMaterials.BONE_SHARD, BONE_SHARD_CHANCE));
    private static final List<PartDrop> ZOMBIE_DROPS =
            List.of(new PartDrop(ModMaterials.ROTTEN_SINEW, ROTTEN_SINEW_CHANCE));
    private static final List<PartDrop> SCAVENGER_DROPS =
            List.of(new PartDrop(ModMaterials.SCAVENGER_TALON, SCAVENGER_TALON_CHANCE));
    private static final List<PartDrop> SENTINEL_DROPS =
            List.of(new PartDrop(ModMaterials.SENTINEL_CRYSTAL_PLATE, SENTINEL_CRYSTAL_PLATE_CHANCE));
    private static final List<PartDrop> RUINHORN_DROPS = List.of(new PartDrop(ModMaterials.RUINHORN_HORN, 0.9F));
    private static final List<PartDrop> VARGHAST_DROPS = List.of(new PartDrop(ModMaterials.VARGHAST_FANG, 1.0F));
    private static final List<PartDrop> TRIMAW_DROPS = List.of(new PartDrop(ModMaterials.TRIMAW_COLLAR, 1.0F));
    private static final List<PartDrop> NITHRAK_DROPS = List.of(new PartDrop(ModMaterials.NITHRAK_SCALE, 1.0F));
    private static final List<PartDrop> GLASSWING_DROPS = List.of(new PartDrop(ModMaterials.GLASSWING_FIN, 1.0F));
    private static final List<PartDrop> RAINMANE_DROPS = List.of(new PartDrop(ModMaterials.SKY_RIVER_PEARL, 1.0F));
    private static final List<PartDrop> JORMUNGAND_DROPS = List.of(new PartDrop(ModMaterials.WORLD_SERPENT_FANG, 1.0F));
    private static final List<PartDrop> SIREN_DROPS = List.of(new PartDrop(ModMaterials.SIREN_PLUME, 0.7F));
    private static final List<PartDrop> CHARYBDIS_DROPS = List.of(new PartDrop(ModMaterials.HEART_OF_THE_MAELSTROM, 1.0F));
    private static java.util.Map<EntityType<?>, List<PartDrop>> godDrops() {
        return java.util.Map.of(
                com.projectzero.gods.GodContent.POSEIDON.get(), List.of(new PartDrop(com.projectzero.gods.GodContent.SEA_KINGS_TINE, 1.0F)),
                com.projectzero.gods.GodContent.THOR.get(), List.of(new PartDrop(com.projectzero.gods.GodContent.THUNDER_HAMMERHEAD, 1.0F)),
                com.projectzero.gods.GodContent.ARES.get(), List.of(new PartDrop(com.projectzero.gods.GodContent.WAR_GODS_SPEARHEAD, 1.0F)),
                com.projectzero.gods.GodContent.HEL.get(), List.of(new PartDrop(com.projectzero.gods.GodContent.HELS_HALF_MASK, 1.0F)),
                com.projectzero.giants.GiantContent.FROST_GIANT.get(), List.of(new PartDrop(com.projectzero.giants.GiantContent.GLACIER_HEART, 1.0F)),
                com.projectzero.giants.GiantContent.FIRE_GIANT.get(), List.of(new PartDrop(com.projectzero.giants.GiantContent.SLAG_CROWN, 1.0F)),
                com.projectzero.giants.GiantContent.POLYPHEMUS.get(), List.of(new PartDrop(com.projectzero.giants.GiantContent.CYCLOPS_EYE, 1.0F)),
                com.projectzero.giants.GiantContent.KRONOS.get(), List.of(new PartDrop(com.projectzero.giants.GiantContent.HOUR_OF_KRONOS, 1.0F)));
    }

    private static final List<PartDrop> GOBLIN_COMMON_DROPS =
            List.of(new PartDrop(ModMaterials.GOBLIN_EAR, GOBLIN_EAR_CHANCE));
    private static final List<PartDrop> GOBLIN_HEXER_DROPS = List.of(
            new PartDrop(ModMaterials.GOBLIN_EAR, GOBLIN_EAR_CHANCE),
            new PartDrop(ModMaterials.HEXERS_CHARM, HEXERS_CHARM_CHANCE));
    private static final List<PartDrop> HOBGOBLIN_SHIELDBEARER_DROPS =
            List.of(new PartDrop(ModMaterials.HOBGOBLIN_SHIELD_BOSS, HOBGOBLIN_SHIELD_BOSS_CHANCE));
    private static final List<PartDrop> HOBGOBLIN_SPEARMAN_DROPS =
            List.of(new PartDrop(ModMaterials.HOBGOBLIN_SPEARHEAD, WEAPON_PART_CHANCE));
    private static final List<PartDrop> HOBGOBLIN_CAPTAIN_DROPS =
            List.of(new PartDrop(ModMaterials.CAPTAINS_HORN, CAPTAINS_HORN_CHANCE));
    private static final List<PartDrop> MACAQUE_DROPS =
            List.of(new PartDrop(ModMaterials.CLOUDSTEP_FUR, CLOUDSTEP_FUR_CHANCE));
    private static final List<PartDrop> HOUZHAN_DROPS = List.of(
            new PartDrop(ModMaterials.CLOUDSTEP_FUR, 0.90F),
            new PartDrop(ModMaterials.PILLARSTONE_PLATE, PILLARSTONE_PLATE_CHANCE));
    private static final List<PartDrop> MANA_SLIME_DROPS = List.of(new PartDrop(ModMaterials.MANA_GEL, SLIME_PART_CHANCE));
    private static final List<PartDrop> BRINE_SLIME_DROPS = List.of(new PartDrop(ModMaterials.BRINE_JELLY, SLIME_PART_CHANCE));
    private static final List<PartDrop> SULFUR_SLIME_DROPS = List.of(new PartDrop(ModMaterials.SULFUR_CORE, SLIME_PART_CHANCE));
    private static final List<PartDrop> BOG_SLIME_DROPS = List.of(new PartDrop(ModMaterials.BOG_OOZE, SLIME_PART_CHANCE));
    private static final List<PartDrop> RIME_SLIME_DROPS = List.of(new PartDrop(ModMaterials.RIME_SLIMEBALL, SLIME_PART_CHANCE));
    private static final List<PartDrop> SNAPJAW_DROPS = List.of(new PartDrop(ModMaterials.SNAPJAW_PETAL, PLANT_PART_CHANCE));
    private static final List<PartDrop> SPITBLOOM_DROPS = List.of(new PartDrop(ModMaterials.SPITBLOOM_SAC, PLANT_PART_CHANCE));
    private static final List<PartDrop> THORNWALKER_DROPS = List.of(new PartDrop(ModMaterials.THORNWALKER_BARK, PLANT_PART_CHANCE));
    private static final List<PartDrop> RIFT_VINE_DROPS = List.of(new PartDrop(ModMaterials.RIFT_VINE_TENDRIL, PLANT_PART_CHANCE));
    private static final List<PartDrop> SPORE_MOTHER_DROPS = List.of(new PartDrop(ModMaterials.SPORE_MOTHER_CAP, SPORE_MOTHER_CAP_CHANCE));
    private static final List<PartDrop> ORC_COMMON_DROPS = List.of(new PartDrop(ModMaterials.ORC_TUSK, ORC_PART_CHANCE));
    private static final List<PartDrop> ORC_BONECALLER_DROPS = List.of(
            new PartDrop(ModMaterials.ORC_TUSK, ORC_PART_CHANCE),
            new PartDrop(ModMaterials.BONECALLER_FETISH, 0.45F));
    private static final List<PartDrop> WARG_DROPS = List.of(new PartDrop(ModMaterials.WARG_PELT, ORC_PART_CHANCE));
    private static final List<PartDrop> ORC_WARBOSS_DROPS = List.of(
            new PartDrop(ModMaterials.ORC_TUSK, 0.90F),
            new PartDrop(ModMaterials.WARBOSS_CLEAVER_SHARD, BOSS_PART_CHANCE));
    private static final List<PartDrop> ROOTWALKER_DROPS = List.of(new PartDrop(ModMaterials.ROOTWALKER_HEART, ORC_PART_CHANCE));
    private static final List<PartDrop> OLD_MOSSBACK_DROPS = List.of(new PartDrop(ModMaterials.MOSSBACK_AMBER, BOSS_PART_CHANCE));
    private static final List<PartDrop> DUSKBORN_COMMON_DROPS = List.of(new PartDrop(ModMaterials.DUSK_CLOTH, ORC_PART_CHANCE));
    private static final List<PartDrop> DUSK_BLADE_DROPS = List.of(
            new PartDrop(ModMaterials.DUSK_CLOTH, ORC_PART_CHANCE),
            new PartDrop(ModMaterials.DUSK_EDGE, WEAPON_PART_CHANCE));
    private static final List<PartDrop> HEXWEAVER_DROPS = List.of(
            new PartDrop(ModMaterials.DUSK_CLOTH, ORC_PART_CHANCE),
            new PartDrop(ModMaterials.HEXWEAVER_SIGIL, 0.45F));
    private static final List<PartDrop> WYVERN_DROPS = List.of(
            new PartDrop(ModMaterials.WYVERN_SCALE, 0.55F),
            new PartDrop(ModMaterials.WYVERN_HIDE, 0.55F),
            new PartDrop(ModMaterials.WYVERN_BONE, 0.50F));
    private static final List<PartDrop> DRAKE_DROPS = List.of(
            new PartDrop(ModMaterials.DRAKE_SCALE, com.projectzero.mobs.drake.WyrmRules.DRAKE_SCALE_CHANCE),
            new PartDrop(ModMaterials.WYVERN_BONE, 0.55F));
    private static final List<PartDrop> SERPENT_DROPS = List.of(
            new PartDrop(ModMaterials.SERPENT_SCALE, com.projectzero.mobs.drake.WyrmRules.SERPENT_SCALE_CHANCE));
    private static final List<PartDrop> GNAWER_DROPS = List.of(new PartDrop(ModMaterials.GNAWER_TOOTH, 0.45F));
    private static final List<PartDrop> CRAWLER_DROPS = List.of(new PartDrop(ModMaterials.LANTERN_CHITIN, 0.50F));
    private static final List<PartDrop> BROOD_DROPS = List.of(new PartDrop(ModMaterials.SILKFANG_SILK, 0.35F));
    private static final List<PartDrop> MATRON_DROPS = List.of(
            new PartDrop(ModMaterials.SILKFANG_SILK, 0.95F),
            new PartDrop(ModMaterials.LOOM_HEARTSILK, BOSS_PART_CHANCE));
    private static final List<PartDrop> RAMPAGER_DROPS = List.of(
            new PartDrop(ModMaterials.RAMPAGER_TUSK, 0.55F),
            new PartDrop(ModMaterials.RAW_BEAST_MEAT, 0.80F));
    private static final List<PartDrop> GRAVEMOTH_DROPS = List.of(new PartDrop(ModMaterials.GRAVEMOTH_DUST, 0.50F));
    private static final List<PartDrop> SCALEKIN_DROPS = List.of(new PartDrop(ModMaterials.SCALEKIN_SHELL, 0.45F));
    private static final List<PartDrop> VOWLESS_DROPS = List.of(new PartDrop(ModMaterials.VOW_EMBER, 0.40F));
    private static final List<PartDrop> VOWLESS_SWORN_DROPS = List.of(new PartDrop(ModMaterials.VOW_EMBER, 0.40F),
            new PartDrop(ModMaterials.SWORN_BLADE_SHARD, WEAPON_PART_CHANCE));
    private static final List<PartDrop> BANNERET_DROPS = List.of(new PartDrop(ModMaterials.VOW_EMBER, 0.90F));
    private static final List<PartDrop> RIME_HUSK_DROPS = List.of(new PartDrop(ModMaterials.RIME_SHARD, 0.50F));
    private static final List<PartDrop> SALT_WALKER_DROPS = List.of(new PartDrop(ModMaterials.GRAVE_SALT, 0.55F));
    private static final List<PartDrop> BRIARHOLD_DROPS = List.of(
            new PartDrop(ModMaterials.BRIAR_HEARTWOOD, BOSS_PART_CHANCE));
    private static final List<PartDrop> TARNMARE_DROPS = List.of(
            new PartDrop(ModMaterials.TARNMARE_MANE, com.projectzero.myth.MythRules.COMMON_PART_CHANCE),
            new PartDrop(ModMaterials.RIVER_STONE_HOOF, com.projectzero.myth.MythRules.RARE_PART_CHANCE));
    private static final List<PartDrop> STIFFWALKER_DROPS = List.of(
            new PartDrop(ModMaterials.GRAVE_WRAP, com.projectzero.myth.MythRules.COMMON_PART_CHANCE),
            new PartDrop(ModMaterials.TALISMAN_SCRAP, com.projectzero.myth.MythRules.RARE_PART_CHANCE));
    private static final List<PartDrop> SHRIKEFLOCK_DROPS = List.of(
            new PartDrop(ModMaterials.BRONZE_QUILL, com.projectzero.myth.MythRules.COMMON_PART_CHANCE));
    private static final List<PartDrop> SNATCHWING_DROPS = List.of(
            new PartDrop(ModMaterials.SNATCHWING_FEATHER, com.projectzero.myth.MythRules.COMMON_PART_CHANCE));
    private static final List<PartDrop> ONESTILT_DROPS = List.of(
            new PartDrop(ModMaterials.ONESTILT_PLUME, com.projectzero.myth.MythRules.COMMON_PART_CHANCE),
            new PartDrop(ModMaterials.BONE_BEAK, com.projectzero.myth.MythRules.RARE_PART_CHANCE));
    private static final List<PartDrop> HOOKWING_DROPS = List.of(
            new PartDrop(ModMaterials.HOOKWING_FEATHER, com.projectzero.myth.MythRules.COMMON_PART_CHANCE),
            new PartDrop(ModMaterials.HOOKED_BEAK, com.projectzero.myth.MythRules.RARE_PART_CHANCE));
    private static final List<PartDrop> HOARDMAW_DROPS = List.of(
            new PartDrop(ModMaterials.HOARDMAW_COIN_SCALE, 1.0F));
    private static final List<PartDrop> MARBLEWIDOW_DROPS = List.of(
            new PartDrop(ModMaterials.MARBLE_SCALE, com.projectzero.myth.MythRules.BOSS_PART_CHANCE),
            new PartDrop(ModMaterials.STONE_SNAKE_LOCK, com.projectzero.myth.MythRules.BOSS_PART_CHANCE));
    private static final List<PartDrop> MISMANE_DROPS = List.of(
            new PartDrop(ModMaterials.MISMANE_PELT, com.projectzero.myth.MythRules.BOSS_PART_CHANCE),
            new PartDrop(ModMaterials.RAM_HORN, com.projectzero.myth.MythRules.BOSS_PART_CHANCE),
            new PartDrop(ModMaterials.SERPENT_TAIL_FANG, com.projectzero.myth.MythRules.BOSS_PART_CHANCE));
    private static final List<PartDrop> THRICEMAW_DROPS = List.of(
            new PartDrop(ModMaterials.CHAIN_MANE_LINK, com.projectzero.myth.MythRules.BOSS_PART_CHANCE),
            new PartDrop(ModMaterials.THREE_FANG, com.projectzero.myth.MythRules.BOSS_PART_CHANCE));

    private static final Map<EntityType<?>, List<PartDrop>> VANILLA_PART_DROPS = Map.ofEntries(
            Map.entry(EntityType.WOLF, BEAST_DROPS), Map.entry(EntityType.FOX, BEAST_DROPS),
            Map.entry(EntityType.POLAR_BEAR, BEAST_DROPS), Map.entry(EntityType.HOGLIN, BEAST_DROPS),
            Map.entry(EntityType.RAVAGER, BEAST_DROPS), Map.entry(EntityType.SPIDER, ARACHNID_DROPS),
            Map.entry(EntityType.CAVE_SPIDER, ARACHNID_DROPS), Map.entry(EntityType.SKELETON, SKELETON_DROPS),
            Map.entry(EntityType.STRAY, SKELETON_DROPS), Map.entry(EntityType.WITHER_SKELETON, SKELETON_DROPS),
            Map.entry(EntityType.ZOMBIE, ZOMBIE_DROPS), Map.entry(EntityType.HUSK, ZOMBIE_DROPS),
            Map.entry(EntityType.DROWNED, ZOMBIE_DROPS));

    private static volatile Map<Item, Integer> sellValues;

    private static Map<Item, Integer> sellValues() {
        Map<Item, Integer> current = sellValues;
        if (current != null) return current;
        Map<Item, Integer> built = Map.ofEntries(
                Map.entry(ModMaterials.BEAST_FANG.get(), 4),
                Map.entry(ModMaterials.BEAST_CLAW.get(), 4),
                Map.entry(ModMaterials.BEAST_PELT.get(), 5),
                Map.entry(ModMaterials.RAW_BEAST_MEAT.get(), 2),
                Map.entry(ModMaterials.COOKED_BEAST_MEAT.get(), 3),
                Map.entry(ModMaterials.SALTED_MEAT.get(), 4),
                Map.entry(ModMaterials.CHITIN_PLATE.get(), 5),
                Map.entry(ModMaterials.VENOM_GLAND.get(), 7),
                Map.entry(ModMaterials.BONE_SHARD.get(), 3),
                Map.entry(ModMaterials.ROTTEN_SINEW.get(), 3),
                Map.entry(ModMaterials.SCAVENGER_TALON.get(), 8),
                Map.entry(ModMaterials.SENTINEL_CRYSTAL_PLATE.get(), 45),
                Map.entry(ModMaterials.RUINHORN_HORN.get(), 120),
                Map.entry(ModMaterials.VARGHAST_FANG.get(), 400),
                Map.entry(ModMaterials.TRIMAW_COLLAR.get(), 430),
                Map.entry(ModMaterials.NITHRAK_SCALE.get(), 450),
                Map.entry(ModMaterials.GLASSWING_FIN.get(), 460),
                Map.entry(ModMaterials.SKY_RIVER_PEARL.get(), 420),
                Map.entry(ModMaterials.WORLD_SERPENT_FANG.get(), 900),
                Map.entry(ModMaterials.HEART_OF_THE_MAELSTROM.get(), 900),
                Map.entry(ModMaterials.SIREN_PLUME.get(), 45),
                Map.entry(com.projectzero.gods.GodContent.SEA_KINGS_TINE.get(), 1000),
                Map.entry(com.projectzero.gods.GodContent.THUNDER_HAMMERHEAD.get(), 1000),
                Map.entry(com.projectzero.gods.GodContent.WAR_GODS_SPEARHEAD.get(), 1000),
                Map.entry(com.projectzero.gods.GodContent.HELS_HALF_MASK.get(), 1000),
                Map.entry(com.projectzero.giants.GiantContent.GLACIER_HEART.get(), 420),
                Map.entry(com.projectzero.giants.GiantContent.SLAG_CROWN.get(), 420),
                Map.entry(com.projectzero.giants.GiantContent.CYCLOPS_EYE.get(), 800),
                Map.entry(com.projectzero.giants.GiantContent.HOUR_OF_KRONOS.get(), 1500),
                Map.entry(ModMaterials.GOBLIN_EAR.get(), 3),
                Map.entry(ModMaterials.HEXERS_CHARM.get(), 12),
                Map.entry(ModMaterials.TOTEM_SHARD.get(), 10),
                Map.entry(ModMaterials.HOBGOBLIN_SHIELD_BOSS.get(), 18),
                Map.entry(ModMaterials.HOBGOBLIN_SPEARHEAD.get(), 18),
                Map.entry(ModMaterials.SWORN_BLADE_SHARD.get(), 20),
                Map.entry(ModMaterials.DUSK_EDGE.get(), 36),
                Map.entry(ModMaterials.CAPTAINS_HORN.get(), 60),
                Map.entry(ModMaterials.CLOUDSTEP_FUR.get(), 14),
                Map.entry(ModMaterials.PILLARSTONE_PLATE.get(), 48),
                Map.entry(ModMaterials.MANA_GEL.get(), 10),
                Map.entry(ModMaterials.BRINE_JELLY.get(), 10),
                Map.entry(ModMaterials.SULFUR_CORE.get(), 16),
                Map.entry(ModMaterials.BOG_OOZE.get(), 10),
                Map.entry(ModMaterials.RIME_SLIMEBALL.get(), 16),
                Map.entry(ModMaterials.SNAPJAW_PETAL.get(), 8),
                Map.entry(ModMaterials.SPITBLOOM_SAC.get(), 10),
                Map.entry(ModMaterials.THORNWALKER_BARK.get(), 18),
                Map.entry(ModMaterials.RIFT_VINE_TENDRIL.get(), 12),
                Map.entry(ModMaterials.SPORE_MOTHER_CAP.get(), 42),
                Map.entry(ModMaterials.ORC_TUSK.get(), 18),
                Map.entry(ModMaterials.BONECALLER_FETISH.get(), 24),
                Map.entry(ModMaterials.WARG_PELT.get(), 16),
                Map.entry(ModMaterials.WARBOSS_CLEAVER_SHARD.get(), 52),
                Map.entry(ModMaterials.ROOTWALKER_HEART.get(), 22),
                Map.entry(ModMaterials.MOSSBACK_AMBER.get(), 44),
                Map.entry(ModMaterials.DUSK_CLOTH.get(), 24),
                Map.entry(ModMaterials.HEXWEAVER_SIGIL.get(), 34),
                Map.entry(ModMaterials.WYVERN_SCALE.get(), 38),
                Map.entry(ModMaterials.WYVERN_HIDE.get(), 42),
                Map.entry(ModMaterials.WYVERN_BONE.get(), 34),
                Map.entry(ModMaterials.BRIAR_HEARTWOOD.get(), 68),
                Map.entry(ModMaterials.GNAWER_TOOTH.get(), 6),
                Map.entry(ModMaterials.LANTERN_CHITIN.get(), 9),
                Map.entry(ModMaterials.SILKFANG_SILK.get(), 8),
                Map.entry(ModMaterials.LOOM_HEARTSILK.get(), 46),
                Map.entry(ModMaterials.RAMPAGER_TUSK.get(), 16),
                Map.entry(ModMaterials.GRAVEMOTH_DUST.get(), 10),
                Map.entry(ModMaterials.SCALEKIN_SHELL.get(), 14),
                Map.entry(ModMaterials.VOW_EMBER.get(), 20),
                Map.entry(ModMaterials.RIME_SHARD.get(), 15),
                Map.entry(ModMaterials.GRAVE_SALT.get(), 13),
                Map.entry(ModMaterials.DRAKE_SCALE.get(), com.projectzero.mobs.drake.WyrmRules.DRAKE_SCALE_SELL_VALUE),
                Map.entry(ModMaterials.SERPENT_SCALE.get(), com.projectzero.mobs.drake.WyrmRules.SERPENT_SCALE_SELL_VALUE),
                Map.entry(ModMaterials.PUFFBELL_JELLY.get(), com.projectzero.sea.SeaRules.SELL_PUFFBELL_JELLY),
                Map.entry(ModMaterials.LANTERNRAY_WING.get(), com.projectzero.sea.SeaRules.SELL_LANTERNRAY_WING),
                Map.entry(ModMaterials.SNAPPER_JAW.get(), com.projectzero.sea.SeaRules.SELL_SNAPPER_JAW),
                Map.entry(ModMaterials.KELPWARDEN_HIDE.get(), com.projectzero.sea.SeaRules.SELL_KELPWARDEN_HIDE),
                Map.entry(ModMaterials.PLATEHEAD_HELM.get(), com.projectzero.sea.SeaRules.SELL_PLATEHEAD_HELM),
                Map.entry(ModMaterials.SNUFFER_EYE.get(), com.projectzero.sea.SeaRules.SELL_SNUFFER_EYE),
                Map.entry(ModMaterials.SNUFFER_SHELL.get(), com.projectzero.sea.SeaRules.SELL_SNUFFER_SHELL),
                Map.entry(ModMaterials.HOLLOWCRY_PLATE.get(), com.projectzero.sea.SeaRules.SELL_HOLLOWCRY_PLATE),
                Map.entry(ModMaterials.HOLLOWCRY_HOOK.get(), com.projectzero.sea.SeaRules.SELL_HOLLOWCRY_HOOK),
                Map.entry(ModMaterials.HOLLOWCRY_FRILL.get(), com.projectzero.sea.SeaRules.SELL_HOLLOWCRY_FRILL),
                Map.entry(ModMaterials.BARNACLE_SHELL.get(), com.projectzero.sea.SeaRules.SELL_BARNACLE_SHELL),
                Map.entry(ModMaterials.HYDRA_FANG.get(), 62),
                Map.entry(ModMaterials.PEAT_CRUST_PLATE.get(), 54),
                Map.entry(ModMaterials.REGROWTH_GLAND.get(), 88),
                Map.entry(ModMaterials.TARNMARE_MANE.get(), 22),
                Map.entry(ModMaterials.RIVER_STONE_HOOF.get(), 26),
                Map.entry(ModMaterials.GRAVE_WRAP.get(), 14),
                Map.entry(ModMaterials.TALISMAN_SCRAP.get(), 24),
                Map.entry(ModMaterials.BRONZE_QUILL.get(), 18),
                Map.entry(ModMaterials.SNATCHWING_FEATHER.get(), 16),
                Map.entry(ModMaterials.ONESTILT_PLUME.get(), 34),
                Map.entry(ModMaterials.BONE_BEAK.get(), 30),
                Map.entry(ModMaterials.HOOKWING_FEATHER.get(), 32),
                Map.entry(ModMaterials.HOOKED_BEAK.get(), 36),
                Map.entry(ModMaterials.HOARDMAW_COIN_SCALE.get(), 45),
                Map.entry(ModMaterials.MARBLE_SCALE.get(), 58),
                Map.entry(ModMaterials.STONE_SNAKE_LOCK.get(), 64),
                Map.entry(ModMaterials.MISMANE_PELT.get(), 72),
                Map.entry(ModMaterials.RAM_HORN.get(), 66),
                Map.entry(ModMaterials.SERPENT_TAIL_FANG.get(), 70),
                Map.entry(ModMaterials.CHAIN_MANE_LINK.get(), 95),
                Map.entry(ModMaterials.THREE_FANG.get(), 110),
                Map.entry(com.projectzero.den.DenBlocks.AMBERJAW_PLATE.get(), 9),
                Map.entry(com.projectzero.den.DenBlocks.ACID_GLAND.get(), 14),
                Map.entry(com.projectzero.den.DenBlocks.QUEEN_AMBER.get(), 170),
                Map.entry(com.projectzero.den.DenBlocks.HEIR_BLADE.get(), 240),
                Map.entry(com.projectzero.den.DenBlocks.STALKER_EYE.get(), 8),
                Map.entry(com.projectzero.den.DenBlocks.PALE_SILK.get(), 70),
                Map.entry(com.projectzero.den.DenBlocks.ADDER_FANG.get(), 9),
                Map.entry(com.projectzero.den.DenBlocks.RING_SCALE.get(), 120),
                Map.entry(com.projectzero.den.DenBlocks.DRUM_HIDE.get(), 16),
                Map.entry(com.projectzero.den.DenBlocks.HIGHCALLER_HORN.get(), 170),
                Map.entry(com.projectzero.den.DenBlocks.DRAFT_BRASS.get(), 10),
                Map.entry(com.projectzero.den.DenBlocks.DRAFTERS_COMPASS.get(), 150),
                Map.entry(com.projectzero.den.DenBlocks.GILT_SHARD.get(), 11),
                Map.entry(com.projectzero.den.DenBlocks.KINGS_SEAL.get(), 120),
                Map.entry(com.projectzero.den.DenBlocks.PUPPET_STRING.get(), 7),
                Map.entry(com.projectzero.den.DenBlocks.MAESTRA_MASK.get(), 80),
                Map.entry(com.projectzero.den.DenBlocks.PALE_JELLY.get(), 9),
                Map.entry(com.projectzero.den.DenBlocks.HEART_VALVE.get(), 130),
                Map.entry(com.projectzero.den.DenBlocks.TORN_TICKET.get(), 6),
                Map.entry(com.projectzero.den.DenBlocks.CONDUCTOR_LAMP.get(), 75),
                Map.entry(com.projectzero.den.DenBlocks.SPOILED_BLADE.get(), 11),
                Map.entry(com.projectzero.den.DenBlocks.MASTER_HAMMERHEAD.get(), 140),
                Map.entry(com.projectzero.den.DenBlocks.REAPER_TASSEL.get(), 14),
                Map.entry(com.projectzero.den.DenBlocks.JUDGES_BRUSH.get(), 170),
                Map.entry(com.projectzero.den.DenBlocks.STAR_THREAD.get(), 17),
                Map.entry(com.projectzero.den.DenBlocks.FALLEN_CROWN.get(), 230),
                Map.entry(com.projectzero.den.DenBlocks.RIME_ARROWHEAD.get(), 13),
                Map.entry(com.projectzero.den.DenBlocks.HOAR_CROWN.get(), 170),
                Map.entry(com.projectzero.den.DenBlocks.HOLLOW_SIGNET.get(), 13),
                Map.entry(com.projectzero.den.DenBlocks.CRIMSON_CREST.get(), 150),
                Map.entry(ModMaterials.MONSTER_CRYSTAL_E.get(), 40),
                Map.entry(ModMaterials.MONSTER_CRYSTAL_D.get(), 80),
                Map.entry(ModMaterials.MONSTER_CRYSTAL_C.get(), 160),
                Map.entry(ModMaterials.MONSTER_CRYSTAL_B.get(), 320),
                Map.entry(ModMaterials.MONSTER_CRYSTAL_A.get(), 640),
                Map.entry(ModMaterials.MONSTER_CRYSTAL_S.get(), 1280));
        sellValues = built;
        return built;
    }

    public static List<PartDrop> partDrops(EntityType<?> type) {
        if (type == com.projectzero.registry.ModEntities.RIFT_SCAVENGER.get()) return SCAVENGER_DROPS;
        if (type == com.projectzero.registry.ModEntities.RIFTBOUND_SENTINEL.get()) return SENTINEL_DROPS;
        if (type == com.projectzero.registry.ModEntities.RUINHORN.get()) return RUINHORN_DROPS;
        if (type == com.projectzero.registry.ModEntities.VARGHAST.get()) return VARGHAST_DROPS;
        if (type == com.projectzero.registry.ModEntities.TRIMAW.get()) return TRIMAW_DROPS;
        if (type == com.projectzero.registry.ModEntities.NITHRAK.get()) return NITHRAK_DROPS;
        if (type == com.projectzero.registry.ModEntities.GLASSWING.get()) return GLASSWING_DROPS;
        if (type == com.projectzero.registry.ModEntities.RAINMANE.get()) return RAINMANE_DROPS;
        if (type == com.projectzero.registry.ModEntities.JORMUNGAND.get()) return JORMUNGAND_DROPS;
        if (type == com.projectzero.registry.ModEntities.SIREN.get()) return SIREN_DROPS;
        if (com.projectzero.gods.God.byKey(EntityType.getKey(type).getPath()) != null && EntityType.getKey(type).getNamespace().equals(com.projectzero.ProjectZero.MOD_ID)) return godDrops().getOrDefault(type, List.of());
        if (type == com.projectzero.registry.ModEntities.CHARYBDIS.get()) return CHARYBDIS_DROPS;
        if (type == com.projectzero.registry.ModEntities.GOBLIN_HEXER.get()) return GOBLIN_HEXER_DROPS;
        if (type == com.projectzero.registry.ModEntities.GOBLIN_CUTTER.get()
                || type == com.projectzero.registry.ModEntities.GOBLIN_SLINGER.get()
                || type == com.projectzero.registry.ModEntities.GOBLIN_TOTEM_BEARER.get()) return GOBLIN_COMMON_DROPS;
        if (type == com.projectzero.registry.ModEntities.HOBGOBLIN_SHIELDBEARER.get()) return HOBGOBLIN_SHIELDBEARER_DROPS;
        if (type == com.projectzero.registry.ModEntities.HOBGOBLIN_SPEARMAN.get()) return HOBGOBLIN_SPEARMAN_DROPS;
        if (type == com.projectzero.registry.ModEntities.HOBGOBLIN_CAPTAIN.get()) return HOBGOBLIN_CAPTAIN_DROPS;
        if (type == com.projectzero.registry.ModEntities.MIST_MACAQUE.get()) return MACAQUE_DROPS;
        if (type == com.projectzero.registry.ModEntities.HOUZHAN.get()) return HOUZHAN_DROPS;
        if (type == com.projectzero.registry.ModEntities.MANA_SLIME.get()) return MANA_SLIME_DROPS;
        if (type == com.projectzero.registry.ModEntities.BRINE_SLIME.get()) return BRINE_SLIME_DROPS;
        if (type == com.projectzero.registry.ModEntities.SULFUR_SLIME.get()) return SULFUR_SLIME_DROPS;
        if (type == com.projectzero.registry.ModEntities.BOG_SLIME.get()) return BOG_SLIME_DROPS;
        if (type == com.projectzero.registry.ModEntities.RIME_SLIME.get()) return RIME_SLIME_DROPS;
        if (type == com.projectzero.registry.ModEntities.SNAPJAW.get()) return SNAPJAW_DROPS;
        if (type == com.projectzero.registry.ModEntities.SPITBLOOM.get()) return SPITBLOOM_DROPS;
        if (type == com.projectzero.registry.ModEntities.THORNWALKER.get()) return THORNWALKER_DROPS;
        if (type == com.projectzero.registry.ModEntities.RIFT_VINE.get()) return RIFT_VINE_DROPS;
        if (type == com.projectzero.registry.ModEntities.SPORE_MOTHER.get()) return SPORE_MOTHER_DROPS;
        if (type == com.projectzero.registry.ModEntities.ORC_BRUTE.get()
                || type == com.projectzero.registry.ModEntities.ORC_RAVAGER.get()
                || type == com.projectzero.registry.ModEntities.WARG_RIDER.get()) return ORC_COMMON_DROPS;
        if (type == com.projectzero.registry.ModEntities.ORC_BONECALLER.get()) return ORC_BONECALLER_DROPS;
        if (type == com.projectzero.registry.ModEntities.WARG.get()) return WARG_DROPS;
        if (type == com.projectzero.registry.ModEntities.ORC_WARBOSS.get()) return ORC_WARBOSS_DROPS;
        if (type == com.projectzero.registry.ModEntities.ROOTWALKER.get()) return ROOTWALKER_DROPS;
        if (type == com.projectzero.registry.ModEntities.OLD_MOSSBACK.get()) return OLD_MOSSBACK_DROPS;
        if (type == com.projectzero.registry.ModEntities.DUSK_BLADE.get()) return DUSK_BLADE_DROPS;
        if (type == com.projectzero.registry.ModEntities.DUSK_ARCHER.get()
                || type == com.projectzero.registry.ModEntities.DUSK_WARDEN.get()) return DUSKBORN_COMMON_DROPS;
        if (type == com.projectzero.registry.ModEntities.HEXWEAVER.get()
                || type == com.projectzero.registry.ModEntities.DUSKBORN_SPELLBLADE.get()) return HEXWEAVER_DROPS;
        if (type == com.projectzero.registry.ModEntities.YOUNG_WYVERN.get()
                || type == com.projectzero.registry.ModEntities.GLOOMHOLLOW_WYVERN.get()
                || type == com.projectzero.registry.ModEntities.REEDMIRE_WYVERN.get()
                || type == com.projectzero.registry.ModEntities.RIMECREST_WYVERN.get()) return WYVERN_DROPS;
        if (type == com.projectzero.registry.ModEntities.CRAGBACK_DRAKE.get()
                || type == com.projectzero.registry.ModEntities.CINDERHORN_DRAKE.get()
                || type == com.projectzero.registry.ModEntities.HAILWING_DRAKE.get()) return DRAKE_DROPS;
        if (type == com.projectzero.registry.ModEntities.STORMTHREAD_SERPENT.get()) return SERPENT_DROPS;
        if (type == com.projectzero.registry.ModEntities.BRIARHOLD.get()) return BRIARHOLD_DROPS;
        if (type == com.projectzero.registry.ModEntities.CRYSTAL_GNAWER.get()) return GNAWER_DROPS;
        if (type == com.projectzero.registry.ModEntities.LANTERN_CRAWLER.get()) return CRAWLER_DROPS;
        if (type == com.projectzero.registry.ModEntities.SILKFANG_BROOD.get()) return BROOD_DROPS;
        if (type == com.projectzero.registry.ModEntities.LOOM_MATRON.get()) return MATRON_DROPS;
        if (type == com.projectzero.registry.ModEntities.TUSKED_RAMPAGER.get()) return RAMPAGER_DROPS;
        if (type == com.projectzero.registry.ModEntities.GRAVEMOTH.get()) return GRAVEMOTH_DROPS;
        if (type == com.projectzero.registry.ModEntities.SCALEKIN_WARRIOR.get() || type == com.projectzero.registry.ModEntities.SCALEKIN_SPITTER.get()
                || type == com.projectzero.registry.ModEntities.SCALEKIN_BROOD_PRIEST.get()) return SCALEKIN_DROPS;
        if (type == com.projectzero.registry.ModEntities.VOWLESS_SWORN.get()) return VOWLESS_SWORN_DROPS;
        if (type == com.projectzero.registry.ModEntities.VOWLESS_LANCER.get()) return VOWLESS_DROPS;
        if (type == com.projectzero.registry.ModEntities.VOWLESS_BANNERET.get()) return BANNERET_DROPS;
        if (type == com.projectzero.registry.ModEntities.RIME_HUSK.get()) return RIME_HUSK_DROPS;
        if (type == com.projectzero.registry.ModEntities.SALT_WALKER.get()) return SALT_WALKER_DROPS;
        if (type == com.projectzero.myth.MythEntities.TARNMARE.get()) return TARNMARE_DROPS;
        if (type == com.projectzero.myth.MythEntities.STIFFWALKER.get()
                || type == com.projectzero.myth.MythEntities.GRAVEWRAPPED.get()
                || type == com.projectzero.myth.MythEntities.TALISMAN_TORN.get()) return STIFFWALKER_DROPS;
        if (type == com.projectzero.myth.MythEntities.SHRIKEFLOCK.get()) return SHRIKEFLOCK_DROPS;
        if (type == com.projectzero.myth.MythEntities.SNATCHWING.get()) return SNATCHWING_DROPS;
        if (type == com.projectzero.myth.MythEntities.ONESTILT.get()) return ONESTILT_DROPS;
        if (type == com.projectzero.myth.MythEntities.HOOKWING.get()) return HOOKWING_DROPS;
        if (type == com.projectzero.myth.MythEntities.HOARDMAW.get()) return HOARDMAW_DROPS;
        if (type == com.projectzero.myth.MythEntities.MARBLEWIDOW.get()) return MARBLEWIDOW_DROPS;
        if (type == com.projectzero.myth.MythEntities.MISMANE.get()) return MISMANE_DROPS;
        if (type == com.projectzero.myth.MythEntities.THRICEMAW.get()) return THRICEMAW_DROPS;
        return VANILLA_PART_DROPS.getOrDefault(type, List.of());
    }

    public static int crystalChancePercent(GateRank rank) {
        return Math.min(MAX_CRYSTAL_DROP_PERCENT,
                CRYSTAL_DROP_BASE_PERCENT + rank.ordinal() * CRYSTAL_DROP_PERCENT_PER_RANK);
    }

    /** Returns the future merchant value, or zero for items outside the material system. */
    public static int sellValue(Item item) {
        return sellValues().getOrDefault(item, 0);
    }
}
