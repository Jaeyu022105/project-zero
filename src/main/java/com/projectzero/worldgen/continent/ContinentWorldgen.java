package com.projectzero.worldgen.continent;

import com.mojang.serialization.MapCodec;
import com.projectzero.ProjectZero;
import com.projectzero.worldgen.ModSurfaceRules;
import com.projectzero.worldgen.terrain.GreatRangesFunction;
import com.projectzero.worldgen.terrain.IsleLandFunction;
import com.projectzero.worldgen.terrain.SkyLandFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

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
        BIOME_SOURCES.register("sky_continent", () -> SkyBiomeSource.CODEC);
        DENSITY_FUNCTIONS.register("great_ranges", () -> GreatRangesFunction.CODEC.codec());
        DENSITY_FUNCTIONS.register("sky_land", () -> SkyLandFunction.CODEC.codec());
        BIOME_SOURCES.register("isle_continent", () -> IsleBiomeSource.CODEC);
        DENSITY_FUNCTIONS.register("isle_land", () -> IsleLandFunction.CODEC.codec());
        SURFACE_RULES.register("isle_ground", () -> IsleGround.CODEC.codec());
        BIOME_SOURCES.register("continent", () -> ContinentBiomeSource.CODEC);
        SURFACE_RULES.register("sky_ground", () -> SkyGround.CODEC.codec());
        SURFACE_RULES.register("if_steep", () -> com.projectzero.worldgen.terrain.SteepGround.IfSteep.CODEC.codec());
        SURFACE_RULES.register("gathers", () -> com.projectzero.worldgen.terrain.Hollows.Gathers.CODEC.codec());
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

    /** The fourth continent's ground ({@link ModSurfaceRules#isleGround}). */
    public enum IsleGround implements SurfaceRules.RuleSource {
        INSTANCE;

        static final KeyDispatchDataCodec<IsleGround> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(INSTANCE));

        private volatile SurfaceRules.RuleSource rules;

        @Override
        public KeyDispatchDataCodec<? extends SurfaceRules.RuleSource> codec() {
            return CODEC;
        }

        @Override
        public SurfaceRule apply(Context context) {
            if (rules == null) rules = ModSurfaceRules.isleGround();
            return rules.apply(context);
        }
    }

    /** The third continent's rock and snow ({@link ModSurfaceRules#skyRock} on steep ground, {@link ModSurfaceRules#skyCaps}). */
    public enum SkyGround implements SurfaceRules.RuleSource {
        INSTANCE;

        static final KeyDispatchDataCodec<SkyGround> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(INSTANCE));
        /** The context keeps its chunk to itself, so it is read by handle; without one, vanilla's steep test has to do. */
        private static final @Nullable VarHandle CHUNK = chunkHandle();

        private volatile SurfaceRules.RuleSource gathered, rock, caps, plain;

        private static @Nullable VarHandle chunkHandle() {
            try {
                return MethodHandles.privateLookupIn(Context.class, MethodHandles.lookup())
                        .findVarHandle(Context.class, "chunk", ChunkAccess.class);
            } catch (ReflectiveOperationException | RuntimeException e) {
                ProjectZero.LOGGER.warn("Third continent: using the game's own steep ground test", e);
                return null;
            }
        }

        @Override
        public KeyDispatchDataCodec<? extends SurfaceRules.RuleSource> codec() {
            return CODEC;
        }

        @Override
        public SurfaceRule apply(Context context) {
            if (plain == null) {
                rock = ModSurfaceRules.skyRock();
                caps = ModSurfaceRules.skyCaps();
                gathered = ModSurfaceRules.skyGathered();
                plain = SurfaceRules.sequence(gathered, SurfaceRules.ifTrue(SurfaceRules.steep(), rock), caps);
            }
            if (CHUNK == null) return plain.apply(context);
            ChunkAccess chunk = (ChunkAccess) CHUNK.get(context);
            SurfaceRule lies = gathered.apply(context), onSteep = rock.apply(context), elsewhere = caps.apply(context);
            return (x, y, z) -> {
                BlockState state = lies.tryApply(x, y, z);
                if (state != null) return state;
                state = steep(chunk, x & 15, z & 15) ? onSteep.tryApply(x, y, z) : null;
                return state != null ? state : elsewhere.tryApply(x, y, z);
            };
        }

        /**
         * Steep ground, whichever way it faces. Vanilla's own test only sees slopes that fall north or west, so a
         * mountain gets rock on two of its sides and a smooth coat of snow on the others.
         */
        private static boolean steep(ChunkAccess chunk, int x, int z) {
            int x0 = Math.max(x - 1, 0), x1 = Math.min(x + 1, 15), z0 = Math.max(z - 1, 0), z1 = Math.min(z + 1, 15);
            int dx = h(chunk, x1, z) - h(chunk, x0, z), dz = h(chunk, x, z1) - h(chunk, x, z0);
            // at a chunk's edge only one neighbour is known, so the drop over it counts double
            if (x1 - x0 == 1) dx *= 2;
            if (z1 - z0 == 1) dz *= 2;
            return dx * dx + dz * dz >= 10;
        }

        private static int h(ChunkAccess chunk, int x, int z) {
            return chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        }
    }
}
