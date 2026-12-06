package com.projectzero.magic;

import com.projectzero.skills.Skill;

/** Transient per-player cast state (MAGIC-COMBAT-PLAN §3b). Never saved. */
public final class CastState {
    public enum Phase { IDLE, OPENING, CHARGING, CHANNEL, END, RETURN }

    public Phase phase = Phase.IDLE;
    public long phaseStart;
    public long pressTick;
    /** 0 = Strike, 1..4 = slot keys. */
    public int source = -1;
    public Skill skill;
    public SpellSpec spec;
    /** Left-click with the default loaded spell: a tap fires Mana Bolt, a hold becomes Piercing Ray. */
    public boolean strikePending;
    public boolean released;
    public int tier;
    public int windup;
    public int selectedSlot;
    /** Mana Bolt chain step for the next bolt, and when the last bolt fired. */
    public int boltChain;
    public long lastBoltTick = -100L;
    /** A press that arrived during the End pose; starts when Return begins. */
    public int queuedSource = -1;
    public Skill queuedSkill;
    public boolean queuedReleased;
    /** The strike was queued with the default loaded spell (tap bolt / hold ray). */
    public boolean queuedStrikePending;
    /** No casting (or warding) until this tick: Backlash stumble, Ward Break stagger. */
    public long lockUntil = -100L;
    /** Our own i-frames (Blink). */
    public long iframesUntil = -100L;
    /** Mana Skin pool and the last tick this player was hurt (for its recharge). */
    public double manaSkin = -1;
    public long lastHurtTick = -1000L;
    /** CHANNEL: the context built when the channel opened, and how long it has run. */
    public CastContext channelCtx;
    public int channelTicks;
    /** True once the Circle I spells were granted on first holding a catalyst (checked once per login). */
    public boolean catalystChecked;

    public boolean busy() {
        return phase == Phase.OPENING || phase == Phase.CHARGING || phase == Phase.CHANNEL;
    }

    public void clearCast() {
        phase = Phase.IDLE;
        source = -1;
        skill = null;
        spec = null;
        strikePending = false;
        released = false;
        tier = 0;
        queuedSource = -1;
        queuedSkill = null;
        channelCtx = null;
        channelTicks = 0;
    }
}
