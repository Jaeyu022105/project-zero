package com.projectzero.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/**
 * Carries the rider with the mount's animated body (owner playtest 2026-12-14: in flight the wyvern's body
 * heaves with each wingbeat, banks and pitches in the model, but the rider sat still on the hitbox seat).
 *
 * <p>Each frame the mount's renderer notes where the entity origin is ({@link #begin}), and a render layer,
 * which gets the live model pose, measures how far the animated body has moved from its rest pose
 * ({@link #capture}). That move, as a matrix in the mount's own world-aligned frame, is applied to the rider
 * in {@link WyvernRiderPose}. Purely visual: the rider's real position is still the seat.
 */
public final class RiderSync {
    private RiderSync() {}

    private static final Map<Integer, Matrix4f> ORIGIN = new HashMap<>();
    private static final Map<Integer, Matrix4f> DELTA = new HashMap<>();

    /** The mount renderer's pose at the entity origin, before any of its own transforms. */
    public static void begin(Entity mount, PoseStack pose) {
        ORIGIN.put(mount.getId(), new Matrix4f(pose.last().pose()));
    }

    /** From a render layer: {@code pose} is the model's pose, {@code root}/{@code body} its animated parts. */
    public static void capture(Entity mount, PoseStack pose, ModelPart root, ModelPart body) {
        Matrix4f origin = ORIGIN.get(mount.getId());
        if (origin == null) return;
        Matrix4f p = new Matrix4f(pose.last().pose());
        Matrix4f now = chain(root, body, false), rest = chain(root, body, true);
        // body motion in model space, taken into the mount's frame: O^-1 P (B B0^-1) P^-1 O
        Matrix4f m = new Matrix4f(origin).invert().mul(p).mul(now).mul(rest.invert()).mul(new Matrix4f(p).invert()).mul(origin);
        DELTA.put(mount.getId(), m);
    }

    /** The body's move from rest, in the mount's frame around its origin, or null before the first frame. */
    public static Matrix4f delta(Entity mount) {
        return DELTA.get(mount.getId());
    }

    public static void forget(Entity mount) {
        ORIGIN.remove(mount.getId());
        DELTA.remove(mount.getId());
    }

    private static Matrix4f chain(ModelPart root, ModelPart body, boolean atRest) {
        Matrix4f m = new Matrix4f();
        apply(m, root, atRest);
        apply(m, body, atRest);
        return m;
    }

    private static void apply(Matrix4f m, ModelPart part, boolean atRest) {
        if (atRest) {
            PartPose p = part.getInitialPose();
            m.translate(p.x / 16F, p.y / 16F, p.z / 16F);
            m.rotate(new Quaternionf().rotationZYX(p.zRot, p.yRot, p.xRot));
        } else {
            m.translate(part.x / 16F, part.y / 16F, part.z / 16F);
            m.rotate(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot));
            m.scale(part.xScale, part.yScale, part.zScale);
        }
    }
}
