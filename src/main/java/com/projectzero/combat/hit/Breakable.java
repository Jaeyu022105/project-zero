package com.projectzero.combat.hit;

import net.minecraft.server.level.ServerPlayer;

/** Something that is not alive but that a weapon swing breaks, such as a shard stuck in the floor (DESIGN-DOCUMENT §38). */
public interface Breakable {
    /** True while a swing can break it. */
    boolean isBreakable();

    void breakBy(ServerPlayer player);
}
