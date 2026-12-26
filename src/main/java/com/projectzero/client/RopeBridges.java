package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.nature.BridgeBoardBlock;
import com.projectzero.nature.RopeBridgeSim;
import com.projectzero.nature.RopeRailBlock;
import com.projectzero.registry.ModNature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Moving rope bridges (DESIGN-DOCUMENT §15 and §35e). Finds the rope rails and bridge boards near you, joins the ones
 * that touch into bridges, and draws each as one thing: boards and stakes ride {@link RopeBridgeSim}, and every rope
 * runs unbroken from stake to stake and ends tied to the post it meets.
 *
 * <p>Client only, no block entities, so it works on bridges in old worlds. The real blocks keep their place and stay
 * what you stand on; the drawn deck moves a few pixels around them. Blocks it draws are marked {@code LIVE} in the
 * client's copy of the world, which makes the chunk leave them out.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RopeBridges {
    private RopeBridges() {}

    /** Drawn moving inside NEAR blocks of you; back to plain blocks past FAR. */
    private static final int NEAR = 56, FAR = 68, SCAN_EVERY = 10;
    /** A player's floor or terrace made of boards is not a bridge. */
    private static final int MAX_WIDTH = 9, MAX_BLOCKS = 1600;
    /** Rope heights on a stake and half thicknesses, in blocks. */
    private static final float HAND = 0.83F, FOOT = 0.31F, HAND_R = 0.046F, FOOT_R = 0.031F, UNDER_R = 0.05F;
    private static final int ROPE_PIECES = 6;
    private static final int CLIENT_ONLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private static final List<Bridge> BRIDGES = new ArrayList<>();
    /** Blocks this class has marked LIVE. */
    private static final Set<BlockPos> LIVE = new HashSet<>();
    private static final Map<Integer, Walker> WALKERS = new HashMap<>();
    private static ClientLevel world;
    private static int ticks;

    /** What someone on a bridge did last tick, to tell steps and landings apart. */
    private static final class Walker {
        double x, y, z, walked;
        boolean onDeck;
        float fall;
        int foot = 1, seen;
    }

    // ---------------------------------------------------------------- finding bridges

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {
            world = mc.level;
            BRIDGES.clear();
            LIVE.clear();
            WALKERS.clear();
        }
        if (world == null || mc.player == null || mc.isPaused()) return;
        if (ticks++ % SCAN_EVERY == 0) scan(mc.player.blockPosition());
        if (BRIDGES.isEmpty()) return;
        boolean moving = ClientConfig.ROPE_BRIDGE_PHYSICS.get();
        for (Bridge b : BRIDGES) {
            if (!moving) {
                b.still();
                continue;
            }
            walkers(b);
            b.sim.wind(world.getGameTime(), b.exposure * (0.0025F + 0.0025F * world.getRainLevel(1) + 0.002F * world.getThunderLevel(1)));
            b.sim.tick();
            for (Rope r : b.ropes) r.tick(b);
        }
        WALKERS.values().removeIf(w -> ticks - w.seen > 40);
    }

    private static boolean part(BlockState s) {
        return s.is(ModNature.ROPE_RAIL.get()) || s.is(ModNature.BRIDGE_BOARD.get());
    }

    private static void scan(BlockPos at) {
        Map<BlockPos, BlockState> found = new HashMap<>();
        int reach = FAR >> 4;
        for (int cx = (at.getX() >> 4) - reach - 1; cx <= (at.getX() >> 4) + reach + 1; cx++) {
            for (int cz = (at.getZ() >> 4) - reach - 1; cz <= (at.getZ() >> 4) + reach + 1; cz++) {
                LevelChunk chunk = world.getChunkSource().getChunk(cx, cz, false);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    int y0 = chunk.getSectionYFromSectionIndex(i) << 4;
                    if (y0 > at.getY() + FAR || y0 + 16 < at.getY() - FAR) continue;
                    LevelChunkSection sec = sections[i];
                    if (sec.hasOnlyAir() || !sec.maybeHas(RopeBridges::part)) continue;
                    for (int n = 0; n < 4096; n++) {
                        int x = n & 15, z = n >> 4 & 15, y = n >> 8;
                        BlockState s = sec.getBlockState(x, y, z);
                        if (!part(s)) continue;
                        BlockPos p = new BlockPos((cx << 4) + x, y0 + y, (cz << 4) + z);
                        // A block already moving keeps moving a little farther out, so it doesn't flicker at the edge.
                        double d = Math.sqrt(p.distSqr(at));
                        if (d < (LIVE.contains(p) ? FAR : NEAR)) found.put(p, s.setValue(RopeRailBlock.LIVE, false));
                        else if (s.getValue(RopeRailBlock.LIVE)) mark(p, s, false);
                    }
                }
            }
        }

        List<Bridge> old = new ArrayList<>(BRIDGES);
        BRIDGES.clear();
        Set<BlockPos> live = new HashSet<>();
        Set<BlockPos> open = new HashSet<>(found.keySet());
        while (!open.isEmpty()) {
            Map<BlockPos, BlockState> group = new HashMap<>();
            ArrayDeque<BlockPos> next = new ArrayDeque<>();
            BlockPos first = open.iterator().next();
            open.remove(first);
            next.add(first);
            while (!next.isEmpty()) {
                BlockPos p = next.poll();
                group.put(p, found.get(p));
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos q = p.offset(dx, dy, dz);
                    if (open.remove(q)) next.add(q);
                }
            }
            Bridge b = null;
            for (Bridge o : old) if (o.blocks.equals(group)) b = o;
            if (b == null) {
                b = Bridge.of(group);
                if (b == null) continue;
                for (Bridge o : old) b.carryOn(o);
            }
            BRIDGES.add(b);
            live.addAll(group.keySet());
        }
        // The server sends the plain block again now and then (a click, a block update), so check every one.
        for (BlockPos p : live) {
            BlockState s = world.getBlockState(p);
            if (part(s) && !s.getValue(RopeRailBlock.LIVE)) mark(p, s, true);
        }
        for (Iterator<BlockPos> it = LIVE.iterator(); it.hasNext(); ) {
            BlockPos p = it.next();
            if (live.contains(p)) continue;
            it.remove();
            BlockState s = world.getBlockState(p);
            if (part(s) && s.getValue(RopeRailBlock.LIVE)) mark(p, s, false);
        }
        LIVE.addAll(live);
    }

    private static void mark(BlockPos p, BlockState s, boolean live) {
        world.setBlock(p, s.setValue(RopeRailBlock.LIVE, live), CLIENT_ONLY);
    }

    // ---------------------------------------------------------------- one bridge

    private static final class Bridge {
        final Map<BlockPos, BlockState> blocks;
        final Direction.Axis axis;
        final int start;
        final RopeBridgeSim sim;
        /** Resting deck height per column, and the middle of the deck across. */
        final float[] deck;
        float middle, low, high;
        /** 0 on the ground, 1 high over a drop: how much wind reaches it. */
        float exposure;
        final List<Rope> ropes = new ArrayList<>();
        final AABB box;
        private final Matrix4f[] frames;

        private Bridge(Map<BlockPos, BlockState> blocks, Direction.Axis axis, int start, boolean[] fixed, float[] deck, AABB box) {
            this.blocks = blocks;
            this.axis = axis;
            this.start = start;
            this.sim = new RopeBridgeSim(fixed);
            this.deck = deck;
            this.box = box;
            this.frames = new Matrix4f[fixed.length];
        }

        static Bridge of(Map<BlockPos, BlockState> blocks) {
            if (blocks.size() > MAX_BLOCKS) return null;
            int xBoards = 0, boards = 0, xRails = 0;
            for (BlockState s : blocks.values()) {
                boolean x = s.getValue(RopeRailBlock.AXIS) == Direction.Axis.X;
                if (s.getBlock() instanceof BridgeBoardBlock) {
                    boards++;
                    if (x) xBoards++;
                } else if (x) xRails++;
            }
            Direction.Axis axis = (boards > 0 ? xBoards * 2 >= boards : xRails * 2 >= blocks.size()) ? Direction.Axis.X : Direction.Axis.Z;
            Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;

            int start = Integer.MAX_VALUE, end = Integer.MIN_VALUE;
            AABB box = null;
            for (BlockPos p : blocks.keySet()) {
                start = Math.min(start, p.get(axis));
                end = Math.max(end, p.get(axis));
                box = box == null ? new AABB(p) : box.minmax(new AABB(p));
            }
            int n = end - start + 1;
            float[] deck = new float[n];
            int[] count = new int[n], lo = new int[n], hi = new int[n];
            java.util.Arrays.fill(lo, Integer.MAX_VALUE);
            java.util.Arrays.fill(hi, Integer.MIN_VALUE);
            boolean[] fixed = new boolean[n];
            int drop = 0;
            for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
                if (!(e.getValue().getBlock() instanceof BridgeBoardBlock)) continue;
                BlockPos p = e.getKey();
                int i = p.get(axis) - start;
                deck[i] += p.getY() + (e.getValue().getValue(BridgeBoardBlock.TOP) ? 1F : 0.5F);
                count[i]++;
                lo[i] = Math.min(lo[i], p.get(across));
                hi[i] = Math.max(hi[i], p.get(across));
                // Something solid under a board, or beside the end of the deck, holds that column still.
                BlockPos under = p.below();
                if (!blocks.containsKey(under) && world.getBlockState(under).isFaceSturdy(world, under, Direction.UP)) fixed[i] = true;
                if (i > 0 && i < n - 1 && Math.abs(i - n / 2) <= 1) drop = Math.max(drop, dropUnder(p));
            }
            int inner = Integer.MIN_VALUE, outer = Integer.MAX_VALUE;
            float last = Float.NaN;
            for (int i = 0; i < n; i++) {
                if (count[i] == 0) {                                // no deck here: only a rail, standing on the ground
                    fixed[i] = true;
                    deck[i] = Float.isNaN(last) ? (float) box.minY : last;
                    continue;
                }
                if (hi[i] - lo[i] >= MAX_WIDTH) return null;
                deck[i] = last = deck[i] / count[i];
                inner = Math.max(inner, lo[i]);
                outer = Math.min(outer, hi[i]);
            }
            fixed[0] = fixed[n - 1] = true;
            Bridge b = new Bridge(blocks, axis, start, fixed, deck, box.inflate(1.5));
            if (boards > 0) {
                if (outer < inner) return null;                     // boards laid as a corner or a loose patch
                b.low = inner + 0.2F;
                b.high = outer + 0.8F;
                b.middle = (inner + outer + 1) / 2F;
                b.exposure = Mth.clamp(drop / 14F, 0.15F, 1F);
            } else {
                b.exposure = 0.5F;
            }
            b.tieRopes();
            return b;
        }

        private static int dropUnder(BlockPos p) {
            BlockPos.MutableBlockPos q = p.mutable();
            for (int d = 1; d <= 16; d++) {
                q.setY(p.getY() - d);
                if (!world.getBlockState(q).isAir()) return d - 1;
            }
            return 16;
        }

        /** Keeps the motion of the bridge this one replaces, when only a block of it changed. */
        void carryOn(Bridge o) {
            if (o.axis != axis || o.start != start || o.sim.columns() != sim.columns() || !o.box.intersects(box)) return;
            sim.copyMotion(o.sim);
        }

        void still() {
            sim.still();
            for (Rope r : ropes) r.still();
        }

        double along(Vec3 p) { return (axis == Direction.Axis.X ? p.x : p.z) - start - 0.5; }
        double across(Vec3 p) { return (axis == Direction.Axis.X ? p.z : p.x) - middle; }
        int column(BlockPos p) { return p.get(axis) - start; }

        /** True when the stake stands on the deck, and so moves with it. */
        private boolean onDeck(BlockPos p) {
            int i = column(p);
            for (int dy = -1; dy <= 0; dy++) for (int side = -1; side <= 1; side++) {
                BlockPos q = axis == Direction.Axis.X ? p.offset(0, dy, side) : p.offset(side, dy, 0);
                BlockState s = blocks.get(q);
                if (s != null && s.getBlock() instanceof BridgeBoardBlock) return i >= 0;
            }
            return false;
        }

        /** Stake to next stake along the rail, then round a corner; the last stake ties to the post or wall it meets. */
        private void tieRopes() {
            Set<Long> done = new HashSet<>();
            for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
                if (!stake(e.getValue())) continue;
                BlockPos p = e.getKey();
                Direction.Axis way = e.getValue().getValue(RopeRailBlock.AXIS);
                for (Direction.AxisDirection dir : Direction.AxisDirection.values()) {
                    Direction d = Direction.fromAxisAndDirection(way, dir);
                    BlockPos q = nextStake(p, d);
                    if (q == null) q = corner(p, d);
                    if (q != null) {
                        if (done.add(pair(p, q))) rope(foot(p), onDeck(p) ? column(p) : -1, foot(q), onDeck(q) ? column(q) : -1);
                        continue;
                    }
                    Vec3 tie = post(p, d);
                    if (tie != null) rope(foot(p), onDeck(p) ? column(p) : -1, tie, -1);
                }
            }
            // Two carrying ropes under the boards.
            for (int i = 0; i + 1 < deck.length && high > low; i++) {
                if (Math.abs(deck[i + 1] - deck[i]) > 1.01F) continue;
                for (float side : new float[]{low, high}) {
                    ropes.add(new Rope(under(i, side), i, under(i + 1, side), i + 1, 0, UNDER_R, false));
                }
            }
        }

        private Vec3 under(int i, float side) {
            double y = deck[i] - 0.25 - UNDER_R, a = start + i + 0.5;
            return axis == Direction.Axis.X ? new Vec3(a, y, side) : new Vec3(side, y, a);
        }

        private void rope(Vec3 a, int ca, Vec3 b, int cb) {
            float len = (float) a.distanceTo(b);
            ropes.add(new Rope(a.add(0, HAND, 0), ca, b.add(0, HAND, 0), cb, 0.075F * len * len, HAND_R, true));
            ropes.add(new Rope(a.add(0, FOOT, 0), ca, b.add(0, FOOT, 0), cb, 0.02F * len * len, FOOT_R, true));
        }

        private static Vec3 foot(BlockPos p) { return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5); }

        private static long pair(BlockPos a, BlockPos b) {
            long x = a.asLong(), y = b.asLong();
            return Math.min(x, y) * 31 ^ Math.max(x, y);
        }

        private static boolean stake(BlockState s) {
            return s != null && s.getBlock() instanceof RopeRailBlock && s.getValue(RopeRailBlock.POST);
        }

        private BlockPos nextStake(BlockPos p, Direction d) {
            for (int n = 1; n <= 4; n++) for (int dy : new int[]{0, -1, 1, -2, 2}) {
                if (Math.abs(dy) > n) continue;
                BlockPos q = p.relative(d, n).above(dy);
                BlockState s = blocks.get(q);
                if (stake(s) && s.getValue(RopeRailBlock.AXIS) == d.getAxis()) return q;
            }
            return null;
        }

        private BlockPos corner(BlockPos p, Direction d) {
            for (BlockPos o : new BlockPos[]{p, p.relative(d)}) for (Direction side : new Direction[]{d.getClockWise(), d.getCounterClockWise()}) {
                for (int n = o == p ? 1 : 0; n <= 2; n++) for (int dy = -1; dy <= 1; dy++) {
                    BlockPos q = o.relative(side, n).above(dy);
                    BlockState s = blocks.get(q);
                    if (stake(s) && s.getValue(RopeRailBlock.AXIS) != d.getAxis()) return q;
                }
            }
            return null;
        }

        /** The near face of a solid block within two blocks at rope height. */
        private Vec3 post(BlockPos p, Direction d) {
            for (int n = 1; n <= 2; n++) {
                BlockPos q = p.relative(d, n);
                BlockState s = world.getBlockState(q);
                if (part(s)) continue;
                var shape = s.getCollisionShape(world, q);
                if (shape.isEmpty() || shape.max(Direction.Axis.Y) < HAND) continue;
                double near = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? shape.min(d.getAxis()) : 1 - shape.max(d.getAxis());
                Vec3 at = foot(p).add(Vec3.atLowerCornerOf(d.getNormal()).scale(n - 0.5 + near + 0.02));
                return at;
            }
            return null;
        }

        /** Where a column has moved: turns a resting world position (relative to the camera) into a drawn one. */
        void pose(float partial, Vec3 cam) {
            boolean x = axis == Direction.Axis.X;
            for (int i = 0; i < frames.length; i++) {
                float px = (float) ((x ? start + i + 0.5 : middle) - cam.x);
                float py = (float) (deck[i] - cam.y);
                float pz = (float) ((x ? middle : start + i + 0.5) - cam.z);
                float dip = sim.dip(i, partial), side = sim.side(i, partial);
                float lean = sim.lean(i, partial) * Mth.DEG_TO_RAD, tilt = (float) Math.atan(sim.slope(i, partial));
                Quaternionf turn = x ? new Quaternionf().rotateX(lean).rotateZ(tilt) : new Quaternionf().rotateZ(-lean).rotateX(-tilt);
                frames[i] = new Matrix4f().translation(px + (x ? 0 : side), py + dip, pz + (x ? side : 0)).rotate(turn).translate(-px, -py, -pz);
            }
        }

        Vector3f placed(Vec3 rest, int column, Vec3 cam) {
            Vector3f v = new Vector3f((float) (rest.x - cam.x), (float) (rest.y - cam.y), (float) (rest.z - cam.z));
            return column < 0 ? v : frames[column].transformPosition(v);
        }
    }

    // ---------------------------------------------------------------- ropes

    /** One rope between two ties. Its middle swings on its own spring, shaken by the ends, the wind and passers-by. */
    private static final class Rope {
        final Vec3 a, b;
        final int ca, cb;
        final float sag, radius;
        final boolean loose;
        final BlockPos lightAt;
        /** Unit vector sideways to the rope. */
        final double sx, sz;
        float side, side0, sideV, lift, lift0, liftV;

        Rope(Vec3 a, int ca, Vec3 b, int cb, float sag, float radius, boolean loose) {
            this.a = a;
            this.b = b;
            this.ca = ca;
            this.cb = cb;
            this.sag = sag;
            this.radius = radius;
            this.loose = loose;
            this.lightAt = BlockPos.containing(a.lerp(b, 0.5));
            double dx = b.x - a.x, dz = b.z - a.z, len = Math.max(1.0E-4, Math.sqrt(dx * dx + dz * dz));
            this.sx = -dz / len;
            this.sz = dx / len;
        }

        void tick(Bridge bridge) {
            if (!loose) return;
            side0 = side;
            lift0 = lift;
            double t = world.getGameTime() * 0.13 + a.x * 0.7 + a.z * 0.9;
            float gust = bridge.exposure * (0.004F + 0.006F * world.getRainLevel(1)) * (float) (Math.sin(t) + 0.5 * Math.sin(t * 2.3));
            // The middle lags behind when the stakes move, so a bounce whips along the rail.
            float shakeUp = (bridge.sim.dipStep(ca) + bridge.sim.dipStep(cb)) * 0.5F;
            float shakeSide = (bridge.sim.sideStep(ca) + bridge.sim.sideStep(cb)) * 0.5F;
            sideV = (sideV + gust - shakeSide * 0.6F - side * 0.14F) * 0.9F;
            liftV = (liftV - shakeUp * 0.8F - lift * 0.22F) * 0.88F;
            side = Mth.clamp(side + sideV, -0.22F, 0.22F);
            lift = Mth.clamp(lift + liftV, -0.16F, 0.16F);
        }

        void still() { side = side0 = sideV = lift = lift0 = liftV = 0; }

        void draw(Bridge bridge, Vec3 cam, float partial, VertexConsumer out, TextureAtlasSprite tex) {
            Vector3f p = bridge.placed(a, ca, cam), q = bridge.placed(b, cb, cam);
            int light = LevelRenderer.getLightColor(world, lightAt);
            float s = Mth.lerp(partial, side0, side), l = Mth.lerp(partial, lift0, lift);
            int n = loose ? ROPE_PIECES : 1;
            Vector3f from = p;
            float run = 0;
            for (int i = 1; i <= n; i++) {
                float t = i / (float) n, belly = 4 * t * (1 - t);
                Vector3f to = new Vector3f(p).lerp(q, t).add((float) sx * s * belly, (l - sag) * belly, (float) sz * s * belly);
                float len = from.distance(to);
                tube(out, tex, from, to, run, len, light);
                run = (run + len) % 1F;
                from = to;
            }
        }

        /** Four sides of a square rope, a hair longer than the piece so bends don't open up. */
        private void tube(VertexConsumer out, TextureAtlasSprite tex, Vector3f from, Vector3f to, float run, float len, int light) {
            Vector3f dir = new Vector3f(to).sub(from).normalize();
            Vector3f a = new Vector3f(from).fma(-radius * 0.5F, dir), b = new Vector3f(to).fma(radius * 0.5F, dir);
            Vector3f w = new Vector3f((float) sx, 0, (float) sz).mul(radius);
            Vector3f h = new Vector3f(w).cross(dir).normalize().mul(radius);
            if (h.y < 0) h.negate();
            // The twist repeats every quarter block, so any piece can start on the texture's edge without a seam.
            float u0 = tex.getU((run * 4 % 1F) / 4F), u1 = tex.getU(Math.min(1F, (run * 4 % 1F) / 4F + len));
            float v0 = tex.getV(0), v1 = tex.getV(Math.min(1F, radius * 2));
            face(out, a, b, w, h, 1, 1, u0, u1, v0, v1, light, 1.0F);
            face(out, a, b, h, w, 1, -1, u0, u1, v0, v1, light, 0.72F);
            face(out, a, b, h, w, -1, 1, u0, u1, v0, v1, light, 0.72F);
            face(out, a, b, w, h, -1, -1, u0, u1, v0, v1, light, 0.5F);
        }

        /** The side facing {@code sign * outward}, drawn both ways round so it never depends on winding. */
        private static void face(VertexConsumer out, Vector3f a, Vector3f b, Vector3f wide, Vector3f outward, int turn, int sign,
                                 float u0, float u1, float v0, float v1, int light, float shade) {
            float ox = outward.x * sign, oy = outward.y * sign, oz = outward.z * sign;
            Vector3f n = new Vector3f(ox, oy, oz).normalize();
            Vector3f[] c = {
                    new Vector3f(a).add(ox, oy, oz).fma(-turn, wide), new Vector3f(a).add(ox, oy, oz).fma(turn, wide),
                    new Vector3f(b).add(ox, oy, oz).fma(turn, wide), new Vector3f(b).add(ox, oy, oz).fma(-turn, wide)};
            Vector3f winding = new Vector3f(c[1]).sub(c[0]).cross(new Vector3f(c[2]).sub(c[1]));
            boolean flip = winding.dot(n) < 0;
            float[] u = {u0, u0, u1, u1}, v = {v0, v1, v1, v0};
            for (int k = 0; k < 4; k++) {
                int i = flip ? 3 - k : k;
                out.addVertex(c[i].x, c[i].y, c[i].z).setColor(shade, shade, shade, 1F).setUv(u[i], v[i])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
            }
        }
    }

    // ---------------------------------------------------------------- who is on it

    /** The bridge whose deck is under these feet, or null. */
    private static Bridge under(LivingEntity e) {
        for (Bridge b : BRIDGES) if (b.high > b.low && b.box.contains(e.position()) && onBoards(b, e)) return b;
        return null;
    }

    private static boolean onBoards(Bridge b, LivingEntity e) {
        int i = Mth.floor(b.along(e.position()) + 0.5);
        return i >= 0 && i < b.deck.length && Math.abs(e.getY() - b.deck[i]) < 0.8
                && Math.abs(b.across(e.position())) < (b.high - b.low) / 2 + 1.2;
    }

    private static void walkers(Bridge b) {
        for (LivingEntity e : world.getEntitiesOfClass(LivingEntity.class, b.box.inflate(0, 1, 0), e -> !e.isSpectator() && !e.isPassenger())) {
            Walker w = WALKERS.computeIfAbsent(e.getId(), id -> new Walker());
            boolean known = ticks - w.seen <= 2;
            boolean on = e.onGround() && onBoards(b, e);
            if (on) {
                float where = (float) b.along(e.position()), across = (float) b.across(e.position());
                // A player weighs 1; a goblin about half, a warg two, giants up to four.
                float weight = Mth.clamp((float) Math.sqrt(e.getBbWidth() * e.getBbWidth() * e.getBbHeight() / 0.648F), 0.35F, 4F);
                float soft = e.isCrouching() ? 0.35F : 1F;
                b.sim.load(where, 0.017F * weight, 0, 0.45F * across * weight);
                if (known && !w.onDeck) {
                    float hit = Mth.clamp(w.fall, 0.1F, 0.9F);
                    b.sim.load(where, 0.22F * hit * weight * soft, 0.02F * across * hit, 1.6F * across * hit * weight);
                    if (hit > 0.3F) world.playLocalSound(e.getX(), e.getY(), e.getZ(), SoundEvents.LADDER_STEP, SoundSource.BLOCKS,
                            0.5F * soft, 0.55F + world.random.nextFloat() * 0.15F, false);
                } else if (known) {
                    double dx = e.getX() - w.x, dz = e.getZ() - w.z;
                    w.walked += Math.sqrt(dx * dx + dz * dz);
                    float stride = e.isSprinting() ? 1.5F : 1.05F;
                    if (w.walked > stride) {
                        w.walked %= stride;
                        w.foot = -w.foot;
                        float step = (e.isSprinting() ? 0.055F : 0.03F) * weight * soft;
                        b.sim.load(where, step, w.foot * step * 0.35F, w.foot * step * 28F);
                    }
                }
            }
            if (on || b.box.contains(e.position())) {
                w.fall = (float) Math.max(0, w.y - e.getY());
                w.x = e.getX();
                w.y = e.getY();
                w.z = e.getZ();
                w.onDeck = on;
                w.seen = ticks;
            }
        }
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || BRIDGES.isEmpty() || world == null) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        float partial = mc.isPaused() ? 1F : mc.getTimer().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        BlockRenderDispatcher blocks = mc.getBlockRenderer();
        TextureAtlasSprite rope = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ProjectZero.id("block/rope_rail_rope"));
        RandomSource rnd = RandomSource.create();
        // The view is already on the model-view stack at this stage: positions are relative to the camera.
        PoseStack pose = new PoseStack();
        VertexConsumer out = buffers.getBuffer(RenderType.cutout());
        for (Bridge b : BRIDGES) {
            if (!event.getFrustum().isVisible(b.box)) continue;
            b.pose(partial, cam);
            for (Map.Entry<BlockPos, BlockState> e : b.blocks.entrySet()) {
                BlockPos p = e.getKey();
                // The live state's model is the bare part: planks, or a stake without rope. A span has no model.
                BlockState s = e.getValue().setValue(RopeRailBlock.LIVE, true);
                boolean rail = s.getBlock() instanceof RopeRailBlock;
                if (rail && !s.getValue(RopeRailBlock.POST)) continue;
                pose.pushPose();
                if (!rail || b.onDeck(p)) pose.mulPose(b.frames[b.column(p)]);
                pose.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
                blocks.getModelRenderer().tesselateBlock(world, blocks.getBlockModel(s), s, p, pose, out, false, rnd, s.getSeed(p),
                        OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            for (Rope r : b.ropes) r.draw(b, cam, partial, out, rope);
        }
        buffers.endBatch(RenderType.cutout());
    }

    /** Everyone on the deck is drawn riding it, so feet stay on the boards. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (BRIDGES.isEmpty()) return;
        LivingEntity e = event.getEntity();
        Bridge b = e.onGround() ? under(e) : null;
        if (b == null) return;
        int i = Mth.floor(b.along(e.position()) + 0.5);
        float lean = b.sim.lean(i, event.getPartialTick()) * Mth.DEG_TO_RAD;
        float side = b.sim.side(i, event.getPartialTick());
        float down = b.sim.dip(i, event.getPartialTick()) - (float) Math.sin(lean) * (float) b.across(e.position());
        event.getPoseStack().translate(b.axis == Direction.Axis.X ? 0 : side, down, b.axis == Direction.Axis.X ? side : 0);
    }

    /** The view tilts a little with the deck you stand on. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        double amount = ClientConfig.ROPE_BRIDGE_CAMERA.get();
        Minecraft mc = Minecraft.getInstance();
        if (BRIDGES.isEmpty() || amount <= 0 || mc.player == null || !mc.options.getCameraType().isFirstPerson()) return;
        Bridge b = under(mc.player);
        if (b == null) return;
        float partial = (float) event.getPartialTick();
        int i = Mth.floor(b.along(mc.player.position()) + 0.5);
        // Lean is measured around the way the bridge runs: seen from along it that is a roll, from the side a pitch.
        float yaw = event.getYaw() * Mth.DEG_TO_RAD;
        float forward = b.axis == Direction.Axis.X ? -Mth.sin(yaw) : Mth.cos(yaw);
        float sideways = b.axis == Direction.Axis.X ? Mth.cos(yaw) : Mth.sin(yaw);
        float lean = b.sim.lean(i, partial) * (float) amount;
        if (b.axis == Direction.Axis.Z) lean = -lean;
        event.setRoll(event.getRoll() + lean * forward);
        event.setPitch(event.getPitch() + lean * sideways * 0.5F);
    }
}
