package com.projectzero.client.sea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.client.life.CreatureLife;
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
 * where its part entity is, joined to the shoulder hump by a tapering neck of fourteen links laid along an S-curve
 * that rises out of the hump and bends over into the head (Claude 2026-12-22: longer, taller, fanned out). In phase 2 the heads come up out of the side pools, so their necks rise
 * out of the water under them instead. Head states (synced): alive heads bite when an attack winds up;
 * a stump shows its raw end, swelling a bud while it regrows; a cauterised stump is charred with a last ember;
 * a downed Elder Head lies on the floor. Models: {@code tools/mobs/sea_giants.py}.
 */
public class MireHydraRenderer extends EntityRenderer<MireHydraEntity> {
    private static final float BODY_SCALE = 3.0F, HEAD_SCALE = 2.6F;
    /** Neck thickness scale at the shoulder; links taper to TAPER_HEAD of it at the head. */
    private static final float NECK_SCALE = 3.6F, TAPER_ROOT = 1.15F, TAPER_HEAD = 0.62F;
    private static final int NECK_LINKS = 14;
    /** A neck link model is 9 px long; links overlap a quarter so the bends don't open gaps. */
    private static final float LINK_PX = 9F / 16F, LINK_OVERLAP = 1.25F;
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
        return frustum.isVisible(e.getBoundingBox().inflate(HydraRules.SIDE_POOL_OFFSET + 14.0));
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
            double side = i == 0 ? 0.0 : HydraRules.headFan(i) / 1.2 * HydraRules.NECK_ROOT_HALF_WIDTH;
            Vec3 anchor = fwd.scale(HydraRules.NECK_ROOT_FORWARD).add(right.scale(side))
                    .add(0, e.isSubmerged() ? 1.0 : HydraRules.NECK_ROOT_UP, 0);
            boolean fromPool = anchor.distanceTo(tip) > 16.0;
            if (fromPool) anchor = tip.add(0, -HydraRules.POOL_HEAD_UP - 2.0, 0);   // risen from a side pool
            // Swan S-curve: up out of the hump, then over and down into the head, which peers forward.
            Vec3 flat = new Vec3(tip.x - anchor.x, 0, tip.z - anchor.z);
            Vec3 out = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : fwd;
            float sway = Mth.sin(age * 0.08F + i * 1.3F) * 0.35F;
            Vec3 c1 = anchor.add(0, 4.5, 0).add(fromPool ? Vec3.ZERO : fwd.scale(0.5)).add(right.scale(sway));
            Vec3 c2 = tip.subtract(out.scale(3.5)).add(0, 1.5 + (tip.y < anchor.y ? 2.5 : 0.0), 0).add(right.scale(-sway));
            if (state == 5) { c1 = anchor.add(tip.subtract(anchor).scale(0.33)).add(0, 1.0, 0); c2 = anchor.add(tip.subtract(anchor).scale(0.66)); }
            float thick = i == 0 ? 1.2F : 1.0F;

            Vec3 prev = anchor;
            for (int k = 1; k <= NECK_LINKS; k++) {
                double t = k / (double) NECK_LINKS;
                Vec3 at = cubic(anchor, c1, c2, tip, t);
                Vec3 dir = at.subtract(prev);
                double len = dir.length();
                if (len > 1.0E-3) {
                    float sc = NECK_SCALE * thick * (TAPER_ROOT + (TAPER_HEAD - TAPER_ROOT) * (float) t);
                    pose.pushPose();
                    pose.translate(at.x, at.y, at.z);
                    SeaPiece.face(pose, dir, sc);
                    pose.scale(1.0F, 1.0F, (float) (len * LINK_OVERLAP / (LINK_PX * sc)));
                    neck.root.getAllParts().forEach(ModelPart::resetPose);
                    neck.draw(pose, buffers, light, overlay, false);
                    pose.popPose();
                }
                prev = at;
            }
            Vec3 headDir = tip.subtract(cubic(anchor, c1, c2, tip, 0.85));
            if (state == 1 || state == 5) {
                SeaPiece piece = i == 0 ? elder : head;
                ModelPart jaw = i == 0 ? elderJaw : headJaw;
                piece.root.getAllParts().forEach(ModelPart::resetPose);
                float snap = biting ? Math.max(0F, Mth.sin(age * 0.5F + i * 0.9F)) * 0.7F : Math.max(0F, Mth.sin(age * 0.07F + i)) * 0.12F;
                CreatureLife.eyes(piece.root, e, age, i + 1);
                if (state == 5) CreatureLife.shut(piece.root, 1F);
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
                SeaPiece.face(pose, headDir.scale(-1), NECK_SCALE * TAPER_HEAD * 1.1F);   // the stump model's open end faces +z
                stump.draw(pose, buffers, light, overlay, state == 4);
                pose.popPose();
            }
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private static Vec3 cubic(Vec3 a, Vec3 c1, Vec3 c2, Vec3 b, double t) {
        double u = 1 - t;
        return a.scale(u * u * u).add(c1.scale(3 * u * u * t)).add(c2.scale(3 * u * t * t)).add(b.scale(t * t * t));
    }

    @Override
    public ResourceLocation getTextureLocation(MireHydraEntity e) {
        return com.projectzero.ProjectZero.id("textures/entity/sea/hydra_body.png");
    }
}
