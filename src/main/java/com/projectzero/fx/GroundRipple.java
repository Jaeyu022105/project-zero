package com.projectzero.fx;

import com.projectzero.network.GroundRipplePacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ground jumping away from a heavy blow (DESIGN §40): the blocks hop in a ring that runs outward, the nearest first
 * and highest, the far ones later and lower. Only the picture moves, no block is changed; dropped items hop for real.
 * {@code client/GroundRippleRenderer} draws it.
 */
public final class GroundRipple {
    private GroundRipple() {}

    public static final double MAX_RADIUS = 16.0;
    /** Blocks per tick the ring runs outward. */
    public static final float SPEED = 1.1F;
    /** Ticks one block is off the ground. */
    public static final float HOP_TICKS = 7.0F;
    private static final double SEEN_FROM = 72.0;
    private static final double ITEM_HOP = 0.34;

    /** How high a block {@code distance} from the blow hops, in blocks. */
    public static float height(float distance, float radius) {
        float near = 1F - distance / (radius + 0.5F);
        return near <= 0F ? 0F : Math.min(0.85F, 0.28F + radius * 0.035F) * near;
    }

    public static void send(ServerLevel level, Vec3 at, double radius) {
        float r = (float) Mth.clamp(radius, 2.0, MAX_RADIUS);
        GroundRipplePacket packet = new GroundRipplePacket(at.x, at.y, at.z, r);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(at) <= SEEN_FROM * SEEN_FROM) ModNetwork.sendToPlayer(viewer, packet);
        }
        AABB box = new AABB(at, at).inflate(r, 2.5, r);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box, ItemEntity::onGround)) {
            double near = 1.0 - Math.hypot(item.getX() - at.x, item.getZ() - at.z) / r;
            if (near <= 0.0) continue;
            item.setDeltaMovement(item.getDeltaMovement().add(0.0, ITEM_HOP * near + 0.08, 0.0));
            item.hasImpulse = true;
        }
    }
}
