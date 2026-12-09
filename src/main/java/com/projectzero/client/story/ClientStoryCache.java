package com.projectzero.client.story;

import com.projectzero.network.SyncStoryPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server-safe client cache for the synced main story state (zero {@code net.minecraft.client} imports).
 */
public final class ClientStoryCache {
    private ClientStoryCache() {}

    private static volatile SyncStoryPacket current = empty();

    private static SyncStoryPacket empty() {
        return new SyncStoryPacket(
                true, "", "", 0, false, "", "",
                Component.empty(), null, 0, 0, false,
                List.of(), List.of(), List.of()
        );
    }

    public static void update(SyncStoryPacket packet) {
        current = packet == null ? empty() : packet;
    }

    public static void clear() {
        current = empty();
    }

    public static SyncStoryPacket get() {
        return current;
    }

    public static boolean isEnabled() {
        return current.enabled();
    }

    public static boolean hasActiveObjective() {
        return current.enabled() && !current.actId().isEmpty() && !current.stepId().isEmpty();
    }

    public static @Nullable Component objectiveLine() {
        if (!hasActiveObjective()) return null;
        Component line = current.objectiveLine();
        return (line == null || line.getString().isEmpty()) ? null : line;
    }

    public static @Nullable BlockPos marker() {
        return hasActiveObjective() ? current.marker() : null;
    }
}
