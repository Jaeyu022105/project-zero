package com.projectzero.combat.dodge;

import com.projectzero.combat.ArmorWeight;
import com.projectzero.combat.ArmorWeightRules;
import net.minecraft.world.entity.player.Player;

/**
 * Dodge roll and backstep timing, distance, i-frame, and armor-weight tables
 * (DESIGN-DOCUMENT.md §26a, Task 4).
 */
public final class DodgeRules {
    private DodgeRules() {}

    public record Spec(
            double distanceBlocks,
            int durationTicks,
            int iframeTicks,
            int extraRecoveryTicks
    ) {}

    public static final Spec BACKSTEP = new Spec(1.5, 6, 4, 2);

    /**
     * Roll parameters by overall {@link ArmorWeight}:
     * light/none 3.5 blocks / 8 i-frames, medium 3.0 / 6, heavy 2.5 / 4 + 4 extra recovery ticks.
     */
    public static Spec rollSpec(ArmorWeight weight) {
        return switch (weight) {
            case NONE, LIGHT -> new Spec(3.5, 10, 8, 0);
            case MEDIUM -> new Spec(3.0, 10, 6, 0);
            case HEAVY -> new Spec(2.5, 10, 4, 4);
        };
    }

    public static Spec specFor(Player player, boolean backstep) {
        return backstep ? BACKSTEP : rollSpec(ArmorWeightRules.overall(player));
    }

    /** Horizontal velocity magnitude per tick to cover {@code distanceBlocks} over {@code durationTicks}. */
    public static double horizontalSpeed(Spec spec) {
        // Accounts for Minecraft ground/air drag while delivering crisp roll travel.
        return (spec.distanceBlocks() / Math.max(1, spec.durationTicks())) * 1.18;
    }
}
