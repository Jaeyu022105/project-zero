package com.projectzero.association.board;

import com.projectzero.association.QuestTemplate;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Balance numbers and display formatting for the Hunter Association Bounty Board and Bounty Slips
 * (DESIGN-DOCUMENT.md §16c).
 */
public final class BountyRules {
    private BountyRules() {}

    /** Number of paper notice slots on one Frontier Office bounty board (2x2 grid). */
    public static final int SLOTS = 4;
    /** Refill interval: once per Minecraft day (24000 ticks). */
    public static final long REFILL_INTERVAL_TICKS = 24000L;
    /** How often a loaded bounty board checks for a daily refill on server tick. */
    public static final int BOARD_TICK_INTERVAL = 200;
    /** How often the server checks whether a player still carries their stamped slip (once per second). */
    public static final int SLIP_CHECK_INTERVAL_TICKS = 20;
    /** Grace period before an active slip-based quest is abandoned if the slip leaves inventory (30s). */
    public static final int MISSING_SLIP_GRACE_TICKS = 20 * 30;

    /** Human-readable quest summary, e.g. {@code Hunt 6 Slime}, {@code Clear a D-rank gate}, {@code Deliver 5 Sinew}. */
    public static String formatSummary(QuestTemplate q) {
        if (q == null) return "Unknown bounty";
        return switch (q.type()) {
            case HUNT -> "Hunt " + q.count() + " " + prettyTarget(q.target());
            case DELIVER -> "Deliver " + q.count() + " " + prettyTarget(q.target());
            case GATE_CLEAR -> "Clear " + (q.count() == 1 ? "a " : q.count() + " ")
                    + q.target() + "-rank gate" + (q.count() == 1 ? "" : "s");
        };
    }

    public static String prettyTarget(String raw) {
        String tail = raw.contains(":") ? raw.substring(raw.indexOf(':') + 1) : raw;
        return Arrays.stream(tail.replace('_', ' ').split(" "))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(Collectors.joining(" "));
    }
}
