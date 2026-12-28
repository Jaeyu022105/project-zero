package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.varghast.VarghastEntity;
import com.projectzero.mobs.varghast.VarghastRules;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Varghast, the Unchained Wolf, drawn at {@link VarghastRules#SCALE} with its thorn tips, rift veins and moon-white
 * eye lit, and the three giant chains from its collar and foreleg cuffs to the anchors on the crater floor. A chain
 * sags when the wolf is near its spot and pulls taut at the end of its reach; a snapped chain leaves a stub
 * swinging from the cuff and a length lying on the ground by its anchor.
 */
public class VarghastRenderer extends MobRenderer<VarghastEntity, VarghastModel> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/varghast.png");
    private static final ResourceLocation CHAIN = ProjectZero.id("textures/entity/varghast_chain.png");
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/varghast_glow.png"));

    /** Chain half-width and the length of one texture tile (two links), in blocks. */
    private static final float HALF_WIDTH = 0.55F;
    private static final float TILE = 2.2F;
    private static final int SEGMENTS = 20;

    /** Where each chain leaves its body part, in model pixels (collar ring, left cuff, right cuff). */
    private static final float[][] ATTACH = {{0F, 6.8F, -3.6F}, {0F, 3.7F, -2.8F}, {0F, 3.7F, -2.8F}};

    public VarghastRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new VarghastModel(ctx.bakeLayer(VarghastModel.LAYER)), 0.7F * VarghastRules.SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    protected void scale(VarghastEntity entity, PoseStack poseStack, float partialTick) {
        float s = VarghastRules.SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    protected float getFlipDegrees(VarghastEntity entity) {
        return 0.0F;   // the model folds up on its own
    }

    @Override
    public ResourceLocation getTextureLocation(VarghastEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(VarghastEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return entity.shouldRenderAtSqrDistance(entity.distanceToSqr(camX, camY, camZ))
                && frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public void render(VarghastEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
        BlockPos home = entity.home();
        if (home.equals(BlockPos.ZERO)) return;   // not synced yet

        Vec3 origin = new Vec3(Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ()));
        ModelPart[][] paths = {model.collarPath(), model.leftCuffPath(), model.rightCuffPath()};
        float bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(CHAIN));
        PoseStack.Pose pose = poseStack.last();
        int mask = entity.chainMask();
        float age = entity.tickCount + partialTick;

        for (int i = 0; i < 3; i++) {
            Vec3 attach = attachPoint(paths[i], ATTACH[i], bodyRot);
            Vec3 anchor = VarghastEntity.anchor(home, i).subtract(origin);
            if ((mask & (1 << i)) != 0) {
                double dist = attach.distanceTo(anchor);
                double length = VarghastRules.ANCHOR_RADIUS + VarghastRules.TETHER_PHASE_ONE + 2.0;
                double sag = Mth.clamp((length - dist) * 0.45, 0.25, 6.0);
                drawChain(vc, pose, anchor, attach, sag, 0F, packedLight);
            } else {
                // a stub swinging from the cuff, and the rest of the chain lying by its anchor
                float sway = Mth.sin(age * 0.12F + i) * 0.6F;
                Vec3 stubEnd = attach.add(sway, -3.5, Mth.cos(age * 0.1F + i) * 0.4);
                drawChain(vc, pose, attach, stubEnd, 0.0, 0F, packedLight);
                Vec3 toHome = new Vec3(home.getX() + 0.5, home.getY() + 0.35, home.getZ() + 0.5).subtract(origin);
                Vec3 dir = toHome.subtract(anchor).multiply(1, 0, 1).normalize();
                Vec3 ground = new Vec3(anchor.x + dir.x * 9.0, home.getY() + 0.35 - origin.y, anchor.z + dir.z * 9.0);
                drawChain(vc, pose, anchor, ground, 0.0, 0F, packedLight);
            }
        }
    }

    /** Runs the same transforms as LivingEntityRenderer, then down the model to the part, to find the chain's end. */
    private static Vec3 attachPoint(ModelPart[] path, float[] local, float bodyRot) {
        PoseStack ps = new PoseStack();
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        ps.scale(-1.0F, -1.0F, 1.0F);
        float s = VarghastRules.SCALE;
        ps.scale(s, s, s);
        ps.translate(0.0F, -1.501F, 0.0F);
        for (ModelPart p : path) p.translateAndRotate(ps);
        Vector3f v = ps.last().pose().transformPosition(local[0] / 16F, local[1] / 16F, local[2] / 16F, new Vector3f());
        return new Vec3(v.x(), v.y(), v.z());
    }

    /** Two crossed ribbons from {@code a} to {@code b}, dipping by {@code sag} in the middle, links tiled along it. */
    private static void drawChain(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, double sag, float vOffset, int light) {
        Vec3 prev = a;
        float vPrev = vOffset;
        for (int s = 1; s <= SEGMENTS; s++) {
            double t = s / (double) SEGMENTS;
            Vec3 p = a.lerp(b, t).add(0, -sag * 4.0 * t * (1.0 - t), 0);
            Vec3 dir = p.subtract(prev);
            double len = dir.length();
            if (len < 1.0E-4) continue;
            float vNext = vPrev + (float) (len / TILE);
            Vec3 d = dir.scale(1.0 / len);
            Vec3 side = d.cross(new Vec3(0, 1, 0));
            if (side.lengthSqr() < 1.0E-4) side = new Vec3(1, 0, 0);
            side = side.normalize().scale(HALF_WIDTH);
            Vec3 up = d.cross(side).normalize().scale(HALF_WIDTH);
            quad(vc, pose, prev, p, side, vPrev, vNext, light, 0.0F, 1.0F);
            quad(vc, pose, prev, p, up, vPrev, vNext, light, 0.0F, 1.0F);
            prev = p;
            vPrev = vNext;
        }
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 off,
                             float v0, float v1, int light, float u0, float u1) {
        Matrix4f m = pose.pose();
        Vec3 n = off.normalize();
        vertex(vc, m, pose, a.subtract(off), u0, v0, light, n);
        vertex(vc, m, pose, a.add(off), u1, v0, light, n);
        vertex(vc, m, pose, b.add(off), u1, v1, light, n);
        vertex(vc, m, pose, b.subtract(off), u0, v1, light, n);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, PoseStack.Pose pose, Vec3 p, float u, float v, int light, Vec3 n) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }
}
