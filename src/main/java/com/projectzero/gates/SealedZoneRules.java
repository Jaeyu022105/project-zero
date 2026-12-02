package com.projectzero.gates;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/**
 * Balance numbers and geometry helpers for Sealed Zones (open-world domes, DESIGN-DOCUMENT.md §9).
 *
 * <p>Dome shape: a vertical cylinder from world bottom up to {@code center.y} capped by a
 * hemisphere of the same radius above {@code center.y}, so players cannot dig beneath or fly over.
 */
public final class SealedZoneRules {
    private SealedZoneRules() {}

    /** Gamerule toggling Sealed Zones (default true). */
    public static final GameRules.Key<GameRules.BooleanValue> RULE_SEALED_ZONES =
            GameRules.register("projectzero:sealedZones", GameRules.Category.SPAWNING,
                    GameRules.BooleanValue.create(true));

    /** Warning period in ticks before the dome seals (~10 s). */
    public static final int WARNING_TICKS = 200;
    /** Players within radius + WARNING_NOTIFY_MARGIN receive the warning notice. */
    public static final int WARNING_NOTIFY_MARGIN = 32;
    /** Minimum buffer outside world spawn and player respawn points. */
    public static final int PROTECTED_SPAWN_MARGIN = 64;

    // ---- Wave & healing knobs (Tasks 4 & 5) ----
    public static final int WAVES = 4;
    public static final int WAVE_INTERVAL_TICKS = 600;
    public static final int ACTIVE_PLAYER_MARGIN = 64;
    public static final double MIN_SPAWN_PLAYER_DIST = 16.0;
    public static final int HEAL_TICKS = 20 * 45;

    /** Debug override set by {@code /pz zone chance <0-100>}; -1 uses the per-rank defaults. */
    private static int debugChanceOverride = -1;

    public static void init() {}

    public static boolean isEnabled(Level level) {
        return level != null && level.getGameRules().getBoolean(RULE_SEALED_ZONES);
    }

    public static void setDebugChanceOverride(int percent) {
        debugChanceOverride = percent;
    }

    public static int debugChanceOverride() {
        return debugChanceOverride;
    }

    /** Chance a naturally spawned gate of {@code rank} becomes a Sealed Zone instead of a portal. */
    public static double naturalChance(GateRank rank) {
        if (rank.ordinal() < GateRank.B.ordinal()) return 0.0;
        if (debugChanceOverride >= 0) return Math.min(100, debugChanceOverride) / 100.0;
        return switch (rank) {
            case B -> 0.15;
            case A -> 0.20;
            case S -> 0.25;
            default -> 0.0;
        };
    }

    /** Dome radius in blocks (diameter = 2 * radius -> 150 to 400 blocks across for B..S). */
    public static int radiusFor(GateRank rank) {
        return switch (rank) {
            case B -> 75;
            case A -> 120;
            case S -> 200;
            case C -> 60;
            case D -> 50;
            case E -> 40;
        };
    }

    /** Maximum simultaneous living zone monsters inside a zone of {@code rank}. */
    public static int maxLiveMobs(GateRank rank) {
        return switch (rank) {
            case B -> 18;
            case A -> 24;
            case S -> 30;
            default -> 14;
        };
    }

    /** Monsters spawned per wave inside a zone of {@code rank}. */
    public static int waveSize(GateRank rank) {
        return switch (rank) {
            case B -> 6;
            case A -> 8;
            case S -> 10;
            default -> 5;
        };
    }

    /** Vertical cylinder headroom above {@code center.y} before the dome curves into a hemisphere. */
    public static final int DOME_CYLINDER_HEIGHT = 48;

    /**
     * Cylinder-plus-hemisphere containment check:
     * horizontal distance <= radius up to {@code center.y + DOME_CYLINDER_HEIGHT}, and 3D hemisphere
     * of the same radius above that, so hilly terrain fits inside while blocking flying/pillaring over.
     */
    public static boolean isInsideDome(BlockPos center, int radius, double x, double y, double z) {
        double dx = x - (center.getX() + 0.5);
        double dz = z - (center.getZ() + 0.5);
        double r2 = (double) radius * radius;
        double capY = center.getY() + DOME_CYLINDER_HEIGHT;
        if (y <= capY) {
            return dx * dx + dz * dz <= r2;
        }
        double dy = y - capY;
        return dx * dx + dy * dy + dz * dz <= r2;
    }

    public static double horizontalDistance(BlockPos center, double x, double z) {
        double dx = x - (center.getX() + 0.5);
        double dz = z - (center.getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz);
    }
}
