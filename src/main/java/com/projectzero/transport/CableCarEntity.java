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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** A cable car on its way between the two stations of a {@link CableLine}. In the stations it is made of blocks. */
public class CableCarEntity extends SkyCraftEntity {
    private static final double CRUISE = 0.55, GATHER = 0.004, IN_STATION = 0.16;
    private static final int CORD_BLACK = 26, CORD_FADE = 110;

    static final List<CableCarEntity> ACTIVE = new CopyOnWriteArrayList<>();

    CableLine line;
    int side;
    boolean top;
    private double along, speed;
    private long cordAt = -1, darkAt = -1;

    public CableCarEntity(EntityType<? extends CableCarEntity> type, Level level) {
        super(type, level);
    }

    static CableCarEntity launch(ServerLevel level, CableLine line, int side, boolean top) {
        CableCarEntity e = new CableCarEntity(ModEntities.CABLE_CAR.get(), level);
        e.line = line;
        e.side = side;
        e.top = top;
        e.along = top ? 0 : line.length(side);
        e.setShip(CableLine.CAR);
        e.place();
        e.holdGround(level);
        level.addFreshEntity(e);
        ACTIVE.add(e);
        return e;
    }

    static boolean moving(ServerLevel level, CableLine line, int side) {
        for (CableCarEntity e : ACTIVE) if (e.level() == level && !e.isRemoved() && e.line == line && e.side == side) return true;
        return false;
    }

    static void tickAll(ServerLevel level) {
        for (CableCarEntity e : ACTIVE) {
            if (e.isRemoved()) ACTIVE.remove(e);
            else if (e.level() == level) e.step(level);
        }
    }

    void take(ServerPlayer p, int seat) {
        places.seat(p, seat);
        p.startRiding(this, true);
        rememberTrip(p, line.platform(top));
        syncPlaces();
    }

    private void place() {
        Vec3 p = line.at(side, along);
        setPos(p.x, p.y - CableLine.ROPE, p.z);
        setHeading(line.heading(side, along));
    }

    private double left() {
        return top ? line.length(side) - along : along;
    }

    @Override
    public void pullCord(ServerPlayer by) {
        ServerLevel level = (ServerLevel) level();
        TrainService.ringCord(level, by);
        if (cordAt >= 0) return;
        boolean near = left() < 45;
        if (!near) cordAt = level.getGameTime();
        for (ServerPlayer p : aboard()) TrainService.cordNotice(p, near ? "cord_nearly_there" : "cord_pulled", by);
    }

    @Override
    protected void fly(ServerLevel level, long now) {
        if (now % 10 == 0) holdGround(level);
        double left = left(), gone = line.length(side) - left;
        if (cordAt >= 0) {
            if (darkAt < 0 && ready(level)) {
                darkAt = now;
                for (ServerPlayer p : aboard()) ModNetwork.sendToPlayer(p, new TrainFadePacket(name(), "Up on the rope", CORD_FADE));
            }
            if (darkAt >= 0 && now - darkAt < CORD_BLACK) return;
            if (darkAt >= 0) {
                along += (top ? 1 : -1) * Math.max(0, left - 34);
                speed = IN_STATION * 2;
                cordAt = darkAt = -1;
                left = left();
            }
        }
        double most = Math.min(CRUISE, Math.max(0.03, Math.sqrt(2 * GATHER * left)));
        if (Math.min(left, gone) < 13) most = Math.min(most, IN_STATION);
        Vec3 ahead = line.at(side, along + (top ? 30 : -30));
        if (!level.hasChunkAt(BlockPos.containing(ahead)) || left < 14 && !ready(level)) most = 0;
        speed = speed < most ? Math.min(most, speed + GATHER) : Math.max(most, speed - 0.012);
        double step = Math.min(speed, left);
        along += top ? step : -step;
        place();
        if (now % 60 == 0) level.playSound(null, blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.AMBIENT, 0.35F, 0.55F);
        if (left() < 0.02) land(level);
    }

    private String name() {
        return Component.translatable(top ? "cable.projectzero.summit" : "cable.projectzero.valley", line.town).getString();
    }

    private void land(ServerLevel level) {
        TrainConsist car = consist();
        if (car == null) {
            discard();
            return;
        }
        level.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.7F, 1.2F);
        BlockPos bay = line.bay(top, side);
        setDown(level, () -> CableCarService.moor(level, line, top, side, false),
                seat -> CableCarService.cell(line, bay, car, seat.x(), seat.y(), seat.z()), line.up.toYRot(), "cable:arrived", line.platform(top),
                Component.translatable("notice.projectzero.cable.arrived", Component.translatable(top ? "cable.projectzero.summit" : "cable.projectzero.valley", line.town)));
    }

    private boolean ready(ServerLevel level) {
        return level.isLoaded(line.bay(top, side).relative(line.up, 5)) && level.isLoaded(line.bay(top, side).relative(line.up, -5));
    }

    private void holdGround(ServerLevel level) {
        Set<Long> want = new HashSet<>();
        want.add(chunkPosition().toLong());
        for (int d = 24; d <= 72; d += 24) want.add(new ChunkPos(BlockPos.containing(line.at(side, along + (top ? d : -d)))).toLong());
        if (left() < 300 || cordAt >= 0) want.add(new ChunkPos(line.bay(top, side)).toLong());
        hold(level, want);
    }
}
