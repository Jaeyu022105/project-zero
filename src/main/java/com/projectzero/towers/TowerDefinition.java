package com.projectzero.towers;

import com.projectzero.gates.GateRank;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Data-driven floor tower definition loaded from {@code data/<ns>/towers/<id>.json} (DESIGN-DOCUMENT.md §21c).
 */
public record TowerDefinition(
        String id,
        String nameKey,
        GateRank minRank,
        GateRank maxRank,
        int outerRadius,
        int floorHeight,
        List<TowerFloorDefinition> floors
) {
    public int floorCount() {
        return floors.size();
    }

    public @Nullable TowerFloorDefinition floor(int floorNumber) {
        for (TowerFloorDefinition f : floors) {
            if (f.floor() == floorNumber) return f;
        }
        return null;
    }

    public int totalHeight() {
        return Math.max(1, floors.size()) * floorHeight + 8;
    }
}
