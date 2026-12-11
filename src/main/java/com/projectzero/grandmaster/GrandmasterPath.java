package com.projectzero.grandmaster;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Data-driven definition of a faction Grandmaster Path (DESIGN-DOCUMENT.md §22i).
 * Adding a new faction's grandmaster path (e.g. Elves: Spirit Affinity, Dwarves) only requires a JSON
 * file in {@code data/projectzero/grandmaster/paths/} plus its trial handlers.
 */
public record GrandmasterPath(
        String id,
        String factionId,
        String nameKey,
        String statId,
        String statNameKey,
        ResourceLocation titleId,
        boolean implemented,
        List<StepDef> steps
) {
    public record StepDef(String id, String nameKey, String descKey) {}

    public int totalSteps() {
        return steps.size();
    }
}
