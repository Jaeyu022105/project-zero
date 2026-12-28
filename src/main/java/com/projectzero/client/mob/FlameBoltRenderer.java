package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * A breath or spell bolt drawn as living flame instead of a flat item sprite: a flickering, spinning core,
 * an additive glow halo around it and a comet tail of puffs that cool and fade behind it along its flight.
 * Sprites are 4-frame strips from {@code tools/textures/fire_bolts.py}. Used by the wyvern fire bolt and the
 * Duskborn hex bolt.
 */
public class FlameBoltRenderer<T extends Entity> extends EntityRenderer<T> {
    private static final int FRAMES = 4;
    private static final int TAIL = 10;

    private final ResourceLocation texture;
    private final RenderType body;
    private final RenderType glow;
    private final float size;
    /** Tail colour at the far end, multiplied into the sprite (the head is drawn at full colour). */
    private final float tr, tg, tb;

    public FlameBoltRenderer(EntityRendererProvider.Context ctx, String sprite, float size, float tr, float tg, float tb) {
        super(ctx);
        this.texture = ProjectZero.id("textures/entity/" + sprite + ".png");
        this.body = RenderType.entityTranslucentEmissive(texture);
        this.glow = GlowType.of(texture);
        this.size = size;
        this.tr = tr;
        this.tg = tg;
        this.tb = tb;
    }

    public static <T extends Entity> EntityRendererProvider<T> wyvernFire() {
        return ctx -> new FlameBoltRenderer<>(ctx, "wyvern_fire", 0.95F, 0.9F, 0.32F, 0.08F);
    }

    public static <T extends Entity> EntityRendererProvider<T> duskBolt() {
        return ctx -> new FlameBoltRenderer<>(ctx, "dusk_bolt", 0.7F, 0.55F, 0.22F, 0.8F);
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        float age = entity.tickCount + partialTick;
        Vec3 vel = entity.getDeltaMovement();
        double speed = vel.length();
        Vec3 back = speed > 1.0E-4 ? vel.scale(-1.0 / speed) : Vec3.ZERO;
        // Puffs are spaced by how far the bolt travels, so a fast bolt draws a longer streak.
        float step = (float) Mth.clamp(speed * 0.35, 0.08, 0.32);
        // Fade the tail in over the first ticks so it doesn't reach back into the wyvern's mouth.
        float grow = Mth.clamp(age / 4F, 0F, 1F);

        VertexConsumer vc = buffer.getBuffer(body);
        for (int i = TAIL; i >= 1; i--) {
            float k = i / (float) TAIL;
            float d = i * step * grow;
            float s = size * (1F - k * 0.6F) * (0.9F + 0.1F * Mth.sin(age * 0.9F + i));
            float r = Mth.lerp(k, 1F, tr), g = Mth.lerp(k, 1F, tg), b = Mth.lerp(k, 1F, tb);
            float a = (1F - k * 0.85F) * 0.9F * grow;
            int frame = ((int) (age * 0.6F) + i) & (FRAMES - 1);
            puff(vc, poseStack, back.scale(d), s, age * 9F + i * 47F, frame, r, g, b, a);
        }
        int frame = (int) (age * 0.8F) & (FRAMES - 1);
        float flick = 1F + 0.08F * Mth.sin(age * 1.7F);
        puff(vc, poseStack, Vec3.ZERO, size * flick, age * -14F, frame, 1F, 1F, 1F, 1F);
        // Additive halo: brightens the sky around the bolt and lights the core from within.
        VertexConsumer gc = buffer.getBuffer(glow);
        puff(gc, poseStack, Vec3.ZERO, size * 1.45F * flick, age * 6F, (frame + 2) & (FRAMES - 1),
                tr * 0.45F, tg * 0.45F, tb * 0.45F, 1F);
        puff(gc, poseStack, Vec3.ZERO, size * 0.7F, age * -20F, (frame + 1) & (FRAMES - 1), 0.6F, 0.6F, 0.6F, 1F);
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private void puff(VertexConsumer vc, PoseStack ps, Vec3 offset, float s, float spinDeg, int frame,
                      float r, float g, float b, float a) {
        ps.pushPose();
        ps.translate(offset.x, offset.y, offset.z);
        ps.mulPose(this.entityRenderDispatcher.cameraOrientation());
        ps.mulPose(Axis.ZP.rotationDegrees(spinDeg));
        PoseStack.Pose p = ps.last();
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES;
        float h = s * 0.5F;
        vertex(vc, p, -h, -h, u0, 1F, r, g, b, a);
        vertex(vc, p, h, -h, u1, 1F, r, g, b, a);
        vertex(vc, p, h, h, u1, 0F, r, g, b, a);
        vertex(vc, p, -h, h, u0, 0F, r, g, b, a);
        ps.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float u, float v,
                               float r, float g, float b, float a) {
        vc.addVertex(p, x, y, 0F).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0).setNormal(p, 0F, 1F, 0F);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
