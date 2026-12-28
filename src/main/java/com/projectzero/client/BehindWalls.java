package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Leaves out people and creatures that stand wholly behind walls or ground. The game draws everybody in the direction
 * of the view, and in a town most of them are in their houses: drawing them was the largest part of a frame on the
 * street (2026-12-28). Once a tick, lines are drawn from the eye to points all over the creature's box; if solid blocks
 * stop every one, it is not drawn until one gets through. In doubt it is drawn.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BehindWalls {
    private BehindWalls() {}

    /** Farther than this the lines get long, and the creature is small on the screen but its box hard to judge. */
    private static final double REACH = 96.0;
    /** Creatures larger than this stick out of their boxes in ways the lines would miss. */
    private static final double LARGEST = 5.0;
    /** Room round the box for arms, weapons and the way it walks before the next look. */
    private static final double SIDE = 0.7, ABOVE = 0.5;
    private static final double STEP = 0.45;
    /** What a tick may spend. Whoever is not looked at in that time is drawn. */
    private static final long BUDGET = 700_000L;
    /** Somebody who stands still, seen from an eye that stands still, is looked at again this many ticks later. */
    private static final int REST = 10;

    private record Look(Vec3 eye, Vec3 at, int tick, boolean hidden) {}

    private static final Int2ObjectMap<Look> LOOKS = new Int2ObjectOpenHashMap<>();
    /** The blocks asked for in this tick, by a hash of their place: the lines to one creature share most of theirs. */
    private static final long[] ASKED = new long[1 << 13];
    private static final boolean[] SOLID = new boolean[ASKED.length];
    private static int ticks;
    private static final IntSet HIDDEN = new IntOpenHashSet();
    private static final BlockPos.MutableBlockPos AT = new BlockPos.MutableBlockPos();
    private static @Nullable Vec3 lastEye;
    private static @Nullable LevelChunk chunk;
    private static boolean drawingLevel;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        HIDDEN.clear();
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !mc.gameRenderer.getMainCamera().isInitialized() || !ClientConfig.HIDE_BEHIND_WALLS.get()) {
            lastEye = null;
            LOOKS.clear();
            return;
        }
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        // where the eye will be when the next look is due, so that nobody pops up late round a corner
        Vec3 next = lastEye == null || lastEye.distanceToSqr(eye) > 16.0 ? eye : eye.add(eye.subtract(lastEye).scale(1.5));
        lastEye = eye;
        chunk = null;
        java.util.Arrays.fill(ASKED, Long.MIN_VALUE);
        ticks++;
        if (ticks % 200 == 0) LOOKS.values().removeIf(l -> ticks - l.tick > REST);
        long started = System.nanoTime();
        Frustum view = mc.levelRenderer.getFrustum();
        // from inside a wall nothing is certain
        if (solid(level, Mth.floor(eye.x), Mth.floor(eye.y), Mth.floor(eye.z))) return;
        boolean moving = next.distanceToSqr(eye) > 0.0025 && !solid(level, Mth.floor(next.x), Mth.floor(next.y), Mth.floor(next.z));
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity living) || !mayHide(mc, living)) continue;
            AABB box = e.getBoundingBoxForCulling();
            if (box.getXsize() > LARGEST || box.getYsize() > LARGEST || box.getZsize() > LARGEST) continue;
            Vec3 walk = e.position().subtract(e.xOld, e.yOld, e.zOld);
            box = box.inflate(Math.max(SIDE, box.getXsize() * 0.5), ABOVE, Math.max(SIDE, box.getZsize() * 0.5)).expandTowards(walk);
            if (box.distanceToSqr(eye) > REACH * REACH || box.contains(eye)) continue;
            if (!view.isVisible(box)) continue;     // not drawn anyway
            Look last = LOOKS.get(e.getId());
            boolean hidden;
            if (last != null && ticks - last.tick < REST && last.eye.distanceToSqr(eye) < 1.0E-4 && last.at.distanceToSqr(e.position()) < 1.0E-4) {
                hidden = last.hidden;
            } else {
                if (System.nanoTime() - started > BUDGET) continue;
                hidden = unseen(level, eye, box) && (!moving || unseen(level, next, box));
                // not all of them in the same tick again
                LOOKS.put(e.getId(), new Look(eye, e.position(), ticks - Math.floorMod(e.getId(), 4), hidden));
            }
            if (hidden) HIDDEN.add(e.getId());
        }
        chunk = null;
    }

    private static boolean mayHide(Minecraft mc, LivingEntity e) {
        return !(e instanceof Player) && !e.noCulling && !e.isPassenger() && !e.isVehicle() && !e.isCustomNameVisible()
                && !e.hasPose(Pose.SLEEPING) && e.deathTime == 0 && !mc.shouldEntityAppearGlowing(e);
    }

    /** Whether solid blocks stop every line to a sheet of points across the box, seen from the eye. */
    private static boolean unseen(ClientLevel level, Vec3 eye, AABB box) {
        Vec3 mid = box.getCenter();
        double dx = mid.x - eye.x, dz = mid.z - eye.z, flat = Math.sqrt(dx * dx + dz * dz);
        double half = Math.sqrt(box.getXsize() * box.getXsize() + box.getZsize() * box.getZsize()) / 2;
        if (flat < half) return false;      // right over or under it: a sheet standing up would be seen edge on
        double sx = -dz / flat, sz = dx / flat;
        double step = Math.max(STEP, flat * 0.012);     // farther off, a gap that wide is a few pixels
        int across = Mth.ceil(2 * half / step), up = Mth.ceil(box.getYsize() / step);
        for (int j = 0; j <= up; j++) {
            double y = Mth.lerp((double) j / up, box.minY, box.maxY);
            for (int i = 0; i <= across; i++) {
                double s = Mth.lerp((double) i / across, -half, half);
                if (!stopped(level, eye.x, eye.y, eye.z, mid.x + sx * s, y, mid.z + sz * s)) return false;
            }
        }
        return true;
    }

    /** Walks from block to block along the line until a solid one or the end. */
    private static boolean stopped(ClientLevel level, double x0, double y0, double z0, double x1, double y1, double z1) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        int x = Mth.floor(x0), y = Mth.floor(y0), z = Mth.floor(z0);
        int ex = Mth.floor(x1), ey = Mth.floor(y1), ez = Mth.floor(z1);
        int sx = Mth.sign(dx), sy = Mth.sign(dy), sz = Mth.sign(dz);
        double tx = sx == 0 ? Double.MAX_VALUE : 1 / Math.abs(dx), ty = sy == 0 ? Double.MAX_VALUE : 1 / Math.abs(dy), tz = sz == 0 ? Double.MAX_VALUE : 1 / Math.abs(dz);
        double nx = sx == 0 ? Double.MAX_VALUE : tx * (sx > 0 ? 1 - Mth.frac(x0) : Mth.frac(x0));
        double ny = sy == 0 ? Double.MAX_VALUE : ty * (sy > 0 ? 1 - Mth.frac(y0) : Mth.frac(y0));
        double nz = sz == 0 ? Double.MAX_VALUE : tz * (sz > 0 ? 1 - Mth.frac(z0) : Mth.frac(z0));
        for (int left = Math.abs(ex - x) + Math.abs(ey - y) + Math.abs(ez - z); left > 0; left--) {
            // the block the point itself lies in does not count: the creature may be standing half in it
            if (nx <= ny && nx <= nz) {
                x += sx;
                nx += tx;
            } else if (ny <= nz) {
                y += sy;
                ny += ty;
            } else {
                z += sz;
                nz += tz;
            }
            if (solid(level, x, y, z)) return true;
        }
        return false;
    }

    private static boolean solid(ClientLevel level, int x, int y, int z) {
        if (level.isOutsideBuildHeight(y)) return false;
        long key = BlockPos.asLong(x, y, z);
        int slot = (int) (key * 0x9E3779B97F4A7C15L >>> 51);
        if (ASKED[slot] == key) return SOLID[slot];
        LevelChunk c = chunk;
        if (c == null || c.getPos().x != x >> 4 || c.getPos().z != z >> 4) chunk = c = level.getChunk(x >> 4, z >> 4);
        BlockState state = c.getBlockState(AT.set(x, y, z));
        ASKED[slot] = key;
        return SOLID[slot] = state.canOcclude() && state.isSolidRender(level, AT);
    }

    /** The same creatures are also drawn in windows and portraits, where walls do not matter. */
    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) drawingLevel = true;
        else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) drawingLevel = false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDraw(RenderLivingEvent.Pre<?, ?> event) {
        if (drawingLevel && HIDDEN.contains(event.getEntity().getId())
                && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getEntity(event.getEntity().getId()) == event.getEntity()) event.setCanceled(true);
    }

    static int hidden() {
        return HIDDEN.size();
    }
}
