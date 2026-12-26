package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Our overworld biomes. Each biome is data (data/projectzero/worldgen/biome/*.json); this class
 * holds their keys. {@link ProjectZeroRegion} places them in the world through TerraBlender and
 * {@link ModSurfaceRules} paints their ground.
 */
public final class ModBiomes {
    private ModBiomes() {}

    /** Giant-mushroom woods: huge caps among dark oaks, mycelium and podzol floor, drifting spores. */
    public static final ResourceKey<Biome> CAPWOOD = key("capwood");
    /** Elven woods: giant pale elder trees with leaf-cloud crowns and glowing berry vines, birch between them. */
    public static final ResourceKey<Biome> ELDERWOOD = key("elderwood");
    /** Sheer stone pillars over misty green valleys, pines and vines on top. */
    public static final ResourceKey<Biome> SKY_PILLARS = key("sky_pillars");
    /** Floating islands with waterfalls over lush flowered land. */
    public static final ResourceKey<Biome> SKYFALL_ISLES = key("skyfall_isles");

    /** Moss-draped giant trees in constant fog, hanging roots, waterfalls off every slope. */
    public static final ResourceKey<Biome> CLOUD_FOREST = key("cloud_forest");
    /** Dry golden grass under fat bottle-trunk baobabs, termite mounds and red earth. */
    public static final ResourceKey<Biome> BAOBAB_SAVANNA = key("baobab_savanna");
    /** Fields of razor-thin limestone needles with narrow slots between them. */
    public static final ResourceKey<Biome> TSINGY = key("tsingy");
    /** Jungle-topped limestone towers standing in emerald water. */
    public static final ResourceKey<Biome> KARST_BAY = key("karst_bay");

    /** White salt crust under a still sheet of water that mirrors the sky. */
    public static final ResourceKey<Biome> SALT_FLATS = key("salt_flats");
    /** Rainbow hot springs, steam and launching vents among old pines. */
    public static final ResourceKey<Biome> GEYSER_BASIN = key("geyser_basin");
    /** Blue-ice arches and frozen waterfalls among the ice spikes. */
    public static final ResourceKey<Biome> ICE_CATHEDRAL = key("ice_cathedral");
    /** Snow fields broken by glowing mana-crystal outcrops. */
    public static final ResourceKey<Biome> CRYSTAL_TUNDRA = key("crystal_tundra");

    /** Land around a long-dead gate: crystallised ground, rocks hanging in the air, broken gate rings. */
    public static final ResourceKey<Biome> MANA_WASTES = key("mana_wastes");
    /** Dark red grass and dead trees under a blood-red sky. A high-rank danger zone. */
    public static final ResourceKey<Biome> BLOODMOON_STEPPE = key("bloodmoon_steppe");
    /** Giant bamboo with spirit lanterns among the last cherry trees. */
    public static final ResourceKey<Biome> SPIRIT_BAMBOO = key("spirit_bamboo");
    /** Half-drowned towers, columns and statues of an older civilisation among the mangroves. */
    public static final ResourceKey<Biome> SUNKEN_MARSH = key("sunken_marsh");
    /** A plateau split by deep chasms, with broken-off slabs hanging over them. */
    public static final ResourceKey<Biome> SHATTERED_PLATEAU = key("shattered_plateau");

    // ---- The second continent (§36). Laid out by worldgen/continent/ContinentBiomeSource, not TerraBlender; the data
    // comes from tools/worldgen/continent_two.py.
    /** Rolling, bright green open land; the second continent's farmland. */
    public static final ResourceKey<Biome> EMERALD_DOWNS = key("emerald_downs");
    /** High moor of faded grass thick with flowers. */
    public static final ResourceKey<Biome> HEATHER_MOOR = key("heather_moor");
    /** Woods in standing autumn: amber crowns over yellow grass. */
    public static final ResourceKey<Biome> AMBERWOOD = key("amberwood");
    /** Flower woods with pink-tinted leaves. */
    public static final ResourceKey<Biome> BLOSSOM_VALE = key("blossom_vale");
    /** Dense dark-green woods under a dim sky. */
    public static final ResourceKey<Biome> GLOAMWOOD = key("gloamwood");
    /** Flooded woods in teal water. */
    public static final ResourceKey<Biome> DROWNED_GROVE = key("drowned_grove");
    /** Cool blue-green pine country. */
    public static final ResourceKey<Biome> FROSTPINE_HEIGHTS = key("frostpine_heights");
    /** Snowed-in pale firs. */
    public static final ResourceKey<Biome> PALEFIR_WILDS = key("palefir_wilds");
    /** Open snow. */
    public static final ResourceKey<Biome> WHITE_REACH = key("white_reach");
    /** Copper-coloured dry grass and acacias. */
    public static final ResourceKey<Biome> COPPER_STEPPE = key("copper_steppe");
    /** Pale sand under haze. */
    public static final ResourceKey<Biome> GLASSWIND_DESERT = key("glasswind_desert");
    /** Banded clay mesas. */
    public static final ResourceKey<Biome> PAINTED_MESAS = key("painted_mesas");
    /** Wet, deep green jungle. */
    public static final ResourceKey<Biome> RAINVEIL_JUNGLE = key("rainveil_jungle");
    /** Bare windswept hills. */
    public static final ResourceKey<Biome> GREYWIND_HEIGHTS = key("greywind_heights");
    /** Rocky coast. */
    public static final ResourceKey<Biome> BASALT_SHORE = key("basalt_shore");

    // ---- The third continent (§36e). Laid out by worldgen/continent/SkyBiomeSource; the data comes from
    // tools/worldgen/continent_three.py.
    /** Soft green valley floors between the ranges; most temple towns stand here. */
    public static final ResourceKey<Biome> JADE_VALE = key("jade_vale");
    /** Hills cut into farm terraces, some of them flooded. */
    public static final ResourceKey<Biome> LADDER_FIELDS = key("ladder_fields");
    /** Wet lowland of ponds, willows and lotus. */
    public static final ResourceKey<Biome> LOTUS_MERE = key("lotus_mere");
    /** Warm valleys under pink blossom. */
    public static final ResourceKey<Biome> PEACHBLOOM_HOLLOW = key("peachbloom_hollow");
    /** Woods of red maple. */
    public static final ResourceKey<Biome> REDMAPLE_WOODS = key("redmaple_woods");
    /** Dense bamboo that never stops rustling. */
    public static final ResourceKey<Biome> WHISPER_BAMBOO = key("whisper_bamboo");
    /** Huge old conifers over moss. */
    public static final ResourceKey<Biome> OLD_CEDAR_SHADE = key("old_cedar_shade");
    /** The flanks of the ranges: bent pines on pale rock, often inside the cloud sea. */
    public static final ResourceKey<Biome> MISTPINE_SLOPES = key("mistpine_slopes");
    /** High flat grassland under a big sky. */
    public static final ResourceKey<Biome> PRAYER_STEPPE = key("prayer_steppe");
    /** The cold end of the highlands. */
    public static final ResourceKey<Biome> STILLSNOW_PLATEAU = key("stillsnow_plateau");
    /** Sheer stone columns that rise out of deep woods through the cloud sea. */
    public static final ResourceKey<Biome> CLOUD_COLUMNS = key("cloud_columns");
    /** White peaks standing out of the clouds. */
    public static final ResourceKey<Biome> CLOUD_SEA_PEAKS = key("cloud_sea_peaks");

    // ---- The fourth continent (§36k). Laid out by worldgen/continent/IsleBiomeSource; the data comes from
    // tools/worldgen/continent_four.py.
    /** Low green shore land; most of the towns stand here. */
    public static final ResourceKey<Biome> GREENHOLM = key("greenholm");
    /** Open moor of faded grass and flowers. */
    public static final ResourceKey<Biome> LING_MOOR = key("ling_moor");
    /** Light birch woods. */
    public static final ResourceKey<Biome> BIRKSHADE = key("birkshade");
    /** Dark conifer woods. */
    public static final ResourceKey<Biome> PINEFELL = key("pinefell");
    /** Bare grey mountain sides. */
    public static final ResourceKey<Biome> GREYFELL = key("greyfell");
    /** Snow and rock above the snow line. */
    public static final ResourceKey<Biome> WHITEFELL = key("whitefell");
    /** An ice cap: flat snow over ice, broken off at its edges. */
    public static final ResourceKey<Biome> HOARCAP = key("hoarcap");
    /** Beaches of black sand. */
    public static final ResourceKey<Biome> BLACK_STRAND = key("black_strand");
    /** Deep, still sea water between steep walls. */
    public static final ResourceKey<Biome> FJORD = key("fjord");
    /** The ash and basalt of a living volcano; dragons nest here. */
    public static final ResourceKey<Biome> CINDERLANDS = key("cinderlands");
    /** Running lava, and the lake it comes from. */
    public static final ResourceKey<Biome> EMBERFLOW = key("emberflow");
    public static final ResourceKey<Biome> CRATER_LAKE = key("crater_lake");
    /** Old lava under moss, with hot springs. */
    public static final ResourceKey<Biome> MOSSLAVA = key("mosslava");

    private static final java.util.Set<ResourceKey<Biome>> CONTINENT_FOUR = java.util.Set.of(
            GREENHOLM, LING_MOOR, BIRKSHADE, PINEFELL, GREYFELL, WHITEFELL, HOARCAP,
            BLACK_STRAND, FJORD, CINDERLANDS, EMBERFLOW, MOSSLAVA, CRATER_LAKE);

    public static boolean isContinentFour(ResourceKey<Biome> biome) {
        return CONTINENT_FOUR.contains(biome);
    }

    private static final java.util.Set<ResourceKey<Biome>> CONTINENT_THREE = java.util.Set.of(
            JADE_VALE, LADDER_FIELDS, LOTUS_MERE, PEACHBLOOM_HOLLOW, REDMAPLE_WOODS, WHISPER_BAMBOO, OLD_CEDAR_SHADE,
            MISTPINE_SLOPES, PRAYER_STEPPE, STILLSNOW_PLATEAU, CLOUD_COLUMNS, CLOUD_SEA_PEAKS);

    public static boolean isContinentThree(ResourceKey<Biome> biome) {
        return CONTINENT_THREE.contains(biome);
    }

    private static final java.util.Set<ResourceKey<Biome>> CONTINENT_TWO = java.util.Set.of(
            EMERALD_DOWNS, HEATHER_MOOR, AMBERWOOD, BLOSSOM_VALE, GLOAMWOOD,
            DROWNED_GROVE, FROSTPINE_HEIGHTS, PALEFIR_WILDS, WHITE_REACH, COPPER_STEPPE,
            GLASSWIND_DESERT, PAINTED_MESAS, RAINVEIL_JUNGLE, GREYWIND_HEIGHTS, BASALT_SHORE);

    public static boolean isContinentTwo(ResourceKey<Biome> biome) {
        return CONTINENT_TWO.contains(biome);
    }

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, ProjectZero.id(name));
    }
}
