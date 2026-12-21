package com.projectzero.sea;

import com.projectzero.worldgen.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sea depth zones read strictly from existing biomes and water column depth (no terrain changes).
 * DESIGN-DOCUMENT.md §33a.
 */
public enum SeaZone {
    NONE("Not Sea"),
    SUNLIT_SHALLOWS("Sunlit Shallows"),
    KELP_REACHES("Kelp Reaches"),
    THE_BLUE("The Blue"),
    THE_DROP("The Drop"),
    FROZEN_REACHES("Frozen Reaches"),
    OUTER_DEEP("The Outer Deep");

    private final String displayName;

    SeaZone(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    /** One visibility step lighter (used by Tideglass Helm fog reduction). */
    public SeaZone lighterStep() {
        return switch (this) {
            case THE_DROP, OUTER_DEEP -> THE_BLUE;
            case THE_BLUE, FROZEN_REACHES -> KELP_REACHES;
            case KELP_REACHES -> SUNLIT_SHALLOWS;
            case SUNLIT_SHALLOWS -> SUNLIT_SHALLOWS;
            case NONE -> NONE;
        };
    }

    public boolean isDarkZone() {
        return this == THE_BLUE || this == THE_DROP || this == OUTER_DEEP;
    }

    public boolean isDeepOpen() {
        return this == THE_BLUE || this == THE_DROP || this == OUTER_DEEP;
    }

    private record CacheKey(int dimHash, long sectionLong) {}
    private record CacheEntry(SeaZone baseZone, long expiresAtTick) {}

    private static final Map<CacheKey, CacheEntry> SECTION_CACHE = new ConcurrentHashMap<>();

    public static void clearCache() {
        SECTION_CACHE.clear();
    }

    /**
     * Determines the {@link SeaZone} at {@code pos} without loading chunks.
     * Checks {@code pos} and {@code pos.below()} so players standing or boating on the surface read the water zone.
     */
    public static SeaZone of(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return NONE;
        BlockPos waterPos = isWater(level, pos) ? pos : (isWater(level, pos.below()) ? pos.below() : null);
        if (waterPos == null) return NONE;

        int depthAbove = waterDepthAbove(level, waterPos);
        if (depthAbove >= SeaRules.DROP_DEPTH) {
            // Check Outer Deep & Frozen first so deep frozen oceans keep their identity if applicable.
            SeaZone biomeBase = biomeBaseZone(level, waterPos);
            if (biomeBase == NONE) return NONE;
            if (biomeBase == OUTER_DEEP) return OUTER_DEEP;
            if (biomeBase == FROZEN_REACHES) return FROZEN_REACHES;
            return THE_DROP;
        }

        SeaZone base = cachedBiomeBase(level, waterPos);
        if (base == NONE) return NONE;
        if (base == OUTER_DEEP) return OUTER_DEEP;
        if (base == FROZEN_REACHES) return FROZEN_REACHES;
        if (base == THE_BLUE) return THE_BLUE;

        // Open ocean over a deep floor (24+) upgrades to The Blue.
        int floorDepth = depthAbove + waterDepthBelow(level, waterPos);
        if (floorDepth >= SeaRules.BLUE_FLOOR_DEPTH) return THE_BLUE;
        if (base == KELP_REACHES || depthAbove > SeaRules.SHALLOWS_MAX_DEPTH) return KELP_REACHES;
        return SUNLIT_SHALLOWS;
    }

    /** Water blocks above {@code pos} up to air/solid or {@link SeaRules#MAX_DEPTH_SCAN}. */
    public static int waterDepthAbove(Level level, BlockPos pos) {
        int depth = 0;
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 1; i <= SeaRules.MAX_DEPTH_SCAN; i++) {
            m.setY(pos.getY() + i);
            if (!level.isLoaded(m) || m.getY() >= level.getMaxBuildHeight()) break;
            if (!level.getFluidState(m).is(FluidTags.WATER)) break;
            depth++;
        }
        return depth;
    }

    /** Water blocks below {@code pos} down to seabed or {@link SeaRules#MAX_DEPTH_SCAN}. */
    public static int waterDepthBelow(Level level, BlockPos pos) {
        int depth = 0;
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 1; i <= SeaRules.MAX_DEPTH_SCAN; i++) {
            m.setY(pos.getY() - i);
            if (!level.isLoaded(m) || m.getY() <= level.getMinBuildHeight()) break;
            if (!level.getFluidState(m).is(FluidTags.WATER)) break;
            depth++;
        }
        return depth;
    }

    private static boolean isWater(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getFluidState(pos).is(FluidTags.WATER);
    }

    private static SeaZone cachedBiomeBase(Level level, BlockPos pos) {
        long now = level.getGameTime();
        long sec = SectionPos.asLong(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getY()),
                SectionPos.blockToSectionCoord(pos.getZ()));
        CacheKey key = new CacheKey(level.dimension().location().hashCode(), sec);
        CacheEntry hit = SECTION_CACHE.get(key);
        if (hit != null && now <= hit.expiresAtTick) {
            return hit.baseZone;
        }
        SeaZone computed = biomeBaseZone(level, pos);
        if (SECTION_CACHE.size() > SeaRules.ZONE_CACHE_MAX_ENTRIES) {
            SECTION_CACHE.clear();
        }
        SECTION_CACHE.put(key, new CacheEntry(computed, now + SeaRules.ZONE_CACHE_TTL_TICKS));
        return computed;
    }

    private static SeaZone biomeBaseZone(Level level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        boolean isKarst = biome.is(ModBiomes.KARST_BAY);
        boolean isOcean = biome.is(BiomeTags.IS_OCEAN);
        boolean isBeach = biome.is(BiomeTags.IS_BEACH);
        if (!isKarst && !isOcean && !isBeach) {
            return NONE;
        }

        boolean isDeep = biome.is(BiomeTags.IS_DEEP_OCEAN)
                || biome.is(Biomes.DEEP_OCEAN)
                || biome.is(Biomes.DEEP_LUKEWARM_OCEAN)
                || biome.is(Biomes.DEEP_COLD_OCEAN)
                || biome.is(Biomes.DEEP_FROZEN_OCEAN);

        // TODO(continents): replace world spawn with continent-centre helper when continents ship.
        BlockPos centre = level.getSharedSpawnPos();
        double dx = pos.getX() - centre.getX();
        double dz = pos.getZ() - centre.getZ();
        if (isDeep && (dx * dx + dz * dz) > SeaRules.OUTER_DEEP_RADIUS * SeaRules.OUTER_DEEP_RADIUS) {
            return OUTER_DEEP;
        }

        if (biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN)) {
            return FROZEN_REACHES;
        }
        if (isDeep) {
            return THE_BLUE;
        }
        if (biome.is(Biomes.OCEAN) || biome.is(Biomes.COLD_OCEAN)) {
            return KELP_REACHES;
        }
        if (isKarst || biome.is(Biomes.WARM_OCEAN) || biome.is(Biomes.LUKEWARM_OCEAN) || isBeach) {
            return SUNLIT_SHALLOWS;
        }
        return KELP_REACHES;
    }
}
