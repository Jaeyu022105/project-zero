package com.projectzero.worldgen;

import com.projectzero.worldgen.terrain.Hollows;
import com.projectzero.worldgen.terrain.SteepGround;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.placement.CaveSurface;

/** Ground cover for our biomes and overworld cliffs/alpine peaks, registered through TerraBlender. */
public final class ModSurfaceRules {
    private ModSurfaceRules() {}

    private static final SurfaceRules.RuleSource MYCELIUM = SurfaceRules.state(Blocks.MYCELIUM.defaultBlockState());
    private static final SurfaceRules.RuleSource PODZOL = SurfaceRules.state(Blocks.PODZOL.defaultBlockState());
    private static final SurfaceRules.RuleSource COARSE_DIRT = SurfaceRules.state(Blocks.COARSE_DIRT.defaultBlockState());
    private static final SurfaceRules.RuleSource TERRACOTTA = SurfaceRules.state(Blocks.TERRACOTTA.defaultBlockState());
    private static final SurfaceRules.RuleSource SNOW_BLOCK = SurfaceRules.state(Blocks.SNOW_BLOCK.defaultBlockState());
    private static final SurfaceRules.RuleSource STONE = SurfaceRules.state(Blocks.STONE.defaultBlockState());
    private static final SurfaceRules.RuleSource ANDESITE = SurfaceRules.state(Blocks.ANDESITE.defaultBlockState());
    private static final SurfaceRules.RuleSource TUFF = SurfaceRules.state(Blocks.TUFF.defaultBlockState());
    private static final SurfaceRules.RuleSource CALCITE = SurfaceRules.state(Blocks.CALCITE.defaultBlockState());
    private static final SurfaceRules.RuleSource DIORITE = SurfaceRules.state(Blocks.DIORITE.defaultBlockState());
    private static final SurfaceRules.RuleSource ROCK_BANDS = buildRockBands(0, 47);

    // Built lazily (blocks registered by then): surface rules are created during common setup.
    private static SurfaceRules.RuleSource LIMESTONE;

    /**
     * Balanced binary tree of undulating horizontal rock strata (y 64..352, 6-block bands with
     * surfaceDepthMultiplier=2 so bands wave smoothly across cliff faces) in O(log N) comparisons.
     */
    private static SurfaceRules.RuleSource buildRockBands(int lo, int hi) {
        if (lo == hi) {
            int bandY = 64 + lo * 6;
            return switch (lo % 9) {
                case 0, 4 -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.45D), ANDESITE),
                        TUFF);
                case 1, 3, 6 -> ANDESITE;
                case 2 -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(bandY + 4), 2),
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.CALCITE, -0.35D), CALCITE)),
                        STONE);
                default -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.35D), ANDESITE),
                        STONE);
            };
        }
        int mid = (lo + hi + 1) / 2;
        int midY = 64 + mid * 6;
        return SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(midY), 2), buildRockBands(mid, hi)),
                buildRockBands(lo, mid - 1));
    }

    /**
     * Snow, then loose rock, as they gather on a great range (DESIGN-DOCUMENT §45); goes before the bare rock of steep
     * ground. Snow lies from {@code line} up, hangs far lower in the gullies and leaves the ribs bare. Under it the
     * gullies' beds hold what frost broke off above, where the slope is gentle enough for it to stay.
     */
    private static SurfaceRules.RuleSource gathered(int line, int looseFrom, SurfaceRules.RuleSource stones) {
        SurfaceRules.RuleSource loose = SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.30D), stones),
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.35D), state(Blocks.GRAVEL)),
                COARSE_DIRT);
        return SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                Hollows.above(line, 58, 30, 1.25, 1.6, SNOW_BLOCK),
                SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, Hollows.inBeds(looseFrom, 0.16, 1.1, loose))));
    }

    /** The third continent's rock, y 64..568: grey stone below, paler granite the higher it stands. */
    private static SurfaceRules.RuleSource buildPaleBands(int lo, int hi) {
        if (lo == hi) {
            boolean high = lo > 26;
            return switch (Math.floorMod(lo * 7 + lo / 5, 11)) {
                case 0, 6 -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.2D), high ? CALCITE : TUFF), high ? DIORITE : ANDESITE);
                case 2, 9 -> high ? DIORITE : ANDESITE;
                case 4 -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.CALCITE, -0.2D), high ? CALCITE : DIORITE), STONE);
                default -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.4D), ANDESITE), STONE);
            };
        }
        int mid = (lo + hi + 1) / 2;
        return SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(64 + mid * 6), 2), buildPaleBands(mid, hi)),
                buildPaleBands(lo, mid - 1));
    }

    /**
     * Ground of the third continent (§36e), after bedrock and before vanilla's grass and dirt. Rock on everything steep,
     * whichever way it faces; snow lies above y 286 to 306 with rock ribs through it; under that a belt of scree.
     * The stone columns keep their green tops, and the highlands (y ~200) stay grass.
     */
    public static SurfaceRules.RuleSource skyRock() {
        SurfaceRules.RuleSource bands = buildPaleBands(0, 83);
        return skySurface(bands);
    }

    /** What lies on the third continent's ranges, before {@link #skyRock} (§45). */
    public static SurfaceRules.RuleSource skyGathered() {
        return SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.isBiome(ModBiomes.CLOUD_COLUMNS)),
                skySurface(gathered(296, 176, state(Blocks.ANDESITE))));
    }

    /** The third continent's snow above y 286 to 306 and scree below it (§36e); its stone columns keep their green tops. */
    public static SurfaceRules.RuleSource skyCaps() {
        SurfaceRules.RuleSource rock = buildPaleBands(0, 83);
        return SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(240), 0), skySurface(
                SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.isBiome(ModBiomes.CLOUD_COLUMNS)),
                        SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                                // over the snow line whatever the snow has left is bare rock
                                SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.verticalGradient("projectzero:sky_snow",
                                        VerticalAnchor.absolute(286), VerticalAnchor.absolute(306))), rock),
                                SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.verticalGradient("projectzero:sky_scree",
                                        VerticalAnchor.absolute(246), VerticalAnchor.absolute(290))),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.15D), rock)))))));
    }

    /** The fourth continent's rock, y 64..568: dark lava rock in bands, greyer the higher it stands. */
    private static SurfaceRules.RuleSource buildDarkBands(int lo, int hi) {
        if (lo == hi) {
            boolean high = lo > 22;
            return switch (Math.floorMod(lo * 5 + lo / 4, 9)) {
                case 0, 5 -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.2D), TUFF), high ? ANDESITE : state(Blocks.DEEPSLATE));
                case 2 -> high ? TUFF : state(Blocks.SMOOTH_BASALT);
                case 4, 7 -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.35D), ANDESITE), TUFF);
                default -> SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.3D), ANDESITE), STONE);
            };
        }
        int mid = (lo + hi + 1) / 2;
        return SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(64 + mid * 6), 2), buildDarkBands(mid, hi)),
                buildDarkBands(lo, mid - 1));
    }

    /**
     * Ground of the fourth continent (§36k), after bedrock and before vanilla's grass and dirt: lava in its beds, ash and
     * basalt on the volcanoes, moss on old lava, black sand on the shores and under the shallows, ice on the caps, dark
     * banded rock on everything steep, and snow from y 196 to 222 up.
     */
    public static SurfaceRules.RuleSource isleGround() {
        SurfaceRules.RuleSource bands = buildDarkBands(0, 83), blackSand = state(com.projectzero.registry.ModNature.BLACK_SAND.get()),
                cinder = state(com.projectzero.registry.ModNature.CINDER.get()), basalt = state(Blocks.SMOOTH_BASALT), black = state(Blocks.BLACKSTONE);
        SurfaceRules.ConditionSource top = SurfaceRules.ON_FLOOR, under = SurfaceRules.stoneDepthCheck(3, true, CaveSurface.FLOOR),
                dry = SurfaceRules.waterBlockCheck(-1, 0);
        SurfaceRules.RuleSource lava = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.EMBERFLOW), SurfaceRules.sequence(
                SurfaceRules.ifTrue(top, SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(65), 0), state(Blocks.LAVA))),
                SurfaceRules.ifTrue(under, SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.0D), state(Blocks.MAGMA_BLOCK)), basalt))));
        // The lake fills the top of the ground its crater was levelled to (IsleLandFunction), over a black bed.
        SurfaceRules.RuleSource tarn = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.CRATER_LAKE), SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.stoneDepthCheck(8, false, CaveSurface.FLOOR), state(Blocks.WATER)),
                SurfaceRules.ifTrue(SurfaceRules.stoneDepthCheck(11, false, CaveSurface.FLOOR), blackSand)));
        SurfaceRules.RuleSource ash = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.CINDERLANDS), SurfaceRules.sequence(
                SteepGround.rule(SurfaceRules.ifTrue(under, SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.15D), black), basalt))),
                SurfaceRules.ifTrue(top, SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.5D), basalt),
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.32D), black),
                        SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.noiseCondition(Noises.SURFACE, -0.62D)), TUFF),
                        cinder)),
                SurfaceRules.ifTrue(under, black)));
        SurfaceRules.RuleSource moss = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.MOSSLAVA), SurfaceRules.sequence(
                SteepGround.rule(SurfaceRules.ifTrue(top, SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.1D), state(Blocks.MOSS_BLOCK)), basalt))),
                SurfaceRules.ifTrue(top, SurfaceRules.ifTrue(dry, SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.55D), basalt),
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.25D), state(Blocks.MOSS_BLOCK)),
                        state(Blocks.GRASS_BLOCK)))),
                SurfaceRules.ifTrue(under, TUFF)));
        SurfaceRules.RuleSource shore = SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.BLACK_STRAND), SurfaceRules.ifTrue(under, blackSand)),
                SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.FJORD, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN),
                        SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(44), 1), SurfaceRules.ifTrue(under, blackSand))));
        SurfaceRules.RuleSource ice = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.HOARCAP), SurfaceRules.sequence(
                SteepGround.rule(SurfaceRules.ifTrue(SurfaceRules.stoneDepthCheck(5, true, CaveSurface.FLOOR), SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.35D), state(Blocks.BLUE_ICE)), state(Blocks.PACKED_ICE)))),
                SurfaceRules.ifTrue(top, SNOW_BLOCK),
                SurfaceRules.ifTrue(SurfaceRules.stoneDepthCheck(5, true, CaveSurface.FLOOR), state(Blocks.PACKED_ICE))));
        SurfaceRules.RuleSource rock = SteepGround.rule(skySurface(bands));
        SurfaceRules.RuleSource caps = SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(160), 0), skySurface(
                SurfaceRules.ifTrue(dry, SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.verticalGradient("projectzero:isle_snow",
                                VerticalAnchor.absolute(196), VerticalAnchor.absolute(222))), bands),
                        SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.verticalGradient("projectzero:isle_scree",
                                VerticalAnchor.absolute(164), VerticalAnchor.absolute(200))),
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.05D), bands))))));
        return SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(lava, tarn, ash, moss, shore, ice,
                skySurface(gathered(209, 116, state(Blocks.TUFF))), rock, caps));
    }

    private static SurfaceRules.RuleSource skySurface(SurfaceRules.RuleSource rule) {
        return SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(66), 0),
                        SurfaceRules.ifTrue(SurfaceRules.stoneDepthCheck(0, true, CaveSurface.FLOOR), rule)));
    }

    private static SurfaceRules.RuleSource state(net.minecraft.world.level.block.Block b) {
        return SurfaceRules.state(b.defaultBlockState());
    }

    /** Top block only, above the preliminary surface. */
    private static SurfaceRules.RuleSource floor(net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> biome, SurfaceRules.RuleSource rule) {
        return SurfaceRules.ifTrue(SurfaceRules.isBiome(biome), SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, rule)));
    }

    /**
     * Exposed horizontal rock strata (stone, andesite, tuff, a little calcite) on steep faces
     * above sea level so cliffs read as rock instead of grass.
     */
    private static SurfaceRules.RuleSource cliffBands() {
        return SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                SteepGround.rule(
                        SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(64), 0),
                                SurfaceRules.ifTrue(SurfaceRules.stoneDepthCheck(0, true, CaveSurface.FLOOR), ROCK_BANDS))));
    }

    /**
     * The upper slopes of the great ranges (DESIGN-DOCUMENT §40d, §45): snow from about y 216 on the shoulders and down
     * to 158 in the gullies, bare banded rock on every rib and everything steep, whichever way it faces, loose rock in
     * the gullies' beds, and a belt of scree between grass where the last small trees stand.
     */
    private static SurfaceRules.RuleSource alpineCap() {
        SurfaceRules.RuleSource upper = SurfaceRules.sequence(
                SteepGround.rule(ROCK_BANDS),
                SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                        // over the snow line whatever the snow has left is bare rock
                        SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.verticalGradient(
                                "projectzero:alpine_snow", VerticalAnchor.absolute(204), VerticalAnchor.absolute(234))), ROCK_BANDS),
                        SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.verticalGradient(
                                "projectzero:alpine_treeline", VerticalAnchor.absolute(178), VerticalAnchor.absolute(212))),
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.1D), ROCK_BANDS)))));
        return SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.ifTrue(
                SurfaceRules.stoneDepthCheck(0, true, CaveSurface.FLOOR), SurfaceRules.sequence(
                        gathered(216, 132, state(Blocks.ANDESITE)),
                        SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(178), 0), upper))));
    }

    /**
     * Terrain surface rules injected into vanilla overworld biomes (after bedrock, before vanilla grass/dirt):
     * exposes banded rock on steep cliffs and gives the great ranges their scree, bare rock and snow above y 178.
     */
    public static SurfaceRules.RuleSource vanillaTerrainRules() {
        SurfaceRules.ConditionSource skipCliffBiomes = SurfaceRules.isBiome(
                Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS,
                Biomes.DESERT, Biomes.ICE_SPIKES, Biomes.FROZEN_PEAKS,
                Biomes.BEACH, Biomes.SNOWY_BEACH, Biomes.MUSHROOM_FIELDS,
                ModBiomes.PAINTED_MESAS, ModBiomes.GLASSWIND_DESERT
        );
        SurfaceRules.RuleSource vanillaCliffs = SurfaceRules.ifTrue(SurfaceRules.not(skipCliffBiomes), cliffBands());
        SurfaceRules.ConditionSource skipAlpineBiomes = SurfaceRules.isBiome(
                Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS,
                Biomes.FROZEN_PEAKS, Biomes.ICE_SPIKES,
                ModBiomes.PAINTED_MESAS
        );
        SurfaceRules.RuleSource vanillaAlpine = SurfaceRules.ifTrue(SurfaceRules.not(skipAlpineBiomes), alpineCap());
        return SurfaceRules.sequence(vanillaAlpine, vanillaCliffs, inland(74, SurfaceRules.isBiome(Biomes.BEACH, Biomes.SNOWY_BEACH)));
    }

    /**
     * Where a shore or a salt flat climbs a mountain, sand and salt stay below: from {@code from} up there is rock on what is
     * steep and grass on the rest. Else every step of the slope is a yellow or white line from afar (DESIGN-DOCUMENT §43).
     */
    private static SurfaceRules.RuleSource inland(int from, SurfaceRules.ConditionSource where) {
        return SurfaceRules.ifTrue(where, SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                SurfaceRules.ifTrue(SurfaceRules.yStartCheck(VerticalAnchor.absolute(from), 1), SurfaceRules.sequence(
                        cliffBands(),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.45D), COARSE_DIRT),
                                state(Blocks.GRASS_BLOCK)))),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, state(Blocks.DIRT))))));
    }

    public static SurfaceRules.RuleSource rules() {
        LIMESTONE = SurfaceRules.state(com.projectzero.registry.ModNature.LIMESTONE.get().defaultBlockState());
        // Capwood: mostly mycelium, with podzol and coarse dirt where the surface noise dips.
        SurfaceRules.RuleSource capwoodFloor = SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.30D), MYCELIUM),
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.55D), PODZOL),
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.70D), COARSE_DIRT));
        SurfaceRules.RuleSource capwood = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.CAPWOOD),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR,
                                SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), capwoodFloor))));
        // Baobab Savanna: grass with patches of red earth (terracotta) and coarse dirt.
        SurfaceRules.RuleSource baobab = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.BAOBAB_SAVANNA),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR,
                                SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.45D), TERRACOTTA),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.25D), COARSE_DIRT))))));
        // Tsingy: bare limestone with pockets of coarse dirt where shrubs take hold.
        SurfaceRules.RuleSource tsingy = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.TSINGY),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.sequence(
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.1D), LIMESTONE),
                                COARSE_DIRT)),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, LIMESTONE))));
        SurfaceRules.RuleSource salt = SurfaceRules.state(com.projectzero.registry.ModNature.SALT_CRUST.get().defaultBlockState());
        // Salt Mirror Flats: salt crust all the way down through the surface layers.
        SurfaceRules.RuleSource saltFlats = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.SALT_FLATS),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, salt),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, salt))));
        // Geyser Basin: white sinter crust with yellow sulfur patches between the pines.
        SurfaceRules.RuleSource geyser = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.GEYSER_BASIN),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.75D), state(Blocks.YELLOW_TERRACOTTA)),
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.05D), state(Blocks.CALCITE)))))));
        // Ice Cathedral: packed snow over packed ice.
        SurfaceRules.RuleSource ice = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.ICE_CATHEDRAL),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SNOW_BLOCK),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, state(Blocks.PACKED_ICE)))));
        // Mana Wastes: crystallised ground in bands: amethyst, calcite, tuff, bare dirt.
        SurfaceRules.RuleSource mana = floor(ModBiomes.MANA_WASTES, SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.55D), state(Blocks.AMETHYST_BLOCK)),
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.15D), state(Blocks.CALCITE)),
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.3D), state(Blocks.TUFF)),
                COARSE_DIRT));
        SurfaceRules.RuleSource blood = floor(ModBiomes.BLOODMOON_STEPPE,
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.4D), COARSE_DIRT));
        SurfaceRules.RuleSource marsh = floor(ModBiomes.SUNKEN_MARSH,
                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.1D), state(Blocks.MUD)));
        // Shattered Sky Plateau: a grassy table top with bare stone and coarse dirt showing through
        // (the levelling pass lays the same cover on ground it builds or cuts; this covers the edges).
        SurfaceRules.RuleSource shattered = SurfaceRules.ifTrue(SurfaceRules.isBiome(ModBiomes.SHATTERED_PLATEAU),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), SurfaceRules.sequence(
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.45D), state(Blocks.STONE)),
                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.3D), COARSE_DIRT),
                                state(Blocks.GRASS_BLOCK)))),
                        SurfaceRules.ifTrue(SurfaceRules.waterStartCheck(-6, -1), SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, state(Blocks.DIRT))))));

        // Biomes with their own rock/ice/salt/tuff rules keep full priority; all other PZ biomes get cliff rock bands and alpine caps.
        SurfaceRules.RuleSource pzAlpine = SurfaceRules.ifTrue(
                SurfaceRules.not(SurfaceRules.isBiome(ModBiomes.SKYFALL_ISLES, ModBiomes.SKY_PILLARS, ModBiomes.SHATTERED_PLATEAU, ModBiomes.ICE_CATHEDRAL)),
                alpineCap());
        SurfaceRules.RuleSource pzCliffs = SurfaceRules.ifTrue(
                SurfaceRules.not(SurfaceRules.isBiome(ModBiomes.TSINGY, ModBiomes.SALT_FLATS, ModBiomes.ICE_CATHEDRAL, ModBiomes.MANA_WASTES, ModBiomes.SHATTERED_PLATEAU)),
                cliffBands());

        return SurfaceRules.sequence(tsingy, inland(104, SurfaceRules.isBiome(ModBiomes.SALT_FLATS)), saltFlats, ice, mana, shattered, pzAlpine, pzCliffs, capwood, baobab, geyser, blood, marsh);
    }
}
