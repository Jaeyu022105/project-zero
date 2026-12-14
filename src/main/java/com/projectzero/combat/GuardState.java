package com.projectzero.combat;

/**
 * Transient server-side guard state per player. Never saved to NBT.
 */
public final class GuardState {
    public boolean guarding;
    public boolean flatBlade;
    public long guardStartTick = -100L;
    /** Tick when guard becomes fully raised (immediate for shields/light weapons, +8t for flat-blade guard). */
    public long guardReadyTick = -100L;
    public long recoveryUntil = -100L;
    /** Rate-limits guard-raise (down) packets only; guard-release (up) packets are always accepted. */
    public long lastDownPacketTick = -100L;
    public boolean caughtHit;
    public long pendingBlockTick = -1L;
    public boolean debug;

    public boolean inRecovery(long now) {
        return now < recoveryUntil;
    }

    public boolean isRaised(long now) {
        return guarding && now >= guardReadyTick;
    }

    public void reset() {
        guarding = false;
        flatBlade = false;
        guardStartTick = -100L;
        guardReadyTick = -100L;
        recoveryUntil = -100L;
        lastDownPacketTick = -100L;
        caughtHit = false;
        pendingBlockTick = -1L;
    }
}
