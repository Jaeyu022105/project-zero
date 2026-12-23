package com.projectzero.combat.moves;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.mastery.WeaponMasteryService;
import com.projectzero.combat.hit.HitShape;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Datapack reload listener loading {@code data/projectzero/movesets/<weapon_class>.json}
 * (DESIGN-DOCUMENT.md §26a, Task 3).
 *
 * <p>Holds both the server-loaded map and the client-synced copy so client prediction and server
 * validation always agree on timings, shapes, stamina costs, and cancel windows.
 */
public final class MoveSetLoader extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    public static final MoveSetLoader INSTANCE = new MoveSetLoader();

    private static volatile Map<WeaponClass, MoveSet> SERVER_SETS = buildFallbackMap();
    private static volatile Map<WeaponClass, MoveSet> CLIENT_SETS = buildFallbackMap();

    private MoveSetLoader() {
        super(GSON, "movesets");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
        EnumMap<WeaponClass, MoveSet> loaded = new EnumMap<>(WeaponClass.class);
        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!entry.getValue().isJsonObject()) continue;
            WeaponClass wc = findById(id.getPath());
            if (wc == null) {
                ProjectZero.LOGGER.warn("MoveSetLoader: unknown weapon class '{}' in {}", id.getPath(), id);
                continue;
            }
            try {
                JsonObject obj = entry.getValue().getAsJsonObject();
                MoveSet set = MoveSet.fromJson(wc, obj);
                if (!set.moves().isEmpty()) {
                    loaded.put(wc, set);
                }
            } catch (RuntimeException ex) {
                ProjectZero.LOGGER.warn("MoveSetLoader: failed parsing {}: {}", id, ex.getMessage());
            }
        }
        // Guarantee every WeaponClass has a valid moveset even if a datapack omits one.
        for (WeaponClass wc : WeaponClass.values()) {
            loaded.computeIfAbsent(wc, MoveSetLoader::fallbackFor);
        }
        SERVER_SETS = Map.copyOf(loaded);
        ProjectZero.LOGGER.info("Loaded {} weapon move sets", loaded.size());
    }

    public static MoveSet serverSet(WeaponClass wc) {
        MoveSet set = SERVER_SETS.get(wc);
        return set != null ? set : fallbackFor(wc);
    }

    public static Collection<MoveSet> allServerSets() {
        return SERVER_SETS.values();
    }

    public static MoveSet clientSet(WeaponClass wc) {
        MoveSet set = CLIENT_SETS.get(wc);
        return set != null ? set : serverSet(wc);
    }

    /**
     * What {@code player} fights with right now: the weapon's set, or its gauntlet mix when worn gauntlets
     * join in, plus the moves this player's mastery has earned. */
    public static MoveSet setFor(Player player, WeaponClass wc) {
        MoveSet set = player.level().isClientSide() ? clientSet(wc) : serverSet(wc);
        if (!set.gauntletChain().isEmpty() && WeaponClassRules.gauntletsJoinIn(player)) set = set.withGauntlets();
        if (!set.masteryMoves().isEmpty()) set = set.withMastery(WeaponMasteryService.rank(player, wc));
        return set.artMove() != null && WeaponMasteryService.artReady(player, wc) ? set.withArt() : set;
    }

    public static void setClientSets(Collection<MoveSet> sets) {
        EnumMap<WeaponClass, MoveSet> map = new EnumMap<>(WeaponClass.class);
        for (MoveSet s : sets) {
            map.put(s.weaponClass(), s);
        }
        for (WeaponClass wc : WeaponClass.values()) {
            map.computeIfAbsent(wc, MoveSetLoader::fallbackFor);
        }
        CLIENT_SETS = Map.copyOf(map);
    }

    public static void resetClientSets() {
        CLIENT_SETS = buildFallbackMap();
    }

    private static WeaponClass findById(String path) {
        for (WeaponClass wc : WeaponClass.values()) {
            if (wc.id.equals(path)) return wc;
        }
        return null;
    }

    private static Map<WeaponClass, MoveSet> buildFallbackMap() {
        EnumMap<WeaponClass, MoveSet> map = new EnumMap<>(WeaponClass.class);
        for (WeaponClass wc : WeaponClass.values()) {
            map.put(wc, fallbackFor(wc));
        }
        return Map.copyOf(map);
    }

    private static MoveSet fallbackFor(WeaponClass wc) {
        WeaponClassRules.Stats st = WeaponClassRules.stats(wc);
        boolean heavy = WeaponClassRules.isHeavyBlade(wc);
        int windup = Math.max(1, st.windupTicks());
        float turn = heavy ? 25.0F : 90.0F;
        HitShape baseShape = st.defaultShape();
        PlayerAnim baseAnim = st.comboAnims()[0];
        MoveDef light1 = new MoveDef("light_1", baseAnim, windup, 2, heavy ? 8 : 5, baseShape,
                1.0F, st.poiseDamage(), heavy ? 0.55 : 0.30, heavy ? 15.0F : 11.0F,
                0.25, turn, false, List.of("light_1"), heavy ? 5 : 3, heavy ? 60.0F : 0.0F, false, false, false, 0.0, 0, false, MoveDef.Hand.MAIN, List.of());
        MoveDef heavyMove = new MoveDef("heavy", heavy ? PlayerAnim.HEAVY_SLAM : PlayerAnim.WEAPON_HEAVY,
                windup + 4, 3, heavy ? 12 : 8, baseShape,
                1.35F, st.poiseDamage() * 1.4, heavy ? 0.85 : 0.55, heavy ? 24.0F : 20.0F,
                0.35, heavy ? 20.0F : 55.0F, true, List.of(), heavy ? 8 : 5, 0.0F, false, false, false, 0.0, 0, false, MoveDef.Hand.MAIN, List.of());
        MoveDef charged = new MoveDef("charged_heavy", heavy ? PlayerAnim.HEAVY_SLAM
                        : (wc == WeaponClass.FIST || wc == WeaponClass.GAUNTLET ? PlayerAnim.SLAM : PlayerAnim.SWORD_LEAP_CLEAVE),
                windup + 5, 3, heavy ? 14 : 10, heavy ? HitShape.disc(2.2, 3.5) : baseShape,
                2.0F, st.poiseDamage() * 2.1, heavy ? 1.15 : 0.80, heavy ? 32.0F : 28.0F,
                0.45, 20.0F, true, List.of(), heavy ? 10 : 6, 0.0F, true, false, false, 0.0, 0, false, MoveDef.Hand.MAIN, List.of());
        MoveDef running = new MoveDef("running", PlayerAnim.RUN_SLASH,
                Math.max(2, windup), 2, heavy ? 9 : 6, baseShape,
                1.15F, st.poiseDamage() * 1.1, heavy ? 0.65 : 0.40, heavy ? 16.0F : 13.0F,
                st.runLunge() * 1.8, 45.0F, false, List.of("light_1"), heavy ? 6 : 3, 0.0F, false, false, false, 0.0, 0, false, MoveDef.Hand.MAIN, List.of());
        MoveDef jumping = new MoveDef("jumping", PlayerAnim.JUMP_ATTACK,
                Math.max(2, windup), 3, heavy ? 8 : 5, baseShape,
                1.20F, st.poiseDamage() * 1.2, heavy ? 0.65 : 0.45, heavy ? 16.0F : 13.0F,
                0.20, 60.0F, false, List.of(), heavy ? 5 : 3, 0.0F, false, false, false, 0.0, 0, false, MoveDef.Hand.MAIN, List.of());
        MoveDef plunge = new MoveDef("plunge", PlayerAnim.PLUNGE_ATTACK,
                3, 3, 10, HitShape.disc(1.0, heavy ? 3.2 : 2.4),
                1.50F, st.poiseDamage() * 1.6, heavy ? 0.95 : 0.65, heavy ? 22.0F : 18.0F,
                0.15, 30.0F, true, List.of(), 7, 0.0F, false, true, false, 0.0, 0, false, MoveDef.Hand.MAIN, List.of());
        Map<String, MoveDef> moves = Map.of(
                "light_1", light1,
                "heavy", heavyMove,
                "charged_heavy", charged,
                "running", running,
                "jumping", jumping,
                "plunge", plunge
        );
        return new MoveSet(wc, List.of("light_1"), "heavy", "charged_heavy", "running", "jumping", "plunge",
                null, null, List.of(), List.of(), null, moves);
    }
}
