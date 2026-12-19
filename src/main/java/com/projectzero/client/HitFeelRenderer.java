package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

/**
 * Client half of {@code HitJuice}: the victim's white flash and shake-in-place (our hitstop, since
 * the server never pauses), the caster's small camera shake and the finisher FOV punch-in.
 * Since §29b it also draws the victim's flinch away from the blow and the hot or dusty rim tick.
 * Limits follow the game-feel skill: shake at most 0.5 degrees, at most 6 ticks; both toggle in config.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HitFeelRenderer {
    private HitFeelRenderer() {}

    /** White-flash ticks at the start of a hit reaction. */
    private static final int FLASH_TICKS = 2;
    private static final int WHITE = OverlayTexture.pack(OverlayTexture.u(1F), 10);
    /**
     * The rim tick after the flash (§29b): red-hot for cuts (the hurt-red overlay drawn full-bright
     * with a warm tint, so it glows instead of the usual dull red), a pale dusty wash for blunt hits.
     */
    private static final int HOT = OverlayTexture.pack(0, 3);
    private static final int HOT_TINT = 0xFFC88A;
    private static final int DUST = OverlayTexture.pack(OverlayTexture.u(0.35F), 10);
    private static final int DUST_TINT = 0xB4AA9C;
    private static boolean rendering;

    /** FLINCH bits, as packed by {@code HitJuice.flinchBits}. */
    private static final int RIM_HOT = 1, RIM_DUST = 2;
    private static final int BOSS = 1 << 12, NO_FLASH = 1 << 13, NO_BLOOD = 1 << 14, NO_REACTION = 1 << 15;

    /** Tilt in degrees for light, heavy and finisher hits, and how far the body steps back. */
    private static final float[] TILT = {5F, 10F, 15F};
    private static final float[] STEP = {0.03F, 0.10F, 0.16F};
    private static final float[] DIP = {0F, 0.04F, 0.07F};

    /** True when the hitter turned the blood layer off (/pz feel layers) for this entity's latest hit. */
    public static boolean bloodOff(int entityId) {
        ClientSkillVisuals.Visual f = ClientSkillVisuals.find(entityId, ClientSkillVisuals.Kind.FLINCH);
        return f != null && (f.rgb & NO_BLOOD) != 0;
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (rendering) return;
        int id = event.getEntity().getId();
        ClientSkillVisuals.Visual flash = ClientSkillVisuals.find(id, ClientSkillVisuals.Kind.HIT_FLASH);
        ClientSkillVisuals.Visual flinch = ClientSkillVisuals.find(id, ClientSkillVisuals.Kind.FLINCH);
        boolean flashOn = ClientConfig.HIT_FLASH.get();
        boolean flinchOn = flinch != null && (flinch.rgb & NO_REACTION) == 0 && flashOn;
        if ((flash == null || !flashOn) && !flinchOn) return;
        event.setCanceled(true);
        rerender(event, flashOn ? flash : null, flinch, flinchOn);
    }

    private static <T extends LivingEntity, M extends EntityModel<T>> void rerender(RenderLivingEvent.Pre<T, M> event,
                                                                                  ClientSkillVisuals.Visual v,
                                                                                  ClientSkillVisuals.Visual flinch,
                                                                                  boolean flinchOn) {
        @SuppressWarnings("unchecked") T e = (T) event.getEntity();
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        int bits = flinch == null ? 0 : flinch.rgb;
        boolean reaction = flinch == null || (bits & NO_REACTION) == 0;
        pose.pushPose();
        if (v != null && reaction) {
            // Shake in place: a fast, decaying jitter, bigger for heavier tiers (longer visuals).
            float t = v.age + partial;
            float strength = 1F - v.progress(partial);
            float amp = 0.035F * Math.min(3, v.total / 2F) * strength;
            pose.translate(Mth.sin(t * 9.1F + e.getId()) * amp, 0, Mth.cos(t * 7.3F + e.getId()) * amp);
        }
        if (flinchOn) flinch(pose, flinch, partial);
        MultiBufferSource buffers = event.getMultiBufferSource();
        boolean flash = v != null && (bits & NO_FLASH) == 0;
        if (flash && v.age < FLASH_TICKS) {
            buffers = overlay(buffers, WHITE, -1, false);
        } else if (flash && v.age == FLASH_TICKS) {
            int rim = (bits >> 10) & 3;
            if (rim == RIM_HOT) buffers = overlay(buffers, HOT, HOT_TINT, true);
            else if (rim == RIM_DUST) buffers = overlay(buffers, DUST, DUST_TINT, false);
        }
        rendering = true;
        try {
            float yaw = Mth.lerp(partial, e.yRotO, e.getYRot());
            event.getRenderer().render(e, yaw, partial, pose, buffers, event.getPackedLight());
        } finally {
            rendering = false;
            pose.popPose();
        }
    }

    /**
     * Layer 1 of the heavy hit recipe: the whole body tips away from the blow about its feet, steps
     * back and dips at the knees on heavy hits. Snaps in over 2 ticks, holds through the hitstop,
     * then settles. Bosses only give a little, so their attack reads stay clean.
     */
    private static void flinch(PoseStack pose, ClientSkillVisuals.Visual f, float partial) {
        int bits = f.rgb;
        int w = Math.min(2, (bits >> 8) & 3);
        float yaw = (bits & 0xFF) / 256F * Mth.TWO_PI;
        float dx = Mth.cos(yaw), dz = Mth.sin(yaw);
        int hold = Math.max(0, f.total - com.projectzero.skills.HitJuice.FLINCH_RECOVERY);
        float t = f.age + partial;
        float k;
        if (t < 2F) k = t / 2F;
        else if (t < 2F + hold) k = 1F;
        else {
            float r = Math.min(1F, (t - 2F - hold) / Math.max(1F, f.total - 2F - hold));
            k = (1F - r) * (1F - r);
        }
        float scale = (bits & BOSS) != 0 ? 0.35F : 1F;
        float angle = TILT[w] * scale * k * Mth.DEG_TO_RAD;
        pose.translate(dx * STEP[w] * scale * k, 0, dz * STEP[w] * scale * k);
        // Positive rotation about (dz, 0, -dx) tips the top of the body toward the hit direction.
        pose.mulPose(new Quaternionf().rotateAxis(angle, dz, 0, -dx));
        float dip = DIP[w] * scale * k;
        if (dip > 0F) pose.scale(1F + dip * 0.3F, 1F - dip, 1F + dip * 0.3F);
    }

    /** Wraps buffers so every vertex uses the given overlay, and optionally multiplies its colour. */
    private static MultiBufferSource overlay(MultiBufferSource source, int overlay, int tint, boolean fullBright) {
        return type -> new Overlay(source.getBuffer(type), overlay, tint, fullBright);
    }

    private record Overlay(VertexConsumer d, int overlay, int tint, boolean fullBright) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { d.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            if (tint != -1) {
                r = r * ((tint >> 16) & 0xFF) / 255;
                g = g * ((tint >> 8) & 0xFF) / 255;
                b = b * (tint & 0xFF) / 255;
            }
            d.setColor(r, g, b, a);
            return this;
        }
        @Override public VertexConsumer setUv(float u, float v) { d.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { d.setUv1(overlay & 0xFFFF, overlay >> 16 & 0xFFFF); return this; }
        @Override public VertexConsumer setUv2(int u, int v) {
            if (fullBright) d.setUv2(0xF0, 0xF0); else d.setUv2(u, v);
            return this;
        }
        @Override public VertexConsumer setNormal(float x, float y, float z) { d.setNormal(x, y, z); return this; }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientConfig.SCREEN_SHAKE.get()) return;
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(mc.player.getId(), ClientSkillVisuals.Kind.SHAKE);
        if (v == null) return;
        float partial = (float) event.getPartialTick();
        float t = v.age + partial;
        float decay = 1F - v.progress(partial);
        float amp = 0.5F * decay * decay;
        event.setPitch(event.getPitch() + Mth.sin(t * 2.9F) * amp);
        event.setYaw(event.getYaw() + Mth.cos(t * 3.7F) * amp);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientConfig.SCREEN_SHAKE.get()) return;
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(mc.player.getId(), ClientSkillVisuals.Kind.PUNCH);
        if (v == null) return;
        float p = v.progress((float) event.getPartialTick());
        // Pinch in hard on contact, ease back out.
        float k = (1F - p) * (1F - p);
        event.setFOV(event.getFOV() * (1.0 - 0.07 * k));
    }
}
