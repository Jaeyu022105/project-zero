package com.projectzero.worldgen.continent;

import com.mojang.serialization.MapCodec;
import com.projectzero.ProjectZero;
import com.projectzero.worldgen.ModSurfaceRules;
import com.projectzero.worldgen.terrain.GreatRangesFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/**
 * The worldgen types the continent dimensions name in their JSON. Extends {@link SurfaceRules} only to reach its
 * protected context types.
 */
public final class ContinentWorldgen extends SurfaceRules {
    private ContinentWorldgen() {}

    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, ProjectZero.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends SurfaceRules.RuleSource>> SURFACE_RULES =
            DeferredRegister.create(Registries.MATERIAL_RULE, ProjectZero.MOD_ID);

    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, ProjectZero.MOD_ID);

    static {
        DENSITY_FUNCTIONS.register("great_ranges", () -> GreatRangesFunction.CODEC.codec());
        BIOME_SOURCES.register("continent", () -> ContinentBiomeSource.CODEC);
        SURFACE_RULES.register("if_steep", () -> com.projectzero.worldgen.terrain.SteepGround.IfSteep.CODEC.codec());
        SURFACE_RULES.register("continent_ground", () -> Ground.CODEC.codec());
    }

    public static void register(IEventBus modBus) {
        BIOME_SOURCES.register(modBus);
        SURFACE_RULES.register(modBus);
        DENSITY_FUNCTIONS.register(modBus);
    }

    /** The rock bands on cliffs and the alpine caps TerraBlender adds to the overworld, for the other continents. */
    public enum Ground implements SurfaceRules.RuleSource {
        INSTANCE;

        static final KeyDispatchDataCodec<Ground> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(INSTANCE));

        private volatile SurfaceRules.RuleSource rules;

        @Override
        public KeyDispatchDataCodec<? extends SurfaceRules.RuleSource> codec() {
            return CODEC;
        }

        @Override
        public SurfaceRule apply(Context context) {
            if (rules == null) rules = ModSurfaceRules.vanillaTerrainRules();
            return rules.apply(context);
        }
    }
}
