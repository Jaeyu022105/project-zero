package com.projectzero.client.giants;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.client.GlowType;
import com.projectzero.giants.titan.TitanEntity;
import com.projectzero.giants.titan.TitanRig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws the titan bone by bone where {@link TitanRig} puts them (model: tools/mobs/giants.py, {@code kronos}). */
public class TitanRenderer extends EntityRenderer<TitanEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("kronos"), "main");
    private static final ResourceLocation TEX = ProjectZero.id("textures/entity/wave/kronos.png"), GLOW = ProjectZero.id("textures/entity/wave/kronos_glow.png");

    private final ModelPart[] bones = new ModelPart[TitanRig.BONES];
    private final ModelPart[] seals;
    private final ModelPart cap, brow, jaw;
    private final ModelPart[] chains;
    private int hidden;

    public TitanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        ModelPart root = ctx.bakeLayer(LAYER);
        for (int i = 0; i < bones.length; i++) {
            bones[i] = root.getChild(TitanRig.NAMES[i]);
            bones[i].setPos(0, 0, 0);
        }
        ModelPart torso = bones[TitanRig.TORSO], head = bones[TitanRig.HEAD];
        seals = new ModelPart[]{torso.getChild("seal_l"), torso.getChild("seal_r"), torso.getChild("seal_nape")};
        cap = head.getChild("cap");
        brow = head.getChild("brow");
        jaw = head.getChild("jaw");
        chains = new ModelPart[]{bones[TitanRig.FORE_L].getChild("chain_l"), bones[TitanRig.FORE_R].getChild("chain_r")};
        shadowRadius = 0;
    }

    @Override
    public void render(TitanEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        for (int i = 0; i < seals.length; i++) seals[i].visible = e.seal(i);
        cap.visible = !e.open();
        float t = e.tickCount + partial, pulse = e.open() ? 1.15F + 0.15F * Mth.sin(t * 0.3F) : 1F;
        brow.xScale = brow.yScale = brow.zScale = pulse;
        jaw.xRot = e.asleep() ? 0.05F : 0.10F + 0.08F * Mth.sin(t * 0.06F) + (e.hurtTime > 0 ? 0.25F : 0);
        Matrix4f[] at = e.bones(partial);
        for (int i = 0; i < 2; i++) {                                  // the torn chains hang, and swing a little behind the arm
            Matrix4f arm = at[i == 0 ? TitanRig.FORE_L : TitanRig.FORE_R];
            Vector3f down = arm.normal(new Matrix3f()).invert().transform(new Vector3f(0.12F * Mth.sin(t * 0.09F + i), -1, 0.1F * Mth.cos(t * 0.07F))).normalize();
            Vector3f turn = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), down.mul(1, -1, -1)).getEulerAnglesZYX(new Vector3f());
            chains[i].xRot = turn.x;
            chains[i].yRot = turn.y;
            chains[i].zRot = turn.z;
        }
        hidden = 0;
        var me = Minecraft.getInstance().player;
        if (me != null && me.getVehicle() == e && !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            // whatever of him stands between the view and the climber is left out, or the climber would be lost behind it
            Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), him = e.getPosition(partial), to = me.getEyePosition(partial);
            float a = e.turn(partial) * Mth.DEG_TO_RAD, c = Mth.cos(a), n = Mth.sin(a);
            for (int i = 0; i < 6; i++) {
                Vec3 q = eye.lerp(to, i * 0.15).subtract(him);
                TitanRig.Hold at1 = TitanRig.nearest(at, new Vector3f((float) (q.x * c + q.z * n), (float) q.y, (float) (-q.x * n + q.z * c)));
                if (at1.distance() < 0.12F) hidden |= 1 << at1.bone();
            }
        }
        int over = OverlayTexture.pack(0F, e.hurtTime > 0 && e.open());
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(-e.turn(partial) * Mth.DEG_TO_RAD));
        draw(at, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, over, 0xFFFFFFFF);
        float glow = e.asleep() ? 0.25F + 0.1F * Mth.sin(t * 0.05F) : 0.85F + 0.15F * Mth.sin(t * 0.12F);
        if (e.deathTime > 0) glow *= Math.max(0, 1 - e.deathTime / 60F);
        int c = Mth.clamp((int) (glow * 255), 0, 255);
        draw(at, pose, buffers.getBuffer(GlowType.of(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | c << 16 | c << 8 | c);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private void draw(Matrix4f[] at, PoseStack pose, VertexConsumer to, int light, int over, int color) {
        for (int i = 0; i < bones.length; i++) {
            if ((hidden >> i & 1) != 0) continue;
            pose.pushPose();
            pose.mulPose(at[i]);
            pose.mulPose(new Quaternionf().rotationX(Mth.PI));          // the model looks along -z with y down
            pose.scale(6, 6, 6);
            bones[i].render(pose, to, light, over, color);
            pose.popPose();
        }
    }

    @Override public ResourceLocation getTextureLocation(TitanEntity e) { return TEX; }
}
