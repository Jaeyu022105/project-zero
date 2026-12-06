package com.projectzero.magic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * The magic part of a skill JSON (MAGIC-COMBAT-PLAN §11h). Every field is optional in the file; a
 * skill is a spell when it has a {@code "cast"} object or a {@code "school"}.
 *
 * @param school     the spell school (arcane, warding, spatial, sun...); test wands cast their own school
 * @param element    damage element and palette
 * @param tier       Mage Circle needed (1..7)
 * @param role       spell wheel segment
 * @param castType   snap / charged / channel / sigil / stance / ritual
 * @param windupTicks Opening length before the spell can fire (before cast-speed and wand scaling)
 * @param chargeTiers ticks from the press at which each charge tier is reached (charged only)
 * @param overchargeTicks ticks held past the top tier before an overcharge backlash
 * @param moveSpeed  movement multiplier while casting
 * @param interruptible whether a heavy hit during Opening or charging causes a Backlash
 * @param circleRadius base circle radius in blocks (staff scale)
 */
public record SpellSpec(
        String school,
        MagicElement element,
        int tier,
        Role role,
        CastType castType,
        int windupTicks,
        int[] chargeTiers,
        int overchargeTicks,
        double moveSpeed,
        boolean interruptible,
        double circleRadius
) {
    /** The same spell in another element (a catalyst core recolours the Strike, §3a). */
    public SpellSpec withElement(MagicElement el) {
        return new SpellSpec(school, el, tier, role, castType, windupTicks, chargeTiers, overchargeTicks, moveSpeed,
                interruptible, circleRadius);
    }

    /** Spell wheel segments (§3e). The ordinal goes over the network: append only. */
    public enum Role {
        ATTACK, AREA, DEFENSE, CONTROL, MOBILITY, SUMMON, UTILITY, ULTIMATE;

        public static Role byName(String raw, Role fallback) {
            if (raw == null) return fallback;
            for (Role r : values()) if (r.name().equalsIgnoreCase(raw)) return r;
            return fallback;
        }
    }

    public int maxChargeTier() {
        return castType == CastType.CHARGED ? chargeTiers.length : 0;
    }

    /** Parses the optional spell fields of a skill file; null when the skill is not a spell. */
    public static @Nullable SpellSpec parse(JsonObject json) {
        if (!json.has("cast") && !json.has("school")) return null;
        String school = GsonHelper.getAsString(json, "school", "arcane").toLowerCase(Locale.ROOT);
        MagicElement element = MagicElement.byName(GsonHelper.getAsString(json, "element", "arcane"));
        if (element == null) element = MagicElement.ARCANE;
        int tier = Math.max(1, Math.min(7, GsonHelper.getAsInt(json, "tier", 1)));
        JsonObject cast = json.has("cast") ? GsonHelper.getAsJsonObject(json, "cast") : new JsonObject();
        CastType type = CastType.byName(GsonHelper.getAsString(cast, "type", "snap"));
        if (type == null) type = CastType.SNAP;
        Role role = Role.byName(GsonHelper.getAsString(json, "role", null),
                type == CastType.RITUAL ? Role.ULTIMATE : Role.ATTACK);
        int windup = Math.max(1, GsonHelper.getAsInt(cast, "windup_ticks", MagicRules.SNAP_WINDUP_TICKS));
        int[] tiers = MagicRules.DEFAULT_CHARGE_TIER_TICKS;
        if (cast.has("charge_tiers")) {
            JsonArray arr = GsonHelper.getAsJsonArray(cast, "charge_tiers");
            tiers = new int[arr.size()];
            for (int i = 0; i < arr.size(); i++) tiers[i] = Math.max(1, arr.get(i).getAsInt());
        }
        int overcharge = Math.max(10, GsonHelper.getAsInt(cast, "overcharge_ticks", MagicRules.OVERCHARGE_TICKS));
        double move = GsonHelper.getAsDouble(cast, "move_speed",
                type == CastType.CHANNEL ? MagicRules.CHANNEL_MOVE_SPEED : MagicRules.CAST_MOVE_SPEED);
        boolean interruptible = GsonHelper.getAsBoolean(cast, "interruptible", type != CastType.SNAP);
        double radius = 1.0;
        if (json.has("circle")) {
            radius = GsonHelper.getAsDouble(GsonHelper.getAsJsonObject(json, "circle"), "radius", 1.0);
        }
        return new SpellSpec(school, element, tier, role, type, windup, tiers, overcharge, move, interruptible, radius);
    }
}
