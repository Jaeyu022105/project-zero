package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL33C;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Measures where a frame's time goes, on the processor and on the graphics card, part by part. Only runs while a test
 * script asks for it ({@code <delay> !perf <name>}, then {@code <delay> !perf}); the result goes to the log. Costs nothing
 * in normal play. {@code !set <setting> <true|false>} switches one of our client settings for such a comparison.
 *
 * <p>"game" parts are what the game itself draws up to a stage, "mod" parts what we (and other mods) add there.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FrameTimer {
    private FrameTimer() {}

    private record Mark(String part, int query, long cpu) {}

    private static final class Sum { double cpu, gpu; }

    private static volatile String name;
    private static List<Mark> now;
    private static final ArrayDeque<List<Mark>> WAITING = new ArrayDeque<>();
    private static final ArrayDeque<Integer> FREE = new ArrayDeque<>();
    private static final Map<String, Sum> SUMS = new LinkedHashMap<>();
    private static final List<Double> FRAMES = new ArrayList<>();
    private static final List<Double> SERVER = new ArrayList<>();
    private static long lastFrame, tickBegan, tickNanos, gcBefore, gcCount;
    private static int read, ticks;

    /** Starts measuring under a name; null or blank stops it and writes the result down. */
    public static void run(String as) {
        Minecraft.getInstance().execute(() -> {
            if (name != null) report();
            name = as == null || as.isBlank() ? null : as.strip();
            SUMS.clear();
            FRAMES.clear();
            SERVER.clear();
            lastFrame = 0;
            tickNanos = 0;
            read = ticks = 0;
            now = null;
            gcBefore = gc(true);
            gcCount = gc(false);
        });
    }

    /** Switches a client setting by its name in the file, such as {@code movingSea}, for this run of the game only. */
    public static void set(String setting, String value) {
        Minecraft.getInstance().execute(() -> {
            if (setting.equals("renderDistance")) {
                Minecraft.getInstance().options.renderDistance().set(Integer.parseInt(value));
                return;
            }
            for (var f : ClientConfig.class.getFields()) {
                try {
                    if (f.get(null) instanceof ForgeConfigSpec.BooleanValue v && v.getPath().getLast().equals(setting)) {
                        v.set(Boolean.parseBoolean(value));
                        ProjectZero.LOGGER.info("[Perf] {} is {}", setting, value);
                        return;
                    }
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
            ProjectZero.LOGGER.warn("[Perf] no setting {}", setting);
        });
    }

    private static long gc(boolean millis) {
        long sum = 0;
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (b.getName().endsWith("Cycles")) continue;   // ZGC works beside the game; only its "Pauses" stop it
            sum += millis ? b.getCollectionTime() : b.getCollectionCount();
        }
        return sum;
    }

    /** Ends a part of the frame here. */
    public static void mark(String part) {
        if (now == null) return;
        Integer q = FREE.poll();
        int query = q == null ? GL33C.glGenQueries() : q;
        GL33C.glQueryCounter(query, GL33C.GL_TIMESTAMP);
        now.add(new Mark(part, query, System.nanoTime()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrame(TickEvent.RenderTickEvent.Pre event) {
        if (name == null) return;
        long t = System.nanoTime();
        if (lastFrame != 0) FRAMES.add((t - lastFrame) / 1e6);
        lastFrame = t;
        now = new ArrayList<>();
        mark("");
    }

    @SubscribeEvent(priority = EventPriority.MONITOR)
    public static void onFrameEnd(TickEvent.RenderTickEvent.Post event) {
        if (now == null) return;
        mark("screen: hand, HUD, menus");
        WAITING.add(now);
        now = null;
        while (WAITING.size() > 6) {
            List<Mark> marks = WAITING.poll();
            long before = 0, cpu = 0;
            for (Mark m : marks) {
                long gpu = GL33C.glGetQueryObjectui64(m.query, GL33C.GL_QUERY_RESULT);
                if (!m.part.isEmpty()) {
                    Sum s = SUMS.computeIfAbsent(m.part, k -> new Sum());
                    s.cpu += (m.cpu - cpu) / 1e6;
                    s.gpu += (gpu - before) / 1e6;
                }
                before = gpu;
                cpu = m.cpu;
                FREE.add(m.query);
            }
            read++;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onStage(RenderLevelStageEvent event) {
        if (now != null) mark("game: " + stage(event));
    }

    @SubscribeEvent(priority = EventPriority.MONITOR, receiveCanceled = true)
    public static void onStageEnd(RenderLevelStageEvent event) {
        if (now != null) mark("mod: " + stage(event));
    }

    private static String stage(RenderLevelStageEvent event) {
        String s = event.getStage().toString();
        return s.substring(s.indexOf(':') + 1);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(TickEvent.ClientTickEvent.Pre event) { tickBegan = System.nanoTime(); }

    @SubscribeEvent(priority = EventPriority.MONITOR)
    public static void onTickEnd(TickEvent.ClientTickEvent.Post event) {
        if (name == null) return;
        tickNanos += System.nanoTime() - tickBegan;
        ticks++;
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) SERVER.add(server.getTickTimesNanos()[server.getTickCount() % 100] / 1e6);
    }

    private static void report() {
        if (FRAMES.isEmpty() || read == 0) return;
        Minecraft mc = Minecraft.getInstance();
        double[] f = FRAMES.stream().mapToDouble(d -> d).sorted().toArray();
        double mean = Arrays.stream(f).average().orElse(0);
        int worst = Math.max(1, f.length / 100);
        double low = Arrays.stream(f, f.length - worst, f.length).average().orElse(0);
        double[] s = SERVER.stream().mapToDouble(d -> d).sorted().toArray();
        double cpu = 0, gpu = 0;
        for (Sum p : SUMS.values()) {
            cpu += p.cpu / read;
            gpu += p.gpu / read;
        }
        int mobs = 0;
        if (mc.level != null) for (Entity ignored : mc.level.entitiesForRendering()) mobs++;
        Runtime rt = Runtime.getRuntime();
        StringBuilder b = new StringBuilder(String.format(Locale.ROOT,
                "[Perf] %s: %.1f fps, frame %.2f ms (median %.2f, worst 1%% %.1f, longest %.1f), processor %.2f ms, graphics card %.2f ms; client tick %.2f ms; server tick median %.1f ms, worst %.1f ms; garbage collection %d times, %d ms, heap %d of %d MB; %d frames, %dx%d, %d entities, %d of them behind walls",
                name, 1000 / mean, mean, f[f.length / 2], low, f[f.length - 1], cpu, gpu, tickNanos / 1e6 / Math.max(1, ticks),
                s.length == 0 ? 0 : s[s.length / 2], s.length == 0 ? 0 : s[s.length - 1],
                gc(false) - gcCount, gc(true) - gcBefore, (rt.totalMemory() - rt.freeMemory()) >> 20, rt.maxMemory() >> 20, f.length,
                mc.getWindow().getWidth(), mc.getWindow().getHeight(), mobs, BehindWalls.hidden()));
        SUMS.forEach((part, p) -> {
            if (p.cpu / read > 0.02 || p.gpu / read > 0.02)
                b.append(String.format(Locale.ROOT, "%n[Perf]    %-34s processor %6.2f ms   card %6.2f ms", part, p.cpu / read, p.gpu / read));
        });
        ProjectZero.LOGGER.info("{}", b);
    }
}
