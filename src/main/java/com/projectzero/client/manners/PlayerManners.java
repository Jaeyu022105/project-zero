package com.projectzero.client.manners;

import com.projectzero.manners.Gesture;
import com.projectzero.manners.WalkStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** What this client knows of the players' manners: the gesture they are making and how they walk (§49). */
public final class PlayerManners {
    private PlayerManners() {}

    /** A gesture under way. */
    public static final class Doing {
        public final Gesture gesture;
        final int start, ticks;

        Doing(Gesture gesture, int start, int ticks) {
            this.gesture = gesture;
            this.start = start;
            this.ticks = ticks;
        }

        public float elapsed(float age) { return age - start; }

        /** Eases in and out. */
        public float weight(float age) {
            float t = elapsed(age);
            if (t < 0F || t > ticks + OUT) return 0F;
            float w = Math.min(1F, Math.min(t / IN, (ticks + OUT - t) / OUT));
            return w * w * (3F - 2F * w);
        }
    }

    private static final float IN = 5F, OUT = 7F;
    private static final Map<Player, Doing> DOING = new WeakHashMap<>();
    private static final Map<Integer, WalkStyle> WALKS = new HashMap<>();

    public static void gesture(int entityId, Gesture gesture, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level == null ? null : mc.level.getEntity(entityId);
        if (!(e instanceof Player player)) return;
        if (gesture == null || ticks <= 0) DOING.remove(player);
        else DOING.put(player, new Doing(gesture, player.tickCount, ticks));
    }

    public static Doing doing(Player player, float age) {
        Doing d = DOING.get(player);
        if (d == null) return null;
        if (d.elapsed(age) > d.ticks + OUT || d.elapsed(age) < -1F) {
            DOING.remove(player);
            return null;
        }
        return d;
    }

    /** A swing, a block, a hit: no more waving. */
    public static void drop(Player player) { DOING.remove(player); }

    public static void walk(int entityId, WalkStyle style) {
        if (style == WalkStyle.NORMAL) WALKS.remove(entityId);
        else WALKS.put(entityId, style);
    }

    public static WalkStyle walk(Player player) { return WALKS.getOrDefault(player.getId(), WalkStyle.NORMAL); }

    public static void clear() {
        DOING.clear();
        WALKS.clear();
    }
}
