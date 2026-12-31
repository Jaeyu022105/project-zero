package com.projectzero.transport;

import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Holds a guard's or officer's legs and eyes while {@link TicketStop} directs them, so no other goal walks them off. */
public final class DutyGoal extends Goal {
    private final TownsfolkEntity npc;

    public DutyGoal(TownsfolkEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean onDuty(TownsfolkEntity npc) {
        return !npc.level().isClientSide() && TicketStop.onDuty(npc);
    }

    @Override
    public boolean canUse() {
        return onDuty(npc);
    }
}
