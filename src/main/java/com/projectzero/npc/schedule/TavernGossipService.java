package com.projectzero.npc.schedule;

import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateService;
import com.projectzero.guilds.GuildData;
import com.projectzero.guilds.GuildSavedData;
import com.projectzero.story.StoryService;
import com.projectzero.titles.Title;
import com.projectzero.titles.TitleService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generates tavern & town gossip lines grounded in real world state (DESIGN-DOCUMENT.md §22i):
 * nearby open gates, Thornkeep tower progress, founded guilds, and the player's latest title,
 * with atmospheric fallback rumors when nothing notable is active.
 */
public final class TavernGossipService {
    private TavernGossipService() {}

    private static final int FALLBACK_COUNT = 4;
    private static final Map<UUID, Integer> LAST_INDEX = new ConcurrentHashMap<>();

    public static void clearServerCaches() {
        LAST_INDEX.clear();
    }

    public static Component pickGossip(ServerPlayer player, BlockPos npcPos) {
        List<Component> pool = buildWorldRumorPool(player, npcPos);
        int next = LAST_INDEX.merge(player.getUUID(), 1, Integer::sum);
        return pool.get(Math.floorMod(next, pool.size()));
    }

    private static List<Component> buildWorldRumorPool(ServerPlayer player, BlockPos npcPos) {
        List<Component> lines = new ArrayList<>();
        ServerLevel level = player.serverLevel();
        MinecraftServer server = level.getServer();

        // 1. Nearby open Gate in DungeonSavedData
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (dungeonLevel != null) {
            DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
            double bestSq = ScheduleRules.NEARBY_GATE_RUMOR_RADIUS * ScheduleRules.NEARBY_GATE_RUMOR_RADIUS;
            DungeonSavedData.DungeonRecord nearest = null;
            for (DungeonSavedData.DungeonRecord rec : data.records()) {
                if (rec.cleared || rec.hidden || rec.proving) continue;
                if (!rec.originDim.equals(level.dimension().location())) continue;
                double sq = rec.gateAnchor.distSqr(npcPos);
                if (sq < bestSq) {
                    bestSq = sq;
                    nearest = rec;
                }
            }
            if (nearest != null) {
                String dir = cardinalDirection(npcPos, nearest.gateAnchor);
                lines.add(Component.translatable("dialogue.projectzero.tavern.gossip.gate_nearby",
                        nearest.rank.name(), dir));
            }
        }

        // 2. Thornkeep tower floors cleared by the player
        int highestThornkeep = 0;
        for (int f = 5; f >= 1; f--) {
            if (StoryService.hasFlag(player, "thornkeep_floor_" + f)) {
                highestThornkeep = f;
                break;
            }
        }
        if (highestThornkeep >= 5) {
            lines.add(Component.translatable("dialogue.projectzero.tavern.gossip.thornkeep_cleared"));
        } else if (highestThornkeep >= 1) {
            lines.add(Component.translatable("dialogue.projectzero.tavern.gossip.thornkeep_floor", highestThornkeep));
        }

        // 3. Guild founded on this server (prefer player's own guild, else latest registered)
        GuildSavedData guilds = GuildSavedData.get(server);
        GuildData playerGuild = guilds.byPlayer(player.getUUID());
        if (playerGuild != null) {
            lines.add(Component.translatable("dialogue.projectzero.tavern.gossip.guild_founded",
                    playerGuild.tag(), playerGuild.name()));
        } else {
            Collection<GuildData> all = guilds.allGuilds();
            if (!all.isEmpty()) {
                GuildData first = all.iterator().next();
                lines.add(Component.translatable("dialogue.projectzero.tavern.gossip.guild_founded",
                        first.tag(), first.name()));
            }
        }

        // 4. Player's latest / equipped title
        Title equipped = TitleService.equippedTitle(player);
        if (equipped != null) {
            lines.add(Component.translatable("dialogue.projectzero.tavern.gossip.player_title",
                    equipped.displayName().getString()));
        }

        // 5. Fallback frontier tavern chatter (TODO(claude-text))
        for (int i = 0; i < FALLBACK_COUNT; i++) {
            lines.add(Component.translatable("dialogue.projectzero.tavern.gossip.fallback_" + i));
        }
        return lines;
    }

    private static String cardinalDirection(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx > 0 ? "east" : "west";
        }
        return dz > 0 ? "south" : "north";
    }
}
