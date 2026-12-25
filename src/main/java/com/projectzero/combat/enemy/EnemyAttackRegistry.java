package com.projectzero.combat.enemy;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Datapack reload listener for {@code data/<namespace>/enemy_attacks/<mob>/<attack>.json}.
 * Validates every attack against the game-feel timing rules, clamps with a warning on violation,
 * and checks each mob's phase-1 range coverage for dead bands.
 */
public final class EnemyAttackRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new Gson();
    public static final EnemyAttackRegistry INSTANCE = new EnemyAttackRegistry();

    private Map<String, Map<String, EnemyAttack>> byMob = Map.of();

    private EnemyAttackRegistry() {
        super(GSON, "enemy_attacks");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Map<String, EnemyAttack>> loaded = new TreeMap<>();
        int count = 0;
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            ResourceLocation fileId = entry.getKey();
            String path = fileId.getPath();
            int slash = path.indexOf('/');
            if (slash <= 0 || slash >= path.length() - 1) {
                ProjectZero.LOGGER.warn("Skipping enemy attack {}: expected path <mob>/<attack>.json", fileId);
                continue;
            }
            String mobKey = path.substring(0, slash);
            String attackId = path.substring(slash + 1);
            try {
                EnemyAttack atk = parse(fileId, mobKey, attackId,
                        GsonHelper.convertToJsonObject(entry.getValue(), "enemy_attack"));
                loaded.computeIfAbsent(mobKey, k -> new LinkedHashMap<>()).put(attackId, atk);
                count++;
            } catch (RuntimeException ex) {
                ProjectZero.LOGGER.error("Skipping enemy attack {}: {}", fileId, ex.getMessage());
            }
        }
        Map<String, Map<String, EnemyAttack>> frozen = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, EnemyAttack>> e : loaded.entrySet()) {
            Map<String, EnemyAttack> attacks = Collections.unmodifiableMap(e.getValue());
            frozen.put(e.getKey(), attacks);
            checkRangeGaps(e.getKey(), attacks);
        }
        byMob = Collections.unmodifiableMap(frozen);
        ProjectZero.LOGGER.info("Loaded {} enemy attacks across {} mobs", count, frozen.size());
    }

    /**
     * Warns if there is any distance band between {@code 0} and a mob's largest phase-1
     * {@code max_range} where no pickable ({@code weight > 0}) attack can be chosen.
     */
    private static void checkRangeGaps(String mobKey, Map<String, EnemyAttack> attacks) {
        List<EnemyAttack> phase1 = new ArrayList<>();
        double overallMax = 0.0;
        for (EnemyAttack atk : attacks.values()) {
            if (atk.minPhase() <= 1 && atk.weight() > 0) {
                phase1.add(atk);
                if (atk.maxRange() > overallMax) {
                    overallMax = atk.maxRange();
                }
            }
        }
        if (phase1.isEmpty() || overallMax <= 0.0) return;

        phase1.sort(Comparator.comparingDouble(EnemyAttack::minRange));
        double covered = 0.0;
        for (EnemyAttack atk : phase1) {
            if (atk.minRange() > covered + 1.0E-4) {
                ProjectZero.LOGGER.warn(
                        "Enemy attack range gap for '{}': no phase-1 attack covers [{}, {}] blocks (overall max {})",
                        mobKey,
                        String.format(Locale.ROOT, "%.2f", covered),
                        String.format(Locale.ROOT, "%.2f", atk.minRange()),
                        String.format(Locale.ROOT, "%.2f", overallMax));
            }
            if (atk.maxRange() > covered) {
                covered = atk.maxRange();
            }
        }
    }

    private static EnemyAttack parse(ResourceLocation fileId, String mobKey, String attackId, JsonObject json) {
        String rawType = GsonHelper.getAsString(json, "type", "melee").toLowerCase(Locale.ROOT);
        EnemyAttack.Type type = switch (rawType) {
            case "projectile" -> EnemyAttack.Type.PROJECTILE;
            case "spell" -> EnemyAttack.Type.SPELL;
            default -> EnemyAttack.Type.MELEE;
        };

        int windup = Math.max(1, GsonHelper.getAsInt(json, "windup", 10));
        int signal = Math.max(1, GsonHelper.getAsInt(json, "signal", 5));
        int strike = Math.max(EnemyAttackRules.MIN_STRIKE_TICKS, GsonHelper.getAsInt(json, "strike", 2));
        int endPose = GsonHelper.getAsInt(json, "end_pose", 4);
        int recover = Math.max(1, GsonHelper.getAsInt(json, "recover", 16));

        String chain = json.has("chain") && !json.get("chain").isJsonNull()
                ? GsonHelper.getAsString(json, "chain", "")
                : null;
        if (chain != null && chain.isBlank()) chain = null;

        // Validate game-feel rules and clamp on violation (applies to both melee and projectile attacks).
        if (signal + strike < EnemyAttackRules.MIN_SIGNAL_PLUS_STRIKE_TICKS) {
            int clamped = EnemyAttackRules.MIN_SIGNAL_PLUS_STRIKE_TICKS - strike;
            ProjectZero.LOGGER.warn("Enemy attack {}: signal ({}) + strike ({}) < {}; clamping signal to {}",
                    fileId, signal, strike, EnemyAttackRules.MIN_SIGNAL_PLUS_STRIKE_TICKS, clamped);
            signal = clamped;
        }
        if (endPose < EnemyAttackRules.MIN_END_POSE_TICKS) {
            ProjectZero.LOGGER.warn("Enemy attack {}: end_pose ({}) < {}; clamping to {}",
                    fileId, endPose, EnemyAttackRules.MIN_END_POSE_TICKS, EnemyAttackRules.MIN_END_POSE_TICKS);
            endPose = EnemyAttackRules.MIN_END_POSE_TICKS;
        }
        if (chain == null) {
            int maxOther = Math.max(Math.max(windup, signal), Math.max(strike, endPose));
            if (recover < maxOther) {
                ProjectZero.LOGGER.warn("Enemy attack {}: non-chaining recover ({}) is shorter than longest phase ({}); clamping recover to {}",
                        fileId, recover, maxOther, maxOther);
                recover = maxOther;
            }
        }

        double reach = Math.max(0.5, GsonHelper.getAsDouble(json, "reach", 3.0));
        double arc = Math.max(5.0, Math.min(360.0, GsonHelper.getAsDouble(json, "arc", 90.0)));
        double damage = Math.max(0.0, GsonHelper.getAsDouble(json, "damage", 1.0));
        double poiseDamage = Math.max(0.0, GsonHelper.getAsDouble(json, "poise_damage", 0.0));
        double knockback = Math.max(0.0, GsonHelper.getAsDouble(json, "knockback", EnemyAttackRules.DEFAULT_KNOCKBACK));
        boolean parryable = GsonHelper.getAsBoolean(json, "parryable", true);
        boolean groundOnly = GsonHelper.getAsBoolean(json, "ground_only", false);
        double lunge = Math.max(0.0, GsonHelper.getAsDouble(json, "lunge", 0.0));
        double minRange = Math.max(0.0, GsonHelper.getAsDouble(json, "min_range", 0.0));
        double maxRange = Math.max(minRange + 0.5, GsonHelper.getAsDouble(json, "max_range", reach));
        int weight = Math.max(0, GsonHelper.getAsInt(json, "weight", 10));
        int cooldown = Math.max(0, GsonHelper.getAsInt(json, "cooldown", 20));
        int minPhase = Math.max(1, GsonHelper.getAsInt(json, "min_phase", 1));

        EnemyAttack.ProjectileSpec projectile = null;
        if (type == EnemyAttack.Type.PROJECTILE) {
            if (json.has("projectile") && json.get("projectile").isJsonObject()) {
                JsonObject p = json.getAsJsonObject("projectile");
                ResourceLocation entityId = ResourceLocation.tryParse(
                        GsonHelper.getAsString(p, "entity", "projectzero:sling_stone"));
                if (entityId == null) entityId = ProjectZero.id("sling_stone");
                float speed = Math.max(0.1F, GsonHelper.getAsFloat(p, "speed", 1.4F));
                float inaccuracy = Math.max(0.0F, GsonHelper.getAsFloat(p, "inaccuracy", 2.0F));
                boolean gravity = GsonHelper.getAsBoolean(p, "gravity", true);
                int projCount = Math.max(1, GsonHelper.getAsInt(p, "count", 1));
                float spread = Math.max(0.0F, GsonHelper.getAsFloat(p, "spread", 0.0F));
                projectile = new EnemyAttack.ProjectileSpec(entityId, speed, inaccuracy, gravity, projCount, spread);
            } else {
                projectile = new EnemyAttack.ProjectileSpec(
                        ProjectZero.id("sling_stone"), 1.4F, 2.0F, true, 1, 0.0F);
            }
        }

        EnemyAttack.SpellCast spell = null;
        if (type == EnemyAttack.Type.SPELL) {
            JsonObject sp = json.has("spell") && json.get("spell").isJsonObject() ? json.getAsJsonObject("spell") : new JsonObject();
            spell = new EnemyAttack.SpellCast(GsonHelper.getAsString(sp, "element", "arcane"),
                    Math.max(0.3F, GsonHelper.getAsFloat(sp, "circle", 0.8F)),
                    Math.max(1, GsonHelper.getAsInt(sp, "counters", 1)),
                    GsonHelper.getAsBoolean(sp, "learnable", false));
        }

        EnemyAttack.Sounds sounds = EnemyAttack.Sounds.NONE;
        if (json.has("sounds") && json.get("sounds").isJsonObject()) {
            JsonObject s = json.getAsJsonObject("sounds");
            sounds = new EnemyAttack.Sounds(
                    parseSound(s, "windup"),
                    parseSound(s, "signal"),
                    parseSound(s, "strike"),
                    parseSound(s, "impact"));
        }

        return new EnemyAttack(attackId, mobKey, type, windup, signal, strike, endPose, recover,
                reach, arc, damage, poiseDamage, knockback, parryable, groundOnly, lunge,
                minRange, maxRange, weight, cooldown, minPhase, chain, projectile, spell, sounds,
                Math.max(0.0, Math.min(com.projectzero.fx.GroundRipple.MAX_RADIUS, GsonHelper.getAsDouble(json, "ripple", 0.0))));
    }

    private static @Nullable ResourceLocation parseSound(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return null;
        String raw = GsonHelper.getAsString(obj, key, "");
        return raw.isBlank() ? null : ResourceLocation.tryParse(raw);
    }

    public static List<EnemyAttack> attacksFor(String mobKey) {
        Map<String, EnemyAttack> map = INSTANCE.byMob.get(mobKey);
        return map == null ? List.of() : new ArrayList<>(map.values());
    }

    public static @Nullable EnemyAttack get(String mobKey, String attackId) {
        Map<String, EnemyAttack> map = INSTANCE.byMob.get(mobKey);
        return map == null ? null : map.get(attackId);
    }
}
