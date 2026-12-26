package com.projectzero.transport;

import com.projectzero.sea.swell.SeaService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * A ferry under way between two harbours of the fourth continent (DESIGN-DOCUMENT §36m): an {@link AirshipEntity} that
 * keeps to the water. It is pushed off its quay, sails the course {@link SeaLanes} found round the islands, turns aside
 * for rocks and is warped in again. Passengers walk about aboard; on their screens the whole ship rides the swell.
 */
public class FerryEntity extends AirshipEntity {
    private static final double CRUISE = 1.0, GATHER = 0.008, PUSH = 0.22;
    private static final float TURN = 0.75F;
    /** Off the quay: clear of the pier and of a ship that makes room. */
    private static final int ROADS = 44;

    // ---- server
    private int[] course = {};
    private int next = 1;
    private float aside;

    // ---- client: how the swell lifts and tips it, now and a tick ago
    private final float[] ride = new float[3], rideBefore = new float[3];

    public FerryEntity(EntityType<? extends FerryEntity> type, Level level) {
        super(type, level);
    }

    /** The water a harbour's ships leave from and wait on. */
    static Vec3 roads(Level level, TrainStationLayout.LotGeom lot) {
        Direction out = lot.worldDir(Direction.SOUTH);
        return AirshipDock.berth(level, lot).add(out.getStepX() * ROADS, 0, out.getStepZ() * ROADS);
    }

    @Override
    protected void setOut(ServerLevel level) {
        if (to != null) course = to.way();
    }

    // ------------------------------------------------------------------ sailing

    private void drift(Direction way, double most) {
        speed = speed < most ? Math.min(most, speed + 0.004) : most;
        setPos(getX() + way.getStepX() * speed, getY(), getZ() + way.getStepZ() * speed);
    }

    /** Hauled sideways off the quay: the ship lies along it, its head toward local west. */
    @Override
    protected void up() {
        double off = level().getGameTime() - startedAt;
        drift(starboardOut(), PUSH);
        if (off > 130) leg = Leg.OVER;
    }

    private Direction starboardOut() {
        // the lot's local south is on the left of a ship that looks west
        return Direction.fromYRot(heading() - 90);
    }

    @Override
    protected void over(ServerLevel level) {
        if (to == null) {
            discard();
            return;
        }
        Vec3 end = roads(level, to.lot());
        int last = course.length / 2 - 1;
        double tx = end.x, tz = end.z;
        while (next < last && Math.hypot(course[2 * next] - getX(), course[2 * next + 1] - getZ()) < 56) next++;
        if (next < last) {
            tx = course[2 * next];
            tz = course[2 * next + 1];
        }
        double dx = tx - getX(), dz = tz - getZ(), far = Math.hypot(dx, dz);
        if (next >= last && far < 12) {
            leg = Leg.DOWN;
            waited = 0;
            return;
        }
        float want = (float) Math.toDegrees(Math.atan2(-dx, dz));
        if (tickCount % 10 == 0) aside = clearWay(level, want, far);
        double most = steer(want + aside);
        if (next >= last) most = Math.min(most, Math.max(0.1, Math.sqrt(2 * 0.004 * far)));
        if (!level.hasChunkAt(BlockPos.containing(getX() + Math.signum(dx) * 24, getY(), getZ() + Math.signum(dz) * 24))) most = 0;
        run(most);
    }

    /** Turns toward {@code want}; how fast the ship may go while it does. */
    private double steer(float want) {
        float gap = Mth.wrapDegrees(want - heading());
        setHeading(Mth.wrapDegrees(heading() + Mth.clamp(gap * 0.04F, -TURN, TURN)));
        return CRUISE * Mth.clamp(Math.cos(Math.toRadians(gap)), 0.28, 1);
    }

    private void run(double most) {
        speed = speed < most ? Math.min(most, speed + GATHER) : Math.max(most, speed - 0.012);
        Vec3 way = Vec3.directionFromRotation(0, heading());
        setPos(getX() + way.x * speed, getY(), getZ() + way.z * speed);
    }

    /** How many degrees to turn aside for what stands in the water ahead: rocks and other ships are on no chart. */
    private float clearWay(ServerLevel level, float want, double far) {
        for (int k = 0; k <= 5; k++) for (int side = aside < 0 ? -1 : 1, i = 0; i < (k == 0 ? 1 : 2); i++, side = -side) {
            float turn = side * k * 14F;
            Vec3 way = Vec3.directionFromRotation(0, want + turn);
            boolean clear = true;
            for (int d = 20; clear && d <= Math.min(110, far); d += 5) for (int s = -10; clear && s <= 10; s += 5) {
                int x = Mth.floor(getX() + way.x * d - way.z * s), z = Mth.floor(getZ() + way.z * d + way.x * s);
                if (level.hasChunk(x >> 4, z >> 4) && level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) > level.getSeaLevel()) clear = false;
            }
            if (clear) return turn;
        }
        return 0;
    }

    /** Warped in: turned to lie along the quay, then hauled to it once the berth is empty. */
    @Override
    protected void down(ServerLevel level, long now) {
        if (to == null) return;
        Vec3 berth = AirshipDock.berth(level, to.lot());
        float gap = Mth.wrapDegrees(AirshipDock.yaw(to.lot()) - heading());
        setHeading(Mth.wrapDegrees(heading() + Mth.clamp(gap * 0.05F, -TURN, TURN)));
        double dx = berth.x - getX(), dz = berth.z - getZ(), far = Math.hypot(dx, dz);
        boolean free = berthFree(level) && ACTIVE.stream().noneMatch(o -> o != this && o.level() == level && !o.isRemoved()
                && o.position().distanceToSqr(berth) < 30 * 30);
        if (!free && far > 26 || Math.abs(gap) > 25) {
            waited++;
            speed = Math.max(0, speed - 0.01);
            if (!free) return;
        }
        speed = Math.min(Math.min(speed + 0.004, 0.32), Math.max(0.02, Math.sqrt(2 * 0.003 * far)));
        if (far > 0.03) setPos(getX() + dx / far * Math.min(far, speed), getY(), getZ() + dz / far * Math.min(far, speed));
        if (far <= 0.03 && (Math.abs(gap) < 0.5F || waited++ > 200)) {
            setPos(berth);
            setHeading(AirshipDock.yaw(to.lot()));
            land(level);
        }
    }

    /** Making room: hauled just clear of the quay, inside of whoever waits in the roads, then ahead and away. */
    @Override
    protected void away(ServerLevel level, long now) {
        long out = now - startedAt;
        if (out < 95) {
            drift(starboardOut(), PUSH);
            return;
        }
        if (tickCount % 10 == 0) aside = clearWay(level, heading(), 110);
        run(steer(heading() + aside) * 0.8);
        if (out > 20 * 60 || out > 20 * 25 && level.players().stream().noneMatch(p -> p.distanceToSqr(this) < 90 * 90)) discard();
    }

    @Override
    protected Vec3 beforeBerth(ServerLevel level) {
        next = Math.max(1, course.length / 2 - 1);
        return roads(level, to.lot());
    }

    @Override
    protected double clearance(ServerLevel level) {
        return 0;
    }

    @Override
    protected double left(ServerLevel level) {
        double x = getX(), z = getZ(), sum = 0;
        for (int i = next; i < course.length / 2; i++) {
            sum += Math.hypot(course[2 * i] - x, course[2 * i + 1] - z);
            x = course[2 * i];
            z = course[2 * i + 1];
        }
        return sum;
    }

    @Override
    protected void ahead(Set<Long> want) {
        double yaw = Math.toRadians(heading());
        for (int d = 24; d <= 120; d += 24) {
            want.add(new ChunkPos(BlockPos.containing(getX() - Math.sin(yaw) * d, 0, getZ() + Math.cos(yaw) * d)).toLong());
        }
        for (int i = next; i < Math.min(next + 1, course.length / 2); i++) {
            double dx = course[2 * i] - getX(), dz = course[2 * i + 1] - getZ(), far = Math.max(1, Math.hypot(dx, dz));
            for (int d = 24; d <= Math.min(144, far); d += 24) {
                want.add(new ChunkPos(BlockPos.containing(getX() + dx / far * d, 0, getZ() + dz / far * d)).toLong());
            }
        }
    }

    @Override
    protected void hum(ServerLevel level, long now) {
        if (now % 50 == 0) level.playSound(null, blockPosition(), SoundEvents.BOAT_PADDLE_WATER, SoundSource.AMBIENT, 0.5F, 0.6F);
        if (now % 140 == 30) level.playSound(null, blockPosition(), SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.AMBIENT, 0.25F, 0.45F);
    }

    // ------------------------------------------------------------------ on the swell

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        System.arraycopy(ride, 0, rideBefore, 0, 3);
        SeaService.Sea sea = SeaService.of(level());
        if (sea == null) return;
        Vec3 fore = Vec3.directionFromRotation(0, 90F - (float) Math.toDegrees(drawnAngle(1F)));
        double x = getX(), z = getZ(), still = sea.cover.still();
        double bow = sea.surface(x + fore.x * 15, z + fore.z * 15) - still, stern = sea.surface(x - fore.x * 15, z - fore.z * 15) - still;
        double port = sea.surface(x + fore.z * 5, z - fore.x * 5) - still, star = sea.surface(x - fore.z * 5, z + fore.x * 5) - still;
        // long and heavy: it lifts with the big waves and only leans a little into them
        ease(0, (float) ((bow + stern + port + star) * 0.25 * 0.9));
        ease(1, (float) Mth.clamp((bow - stern) / 30 * 0.7, -0.09, 0.09));
        ease(2, (float) Mth.clamp((port - star) / 10 * 0.35, -0.06, 0.06));
    }

    private void ease(int i, float want) {
        ride[i] += (want - ride[i]) * 0.14F;
    }

    @Override
    public float sway(int i, float partialTick) {
        return level().isClientSide() ? Mth.lerp(partialTick, rideBefore[i], ride[i]) : 0;
    }
}
