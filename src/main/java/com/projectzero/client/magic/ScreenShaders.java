package com.projectzero.client.magic;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.magic.MagicRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Screen shaders for big spells (owner exception, 2026-12-06: screen shaders allowed for magic only).
 * One post pass of our own ({@code shaders/program/spell_burst.fsh}): a shockwave ring that bends the
 * picture as it rolls out from the spell, a bloom burst, and a white release flash. Only full-charge
 * releases and ultimates start it. Client option {@code magic.screenShaders} (default on) turns it off
 * cleanly; it also stays off when a shader-pack mod (Iris, Oculus) is loaded, or if the pass fails to load.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ScreenShaders {
    private ScreenShaders() {}

    private static final net.minecraft.resources.ResourceLocation CHAIN = ProjectZero.id("shaders/post/spell_burst.json");

    private static PostChain chain;
    private static boolean failed;
    private static int chainW, chainH;
    private static Boolean shaderMod;

    private static int bloomTicks, bloomTotal = 1, rippleTicks, rippleTotal = 1, flashTicks, flashTotal = 1;
    private static float bloomStrength;
    private static Vec3 rippleAt;

    public static boolean enabled() {
        if (shaderMod == null) shaderMod = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
        return !failed && !shaderMod && ClientConfig.SCREEN_SHADERS.get();
    }

    /** A full-charge release or an ultimate: bloom, a shockwave ring from {@code at}, and a short flash. */
    public static void burst(Vec3 at, float strength, boolean flash) {
        if (!enabled()) return;
        bloomTicks = bloomTotal = MagicRules.SHADER_BLOOM_TICKS;
        bloomStrength = Math.max(bloomTicks > 0 ? bloomStrength : 0F, strength);
        rippleTicks = rippleTotal = MagicRules.SHADER_RIPPLE_TICKS;
        rippleAt = at;
        if (flash && ClientConfig.SPELL_FLASHES.get()) flashTicks = flashTotal = MagicRules.SHADER_FLASH_TICKS;
    }

    private static boolean preloaded;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!preloaded && mc.getOverlay() == null && enabled()) {
            // Load (and compile) the pass once up front, so a broken shader shows in the log at start-up.
            preloaded = true;
            if (chain(mc) != null) ProjectZero.LOGGER.info("Screen shaders: {} loaded", CHAIN);
        }
        if (mc.isPaused()) return;
        if (bloomTicks > 0) bloomTicks--;
        if (rippleTicks > 0) rippleTicks--;
        if (flashTicks > 0) flashTicks--;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        bloomTicks = rippleTicks = flashTicks = 0;
        // Reload the pass next time (resource packs may have changed in between).
        if (chain != null) chain.close();
        chain = null;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        if (bloomTicks <= 0 && rippleTicks <= 0 && flashTicks <= 0) return;
        if (!enabled()) return;
        Minecraft mc = Minecraft.getInstance();
        PostChain pc = chain(mc);
        if (pc == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        float bloom = bloomTicks > 0 ? bloomStrength * Math.max(0F, (bloomTicks - partial) / bloomTotal) : 0F;
        float ripple = rippleTicks > 0 ? 1F - Math.max(0F, (rippleTicks - partial) / rippleTotal) : 0F;
        float flash = flashTicks > 0 ? 0.55F * Math.max(0F, (flashTicks - partial) / flashTotal) : 0F;
        float cx = 0.5F, cy = 0.5F;
        if (rippleTicks > 0 && rippleAt != null) {
            Vec3 cam = event.getCamera().getPosition();
            Vector4f v = new Vector4f((float) (rippleAt.x - cam.x), (float) (rippleAt.y - cam.y), (float) (rippleAt.z - cam.z), 1F);
            Matrix4f view = new Matrix4f(event.getPoseStack());
            v.mul(view);
            v.mul(event.getProjectionMatrix());
            if (v.w > 0.05F) {
                cx = Mth.clamp(v.x / v.w * 0.5F + 0.5F, -0.5F, 1.5F);
                cy = Mth.clamp(v.y / v.w * 0.5F + 0.5F, -0.5F, 1.5F);
            } else {
                ripple = 0F; // behind the camera: no ring
            }
        }
        pc.setUniform("Bloom", bloom);
        pc.setUniform("Ripple", ripple);
        pc.setUniform("CenterX", cx);
        pc.setUniform("CenterY", cy);
        pc.setUniform("Flash", flash);
        pc.process(partial);
        mc.getMainRenderTarget().bindWrite(false);
    }

    private static PostChain chain(Minecraft mc) {
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        if (chain == null) {
            try {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), CHAIN);
            } catch (Exception ex) {
                failed = true;
                ProjectZero.LOGGER.warn("Screen shaders: could not load {}; big-spell shaders are off", CHAIN, ex);
                return null;
            }
            chainW = chainH = -1;
        }
        if (w != chainW || h != chainH) {
            chain.resize(w, h);
            chainW = w;
            chainH = h;
        }
        return chain;
    }
}
