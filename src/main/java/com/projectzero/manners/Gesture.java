package com.projectzero.manners;

import com.projectzero.npc.anim.NpcAnimId;

/** A short everyday gesture anybody can make, townsperson or player (§47). The ordinal goes over the network. */
public enum Gesture {
    WAVE(NpcAnimId.GESTURE_WAVE, 44, true),
    NOD(NpcAnimId.GESTURE_NOD, 30, true),
    SHAKE_HEAD(NpcAnimId.GESTURE_SHAKE_HEAD, 34, true),
    SHRUG(NpcAnimId.GESTURE_SHRUG, 36, true),
    POINT(NpcAnimId.GESTURE_POINT, 46, true),
    BECKON(NpcAnimId.GESTURE_BECKON, 46, true),
    BOW(NpcAnimId.GESTURE_BOW, 44, true),
    SALUTE(NpcAnimId.GESTURE_SALUTE, 40, true),
    CLAP(NpcAnimId.GESTURE_CLAP, 56, true),
    LAUGH(NpcAnimId.GESTURE_LAUGH, 50, true),
    CHEER(NpcAnimId.GESTURE_CHEER, 46, true),
    THINK(NpcAnimId.GESTURE_THINK, 80, true),
    FACEPALM(NpcAnimId.GESTURE_FACEPALM, 50, true),
    HANDS_ON_HIPS(NpcAnimId.GESTURE_HANDS_ON_HIPS, 90, true),
    HALT(NpcAnimId.GESTURE_HALT, 50, true),
    WHISTLE(NpcAnimId.GESTURE_WHISTLE, 40, true),
    /** Holds out an open hand for a ticket or passport. */
    ASK_PAPERS(NpcAnimId.GESTURE_ASK_PAPERS, 70, false),
    /** Looks down at the paper in the hand, then up at its owner. */
    READ_PAPERS(NpcAnimId.GESTURE_READ_PAPERS, 70, false),
    TALK_OPEN_HAND(NpcAnimId.TALK_OPEN_HAND, 48, false),
    TALK_CHOP(NpcAnimId.TALK_CHOP, 44, false),
    TALK_HEART(NpcAnimId.TALK_HEART, 46, false),
    TALK_WEIGH(NpcAnimId.TALK_WEIGH, 48, false),
    TALK_COUNT(NpcAnimId.TALK_COUNT, 50, false),
    TALK_WAVE_OFF(NpcAnimId.TALK_WAVE_OFF, 40, false);

    public final NpcAnimId anim;
    /** How long it lasts if nobody says otherwise. A longer play holds the pose. */
    public final int ticks;
    /** Offered to players in the Manners window. */
    public final boolean forPlayers;

    Gesture(NpcAnimId anim, int ticks, boolean forPlayers) {
        this.anim = anim;
        this.ticks = ticks;
        this.forPlayers = forPlayers;
    }

    public String key() { return "manners.projectzero.gesture." + name().toLowerCase(java.util.Locale.ROOT); }

    public static Gesture byId(int id) {
        Gesture[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }
}
