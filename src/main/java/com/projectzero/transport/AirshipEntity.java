package com.projectzero.transport;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * An airship under way over the real land (DESIGN-DOCUMENT §36f). It goes straight up from its dock, turns and flies to
 * the other city, rising over whatever stands in the way, and comes straight down onto the dock there, where
 * {@link AirshipDock} turns it into blocks again. Passengers sit, or get up and walk the deck, exactly as on a moving
 * train ({@link TrainRiders}); the bell skips the rest of the flight for everyone aboard.
 */
public class AirshipEntity extends SkyCraftEntity {
    /** Blocks a tick: along, up and down; and how fast it gathers way and loses it. */
    private static final double CRUISE = 0.9, CLIMB = 0.38, SINK = 0.3, GATHER = 0.006, EASE = 0.005;
    private static final float TURN = 0.9F;
    /** Keeps this far over the land ahead (looked at this far out), never flies lower than this or higher than that. */
    private static final int CLEAR = 24, LOOK = 176, LOWEST = 236, HIGHEST = 565;
    private static final int CORD_BLACK = 26, CORD_FADE = 110, PATIENCE = 20 * 60;

    protected enum Leg { UP, OVER, DOWN, AWAY }

    static final List<AirshipEntity> ACTIVE = new CopyOnWriteArrayList<>();

    // ---- server
    protected Leg leg = Leg.UP;
    /** Where it is bound; null for an empty ship that only makes room. */
    AirshipSavedData.@Nullable Stop to;
    protected double speed;
    private double rise, need = LOWEST;
    protected long startedAt;
    private long cordAt = -1, darkAt = -1;
    private boolean carries;
    protected int waited;

    public AirshipEntity(EntityType<? extends AirshipEntity> type, Level level) {
        super(type, level);
    }

    // ------------------------------------------------------------------ setting out

    private static AirshipEntity launch(ServerLevel level, String ship, Vec3 at, float yaw, AirshipSavedData.@Nullable Stop to, Leg leg) {
        AirshipEntity e = (AirshipDock.Kind.of(level) == AirshipDock.Kind.SEA ? ModEntities.FERRY : ModEntities.AIRSHIP).get().create(level);
        e.setShip(ship);
        e.setHeading(yaw);
        e.setPos(at);
        e.to = to;
        e.leg = leg;
        e.setOut(level);
        e.startedAt = level.getGameTime();
        e.holdGround(level);
        level.addFreshEntity(e);
        ACTIVE.add(e);
        return e;
    }

    /** Before the first tick: what a kind of ship has to work out for itself. */
    protected void setOut(ServerLevel level) {}

    /** The moored ship of {@code dock} casts off for {@code to}, or empty and out of the way when that is null. */
    static @Nullable AirshipEntity castOff(ServerLevel level, TrainStationLayout.LotGeom dock, AirshipSavedData.@Nullable Stop to) {
        TrainConsist ship = AirshipDock.moored(level, dock);
        if (ship == null) return null;
        AirshipEntity e = launch(level, ship.id, AirshipDock.berth(level, dock), AirshipDock.yaw(dock), to, to == null ? Leg.AWAY : Leg.UP);
        AirshipDock.castOff(level, dock, ship);
        return e;
    }

    /** An empty ship comes in over the roofs to lie at a dock that has none. */
    static void comeHome(ServerLevel level, AirshipSavedData.Stop dock) {
        Vec3 berth = AirshipDock.berth(level, dock.lot());
        String ship = AirshipDock.Kind.of(level).homeShip(dock.lot().centerX(), dock.lot().centerZ());
        if (AirshipDock.Kind.of(level) == AirshipDock.Kind.SEA) {
            Vec3 out = FerryEntity.roads(level, dock.lot());
            launch(level, ship, out, AirshipDock.yaw(dock.lot()), dock, Leg.OVER);
            return;
        }
        Vec3 back = Vec3.directionFromRotation(0, AirshipDock.yaw(dock.lot())).scale(-150);
        launch(level, ship,
                new Vec3(berth.x + back.x, Math.max(LOWEST, berth.y + 70), berth.z + back.z), AirshipDock.yaw(dock.lot()), dock, Leg.OVER);
    }

    /** Whether some ship is on its way to this dock. */
    static boolean inbound(ServerLevel level, TrainStationLayout.LotGeom dock) {
        for (AirshipEntity e : ACTIVE) if (e.level() == level && !e.isRemoved() && e.to != null && e.to.sameDock(dock)) return true;
        return false;
    }

    // ------------------------------------------------------------------ the riders

    void take(ServerPlayer p, int seat) {
        places.seat(p, seat);
        carries = true;
        p.startRiding(this, true);
        if (to != null) rememberTrip(p, AirshipDock.pier(level(), to.lot()));
        syncPlaces();
    }

    @Override
    public void pullCord(ServerPlayer by) {
        ServerLevel level = (ServerLevel) level();
        TrainService.ringCord(level, by);
        if (to == null || cordAt >= 0) return;
        boolean near = leg == Leg.DOWN;
        if (!near) cordAt = level.getGameTime();
        for (ServerPlayer p : aboard()) TrainService.cordNotice(p, near ? "cord_nearly_there" : "cord_pulled", by);
    }

    // ------------------------------------------------------------------ flying

    static void tickAll(ServerLevel level) {
        for (AirshipEntity e : ACTIVE) {
            if (e.isRemoved()) ACTIVE.remove(e);
            else if (e.level() == level) e.step(level);
        }
    }

    @Override
    protected void fly(ServerLevel level, long now) {
        if (now % 10 == 0) {
            holdGround(level);
            need = clearance(level);
        }
        if (carries && getPassengers().isEmpty()) {
            discard();
            return;
        }
        if (cordAt >= 0 && to != null && skip(level, now)) return;
        switch (leg) {
            case UP -> up();
            case OVER -> over(level);
            case DOWN -> down(level, now);
            case AWAY -> away(level, now);
        }
        if (isRemoved()) return;
        hum(level, now);
        if (now % 40 == 0 && leg != Leg.AWAY && to != null) {
            for (ServerPlayer p : aboard()) {
                p.displayClientMessage(Component.translatable("notice.projectzero." + AirshipDock.Kind.of(level).name + ".on_the_way", to.townName(), (int) left(level)), true);
            }
        }
    }

    protected void hum(ServerLevel level, long now) {
        if (now % 90 == 0) level.playSound(null, blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT, 0.25F, 0.5F);
    }

    /** Blocks still to go. */
    protected double left(ServerLevel level) {
        return AirshipDock.berth(level, to.lot()).subtract(position()).horizontalDistance();
    }

    protected void away(ServerLevel level, long now) {
        climb(getY() + 40);
        go(Vec3.directionFromRotation(0, heading()), now - startedAt > 160 ? 0.7 : 0);
        if (now - startedAt > 20 * 40) discard();
    }

    private void climb(double want) {
        double gap = want - getY(), v = Mth.clamp(gap * 0.025, -SINK, CLIMB);
        rise += Mth.clamp(v - rise, -0.012, 0.012);
        setPos(getX(), getY() + rise, getZ());
    }

    private void go(Vec3 way, double most) {
        speed = speed < most ? Math.min(most, speed + GATHER) : Math.max(most, speed - 0.02);
        setPos(getX() + way.x * speed, getY(), getZ() + way.z * speed);
    }

    private void turn(float want) {
        float yaw = heading();
        setHeading(Mth.wrapDegrees(yaw + Mth.clamp(Mth.wrapDegrees(want - yaw) * 0.05F, -TURN, TURN)));
    }

    /** Straight up until it is over everything between it and the open sky. */
    protected void up() {
        climb(need + 6);
        if (getY() > need - 8) leg = Leg.OVER;
    }

    protected void over(ServerLevel level) {
        if (to == null) {
            discard();
            return;
        }
        Vec3 berth = AirshipDock.berth(level(), to.lot());
        double dx = berth.x - getX(), dz = berth.z - getZ(), far = Math.hypot(dx, dz);
        climb(need);
        boolean near = far < 90;
        turn(near ? AirshipDock.yaw(to.lot()) : (float) Math.toDegrees(Math.atan2(-dx, dz)));
        if (far < 0.6) {
            speed = 0;
            setPos(berth.x, getY(), berth.z);
            leg = Leg.DOWN;
            waited = 0;
            return;
        }
        // slower while it is still too low for what is ahead, and at a stop where the land ahead is not there yet
        double low = Mth.clamp(1.0 - (need - 4 - getY()) / 22.0, 0.0, 1.0);
        Vec3 way = new Vec3(dx / far, 0, dz / far);
        double most = Math.min(CRUISE * low, Math.max(0.04, Math.sqrt(2 * EASE * far)));
        BlockPos next = BlockPos.containing(getX() + way.x * 40, getY(), getZ() + way.z * 40);
        if (!level.hasChunkAt(next)) most = 0;
        if (speed > far) speed = far;
        go(way, most);
    }

    protected void down(ServerLevel level, long now) {
        if (to == null) return;
        Vec3 berth = AirshipDock.berth(level(), to.lot());
        turn(AirshipDock.yaw(to.lot()));
        boolean free = berthFree(level);
        boolean clear = free && ACTIVE.stream().noneMatch(o -> o != this && o.level() == level && !o.isRemoved()
                && Math.abs(o.getX() - berth.x) < 60 && Math.abs(o.getZ() - berth.z) < 60 && o.getY() < getY() && o.getY() > berth.y - 5);
        double left = getY() - berth.y;
        if (!clear && left < 70) {
            waited++;
            rise = 0;
            return;
        }
        double v = Math.min(SINK, Math.max(0.03, Math.sqrt(2 * 0.0025 * left)));
        rise += Mth.clamp(-v - rise, -0.012, 0.03);
        setPos(berth.x, Math.max(berth.y, getY() + rise), berth.z);
        if (left > 0.02 || Math.abs(Mth.wrapDegrees(AirshipDock.yaw(to.lot()) - heading())) > 0.5F && waited++ < 200) return;
        land(level);
    }

    /** Whether the berth is empty; a ship lying there makes room, unless its own passengers are about to leave with it. */
    protected boolean berthFree(ServerLevel level) {
        if (!AirshipDock.loaded(level, to.lot())) return false;
        if (AirshipDock.moored(level, to.lot()) == null) return true;
        if (!AirshipService.boarding(level, to.lot()) || waited > PATIENCE) castOff(level, to.lot(), null);
        return false;
    }

    protected void land(ServerLevel level) {
        AirshipSavedData.Stop stop = to;
        TrainConsist ship = consist();
        if (stop == null || ship == null) return;
        TrainStationLayout.LotGeom lot = stop.lot();
        setDown(level, () -> AirshipDock.moor(level, lot, ship), seat -> AirshipDock.world(lot, ship, seat.x(), seat.y(), seat.z()),
                AirshipDock.yaw(lot), AirshipDock.Kind.of(level).name + ":arrived", AirshipDock.pier(level(), lot), Component.translatable("notice.projectzero." + AirshipDock.Kind.of(level).name + ".arrived", stop.townName()));
        level.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6F, 0.8F);
        AirshipService.landed(level, stop);
        discard();
    }

    /** The bell was rung: once the far dock is there the screen goes dark, and the ship is above it. True while dark. */
    private boolean skip(ServerLevel level, long now) {
        if (darkAt < 0) {
            if (leg == Leg.DOWN) {
                cordAt = -1;
                return false;
            }
            if (!AirshipDock.loaded(level, to.lot())) return false;
            darkAt = now;
            for (ServerPlayer p : aboard()) ModNetwork.sendToPlayer(p, new TrainFadePacket(to.townName(), "Fair wind", CORD_FADE));
            return true;
        }
        if (now - darkAt < CORD_BLACK) return true;
        Vec3 before = beforeBerth(level);
        speed = rise = 0;
        setPos(before);
        setHeading(AirshipDock.yaw(to.lot()));
        leg = Leg.DOWN;
        waited = 0;
        cordAt = darkAt = -1;
        return false;
    }

    /** Where it is again after the bell has skipped the way: the last stretch is always seen. */
    protected Vec3 beforeBerth(ServerLevel level) {
        return AirshipDock.berth(level, to.lot()).add(0, 62, 0);
    }

    // ------------------------------------------------------------------ the land below

    /** How high it has to be for what stands ahead, from the land that is loaded there. */
    protected double clearance(ServerLevel level) {
        if (to == null) return LOWEST;
        Vec3 berth = AirshipDock.berth(level(), to.lot());
        double dx = berth.x - getX(), dz = berth.z - getZ(), far = Math.max(1, Math.hypot(dx, dz));
        dx /= far;
        dz /= far;
        double most = Math.max(LOWEST, berth.y + 60);
        for (int d = 0; d <= Math.min(LOOK, far); d += 8) {
            for (int side = -16; side <= 16; side += 8) {
                int x = Mth.floor(getX() + dx * d - dz * side), z = Mth.floor(getZ() + dz * d + dx * side);
                if (level.hasChunk(x >> 4, z >> 4)) most = Math.max(most, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + CLEAR);
            }
        }
        return Math.min(HIGHEST, most);
    }

    /** The chunks on its way. */
    protected void ahead(Set<Long> want) {
        Vec3 way = AirshipDock.berth(level(), to.lot()).subtract(position());
        double far = way.horizontalDistance();
        if (leg != Leg.OVER && leg != Leg.UP) return;
        for (int d = 24; d <= Math.min(LOOK, far); d += 24) {
            want.add(new ChunkPos(BlockPos.containing(getX() + way.x / far * d, 0, getZ() + way.z / far * d)).toLong());
        }
    }

    private void holdGround(ServerLevel level) {
        Set<Long> want = new HashSet<>();
        want.add(chunkPosition().toLong());
        if (to != null) {
            ahead(want);
            Vec3 way = AirshipDock.berth(level(), to.lot()).subtract(position());
            double far = way.horizontalDistance();
            if (far < 500 || cordAt >= 0) {
                for (int x = 0; x < AirshipDock.WIDTH; x += 16) {
                    for (int z = 0; z < AirshipDock.DEPTH; z += 16) want.add(new ChunkPos(to.lot().toWorld(x, 0, z)).toLong());
                }
            }
        }
        hold(level, want);
    }
}
