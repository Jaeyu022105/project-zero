package com.projectzero.gates.hidden.rules;

import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Pluggable Hidden Dungeon rule room (DESIGN-DOCUMENT.md §9).
 *
 * <p>Add a new rule room by implementing this interface and registering one instance in
 * {@link HiddenRuleRoomRegistry}. Each room builds its own interior architecture and enforces
 * a lethal puzzle rule with at most one cryptic System line on entry (no tutorial text).
 */
public interface HiddenRuleRoom {
    /** Stable lowercase id (e.g. {@code "turned_faces"}, {@code "still_water"}, {@code "low_arch"}). */
    String id();

    /** Cryptic one-line System notice key shown once when a player enters this room. */
    String crypticLineKey();

    /** Interior length along +Z in blocks. */
    int length();

    /** Builds the room's interior features (floor, alcoves, obstacles) inside the pre-shelled hall. */
    void buildInterior(ServerLevel level, BlockPos entryFloor, int halfWidth, int height, boolean kneelingCourt);

    /** Called once when the room is first entered or initialized to spawn room hazards (e.g. statues). */
    default void onInitialize(ServerLevel level, HiddenDungeonSavedData.HiddenSection section,
                              HiddenDungeonSavedData.RoomInstance room) {}

    /** Called every server tick while at least one living player is inside {@code room}. */
    void tick(ServerLevel level, HiddenDungeonSavedData.HiddenSection section,
              HiddenDungeonSavedData.RoomInstance room, List<ServerPlayer> playersInside);
}
