package com.projectzero.story;

import com.projectzero.ProjectZero;
import com.projectzero.association.building.AssociationSiteData;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.RedGateService;
import com.projectzero.gates.red.RedWorldRegistry;
import com.projectzero.guilds.AshenRogueEntity;
import com.projectzero.guilds.NpcGuildMemberEntity;
import com.projectzero.registry.ModEntities;
import com.projectzero.standing.StandingRules;
import com.projectzero.standing.StandingService;
import com.projectzero.story.npc.StoryHunterEntity;
import com.projectzero.story.objective.EnterGateObjectiveHandler;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Orchestrates Act III Part 2: "The Red Gate" (DESIGN-DOCUMENT.md §24b, §24c):
 * <ul>
 *   <li>Spawns Vesk Marrow ({@code ashen_recruiter}) in the Association lounge during {@code the_recruiter}.</li>
 *   <li>Spawns a scripted C-rank red gate ({@code story_red_gate_act3}) into The Drowned Colonnade
 *       150–250 blocks south of the player's spawn town.</li>
 *   <li>Closes the gate behind the player on entry and spawns the trapped Lantern Wardens raid
 *       (4 Wardens + Corwin Hale + conditional Tamsin Reed / Garrick Doyle) at the ruins camp.</li>
 *   <li>Handles dynamic {@code marker:act3_wardens_camp} resolution and Corwin's wounded camp lines.</li>
 *   <li>Spawns hostile Ashen Hand rogue cutthroat ambushes once {@code ashen_hand_exposed} is set.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Act3RedGateController {
    public static final String STORY_RED_GATE_ID = "story_red_gate_act3";
    public static final String WARDENS_CAMP_MARKER = "act3_wardens_camp";
    public static final String RECRUITER_STORY_ID = "ashen_recruiter";

    private Act3RedGateController() {}

    /** Ensures Vesk Marrow (Ashen Hand recruiter) is waiting in the nearest Association lounge. */
    public static void ensureVeskRecruiter(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        if (overworld == null) return;

        BlockPos spot = AssociationSiteData.get(overworld).nearest(player.blockPosition());
        if (spot == null) {
            TownSavedData.TownRecord town = TownSavedData.get(overworld).spawnTown();
            spot = town != null ? town.associationPos() : player.blockPosition().offset(4, 0, 4);
        }
        if (!overworld.isLoaded(spot)) return;

        AABB box = new AABB(spot).inflate(26.0, 12.0, 26.0);
        for (NpcGuildMemberEntity npc : overworld.getEntitiesOfClass(NpcGuildMemberEntity.class, box)) {
            if (RECRUITER_STORY_ID.equals(npc.storyId())) return;
        }

        NpcGuildMemberEntity vesk = ModEntities.NPC_GUILD_MEMBER.get().create(overworld);
        if (vesk != null) {
            vesk.moveTo(spot.getX() + 2.5, spot.getY() + 1.0, spot.getZ() + 1.5, 180.0F, 0.0F);
            vesk.configure("ashen_hand", "Vesk Marrow", 2, RECRUITER_STORY_ID);
            overworld.addFreshEntity(vesk);
        }
    }

    /** Spawns one scripted C-rank Red Gate into Drowned Colonnade 150-250 blocks south of spawn town for {@code player}. */
    public static @Nullable RedGateSavedData.RedGateRecord ensureScriptedRedGate(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return null;
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        ServerLevel redLevel = server.getLevel(RedGateService.RED_GATE);
        if (overworld == null || redLevel == null) return null;

        RedGateSavedData data = RedGateSavedData.get(redLevel);
        RedGateSavedData.RedGateRecord existing = data.findByStory(STORY_RED_GATE_ID, player.getUUID());
        if (existing != null && !existing.bossDefeated) {
            saveGateMarker(player, existing.gateAnchor, existing.slot);
            return existing;
        }

        TownSavedData.TownRecord spawnTown = TownSavedData.get(overworld).spawnTown();
        BlockPos townCenter = spawnTown != null ? spawnTown.center() : player.blockPosition();
        int southDist = 165 + Math.floorMod(player.getUUID().hashCode(), 75); // 165..239 blocks south (+Z)
        int xJitter = Math.floorMod(player.getUUID().hashCode() >> 6, 41) - 20;
        int gx = townCenter.getX() + xJitter;
        int gz = townCenter.getZ() + southDist;
        int gy = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
        BlockPos gatePos = new BlockPos(gx, Math.max(overworld.getMinBuildHeight() + 5, gy), gz);

        // Act III story red gate is B-rank so the B+ red gate rule holds everywhere (combat scales fairly inside).
        RedGateSavedData.RedGateRecord rec = RedGateService.spawnRedGate(
                overworld, gatePos, GateRank.B, GateSize.MEDIUM, true,
                RedWorldRegistry.DROWNED_COLONNADE, STORY_RED_GATE_ID, player.getUUID());
        if (rec != null) {
            saveGateMarker(player, gatePos, rec.slot);
        }
        return rec;
    }

    private static void saveGateMarker(ServerPlayer player, BlockPos gatePos, int slot) {
        CompoundTag gates = player.getPersistentData().getCompound(EnterGateObjectiveHandler.PERSISTENT_GATE_TAG);
        gates.putLong(STORY_RED_GATE_ID + "_pos", gatePos.asLong());
        gates.putInt(STORY_RED_GATE_ID + "_slot", slot);
        player.getPersistentData().put(EnterGateObjectiveHandler.PERSISTENT_GATE_TAG, gates);
    }

    /** Called by {@link RedGateService#onEnterRedGate} when entering {@code story_red_gate_act3}. */
    public static void onEnterStoryRedGate(ServerPlayer player, ServerLevel redLevel,
                                           RedGateSavedData data, RedGateSavedData.RedGateRecord rec) {
        // Exact System lines (Claude text) on entering the trap gate
        SystemNotices.system(player, NoticeType.WARNING, Component.literal("ANOMALOUS GATE"),
                Component.translatable("story.projectzero.act3.red_gate.enter_1").withStyle(ChatFormatting.RED), null);
        StoryVoiceQueue.enqueueLines(player, List.of(
                "story.projectzero.act3.red_gate.enter_2",
                "story.projectzero.act3.red_gate.void_1",
                "story.projectzero.act3.red_gate.void_2"
        ), false);

        // Spawn the trapped raid camp once at rec.wardensCampPos
        if (!rec.storyRaidSpawned) {
            rec.storyRaidSpawned = true;
            data.setDirty();
            spawnTrappedRaid(player, redLevel, rec.wardensCampPos);
        }
    }

    private static void spawnTrappedRaid(ServerPlayer player, ServerLevel redLevel, BlockPos camp) {
        PlayerStory story = PlayerStory.get(player);
        // 4 wounded Lantern Wardens hunters
        String[] wardenNames = {"Bram Halstead", "Nora Kettle", "Daven Moor", "Elinor Vance"};
        int[][] offsets = {{-3, -2}, {3, -2}, {-3, 2}, {3, 2}};
        for (int i = 0; i < wardenNames.length; i++) {
            NpcGuildMemberEntity w = ModEntities.NPC_GUILD_MEMBER.get().create(redLevel);
            if (w != null) {
                w.moveTo(camp.getX() + 0.5 + offsets[i][0], camp.getY(), camp.getZ() + 0.5 + offsets[i][1], 0F, 0F);
                w.configure("lantern_wardens", wardenNames[i], i, null);
                w.setWounded(true);
                redLevel.addFreshEntity(w);
            }
        }

        // Corwin Hale (always survives Act II)
        spawnCampStoryHunter(redLevel, StoryHunterEntity.Role.CORWIN, camp.offset(0, 0, -1), player.getUUID());
        // Tamsin Reed only if saved_tamsin is set
        if (story.hasFlag("saved_tamsin")) {
            spawnCampStoryHunter(redLevel, StoryHunterEntity.Role.TAMSIN, camp.offset(-1, 0, 1), player.getUUID());
        }
        // Garrick Doyle only if saved_garrick is set
        if (story.hasFlag("saved_garrick")) {
            spawnCampStoryHunter(redLevel, StoryHunterEntity.Role.GARRICK, camp.offset(1, 0, 1), player.getUUID());
        }
    }

    private static void spawnCampStoryHunter(ServerLevel redLevel, StoryHunterEntity.Role role, BlockPos pos, java.util.UUID owner) {
        StoryHunterEntity h = ModEntities.STORY_HUNTER.get().create(redLevel);
        if (h != null) {
            h.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0F, 0F);
            h.configure(role, StoryHunterEntity.Mode.TOWN_SURVIVOR, owner, -1);
            redLevel.addFreshEntity(h);
        }
    }

    /** Resolves dynamic story {@code marker:<id>} targets (e.g. {@code marker:act3_wardens_camp}). */
    public static @Nullable BlockPos resolveMarker(ServerPlayer player, String markerId) {
        if (!WARDENS_CAMP_MARKER.equalsIgnoreCase(markerId)) return null;
        if (!player.serverLevel().dimension().equals(RedGateService.RED_GATE)) return null;
        RedGateSavedData data = RedGateSavedData.get(player.serverLevel());
        RedGateSavedData.RedGateRecord rec = data.findContaining(player.blockPosition());
        if (rec == null) rec = data.findByStory(STORY_RED_GATE_ID, player.getUUID());
        return rec != null && rec.built ? rec.wardensCampPos : null;
    }

    /** Called when step {@code the_wardens} finishes upon reaching Corwin's camp. */
    public static void onReachedWardensCamp(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("Corwin Hale: ").withStyle(ChatFormatting.YELLOW)
                .append(Component.translatable("story.projectzero.act3.wardens.corwin_1").withStyle(ChatFormatting.WHITE)));
        player.sendSystemMessage(Component.literal("Corwin Hale: ").withStyle(ChatFormatting.YELLOW)
                .append(Component.translatable("story.projectzero.act3.wardens.corwin_2").withStyle(ChatFormatting.WHITE)));
        SystemNotices.system(player, NoticeType.QUEST, Component.literal("OBJECTIVE"),
                Component.translatable("story.projectzero.act3.wardens.sys").withStyle(ChatFormatting.AQUA), null);
    }

    /** Called when step {@code the_report} finishes: sets Ashen Hand directly to Hostile & unlocks rogue bounty. */
    public static void onAshenHandExposed(ServerPlayer player) {
        StandingService.setStanding(player, "ashen_hand", StandingRules.MIN_STANDING);
        SystemNotices.system(player, NoticeType.WARNING, Component.literal("BOUNTY UNLOCKED"),
                Component.literal("New Association bounty line unlocked: Ashen Hand cutthroats.")
                        .withStyle(ChatFormatting.GOLD), null);
    }

    /**
     * Periodically spawns small overworld ambush squads of Ashen Hand Cutthroats near players who
     * exposed the Ashen Hand (or are actively hunting the {@code ashen_hand_cutthroats} bounty).
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        var server = event.getServer();
        long tick = server.overworld().getGameTime();
        if (tick % 1200L != 300L) return; // Check once per minute

        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (!com.projectzero.continent.StartContinent.isHome(sp)) continue;
            PlayerStory story = PlayerStory.get(sp);
            if (!story.hasFlag("ashen_hand_exposed")) continue;

            // Skip if player is right inside a safe Frontier Town center or already surrounded by cutthroats.
            var town = TownSavedData.get(sp.serverLevel()).findNearest(sp.blockPosition());
            if (town != null && town.center().distSqr(sp.blockPosition()) < (town.radius() + 10.0) * (town.radius() + 10.0)) {
                continue;
            }
            int nearby = sp.serverLevel().getEntitiesOfClass(AshenRogueEntity.class, sp.getBoundingBox().inflate(48.0)).size();
            if (nearby >= 3) continue;
            if (sp.getRandom().nextFloat() > 0.35F) continue;

            for (int i = 0; i < 2; i++) {
                double ang = sp.getRandom().nextDouble() * Math.PI * 2.0;
                double dist = 20.0 + sp.getRandom().nextDouble() * 10.0;
                int sx = (int) Math.round(sp.getX() + Math.cos(ang) * dist);
                int sz = (int) Math.round(sp.getZ() + Math.sin(ang) * dist);
                int sy = sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                AshenRogueEntity rogue = ModEntities.ASHEN_ROGUE.get().create(sp.serverLevel());
                if (rogue != null) {
                    rogue.moveTo(sx + 0.5, sy, sz + 0.5, sp.getRandom().nextFloat() * 360F, 0F);
                    rogue.setTarget(sp);
                    sp.serverLevel().addFreshEntity(rogue);
                }
            }
        }
    }
}
