package com.projectzero.standing;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Reusable standing gate used by quests, lessons, shop offers, and dialogue options
 * (DESIGN-DOCUMENT.md §22i): {@code "min_standing": {"faction": "association", "band": "friendly"}}.
 */
public record StandingRequirement(String factionId, StandingBand minBand) {
    public boolean isMet(Player player) {
        if (factionId == null || factionId.isEmpty() || minBand == null) return true;
        return StandingService.band(player, factionId).atLeast(minBand);
    }

    public Component describe() {
        FactionDefinition def = FactionRegistry.get(factionId);
        Component factionName = def != null ? def.displayName() : Component.literal(factionId);
        return Component.translatable("standing.projectzero.requirement", minBand.displayName(), factionName);
    }

    /** Parses an optional {@code "min_standing"} object from a parent JSON object, or returns null. */
    public static @Nullable StandingRequirement parseOptional(JsonObject parent) {
        if (parent == null || !parent.has("min_standing") || !parent.get("min_standing").isJsonObject()) {
            return null;
        }
        return fromJson(parent.getAsJsonObject("min_standing"));
    }

    public static @Nullable StandingRequirement fromJson(JsonObject obj) {
        if (obj == null) return null;
        String faction = GsonHelper.getAsString(obj, "faction", "").trim();
        StandingBand band = StandingBand.byId(GsonHelper.getAsString(obj, "band", ""));
        if (faction.isEmpty() || band == null) return null;
        return new StandingRequirement(faction, band);
    }
}
