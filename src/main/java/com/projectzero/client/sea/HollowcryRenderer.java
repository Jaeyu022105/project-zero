package com.projectzero.client.sea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.sea.mobs.HollowcryEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

/**
 * The Hollowcry (§33b): a bone-plated head whose four hooked jaw-arms open into a cage, then four body links
 * and a split-fluke tail drawn at its part entities, each turned toward the piece ahead of it, so the
 * 28-block body follows the head's path like a real eel. Frills flare while it calls; it glows only in the
 * dark zones. Models: {@code tools/mobs/sea_giants.py}.
 */
public class HollowcryRenderer extends EntityRenderer<HollowcryEntity> {
    /** Pieces are modelled at half size. */
    private static final float SCALE = 2.0F;
    private final SeaPiece head, link, tail;
    private final ModelPart[] jaws, hooks;
    private final ModelPart frillL, frillR;

    public HollowcryRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 1.6F;
        head = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hollowcry_head")), "hollowcry_head");
        link = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hollowcry_link")), "hollowcry_link");
        tail = new SeaPiece(ctx.bakeLayer(SeaPiece.layer("hollowcry_tail")), "hollowcry_tail");
        ModelPart h = head.part("head");
        String[] names = {"jaw_ul", "jaw_ur", "jaw_ll", "jaw_lr"};
        jaws = new ModelPart[4];
        hooks = new ModelPart[4];
        for (int i = 0; i < 4; i++) {
            jaws[i] = h.getChild(names[i]);
            hooks[i] = jaws[i].getChild(names[i] + "_hook");
        }
        frillL = h.getChild("frill_l");
        frillR = h.getChild("frill_r");
    }

    @Override
    public boolean shouldRender(HollowcryEntity e, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(e.getBoundingBox().inflate(24.0));
    }

    @Override
    public void render(HollowcryEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int overlay = LivingEntityRenderer.getOverlayCoords(e, 0F);
        boolean glow = e.hasGlowLayer();
        float age = e.tickCount + partial;
        Vec3 origin = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));
        float bodyYaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        float pitch = Mth.lerp(partial, e.xRotO, e.getXRot());
        float halfH = e.getBbHeight() * 0.5F;

        // ---- head: jaws open into a cage, hooks curl in; frills flare on a call
        head.root.getAllParts().forEach(ModelPart::resetPose);
        float open = e.areJawsOpen() ? 0.75F : 0.08F + Mth.sin(age * 0.07F) * 0.05F;
        int[] sx = {1, -1, 1, -1}, sy = {-1, -1, 1, 1};
        for (int i = 0; i < 4; i++) {
            jaws[i].yRot = -sx[i] * open * 0.6F;
            jaws[i].xRot = sy[i] * open * 0.5F;
            hooks[i].yRot = sx[i] * open * 0.5F;
            hooks[i].xRot = -sy[i] * open * 0.4F;
        }
        float flare = e.isCalling() ? 0.6F + Mth.sin(age * 0.9F) * 0.2F : Mth.sin(age * 0.08F) * 0.08F;
        frillL.zRot -= flare;
        frillR.zRot += flare;

        CreatureLife.eyes(head.root, e, age, 0);
        Vec3 headDir = SeaPiece.facing(bodyYaw, pitch);
        pose.pushPose();
        pose.translate(0.0, halfH, 0.0);
        SeaPiece.face(pose, headDir, SCALE);
        pose.translate(0.0, -0.75, 0.0);             // model pivot y=12 px sits on the centre
        head.draw(pose, buffers, light, overlay, glow);
        pose.popPose();

        // ---- links and tail at their part entities (order: maw, throat, body_0..3, tail)
        PartEntity<?>[] parts = e.getParts();
        Vec3 ahead = origin.add(0, halfH, 0);
        for (int i = 2; i < parts.length; i++) {
            Entity p = parts[i];
            Vec3 at = new Vec3(Mth.lerp(partial, p.xo, p.getX()), Mth.lerp(partial, p.yo, p.getY()) + p.getBbHeight() * 0.5,
                    Mth.lerp(partial, p.zo, p.getZ()));
            Vec3 dir = ahead.subtract(at);
            if (dir.lengthSqr() < 1.0E-4) dir = headDir;
            boolean isTail = i == parts.length - 1;
            SeaPiece piece = isTail ? tail : link;
            piece.root.getAllParts().forEach(ModelPart::resetPose);
            float sway = Mth.sin(age * 0.25F - i * 0.8F) * 0.12F;
            pose.pushPose();
            pose.translate(at.x - origin.x, at.y - origin.y, at.z - origin.z);
            SeaPiece.face(pose, dir, SCALE * (isTail ? 1.0F : 1.0F - (i - 2) * 0.06F));
            pose.translate(0.0, -0.75, 0.0);
            ModelPart seg = piece.part("seg");
            seg.yRot += sway;
            if (isTail) seg.getChild("tip").yRot += Mth.sin(age * 0.3F) * 0.35F;
            piece.draw(pose, buffers, light, overlay, glow);
            pose.popPose();
            ahead = at;
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HollowcryEntity e) {
        return com.projectzero.ProjectZero.id("textures/entity/sea/hollowcry_head.png");
    }
}
