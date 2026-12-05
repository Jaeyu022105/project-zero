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
    private static final List<PartDrop> GOBLIN_COMMON_DROPS =
            List.of(new PartDrop(ModMaterials.GOBLIN_EAR, GOBLIN_EAR_CHANCE));
    private static final List<PartDrop> GOBLIN_HEXER_DROPS = List.of(
            new PartDrop(ModMaterials.GOBLIN_EAR, GOBLIN_EAR_CHANCE),
            new PartDrop(ModMaterials.HEXERS_CHARM, HEXERS_CHARM_CHANCE));
    private static final List<PartDrop> HOBGOBLIN_SHIELDBEARER_DROPS =
            List.of(new PartDrop(ModMaterials.HOBGOBLIN_SHIELD_BOSS, HOBGOBLIN_SHIELD_BOSS_CHANCE));
    private static final List<PartDrop> HOBGOBLIN_CAPTAIN_DROPS =
            List.of(new PartDrop(ModMaterials.CAPTAINS_HORN, CAPTAINS_HORN_CHANCE));
    private static final List<PartDrop> MACAQUE_DROPS =
            List.of(new PartDrop(ModMaterials.CLOUDSTEP_FUR, CLOUDSTEP_FUR_CHANCE));
    private static final List<PartDrop> HOUZHAN_DROPS = List.of(
            new PartDrop(ModMaterials.CLOUDSTEP_FUR, 0.90F),
            new PartDrop(ModMaterials.PILLARSTONE_PLATE, PILLARSTONE_PLATE_CHANCE));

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
                Map.entry(ModMaterials.GOBLIN_EAR.get(), 3),
                Map.entry(ModMaterials.HEXERS_CHARM.get(), 12),
                Map.entry(ModMaterials.TOTEM_SHARD.get(), 10),
                Map.entry(ModMaterials.HOBGOBLIN_SHIELD_BOSS.get(), 18),
                Map.entry(ModMaterials.CAPTAINS_HORN.get(), 60),
                Map.entry(ModMaterials.CLOUDSTEP_FUR.get(), 14),
                Map.entry(ModMaterials.PILLARSTONE_PLATE.get(), 48),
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
        if (type == com.projectzero.registry.ModEntities.GOBLIN_HEXER.get()) return GOBLIN_HEXER_DROPS;
        if (type == com.projectzero.registry.ModEntities.GOBLIN_CUTTER.get()
                || type == com.projectzero.registry.ModEntities.GOBLIN_SLINGER.get()
                || type == com.projectzero.registry.ModEntities.GOBLIN_TOTEM_BEARER.get()) return GOBLIN_COMMON_DROPS;
        if (type == com.projectzero.registry.ModEntities.HOBGOBLIN_SHIELDBEARER.get()) return HOBGOBLIN_SHIELDBEARER_DROPS;
        if (type == com.projectzero.registry.ModEntities.HOBGOBLIN_CAPTAIN.get()) return HOBGOBLIN_CAPTAIN_DROPS;
        if (type == com.projectzero.registry.ModEntities.MIST_MACAQUE.get()) return MACAQUE_DROPS;
        if (type == com.projectzero.registry.ModEntities.HOUZHAN.get()) return HOUZHAN_DROPS;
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
