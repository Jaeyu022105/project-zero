package com.projectzero.transport;

import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A place that needs a ticket, as {@link TicketStop} sees it: a station's platforms behind the guard's gate, or an airport's
 * bridge and plane behind the border officer's desk (DESIGN-DOCUMENT §16f).
 */
interface Checkpoint {
    /** A ticket the staff sell on the spot. */
    record Offer(String id, Component label, long price) {}

    ServerLevel level();

    /** Start of this place's lines in the language file, after {@code dialogue.projectzero.stop.}. */
    String lines();

    /** The place's name, filled into the lines. */
    String place();

    /** The guard or officer on duty, or null when nobody is. */
    @Nullable TownsfolkEntity staff();

    /** True where nobody may be without a ticket. */
    boolean inside(ServerPlayer player);

    /** True when the player holds what they need here. */
    boolean cleared(ServerPlayer player);

    /** Where someone turned back is shown to, and the way they face there. */
    BlockPos outside();

    float outsideYaw();

    /** That spot by name, for the dark screen: "Bound for ...". */
    String outsideName();

    /** Opens the gate, if there is one, for the staff to come through and the player to leave by. */
    default void openWay() {}

    /** Where the staff walk to next to get to this player: a place with furniture in the way leads them round it. */
    default Vec3 way(TownsfolkEntity staff, ServerPlayer player) {
        return player.position();
    }

    /** When it is over: the next step out of a cramped place, or null where the staff find their own way back to their post. */
    default @Nullable Vec3 homeward(TownsfolkEntity staff) {
        return null;
    }

    /** What this player can buy here, at the normal price; empty when they may not travel at all. */
    List<Offer> offers(ServerPlayer player);

    /** Hands over the ticket. The price is already paid. */
    void give(ServerPlayer player, String offerId);
}
