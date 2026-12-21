package com.projectzero.client.sea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.hydra.MireHydraEntity;
import com.projectzero.mobs.hydra.HydraRules;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Vashra, the Mire Hydra (§33d). The peat-and-temple-stone body is drawn x3 at the entity; every head is drawn
 * where its part entity is, joined to the body by a neck of seven links laid along a curve that rises off the
 * body's front and falls to the head. In phase 2 the heads come up out of the side pools, so their necks rise
 * out of the water under them instead. Head states (synced): alive heads bite when an attack winds up;
 * a stump shows its raw end, swelling a bud while it regrows; a cauterised stump is charred with a last ember;
 * a downed Elder Head lies on the floor. Models: {@code tools/mobs/sea_giants.py}.
 */
public class MireHydraRenderer extends EntityRenderer<MireHydraEntity> {
    private static final float BODY_SCALE = 3.0F, HEAD_SCALE = 2.0F;
    private static final int NECK_LINKS = 7;
    /** One neck link is 9 px long at x2. */
    private static final float LINK_LEN = 9F / 16F * HEAD_SCALE;
    private final SeaPiece body, neck, head, elder, stump;
    private final ModelPart headJaw, elderJaw, stumpRaw, stumpBurnt, stumpBud;

    public MireHydraRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 5.0F;
        body = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hydra_body")), "hydra_body");
        neck = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hydra_neck")), "hydra_neck");
        head = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hydra_head")), "hydra_head");
        elder = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hydra_elder_head")), "hydra_elder_head");
        stump = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hydra_stump")), "hydra_stump");
        headJaw = head.part("head").getChild("jaw");
        elderJaw = elder.part("head").getChild("jaw");
        ModelPart seg = stump.part("seg");
        stumpRaw = seg.getChild("raw");
        stumpBurnt = seg.getChild("burnt");
        stumpBud = seg.getChild("bud");
    }

    @Override
    public boolean shouldRender(MireHydraEntity e, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(e.getBoundingBox().inflate(HydraRules.SIDE_POOL_OFFSET + 6.0));
    }

    @Override
    public void render(MireHydraEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int overlay = LivingEntityRenderer.getOverlayCoords(e, 0F);
        float age = e.tickCount + partial;
        float bodyYaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        Vec3 origin = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));

        // ---- body (breathes; rears for the crash)
        body.root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart b = body.part("body");
        b.xRot += Mth.sin(age * 0.05F) * 0.015F - (e.isRearing() ? 0.35F : 0F);
        b.getChild("tail1").yRot += Mth.sin(age * 0.06F) * 0.2F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.scale(BODY_SCALE, BODY_SCALE, BODY_SCALE);
        pose.translate(0.0, -1.501, 0.0);
        body.draw(pose, buffers, light, overlay, false);
        pose.popPose();

        // ---- heads and necks
        Vec3 fwd = SeaPiece.facing(bodyYaw, 0F);
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        EnemyAttackPhase phase = e.syncedAttackPhase();
        boolean biting = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE;
        for (int i = 0; i < HydraRules.MAX_HEADS; i++) {
            int state = e.headStateOrdinal(i);     // 0 inactive, 1 alive, 2 stump, 3 regrowing, 4 cauterised, 5 elder downed
            if (state == 0) continue;
            Vec3 tip = e.headPartPos(i, partial).add(0, i == 0 ? HydraRules.ELDER_HEAD_SIZE * 0.5 : HydraRules.ORDINARY_HEAD_SIZE * 0.5, 0)
                    .subtract(origin);
            double side = i == 0 ? 0.0 : ((i - 1) - 3.5) / 3.5 * 3.6;
            Vec3 anchor = fwd.scale(3.6).add(right.scale(side)).add(0, e.isSubmerged() ? 1.0 : 3.4, 0);
            if (anchor.distanceTo(tip) > 12.0) anchor = tip.add(0, -5.0, 0);  // risen from a side pool
            // control point: up off the body, then forward toward the head
            Vec3 ctrl = anchor.add(fwd.scale(1.5)).add(0, 3.5 + (i % 3) * 0.6, 0);
            if (state == 5) ctrl = anchor.add(tip.subtract(anchor).scale(0.5)).add(0, 1.0, 0);   // lying down
            float sway = Mth.sin(age * 0.08F + i * 1.3F) * 0.35F;
            ctrl = ctrl.add(right.scale(sway));

            Vec3 prev = anchor;
            for (int k = 1; k <= NECK_LINKS; k++) {
                double t = k / (double) NECK_LINKS;
                Vec3 at = bezier(anchor, ctrl, tip, t);
                Vec3 dir = at.subtract(prev);
                double len = dir.length();
                if (len > 1.0E-3) {
                    pose.pushPose();
                    pose.translate(at.x, at.y, at.z);
                    SeaPiece.face(pose, dir, HEAD_SCALE * (i == 0 ? 1.25F : 1.0F));
                    pose.scale(1.0F, 1.0F, (float) (len / LINK_LEN) / (i == 0 ? 1.25F : 1.0F));
                    neck.root.getAllParts().forEach(ModelPart::resetPose);
                    neck.draw(pose, buffers, light, overlay, false);
                    pose.popPose();
                }
                prev = at;
            }
            Vec3 headDir = tip.subtract(bezier(anchor, ctrl, tip, 0.85));
            if (state == 1 || state == 5) {
                SeaPiece piece = i == 0 ? elder : head;
                ModelPart jaw = i == 0 ? elderJaw : headJaw;
                piece.root.getAllParts().forEach(ModelPart::resetPose);
                float snap = biting ? Math.max(0F, Mth.sin(age * 0.5F + i * 0.9F)) * 0.7F : Math.max(0F, Mth.sin(age * 0.07F + i)) * 0.12F;
                jaw.xRot += state == 5 ? 0.5F : snap;
                pose.pushPose();
                pose.translate(tip.x, tip.y, tip.z);
                SeaPiece.face(pose, state == 5 ? new Vec3(headDir.x, -0.2, headDir.z) : headDir, HEAD_SCALE);
                pose.translate(0.0, 2F / 16F, 0.0);
                piece.draw(pose, buffers, light, overlay, i == 0);
                pose.popPose();
            } else {
                stump.root.getAllParts().forEach(ModelPart::resetPose);
                stumpRaw.visible = state == 2 || state == 3;
                stumpBurnt.visible = state == 4;
                stumpBud.visible = state == 3;
                if (state == 3) {
                    float grow = 0.5F + 0.5F * Mth.abs(Mth.sin(age * 0.3F));
                    stumpBud.xScale = stumpBud.yScale = stumpBud.zScale = grow;
                }
                pose.pushPose();
                pose.translate(tip.x, tip.y, tip.z);
                SeaPiece.face(pose, headDir.scale(-1), HEAD_SCALE);   // the stump model's open end faces +z
                stump.draw(pose, buffers, light, overlay, state == 4);
                pose.popPose();
            }
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private static Vec3 bezier(Vec3 a, Vec3 c, Vec3 b, double t) {
        double u = 1 - t;
        return a.scale(u * u).add(c.scale(2 * u * t)).add(b.scale(t * t));
    }

    @Override
    public ResourceLocation getTextureLocation(MireHydraEntity e) {
        return com.projectzero.ProjectZero.id("textures/entity/sea/hydra_body.png");
    }
}
