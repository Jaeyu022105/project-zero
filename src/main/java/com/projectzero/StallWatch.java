package com.projectzero;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * When the server stands still for a second while people play, writes down once what it is busy with, so a freeze somebody
 * reports can be traced from their log. Looks on five times a second from a thread of its own; costs the game nothing.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StallWatch {
    private StallWatch() {}

    private static final long LONG = 1_000_000_000L, AGAIN = 20_000_000_000L;
    private static final int LINES = 45;
    /** When the tick under way began, 0 between ticks. */
    private static volatile long began;
    private static volatile Thread server, watcher;

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        began = 0;
        server = event.getServer().getRunningThread();
        Thread t = new Thread(StallWatch::watch, "PZ-StallWatch");
        t.setDaemon(true);
        watcher = t;
        t.start();
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        Thread t = watcher;
        watcher = null;
        if (t != null) t.interrupt();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(TickEvent.ServerTickEvent.Pre event) { began = System.nanoTime(); }

    @SubscribeEvent(priority = EventPriority.MONITOR)
    public static void onTickEnd(TickEvent.ServerTickEvent.Post event) { began = 0; }

    private static void watch() {
        long told = 0, last = System.nanoTime() - AGAIN;
        while (watcher == Thread.currentThread()) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                return;
            }
            long b = began, now = System.nanoTime();
            if (b == 0 || b == told || now - b < LONG || now - last < AGAIN) continue;
            StackTraceElement[] at = server.getStackTrace();
            if (began != b) continue;
            told = b;
            last = now;
            StringBuilder s = new StringBuilder("The server has stood still for a second, busy with:");
            for (int i = 0; i < Math.min(LINES, at.length); i++) s.append("\n    ").append(at[i]);
            ProjectZero.LOGGER.warn("{}", s);
        }
    }
}
