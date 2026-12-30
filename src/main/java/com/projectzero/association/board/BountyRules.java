package com.projectzero.association.board;

import com.projectzero.association.QuestTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Balance numbers, placement geometry, and display formatting for the Hunter Association
 * Bounty Board and Bounty Slips (DESIGN-DOCUMENT.md §16c).
 */
public final class BountyRules {
    private BountyRules() {}

    /** Daily refill target per board panel (a 3x2 wall holds ~18 notices). */
    public static final int NOTICES_PER_PANEL = 3;
    /** Maximum notices a single panel may hold, including player-returned slips. */
    public static final int MAX_NOTICES_PER_PANEL = 5;
    /** Size of one pinned notice on a 16x16 panel face (in pixels). */
    public static final float NOTICE_SIZE = 6.0F;
    public static final float NOTICE_HALF = NOTICE_SIZE * 0.5F;
    /** Maximum random tilt angle in degrees (-12..+12). */
    public static final float MAX_TILT_DEG = 12.0F;
    /** Number of pin color variants. */
    public static final int PIN_COLOR_COUNT = 4;
    /** Maximum allowed area overlap between two notices (25% of a 6x6 notice = 9 sq px). */
    public static final float MAX_OVERLAP_FRACTION = 0.25F;
    public static final float MAX_OVERLAP_AREA = NOTICE_SIZE * NOTICE_SIZE * MAX_OVERLAP_FRACTION;
    /** Refill interval: once per Minecraft day (24000 ticks). */
    public static final long REFILL_INTERVAL_TICKS = 24000L;
    /** How often a loaded bounty board checks for a daily refill on server tick. */
    public static final int BOARD_TICK_INTERVAL = 200;
    /** How often the server checks whether a player still carries their stamped slip (once per second). */
    public static final int SLIP_CHECK_INTERVAL_TICKS = 20;
    /** Grace period before an active slip-based quest is abandoned if the slip leaves inventory (30s). */
    public static final int MISSING_SLIP_GRACE_TICKS = 20 * 30;
    /** Confirmation window when pinning back an active stamped slip (5s). */
    public static final int ABANDON_CONFIRM_TICKS = 20 * 5;

    /**
     * Converts a world hit point on the panel's front face into {@code [u, v]} in pixels (0..16).
     * {@code u} increases left-to-right for a reader facing the board; {@code v} increases bottom-to-top.
     */
    public static float[] hitToFaceUV(Direction facing, BlockPos pos, Vec3 hitLoc) {
        double rx = hitLoc.x - pos.getX();
        double ry = hitLoc.y - pos.getY();
        double rz = hitLoc.z - pos.getZ();
        double uNorm = switch (facing) {
            case NORTH -> 1.0 - rx;
            case SOUTH -> rx;
            case EAST -> 1.0 - rz;
            case WEST -> rz;
            default -> rx;
        };
        float u = (float) Mth.clamp(uNorm * 16.0, 0.0, 16.0);
        float v = (float) Mth.clamp(ry * 16.0, 0.0, 16.0);
        return new float[]{u, v};
    }

    /** Returns {@code [minU, maxU, minV, maxV]} for a notice center so it stays inside the cork area. */
    public static float[] centerBounds(BlockState state) {
        float leftRail = state.hasProperty(BountyBoardBlock.EDGE_LEFT) && state.getValue(BountyBoardBlock.EDGE_LEFT) ? 1.0F : 0.0F;
        float rightRail = state.hasProperty(BountyBoardBlock.EDGE_RIGHT) && state.getValue(BountyBoardBlock.EDGE_RIGHT) ? 1.0F : 0.0F;
        float downRail = state.hasProperty(BountyBoardBlock.EDGE_DOWN) && state.getValue(BountyBoardBlock.EDGE_DOWN) ? 1.0F : 0.0F;
        float upRail = state.hasProperty(BountyBoardBlock.EDGE_UP) && state.getValue(BountyBoardBlock.EDGE_UP) ? 1.0F : 0.0F;
        return new float[]{
                leftRail + NOTICE_HALF,
                16.0F - rightRail - NOTICE_HALF,
                downRail + NOTICE_HALF,
                16.0F - upRail - NOTICE_HALF
        };
    }

    /** Axis-aligned overlap area (in square pixels) between two 6x6 notices centered at (u1,v1) and (u2,v2). */
    public static float overlapArea(float u1, float v1, float u2, float v2) {
        float ox = Math.max(0.0F, NOTICE_SIZE - Math.abs(u1 - u2));
        float oy = Math.max(0.0F, NOTICE_SIZE - Math.abs(v1 - v2));
        return ox * oy;
    }

    /** Returns whether a 6x6 notice centered at (u, v) fits inside the panel and within the overlap limit. */
    public static boolean canPlace(BlockState state, List<PinnedNotice> existing, float u, float v) {
        float[] b = centerBounds(state);
        if (u < b[0] || u > b[1] || v < b[2] || v > b[3]) return false;
        for (PinnedNotice n : existing) {
            if (overlapArea(u, v, n.u(), n.v()) > MAX_OVERLAP_AREA) {
                return false;
            }
        }
        return true;
    }

    /** Human-readable quest summary, e.g. {@code Hunt 6 Slimes}, {@code Clear a D-rank gate}, {@code Deliver 5 Sinew}. */
    public static String formatSummary(QuestTemplate q) {
        if (q == null) return "Unknown bounty";
        if ("ashen_hand_cutthroats".equals(q.id())) {
            return "Ashen Hand cutthroats (" + q.count() + ")";
        }
        return switch (q.type()) {
            case HUNT -> "Hunt " + q.count() + " " + prettyTarget(q.target());
            case DELIVER -> "Deliver " + q.count() + " " + prettyTarget(q.target());
            case GATE_CLEAR -> "Clear " + (q.count() == 1 ? "a " : q.count() + " ")
                    + q.target() + "-rank gate" + (q.count() == 1 ? "" : "s");
            case ESCORT -> "Escort " + (q.target().matches("[aeiou].*") ? "an " : "a ") + prettyTarget(q.target());
            case SURVEY -> "Survey " + q.count() + " places";
            case DISCOVER -> "Find " + (q.count() == 1 ? "a new town" : q.count() + " new towns");
        };
    }

    public static String prettyTarget(String raw) {
        String tail = raw.contains(":") ? raw.substring(raw.indexOf(':') + 1) : raw;
        return Arrays.stream(tail.replace('_', ' ').split(" "))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(Collectors.joining(" "));
    }
}
