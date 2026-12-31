package com.projectzero.story.objective;

import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryRules;
import com.projectzero.story.StoryStep;
import com.projectzero.worldgen.town.TownRules;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Locale;

/**
 * {@code CLEAR_GATE} objective handler: counts cleared gates whose rank is at least
 * {@link StoryStep#target()} (E, D, C, B, A, S).
 *
 * <p>Supports retroactive completion if {@code first_gate_cleared} is already set for single-clear
 * E-rank story steps, and spawns one quiet E-rank gate 40–80 blocks from the nearest Frontier Town
 * (even with {@code projectzero:gateSpawning} off) when no qualifying gate is nearby.
 */
public final class ClearGateObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "CLEAR_GATE";
    private static final String FLAG_GATE_SPAWNED = "act1_gate_spawned";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        GateRank min = parseMinRank(step.target());
        // Retroactive completion when the player already cleared a gate before this step arrived.
        if (min == GateRank.E && step.count() <= 1 && state.hasFlag("first_gate_cleared")) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        // Guarantee Act I can always finish: if no qualifying E-rank gate is nearby, spawn one quiet E gate once.
        if (min == GateRank.E && !state.hasFlag(FLAG_GATE_SPAWNED)) {
            ensureQuietGateNearTown(player, state, min);
        }
        return Result.UNCHANGED;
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
                        && r.originDim.equals(player.serverLevel().dimension().location()))
                .min(Comparator.comparingDouble(r -> r.gateAnchor.distToCenterSqr(player.position())))
                .map(r -> r.gateAnchor.immutable())
                .orElse(null);
    }

    private static void ensureQuietGateNearTown(ServerPlayer player, PlayerStory state, GateRank minRank) {
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        ServerLevel dungeon = player.server.getLevel(GateService.DUNGEON);
        if (overworld == null || dungeon == null) return;

        TownSavedData.TownRecord town = TownSavedData.get(overworld).findNearest(player.blockPosition());
        BlockPos anchor = town != null ? town.center() : player.blockPosition();
        double maxExistSq = StoryRules.FIRST_GATE_EXISTING_SEARCH_DIST * StoryRules.FIRST_GATE_EXISTING_SEARCH_DIST;

        boolean hasNearby = DungeonSavedData.get(dungeon).records().stream()
                .anyMatch(r -> !r.cleared
                        && r.rank.ordinal() >= minRank.ordinal()
                        && r.originDim.equals(overworld.dimension().location())
                        && r.gateAnchor.distSqr(anchor) <= maxExistSq);
        if (hasNearby) return;

        RandomSource r = overworld.getRandom();
        BlockPos chosen = null;
        int minDist = StoryRules.FIRST_GATE_SPAWN_MIN_DIST;
        int maxDist = StoryRules.FIRST_GATE_SPAWN_MAX_DIST;
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = r.nextDouble() * Math.PI * 2.0;
            double dist = minDist + r.nextDouble() * (maxDist - minDist);
            int gx = anchor.getX() + (int) Math.round(Math.cos(angle) * dist);
            int gz = anchor.getZ() + (int) Math.round(Math.sin(angle) * dist);
            // Keep outside the town footprint itself.
            if (town != null && Math.hypot(gx - town.center().getX(), gz - town.center().getZ()) < TownRules.TOWN_RADIUS + 8) {
                continue;
            }
            int gy = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
            if (gy <= overworld.getSeaLevel()) continue;
            BlockPos candidate = new BlockPos(gx, gy, gz);
            if (!overworld.getFluidState(candidate.below()).isEmpty()) continue;
            chosen = candidate;
            break;
        }
        if (chosen == null) {
            int gx = anchor.getX() + 52;
            int gz = anchor.getZ();
            int gy = Math.max(overworld.getSeaLevel() + 1,
                    overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz));
            chosen = new BlockPos(gx, gy, gz);
        }

        if (GateService.spawnGate(overworld, chosen, GateRank.E, GateSize.SMALL, r.nextBoolean()) != null) {
            state.setFlag(FLAG_GATE_SPAWNED, true);
            PlayerStory.saveTo(player, state);
        }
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
