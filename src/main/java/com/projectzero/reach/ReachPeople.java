package com.projectzero.reach;

import com.projectzero.reach.folk.ReachFolkEntity;
import com.projectzero.reach.folk.ReachRole;
import com.projectzero.reach.world.ReachMap;
import com.projectzero.transport.AirportSavedData;
import com.projectzero.worldgen.civ.building.Airport;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Puts people at their posts when a player is near: the towns of the realms and the four odd ones at every capital's airport. */
final class ReachPeople {
    private ReachPeople() {}

    private static final int NEAR = 72;

    static void tick(ServerLevel l) {
        if (l.players().isEmpty()) return;
        Realm r = Realm.of(l);
        if (r != null) {
            ReachMap.Site t = ReachMap.town(r);
            if (!anyone(l, new BlockPos(t.x(), t.y(), t.z()), 150)) return;
            for (int i = 0; i < ReachMap.POSTS.length; i++) {
                int[] p = ReachMap.POSTS[i];
                // The elder stands before the seat in the hall, on its floor.
                BlockPos at = new BlockPos(t.x() + p[0], t.y() + (i == 0 ? 4 : 1), t.z() + p[1] + (i == 0 ? 16 : 0));
                post(l, ReachRole.at(r, i), i, at, i == 0 ? 180F : p[2] * 90F, false);
            }
        } else if (Continent.isContinent(l)) {
            for (AirportSavedData.Airport a : AirportSavedData.get(l).all()) {
                if (a.strip()) continue;
                BlockPos mid = a.lot().toWorld(Airport.PLANE_X, 6, 9);
                if (!anyone(l, mid, 110)) continue;
                for (int i = 0; i < AIRPORT.length; i++) {
                    int[] p = AIRPORT[i];
                    post(l, ReachRole.values()[i], i, a.lot().toWorld(p[0], p[1], p[2]), a.lot().worldDir(Direction.from2DDataValue(p[3])).toYRot(), false);
                }
            }
        }
    }

    /** The pilot at the lounge window, the mechanic in the hangar, the cleaner by the bridge, the traveller among the seats (lot coordinates and side). */
    private static final int[][] AIRPORT = {{55, 6, 11, 0}, {16, 1, 22, 0}, {71, 6, 11, 1}, {48, 6, 6, 0}};

    private static boolean anyone(ServerLevel l, BlockPos at, int r) {
        for (ServerPlayer p : l.players()) if (!p.isSpectator() && at.closerToCenterThan(p.position(), r)) return true;
        return false;
    }

    private static void post(ServerLevel l, ReachRole role, int n, BlockPos at, float yaw, boolean seated) {
        if (!anyone(l, at, NEAR) || !l.isPositionEntityTicking(at) || !l.areEntitiesLoaded(ChunkPos.asLong(at))) return;
        List<ReachFolkEntity> here = new ArrayList<>(l.getEntitiesOfClass(ReachFolkEntity.class, new AABB(at).inflate(24, 12, 24), e -> e.role() == role && e.postNumber() == n));
        if (!here.isEmpty()) return;
        ReachFolkEntity e = ReachContent.FOLK.get().create(l);
        if (e == null) return;
        e.put(role, n, free(l, at), yaw, seated);
        l.addFreshEntity(e);
    }

    /** The post itself or the nearest open spot by it, since three kinds of terminal are furnished differently. */
    private static BlockPos free(ServerLevel l, BlockPos at) {
        for (BlockPos p : BlockPos.withinManhattan(at, 3, 1, 3)) {
            if (l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty()
                    && !l.getBlockState(p.below()).getCollisionShape(l, p.below()).isEmpty()) return p.immutable();
        }
        return at;
    }
}
