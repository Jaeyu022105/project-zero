package com.projectzero.towers.boss;

/**
 * Optional hook implemented by dedicated floor bosses (such as {@link BriarholdEntity})
 * so {@link FloorBossController} can notify them on bar breaks and respect their custom multi-bar behavior.
 */
public interface FloorBossBehavior {
    /** Called when a health bar empties and the boss transitions to {@code newBar} (2..totalBars). */
    void onFloorBossBarBroken(int newBar, int totalBars);

    /** Called when a floor resets after a full party wipe or empty timeout. */
    default void onFloorBossReset() {}

    /** Marks whether this boss is actively managed by a {@link FloorBossController} (suppressing standalone bar handling). */
    void setManagedByTowerController(boolean managed);
}
