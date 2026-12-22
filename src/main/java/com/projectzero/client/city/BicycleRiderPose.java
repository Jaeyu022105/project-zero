package com.projectzero.client.city;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.city.BicycleEntity;
import com.projectzero.city.BicycleRules;
import com.projectzero.client.anim.Joints;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * A cyclist's pose: each foot stays on its pedal and each hand on its grip, with the knees and elbows bent to reach
 * them, so the legs really pedal; the rider leans with the bicycle.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BicycleRiderPose {
    private BicycleRiderPose() {}

    /** One model pixel of a player in blocks (players are drawn at 15/16), and the attachment height above the feet. */
    private static final float PX = 0.9375F / 16F;
    private static final float ATTACH = 0.6F;
    private static final float FORWARD_LEAN = 0.16F;
    private static final float CARRY = Mth.sin(FORWARD_LEAN) * 12F;
    private static final Set<Integer> PUSHED = new HashSet<>();

    /** Called by the animated player model after its own pose; returns the elbow and knee angles, or null if not cycling. */
    public static Joints.@Nullable Angles apply(PlayerModel<AbstractClientPlayer> model, AbstractClientPlayer player, float partial) {
        if (!(player.getVehicle() instanceof BicycleEntity bike)) {
            // All players share one model, and vanilla never puts these back.
            if (model.body.z == -CARRY) model.body.z = model.head.z = model.hat.z = 0F;
            return null;
        }
        model.body.xRot = FORWARD_LEAN;
        model.body.yRot = 0F;
        model.body.zRot = 0F;
        // The torso turns about the neck: carry the head and shoulders forward instead, so the hips stay on the saddle.
        model.body.z = model.head.z = model.hat.z = model.rightArm.z = model.leftArm.z = -CARRY;

        float crank = bike.getCrankTurn(partial), steer = bike.getSteerAngle(partial);
        float rightKnee = leg(model.rightLeg, BicycleMesh.pedalAt(crank, -1));
        float leftKnee = leg(model.leftLeg, BicycleMesh.pedalAt(crank, 1));
        float rightElbow = arm(model.rightArm, steer, -1), leftElbow = arm(model.leftArm, steer, 1);
        return new Joints.Angles(rightElbow, leftElbow, rightKnee, leftKnee);
    }

    /** Points a leg so the sole lands on the pedal (in mesh units); returns how far the knee bends. */
    private static float leg(ModelPart leg, Vector3f pedal) {
        // The leg hangs from the hip at 12 px; the ball of the foot is a little ahead of the ankle.
        float down = 12F - footHeight(pedal.y + 0.6F), ahead = forward(pedal.z) - 1F;
        float reach = Mth.clamp(Mth.sqrt(down * down + ahead * ahead), 4F, 11.95F);
        float knee = 2F * (float) Math.acos(reach / 12F);
        leg.xRot = -(float) Mth.atan2(ahead, down) - knee / 2F;
        leg.yRot = 0F;
        leg.zRot = 0F;
        return knee;
    }

    /** Points an arm so the fist closes on its grip, turned with the handlebars; returns how far the elbow bends. */
    private static float arm(ModelPart arm, float steer, int side) {
        Vector3f grip = BicycleMesh.steering(steer).transformPosition(
                new Vector3f(BicycleMesh.GRIP_AT.x * side, BicycleMesh.GRIP_AT.y, BicycleMesh.GRIP_AT.z));
        float upper = 4F, lower = 5.2F;
        float down = 24F - arm.y - footHeight(grip.y), ahead = forward(grip.z) + arm.z; // model z runs backwards
        float reach = Mth.clamp(Mth.sqrt(down * down + ahead * ahead), 3F, upper + lower - 0.05F);
        float elbow = Mth.PI - (float) Math.acos(Mth.clamp((upper * upper + lower * lower - reach * reach) / (2F * upper * lower), -1F, 1F));
        float lift = (float) Math.acos(Mth.clamp((upper * upper + reach * reach - lower * lower) / (2F * upper * reach), -1F, 1F));
        arm.xRot = -(float) Mth.atan2(ahead, down) + lift;
        arm.yRot = 0F;
        // Outward to the grip: model x runs the other way from the mesh's.
        float across = grip.x / 32F / PX - side * 5F;
        arm.zRot = -(float) Mth.atan2(across, Math.max(3F, reach)) * 0.8F;
        return elbow;
    }

    /** Mesh height to pixels above the rider's feet. */
    private static float footHeight(float y) {
        return (y / 32F - (float) BicycleRules.SEAT_HEIGHT + ATTACH) / PX;
    }

    /** Mesh z to pixels ahead of the rider's middle. */
    private static float forward(float z) {
        return (z / 32F + (float) BicycleRules.SADDLE_BACK) / PX;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!(player.getVehicle() instanceof BicycleEntity bike)) return;
        float pt = event.getPartialTick(), yaw = Mth.rotLerp(pt, bike.yRotO, bike.getYRot()) * Mth.DEG_TO_RAD;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        PUSHED.add(player.getId());
        // Lean about the tyres, together with the bicycle.
        Vec3 up = player.getPosition(pt).subtract(bike.getPosition(pt));
        pose.translate(-up.x, -up.y, -up.z);
        pose.mulPose(new Quaternionf().rotationY(-yaw).rotateZ(bike.getLean(pt) * Mth.DEG_TO_RAD).rotateY(yaw));
        pose.translate(up.x, up.y, up.z);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPost(RenderPlayerEvent.Post event) {
        if (PUSHED.remove(event.getEntity().getId())) event.getPoseStack().popPose();
    }
}
