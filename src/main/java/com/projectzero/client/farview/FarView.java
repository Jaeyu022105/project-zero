package com.projectzero.client.farview;

import com.mojang.blaze3d.vertex.VertexBuffer;
import com.projectzero.ProjectZero;
import com.projectzero.client.sky.SkyState;
import com.projectzero.config.ClientConfig;
import com.projectzero.farview.FarCells;
import com.projectzero.farview.FarTile;
import com.projectzero.network.FarWantPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.worldgen.continent.Continent;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The far view on the client (DESIGN-DOCUMENT §41): which tiles of far land to show, fine near by and coarser further
 * out, asking the server for those still missing, and turning what comes back into meshes in the background. A coarse
 * tile stays up until all four finer ones under it are there, so the land never has holes. {@link FarRenderer} draws it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FarView {
    private FarView() {}

    private static final int KEEP = 700, ASK_EVERY = 8, MOST = 384;
    /** Missing tiles from here on out don't hold the far view back. */
    private static final double MUST = 1200;

    static final class Tile {
        final long key;
        @Nullable VertexBuffer mesh;
        float low, high;
        long used;
        /** The land has changed since; shown until the new one is here. */
        boolean stale;

        Tile(long key) { this.key = key; }

        double x() { return (double) FarTile.x(key) * FarTile.span(FarTile.level(key)); }

        double z() { return (double) FarTile.z(key) * FarTile.span(FarTile.level(key)); }
    }

    private record Built(int run, long key, FarMesher.Mesh mesh) {}

    private record Want(long key, double when) {}

    private static final Long2ObjectOpenHashMap<Tile> TILES = new Long2ObjectOpenHashMap<>();
    private static final ConcurrentLinkedQueue<Built> BUILT = new ConcurrentLinkedQueue<>();
    private static final ExecutorService MESHERS = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "Far view mesher");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static @Nullable ClientLevel level;
    private static @Nullable FarColors colors;
    /** Goes up when the world changes: what was made for the last one is thrown away. */
    private static volatile int run;
    private static int ticks;
    private static float strength, strengthO;
    private static final List<Want> WANTS = new ArrayList<>();
    private static long[] asked = {};
    private static int askedAt;
    private static boolean missing;

    /** How far the land is shown, in blocks. */
    static double reach() { return ClientConfig.FAR_VIEW_CHUNKS.get() * 16.0; }

    private static boolean on(@Nullable ClientLevel l) {
        return l != null && ClientConfig.FAR_VIEW.get() && Continent.isContinent(l) && SkyState.active(l);
    }

    /** From 0, not there yet, to 1. */
    public static float strength(float partial) {
        return on(level) && level == Minecraft.getInstance().level ? Mth.lerp(partial, strengthO, strength) : 0F;
    }

    // ---------------------------------------------------------------- from the server

    public static void receive(ResourceLocation dimension, long key, byte[] packed) {
        ClientLevel l = Minecraft.getInstance().level;
        if (!on(l) || l != level || !l.dimension().location().equals(dimension)) return;
        int now = run;
        FarColors with = colors;
        MESHERS.execute(() -> {
            if (now != run) return;
            try {
                FarCells cells = FarTile.unpack(packed, FarTile.W * FarTile.W);
                if (cells != null) BUILT.add(new Built(now, key, FarMesher.build(FarTile.level(key), cells, with)));
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("Far view: a tile could not be built", e);
            }
        });
    }

    public static void stale(ResourceLocation dimension, long[] keys) {
        if (level == null || !level.dimension().location().equals(dimension)) return;
        for (long k : keys) {
            Tile t = TILES.get(k);
            if (t != null) t.stale = true;
        }
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) clear();
        if (!on(mc.level)) {
            if (!TILES.isEmpty()) clear();
            level = null;
            return;
        }
        if (level == null) {
            level = mc.level;
            colors = FarColors.of(level);
        }
        strengthO = strength;
        if (mc.isPaused() || mc.player == null) return;
        ticks++;
        if (ticks % 4 == 0) FarMask.update(level, mc.gameRenderer.getMainCamera().getPosition());
        if (ticks % ASK_EVERY == 0) ask(mc);
        if (!missing && !TILES.isEmpty() || strength > 0) strength = Math.min(1F, strength + 0.03F);
    }

    private static void ask(Minecraft mc) {
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        Vector3f look = mc.gameRenderer.getMainCamera().getLookVector();
        WANTS.clear();
        missing = false;
        eachRoot(cam, (lv, x, z) -> want(lv, x, z, cam, look, false));
        WANTS.sort(Comparator.comparingDouble(Want::when));
        long[] keys = new long[Math.min(WANTS.size(), MOST)];
        for (int i = 0; i < keys.length; i++) keys[i] = WANTS.get(i).key;
        // now and then once more, in case the server forgot
        if (Arrays.equals(keys, asked) && ticks - askedAt < 200) return;
        if (keys.length == 0 && asked.length == 0) return;
        asked = keys;
        askedAt = ticks;
        ModNetwork.sendToServer(new FarWantPacket(keys));
        if (TILES.size() > KEEP) forgetOld();
    }

    interface Node { void at(int level, int x, int z); }

    static void eachRoot(Vec3 cam, Node n) {
        double reach = reach();
        int lv = 0;
        while (lv < FarTile.LEVELS - 1 && FarTile.span(lv) < reach) lv++;
        int span = FarTile.span(lv);
        for (int z = Mth.floor((cam.z - reach) / span); z <= Mth.floor((cam.z + reach) / span); z++) {
            for (int x = Mth.floor((cam.x - reach) / span); x <= Mth.floor((cam.x + reach) / span); x++) n.at(lv, x, z);
        }
    }

    static double distance(int lv, int x, int z, Vec3 cam) {
        double span = FarTile.span(lv);
        double dx = Math.max(0, Math.abs((x + 0.5) * span - cam.x) - span / 2), dz = Math.max(0, Math.abs((z + 0.5) * span - cam.z) - span / 2);
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static boolean fineEnough(int lv, double distance) {
        return lv == 0 || distance >= ClientConfig.FAR_VIEW_DETAIL.get().reach * FarTile.span(lv);
    }

    /** Lists what is missing: first coarse tiles where there is nothing at all, then the right ones, nearest first. */
    private static void want(int lv, int x, int z, Vec3 cam, Vector3f look, boolean covered) {
        double d = distance(lv, x, z, cam);
        if (d > reach()) return;
        Tile t = TILES.get(FarTile.key(lv, x, z));
        boolean there = t != null && t.mesh != null;
        if (fineEnough(lv, d)) {
            if (there && !t.stale) return;
            if (FarMask.hides(x * (double) FarTile.span(lv), z * (double) FarTile.span(lv), FarTile.span(lv))) return;
            double half = FarTile.span(lv) / 2.0;
            boolean behind = ((x * 2 + 1) * half - cam.x) * look.x + ((z * 2 + 1) * half - cam.z) * look.z < -half;
            if (!there && !covered && d < MUST) missing = true;
            WANTS.add(new Want(FarTile.key(lv, x, z), d * (behind ? 1.7 : 1) + (there ? 1500 : covered ? 0 : -3000)));
            return;
        }
        if (!there && !covered && lv >= 4) WANTS.add(new Want(FarTile.key(lv, x, z), -1e6 - lv * 1e5 + d));
        for (int i = 0; i < 4; i++) want(lv - 1, x * 2 + (i & 1), z * 2 + (i >> 1), cam, look, covered || there);
    }

    // ---------------------------------------------------------------- every frame

    /** Gathers the tiles to draw. True when they cover the whole of this one. */
    static boolean collect(int lv, int x, int z, Vec3 cam, List<Tile> out) {
        double d = distance(lv, x, z, cam);
        if (d > reach()) return true;
        Tile t = TILES.get(FarTile.key(lv, x, z));
        boolean there = t != null && t.mesh != null;
        if (fineEnough(lv, d)) {
            if (there) {
                out.add(t);
                return true;
            }
            if (lv == 0) return FarMask.hides(x * 128.0, z * 128.0, 128);
            // moving away: the finer ones are still here
            int all = 0;
            for (int i = 0; i < 4; i++) {
                Tile f = TILES.get(FarTile.key(lv - 1, x * 2 + (i & 1), z * 2 + (i >> 1)));
                if (f != null && f.mesh != null) {
                    out.add(f);
                    all++;
                }
            }
            return all == 4;
        }
        int mark = out.size();
        boolean all = true;
        for (int i = 0; i < 4; i++) all &= collect(lv - 1, x * 2 + (i & 1), z * 2 + (i >> 1), cam, out);
        if (all) return true;
        if (!there) return false;
        while (out.size() > mark) out.removeLast();
        out.add(t);
        return true;
    }

    /** Hands finished meshes to the graphics card, a few milliseconds' worth in a frame. */
    static void upload() {
        long until = System.nanoTime() + 3_000_000L;
        for (Built b; System.nanoTime() < until && (b = BUILT.poll()) != null; ) {
            if (b.run != run) {
                b.mesh.close();
                continue;
            }
            Tile t = TILES.computeIfAbsent(b.key, Tile::new);
            if (t.mesh != null) t.mesh.close();
            t.mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
            t.low = b.mesh.low;
            t.high = b.mesh.high;
            t.stale = false;
            t.used = ticks;
            if (b.mesh.data != null) {
                t.mesh.bind();
                t.mesh.upload(b.mesh.data);
                VertexBuffer.unbind();
            }
            b.mesh.close();
        }
    }

    static void touch(Tile t) { t.used = ticks; }

    private static void forgetOld() {
        List<Tile> old = new ArrayList<>(TILES.values());
        old.sort(Comparator.comparingLong(t -> t.used));
        for (Tile t : old) {
            if (TILES.size() <= KEEP * 3 / 4 || ticks - t.used < 200) return;
            if (t.mesh != null) t.mesh.close();
            TILES.remove(t.key);
        }
    }

    private static void clear() {
        run++;
        TILES.values().forEach(t -> {
            if (t.mesh != null) t.mesh.close();
        });
        TILES.clear();
        for (Built b; (b = BUILT.poll()) != null; ) b.mesh.close();
        level = null;
        asked = new long[0];
        missing = true;
        strength = strengthO = 0F;
        FarMask.clear();
    }

    /** The textures or biome colours are other ones now. */
    static void repaint() {
        if (level == null) return;
        colors = FarColors.of(level);
        TILES.values().forEach(t -> t.stale = true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    /** For the debug screen. */
    static String report() {
        return "Far view: " + TILES.size() + " tiles, " + WANTS.size() + " to come, " + FarRenderer.drawn + " drawn";
    }
}
