package com.projectzero.combat;

/**
 * Transient server-side guard state per player. Never saved to NBT.
 */
public final class GuardState {
    public boolean guarding;
    public long guardStartTick = -100L;
    public long recoveryUntil = -100L;
    public long lastPacketTick = -100L;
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
        lastPacketTick = -100L;
        caughtHit = false;
        pendingBlockTick = -1L;
    }
}
