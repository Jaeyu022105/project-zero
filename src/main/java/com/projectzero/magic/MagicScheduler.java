package com.projectzero.magic;

import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs spell steps later on the server thread (Glacial Spire's travelling spikes, delayed
 * eruptions). Tasks are dropped on server stop. Counted in server ticks.
 */
public final class MagicScheduler {
    private MagicScheduler() {}

    private record Task(long at, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now;

    public static void later(int ticks, Runnable run) {
        TASKS.add(new Task(now + Math.max(1, ticks), run));
    }

    public static void tick(MinecraftServer server) {
        now++;
        if (TASKS.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(t -> {
            if (t.at() <= now) {
                due.add(t);
                return true;
            }
            return false;
        });
        for (Task t : due) {
            try {
                t.run().run();
            } catch (RuntimeException e) {
                com.projectzero.ProjectZero.LOGGER.warn("Magic task failed", e);
            }
        }
    }

    public static void clear() {
        TASKS.clear();
    }
}
