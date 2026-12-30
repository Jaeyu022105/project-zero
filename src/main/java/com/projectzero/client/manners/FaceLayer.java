package com.projectzero.client.manners;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.config.ClientConfig;
import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimId;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Eyes that move and blink, and a mouth that moves with the words, drawn over the skin's own face (§47). */
public class FaceLayer<T extends LivingEntity, M extends PlayerModel<T>> extends RenderLayer<T, M> {
    private static final RenderType PLAIN = RenderType.entityCutoutNoCull(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    /** Past this the pixels are too small to tell. */
    private static final double SEEN = 24.0;
    private static final float OFF = 0.05F;

    public FaceLayer(RenderLayerParent<T, M> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T who, float limbSwing, float amount, float pt,
                       float age, float yaw, float pitch) {
        if (!ClientConfig.LIVING_FACES.get() || who.isInvisible()) return;
        if (Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(who) > SEEN * SEEN) return;
        FaceMap face = FaceMap.of(getTextureLocation(who));
        if (face.eyes.isEmpty()) return;
        Gaze gaze = Gaze.of(who);
        NpcAnimId doing = who instanceof AnimatedNpc npc ? npc.syncedAnim() : null;
        float lids = who.isSleeping() || who.deathTime > 0 ? 1F : Math.max(gaze.lids(), who.hurtTime > 5 ? 1F : 0F);
        int overlay = LivingEntityRenderer.getOverlayCoords(who, 0F);
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        VertexConsumer out = buffers.getBuffer(PLAIN);
        for (FaceMap.Eye eye : face.eyes) {
            // The iris has only this eye's own pixels to go to: towards the nose there is usually none left.
            float to = Mth.clamp(eye.iris() - gaze.x(), eye.x0(), eye.x1());
            float off = to - eye.iris();
            if (eye.moves() && Math.abs(off) > 0.04F) {
                quad(out, pose, eye.x0(), eye.y0(), eye.x1() + 1, eye.y1() + 1, OFF, eye.white(), light, overlay);
                quad(out, pose, to, eye.y0(), to + 1, eye.y1() + 1, OFF * 2F, eye.irisColor(), light, overlay);
            }
            if (lids > 0.03F) {
                float h = eye.y1() + 1 - eye.y0(), low = eye.y0() + h * lids;
                quad(out, pose, eye.x0(), eye.y0(), eye.x1() + 1, low, OFF * 3F, FaceMap.shade(eye.lid(), 0.93F), light, overlay);
                // the lashes
                quad(out, pose, eye.x0(), Math.max(eye.y0(), low - 0.22F), eye.x1() + 1, low, OFF * 4F,
                        FaceMap.shade(eye.lid(), 0.45F), light, overlay);
            }
        }
        if (face.mouth && doing != null) {
            float open = mouth(doing, age, who.getId());
            if (open > 0.05F) quad(out, pose, 3F, 6.12F, 5F, 6.12F + open, OFF, 0x3A1512, light, overlay);
            if (doing == NpcAnimId.GESTURE_WHISTLE) whistle(out, pose, light, overlay);
        }
        pose.popPose();
    }

    private static float mouth(NpcAnimId doing, float age, int id) {
        if (doing.talking() || doing == NpcAnimId.TRAIN_CHAT) {
            // syllables, with a breath between the words
            float t = age * 0.55F + id * 1.7F;
            float word = Mth.clamp(Mth.sin(t * 0.31F) * 3F + 1.6F, 0F, 1F);
            return word * Math.abs(Mth.sin(t) * 0.6F + Mth.sin(t * 1.73F) * 0.4F) * 0.85F;
        }
        return switch (doing) {
            case LAUGH, GESTURE_LAUGH, GESTURE_CHEER -> 0.75F + 0.2F * Mth.sin(age * 0.9F);
            case WAKE_STRETCH, IDLE_STRETCH -> 0.5F;
            default -> 0F;
        };
    }

    /** A little silver whistle between the lips. */
    private static void whistle(VertexConsumer out, PoseStack pose, int light, int overlay) {
        float x0 = 3.5F, x1 = 4.5F, y0 = 5.7F, y1 = 6.6F, d = 1.7F;
        quad(out, pose, x0, y0, x1, y1, d, 0xD8DCE4, light, overlay);
        side(out, pose, x0, y0, y1, d, -1F, 0xA9B0BC, light, overlay);
        side(out, pose, x1, y0, y1, d, 1F, 0xA9B0BC, light, overlay);
        flat(out, pose, x0, x1, y0, d, -1F, 0xF2F5FA, light, overlay);
        flat(out, pose, x0, x1, y1, d, 1F, 0x7C828E, light, overlay);
    }

    // Face pixels to model space: column 0 is the person's own right cheek, row 0 the top of the head.

    private static void quad(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float off, int rgb, int light, int overlay) {
        float z = -(4F + off) / 16F;
        v(out, pose, x1, y0, z, rgb, light, overlay, 0, 0, -1);
        v(out, pose, x0, y0, z, rgb, light, overlay, 0, 0, -1);
        v(out, pose, x0, y1, z, rgb, light, overlay, 0, 0, -1);
        v(out, pose, x1, y1, z, rgb, light, overlay, 0, 0, -1);
    }

    private static void side(VertexConsumer out, PoseStack pose, float x, float y0, float y1, float d, float nx, int rgb, int light, int overlay) {
        float a = -4F / 16F, b = -(4F + d) / 16F;
        v(out, pose, x, y0, a, rgb, light, overlay, nx, 0, 0);
        v(out, pose, x, y0, b, rgb, light, overlay, nx, 0, 0);
        v(out, pose, x, y1, b, rgb, light, overlay, nx, 0, 0);
        v(out, pose, x, y1, a, rgb, light, overlay, nx, 0, 0);
    }

    private static void flat(VertexConsumer out, PoseStack pose, float x0, float x1, float y, float d, float ny, int rgb, int light, int overlay) {
        float a = -4F / 16F, b = -(4F + d) / 16F;
        v(out, pose, x0, y, a, rgb, light, overlay, 0, ny, 0);
        v(out, pose, x1, y, a, rgb, light, overlay, 0, ny, 0);
        v(out, pose, x1, y, b, rgb, light, overlay, 0, ny, 0);
        v(out, pose, x0, y, b, rgb, light, overlay, 0, ny, 0);
    }

    private static void v(VertexConsumer out, PoseStack pose, float col, float row, float z, int rgb, int light, int overlay,
                          float nx, float ny, float nz) {
        out.addVertex(pose.last(), (col - 4F) / 16F, (row - 8F) / 16F, z).setColor(0xFF000000 | rgb).setUv(0.5F, 0.5F)
                .setOverlay(overlay).setLight(light).setNormal(pose.last(), nx, ny, nz);
    }
}
