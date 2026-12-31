package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.gates.red.RedGateService;
import com.projectzero.gates.red.Searchlights;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What only the client sees of the later red gate worlds (§28b, §29f): the lamps that sweep the Underside, the Quiet
 * After losing its sounds as it fades, and the one time the System's window tears.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RedWorldFx {
    private RedWorldFx() {}

    private static final int GLITCH_TICKS = 130;

    private static int glitch = -1;
    private static boolean glitched;
    private static String lastWorld = "";

    private static boolean in(String world) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension().equals(RedGateService.RED_GATE) && world.equals(ClientRedGateCache.worldId());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        String world = ClientRedGateCache.worldId();
        if (!world.equals(lastWorld)) {
            lastWorld = world;
            if (world.equals("quiet_after") && !glitched) {
                glitched = true;
                glitch = GLITCH_TICKS;
            }
        }
        if (glitch >= 0) {
            if (mc.player != null && glitch % 9 == 0 && glitch < GLITCH_TICKS - 20)
                mc.level.playLocalSound(mc.player, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, 0.25F, 0.5F + mc.level.random.nextFloat());
            glitch--;
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        glitch = -1;
        glitched = false;
        lastWorld = "";
    }

    // ---------------------------------------------------------------- the Quiet After

    /** Small sounds go first, then steps and wind; voices of anything that can hurt you are never taken. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (event.getSound() == null || !in("quiet_after")) return;
        float gone = ClientRedGateCache.hazardLevel(0F);
        SoundSource s = event.getSound().getSource();
        float share = s == SoundSource.AMBIENT || s == SoundSource.WEATHER || s == SoundSource.NEUTRAL ? gone * 1.5F : s == SoundSource.BLOCKS || s == SoundSource.PLAYERS ? gone - 0.35F : 0F;
        if (share > 0F && Math.random() < share) event.setSound(null);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(RedGateService.RED_GATE)) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && in("underside")) beams(mc, event.getCamera().getPosition(), partial);
    }

    // ---------------------------------------------------------------- the lamps over the Underside

    private static final int SIDES = 14;

    private static void beams(Minecraft mc, Vec3 cam, float partial) {
        if (mc.player == null) return;
        BlockPos origin = new BlockPos(Math.round((float) mc.player.getX() / RedGateRules.REGION_STRIDE) * RedGateRules.REGION_STRIDE, RedGateRules.LAGOON_WATER_Y, 0);
        Vec3 o = Vec3.atLowerCornerOf(origin).subtract(cam);
        double ticks = ClientRedGateCache.interpolatedTicks(partial);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        PoseStack.Pose pose = new PoseStack().last();
        float caught = ClientRedGateCache.hazardLevel(partial);
        for (int i = 0; i < Searchlights.COUNT; i++) {
            Vec3 top = Searchlights.lamp(i).add(o), foot = Searchlights.pool(i, ticks).add(o);
            double far = Math.hypot(foot.x, foot.z);
            if (far > 190) continue;
            float near = (float) Mth.clamp(1.15 - far / 170, 0, 1);
            // Two shells, the inner one brighter: it reads as light in dust rather than as a cone.
            cone(pose, out, top, foot, Searchlights.POOL, 0.055F * near, caught);
            cone(pose, out, top, foot, Searchlights.POOL * 0.55, 0.075F * near, caught);
            disc(pose, out, foot.add(0, 0.12, 0), Searchlights.POOL, 0.20F * near, caught);
            disc(pose, out, top, 1.4, 0.9F * near, caught);
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void put(PoseStack.Pose pose, VertexConsumer out, Vec3 p, float a, float red) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(1F, 0.95F - 0.45F * red, 0.82F - 0.6F * red, a);
    }

    private static void cone(PoseStack.Pose pose, VertexConsumer out, Vec3 top, Vec3 foot, double r, float a, float red) {
        for (int k = 0; k < SIDES; k++) {
            double a0 = k * Math.PI * 2 / SIDES, a1 = (k + 1) * Math.PI * 2 / SIDES;
            Vec3 t0 = top.add(Math.cos(a0) * 0.7, 0, Math.sin(a0) * 0.7), t1 = top.add(Math.cos(a1) * 0.7, 0, Math.sin(a1) * 0.7);
            Vec3 f0 = foot.add(Math.cos(a0) * r, 0, Math.sin(a0) * r), f1 = foot.add(Math.cos(a1) * r, 0, Math.sin(a1) * r);
            for (int turn = 0; turn < 2; turn++) {                                                             // seen from outside and from inside
                Vec3 p = turn == 0 ? t0 : t1, q = turn == 0 ? t1 : t0, m = turn == 0 ? f1 : f0, n = turn == 0 ? f0 : f1;
                put(pose, out, p, a * 1.6F, red); put(pose, out, q, a * 1.6F, red); put(pose, out, m, a * 0.5F, red); put(pose, out, n, a * 0.5F, red);
            }
        }
    }

    private static void disc(PoseStack.Pose pose, VertexConsumer out, Vec3 mid, double r, float a, float red) {
        for (int k = 0; k < SIDES; k++) for (int turn = -1; turn <= 1; turn += 2) {
            double a0 = turn * k * Math.PI * 2 / SIDES, a1 = turn * (k + 1) * Math.PI * 2 / SIDES;
            Vec3 e0 = mid.add(Math.cos(a0) * r, 0, Math.sin(a0) * r), e1 = mid.add(Math.cos(a1) * r, 0, Math.sin(a1) * r);
            put(pose, out, mid, a, red); put(pose, out, mid, a, red); put(pose, out, e0, 0F, red); put(pose, out, e1, 0F, red);
        }
    }

    // ---------------------------------------------------------------- the System is not sure

    /** The blue window comes up, says its line, says it again, and tears. Called from {@link RedGateClockOverlay}. */
    static void renderHud(GuiGraphics g, float partial) {
        if (glitch < 0) return;
        Minecraft mc = Minecraft.getInstance();
        float t = GLITCH_TICKS - glitch + partial, out = Mth.clamp((GLITCH_TICKS - t) / 12F, 0F, 1F), open = Mth.clamp(t / 7F, 0F, 1F);
        int w = 208, h = (int) (74 * open * (0.25F + 0.75F * out)), cx = mc.getWindow().getGuiScaledWidth() / 2, cy = mc.getWindow().getGuiScaledHeight() / 3;
        if (h < 4) return;
        RandomSource r = RandomSource.create((long) (t / 3) * 31L);
        float torn = Mth.clamp((t - 34) / 40F, 0F, 1F);
        // Loose plus signs, as if the window's grid had come away from it.
        for (int i = 0; i < 26 * torn; i++) {
            int x = cx + r.nextInt(360) - 180, y = cy + r.nextInt(170) - 85;
            g.drawString(mc.font, "+", x, y, (int) (out * (70 + r.nextInt(150))) << 24 | 0x6FD8FF, false);
        }
        int slices = 6;
        for (int i = 0; i < slices; i++) {
            int y0 = cy - h / 2 + h * i / slices, y1 = cy - h / 2 + h * (i + 1) / slices, off = r.nextFloat() < torn * 0.7F ? (int) ((r.nextFloat() - 0.5F) * 46 * torn) : 0;
            g.enableScissor(0, y0, mc.getWindow().getGuiScaledWidth(), y1);
            window(g, mc, cx - w / 2 + off, cy - h / 2, w, h, t, off != 0 && r.nextBoolean(), out);
            g.disableScissor();
        }
    }

    private static void window(GuiGraphics g, Minecraft mc, int x, int y, int w, int h, float t, boolean red, float out) {
        int a = (int) (out * 225) << 24, line = (int) (out * 255) << 24 | (red ? 0xFF5A6E : 0x3FD0FF);
        g.fill(x, y, x + w, y + h, a | 0x0A1220);
        g.renderOutline(x, y, w, h, line);
        if (h < 60 || out < 0.1F) return;
        g.drawString(mc.font, Component.translatable("system.projectzero.glitch.title"), x + 8, y + 8, line, false);
        int said = t < 34 ? 1 : t < 52 ? 2 : t < 66 ? 3 : 4;
        for (int i = 0; i < said; i++) g.drawString(mc.font, Component.translatable(i == 3 ? "system.projectzero.glitch.last" : "system.projectzero.glitch.line"), x + 8, y + 22 + i * 11, (int) (out * 255) << 24 | (i == 0 ? 0xFFFFFF : i == 3 ? 0xFFB0B8 : 0x9FC4D8), false);
    }
}
