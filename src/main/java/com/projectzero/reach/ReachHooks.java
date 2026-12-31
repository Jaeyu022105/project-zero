package com.projectzero.reach;

import net.minecraft.world.entity.player.Player;

import java.util.function.Predicate;

/** What common code asks the client; the client fills it in when it starts. */
public final class ReachHooks {
    private ReachHooks() {}

    public static Predicate<Player> jumpKey = p -> false;

    static boolean jumping(Player p) { return jumpKey.test(p); }
}
