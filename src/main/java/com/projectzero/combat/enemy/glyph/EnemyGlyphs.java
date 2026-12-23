package com.projectzero.combat.enemy.glyph;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.network.EnemyGlyphPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.WorldGlyphPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The magic circles of monsters (DESIGN-DOCUMENT §38): which circles an attack opens is data
 * ({@code data/<ns>/enemy_glyphs/<mob>.json}); the attack controller tells this class about every phase and it tells
 * the clients. Only looks: an attack without an entry, or a mob without a file, simply shows no circle.
 */
public final class EnemyGlyphs extends SimpleJsonResourceReloadListener {
    public static final EnemyGlyphs INSTANCE = new EnemyGlyphs();

    /** What a caster's circles look like: the design and its two colours. */
    public record Look(String style, int core, int edge) {}

    private record Caster(Look look, Map<String, List<EnemyGlyph>> attacks) {}

    private Map<String, Caster> casters = Map.of();

    private EnemyGlyphs() {
        super(new Gson(), "enemy_glyphs");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Caster> loaded = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                JsonObject o = GsonHelper.convertToJsonObject(json, "enemy_glyphs");
                Look look = new Look(GsonHelper.getAsString(o, "style"), colour(o, "core"), colour(o, "edge"));
                Map<String, List<EnemyGlyph>> attacks = new HashMap<>();
                for (var e : GsonHelper.getAsJsonObject(o, "attacks", new JsonObject()).entrySet()) {
                    List<EnemyGlyph> list = new ArrayList<>();
                    for (JsonElement g : e.getValue().getAsJsonArray()) list.add(EnemyGlyph.parse(g.getAsJsonObject()));
                    attacks.put(e.getKey(), List.copyOf(list));
                }
                loaded.put(id.getPath(), new Caster(look, attacks));
            } catch (RuntimeException ex) {
                ProjectZero.LOGGER.error("Skipping enemy glyphs {}: {}", id, ex.getMessage());
            }
        });
        casters = Map.copyOf(loaded);
        ProjectZero.LOGGER.info("Loaded magic circles for {} mobs", casters.size());
    }

    private static int colour(JsonObject o, String key) {
        return Integer.parseInt(GsonHelper.getAsString(o, key).replace("#", ""), 16);
    }

    /** The look of a mob's circles, or null when it does not use magic. */
    public static @Nullable Look look(String mobKey) {
        Caster c = INSTANCE.casters.get(mobKey);
        return c == null ? null : c.look;
    }

    /** Every attack that has circles, for {@code /pz enemy} and tests. */
    public static Map<String, List<EnemyGlyph>> attacks(String mobKey) {
        Caster c = INSTANCE.casters.get(mobKey);
        return c == null ? Map.of() : c.attacks;
    }

    // ---------------------------------------------------------------- the attack controller calls these

    public static void onPhase(Mob mob, EnemyAttackMob owner, EnemyAttack attack, EnemyAttackPhase phase, int ticks) {
        if (phase != EnemyAttackPhase.WINDUP && phase != EnemyAttackPhase.STRIKE) return;
        Caster c = INSTANCE.casters.get(owner.enemyMobKey());
        List<EnemyGlyph> glyphs = c == null ? null : c.attacks.get(attack.id());
        if (glyphs == null) {
            // A chained blow without circles of its own puts out those of the one before.
            if (c != null && phase == EnemyAttackPhase.WINDUP) send(mob, EnemyGlyphPacket.end(mob.getId(), EnemyGlyphPacket.FADE));
            return;
        }
        if (phase == EnemyAttackPhase.STRIKE) {
            send(mob, EnemyGlyphPacket.end(mob.getId(), EnemyGlyphPacket.RELEASE));
            return;
        }
        LivingEntity target = mob.getTarget();
        send(mob, EnemyGlyphPacket.open(mob.getId(), target == null ? -1 : target.getId(), c.look, ticks, attack.signal(), glyphs));
    }

    /** The attack was broken off: its circles shatter. */
    public static void interrupted(Mob mob, EnemyAttackMob owner, @Nullable EnemyAttack attack, EnemyAttackPhase phase) {
        if (attack == null || phase != EnemyAttackPhase.WINDUP && phase != EnemyAttackPhase.SIGNAL) return;
        if (attacks(owner.enemyMobKey()).containsKey(attack.id())) send(mob, EnemyGlyphPacket.end(mob.getId(), EnemyGlyphPacket.SHATTER));
    }

    private static void send(Entity mob, EnemyGlyphPacket packet) {
        ModNetwork.sendToTrackingEntity(mob, packet);
    }

    // ---------------------------------------------------------------- circles that stand in the world

    /** A circle on the floor that fills up and goes off after {@code ticks}. */
    public static void onFloor(ServerLevel level, Look look, Vec3 at, double radius, int ticks) {
        world(level, new WorldGlyphPacket(WorldGlyphPacket.FLOOR, look.style(), look.core(), look.edge(), at, new Vec3(0, 1, 0), (float) radius, ticks));
    }

    /** A small cross-marked circle where a shard is going to land. */
    public static void landing(ServerLevel level, Look look, Vec3 at, double radius, int ticks) {
        world(level, new WorldGlyphPacket(WorldGlyphPacket.LANDING, look.style(), look.core(), look.edge(), at, new Vec3(0, 1, 0), (float) radius, ticks));
    }

    /** A circle hanging in the air that something is about to come out of, along {@code facing}. */
    public static void portal(ServerLevel level, Look look, Vec3 at, Vec3 facing, double radius, int ticks) {
        world(level, new WorldGlyphPacket(WorldGlyphPacket.PORTAL, look.style(), look.core(), look.edge(), at, facing, (float) radius, ticks));
    }

    private static void world(ServerLevel level, WorldGlyphPacket packet) {
        ModNetwork.sendNear(level, BlockPos.containing(packet.at()), packet);
    }
}
