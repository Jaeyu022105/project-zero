package com.projectzero.transport;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * The people of a train that stands as real blocks (at a platform, or in the journey dimension): one
 * {@link TrainPersonEntity} for each {@link TrainCrew.Member}, in the places the moving train was drawn with.
 */
final class TrainCrewLive {
    private final ServerLevel level;
    private final TrainCrew crew;
    private final Direction forward;
    private final BlockPos anchor;
    private final String line, destName;
    private final TrainPersonEntity[] people;

    TrainCrewLive(ServerLevel level, TrainConsist c, long seed, Set<Integer> taken, Direction forward, BlockPos anchor,
                  String line, String destName) {
        this.level = level;
        this.crew = TrainCrew.of(c, seed, taken);
        this.forward = forward;
        this.anchor = anchor;
        this.line = line;
        this.destName = destName;
        this.people = new TrainPersonEntity[crew.members.size()];
        keepAboard();
    }

    /** World position of consist point (x, y, z), a cell's bottom centre for whole numbers. */
    static Vec3 at(BlockPos anchor, Direction forward, double x, double y, double z) {
        Direction side = forward.getCounterClockWise();
        return new Vec3(anchor.getX() + 0.5 - forward.getStepX() * x + side.getStepX() * z, anchor.getY() + y,
                anchor.getZ() + 0.5 - forward.getStepZ() * x + side.getStepZ() * z);
    }

    /** Degrees to add to a yaw of a train running west. */
    static float turn(Direction forward) {
        return forward.toYRot() - Direction.WEST.toYRot();
    }

    /** Puts in whoever is missing: at first everyone, later those lost to an unloaded chunk. */
    void keepAboard() {
        for (int i = 0; i < people.length; i++) {
            if (people[i] != null && !people[i].isRemoved()) continue;
            TrainCrew.Member m = crew.members.get(i);
            Vec3 p = at(anchor, forward, m.x(), m.y(), m.z());
            if (!level.isLoaded(BlockPos.containing(p))) continue;
            TrainPersonEntity e = ModEntities.TRAIN_PERSON.get().create(level);
            if (e == null) return;
            e.become(m);
            e.bound(line, destName);
            e.stand(p.x, p.y, p.z, m.yaw() + turn(forward), m.headTurn());
            level.addFreshEntity(e);
            people[i] = e;
        }
    }

    /** One tick of the conductors' round, {@code ticks} into the ride. */
    void walk(double ticks) {

        for (int i = 0; i < people.length; i++) {
            TrainCrew.Member m = crew.members.get(i);
            if (m.route() == null || people[i] == null || people[i].isRemoved()) continue;
            TrainCrew.At a = m.route().at(ticks);
            Vec3 p = at(anchor, forward, a.x(), m.y(), m.z());
            people[i].walkTo(p.x, p.y, p.z, a.yaw() + turn(forward), anim(a));
        }
    }

    static NpcAnimId anim(TrainCrew.At a) {
        return a.walking() ? NpcAnimId.NONE : a.checking() ? NpcAnimId.TRAIN_PUNCH : NpcAnimId.IDLE_HANDS_BEHIND_BACK;
    }

    TrainCrew crew() {
        return crew;
    }

    void discard() {
        for (TrainPersonEntity e : people) if (e != null) e.discard();
    }
}
