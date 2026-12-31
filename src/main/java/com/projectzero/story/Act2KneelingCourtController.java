package com.projectzero.story;

import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateService;
import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.gates.hidden.HiddenDungeonService;
import com.projectzero.registry.ModEntities;
import com.projectzero.story.npc.StoryHunterEntity;
import com.projectzero.story.npc.StoryHunterEntity.Mode;
import com.projectzero.story.npc.StoryHunterEntity.Role;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.FrontierTownBuilder;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Coordinates Act II ("The Hidden Test") NPC party spawns, Kneeling Court scripted beats,
 * saved-hunter lounge cameos, and the shed-door Thornkeep rumor messenger (§24b, §24f step 3).
 */
public final class Act2KneelingCourtController implements HiddenDungeonService.StoryCallbacks {
    public static final Act2KneelingCourtController INSTANCE = new Act2KneelingCourtController();

    private Act2KneelingCourtController() {}

    public static void init() {
        HiddenDungeonService.setStoryCallbacks(INSTANCE);
    }

    /** Spawns Corwin's 4-hunter party inside the nearest Association lounge for Act II step 2. */
    public static void spawnPartyInLounge(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos anchor = findLoungeAnchor(level, player.blockPosition());
        discardOwnedByMode(level, player.getUUID(), Mode.LOUNGE);

        Role[] roles = Role.values();
        int[][] offsets = {{0, 0}, {-2, 1}, {2, 1}, {0, 2}};
        for (int i = 0; i < roles.length; i++) {
            StoryHunterEntity npc = ModEntities.STORY_HUNTER.get().create(level);
            if (npc == null) continue;
            BlockPos p = anchor.offset(offsets[i][0], 0, offsets[i][1]);
            npc.configure(roles[i], Mode.LOUNGE, player.getUUID(), -1);
            npc.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 180.0F, 0.0F);
            level.addFreshEntity(npc);
        }
    }

    /** Spawns the 4-hunter party inside the scripted D-rank gate entrance when the player enters. */
    public static void spawnPartyInGate(ServerPlayer player, ServerLevel dungeonLevel, int slot) {
        // Clear any lounge copies in the overworld.
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        if (overworld != null) {
            discardOwnedByMode(overworld, player.getUUID(), Mode.LOUNGE);
        }

        // Avoid double-spawning inside the same dungeon slot.
        Vec3 spawn = GateDungeonArena.entranceSpawn(slot);
        AABB check = new AABB(spawn.x - 16, spawn.y - 8, spawn.z - 16, spawn.x + 16, spawn.y + 8, spawn.z + 16);
        List<StoryHunterEntity> existing = dungeonLevel.getEntitiesOfClass(StoryHunterEntity.class, check,
                h -> player.getUUID().equals(h.ownerUuid()) && h.dungeonSlot() == slot);
        if (!existing.isEmpty()) return;

        Role[] roles = Role.values();
        double[][] offsets = {{1.5, 1.0}, {-1.5, 1.0}, {1.5, 2.5}, {-1.5, 2.5}};
        for (int i = 0; i < roles.length; i++) {
            StoryHunterEntity npc = ModEntities.STORY_HUNTER.get().create(dungeonLevel);
            if (npc == null) continue;
            npc.configure(roles[i], Mode.GATE_PARTY, player.getUUID(), slot);
            npc.moveTo(spawn.x + offsets[i][0], spawn.y, spawn.z + offsets[i][1], 0.0F, 0.0F);
            dungeonLevel.addFreshEntity(npc);
        }
    }

    /**
     * Spawns Corwin (or Wren if Corwin left at the trial window while the player stayed to be judged)
     * outside Ysolde's cottage / the player's shed door for the Thornkeep rumor beat.
     */
    public static void spawnAftermathMessenger(ServerPlayer player) {
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        if (overworld == null) return;
        discardOwnedByMode(overworld, player.getUUID(), Mode.SHED_MESSENGER);

        BlockPos spot = findShedDoorAnchor(overworld, player);
        Role messenger = StoryService.hasFlag(player, "court_judged") ? Role.WREN : Role.CORWIN;
        StoryHunterEntity npc = ModEntities.STORY_HUNTER.get().create(overworld);
        if (npc == null) return;
        npc.configure(messenger, Mode.SHED_MESSENGER, player.getUUID(), -1);
        npc.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.0F, 0.0F);
        overworld.addFreshEntity(npc);
    }

    /** Spawns surviving party members (including saved Garrick/Tamsin) back in the Association lounge. */
    public static void spawnTownSurvivors(ServerPlayer player) {
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        if (overworld == null) return;
        discardOwnedByMode(overworld, player.getUUID(), Mode.TOWN_SURVIVOR);

        BlockPos anchor = findLoungeAnchor(overworld, player.blockPosition());
        List<Role> survivors = new java.util.ArrayList<>();
        survivors.add(Role.CORWIN);
        survivors.add(Role.WREN);
        if (StoryService.hasFlag(player, "saved_tamsin")) survivors.add(Role.TAMSIN);
        if (StoryService.hasFlag(player, "saved_garrick")) survivors.add(Role.GARRICK);

        int[][] offsets = {{0, 0}, {2, 0}, {-2, 1}, {1, 2}};
        for (int i = 0; i < survivors.size(); i++) {
            StoryHunterEntity npc = ModEntities.STORY_HUNTER.get().create(overworld);
            if (npc == null) continue;
            BlockPos p = anchor.offset(offsets[i][0], 0, offsets[i][1]);
            npc.configure(survivors.get(i), Mode.TOWN_SURVIVOR, player.getUUID(), -1);
            npc.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 180.0F, 0.0F);
            overworld.addFreshEntity(npc);
        }
    }

    // ---------------------------------------------------------------- HiddenDungeonService.StoryCallbacks

    @Override
    public void onDoorWoken(ServerLevel dungeonLevel, HiddenDungeonSavedData.HiddenSection section) {
        if (!section.kneelingCourt) return;
        for (ServerPlayer sp : dungeonLevel.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            if (Math.abs(sp.getX() - section.doorCenter.getX()) > 45.0) continue;
            if (!StoryService.isEnabled(sp)) continue;

            // Exact Claude lines from Act II step 4 (the_door):
            sp.sendSystemMessage(Component.literal("Corwin Hale: ").withStyle(ChatFormatting.GOLD)
                    .append(Component.translatable("story.projectzero.act2.door.corwin").withStyle(ChatFormatting.WHITE)));
            sp.sendSystemMessage(Component.literal("Wren Talley: ").withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("story.projectzero.act2.door.wren").withStyle(ChatFormatting.WHITE)));

            SystemNotices.system(sp, NoticeType.STORY,
                    Component.translatable("story.projectzero.header"),
                    Component.translatable("story.projectzero.act2.door.sys1"),
                    Component.translatable("story.projectzero.act2.door.sys1").withStyle(ChatFormatting.AQUA));
            SystemNotices.system(sp, NoticeType.STORY,
                    Component.translatable("story.projectzero.header"),
                    Component.translatable("story.projectzero.act2.door.sys2"),
                    Component.translatable("story.projectzero.act2.door.sys2").withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public void onPlayerEnteredHidden(ServerPlayer player, HiddenDungeonSavedData.HiddenSection section) {
        // Pull living party members forward into the passage so nobody gets sealed outside the Great Door.
        if (section.kneelingCourt && player.serverLevel().dimension().equals(GateService.DUNGEON)) {
            ServerLevel level = player.serverLevel();
            AABB bossAndDoor = new AABB(
                    section.doorCenter.getX() - 40, section.doorCenter.getY() - 10, section.doorCenter.getZ() - 55,
                    section.doorCenter.getX() + 40, section.doorCenter.getY() + 20, section.doorCenter.getZ() + 12);
            List<StoryHunterEntity> party = level.getEntitiesOfClass(StoryHunterEntity.class, bossAndDoor,
                    h -> h.isAlive() && player.getUUID().equals(h.ownerUuid()) && h.dungeonSlot() == section.slot);
            for (StoryHunterEntity npc : party) {
                if (!section.isInsideHiddenSection(npc.blockPosition())) {
                    npc.teleportTo(section.passageEntry.getX() + (npc.role().ordinal() - 1.5) * 0.7,
                            section.passageEntry.getY(), section.passageEntry.getZ() + 1.5);
                }
            }
        }
        StoryService.onEnterHidden(player, section);
    }

    @Override
    public void onPlayerTrialChoice(ServerPlayer player, HiddenDungeonSavedData.HiddenSection section, boolean beJudged) {
        if (!section.kneelingCourt || !player.serverLevel().dimension().equals(GateService.DUNGEON)) return;
        ServerLevel level = player.serverLevel();
        List<StoryHunterEntity> party = level.getEntitiesOfClass(StoryHunterEntity.class, section.trialBounds().inflate(18.0),
                h -> h.isAlive() && player.getUUID().equals(h.ownerUuid()) && h.dungeonSlot() == section.slot);
        for (StoryHunterEntity npc : party) {
            if (npc.role() == Role.WREN && beJudged) {
                npc.setMode(Mode.TRIAL_ALLY);
                // TODO(claude-text): polish Wren's quiet line when staying to fight beside the player.
                player.sendSystemMessage(Component.literal("Wren Talley: ").withStyle(ChatFormatting.AQUA)
                        .append(Component.translatable("story.projectzero.act2.wren.stays").withStyle(ChatFormatting.WHITE)));
            } else {
                if (npc.role() == Role.CORWIN) {
                    // TODO(claude-text): polish Corwin's line when choosing "Leave with your life".
                    player.sendSystemMessage(Component.literal("Corwin Hale: ").withStyle(ChatFormatting.GOLD)
                            .append(Component.translatable("story.projectzero.act2.corwin.leaves").withStyle(ChatFormatting.WHITE)));
                }
                npc.setMode(Mode.LEAVING_COURT);
            }
        }
    }

    @Override
    public void onPlayerTrialOutcome(ServerPlayer player, HiddenDungeonSavedData.HiddenSection section, String outcome) {
        StoryService.onHiddenTrialResult(player, section, outcome);
        if (section.kneelingCourt) {
            spawnTownSurvivors(player);
        }
    }

    // ---------------------------------------------------------------- Helpers

    private static BlockPos findLoungeAnchor(ServerLevel level, BlockPos fallback) {
        // 1. Prefer standing right beside an existing Association Receptionist / Lounge Hunter if loaded.
        List<AssociationStaffEntity> staff = level.getEntitiesOfClass(AssociationStaffEntity.class,
                new AABB(fallback).inflate(96.0));
        for (AssociationStaffEntity s : staff) {
            if (s.role() == com.projectzero.association.npc.StaffRole.LOUNGE_HUNTER) {
                return s.blockPosition();
            }
        }
        if (!staff.isEmpty()) {
            return staff.get(0).blockPosition().offset(3, 0, 2);
        }
        // 2. Fall back to the nearest Frontier Town's Association lot.
        TownSavedData data = TownSavedData.get(level);
        TownSavedData.TownRecord town = data.findNearest(fallback);
        if (town != null) {
            return town.associationPos().offset(2, 1, 2);
        }
        return fallback.offset(3, 0, 3);
    }

    private static BlockPos findShedDoorAnchor(ServerLevel overworld, ServerPlayer player) {
        TownSavedData data = TownSavedData.get(overworld);
        TownSavedData.ShedAssignment shed = data.shedFor(player.getUUID());
        if (shed != null) {
            return shed.shedPos().offset(4, 0, 0);
        }
        TownSavedData.TownRecord town = data.spawnTown();
        if (town != null) {
            BlockPos porch = town.v2() ? town.mentorCottagePos() : FrontierTownBuilder.mentorPorchPos(town.center());
            return porch.offset(2, 0, -2);
        }
        return player.blockPosition().offset(3, 0, 0);
    }

    private static void discardOwnedByMode(ServerLevel level, UUID ownerUuid, Mode targetMode) {
        for (var entity : level.getAllEntities()) {
            if (entity instanceof StoryHunterEntity hunter
                    && hunter.mode() == targetMode
                    && ownerUuid.equals(hunter.ownerUuid())) {
                hunter.discard();
            }
        }
    }
}
