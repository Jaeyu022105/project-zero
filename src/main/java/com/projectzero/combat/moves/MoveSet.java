package com.projectzero.combat.moves;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.combat.WeaponClass;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Full move set for a {@link WeaponClass}: light chain, heavy, charged heavy, running, jumping, and plunge moves.
 */
public record MoveSet(
        WeaponClass weaponClass,
        List<String> lightChain,
        String heavyMove,
        String chargedHeavyMove,
        String runningMove,
        String jumpingMove,
        String plungeMove,
        @Nullable String shieldBashMove,
        @Nullable String afterRollMove,
        List<String> gauntletChain,
        Map<String, MoveDef> moves
) {
    public @Nullable MoveDef get(@Nullable String id) {
        return id == null ? null : moves.get(id);
    }

    /**
     * Picks the next {@link MoveDef} for {@code input}, respecting {@code currentMove.next()} when chaining.
     */
    public MoveDef resolve(MoveInput input, @Nullable MoveDef previousMove, int comboStep) {
        String id = switch (input) {
            case HEAVY -> heavyMove;
            case CHARGED_HEAVY -> chargedHeavyMove;
            case RUNNING -> runningMove;
            case JUMPING -> jumpingMove;
            case PLUNGE -> plungeMove;
            case LIGHT -> {
                if (previousMove != null && !previousMove.next().isEmpty()) {
                    for (String candidate : previousMove.next()) {
                        if (lightChain.contains(candidate) && moves.containsKey(candidate)) {
                            yield candidate;
                        }
                    }
                }
                if (lightChain.isEmpty()) yield "light_1";
                yield lightChain.get(Math.floorMod(comboStep, lightChain.size()));
            }
        };
        MoveDef found = moves.get(id);
        if (found != null) return found;
        if (!lightChain.isEmpty()) {
            MoveDef first = moves.get(lightChain.get(0));
            if (first != null) return first;
        }
        return moves.values().iterator().next();
    }

    public int lightStepIndex(String moveId) {
        int idx = lightChain.indexOf(moveId);
        return idx >= 0 ? idx : 0;
    }

    /**
     * The same weapon in armoured hands: the light combo becomes {@code gauntlet_chain}, which mixes gauntlet
     * strikes in between the weapon's own cuts. Everything else (heavies, running, plunge) stays the weapon's.
     */
    public MoveSet withGauntlets() {
        if (gauntletChain.isEmpty()) return this;
        Map<String, MoveDef> chained = new LinkedHashMap<>(moves);
        for (int i = 0; i < gauntletChain.size(); i++) {
            String next = gauntletChain.get((i + 1) % gauntletChain.size());
            chained.computeIfPresent(gauntletChain.get(i), (id, move) -> move.withNext(next));
        }
        return new MoveSet(weaponClass, gauntletChain, heavyMove, chargedHeavyMove, runningMove, jumpingMove,
                plungeMove, shieldBashMove, afterRollMove, List.of(), Map.copyOf(chained));
    }

    private static List<String> ids(JsonObject obj, String key) {
        List<String> out = new ArrayList<>();
        if (obj.has(key) && obj.get(key).isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray(key)) {
                if (el.isJsonPrimitive()) out.add(el.getAsString());
            }
        }
        return out;
    }

    public static MoveSet fromJson(WeaponClass wc, JsonObject obj) {
        List<String> lightChain = ids(obj, "light_chain");
        List<String> gauntletChain = ids(obj, "gauntlet_chain");
        String heavy = obj.has("heavy") ? obj.get("heavy").getAsString() : "heavy";
        String chargedHeavy = obj.has("charged_heavy") ? obj.get("charged_heavy").getAsString() : "charged_heavy";
        String running = obj.has("running") ? obj.get("running").getAsString() : "running";
        String jumping = obj.has("jumping") ? obj.get("jumping").getAsString() : "jumping";
        String plunge = obj.has("plunge") ? obj.get("plunge").getAsString() : "plunge";
        String shieldBash = obj.has("shield_bash") && !obj.get("shield_bash").isJsonNull()
                ? obj.get("shield_bash").getAsString() : null;
        String afterRoll = obj.has("after_roll") && !obj.get("after_roll").isJsonNull()
                ? obj.get("after_roll").getAsString() : null;

        Map<String, MoveDef> moves = new LinkedHashMap<>();
        if (obj.has("moves") && obj.get("moves").isJsonObject()) {
            JsonObject movesObj = obj.getAsJsonObject("moves");
            for (Map.Entry<String, JsonElement> entry : movesObj.entrySet()) {
                if (entry.getValue().isJsonObject()) {
                    moves.put(entry.getKey(), MoveDef.fromJson(entry.getKey(), entry.getValue().getAsJsonObject()));
                }
            }
        }
        if (lightChain.isEmpty() && moves.containsKey("light_1")) {
            lightChain.add("light_1");
        }
        return new MoveSet(wc, List.copyOf(lightChain), heavy, chargedHeavy, running, jumping, plunge,
                shieldBash, afterRoll, List.copyOf(gauntletChain), Map.copyOf(moves));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(weaponClass.ordinal());
        buf.writeVarInt(lightChain.size());
        for (String id : lightChain) buf.writeUtf(id, 64);
        buf.writeUtf(heavyMove, 64);
        buf.writeUtf(chargedHeavyMove, 64);
        buf.writeUtf(runningMove, 64);
        buf.writeUtf(jumpingMove, 64);
        buf.writeUtf(plungeMove, 64);
        buf.writeBoolean(shieldBashMove != null);
        if (shieldBashMove != null) buf.writeUtf(shieldBashMove, 64);
        buf.writeBoolean(afterRollMove != null);
        if (afterRollMove != null) buf.writeUtf(afterRollMove, 64);
        buf.writeVarInt(gauntletChain.size());
        for (String id : gauntletChain) buf.writeUtf(id, 64);
        buf.writeVarInt(moves.size());
        for (MoveDef def : moves.values()) {
            def.write(buf);
        }
    }

    public static MoveSet read(FriendlyByteBuf buf) {
        WeaponClass[] vals = WeaponClass.values();
        int idx = buf.readVarInt();
        WeaponClass wc = idx >= 0 && idx < vals.length ? vals[idx] : WeaponClass.LONGSWORD;
        int chainLen = Math.min(16, Math.max(0, buf.readVarInt()));
        List<String> lightChain = new ArrayList<>(chainLen);
        for (int i = 0; i < chainLen; i++) lightChain.add(buf.readUtf(64));
        String heavy = buf.readUtf(64);
        String chargedHeavy = buf.readUtf(64);
        String running = buf.readUtf(64);
        String jumping = buf.readUtf(64);
        String plunge = buf.readUtf(64);
        String shieldBash = buf.readBoolean() ? buf.readUtf(64) : null;
        String afterRoll = buf.readBoolean() ? buf.readUtf(64) : null;
        int gauntletLen = Math.min(16, Math.max(0, buf.readVarInt()));
        List<String> gauntletChain = new ArrayList<>(gauntletLen);
        for (int i = 0; i < gauntletLen; i++) gauntletChain.add(buf.readUtf(64));
        int moveCount = Math.min(32, Math.max(0, buf.readVarInt()));
        Map<String, MoveDef> moves = new LinkedHashMap<>(moveCount);
        for (int i = 0; i < moveCount; i++) {
            MoveDef def = MoveDef.read(buf);
            moves.put(def.id(), def);
        }
        return new MoveSet(wc, List.copyOf(lightChain), heavy, chargedHeavy, running, jumping, plunge,
                shieldBash, afterRoll, List.copyOf(gauntletChain), Map.copyOf(moves));
    }
}
