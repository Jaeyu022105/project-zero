package com.projectzero.combat;

/**
 * Transient server-side guard state per player. Never saved to NBT.
 */
public final class GuardState {
    public boolean guarding;
    public long guardStartTick = -100L;
    public long recoveryUntil = -100L;
    /** Rate-limits guard-raise (down) packets only; guard-release (up) packets are always accepted. */
    public long lastDownPacketTick = -100L;
    public boolean caughtHit;
    public long pendingBlockTick = -1L;
    public boolean debug;

    public boolean inRecovery(long now) {
        return now < recoveryUntil;
    }

    public void reset() {
        guarding = false;
        guardStartTick = -100L;
        recoveryUntil = -100L;
        lastDownPacketTick = -100L;
        caughtHit = false;
        pendingBlockTick = -1L;
    }
}
