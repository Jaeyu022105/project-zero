package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws {@link ClientSkillVisuals} in the world after particles, so they show in first person
 * too: the Aegis shield emblem popping up in front of the caster, and the hex aura bubble.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SkillVisualRenderer {
    private SkillVisualRenderer() {}

    private static final ResourceLocation EMBLEM = ProjectZero.id("textures/entity/fx/aegis_emblem.png");
    private static final ResourceLocation BUBBLE = ProjectZero.id("textures/entity/fx/aegis_bubble.png");
    private static final ResourceLocation SLASH = ProjectZero.id("textures/entity/fx/slash_arc.png");

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        if (mc.level != null) {
            for (ClientSkillVisuals.Visual v : ClientSkillVisuals.active()) {
                if (v.kind == ClientSkillVisuals.Kind.SLASH) spray(mc, v);
            }
        }
        ClientSkillVisuals.tick();
    }

    /** Sparks thrown off the front of a slash as it sweeps; they fly on after the arc is gone (DESIGN §48e). */
    private static void spray(Minecraft mc, ClientSkillVisuals.Visual v) {
        Entity e = mc.level.getEntity(v.entityId);
        float life = v.progress(0F);
        if (e == null || Float.isNaN(v.yaw) || life >= SWEEP) return;
        var random = mc.level.random;
        float outer = 2.1F + e.getBbWidth() * 0.5F, from = v.variant == 1 ? -80F : 80F;
        org.joml.Quaternionf turn = Axis.YP.rotationDegrees(-v.yaw).mul(Axis.ZP.rotationDegrees(tilt(v.variant)));
        for (int i = 0; i < 3; i++) {
            float a = Mth.lerp(swept(life + random.nextFloat() / v.total), from, -from) * Mth.DEG_TO_RAD;
            float reach = outer - random.nextFloat() * 0.3F, way = -Math.signum(from);
            var at = turn.transform(new org.joml.Vector3f(-Mth.sin(a) * reach, 0F, Mth.cos(a) * reach));
            // on along the cut, and a little outwards
            var go = turn.transform(new org.joml.Vector3f(-Mth.cos(a) * way - Mth.sin(a) * 0.5F, 0F, -Mth.sin(a) * way + Mth.cos(a) * 0.5F))
                    .mul(0.10F + 0.14F * random.nextFloat());
            mc.level.addParticle(com.projectzero.fx.Fx.spark(whiter(v.rgb, 0.4F), 0.5F + 0.4F * random.nextFloat()),
                    e.getX() + at.x, e.getY() + e.getBbHeight() * 0.6 + at.y, e.getZ() + at.z, go.x, go.y + 0.03, go.z);
        }
    }

    /** The part of a slash's life in which its front edge crosses. */
    private static final float SWEEP = 0.35F;

    private static float swept(float life) {
        float left = 1F - Math.min(1F, life / SWEEP);
        return 1F - left * left * left;          // ease out: fast start, settles
    }

    /** Diagonal for the forehand and backhand, upright for the chop. */
    private static float tilt(int variant) {
        return variant == 1 ? 22F : variant == 2 ? -84F : -18F;
    }

    private static int whiter(int rgb, float k) {
        int r = (int) Mth.lerp(k, rgb >> 16 & 0xFF, 255), g = (int) Mth.lerp(k, rgb >> 8 & 0xFF, 255), b = (int) Mth.lerp(k, rgb & 0xFF, 255);
        return r << 16 | g << 8 | b;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        // Forge 52: getPoseStack() is the view Matrix4f.
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getPoseStack());
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        com.projectzero.client.anim.BladeTrail.renderWorld(pose, buffers, cam);

        for (ClientSkillVisuals.Visual v : ClientSkillVisuals.active()) {
            Entity e = mc.level.getEntity(v.entityId);
            if (e == null) continue;
            Vec3 at = e.getPosition(partial).subtract(cam);
            float life = v.progress(partial);
            float r = ((v.rgb >> 16) & 0xFF) / 255F, g = ((v.rgb >> 8) & 0xFF) / 255F, b = (v.rgb & 0xFF) / 255F;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            switch (v.kind) {
                case SHIELD_POP -> shield(pose, buffers, e, partial, life, r, g, b);
                case BUBBLE -> bubble(pose, buffers, e, life, v.age + partial, r, g, b);
                case SLASH -> {
                    if (Float.isNaN(v.yaw)) v.yaw = e.getViewYRot(partial);
                    slash(pose, buffers, e, v.yaw, v.variant, life, r, g, b);
                }
                case TAG -> tag(pose, buffers, mc, e, life, v.rgb == 1);
                case SWORD_RIDE -> swordRide(pose, buffers, mc, e, partial);
                case SWORD_ARRAY -> swordArray(pose, buffers, mc, e, v, partial);
                default -> {}
            }
            pose.popPose();
        }
        buffers.endBatch(RenderType.eyes(EMBLEM));
        buffers.endBatch(RenderType.eyes(BUBBLE));
        buffers.endBatch(RenderType.eyes(SLASH));
        buffers.endBatch();
    }

    // ---- Sword Cultivator (§31) ----

    /** The blade you ride: a sword under the feet, lying flat and pointing where you face, bobbing on the air. */
    private static void swordRide(PoseStack pose, MultiBufferSource buffers, Minecraft mc, Entity e, float partial) {
        float age = e.tickCount + partial;
        float yaw = e instanceof net.minecraft.world.entity.LivingEntity le ? Mth.rotLerp(partial, le.yBodyRotO, le.yBodyRot) : e.getViewYRot(partial);
        pose.pushPose();
        pose.translate(0F, -0.08F + Mth.sin(age * 0.12F) * 0.04F, 0F);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.09F) * 3F));   // rocks under the rider's weight
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        pose.mulPose(Axis.ZP.rotationDegrees(45F));
        pose.scale(2.4F, 2.4F, 2.4F);
        drawSword(pose, buffers, mc, e, swordFor(e));
        pose.popPose();
    }

    /** Swords circling the shoulders, tips out, each one turning on its own as the ring spins. */
    private static void swordArray(PoseStack pose, MultiBufferSource buffers, Minecraft mc, Entity e,
                                   ClientSkillVisuals.Visual v, float partial) {
        int n = Mth.clamp(v.rgb, 1, 12);
        float age = v.age + partial;
        float in = Math.min(1F, age / 8F), out = Math.min(1F, (v.total - age) / 8F);
        float grow = Math.max(0F, Math.min(in, out));
        float radius = 0.6F + 0.8F * grow;
        net.minecraft.world.item.ItemStack sword = swordFor(e);
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n + age * 0.15F;
            pose.pushPose();
            pose.translate(Mth.cos(a) * radius, 1.6F + Mth.sin(age * 0.2F + i) * 0.08F, Mth.sin(a) * radius);
            pose.mulPose(Axis.YP.rotation(Mth.HALF_PI - a));     // +Z points out from the body
            pose.mulPose(Axis.XP.rotationDegrees(70F));          // tip out and a little up
            pose.mulPose(Axis.ZP.rotationDegrees(45F));
            pose.scale(0.9F * grow, 0.9F * grow, 0.9F * grow);
            drawSword(pose, buffers, mc, e, sword);
            pose.popPose();
        }
    }

    /** The rider's own sword when holding one, otherwise a plain steel blade. */
    private static net.minecraft.world.item.ItemStack swordFor(Entity e) {
        if (e instanceof net.minecraft.world.entity.LivingEntity le && le.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem) {
            return le.getMainHandItem();
        }
        return SPARE_SWORD;
    }

    private static final net.minecraft.world.item.ItemStack SPARE_SWORD = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);

    private static void drawSword(PoseStack pose, MultiBufferSource buffers, Minecraft mc, Entity e, net.minecraft.world.item.ItemStack stack) {
        mc.getItemRenderer().renderStatic(stack, net.minecraft.world.item.ItemDisplayContext.FIXED,
                net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, e.getId());
    }

    /** Pops up (overshoot), holds, fades; faces where the caster's body faces, ~1.2 blocks ahead. */
    private static void shield(PoseStack pose, MultiBufferSource buffers, Entity e, float partial, float life,
                               float r, float g, float b) {
        float scale = life < 0.2F ? Mth.lerp(life / 0.2F, 0.4F, 1.15F)
                : life < 0.3F ? Mth.lerp((life - 0.2F) / 0.1F, 1.15F, 1F) : 1F;
        float fade = life < 0.55F ? 1F : 1F - (life - 0.55F) / 0.45F;
        float yaw = e.getViewYRot(partial);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(0, e.getBbHeight() * 0.62, 1.2 + life * 0.35);
        float s = 0.85F * scale;
        quad(pose, buffers.getBuffer(RenderType.eyes(EMBLEM)), s, r * fade, g * fade, b * fade);
    }

    /** A hex-lattice sphere that fades in and out and slowly turns. */
    private static void bubble(PoseStack pose, MultiBufferSource buffers, Entity e, float life, float age,
                               float r, float g, float b) {
        float fadeIn = Math.min(1F, age / 6F);
        float fadeOut = life > 0.85F ? (1F - life) / 0.15F : 1F;
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.25F);
        float k = 0.45F * fadeIn * fadeOut * pulse;
        float radius = Math.max(e.getBbWidth(), e.getBbHeight()) * 0.62F + 0.15F;
        pose.translate(0, e.getBbHeight() / 2F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(age * 1.5F));
        sphere(pose, buffers.getBuffer(RenderType.eyes(BUBBLE)), radius * (0.96F + 0.04F * fadeIn), r * k, g * k, b * k);
    }

    /**
     * A crescent swept around the caster's chest, tracing the blade tip. The front edge crosses in the first 35% of
     * its life: thick and white-hot at the front, drawn out to a thin coloured tail along the outside. Then the tail
     * catches up and the whole arc thins and fades. Additive (eyes), so darker = more transparent.
     */
    private static void slash(PoseStack pose, MultiBufferSource buffers, Entity e, float yaw, int variant, float life,
                              float r, float g, float b) {
        float fade = life < SWEEP ? 1F : 1F - (life - SWEEP) / (1F - SWEEP);
        // Forehand sweeps right to left (matching the arm), backhand left to right, chop top to bottom.
        float from = variant == 1 ? -80F : 80F, lead = Mth.lerp(swept(life), from, -from);
        float tail = Mth.lerp(Math.max(0F, (life - 0.2F) / 0.8F), from, lead);  // tail chases the lead
        if (Math.abs(lead - tail) < 1F || fade <= 0F) return;
        float outer = 2.1F + e.getBbWidth() * 0.5F, thick = 1.25F * (0.35F + 0.65F * fade);
        float hot = fade * fade;
        pose.translate(0, e.getBbHeight() * 0.6, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.ZP.rotationDegrees(tilt(variant)));
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(SLASH));
        PoseStack.Pose p = pose.last();
        int seg = 20;
        float[][] at = new float[seg + 1][];
        for (int i = 0; i <= seg; i++) {
            float t = i / (float) seg, a = Mth.lerp(t, tail, lead) * Mth.DEG_TO_RAD;
            // a crescent: thin at the tail, widest just behind the front, and the front itself rounded off
            float width = thick * t * (t < 0.85F ? 1F : Mth.sqrt(Math.max(0F, 1F - Mth.square((t - 0.85F) / 0.16F))));
            float k = (0.15F + 0.85F * t * t) * Math.min(1F, t * 6F) * fade;
            float white = hot * Mth.clamp((t - 0.55F) / 0.4F, 0F, 1F) * 0.85F;
            // Angle 0 = straight ahead (+Z), positive = to the right.
            at[i] = new float[]{-Mth.sin(a), Mth.cos(a), outer - width, t,
                    Mth.lerp(white, r, 1F) * k, Mth.lerp(white, g, 1F) * k, Mth.lerp(white, b, 1F) * k};
        }
        for (int i = 0; i < seg; i++) {
            float[] m = at[i], n = at[i + 1];
            float[][] q = {{m[0] * m[2], m[1] * m[2], m[3], 0.55F * m[3]}, {n[0] * n[2], n[1] * n[2], n[3], 0.55F * n[3]},
                           {n[0] * outer, n[1] * outer, n[3], 1}, {m[0] * outer, m[1] * outer, m[3], 1}};
            for (int side = 0; side < 2; side++) {
                for (int j = 0; j < 4; j++) {
                    int k = side == 0 ? j : 3 - j;
                    float[] c = q[k], tone = k == 0 || k == 3 ? m : n;
                    vertex(vc, p, c[0], 0, c[1], c[2], c[3], tone[4], tone[5], tone[6], 0, side == 0 ? 1 : -1, 0);
                }
            }
        }
    }

    /** A System-style [WEAK] / [RESIST] tag that rises over the boss and fades. */
    private static void tag(PoseStack pose, MultiBufferSource buffers, Minecraft mc, Entity e, float life, boolean weak) {
        net.minecraft.client.gui.Font font = mc.font;
        String text = weak ? "[WEAK]" : "[RESIST]";
        int rgb = weak ? 0xFFD24A : 0x8FA6C8;
        float fade = life < 0.6F ? 1F : 1F - (life - 0.6F) / 0.4F;
        int alpha = Math.max(8, (int) (255 * fade));
        float pop = life < 0.12F ? Mth.lerp(life / 0.12F, 1.6F, 1F) : 1F;
        pose.translate(0, e.getBbHeight() + 0.75 + life * 0.5, 0);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        float s = 0.028F * pop;
        pose.scale(s, -s, s);
        float x = -font.width(text) / 2F;
        font.drawInBatch(text, x, 0, (alpha << 24) | rgb, false, pose.last().pose(), buffers,
                net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, (int) (0x55 * fade) << 24, 0xF000F0);
    }

    private static void quad(PoseStack pose, VertexConsumer vc, float s, float r, float g, float b) {
        PoseStack.Pose p = pose.last();
        float[][] front = {{-s, -s, 0, 1}, {s, -s, 1, 1}, {s, s, 1, 0}, {-s, s, 0, 0}};
        for (float[] c : front) vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, 1);
        for (int i = 3; i >= 0; i--) { float[] c = front[i]; vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, -1); }
    }

    private static void sphere(PoseStack pose, VertexConsumer vc, float rad, float r, float g, float b) {
        PoseStack.Pose p = pose.last();
        int lon = 24, lat = 14;
        for (int i = 0; i < lat; i++) {
            float v0 = i / (float) lat, v1 = (i + 1) / (float) lat;
            float t0 = Mth.PI * v0, t1 = Mth.PI * v1;
            for (int j = 0; j < lon; j++) {
                float u0 = j / (float) lon, u1 = (j + 1) / (float) lon;
                float p0 = Mth.TWO_PI * u0, p1 = Mth.TWO_PI * u1;
                float[][] q = {pt(t0, p0), pt(t0, p1), pt(t1, p1), pt(t1, p0)};
                float[][] uv = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};   // textures clamp, so no tiling
                // Both sides, so it shows from inside (first person) and outside.
                for (int k = 0; k < 4; k++) vertex(vc, p, q[k][0] * rad, q[k][1] * rad, q[k][2] * rad, uv[k][0], uv[k][1], r, g, b, q[k][0], q[k][1], q[k][2]);
                for (int k = 3; k >= 0; k--) vertex(vc, p, q[k][0] * rad, q[k][1] * rad, q[k][2] * rad, uv[k][0], uv[k][1], r, g, b, -q[k][0], -q[k][1], -q[k][2]);
            }
        }
    }

    private static float[] pt(float theta, float phi) {
        return new float[] {Mth.sin(theta) * Mth.cos(phi), Mth.cos(theta), Mth.sin(theta) * Mth.sin(phi)};
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v,
                               float r, float g, float b, float nx, float ny, float nz) {
        vc.addVertex(p, x, y, z).setColor(r, g, b, 1F).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0).setNormal(p, nx, ny, nz);
    }
}
