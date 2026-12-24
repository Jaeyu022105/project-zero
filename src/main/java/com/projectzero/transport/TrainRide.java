package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.transport.block.TrainPartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The journey between two stations (DESIGN-DOCUMENT §16f, "the ride").
 *
 * <p>At departure the passengers fade out of the station and into a copy of the same train, built block for
 * block from the origin's station template in the {@code projectzero:rail_journey} dimension. The train
 * stands still; the world moves: ground tiles, sleepers, trees, telegraph poles, farmhouses and hills are
 * block displays that glide past the windows at line speed (one client-side interpolation each, so the motion
 * is smooth and costs one packet per object). Passengers may get up, walk the cars and sit down again. Near the
 * end the screen fades and they are set down in their seats at the destination, which has been generating in
 * the background the whole ride (region ticket from {@link TrainService#preloadDestination}).
 */
final class TrainRide {
    private TrainRide() {}

    static final ResourceKey<Level> JOURNEY = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(ProjectZero.MOD_ID, "rail_journey"));

    private static final int SLOT_SPACING = 4096;
    private static final int BASE_Y = 100;
    /** Line speed, blocks per tick (14 blocks a second). */
    private static final double SPEED = 0.7;
    /** Scenery appears this far ahead of the train centre and disappears this far behind. */
    private static final double VIEW = 112.0;
    private static final int BOARD_DELAY = 28;
    private static final int ARRIVE_FADE = 30;
    /** Displays only start moving a couple of ticks after they spawn, so the client sees both states. */
    private static final int ARM_DELAY = 2;
    private static final int MIN_RIDE_TICKS = 20 * 45, MAX_RIDE_TICKS = 20 * 120;

    private static final TicketType<ChunkPos> JOURNEY_TICKET =
            TicketType.create("pz_train_journey", Comparator.comparingLong(ChunkPos::toLong));

    private static final List<Session> SESSIONS = new ArrayList<>();
    /** Where to put a passenger who logged out mid-ride when they come back. */
    private static final Map<UUID, Rescue> RESCUE = new HashMap<>();
    private static int nextSlot = 0;

    private record Rescue(ResourceKey<Level> level, BlockPos pos) {}

    /** One scenery object: one or more displays sharing a path. */
    private static final class Prop {
        final List<Display.BlockDisplay> parts = new ArrayList<>();
        final List<float[]> offsets = new ArrayList<>();   // x, y, z of each part relative to the prop's track x
        final double startRelX;
        final long armAt;
        final long dieAt;

        Prop(double startRelX, long armAt, long dieAt) {
            this.startRelX = startRelX;
            this.armAt = armAt;
            this.dieAt = dieAt;
        }
    }

    /** A row of scenery: spawns a prop every {@code spacing} blocks of travel (with jitter). */
    private static final class Lane {
        final String kind;
        final double z;
        final double spacing;
        final double jitter;
        double nextAt;

        Lane(String kind, double z, double spacing, double jitter) {
            this.kind = kind;
            this.z = z;
            this.spacing = spacing;
            this.jitter = jitter;
        }
    }

    private static final class Session {
        final ServerLevel home;
        final ServerLevel journey;
        final TrainSavedData.TrainLink dest;
        final List<TrainService.PendingPassenger> riders;
        final StationTemplate tpl;
        /** The live station's boarding track this train left from (null: the older looks with a parked train). */
        final @Nullable StationTemplate.Track track;
        final int slot;
        final BlockPos origin;          // journey position of template local (centreX, 0, trackZ)
        final int minX, maxX, centreX, trackZ;
        final long boardAt, rideStart, fadeAt, endAt;
        final RandomSource rng;
        final List<BlockPos> placed = new ArrayList<>();
        final List<Prop> props = new ArrayList<>();
        final List<Lane> lanes = new ArrayList<>();
        final List<Display.BlockDisplay> statics = new ArrayList<>();
        boolean boarded, faded;
        @Nullable TrainCrewLive people;
        @Nullable TicketCheck tickets;

        Session(ServerLevel home, ServerLevel journey, TrainSavedData.TrainLink dest,
                List<TrainService.PendingPassenger> riders, StationTemplate tpl,
                @Nullable StationTemplate.Track track, int slot,
                int minX, int maxX, long now, int rideTicks) {
            this.home = home;
            this.journey = journey;
            this.dest = dest;
            this.riders = new ArrayList<>(riders);
            this.tpl = tpl;
            this.track = track;
            this.slot = slot;
            this.minX = minX;
            this.maxX = maxX;
            this.centreX = (minX + maxX) / 2;
            this.trackZ = track != null ? track.z : tpl.trackZ();
            this.origin = new BlockPos(slot * SLOT_SPACING, BASE_Y, 0);
            this.boardAt = now + BOARD_DELAY;
            this.rideStart = boardAt;
            this.endAt = boardAt + rideTicks;
            this.fadeAt = endAt - ARRIVE_FADE;
            this.rng = RandomSource.create(now ^ ((long) slot * 7919L));
        }

        BlockPos world(int lx, int ly, int lz) {
            return origin.offset(lx - centreX, ly, lz - trackZ);
        }

        /** The train's block at template-local (x, y, z): from the consist on live stations. */
        @Nullable BlockState trainState(int x, int y, int z) {
            if (track != null) return track.cells().get(BlockPos.asLong(x, y, z));
            return tpl.localState(x, y, z);
        }

        double travelled(long now) {
            return Math.max(0, now - rideStart) * SPEED;
        }
    }

    // ------------------------------------------------------------------ start

    /** Starts the ride; false when the journey dimension is missing (the caller falls back to the old fade). */
    static boolean start(ServerLevel home, @Nullable TrainStationLayout.LotGeom originLot,
                         TrainSavedData.TrainLink dest, List<TrainService.PendingPassenger> riders) {
        return start(home, originLot, "up", dest, riders);
    }

    static boolean start(ServerLevel home, @Nullable TrainStationLayout.LotGeom originLot, String direction,
                         TrainSavedData.TrainLink dest, List<TrainService.PendingPassenger> riders) {
        MinecraftServer server = home.getServer();
        ServerLevel journey = server.getLevel(JOURNEY);
        if (journey == null) return false;
        StationTemplate tpl = originLot != null ? StationTemplate.forGeom(originLot) : null;
        if (tpl == null) {
            tpl = StationTemplate.get(originLot != null && originLot.fullStation()
                    ? StationTemplate.STATION_OLD : StationTemplate.HALT_OLD);
        }
        if (tpl == null) return false;
        // The train is wherever its floor/frame runs along the sides of the track bed (buffer stops only
        // sit in the middle rows, so they are left out).
        StationTemplate.Track track = null;
        if (tpl.live()) {
            track = tpl.boardTrack(direction);
            if (track == null) track = tpl.boardTrack("up".equals(direction) ? "down" : "up");
            if (track == null) return false;
        }
        final StationTemplate.Track tr = track;
        final StationTemplate tp = tpl;
        java.util.function.IntFunction<BlockState[]> probe = x -> new BlockState[]{
                tr != null ? tr.cells().get(BlockPos.asLong(x, 0, tr.z)) : tp.localState(x, 0, tp.trackZ()),
                tr != null ? tr.cells().get(BlockPos.asLong(x, 0, tr.z + 4)) : tp.localState(x, 0, tp.trackZ() + 4)};
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        for (int x = -8; x < tpl.width + 8; x++) {
            BlockState[] ab = probe.apply(x);
            BlockState a = ab[0];
            BlockState b = ab[1];
            if ((a != null && !a.isAir()) || (b != null && !b.isAir())) {
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
            }
        }
        if (minX > maxX) return false;

        int slot = freeSlot();
        int rideTicks = (int) Math.max(MIN_RIDE_TICKS, Math.min(MAX_RIDE_TICKS, dest.distanceBlocks() * 0.5));
        Session s = new Session(home, journey, dest, riders, tpl, track, slot, minX, maxX, home.getGameTime(), rideTicks);
        try {
            journey.getChunkSource().addRegionTicket(JOURNEY_TICKET, new ChunkPos(s.origin), 4, new ChunkPos(s.origin));
            buildCarriage(s);
            setupLanes(s);
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.error("Train ride setup failed, falling back to the fade", e);
            cleanup(s);
            return false;
        }
        for (TrainService.PendingPassenger r : riders) {
            ServerPlayer sp = server.getPlayerList().getPlayer(r.playerId());
            if (sp != null) {
                ModNetwork.sendToPlayer(sp, new TrainFadePacket(dest.destTownName(), "All aboard", TrainRules.FADE_TICKS));
            }
        }
        SESSIONS.add(s);
        return true;
    }

    private static int freeSlot() {
        for (int i = 0; i < 64; i++) {
            int cand = (nextSlot + i) % 64;
            boolean used = false;
            for (Session s : SESSIONS) used |= s.slot == cand;
            if (!used) {
                nextSlot = cand + 1;
                return cand;
            }
        }
        return nextSlot++ % 64;
    }

    // ------------------------------------------------------------------ the carriage and the ground under it

    private static void place(Session s, BlockPos p, BlockState st) {
        s.journey.setBlock(p, st, 2 | 16);
        s.placed.add(p);
    }

    private static void buildCarriage(Session s) {
        StationTemplate t = s.tpl;
        int zt = s.trackZ;
        // Gravel is a falling block: over the void it dropped out of the bed as soon as it was placed, the rails
        // popped off with it and the ride showed sky under the sleepers (owner playtest 2026-12-19). A barrier
        // course under the whole bed holds it up.
        for (int x = (int) -VIEW; x <= (int) VIEW; x++) {
            for (int z = -2; z <= 6; z++) place(s, s.origin.offset(x, -3, z), Blocks.BARRIER.defaultBlockState());
        }
        // track bed and a walkable (invisible) floor around the train so nobody steps into the void
        for (int x = -48; x <= 48; x++) {
            for (int z = -20; z <= 26; z++) {
                BlockPos p = s.origin.offset(x, -2, z);
                boolean bed = z >= -2 && z <= 6;
                place(s, p, bed ? Blocks.GRAVEL.defaultBlockState() : Blocks.BARRIER.defaultBlockState());
            }
        }
        for (int x = (int) -VIEW; x <= (int) VIEW; x++) {
            if (Math.abs(x) > 48) {
                for (int z = -2; z <= 6; z++) place(s, s.origin.offset(x, -2, z), Blocks.GRAVEL.defaultBlockState());
            }
            for (int z : new int[]{1, 3}) {
                place(s, s.origin.offset(x, -1, z), Blocks.RAIL.defaultBlockState());
            }
        }
        // the train itself, copied from the station template: solids first, then attached blocks
        for (int pass = 0; pass < 2; pass++) {
            for (int y = -1; y < t.yMin + t.height; y++) {
                for (int z = zt; z <= zt + 4; z++) {
                    for (int x = s.minX; x <= s.maxX; x++) {
                        BlockState st = s.trainState(x, y, z);
                        if (st == null || st.isAir() || st.is(Blocks.RAIL)) continue;
                        boolean attached = !st.canOcclude();
                        if ((pass == 1) != attached) continue;
                        // keep doors shut on the move; the platform-side sliding doors close as it leaves
                        if (st.hasProperty(net.minecraft.world.level.block.DoorBlock.OPEN)) {
                            st = st.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, false);
                        }
                        place(s, s.world(x, y, z), st);
                    }
                }
            }
        }
        // static far ground that reaches to the horizon (far ground barely moves anyway), as a grid of 100x100
        // tiles: one 800x370 display went missing in game and the hills on it looked like floating slabs
        for (int tx = -400; tx < 400; tx += 100) {
            for (int tz = -500; tz < -130; tz += 100) {
                s.statics.add(spawnStatic(s, Blocks.GRASS_BLOCK.defaultBlockState(), tx, -2.03, tz, 100.02f, 1, 100.02f));
            }
            for (int tz = 135; tz < 505; tz += 100) {
                s.statics.add(spawnStatic(s, Blocks.GRASS_BLOCK.defaultBlockState(), tx, -2.03, tz, 100.02f, 1, 100.02f));
            }
        }
    }

    private static Display.BlockDisplay spawnStatic(Session s, BlockState st, double x, double y, double z,
                                                    float sx, float sy, float sz) {
        Display.BlockDisplay d = newDisplay(s, st, (float) x, (float) (y + 0.0), (float) z, sx, sy, sz);
        s.journey.addFreshEntity(d);
        return d;
    }

    // ------------------------------------------------------------------ scenery

    private static void setupLanes(Session s) {
        // ground tiles, 6 rows each side, 16 long, laid edge to edge (no jitter, so no gaps)
        for (int k = 0; k < 6; k++) {
            s.lanes.add(new Lane("ground", -2 - 8 * (k + 1), 16, 0));
            s.lanes.add(new Lane("ground", 7 + 8 * k, 16, 0));
        }
        // wider moving rows out to the far ground, so houses and hills always stand on ground that travels with
        // them (they used to stand on the static strip, or on nothing where it failed to show)
        for (int k = 0; k < 5; k++) {
            s.lanes.add(new Lane("far_ground", -50 - 16 * (k + 1), 32, 0));
            s.lanes.add(new Lane("far_ground", 55 + 16 * k, 32, 0));
        }
        s.lanes.add(new Lane("sleeper", -0.2, 2, 0));
        s.lanes.add(new Lane("pole", -4.5, 14, 0));
        s.lanes.add(new Lane("tree", -9, 9, 5));
        s.lanes.add(new Lane("tree", -24, 13, 7));
        s.lanes.add(new Lane("tree", 12, 10, 5));
        s.lanes.add(new Lane("tree", 30, 14, 8));
        s.lanes.add(new Lane("house", -38, 90, 45));
        s.lanes.add(new Lane("house", 44, 110, 50));
        s.lanes.add(new Lane("hill", -70, 48, 20));
        s.lanes.add(new Lane("hill", 74, 52, 20));
        long now = s.home.getGameTime();
        for (Lane l : s.lanes) {
            // pre-fill the whole view so the window isn't empty at the start; the next prop then follows the
            // front-most one at exactly one spacing (ground tiles stay edge to edge)
            double first = -VIEW + s.rng.nextDouble() * Math.min(l.spacing, 8);
            double x = first;
            while (x < VIEW) {
                spawnProp(s, l, x, now);
                x += l.spacing + (l.jitter > 0 ? (s.rng.nextDouble() * 2 - 1) * l.jitter : 0);
            }
            l.nextAt = l.spacing - (first + VIEW);
        }
    }

    private static void spawnProp(Session s, Lane l, double relX, long now) {
        double dist = VIEW - relX;
        if (dist <= 0) return;
        long life = (long) Math.ceil(dist / SPEED);
        Prop p = new Prop(relX, now + ARM_DELAY, now + ARM_DELAY + life);
        RandomSource r = s.rng;
        double z = l.z + (l.jitter > 0 && !l.kind.equals("pole") && !l.kind.equals("sleeper") ? (r.nextDouble() * 2 - 1) * 3 : 0);
        switch (l.kind) {
            case "ground" -> {
                BlockState g = pick(r, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK,
                        Blocks.MOSS_BLOCK, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT);
                part(s, p, g, 0, -2, (float) z, 16.02f, 1, 8.02f);
                if (r.nextFloat() < 0.35f) {   // tufts and flowers
                    BlockState f = pick(r, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.DANDELION,
                            Blocks.POPPY, Blocks.OXEYE_DAISY);
                    part(s, p, f, r.nextInt(14), -1, (float) z + r.nextInt(7), 1, 1, 1);
                }
            }
            case "far_ground" -> {
                BlockState g = pick(r, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK,
                        Blocks.PODZOL);
                part(s, p, g, 0, -2, (float) z, 32.02f, 1, 16.02f);
            }
            case "sleeper" -> part(s, p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 0, -0.99f, -0.2f, 0.8f, 0.06f, 5.4f);
            case "pole" -> {
                part(s, p, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), 0, -1, (float) z, 0.28f, 7.5f, 0.28f);
                part(s, p, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), -0.05f, 5.8f, (float) z - 1.0f, 0.38f, 0.22f, 2.3f);
            }
            case "tree" -> {
                int kind = r.nextInt(3);
                BlockState log = kind == 0 ? Blocks.OAK_LOG.defaultBlockState()
                        : kind == 1 ? Blocks.BIRCH_LOG.defaultBlockState() : Blocks.SPRUCE_LOG.defaultBlockState();
                BlockState leaves = kind == 0 ? Blocks.OAK_LEAVES.defaultBlockState()
                        : kind == 1 ? Blocks.BIRCH_LEAVES.defaultBlockState() : Blocks.SPRUCE_LEAVES.defaultBlockState();
                float h = 3.5f + r.nextFloat() * 3f;
                float w = kind == 2 ? 2.6f : 3.4f + r.nextFloat() * 1.6f;
                part(s, p, log, -0.4f, -1, (float) z - 0.4f, 0.8f, h, 0.8f);
                part(s, p, leaves, -w / 2, -1 + h - 1.2f, (float) z - w / 2, w, kind == 2 ? 4.2f : 2.8f, w);
                if (kind == 2) part(s, p, leaves, -w / 3, -1 + h + 2.9f, (float) z - w / 3, w * 2 / 3, 1.6f, w * 2 / 3);
            }
            case "house" -> {
                BlockState wall = pick(r, Blocks.SPRUCE_PLANKS, Blocks.WHITE_TERRACOTTA, Blocks.STRIPPED_OAK_LOG, Blocks.BRICKS);
                BlockState roof = pick(r, Blocks.DARK_OAK_PLANKS, Blocks.DEEPSLATE_TILES, Blocks.MUD_BRICKS);
                part(s, p, wall, -3, -1, (float) z - 2.5f, 6, 3.6f, 5);
                part(s, p, roof, -3.4f, 2.6f, (float) z - 2.9f, 6.8f, 1.1f, 5.8f);
                part(s, p, roof, -2.6f, 3.7f, (float) z - 1.6f, 5.2f, 0.9f, 3.2f);
                part(s, p, Blocks.BRICKS.defaultBlockState(), 1.4f, 3.5f, (float) z - 0.4f, 0.7f, 1.8f, 0.7f);
                part(s, p, Blocks.SPRUCE_FENCE.defaultBlockState(), -5, -1, (float) z + 3.5f, 1, 1, 1);
                part(s, p, Blocks.SPRUCE_FENCE.defaultBlockState(), 4, -1, (float) z + 3.5f, 1, 1, 1);
            }
            case "hill" -> {
                float hw = 22 + r.nextFloat() * 18;
                float hh = 5 + r.nextFloat() * 10;
                float hd = 14 + r.nextFloat() * 10;
                part(s, p, Blocks.GRASS_BLOCK.defaultBlockState(), -hw / 2, -2, (float) z - hd / 2, hw, hh, hd);
                part(s, p, Blocks.GRASS_BLOCK.defaultBlockState(), -hw / 3, -2 + hh, (float) z - hd / 3, hw * 2 / 3, hh / 3, hd * 2 / 3);
            }
            default -> { }
        }
        for (Display.BlockDisplay d : p.parts) s.journey.addFreshEntity(d);
        s.props.add(p);
    }

    private static BlockState pick(RandomSource r, net.minecraft.world.level.block.Block... options) {
        return options[r.nextInt(options.length)].defaultBlockState();
    }

    /** Adds one display of a prop at its start position (relative to the train centre). */
    private static void part(Session s, Prop p, BlockState st, float ox, float oy, float oz, float sx, float sy, float sz) {
        float x = (float) (p.startRelX + ox);
        p.parts.add(newDisplay(s, st, x, oy, oz, sx, sy, sz));
        p.offsets.add(new float[]{ox, oy, oz, sx, sy, sz});
    }

    /**
     * Every display sits on one anchor above the train roof (full sky light, always near the passengers so it
     * is tracked and lit) and is placed by its transformation's translation instead of its position.
     */
    private static Vec anchor(Session s) {
        return new Vec(s.origin.getX() + 0.5, s.origin.getY() + 12.0, s.origin.getZ() + 2.5);
    }

    private record Vec(double x, double y, double z) {}

    private static Display.BlockDisplay newDisplay(Session s, BlockState st, float relX, float y, float z,
                                                   float sx, float sy, float sz) {
        Vec a = anchor(s);
        return display(s.journey, a.x(), a.y(), a.z(), st,
                (float) (s.origin.getX() + relX - a.x()), (float) (s.origin.getY() + y - a.y()),
                (float) (s.origin.getZ() + z - a.z()), sx, sy, sz);
    }

    /** A block display standing at (ax, ay, az) and drawn {@code tx, ty, tz} away from there; not added to the level yet. */
    static Display.BlockDisplay display(ServerLevel level, double ax, double ay, double az, BlockState st,
                                        float tx, float ty, float tz, float sx, float sy, float sz) {
        Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(level);
        d.moveTo(ax, ay, az, 0.0F, 0.0F);
        CompoundTag tag = d.saveWithoutId(new CompoundTag());
        tag.put("block_state", NbtUtils.writeBlockState(st));
        tag.put("transformation", transformation(tx, ty, tz, sx, sy, sz));
        tag.putInt("interpolation_duration", 0);
        tag.putFloat("view_range", 4.0F);
        d.load(tag);
        return d;
    }

    private static CompoundTag transformation(float tx, float ty, float tz, float sx, float sy, float sz) {
        CompoundTag t = new CompoundTag();
        t.put("left_rotation", floats(0, 0, 0, 1));
        t.put("right_rotation", floats(0, 0, 0, 1));
        t.put("translation", floats(tx, ty, tz));
        t.put("scale", floats(sx, sy, sz));
        return t;
    }

    private static ListTag floats(float... v) {
        ListTag l = new ListTag();
        for (float f : v) l.add(FloatTag.valueOf(f));
        return l;
    }

    /** Sends a prop on its way: one interpolation from where it stands to the far end of the view. */
    private static void arm(Session s, Prop p, long now) {
        Vec a = anchor(s);
        double relNow = p.startRelX;
        int dur = (int) Math.max(1, p.dieAt - now);
        double endRel = relNow + dur * SPEED;
        for (int i = 0; i < p.parts.size(); i++) {
            Display.BlockDisplay d = p.parts.get(i);
            float[] o = p.offsets.get(i);
            glide(d, (float) (s.origin.getX() + endRel + o[0] - a.x()), (float) (s.origin.getY() + o[1] - a.y()),
                    (float) (s.origin.getZ() + o[2] - a.z()), o[3], o[4], o[5], dur);
        }
    }

    /** Sends a display to a new place relative to its anchor, moved smoothly by the client over {@code dur} ticks. */
    static void glide(Display.BlockDisplay d, float tx, float ty, float tz, float sx, float sy, float sz, int dur) {
        CompoundTag tag = d.saveWithoutId(new CompoundTag());
        tag.put("transformation", transformation(tx, ty, tz, sx, sy, sz));
        tag.putInt("interpolation_duration", dur);
        tag.putInt("start_interpolation", 0);
        d.load(tag);
    }

    // ------------------------------------------------------------------ tick

    static void tick(MinecraftServer server) {
        if (SESSIONS.isEmpty()) return;
        Iterator<Session> it = SESSIONS.iterator();
        while (it.hasNext()) {
            Session s = it.next();
            try {
                if (tickSession(server, s)) {
                    cleanup(s);
                    it.remove();
                }
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.error("Train ride failed; sending passengers on", e);
                TrainService.queueArrival(s.home, s.dest, s.riders, 1);
                cleanup(s);
                it.remove();
            }
        }
    }

    /** True when the session is over. */
    private static boolean tickSession(MinecraftServer server, Session s) {
        long now = s.home.getGameTime();
        if (!s.boarded) {
            if (now < s.boardAt) return false;
            board(server, s);
            peopleAboard(s);
            s.boarded = true;
        }
        // scenery: arm new props, retire old ones, spawn new ones at the front
        Iterator<Prop> pit = s.props.iterator();
        while (pit.hasNext()) {
            Prop p = pit.next();
            if (now >= p.dieAt) {
                for (Display.BlockDisplay d : p.parts) d.discard();
                pit.remove();
            } else if (now == p.armAt) {
                arm(s, p, now);
            }
        }
        if (now < s.fadeAt) {
            double travelled = s.travelled(now);
            for (Lane l : s.lanes) {
                while (travelled >= l.nextAt) {
                    double over = travelled - l.nextAt;
                    spawnProp(s, l, -VIEW + over, now);
                    l.nextAt += l.spacing + (l.jitter > 0 ? (s.rng.nextDouble() * 2 - 1) * l.jitter : 0);
                }
            }
        }
        if (s.people != null) {
            s.people.walk(now - s.boardAt);
            if (now % 40 == 0) s.people.keepAboard();
        }
        // the clack of the rail joints, and keeping everyone aboard
        boolean clack = (now - s.rideStart) % 26 == 0 || (now - s.rideStart) % 26 == 5;
        for (TrainService.PendingPassenger r : s.riders) {
            ServerPlayer sp = server.getPlayerList().getPlayer(r.playerId());
            if (sp == null || sp.level() != s.journey) continue;
            if (clack && now < s.fadeAt) {
                s.journey.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.AMBIENT,
                        0.25F, 0.6F);
            }
            if (s.tickets != null && sp.getVehicle() instanceof TrainSeatEntity) {
                s.tickets.tick(sp, r.seatNumber() - 1, (int) (now - s.boardAt), s.dest.destTownName());
            }
            BlockPos aisle = s.world(s.centreX, 1, s.trackZ + 2);
            if (sp.getY() < s.origin.getY() - 4 || sp.blockPosition().distSqr(aisle) > 34 * 34) {
                sp.teleportTo(s.journey, aisle.getX() + 0.5, aisle.getY(), aisle.getZ() + 0.5, sp.getYRot(), sp.getXRot());
            }
        }
        if (!s.faded && now >= s.fadeAt) {
            s.faded = true;
            for (TrainService.PendingPassenger r : s.riders) {
                ServerPlayer sp = server.getPlayerList().getPlayer(r.playerId());
                if (sp != null) {
                    ModNetwork.sendToPlayer(sp, new TrainFadePacket(s.dest.destTownName(), "Arriving", TrainRules.FADE_TICKS));
                }
            }
        }
        if (now >= s.endAt) {
            TrainService.queueArrival(s.home, s.dest, s.riders, 0);
            return true;
        }
        return false;
    }

    private static void board(MinecraftServer server, Session s) {
        List<StationTemplate.Seat> seats = s.track != null ? s.track.seats() : s.tpl.seats;
        for (TrainService.PendingPassenger r : s.riders) {
            ServerPlayer sp = server.getPlayerList().getPlayer(r.playerId());
            if (sp == null || sp.isRemoved()) continue;
            if (sp.getVehicle() != null) sp.stopRiding();
            StationTemplate.Seat seat = seats.isEmpty() ? null : seats.get(Math.floorMod(r.seatNumber() - 1, seats.size()));
            BlockPos at = seat != null ? s.world(seat.x(), seat.y(), seat.z()) : s.world(s.centreX, 1, s.trackZ + 2);
            float yaw = seat != null ? seat.look().toYRot() : Direction.WEST.toYRot();
            sp.teleportTo(s.journey, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, yaw, 0.0F);
            if (seat != null) {
                TrainSeatEntity e = TrainSeatEntity.createAt(s.journey, at, yaw, s.dest.destTownId(), r.seatNumber());
                s.journey.addFreshEntity(e);
                sp.startRiding(e, true);
            }
            s.journey.playSound(null, at, SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.6F, 0.8F);
        }
    }

    /** The passengers and the conductor of the train they left on (only the live trains have a consist to seat them in). */
    private static void peopleAboard(Session s) {
        TrainConsist c = s.track != null ? s.track.consist() : null;
        if (c == null || c.seats.isEmpty()) return;
        java.util.Set<Integer> taken = new java.util.TreeSet<>();
        for (TrainService.PendingPassenger r : s.riders) taken.add(Math.floorMod(r.seatNumber() - 1, c.seats.size()));
        int[] head = s.track.local(0, 0, 0);
        s.people = new TrainCrewLive(s.journey, c, TrainService.crewOf(s.riders, s.journey), taken,
                s.track.west ? Direction.WEST : Direction.EAST, s.world(head[0], head[1], head[2]), "ride", s.dest.destTownName());
        s.tickets = new TicketCheck(s.people.crew(), c);
    }

    private static void cleanup(Session s) {
        if (s.people != null) s.people.discard();
        for (Prop p : s.props) for (Display.BlockDisplay d : p.parts) d.discard();
        s.props.clear();
        for (Display.BlockDisplay d : s.statics) d.discard();
        s.statics.clear();
        for (Entity e : s.journey.getEntitiesOfClass(TrainSeatEntity.class,
                new net.minecraft.world.phys.AABB(s.origin).inflate(64))) {
            if (e.getPassengers().isEmpty()) e.discard();
        }
        for (int i = s.placed.size() - 1; i >= 0; i--) {
            s.journey.setBlock(s.placed.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        s.placed.clear();
        s.journey.getChunkSource().removeRegionTicket(JOURNEY_TICKET, new ChunkPos(s.origin), 4, new ChunkPos(s.origin));
    }

    // ------------------------------------------------------------------ seats, logout and rescue

    /** Right-clicking a seat aboard a moving train sits you back down. */
    static boolean trySit(ServerPlayer player, BlockPos pos) {
        if (player.level().dimension() != JOURNEY || player.getVehicle() != null) return false;
        BlockState st = player.level().getBlockState(pos);
        boolean seatBlock = st.getBlock() instanceof StairBlock
                || (st.getBlock() instanceof TrainPartBlock tp && tp.kind() == TrainPartBlock.Kind.SEAT);
        if (!seatBlock || !player.level().getBlockState(pos.above()).isAir()) return false;
        if (TrainPersonEntity.seatTaken(player.level(), pos)) return false;
        float yaw = st.hasProperty(TrainPartBlock.FACING) ? st.getValue(TrainPartBlock.FACING).toYRot() : player.getYRot();
        if (st.getBlock() instanceof StairBlock) yaw = st.getValue(StairBlock.FACING).getOpposite().toYRot();
        TrainSeatEntity e = TrainSeatEntity.createAt(player.level(), pos, yaw, "", 1);
        player.level().addFreshEntity(e);
        player.startRiding(e, true);
        return true;
    }

    static void onLogout(ServerPlayer player) {
        for (Session s : SESSIONS) {
            if (s.riders.removeIf(r -> r.playerId().equals(player.getUUID()))) {
                BlockPos p = TrainStationLayout.platformArrivalPos(s.dest.destLot());
                RESCUE.put(player.getUUID(), new Rescue(s.home.dimension(), p));
            }
        }
    }

    /** A passenger who comes back while standing in the journey world is put down at their destination. */
    static void onLogin(ServerPlayer player) {
        if (player.level().dimension() != JOURNEY || FlightRide.onLogin(player)) return;
        for (Session s : SESSIONS) {
            if (s.riders.stream().anyMatch(r -> r.playerId().equals(player.getUUID()))) return;
        }
        Rescue r = RESCUE.remove(player.getUUID());
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel to = r != null ? server.getLevel(r.level()) : null;
        if (to == null) to = server.overworld();
        BlockPos p = r != null ? r.pos() : to.getSharedSpawnPos();
        player.teleportTo(to, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, player.getYRot(), player.getXRot());
    }

    static boolean isJourney(Level level) {
        return level.dimension() == JOURNEY;
    }

    static void clear() {
        SESSIONS.clear();
        RESCUE.clear();
    }
}
