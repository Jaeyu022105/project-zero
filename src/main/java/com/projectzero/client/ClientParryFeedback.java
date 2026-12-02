package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.network.ParryFeedbackPacket;

/**
 * Client-safe receiver for {@link ParryFeedbackPacket}. No client-only imports so packet registration is server-safe.
 * TODO(claude-art): hook hitstop freeze, camera punch, and weapon-class parry/riposte sparks here.
 */
public final class ClientParryFeedback {
    private ClientParryFeedback() {}

    private static int lastKind = -1;
    private static int lastHitstop = 0;
    private static int count = 0;

    public static void onFeedback(int playerId, int attackerId, int kind, int hitstopTicks) {
        lastKind = kind;
        lastHitstop = hitstopTicks;
        count++;
        String label = switch (kind) {
            case ParryFeedbackPacket.KIND_PARRY -> "PARRY";
            case ParryFeedbackPacket.KIND_BLOCK -> "BLOCK";
            case ParryFeedbackPacket.KIND_RIPOSTE -> "RIPOSTE";
            default -> "UNKNOWN(" + kind + ")";
        };
        ProjectZero.LOGGER.debug("[ParryFeedback] {} player={} attacker={} hitstop={}t",
                label, playerId, attackerId, hitstopTicks);
    }

    public static int lastKind() { return lastKind; }
    public static int lastHitstop() { return lastHitstop; }
    public static int count() { return count; }
    public static void reset() { lastKind = -1; lastHitstop = 0; count = 0; }
}
