package com.projectzero.registry;

import com.projectzero.ProjectZero;
import com.projectzero.gates.AncientGateFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** World generation features. Placement lives in data/projectzero/worldgen and forge/biome_modifier. */
public final class ModFeatures {
    private ModFeatures() {}

    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, ProjectZero.MOD_ID);

    /** Rare ancient gate in a stone ring on a dais (see gates/AncientGate). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ANCIENT_GATE =
            FEATURES.register("ancient_gate", AncientGateFeature::new);

    /** Giant elven-style tree for the Elderwood (see worldgen/ElderTreeFeature). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ELDER_TREE =
            FEATURES.register("elder_tree", com.projectzero.worldgen.ElderTreeFeature::new);

    /** Fallen tree trunk with an optional stump; the log block comes from the config. */
    public static final RegistryObject<Feature<net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration>> FALLEN_LOG =
            FEATURES.register("fallen_log", com.projectzero.worldgen.FallenLogFeature::new);
    /** Half-buried boulder of the configured block. */
    public static final RegistryObject<Feature<net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration>> BOULDER =
            FEATURES.register("boulder", com.projectzero.worldgen.BoulderFeature::new);

    /** Undergrowth in two layers: spaced tall plants with small ones filling in around them. */
    public static final RegistryObject<Feature<com.projectzero.worldgen.LayeredPatchFeature.Config>> LAYERED_PATCH =
            FEATURES.register("layered_patch", com.projectzero.worldgen.LayeredPatchFeature::new);

    /** Giant 28-48 block mushrooms with glowing gills (Capwood). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MEGA_MUSHROOM =
            FEATURES.register("mega_mushroom", com.projectzero.worldgen.MegaMushroomFeature::new);
    /** Sheer stone pillars with pines on top (Sky Pillars). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> STONE_SPIRE =
            FEATURES.register("stone_spire", com.projectzero.worldgen.StoneSpireFeature::new);
    /** Floating islands with hanging vines and waterfalls (Skyfall Isles). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FLOATING_ISLAND =
            FEATURES.register("floating_island", com.projectzero.worldgen.FloatingIslandFeature::new);
    /** Banded natural arches with mossy valley-floor boulder heaps (Sky Pillars). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SKY_ARCH =
            FEATURES.register("sky_arch", com.projectzero.worldgen.SkyArchFeature::new);

    /** Wild wyrm nests: a bowl of the kind's materials with eggs and a guarding adult (DESIGN-DOCUMENT §26d). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GLOOMHOLLOW_WYVERN_NEST = nest("gloomhollow_wyvern_nest",
            com.projectzero.mobs.drake.WyrmKind.GLOOMHOLLOW_WYVERN);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> REEDMIRE_WYVERN_NEST = nest("reedmire_wyvern_nest",
            com.projectzero.mobs.drake.WyrmKind.REEDMIRE_WYVERN);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> RIMECREST_WYVERN_NEST = nest("rimecrest_wyvern_nest",
            com.projectzero.mobs.drake.WyrmKind.RIMECREST_WYVERN);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CRAGBACK_DRAKE_NEST = nest("cragback_drake_nest",
            com.projectzero.mobs.drake.WyrmKind.CRAGBACK_DRAKE);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CINDERHORN_DRAKE_NEST = nest("cinderhorn_drake_nest",
            com.projectzero.mobs.drake.WyrmKind.CINDERHORN_DRAKE);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SUNCOWL_DRAKE_NEST = nest("suncowl_drake_nest",
            com.projectzero.mobs.drake.WyrmKind.SUNCOWL_DRAKE);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BELLMANE_DRAKE_NEST = nest("bellmane_drake_nest",
            com.projectzero.mobs.drake.WyrmKind.BELLMANE_DRAKE);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SKERRYFIN_DRAKE_NEST = nest("skerryfin_drake_nest",
            com.projectzero.mobs.drake.WyrmKind.SKERRYFIN_DRAKE);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> KILNHEART_DRAKE_NEST = nest("kilnheart_drake_nest",
            com.projectzero.mobs.drake.WyrmKind.KILNHEART_DRAKE);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> STORMTHREAD_SERPENT_NEST = nest("stormthread_serpent_nest",
            com.projectzero.mobs.drake.WyrmKind.STORMTHREAD_SERPENT);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> HAILWING_DRAKE_NEST = nest("hailwing_drake_nest",
            com.projectzero.mobs.drake.WyrmKind.HAILWING);

    private static RegistryObject<Feature<NoneFeatureConfiguration>> nest(String id, com.projectzero.mobs.drake.WyrmKind kind) {
        return FEATURES.register(id, () -> new com.projectzero.mobs.drake.nest.WyrmNestFeature(kind));
    }

    // Round 3 biomes.
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BAOBAB =
            FEATURES.register("baobab", com.projectzero.worldgen.BaobabFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TERMITE_MOUND =
            FEATURES.register("termite_mound", com.projectzero.worldgen.TermiteMoundFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TSINGY =
            FEATURES.register("tsingy", com.projectzero.worldgen.TsingyFeature::new);
    /** Sea stacks on cool coasts (DESIGN-DOCUMENT §15b). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SEA_STACK =
            FEATURES.register("sea_stack", com.projectzero.worldgen.SeaStackFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> KARST_TOWER =
            FEATURES.register("karst_tower", com.projectzero.worldgen.KarstTowerFeature::new);
    /** Low limestone islets with sand coves in the Karst Tower Bay. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> KARST_ISLET =
            FEATURES.register("karst_islet", com.projectzero.worldgen.KarstIsletFeature::new);
    /** Occasional sea arches rising from the shallow bay floor. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> KARST_SEA_ARCH =
            FEATURES.register("karst_sea_arch", com.projectzero.worldgen.KarstSeaArchFeature::new);

    // Round 4 biomes.
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SALT_POOL =
            FEATURES.register("salt_pool", com.projectzero.worldgen.SaltPoolFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GEYSER =
            FEATURES.register("geyser", com.projectzero.worldgen.GeyserFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ICE_ARCH =
            FEATURES.register("ice_arch", com.projectzero.worldgen.IceArchFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CRYSTAL_OUTCROP =
            FEATURES.register("crystal_outcrop", com.projectzero.worldgen.CrystalOutcropFeature::new);

    // Round 5 biomes.
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MANA_WASTE =
            FEATURES.register("mana_waste", com.projectzero.worldgen.ManaWasteFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DEAD_TREE =
            FEATURES.register("dead_tree", com.projectzero.worldgen.DeadTreeFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GIANT_BAMBOO =
            FEATURES.register("giant_bamboo", com.projectzero.worldgen.GiantBambooFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SUNKEN_RUIN =
            FEATURES.register("sunken_ruin", com.projectzero.worldgen.SunkenRuinFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SHATTERED_PLATEAU =
            FEATURES.register("shattered_plateau", com.projectzero.worldgen.ShatteredPlateauFeature::shape);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SHATTERED_SKY =
            FEATURES.register("shattered_sky", com.projectzero.worldgen.ShatteredPlateauFeature::sky);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FIREFLY_BUSH =
            FEATURES.register("firefly_bush", com.projectzero.worldgen.FireflyBushFeature::new);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TALLY_RUIN =
            FEATURES.register("tally_ruin", com.projectzero.worldgen.TallyRuinFeature::new);

    // Polish pass.
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BONE_REMAINS =
            FEATURES.register("bone_remains", com.projectzero.worldgen.BoneRemainsFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> KOPJE =
            FEATURES.register("kopje", com.projectzero.worldgen.KopjeFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SALT_MOUND =
            FEATURES.register("salt_mound", com.projectzero.worldgen.SaltMoundFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TRAVERTINE_TERRACE =
            FEATURES.register("travertine_terrace", com.projectzero.worldgen.TravertineTerraceFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FROZEN_POND =
            FEATURES.register("frozen_pond", com.projectzero.worldgen.FrozenPondFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> KOI_POND =
            FEATURES.register("koi_pond", com.projectzero.koi.KoiPondFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MANA_CRATER =
            FEATURES.register("mana_crater", com.projectzero.worldgen.ManaCraterFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FAIRY_RING =
            FEATURES.register("fairy_ring", com.projectzero.worldgen.FairyRingFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ELVEN_RUIN =
            FEATURES.register("elven_ruin", com.projectzero.worldgen.ElvenRuinFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TREE_FERN =
            FEATURES.register("tree_fern", com.projectzero.worldgen.TreeFernFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ICE_SHARD =
            FEATURES.register("ice_shard", com.projectzero.worldgen.IceShardFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> STILT_HUT =
            FEATURES.register("stilt_hut", com.projectzero.worldgen.StiltHutFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BRINE_REEDS =
            FEATURES.register("brine_reeds", com.projectzero.worldgen.BrineReedsFeature::new);

    /** Crooked Thornwood grove tree and Bloodmoon grass undergrowth. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> THORNWOOD =
            FEATURES.register("thornwood", com.projectzero.worldgen.ThornwoodFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BLOODMOON_GRASS =
            FEATURES.register("bloodmoon_grass", com.projectzero.worldgen.BloodmoonGrassFeature::new);

    /** Builds outer chunks (>8 chunks from start) of Tier 2–4 CivilizationStructures (§16a). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CIVILIZATION_SLICE =
            FEATURES.register("civilization_slice", com.projectzero.worldgen.civ.CivilizationSliceFeature::new);

    /** Overland railway between towns, laid chunk by chunk (§16f). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> RAIL_LINE =
            FEATURES.register("rail_line", com.projectzero.worldgen.rail.RailLineFeature::new);

    /** Lowland lake clusters linked to rivers with rocky banks (DESIGN-DOCUMENT §15b). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> INLAND_LAKE =
            FEATURES.register("inland_lake", com.projectzero.worldgen.InlandLakeFeature::new);

    /** Vanilla's lake, kept out of towns: data/minecraft/worldgen/configured_feature/lake_lava.json uses it (§16a). */
    public static final RegistryObject<Feature<net.minecraft.world.level.levelgen.feature.LakeFeature.Configuration>> TOWN_SAFE_LAKE =
            FEATURES.register("town_safe_lake", com.projectzero.worldgen.TownSafeLakeFeature::new);

    /** Third continent (§36e): bent, flat-topped mountain pines, and flooded farm terraces. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MOUNTAIN_PINE =
            FEATURES.register("mountain_pine", com.projectzero.worldgen.MountainPineFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> RICE_PADDY =
            FEATURES.register("rice_paddy", com.projectzero.worldgen.RicePaddyFeature::new);

    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<?>> TREE_DECORATORS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.TREE_DECORATOR_TYPE, ProjectZero.MOD_ID);
    /** Buttress roots at the base of a tree (see worldgen/RootsDecorator). */
    public static final RegistryObject<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<com.projectzero.worldgen.RootsDecorator>> ROOTS =
            TREE_DECORATORS.register("roots", () -> new net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<>(com.projectzero.worldgen.RootsDecorator.CODEC));

    public static final DeferredRegister<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>> PLACEMENT_MODIFIERS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.PLACEMENT_MODIFIER_TYPE, ProjectZero.MOD_ID);
    /** Alpine tree line filter (thinning y 200..230, stopping at 230). */
    public static final RegistryObject<net.minecraft.world.level.levelgen.placement.PlacementModifierType<com.projectzero.worldgen.TreeLinePlacementFilter>> TREE_LINE =
            PLACEMENT_MODIFIERS.register("tree_line", () -> () -> com.projectzero.worldgen.TreeLinePlacementFilter.CODEC);
    /** One site in each square of the land, for small builds that must be rare. */
    public static final RegistryObject<net.minecraft.world.level.levelgen.placement.PlacementModifierType<com.projectzero.worldgen.LoneSiteFilter>> LONE_SITE =
            PLACEMENT_MODIFIERS.register("lone_site", () -> () -> com.projectzero.worldgen.LoneSiteFilter.CODEC);
}
