package com.projectzero.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
 * Turns a wyvern rider with the wyvern during loops and barrel rolls (§23f), so the rider stays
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
        if (!(player.getVehicle() instanceof YoungWyvernEntity wyvern)) return;
        float pt = event.getPartialTick();
        float pitch = wyvern.stuntPitch(pt);
        float roll = wyvern.stuntRoll(pt);
        if (pitch == 0.0F && roll == 0.0F) return;
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        PUSHED.add(player.getId());
        float facing = 180.0F - wyvern.yBodyRot;
        ps.translate(0.0F, HIPS, 0.0F);
        ps.mulPose(Axis.YP.rotationDegrees(facing));
        ps.mulPose(Axis.XP.rotationDegrees(-pitch));
        ps.mulPose(Axis.ZP.rotationDegrees(-roll));
        ps.mulPose(Axis.YP.rotationDegrees(-facing));
        ps.translate(0.0F, -HIPS, 0.0F);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPost(RenderPlayerEvent.Post event) {
        if (PUSHED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }
}
