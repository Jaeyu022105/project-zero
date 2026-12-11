package com.projectzero.towers;

import com.projectzero.gates.GateRank;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Data-driven definition of a single floor in a floor tower ({@code data/<ns>/towers/<tower>.json}, §21c).
 */
public record TowerFloorDefinition(
        int floor,
        String nameKey,
        String theme,
        String mood,
        int lightLevel,
        @Nullable ResourceLocation ambientParticle,
        GateRank rank,
        List<ResourceLocation> guardianPool,
        int waveCount,
        int waveSize,
        int waveIntervalTicks,
        ResourceLocation bossEntity,
        @Nullable String bossNameKey,
        int bossBars,
        double bossScale,
        Rewards rewards
) {
    public record ItemDrop(ResourceLocation itemId, int count) {}

    public record Rewards(int xp, long marks, List<ItemDrop> items) {
        public static final Rewards EMPTY = new Rewards(0, 0L, List.of());
    }
}
