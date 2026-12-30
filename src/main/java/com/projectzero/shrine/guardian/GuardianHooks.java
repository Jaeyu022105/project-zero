package com.projectzero.shrine.guardian;

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** The guardians' side of the shrine events. */
public final class GuardianHooks {
    private GuardianHooks() {}

    public static void seen(ServerPlayer p) { GuardianService.onSeen(p); }
    public static void gone(UUID player) { GuardianHeartBlockEntity.forget(player); }
    public static void clear() { GuardianHeartBlockEntity.clearAll(); }
    public static void struck(ServerPlayer p) { GuardianHeartBlockEntity.struck(p); }
    public static boolean leftInPeace(ServerPlayer p) { return GuardianHeartBlockEntity.leftInPeace(p); }

    /** For tests: pass a guardian's test at once, let the bound one go, or make it ready to be called again. */
    public static String command(ServerPlayer p, String what) {
        GuardianBonds bonds = GuardianBonds.get(p.server);
        GuardianKind held = bonds.heldBy(p.getUUID()), kind = GuardianKind.byName(what);
        if (kind != null) GuardianService.pass(p, kind);
        else if (held == null) return "You hold no guardian.";
        else if (what.equals("release")) GuardianService.release(p.server, held);
        else if (what.equals("ready")) {
            bonds.of(held).readyAt = 0;
            bonds.setDirty();
        } else return "Unknown: " + what;
        held = bonds.heldBy(p.getUUID());
        return "Guardian: " + (held == null ? "none" : held.getSerializedName());
    }
}
