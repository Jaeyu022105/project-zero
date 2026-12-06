package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.network.ParryFeedbackPacket;

/**
 * Client-safe receiver for {@link ParryFeedbackPacket}. No client-only imports so packet registration is server-safe.
 * Turns a parry or block into hit feel through {@link ClientSkillVisuals} (also client-safe): a
 * parry freezes the attacker in a white flash for the hitstop, shakes the camera and gives a short
 * FOV punch; a plain block only nudges the camera. Riposte juice is sent by the server directly.
 * TODO(claude-art): weapon-class parry/riposte spark sprites.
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
        switch (kind) {
            case ParryFeedbackPacket.KIND_PARRY -> {
                int ticks = Math.max(2, hitstopTicks);
                if (attackerId >= 0) {
                    ClientSkillVisuals.add(attackerId, ClientSkillVisuals.Kind.HIT_FLASH.ordinal(), 0xFFFFFF, ticks);
                }
                ClientSkillVisuals.add(playerId, ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, ticks);
                ClientSkillVisuals.add(playerId, ClientSkillVisuals.Kind.PUNCH.ordinal(), 0, 3);
            }
            case ParryFeedbackPacket.KIND_BLOCK ->
                    ClientSkillVisuals.add(playerId, ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, Math.max(1, hitstopTicks));
            default -> { }
        }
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
