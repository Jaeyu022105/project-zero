package com.projectzero.transport;

import com.projectzero.registry.ModBlocks;
import com.projectzero.transport.block.TrainControlsBlock;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where everyone aboard a moving train is (DESIGN-DOCUMENT §16f): in a seat, or on their feet somewhere in the cars.
 * A walker stays a passenger of the train, so the ride carries them; only their place in the train changes.
 *
 * <p>The walker's own client works out the steps (like vanilla walking) and reports them; the server checks each one
 * against the train's walls and a walking pace, and puts the player back where it last agreed when one does not fit.
 * The places reach every client as one synced string.
 */
public final class TrainRiders {
    /** Feet above a seat cell's bottom for someone sitting in it, before the rider's own seat offset. */
    static final double SEAT_Y = 0.43;
    /** Fastest a walker may go, blocks a tick (sprinting, with a little room for a late packet). */
    private static final double PACE = 0.42;
    private static final double REACH = 5.0;

    public static final class Place {
        /** The seat they booked: the conductor looks for them there. */
        public int home;
        /** Consist seat they sit in, or -1 on their feet at (x, y, z) in the consist's frame. */
        public int seat;
        public double x, y, z;
        /** Goes up each time the server puts them somewhere; the walker's client then takes the server's word. */
        public int rev;
        // server: how far they may still go, when they last reported, last shift press, blocks since a footstep
        private double budget;
        private long reportedAt, sneakAt = Long.MIN_VALUE / 2;
        private double sinceStep;
        // client: what is drawn for other people's walkers (eased between reports), and their last turn
        double sx, sy, sz, turn = Double.NaN;
        boolean shown;
        /** Client: how hard their legs swing. */
        public float swing;

        public boolean standing() {
            return seat < 0;
        }
    }

    /** Client hook: the local player's own walking, and the look of anyone who walks. Set by the client. */
    public interface ClientHook {
        /** Consist point the local player's feet are at after this tick's step, or null for anyone else. */
        double @Nullable [] walk(WalkableTrain train, Entity rider, Place place);

        /** After a rider was put in place; {@code turned}: degrees the train turned under them, (dx, dz): their own steps. */
        void placed(WalkableTrain train, Entity rider, Place place, float turned, double dx, double dz);
    }

    public static @Nullable ClientHook client;
    /** Client, while a passenger is drawn: whether this one is on their feet (the game only asks the vehicle). */
    public static boolean drawnStanding;

    private final Map<Integer, Place> places = new HashMap<>();

    // ------------------------------------------------------------------ places

    public @Nullable Place get(Entity rider) {
        return places.get(rider.getId());
    }

    /** The rider's seat, or the one they booked while they are up. */
    public int homeSeat(Entity rider) {
        Place p = get(rider);
        return p == null ? 0 : p.home;
    }

    void seat(Entity rider, int seat) {
        Place p = places.computeIfAbsent(rider.getId(), k -> new Place());
        p.home = p.seat = Math.max(0, seat);
        p.rev++;
    }

    void put(Entity rider, Place from) {
        Place p = places.computeIfAbsent(rider.getId(), k -> new Place());
        p.home = from.home;
        p.seat = from.seat;
        p.x = from.x;
        p.y = from.y;
        p.z = from.z;
        p.rev++;
    }

    void forget(Entity rider) {
        places.remove(rider.getId());
    }

    /** "entity:rev:home:seat" or "entity:rev:home:x,y,z" (thousandths) for each passenger. */
    String encode(List<Entity> passengers) {
        StringBuilder b = new StringBuilder();
        for (Entity e : passengers) {
            Place p = places.get(e.getId());
            if (p == null) continue;
            if (!b.isEmpty()) b.append(';');
            b.append(e.getId()).append(':').append(p.rev).append(':').append(p.home).append(':');
            if (!p.standing()) b.append(p.seat);
            else b.append(Math.round(p.x * 1000)).append(',').append(Math.round(p.y * 1000)).append(',').append(Math.round(p.z * 1000));
        }
        return b.toString();
    }

    /** Client: takes over the synced places, keeping what is being drawn. */
    void decode(String s) {
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (String part : s.isEmpty() ? new String[0] : s.split(";")) {
            String[] f = part.split(":");
            if (f.length != 4) continue;
            try {
                int id = Integer.parseInt(f[0]);
                Place p = places.computeIfAbsent(id, k -> new Place());
                p.rev = Integer.parseInt(f[1]);
                p.home = Integer.parseInt(f[2]);
                String[] at = f[3].split(",");
                if (at.length == 3) {
                    p.seat = -1;
                    p.x = Integer.parseInt(at[0]) / 1000.0;
                    p.y = Integer.parseInt(at[1]) / 1000.0;
                    p.z = Integer.parseInt(at[2]) / 1000.0;
                } else {
                    p.seat = Integer.parseInt(f[3]);
                }
                seen.add(id);
            } catch (NumberFormatException ignored) {
                // a broken entry only loses that rider's place until the next sync
            }
        }
        places.keySet().retainAll(seen);
    }

    // ------------------------------------------------------------------ turning between the two frames

    /** A world direction (x, z) in the frame of a train turned by {@code a}. */
    public static double[] toLocal(double vx, double vz, double a) {
        return new double[]{vx * Math.cos(a) - vz * Math.sin(a), vx * Math.sin(a) + vz * Math.cos(a)};
    }

    /** A direction in the train's frame out in the world. */
    public static double[] toWorld(double lx, double lz, double a) {
        return new double[]{lx * Math.cos(a) + lz * Math.sin(a), -lx * Math.sin(a) + lz * Math.cos(a)};
    }

    /** World yaw (degrees) of someone who looks {@code look} in the train's frame. */
    public static float yaw(Direction look, double a) {
        double[] w = toWorld(look.getStepX(), look.getStepZ(), a);
        return (float) Math.toDegrees(Math.atan2(-w[0], w[1]));
    }

    /** Consist point of a sitter's hips. */
    static double[] seatPoint(TrainConsist c, int seat) {
        StationTemplate.Seat s = c.seats.get(Math.floorMod(seat, c.seats.size()));
        return new double[]{s.x() + 0.5, s.y() + SEAT_Y, s.z() + 0.5};
    }

    // ------------------------------------------------------------------ carrying them along

    /** Puts a passenger where they belong this tick. False when the train cannot say (then nothing moved). */
    boolean position(WalkableTrain train, Entity rider, Entity.MoveFunction move) {
        TrainConsist c = train.consist();
        Place p = get(rider);
        if (c == null || p == null || c.seats.isEmpty() && !p.standing()) return false;
        boolean clientSide = rider.level().isClientSide();
        double[] at;
        Vec3 hips = Vec3.ZERO;
        double dx = 0, dz = 0;
        if (!p.standing()) {
            at = seatPoint(c, p.seat);
            hips = rider.getVehicleAttachmentPoint((Entity) train);
            p.shown = false;
        } else if (!clientSide) {
            at = new double[]{p.x, p.y, p.z};
        } else {
            at = client != null ? client.walk(train, rider, p) : null;
            if (at == null) {
                // someone else on their feet: ease to where they were last seen
                double k = p.shown ? 0.5 : 1.0;
                at = new double[]{p.sx + (p.x - p.sx) * k, p.sy + (p.y - p.sy) * k, p.sz + (p.z - p.sz) * k};
            }
            if (p.shown) {
                dx = at[0] - p.sx;
                dz = at[2] - p.sz;
            }
            p.sx = at[0];
            p.sy = at[1];
            p.sz = at[2];
            p.shown = true;
        }
        double[] w = train.world(at[0], at[1], at[2]);
        if (w == null) return false;
        move.accept(rider, w[0] - hips.x, w[1] - hips.y, w[2] - hips.z);
        rider.fallDistance = 0.0F;
        if (clientSide) {
            // the train turns under them on a curve, and they turn with it
            float turned = Double.isNaN(p.turn) ? 0.0F : (float) Mth.wrapDegrees(-Math.toDegrees(w[3] - p.turn));
            p.turn = w[3];
            if (client != null) client.placed(train, rider, p, Math.abs(turned) > 30 ? 0 : turned, dx, dz);
        }
        return true;
    }

    // ------------------------------------------------------------------ server: standing up, walking, sitting

    /**
     * Shift was pressed aboard: a sitter gets up into the aisle. Held down it asks again every tick, so only a
     * fresh press counts. True when the places changed.
     */
    boolean sneak(WalkableTrain train, ServerPlayer player) {
        Place p = get(player);
        TrainConsist c = train.consist();
        if (p == null || c == null) return false;
        long now = player.level().getGameTime();
        boolean fresh = now - p.sneakAt > 3;
        p.sneakAt = now;
        if (!fresh || p.standing() || c.seats.isEmpty()) return false;
        double[] at = TrainBox.standBeside(c, c.seats.get(Math.floorMod(p.seat, c.seats.size())));
        if (at == null) return false;
        p.seat = -1;
        p.x = at[0];
        p.y = at[1];
        p.z = at[2];
        p.budget = 1.0;
        p.reportedAt = now;
        p.rev++;
        return true;
    }

    /** A walker's report of their own step; anything that does not fit is answered with their last good place. */
    boolean walked(WalkableTrain train, ServerPlayer player, int rev, double x, double y, double z) {
        Place p = get(player);
        TrainConsist c = train.consist();
        if (p == null || c == null || !p.standing() || rev != p.rev) return false;
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return false;
        long now = player.level().getGameTime();
        p.budget = Math.min(6.0, p.budget + PACE * Math.max(0, now - p.reportedAt));
        p.reportedAt = now;
        double flat = Math.hypot(x - p.x, z - p.z);
        boolean inside = x > 0 && x < c.length && z > 0 && z < c.width && y > 0.5 && y < c.height + 1;
        int open = train.openDoors();
        if (!inside || flat > p.budget || Math.abs(y - p.y) > 3.0
                || !TrainBox.free(c, TrainBox.person(x, y, z).deflate(0.04), open)) {
            p.rev++;
            return true;
        }
        p.budget -= flat;
        p.x = x;
        p.y = y;
        p.z = z;
        if ((z < 0.3 || z > c.width - 0.3) && TrainBox.doorway(c, open, x, z)) {
            if (train.stepOff(player)) return true;
            p.z = z < 1 ? 1.3 : c.width - 1.3;              // no platform out there
            p.rev++;
            return true;
        }
        p.sinceStep += flat;
        if (p.sinceStep > 1.7) {
            p.sinceStep = 0;
            BlockState under = TrainBox.state(c, Mth.floor(x), Mth.floor(y - 0.2), Mth.floor(z));
            if (under != null && !player.isShiftKeyDown()) {
                SoundType st = under.getSoundType();
                player.level().playSound(null, player, st.getStepSound(), SoundSource.PLAYERS, st.getVolume() * 0.15F, st.getPitch());
            }
        }
        return true;
    }

    /**
     * The use key on a block of the moving train: the bell cord, the cab door, the driver's controls or a free seat.
     * {@code hit}: where that block was hit, in the train's frame. True when the places changed.
     */
    boolean use(WalkableTrain train, ServerPlayer player, BlockPos cell, Vec3 hit) {
        Place p = get(player);
        TrainConsist c = train.consist();
        if (p == null || c == null || c.seats.isEmpty()) return false;
        double[] feet = p.standing() ? new double[]{p.x, p.y, p.z} : seatPoint(c, p.seat);
        double eye = feet[1] + (p.standing() ? player.getEyeHeight() : 1.0);
        if (cell.distToCenterSqr(feet[0], eye, feet[2]) > REACH * REACH) return false;
        BlockState s = c.stateAt(cell.getX(), cell.getY(), cell.getZ());
        if (s == null) return false;
        if (s.is(ModBlocks.TRAIN_CORD.get())) {
            train.pullCord(player);
            return false;
        }
        if (s.getBlock() instanceof TrainControlsBlock controls) {
            double[] w = train.world(cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5);
            if (w == null || !(player.level() instanceof ServerLevel level)) return false;
            TrainControlsBlock.Control what = controls.control(s, hit);
            TrainControlsBlock.work(level, new Vec3(w[0], w[1], w[2]), what, player.getRandom().nextBoolean(), player);
            return false;
        }
        if (cabDoor(c, cell)) {
            // the doors of a moving train stay shut as blocks, so this one is stepped through
            if (!p.standing()) return false;
            double x = cell.getX() + (p.x < cell.getX() + 0.5 ? 1.5 : -0.5), z = cell.getZ() + 0.5;
            if (!TrainBox.free(c, TrainBox.person(x, cell.getY() - (upper(s) ? 1 : 0), z).deflate(0.04))) return false;
            p.x = x;
            p.y = cell.getY() - (upper(s) ? 1 : 0);
            p.z = z;
            p.rev++;
            player.level().playSound(null, player, SoundEvents.COPPER_DOOR_OPEN, SoundSource.BLOCKS, 0.7F, 1.2F);
            return true;
        }
        int seat = seatAt(c, cell);
        if (seat < 0 || !p.standing() && seat == p.seat) return false;
        if (taken(train, c, seat, p)) {
            SystemNotices.system(player, NoticeType.WARNING, Component.translatable("notice.projectzero.train.seat_taken"));
            return false;
        }
        p.seat = seat;
        p.rev++;
        return true;
    }

    private static boolean upper(BlockState s) {
        return s.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
    }

    /** The door in the middle of the car between the passengers and the driver's cab. */
    public static boolean cabDoor(TrainConsist c, BlockPos cell) {
        BlockState s = c.stateAt(cell.getX(), cell.getY(), cell.getZ());
        return cell.getZ() == 2 && s != null && s.is(ModBlocks.TRAIN_SLIDING_DOOR.get());
    }

    /** The seat whose block is this cell, or the cell above it (a sitter's back rest); -1: none. */
    public static int seatAt(TrainConsist c, BlockPos cell) {
        for (int up = 0; up <= 1; up++) {
            for (int i = 0; i < c.seats.size(); i++) {
                StationTemplate.Seat s = c.seats.get(i);
                if (s.x() == cell.getX() && s.y() == cell.getY() - up && s.z() == cell.getZ()) return i;
            }
        }
        return -1;
    }

    private boolean taken(WalkableTrain train, TrainConsist c, int seat, Place self) {
        for (Place o : places.values()) if (o != self && o.seat == seat) return true;
        if (train.crew() == 0L) return false;
        for (TrainCrew.Member m : TrainCrew.of(c, train.crew(), train.ticketSeats()).members) {
            if (m.seat() == seat) return true;
        }
        return false;
    }
}
