package com.projectzero.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.ProjectZero;
import com.projectzero.den.shade.Shades;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How a raised monster looks (DESIGN-DOCUMENT §9g): its own skin drained to near black with a violet edge light, its eyes
 * and seams burning blue-violet. The dark skin is made from the living one the first time it is needed, so every monster
 * has one, whatever renderer it uses. The den bosses have painted ones and are not touched here.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShadeShroud {
    private ShadeShroud() {}

    private static final Pattern TEXTURE = Pattern.compile("Optional\\[([a-z0-9_.-]+:[a-z0-9_./-]+)]");
    /** What each render type becomes; a type that has no entity skin in it stays itself. */
    private static final Map<RenderType, RenderType> DARK = new HashMap<>();
    private static boolean rendering;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        if (rendering || !Shades.wearsShadow(event.getEntity().getId())) return;
        event.setCanceled(true);
        again(event);
    }

    private static <T extends LivingEntity, M extends EntityModel<T>> void again(RenderLivingEvent.Pre<T, M> event) {
        @SuppressWarnings("unchecked") T e = (T) event.getEntity();
        rendering = true;
        try {
            float partial = event.getPartialTick();
            event.getRenderer().render(e, Mth.lerp(partial, e.yRotO, e.getYRot()), partial, event.getPoseStack(), shrouded(event.getMultiBufferSource()), event.getPackedLight());
        } finally {
            rendering = false;
        }
    }

    public static MultiBufferSource shrouded(MultiBufferSource buffers) { return type -> buffers.getBuffer(DARK.computeIfAbsent(type, ShadeShroud::darken)); }

    private static RenderType darken(RenderType type) {
        String s = type.toString();
        Matcher m = TEXTURE.matcher(s);
        if (!m.find()) return type;
        ResourceLocation skin = ResourceLocation.parse(m.group(1));
        if (!skin.getPath().startsWith("textures/entity") && !skin.getPath().startsWith("textures/models")) return type;
        boolean glow = s.startsWith("RenderType[eyes") || s.contains("emissive");
        ResourceLocation dark = paint(skin, glow);
        return dark == null ? type : glow ? RenderType.eyes(dark) : RenderType.entityCutoutNoCull(dark);
    }

    private static ResourceLocation paint(ResourceLocation skin, boolean glow) {
        Minecraft mc = Minecraft.getInstance();
        // A monster with a painted dark skin beside its living one wears that (the ancient dragons).
        ResourceLocation painted = skin.withPath(p -> p.endsWith("_glow.png") ? p.replace("_glow.png", "_raised_glow.png") : p.replace(".png", "_raised.png"));
        if (mc.getResourceManager().getResource(painted).isPresent()) return painted;
        var resource = mc.getResourceManager().getResource(skin);
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().open()) {
            NativeImage im = NativeImage.read(in);
            float[] range = glow ? new float[]{0, 1} : range(im);
            for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
                int c = im.getPixelRGBA(x, y), a = FastColor.ABGR32.alpha(c);
                if (a == 0) continue;
                float r, g, b;
                if (glow) {
                    float l = Math.max(FastColor.ABGR32.red(c), Math.max(FastColor.ABGR32.green(c), FastColor.ABGR32.blue(c))) / 255F, hot = Math.max(0, l - 0.7F);
                    r = l * 120 + hot * 260;
                    g = l * 96 + hot * 320;
                    b = l * 255;
                } else {
                    float l = Mth.clamp((light(c) - range[0]) / Math.max(range[1] - range[0], 0.05F), 0, 1), k = (float) Math.pow(l, 1.3), hot = Math.max(0, l - 0.86F);
                    r = 9 + k * 62 + hot * 330;
                    g = 8 + k * 52 + hot * 260;
                    b = 18 + k * 118 + hot * 560;
                }
                im.setPixelRGBA(x, y, FastColor.ABGR32.color(a, Math.min(255, (int) b), Math.min(255, (int) g), Math.min(255, (int) r)));
            }
            ResourceLocation id = ProjectZero.id("shade/" + (glow ? "glow/" : "skin/") + skin.getNamespace() + "/" + skin.getPath());
            mc.getTextureManager().register(id, new DynamicTexture(im));
            return id;
        } catch (java.io.IOException e) {
            ProjectZero.LOGGER.warn("No shadow skin for {}", skin, e);
            return null;
        }
    }

    private static float light(int c) { return (FastColor.ABGR32.red(c) * 0.3F + FastColor.ABGR32.green(c) * 0.59F + FastColor.ABGR32.blue(c) * 0.11F) / 255F; }

    /** The dark and the light end of a skin, without its few extreme pixels. */
    private static float[] range(NativeImage im) {
        float[] all = new float[im.getWidth() * im.getHeight()];
        int n = 0;
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
            int c = im.getPixelRGBA(x, y);
            if (FastColor.ABGR32.alpha(c) > 0) all[n++] = light(c);
        }
        if (n == 0) return new float[]{0, 1};
        Arrays.sort(all, 0, n);
        return new float[]{all[(int) (n * 0.04)], all[Math.min(n - 1, (int) (n * 0.97))]};
    }
}
