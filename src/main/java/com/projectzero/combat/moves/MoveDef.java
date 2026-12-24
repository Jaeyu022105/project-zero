package com.projectzero.combat.moves;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.combat.hit.HitShape;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * One data-driven melee move definition loaded from {@code data/projectzero/movesets/<weapon_class>.json}
 * (DESIGN-DOCUMENT.md §26a, Task 3).
 */
public record MoveDef(
        String id,
        PlayerAnim pose,
        int windup,
        int active,
        int recovery,
        HitShape shape,
        float damage,
        double poise,
        double knockback,
        float stamina,
        double step,
        float turnLimit,
        boolean superArmor,
        List<String> next,
        int cancelFrom,
        float bodySpinDeg,
        boolean charged,
        boolean plunge,
        boolean leap,
        double shockRingRadius,
        int riposteWindow,
        /** Lands with the worn gauntlet (or pommel, shoulder), not the held weapon: gauntlet reach, blunt, no blade effects. */
        boolean gauntlet,
        /** Which of two held blades lands this move (double daggers). */
        Hand hand,
        /** Moves that land more than once: the active tick each blow lands on. Empty for a single blow. */
        List<Integer> hitTicks
) {
    public enum Hand { MAIN, OFF, BOTH }

    public int totalTicks(int windupPenalty) {
        return Math.max(1, windup + windupPenalty) + Math.max(1, active) + Math.max(1, recovery);
    }

    /** This move, chaining into {@code id} instead. */
    MoveDef withNext(String id) {
        return new MoveDef(this.id, pose, windup, active, recovery, shape, damage, poise, knockback, stamina, step,
                turnLimit, superArmor, List.of(id), cancelFrom, bodySpinDeg, charged, plunge, leap, shockRingRadius,
                riposteWindow, gauntlet, hand, hitTicks);
    }

    /** One of the earlier blows of a move with several: it lands light, so the last one is the one that shoves. */
    MoveDef flurryHit() {
        return new MoveDef(id, pose, windup, active, recovery, shape, damage, Math.min(10.0, poise), knockback * 0.25, stamina,
                step, turnLimit, superArmor, next, cancelFrom, bodySpinDeg, false, plunge, leap, shockRingRadius,
                riposteWindow, gauntlet, hand, hitTicks);
    }

    public static MoveDef fromJson(String id, JsonObject obj) {
        String poseName = obj.has("pose") ? obj.get("pose").getAsString() : "WEAPON_SWORD";
        PlayerAnim pose;
        try {
            pose = PlayerAnim.valueOf(poseName.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            pose = PlayerAnim.WEAPON_SWORD;
        }
        int windup = Math.max(1, obj.has("windup") ? obj.get("windup").getAsInt() : 3);
        int active = Math.max(1, obj.has("active") ? obj.get("active").getAsInt() : 2);
        int recovery = Math.max(1, obj.has("recovery") ? obj.get("recovery").getAsInt() : 6);
        HitShape shape = obj.has("shape") && obj.get("shape").isJsonObject()
                ? HitShape.fromJson(obj.getAsJsonObject("shape"))
                : HitShape.arc(0.0, 110.0);
        float damage = obj.has("damage") ? obj.get("damage").getAsFloat() : 1.0F;
        double poise = obj.has("poise") ? obj.get("poise").getAsDouble() : 6.0;
        double knockback = obj.has("knockback") ? obj.get("knockback").getAsDouble() : 0.35;
        float stamina = obj.has("stamina") ? obj.get("stamina").getAsFloat() : 12.0F;
        double step = obj.has("step") ? obj.get("step").getAsDouble() : 0.0;
        float turnLimit = obj.has("turn_limit") ? obj.get("turn_limit").getAsFloat() : 90.0F;
        boolean superArmor = obj.has("super_armor") && obj.get("super_armor").getAsBoolean();

        List<String> next = new ArrayList<>();
        if (obj.has("next") && obj.get("next").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("next");
            for (JsonElement el : arr) {
                if (el.isJsonPrimitive()) next.add(el.getAsString());
            }
        }

        int cancelFrom = obj.has("cancel_from") ? Math.max(0, obj.get("cancel_from").getAsInt()) : Math.max(1, recovery / 2);
        float bodySpinDeg = obj.has("body_spin_deg") ? obj.get("body_spin_deg").getAsFloat() : 0.0F;
        boolean charged = obj.has("charged") && obj.get("charged").getAsBoolean();
        boolean plunge = obj.has("plunge") && obj.get("plunge").getAsBoolean();
        boolean leap = obj.has("leap") && obj.get("leap").getAsBoolean();
        double shockRingRadius = obj.has("shock_ring_radius") ? Math.max(0.0, obj.get("shock_ring_radius").getAsDouble()) : 0.0;
        int riposteWindow = obj.has("riposte_window") ? Math.max(0, obj.get("riposte_window").getAsInt()) : 0;
        boolean gauntlet = obj.has("gauntlet") && obj.get("gauntlet").getAsBoolean();
        Hand hand = switch (obj.has("hand") ? obj.get("hand").getAsString() : "main") {
            case "off" -> Hand.OFF;
            case "both" -> Hand.BOTH;
            default -> Hand.MAIN;
        };

        List<Integer> hitTicks = new ArrayList<>();
        if (obj.has("hit_ticks")) {
            for (JsonElement el : obj.getAsJsonArray("hit_ticks")) hitTicks.add(Math.clamp(el.getAsInt(), 0, active - 1));
        }

        return new MoveDef(id, pose, windup, active, recovery, shape, damage, poise, knockback,
                stamina, step, turnLimit, superArmor, List.copyOf(next), cancelFrom, bodySpinDeg, charged, plunge,
                leap, shockRingRadius, riposteWindow, gauntlet, hand, List.copyOf(hitTicks));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id, 64);
        buf.writeVarInt(pose.ordinal());
        buf.writeVarInt(windup);
        buf.writeVarInt(active);
        buf.writeVarInt(recovery);
        shape.write(buf);
        buf.writeFloat(damage);
        buf.writeDouble(poise);
        buf.writeDouble(knockback);
        buf.writeFloat(stamina);
        buf.writeDouble(step);
        buf.writeFloat(turnLimit);
        buf.writeBoolean(superArmor);
        buf.writeVarInt(next.size());
        for (String n : next) buf.writeUtf(n, 64);
        buf.writeVarInt(cancelFrom);
        buf.writeFloat(bodySpinDeg);
        buf.writeBoolean(charged);
        buf.writeBoolean(plunge);
        buf.writeBoolean(leap);
        buf.writeDouble(shockRingRadius);
        buf.writeVarInt(riposteWindow);
        buf.writeBoolean(gauntlet);
        buf.writeEnum(hand);
        buf.writeVarInt(hitTicks.size());
        for (int t : hitTicks) buf.writeVarInt(t);
    }

    public static MoveDef read(FriendlyByteBuf buf) {
        String id = buf.readUtf(64);
        PlayerAnim pose = PlayerAnim.byId(buf.readVarInt());
        int windup = buf.readVarInt();
        int active = buf.readVarInt();
        int recovery = buf.readVarInt();
        HitShape shape = HitShape.read(buf);
        float damage = buf.readFloat();
        double poise = buf.readDouble();
        double knockback = buf.readDouble();
        float stamina = buf.readFloat();
        double step = buf.readDouble();
        float turnLimit = buf.readFloat();
        boolean superArmor = buf.readBoolean();
        int nextCount = Math.min(16, Math.max(0, buf.readVarInt()));
        List<String> next = new ArrayList<>(nextCount);
        for (int i = 0; i < nextCount; i++) next.add(buf.readUtf(64));
        int cancelFrom = buf.readVarInt();
        float bodySpinDeg = buf.readFloat();
        boolean charged = buf.readBoolean();
        boolean plunge = buf.readBoolean();
        boolean leap = buf.readBoolean();
        double shockRingRadius = buf.readDouble();
        int riposteWindow = buf.readVarInt();
        boolean gauntlet = buf.readBoolean();
        Hand hand = buf.readEnum(Hand.class);
        int blows = Math.min(16, Math.max(0, buf.readVarInt()));
        List<Integer> hitTicks = new ArrayList<>(blows);
        for (int i = 0; i < blows; i++) hitTicks.add(buf.readVarInt());
        return new MoveDef(id, pose, windup, active, recovery, shape, damage, poise, knockback,
                stamina, step, turnLimit, superArmor, List.copyOf(next), cancelFrom, bodySpinDeg, charged, plunge,
                leap, shockRingRadius, riposteWindow, gauntlet, hand, List.copyOf(hitTicks));
    }
}
