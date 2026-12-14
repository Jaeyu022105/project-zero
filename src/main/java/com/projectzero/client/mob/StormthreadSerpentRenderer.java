package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.SerpentSegmentEntity;
import com.projectzero.mobs.drake.StormthreadSerpentEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Stormthread Serpent (DESIGN-DOCUMENT §26d): a whiskered horned head and twelve scaled segments from
 * {@code tools/mobs/wyrms.py}. Each segment points at the one in front of it, so the body follows the head's
 * path; it swims through the air with a travelling wave, whiskers and ribbon fins trailing. The cyan arc line
 * down the back glows, and the whole serpent flashes bright when it throws lightning ({@code specialFlashTicks}).
 */
public class StormthreadSerpentRenderer extends EntityRenderer<AbstractWyrmEntity> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/wyrm/stormthread_serpent.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/wyrm/stormthread_serpent_glow.png");
    /** Model pixels to blocks: the head is about 1.4 blocks long, a segment about 1.3. */
    private static final float SCALE = 1.25F;

    private final ModelPart headRoot, head, jaw;
    private final ModelPart[] whiskers = new ModelPart[6];
    private final ModelPart segRoot, segment, fin, leftRibbon, rightRibbon;

    public StormthreadSerpentRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0F;
        headRoot = ctx.bakeLayer(WyrmRigs.SERPENT_HEAD);
        head = headRoot.getChild("head");
        jaw = head.getChild("jaw");
        int i = 0;
        for (String s : new String[]{"left", "right"}) {
            ModelPart w = head.getChild(s + "_whisker");
            whiskers[i++] = w;
            whiskers[i++] = w.getChild(s + "_whisker2");
            whiskers[i++] = whiskers[i - 2].getChild(s + "_whisker3");
        }
        segRoot = ctx.bakeLayer(WyrmRigs.SERPENT_SEGMENT);
        segment = segRoot.getChild("segment");
        fin = segment.getChild("fin");
        leftRibbon = segment.getChild("left_ribbon");
        rightRibbon = segment.getChild("right_ribbon");
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractWyrmEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(AbstractWyrmEntity entity, float entityYaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (!(entity instanceof StormthreadSerpentEntity serpent)) return;
        boolean flash = serpent.specialFlashTicks() > 0;
        int overlay = OverlayTexture.pack(OverlayTexture.u(flash ? 0.6F : 0F),
                OverlayTexture.v(serpent.hurtTime > 0 || serpent.deathTime > 0));
        int lit = flash ? 0xF000F0 : light;
        // Two passes, each with its own buffer fetched right before use. Fetching the glow buffer while the
        // skin buffer is still being filled ends the skin buffer ("Not building!" crash, owner 2026-12-14).
        for (int pass = 0; pass < 2; pass++) {
            final VertexConsumer vc = buffers.getBuffer(pass == 0
                    ? RenderType.entityCutoutNoCull(TEXTURE) : RenderType.eyes(GLOW));
            final int passLight = pass == 0 ? lit : 0xF000F0;
            float age = serpent.tickCount + partial;
            float size = serpent.getScale();   // growth stage (SCALE attribute)

            Vec3 headPos = lerp(serpent, partial);
            SerpentSegmentEntity[] parts = serpent.segments();
            Vec3 prev = headPos;
            Vec3 firstBehind = parts.length > 0 ? lerp(parts[0], partial) : headPos.add(0, 0, 1);

            // ---- head: faces away from the first segment (its path), jaw and whiskers alive
            head.resetPose();
            jaw.resetPose();
            jaw.xRot = 0.08F + Math.max(0F, Mth.sin(age * 0.07F)) * 0.12F
                    + ("lightning_arcs".equals(serpent.syncedAttackId()) || flash ? 0.6F : 0F);
            for (int k = 0; k < whiskers.length; k++) {
                whiskers[k].resetPose();
                whiskers[k].yRot += Mth.sin(age * 0.15F - k * 0.8F) * 0.18F * (k < 3 ? 1F : -1F);
                whiskers[k].xRot += Mth.sin(age * 0.11F - k * 0.6F) * 0.12F;
            }
            drawAlong(pose, headPos.subtract(firstBehind), Vec3.ZERO, 0F, size, () -> {
                headRoot.render(pose, vc, passLight, overlay);
            });

            // ---- body: every segment points at the one in front, swimming wave down the fins
            for (int i = 0; i < parts.length; i++) {
                Vec3 at = lerp(parts[i], partial);
                Vec3 dir = prev.subtract(at);
                float taper = 1F - (i / (float) parts.length) * 0.45F;
                float roll = Mth.sin(age * 0.18F - i * 0.5F) * 0.12F;
                fin.resetPose();
                leftRibbon.resetPose();
                rightRibbon.resetPose();
                fin.xRot += Mth.sin(age * 0.25F - i * 0.7F) * 0.15F;
                leftRibbon.yRot += Mth.sin(age * 0.3F - i * 0.6F) * 0.3F;
                rightRibbon.yRot -= Mth.sin(age * 0.3F - i * 0.6F) * 0.3F;
                drawAlong(pose, dir, at.subtract(headPos), roll, taper * size, () -> {
                    segRoot.render(pose, vc, passLight, overlay);
                });
                prev = at;
            }
        }
        super.render(entity, entityYaw, partial, pose, buffers, light);
    }

    /** Draws a part centred at {@code offset} (blocks, relative to the entity) with its nose (-z) along {@code dir}. */
    private static void drawAlong(PoseStack pose, Vec3 dir, Vec3 offset, float roll, float taper, Runnable draw) {
        double h = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) Math.atan2(dir.x, dir.z);
        float pitch = (float) Math.atan2(dir.y, Math.max(1.0E-4, h));
        pose.pushPose();
        pose.translate(offset.x, offset.y + 0.6, offset.z);
        // model space: -z is the nose, y is down (flip like LivingEntityRenderer does)
        pose.mulPose(Axis.YP.rotation(yaw + Mth.PI));
        pose.mulPose(Axis.XP.rotation(pitch));
        pose.mulPose(Axis.ZP.rotation(roll));
        pose.scale(-SCALE * taper, -SCALE * taper, SCALE * taper);
        pose.translate(0.0, -1.0, 0.0);   // the layers' pivot sits 16 px down: centre the part on the path
        draw.run();
        pose.popPose();
    }

    private static Vec3 lerp(net.minecraft.world.entity.Entity e, float partial) {
        return new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));
    }
}
