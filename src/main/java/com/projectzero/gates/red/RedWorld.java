package com.projectzero.gates.red;

import com.projectzero.gates.GateRank;
import com.projectzero.story.Act3RedGateController;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One kind of red gate world (DESIGN-DOCUMENT.md §9): how it is laid out, streamed in, filled and what rules it.
 * {@link RedGateService} owns everything the worlds share (the seal, the inside clock, hazards, breaks, exits) and asks
 * the world for the rest. The numbers and names sit in {@code data/projectzero/red_worlds/<id>.json}; the code behind a
 * world is found in {@link RedWorlds} by the same id.
 *
 * <p>New worlds extend {@link com.projectzero.gates.red.world.ChunkedRedWorld}, which does the streaming, the floor,
 * the barriers, the biome, the monsters and the boss, and leaves only the building of one chunk.
 */
public interface RedWorld {
    String id();

    /** Fills the landmark positions of the record and builds the few chunks round the arrival point. */
    void start(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def);

    /** Every tick while hunters are inside: stream chunks, wake monsters, bring the boss. */
    void tick(ServerLevel level, RedGateSavedData data, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def, List<ServerPlayer> players);

    /** Builds up to {@code max} missing chunks round a point, nearest first; returns how many were built. */
    int ensureAround(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def, BlockPos focus, int chunkRadius, int max);

    /** Names of the places {@code /pz redgate tp <world> <place>} can go to. */
    List<String> districts();

    @Nullable BlockPos districtPos(RedGateSavedData.RedGateRecord rec, String district);

    /** What pours out when this gate breaks, the captain's kind first. */
    List<EntityType<? extends Mob>> surgeMobs();

    /** Hunters have come near the boss for the first time. */
    default void onNearBoss(RedGateSavedData.RedGateRecord rec, List<ServerPlayer> near) {}

    /** First steps into this world, after the title. */
    default void onEnter(ServerPlayer player, ServerLevel level, RedGateSavedData.RedGateRecord rec) {}

    /** The line that says the boss is gone. */
    default Component bossFallen() { return Component.translatable("red_world.projectzero." + id() + ".cleared"); }

    /** Shown to somebody who has got past the edge. */
    default Component edgeLine() { return Component.translatable("red_world.projectzero." + id() + ".edge"); }

    /** 0 to 1 for a hazard that fills up over time (drawn on the clock and on the screen); 0 for the others. */
    default float hazardLevel(RedGateSavedData.RedGateRecord rec, ServerPlayer player) { return 0F; }

    /** The rank its monsters fight at. Act III's story gate shows B but fights at C, so it stays fair for its level. */
    static GateRank combatRankFor(RedGateSavedData.RedGateRecord rec) {
        return Act3RedGateController.STORY_RED_GATE_ID.equals(rec.storyId) ? GateRank.C : rec.rank;
    }
}
