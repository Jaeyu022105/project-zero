package com.projectzero.magic;

import com.projectzero.ProjectZero;
import net.minecraft.world.entity.player.Player;

/**
 * Mage Circle I..VII (MAGIC-COMBAT-PLAN §10b). Shown as halo rings on every circle the player casts.
 * Stored in persistent data; Circle Trials (M8/M11) raise it. Until then everyone with a catalyst is
 * Circle I and {@code /pz magic circle <n>} sets it for testing.
 */
public final class CircleRank {
    private CircleRank() {}

    public static final String KEY = ProjectZero.MOD_ID + ":mage_circle";
    public static final int MAX = 7;

    public static int of(Player player) {
        int c = player.getPersistentData().getInt(KEY);
        return Math.max(1, Math.min(MAX, c));
    }

    public static void set(Player player, int circle) {
        player.getPersistentData().putInt(KEY, Math.max(1, Math.min(MAX, circle)));
    }
}
