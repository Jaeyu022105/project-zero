package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.registry.ModEntities;
import com.projectzero.transport.TrainConsist;
import com.projectzero.transport.TrainCrew;
import com.projectzero.transport.TrainPersonEntity;
import com.projectzero.transport.TrainRiders;
import com.projectzero.transport.WalkableTrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Draws the people aboard a moving train (DESIGN-DOCUMENT §16f). They are {@link TrainPersonEntity} dolls that never
 * enter the level: the train's renderer says where each one is this frame and they are drawn there with the same
 * renderer as the real ones at the platform, so nobody changes face when the train stops.
 */
final class TrainCrewRenderer {
    private TrainCrewRenderer() {}

    /** People farther than this (blocks) are not drawn: behind the windows there is nothing left to see of them. */
    private static final double RANGE = 72.0;

    /** Where consist point (x, y, z) is in the world, and the degrees to add to a yaw there; null: not drawn. */
    interface Place {
        double[] at(double x, double y, double z);
    }

    private static final class Cast {
        String consist = "";
        long seed;
        Set<Integer> taken = Set.of();
        TrainCrew crew;
        TrainPersonEntity[] dolls;
        long tick = Long.MIN_VALUE;
    }

    private static final double ELBOW_ROOM = 0.95;

    private static final Map<Entity, Cast> CASTS = new WeakHashMap<>();

    /**
     * @param round ticks into the conductor's round; negative: they stand at their post
     */
    static void render(Entity train, TrainConsist c, long seed, Set<Integer> taken, double round, Place place,
                       double ox, double oy, double oz, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (seed == 0L || train.level() == null) return;
        Cast cast = CASTS.computeIfAbsent(train, k -> new Cast());
        if (cast.crew == null || cast.seed != seed || !cast.consist.equals(c.id) || !cast.taken.equals(taken)) {
            cast.consist = c.id;
            cast.seed = seed;
            cast.taken = Set.copyOf(taken);
            cast.crew = TrainCrew.of(c, seed, taken);
            cast.dolls = new TrainPersonEntity[cast.crew.members.size()];
        }
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        long now = train.level().getGameTime();
        boolean newTick = now != cast.tick;
        cast.tick = now;
        for (int i = 0; i < cast.dolls.length; i++) {
            TrainCrew.Member m = cast.crew.members.get(i);
            TrainCrew.At at = m.route() != null ? m.route().at(round) : null;
            double[] w = place.at(at != null ? at.x() : m.x(), m.y(), m.z());
            if (w == null || cam.distanceToSqr(w[0], w[1], w[2]) > RANGE * RANGE) continue;
            if (at != null) stepAside(train, w, at.yaw() + (float) w[3], partialTick);
            TrainPersonEntity e = cast.dolls[i];
            if (e == null) {
                e = ModEntities.TRAIN_PERSON.get().create(train.level());
                if (e == null) return;
                e.tickCount = (int) (now % 1_000_000L);
                e.become(m);
                cast.dolls[i] = e;
            }
            e.tickCount = (int) (now % 1_000_000L);
            if (at != null) {
                e.setSyncedAnim(at.walking() ? NpcAnimId.NONE
                        : at.checking() ? NpcAnimId.TRAIN_PUNCH : NpcAnimId.IDLE_HANDS_BEHIND_BACK);
                if (newTick) e.walkAnimation.update(at.walking() ? 0.26F : 0.0F, 0.4F);
            }
            float yaw = (at != null ? at.yaw() : m.yaw()) + (float) w[3];
            e.stand(w[0], w[1], w[2], yaw, m.headTurn());
            int light = TrainWalker.lamplight(LevelRenderer.getLightColor(train.level(), BlockPos.containing(w[0], w[1] + 1.2, w[2])));
            pose.pushPose();
            pose.translate(w[0] - ox, w[1] - oy, w[2] - oz);
            draw(e, partialTick, pose, buffers, light);
            pose.popPose();
        }
    }

    /** The conductor goes round the player who stands in the aisle instead of through them. */
    private static void stepAside(Entity train, double[] w, float yaw, float partialTick) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.getVehicle() != train || !(train instanceof WalkableTrain t)) return;
        TrainRiders.Place on = t.riders().get(p);
        if (on == null || !on.standing()) return;
        Vec3 me = p.getPosition(partialTick);
        double dx = w[0] - me.x, dz = w[2] - me.z, d = Math.sqrt(dx * dx + dz * dz);
        if (d >= ELBOW_ROOM) return;
        if (d < 0.05) {                         // right on the spot: a step back
            dx = Mth.sin(yaw * Mth.DEG_TO_RAD);
            dz = -Mth.cos(yaw * Mth.DEG_TO_RAD);
            d = 1.0;
        }
        w[0] = me.x + dx / d * ELBOW_ROOM;
        w[2] = me.z + dz / d * ELBOW_ROOM;
    }

    /** Straight to the renderer: the dispatcher would add a shadow, a hitbox and a fire check from the doll's level. */
    private static <T extends Entity> void draw(T e, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        EntityRenderer<? super T> r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        r.render(e, Mth.wrapDegrees(e.getYRot()), partialTick, pose, buffers, light);
    }
}
