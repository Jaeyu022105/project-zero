package com.projectzero.client.giants;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.Joints;
import com.projectzero.giants.titan.TitanEntity;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.ShipInputPacket;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** A climber on the titan: tells the server which way they climb, and shows arms and legs reaching for the next hold. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TitanClimb {
    private TitanClimb() {}

    private static boolean climbing, switched;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        var options = Minecraft.getInstance().options;
        LocalPlayer p = Minecraft.getInstance().player;
        boolean on = p != null && p.getVehicle() instanceof TitanEntity;
        // from outside the climber sees where the next hold is; the old view comes back on the ground
        if (on && !climbing && options.getCameraType() == CameraType.FIRST_PERSON) {
            options.setCameraType(CameraType.THIRD_PERSON_BACK);
            switched = true;
        }
        if (!on && climbing && switched) {
            if (options.getCameraType() == CameraType.THIRD_PERSON_BACK) options.setCameraType(CameraType.FIRST_PERSON);
            switched = false;
        }
        climbing = on;
        if (!on) return;
        float ahead = (p.input.up ? 1 : 0) - (p.input.down ? 1 : 0), left = (p.input.left ? 1 : 0) - (p.input.right ? 1 : 0);
        ModNetwork.CHANNEL.send(new ShipInputPacket(ahead, left, p.input.jumping ? 1 : 0), PacketDistributor.SERVER.noArg());
    }

    /** A climber strikes at what their hands reach: sent as a leap of -1, since combat moves stay on the ground. */
    @SubscribeEvent
    public static void onStrike(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !event.isAttack() || !(p.getVehicle() instanceof TitanEntity)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (p.getAttackStrengthScale(0.5F) < 0.85F) return;
        // before the swing: a swing told to the server empties the strength of the blow there
        ModNetwork.CHANNEL.send(new ShipInputPacket(0, 0, -1), PacketDistributor.SERVER.noArg());
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        p.resetAttackStrengthTicker();
    }

    /** Called by the animated player model after its own pose; null when not hanging on a wall of him. */
    public static Joints.@Nullable Angles apply(PlayerModel<AbstractClientPlayer> model, AbstractClientPlayer player, float partial) {
        if (!(player.getVehicle() instanceof TitanEntity titan)) return null;
        Vec3 out = titan.outward(player);
        if (out == null || out.y > 0.62) return null;
        double moved = player.position().subtract(player.xo, player.yo, player.zo).length();
        float t = (player.tickCount + partial) * 0.42F, reach = moved > 0.04 ? Mth.sin(t) : 0.35F;
        // the body faces the rock whatever the eyes do
        float face = (float) Math.toDegrees(Mth.atan2(out.x, -out.z));
        player.yBodyRot = player.yBodyRotO = face;
        if (player.swinging) return null;
        model.rightArm.xRot = -2.75F + 0.42F * reach;
        model.leftArm.xRot = -2.75F - 0.42F * reach;
        model.rightArm.yRot = model.leftArm.yRot = 0;
        model.rightArm.zRot = -0.22F;
        model.leftArm.zRot = 0.22F;
        model.rightLeg.xRot = -0.55F - 0.4F * reach;
        model.leftLeg.xRot = -0.55F + 0.4F * reach;
        model.rightLeg.zRot = 0.16F;
        model.leftLeg.zRot = -0.16F;
        return new Joints.Angles(0.35F + 0.3F * reach, 0.35F - 0.3F * reach, 1.0F + 0.5F * reach, 1.0F - 0.5F * reach);
    }
}
