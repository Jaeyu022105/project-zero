package com.projectzero.transport;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.worldgen.town.TownsfolkEntity;

/** The gestures station and airport staff make while they stop someone. The poses themselves belong to the characters. */
enum StaffGestures {
    WHISTLE(NpcAnimId.GESTURE_WHISTLE, 26),
    HALT(NpcAnimId.GESTURE_HALT, 30),
    ASK_TICKET(NpcAnimId.GESTURE_ASK_PAPERS, 40),
    POINT_OUT(NpcAnimId.GESTURE_POINT, 34),
    STAMP(NpcAnimId.WORK_RECEPTION_STAMP, 34),
    NOD(NpcAnimId.GESTURE_NOD, 24),
    SHAKE_HEAD(NpcAnimId.GESTURE_SHAKE_HEAD, 30),
    ANGRY(NpcAnimId.TALK_ANGRY, 30);

    private final NpcAnimId anim;
    private final int ticks;

    StaffGestures(NpcAnimId anim, int ticks) {
        this.anim = anim;
        this.ticks = ticks;
    }

    void play(TownsfolkEntity staff) {
        if (!staff.isForcedAnim()) staff.playTimedAnim(anim, ticks);
    }
}
