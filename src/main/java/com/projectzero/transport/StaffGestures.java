package com.projectzero.transport;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.worldgen.town.TownsfolkEntity;

/** The gestures station and airport staff make while they stop someone. The poses themselves belong to the characters. */
enum StaffGestures {
    WHISTLE(NpcAnimId.TALK_OPEN_HAND, 26),
    HALT(NpcAnimId.TALK_POINT, 30),
    ASK_TICKET(NpcAnimId.TALK_OPEN_HAND, 40),
    POINT_OUT(NpcAnimId.TALK_POINT, 34),
    STAMP(NpcAnimId.WORK_RECEPTION_STAMP, 34),
    NOD(NpcAnimId.TALK_NOD, 24),
    SHAKE_HEAD(NpcAnimId.TALK_HEAD_SHAKE, 30),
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
