package com.projectzero.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

/**
 * Turns a wyvern rider with the wyvern in free flight (§23f: loops, rolls, flying on its back), so the rider stays
 * seated upside down instead of standing upright inside the turning body. Rotates around the hips,
 * which sit on the saddle (YoungWyvernEntity.getPassengerAttachmentPoint).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WyvernRiderPose {
    private WyvernRiderPose() {}

    /** The player's vehicle attachment height: hips above the feet. */
    private static final float HIPS = 0.6F;
    private static final Set<Integer> PUSHED = new HashSet<>();

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        float pt = event.getPartialTick();
        float heading;
        Quaternionf world;
        net.minecraft.world.entity.Entity mount = player.getVehicle();
        if (mount instanceof YoungWyvernEntity wyvern) {
            heading = Mth.rotLerp(pt, wyvern.yBodyRotO, wyvern.yBodyRot);
            Quaternionf tilt = wyvern.bodyTilt(pt, heading);
            // World rotation = Ry(-heading) * tilt * Ry(heading).
            world = new Quaternionf().rotationY(-heading * Mth.DEG_TO_RAD).mul(tilt).rotateY(heading * Mth.DEG_TO_RAD);
        } else if (mount instanceof com.projectzero.mobs.drake.AbstractWyrmEntity wyrm) {
            heading = Mth.rotLerp(pt, wyrm.yBodyRotO, wyrm.yBodyRot);
            // The whole body turn (flight tilt, or a wall or ceiling it climbs) with the heading taken out:
            // the rider already faces the heading.
            world = wyrm.bodyWorldRotation(pt).rotateY(heading * Mth.DEG_TO_RAD);
            // Climbing (owner 2026-12-15: sitting bolt upright on a wall or under a ceiling looked wrong): the
            // rider leans down flat along the neck and holds on, more the steeper the stone.
            float lean = climbLean(wyrm, pt);
            if (lean > 0.0F) {
                world.mul(new Quaternionf().rotationY(-heading * Mth.DEG_TO_RAD)
                        .rotateX(lean * Mth.DEG_TO_RAD).rotateY(heading * Mth.DEG_TO_RAD));
            }
        } else {
            return;
        }
        org.joml.Matrix4f body = RiderSync.delta(mount);
        boolean tilted = Math.abs(world.w) < 0.99999F;
        if (!tilted && body == null) return;
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        PUSHED.add(player.getId());
        if (body != null) {
            // Ride the animated body (wingbeat heave, bank, pitch): its move from rest, about the mount's origin.
            net.minecraft.world.phys.Vec3 o = player.getPosition(pt).subtract(mount.getPosition(pt));
            ps.translate(-o.x, -o.y, -o.z);
            ps.mulPose(body);
            ps.translate(o.x, o.y, o.z);
        }
        if (tilted) {
            // Around the hips on the saddle.
            ps.translate(0.0F, HIPS, 0.0F);
            ps.mulPose(world);
            ps.translate(0.0F, -HIPS, 0.0F);
        }
    }

    /** Forward lean (degrees) of a rider hugging a climbing wyrm: some on a slope, flat on walls and ceilings. */
    private static float climbLean(com.projectzero.mobs.drake.AbstractWyrmEntity wyrm, float pt) {
        if (wyrm.moveState() != com.projectzero.mobs.drake.WyrmKind.MoveState.CLIMBING
                || !wyrm.surfaceFrame().isAttached()) return 0.0F;
        double up = wyrm.surfaceFrame().interpolatedNormal(pt).y;
        return CLIMB_LEAN_DEG * (float) Mth.clamp((1.0 - up) / 0.7, 0.35, 1.0);
    }

    private static final float CLIMB_LEAN_DEG = 42.0F;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPost(RenderPlayerEvent.Post event) {
        if (PUSHED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }
}
