package com.projectzero.story;

import com.projectzero.ui.SystemNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Queues sequential System / Weaver voice lines per player so multi-line story beats arrive one
 * notice at a time using {@link StoryRules#NOTICE_LINE_DELAY_TICKS}.
 */
public final class StoryVoiceQueue {
    private StoryVoiceQueue() {}

    private record PendingLine(Component body, boolean weaverVoice, int delayTicks) {}

    private static final class PlayerQueue {
        final ArrayDeque<PendingLine> lines = new ArrayDeque<>();
        int waitTicks = 0;
    }

    private static final Map<UUID, PlayerQueue> QUEUES = new ConcurrentHashMap<>();

    public static void enqueueLines(ServerPlayer player, List<String> langKeys, boolean weaverVoice) {
        if (langKeys == null || langKeys.isEmpty()) return;
        PlayerQueue q = QUEUES.computeIfAbsent(player.getUUID(), k -> new PlayerQueue());
        boolean wasEmpty = q.lines.isEmpty();
        for (int i = 0; i < langKeys.size(); i++) {
            int delay = (i == 0 && wasEmpty)
                    ? StoryRules.NOTICE_INITIAL_DELAY_TICKS
                    : StoryRules.NOTICE_LINE_DELAY_TICKS;
            q.lines.addLast(new PendingLine(Component.translatable(langKeys.get(i)), weaverVoice, delay));
        }
        if (wasEmpty && !q.lines.isEmpty()) {
            q.waitTicks = q.lines.peekFirst().delayTicks();
        }
    }

    public static void enqueueLine(ServerPlayer player, Component body, boolean weaverVoice, int delayTicks) {
        PlayerQueue q = QUEUES.computeIfAbsent(player.getUUID(), k -> new PlayerQueue());
        boolean wasEmpty = q.lines.isEmpty();
        q.lines.addLast(new PendingLine(body, weaverVoice, Math.max(1, delayTicks)));
        if (wasEmpty) {
            q.waitTicks = q.lines.peekFirst().delayTicks();
        }
    }

    public static void tick(MinecraftServer server) {
        if (QUEUES.isEmpty()) return;
        for (var it = QUEUES.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                it.remove();
                continue;
            }
            if (!StoryService.isEnabled(player)) {
                it.remove();
                continue;
            }
            PlayerQueue q = entry.getValue();
            if (q.lines.isEmpty()) {
                it.remove();
                continue;
            }
            if (--q.waitTicks <= 0) {
                PendingLine next = q.lines.pollFirst();
                if (next != null) {
                    SystemNotices.story(player, next.body(), next.weaverVoice());
                }
                PendingLine following = q.lines.peekFirst();
                if (following != null) {
                    q.waitTicks = following.delayTicks();
                } else {
                    it.remove();
                }
            }
        }
    }

    public static void clear(UUID playerId) {
        QUEUES.remove(playerId);
    }

    public static void clearAll() {
        QUEUES.clear();
    }
}
