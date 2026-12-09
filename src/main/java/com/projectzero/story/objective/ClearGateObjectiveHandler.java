package com.projectzero.story.objective;

import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Locale;

/**
 * {@code CLEAR_GATE} objective handler: counts cleared gates whose rank is at least
 * {@link StoryStep#target()} (E, D, C, B, A, S).
 */
public final class ClearGateObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "CLEAR_GATE";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onGateClear(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, GateRank rank) {
        GateRank min = parseMinRank(step.target());
        if (rank.ordinal() < min.ordinal()) return Result.UNCHANGED;
        state.advanceProgress(1);
        return state.progress() >= step.count() ? Result.COMPLETED : Result.PROGRESSED;
    }

    @Override
    public @Nullable BlockPos findMarker(ServerPlayer player, StoryAct act, StoryStep step) {
        ServerLevel dungeon = player.server.getLevel(GateService.DUNGEON);
        if (dungeon == null) return null;
        GateRank min = parseMinRank(step.target());
        return DungeonSavedData.get(dungeon).records().stream()
                .filter(r -> r.built && !r.cleared
                        && r.rank.ordinal() >= min.ordinal()
                        && r.originDim.equals(player.serverLevel().dimension().location())
                        && player.serverLevel().isLoaded(r.gateAnchor))
                .min(Comparator.comparingDouble(r -> r.gateAnchor.distToCenterSqr(player.position())))
                .map(r -> r.gateAnchor.immutable())
                .orElse(null);
    }

    private static GateRank parseMinRank(String raw) {
        if (raw == null || raw.isEmpty()) return GateRank.E;
        try {
            return GateRank.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return GateRank.E;
        }
    }
}
