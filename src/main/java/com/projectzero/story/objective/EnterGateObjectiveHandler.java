package com.projectzero.story.objective;

import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.story.Act2KneelingCourtController;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * {@code ENTER_GATE} story objective handler (DESIGN-DOCUMENT.md §24b, §24f step 3).
 *
 * <p>Spawns one personal scripted D-rank gate (60–100 blocks east of the player's Frontier Town)
 * configured with {@code scriptedKneelingCourt = true} and {@code storyOwner = player.getUUID()},
 * marks it on the map, and completes when the player enters it (also summoning their raid party
 * inside the gate entrance).
 */
public final class EnterGateObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "ENTER_GATE";
    public static final String PERSISTENT_GATE_TAG = "projectzero:story_gates";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        if (state.hasFlag("act2_gate_entered") && "act2_kneeling_gate".equalsIgnoreCase(step.target())) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        if (state.hasFlag("act3_red_gate_entered")
                && com.projectzero.story.Act3RedGateController.STORY_RED_GATE_ID.equalsIgnoreCase(step.target())) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        if (com.projectzero.story.Act3RedGateController.STORY_RED_GATE_ID.equalsIgnoreCase(step.target())) {
            com.projectzero.story.Act3RedGateController.ensureScriptedRedGate(player);
            return Result.UNCHANGED;
        }
        ensureScriptedGate(player, step.target());
        return Result.UNCHANGED;
    }

    @Override
    public Result onEnterGate(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                              DungeonSavedData.DungeonRecord rec) {
        if (rec == null) return Result.UNCHANGED;
        if ("act2_kneeling_gate".equalsIgnoreCase(step.target())) {
            boolean match = rec.scriptedKneelingCourt
                    && (rec.storyOwner == null || rec.storyOwner.equals(player.getUUID()));
            if (!match) return Result.UNCHANGED;

            state.setFlag("act2_gate_entered", true);
            MinecraftServer server = player.getServer();
            ServerLevel dungeonLevel = server != null ? server.getLevel(GateService.DUNGEON) : null;
            if (dungeonLevel != null) {
                Act2KneelingCourtController.spawnPartyInGate(player, dungeonLevel, rec.slot);
            }
            state.setProgress(step.count());
            return Result.COMPLETED;
        }

        // Generic fallback: target is a minimum GateRank name (e.g. "D").
        GateRank required = GateRank.byName(step.target());
        if (required == null || rec.rank.ordinal() >= required.ordinal()) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        return Result.UNCHANGED;
    }

    @Override
    public @Nullable BlockPos findMarker(ServerPlayer player, StoryAct act, StoryStep step) {
        if (!com.projectzero.continent.StartContinent.isHome(player)) return null;
        CompoundTag gates = player.getPersistentData().getCompound(PERSISTENT_GATE_TAG);
        String key = step.target() + "_pos";
        if (gates.contains(key)) {
            return BlockPos.of(gates.getLong(key));
        }
        return null;
    }

    /** Ensures one scripted D-rank Kneeling Court gate exists 60–100 blocks east of town for {@code player}. */
    private static void ensureScriptedGate(ServerPlayer player, String gateId) {
        if (!"act2_kneeling_gate".equalsIgnoreCase(gateId)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (overworld == null || dungeonLevel == null) return;

        CompoundTag gates = player.getPersistentData().getCompound(PERSISTENT_GATE_TAG);
        String slotKey = gateId + "_slot";
        if (gates.contains(slotKey)) {
            int existingSlot = gates.getInt(slotKey);
            DungeonSavedData.DungeonRecord existing = DungeonSavedData.get(dungeonLevel).record(existingSlot);
            if (existing != null && !existing.cleared) {
                return;
            }
        }

        BlockPos townCenter = findTownCenter(overworld, player);
        int eastOffset = 68 + Math.floorMod(player.getUUID().hashCode(), 28); // 68..95 blocks east (+X)
        int zOffset = (Math.floorMod(player.getUUID().hashCode() >> 4, 21)) - 10; // -10..+10 blocks N/S
        int gx = townCenter.getX() + eastOffset;
        int gz = townCenter.getZ() + zOffset;
        int gy = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
        BlockPos gatePos = new BlockPos(gx, Math.max(overworld.getMinBuildHeight() + 5, gy), gz);

        DungeonSavedData.DungeonRecord rec = GateService.spawnGate(overworld, gatePos, GateRank.D, GateSize.SMALL, false, false);
        if (rec != null) {
            rec.scriptedKneelingCourt = true;
            rec.storyOwner = player.getUUID();
            DungeonSavedData.get(dungeonLevel).setDirty();
            gates.putInt(slotKey, rec.slot);
            gates.putLong(gateId + "_pos", gatePos.asLong());
            player.getPersistentData().put(PERSISTENT_GATE_TAG, gates);
        }
    }

    private static BlockPos findTownCenter(ServerLevel overworld, ServerPlayer player) {
        TownSavedData data = TownSavedData.get(overworld);
        TownSavedData.ShedAssignment shed = data.shedFor(player.getUUID());
        if (shed != null) {
            TownSavedData.TownRecord town = data.byId(shed.townId());
            if (town != null) return town.center();
        }
        TownSavedData.TownRecord nearest = data.findNearest(player.blockPosition());
        if (nearest != null) return nearest.center();
        return player.blockPosition();
    }
}
