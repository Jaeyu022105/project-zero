package com.projectzero.client.farview;

import com.mojang.blaze3d.vertex.VertexBuffer;
import com.projectzero.ProjectZero;
import com.projectzero.client.sky.SkyState;
import com.projectzero.config.ClientConfig;
import com.projectzero.farview.FarCells;
import com.projectzero.farview.FarTile;
import com.projectzero.network.FarMarksPacket;
import com.projectzero.network.FarWantPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.worldgen.continent.Continent;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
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
 * The far view on the client (DESIGN-DOCUMENT §43): which tiles of far land to show, fine near by and coarser further
 * out, asking the server for those still missing, and turning what comes back into meshes in the background. A coarse
 * tile stays up until all four finer ones under it are there, so the land never has holes. {@link FarRenderer} draws it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FarView {
    private FarView() {}

    private static final int KEEP = 3000, MOST_MEMORY = 700, ASK_EVERY = 8, MOST = 384;
    /** The land this near must be there in full before the far view is shown; else its coarse stand-in lies all round. */
    private static final double MUST = 2300;
    /** What stands in for that land first, so that it shows soon: these levels, the finer one only this near. */
    private static final int STAND_IN = 4, STAND_IN_NEAR = 3;
    private static final double NEAR = 1100;
    /** Once shown it stays, unless land as near as this has nothing better than this many levels too coarse. */
    private static final double CLOSE = 400;
    private static final int TOO_COARSE = 4;
    /** Tiles from this level on fill much of the horizon each, and come sooner than their distance alone would have it. */
    private static final int WIDE = 5;

    static final class Tile {
        final long key;
        @Nullable VertexBuffer mesh;
        float low, high;
        int corners;
        /** See {@link FarMesher.Mesh#ends}. */
        int[] ends = new int[6];
        long used;
        final FarHidden.Test test = new FarHidden.Test();
        /** The land has changed since; shown until the new one is here. */
        boolean stale;

        Tile(long key) { this.key = key; }

        void close() {
            if (mesh != null) mesh.close();
            test.close();
        }

        double x() { return (double) FarTile.x(key) * FarTile.span(FarTile.level(key)); }

        double z() { return (double) FarTile.z(key) * FarTile.span(FarTile.level(key)); }
    }

    private record Built(int run, long key, FarMesher.Mesh mesh) {}

    private static final FarMesher.Mesh FAILED = FarMesher.nothing();

    private record Want(long key, double when) {}

    private static final Long2ObjectOpenHashMap<Tile> TILES = new Long2ObjectOpenHashMap<>();
    /** Here, but still being turned into a mesh. */
    private static final LongOpenHashSet COMING = new LongOpenHashSet();
    private static final ConcurrentLinkedQueue<Built> BUILT = new ConcurrentLinkedQueue<>();
    private static final ExecutorService MESHERS = Executors.newFixedThreadPool(Math.clamp(Runtime.getRuntime().availableProcessors() / 4, 2, 4), r -> {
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
        COMING.add(key);
        FarColors with = colors;
        MESHERS.execute(() -> {
            if (now != run) return;
            try {
                if (packed.length == 0) {
                    // beyond what the server shows
                    BUILT.add(new Built(now, key, FarMesher.nothing()));
                    return;
                }
                FarCells cells = FarTile.unpack(packed, FarTile.W * FarTile.W);
                BUILT.add(new Built(now, key, cells == null ? FAILED : FarMesher.build(FarTile.level(key), cells, with)));
            } catch (RuntimeException e) {
                BUILT.add(new Built(now, key, FAILED));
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
            // switched off: no more land is to be made
            if (level != null && mc.player != null) ModNetwork.sendToServer(new FarWantPacket(FarWantPacket.NO_MORE));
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
        // where the land hasn't come yet, after a jump to elsewhere, the old fog closes in again meanwhile
        strength = Mth.clamp(strength + (missing || TILES.isEmpty() ? -0.05F : 0.025F), 0F, 1F);
    }

    private static void ask(Minecraft mc) {
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        Vector3f look = mc.gameRenderer.getMainCamera().getLookVector();
        WANTS.clear();
        missing = false;
        eachRoot(cam, (lv, x, z) -> {
            if (distance(lv, x, z, cam) > reach()) return;
            Tile t = TILES.get(FarTile.key(lv, x, z));
            boolean there = t != null && t.mesh != null;
            if (!there) {
                missing |= strength == 0;
                WANTS.add(new Want(FarTile.key(lv, x, z), -1e6 + distance(lv, x, z, cam)));
            }
            want(lv, x, z, cam, look, there ? lv : 99);
        });
        WANTS.removeIf(w -> COMING.contains(w.key));
        WANTS.sort(Comparator.comparingDouble(Want::when));
        long[] keys = new long[Math.min(WANTS.size(), MOST)];
        for (int i = 0; i < keys.length; i++) keys[i] = WANTS.get(i).key;
        // now and then once more, in case the server forgot
        if (Arrays.equals(keys, asked) && ticks - askedAt < 200) return;
        if (keys.length == 0 && asked.length == 0) return;
        asked = keys;
        askedAt = ticks;
        ModNetwork.sendToServer(new FarWantPacket(keys));
        if (TILES.size() > KEEP || megabytes() > MOST_MEMORY) forgetOld();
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

    private static volatile List<FarMarksPacket.Mark> marks = List.of();

    public static void marks(ResourceLocation dimension, List<FarMarksPacket.Mark> all) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l != null && l.dimension().location().equals(dimension)) marks = List.copyOf(all);
    }

    /** Landmarks are shown in detail from much further off: finer the nearer, from as far as they stand out at all. */
    private static final double MARK_SEEN = 75, MARK_CELL = 200;
    /** Cells no higher than such a part of it, however far. */
    private static final int MARK_STEPS = 4;

    private static boolean marked(int lv, int x, int z, Vec3 cam) {
        double span = FarTile.span(lv), x0 = x * span, z0 = z * span;
        for (FarMarksPacket.Mark m : marks) {
            if (lv <= m.finest() || m.x1() < x0 || m.z1() < z0 || m.x0() > x0 + span || m.z0() > z0 + span) continue;
            double dx = Math.max(0, Math.max(m.x0() - cam.x, cam.x - m.x1())), dz = Math.max(0, Math.max(m.z0() - cam.z, cam.z - m.z1())), d = Math.sqrt(dx * dx + dz * dz);
            if (d < m.high() * MARK_SEEN && (FarTile.cell(lv) * MARK_STEPS > m.high() || FarTile.cell(lv) * MARK_CELL > d)) return true;
        }
        return false;
    }

    private static boolean fineEnough(int lv, int x, int z, Vec3 cam, double distance) {
        if (lv == 0) return true;
        if (!marks.isEmpty() && marked(lv, x, z, cam)) return false;
        return distance >= ClientConfig.FAR_VIEW_DETAIL.get().reach(lv) * FarTile.span(lv);
    }

    /** Lists what is missing: first the land close by, then the coarsest tiles for all the rest, then the right ones, nearest first. */
    private static void want(int lv, int x, int z, Vec3 cam, Vector3f look, int covered) {
        double d = distance(lv, x, z, cam);
        if (d > reach()) return;
        Tile t = TILES.get(FarTile.key(lv, x, z));
        boolean there = t != null && t.mesh != null;
        if (!fineEnough(lv, x, z, cam, d)) {
            if (!there && (lv == STAND_IN && d < MUST || lv == STAND_IN_NEAR && d < NEAR) && !finer(lv, x, z)
                    && !FarMask.hides((double) x * FarTile.span(lv), (double) z * FarTile.span(lv), FarTile.span(lv))) {
                missing |= lv == STAND_IN && strength == 0;
                WANTS.add(new Want(FarTile.key(lv, x, z), (lv == STAND_IN ? -1e8 : -5e7) + d));
            }
            for (int i = 0; i < 4; i++) want(lv - 1, x * 2 + (i & 1), z * 2 + (i >> 1), cam, look, there ? lv : covered);
            return;
        }
        if (there && !t.stale) return;
        double span = FarTile.span(lv), half = span / 2;
        if (FarMask.hides(x * span, z * span, (int) span)) return;
        boolean behind = ((x * 2 + 1) * half - cam.x) * look.x + ((z * 2 + 1) * half - cam.z) * look.z < -half;
        boolean must = !there && d < MUST && covered > Math.max(lv, STAND_IN) && !finer(lv, x, z);
        missing |= must && (strength == 0 || d < CLOSE && covered > lv + TOO_COARSE);
        WANTS.add(new Want(FarTile.key(lv, x, z), d * (behind ? 2.5 : 1) * (lv >= WIDE ? 0.4 : 1) + (there ? 700 : must ? -1e7 : 0)));
    }

    /** All four of the next finer tiles are here. */
    private static boolean finer(int lv, int x, int z) {
        for (int i = 0; lv > 0 && i < 4; i++) {
            Tile f = TILES.get(FarTile.key(lv - 1, x * 2 + (i & 1), z * 2 + (i >> 1)));
            if (f == null || f.mesh == null) return false;
        }
        return lv > 0;
    }

    // ---------------------------------------------------------------- every frame

    /** A tile to draw, or only the square of it at x, z where no finer one is here yet. */
    record Piece(Tile tile, double x, double z, int span) {
        static Piece whole(Tile t) { return new Piece(t, t.x(), t.z(), FarTile.span(FarTile.level(t.key))); }
    }

    /**
     * Gathers what to draw. Squares whose own tile is still missing are filled with that part of the coarser {@code over},
     * the nearest one above them that is here. True when there is nothing at all for this one, for the caller to fill.
     */
    static boolean collect(int lv, int x, int z, Vec3 cam, @Nullable Tile over, List<Piece> out) {
        double d = distance(lv, x, z, cam);
        if (d > reach()) return false;
        Tile t = TILES.get(FarTile.key(lv, x, z));
        boolean there = t != null && t.mesh != null;
        boolean leaf = fineEnough(lv, x, z, cam, d);
        if (leaf && there) {
            out.add(Piece.whole(t));
            return false;
        }
        if (lv == 0) return !FarMask.hides(x * (double) FarTile.span(0), z * (double) FarTile.span(0), FarTile.span(0));
        if (there) over = t;
        int span = FarTile.span(lv - 1), gaps = 0;
        for (int i = 0; i < 4; i++) {
            int cx = x * 2 + (i & 1), cz = z * 2 + (i >> 1);
            if (leaf) {
                // moving away: the finer ones may still be here
                Tile f = TILES.get(FarTile.key(lv - 1, cx, cz));
                if (f != null && f.mesh != null) out.add(Piece.whole(f));
                else gaps |= 1 << i;
            } else if (collect(lv - 1, cx, cz, cam, over, out)) gaps |= 1 << i;
        }
        if (gaps == 15) {
            if (there) out.add(Piece.whole(t));
            return !there;
        }
        for (int i = 0; i < 4 && over != null; i++) {
            if ((gaps >> i & 1) != 0) out.add(new Piece(over, (x * 2 + (i & 1)) * (double) span, (z * 2 + (i >> 1)) * (double) span, span));
        }
        return false;
    }

    /** Hands finished meshes to the graphics card, a few milliseconds' worth in a frame. */
    static void upload() {
        long until = System.nanoTime() + 3_000_000L;
        for (Built b; System.nanoTime() < until && (b = BUILT.poll()) != null; ) {
            if (b.run != run) {
                if (b.mesh != FAILED) b.mesh.close();
                continue;
            }
            COMING.remove(b.key);
            if (b.mesh == FAILED) continue;
            Tile t = TILES.computeIfAbsent(b.key, Tile::new);
            if (t.mesh != null) t.mesh.close();
            t.mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
            t.low = b.mesh.low;
            t.high = b.mesh.high;
            memory -= t.corners * (long) FarMesher.FORMAT.getVertexSize();
            t.corners = b.mesh.data == null ? 0 : b.mesh.data.drawState().vertexCount();
            memory += t.corners * (long) FarMesher.FORMAT.getVertexSize();
            t.ends = b.mesh.ends;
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

    private static long memory;

    private static long megabytes() { return memory >> 20; }

    private static void forgetOld() {
        List<Tile> old = new ArrayList<>(TILES.values());
        old.sort(Comparator.comparingLong(t -> t.used));
        for (Tile t : old) {
            if (TILES.size() <= KEEP * 3 / 4 && megabytes() <= MOST_MEMORY * 3 / 4 || ticks - t.used < 200) return;
            t.close();
            memory -= t.corners * (long) FarMesher.FORMAT.getVertexSize();
            TILES.remove(t.key);
        }
    }

    private static void clear() {
        run++;
        TILES.values().forEach(Tile::close);
        TILES.clear();
        memory = 0;
        COMING.clear();
        for (Built b; (b = BUILT.poll()) != null; ) if (b.mesh != FAILED) b.mesh.close();
        level = null;
        asked = new long[0];
        missing = true;
        marks = List.of();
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
        return "Far view: " + FarRenderer.drawn + " of " + TILES.size() + " tiles drawn, " + FarHidden.hidden + " hidden, " + FarRenderer.corners / 4000 + "k faces, " + megabytes() + " MB, "
                + WANTS.size() + " to come, " + String.format("%.1f ms", FarRenderer.nanos / 1e6);
    }
}
