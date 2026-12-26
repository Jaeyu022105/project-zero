package com.projectzero.client.magic;

import com.projectzero.ProjectZero;
import com.projectzero.fx.Fx;
import com.projectzero.magic.MagicElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of conjured weather (MAGIC-COMBAT-PLAN §7b): rain, snow, heat shimmer or spores fall
 * only inside the zone, a misty wall marks its edge, and the fog takes the zone's tint with a soft
 * edge. Everything is drawn from {@link ClientWeatherZones}; the vanilla weather is never touched.
 * A real cloud layer hangs over each zone (owner, 2026-12-06): overlapping puffs tinted by element,
 * thick in the middle and thinning to nothing over the last blocks of the edge, drifting with the wind.
 * TODO(claude-art): wind sway on grass and leaves.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WeatherZoneClientFx {
    private WeatherZoneClientFx() {}

    /** How strongly the player feels the zone, 0..1, eased over the last 8 blocks of the edge. */
    private static float inside, insideO;
    private static int insideElement = -1;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (mc.isPaused()) return;
        ClientWeatherZones.tick();
        insideO = inside;
        if (level == null || player == null) {
            inside = 0;
            return;
        }
        ClientWeatherZones.Zone here = ClientWeatherZones.at(player.getX(), player.getZ());
        float target = 0;
        if (here != null) {
            double dist = Math.sqrt(Mth.square(player.getX() - here.v.x()) + Mth.square(player.getZ() - here.v.z()));
            target = (float) Mth.clamp((here.v.radius() - dist) / 8.0, 0.0, 1.0);
            target *= Math.min(1F, here.ticksLeft / 40F);
            insideElement = here.v.element();
        }
        inside += (target - inside) * 0.08F;
        if (ClientWeatherZones.zones().isEmpty()) return;
        ParticleStatus ps = mc.options.particles().get();
        if (ps == ParticleStatus.MINIMAL) return;
        int samples = ps == ParticleStatus.DECREASED ? 14 : 40;
        RandomSource r = level.random;
        // Weather inside the zone, around the player.
        for (int i = 0; i < samples; i++) {
            double x = player.getX() + (r.nextDouble() - 0.5) * 36, z = player.getZ() + (r.nextDouble() - 0.5) * 36;
            ClientWeatherZones.Zone zone = ClientWeatherZones.at(x, z);
            if (zone == null) continue;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            double top = Math.max(ground, player.getY() + 10 + r.nextDouble() * 6);
            MagicElement el = MagicElement.byId(zone.v.element());
            switch (el) {
                case STORM -> level.addParticle(Fx.drop(0x9DB8D8, 0.9F), x, top, z, 0.06, -0.9, 0.02);
                case FROST -> level.addParticle(ParticleTypes.SNOWFLAKE, x, top - 4, z, 0.18, -0.12, 0.06);
                case SUN -> {
                    if (i % 3 == 0) level.addParticle(Fx.glow(0xFFE6B0, 0.5F), x, ground + 0.2 + r.nextDouble() * 1.5, z, 0, 0.03, 0);
                }
                case BLIGHT -> {
                    if (i % 2 == 0) level.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, x, ground + 0.5 + r.nextDouble() * 3, z, 0, 0, 0);
                    else if (i % 5 == 1) level.addParticle(Fx.mote(0x6BBF3A, 1.4F), x, ground + 0.4, z, 0, 0.005, 0);
                }
                case HEX -> {
                    // Dusk: slow violet motes sinking out of a dimmed sky.
                    if (i % 3 == 0) level.addParticle(Fx.mote(0x6E2BB8, 1.6F), x, ground + 1 + r.nextDouble() * 6, z, 0, -0.01, 0);
                }
                case SOUL -> {
                    // Pale mist low on the ground and wisps drifting up.
                    if (i % 2 == 0) level.addParticle(Fx.mote(0xCFEFEA, 2.0F), x, ground + 0.3 + r.nextDouble() * 0.6, z, 0.01, 0, 0);
                    else if (i % 7 == 1) level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, ground + 0.5 + r.nextDouble() * 3, z, 0, 0.02, 0);
                }
                default -> {}
            }
        }
        // A misty wall at the edge when the player is near it.
        for (ClientWeatherZones.Zone zone : ClientWeatherZones.zones()) {
            double dx = player.getX() - zone.v.x(), dz = player.getZ() - zone.v.z();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (Math.abs(dist - zone.v.radius()) > 40) continue;
            double base = Math.atan2(dz, dx);
            int rgb = edgeColor(MagicElement.byId(zone.v.element()));
            for (int i = 0; i < samples / 4; i++) {
                double a = base + (r.nextDouble() - 0.5) * 0.9;
                double x = zone.v.x() + Math.cos(a) * zone.v.radius(), z = zone.v.z() + Math.sin(a) * zone.v.radius();
                level.addParticle(Fx.mote(rgb, 2.2F), x, player.getY() - 2 + r.nextDouble() * 18, z, 0, -0.01, 0);
            }
        }
        // The zone's sound bed. TODO(sound): our own wind, blizzard, heat hum and spore hiss.
        if (here != null && level.getGameTime() % 15 == 0 && MagicElement.byId(here.v.element()) == MagicElement.STORM) {
            level.playLocalSound(player.getX(), player.getY() + 4, player.getZ(), SoundEvents.WEATHER_RAIN,
                    SoundSource.WEATHER, 0.25F * inside, 0.6F + r.nextFloat() * 0.2F, false);
        }
    }

    private static int edgeColor(MagicElement el) {
        return switch (el) {
            case STORM -> 0x4A5468;
            case FROST -> 0xE8F4FF;
            case SUN -> 0xFFD48A;
            case BLIGHT -> 0x6E8F3A;
            case HEX -> 0x2A1840;
            case SOUL -> 0xCFEFEA;
            default -> el.edge;
        };
    }

    private static int tint(MagicElement el) {
        return switch (el) {
            case STORM -> 0x2E3644;
            case FROST -> 0xDDE8F2;
            case SUN -> 0xFFE2A8;
            case BLIGHT -> 0x5E7A34;
            case HEX -> 0x1E1430;
            case SOUL -> 0xC8E2E0;
            default -> el.edge;
        };
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float k = Mth.lerp((float) event.getPartialTick(), insideO, inside);
        if (k < 0.01F || insideElement < 0) return;
        int rgb = tint(MagicElement.byId(insideElement));
        float s = 0.6F * k;
        event.setRed(Mth.lerp(s, event.getRed(), ((rgb >> 16) & 0xFF) / 255F));
        event.setGreen(Mth.lerp(s, event.getGreen(), ((rgb >> 8) & 0xFF) / 255F));
        event.setBlue(Mth.lerp(s, event.getBlue(), (rgb & 0xFF) / 255F));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        float k = Mth.lerp((float) event.getPartialTick(), insideO, inside);
        if (k < 0.01F || insideElement < 0) return;
        MagicElement el = MagicElement.byId(insideElement);
        // Whiteout and Miasma close the view in; a Tempest darkens it a little; a Heatwave leaves it clear.
        float far = switch (el) {
            case FROST -> 40F;
            case BLIGHT -> 56F;
            case STORM -> 96F;
            case HEX -> 80F;
            case SOUL -> 64F;
            default -> event.getFarPlaneDistance();
        };
        if (far >= event.getFarPlaneDistance()) return;
        float end = com.projectzero.client.farview.FarRenderer.between(k, event.getFarPlaneDistance(), far);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), end * 0.2F));
        event.setFarPlaneDistance(end);
        event.setCanceled(true);
    }

    // ---- cloud layer ----

    private static final net.minecraft.resources.ResourceLocation CLOUD = ProjectZero.id("textures/environment/zone_cloud.png");
    /** Puff grid spacing, puff half-size, soft edge width and draw distance (blocks). */
    private static final float SPACING = 7F, PUFF = 6.5F, EDGE = 16F, DRAW = 192F;

    /** Cloud colour and opacity per element; Heatwave keeps a clear sky (a faint, high haze only). */
    private static int cloudColor(MagicElement el) {
        return switch (el) {
            case STORM -> 0x3C4352;
            case FROST -> 0xE6EEF6;
            case SUN -> 0xFFE9C4;
            case BLIGHT -> 0x6F7F3A;
            case HEX -> 0x2A1A3E;
            case SOUL -> 0xC9E4E0;
            default -> 0xB0B8C4;
        };
    }

    private static float cloudAlpha(MagicElement el) {
        return switch (el) {
            case STORM, HEX -> 0.9F;
            case FROST -> 0.8F;
            case BLIGHT -> 0.75F;
            case SOUL -> 0.55F;
            case SUN -> 0.18F;
            default -> 0.6F;
        };
    }

    @SubscribeEvent
    public static void onRenderLevel(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        if (ClientWeatherZones.zones().isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        net.minecraft.world.phys.Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        com.mojang.blaze3d.vertex.PoseStack pose = new com.mojang.blaze3d.vertex.PoseStack();
        pose.mulPose(event.getPoseStack());
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        net.minecraft.client.renderer.RenderType type = net.minecraft.client.renderer.RenderType.entityTranslucent(CLOUD);
        com.mojang.blaze3d.vertex.VertexConsumer vc = buffers.getBuffer(type);
        float time = mc.level.getGameTime() + partial;
        for (ClientWeatherZones.Zone zone : ClientWeatherZones.zones()) {
            MagicElement el = MagicElement.byId(zone.v.element());
            float fade = Math.min(1F, (zone.ticksLeft - partial) / 60F);
            if (fade <= 0F) continue;
            int rgb = cloudColor(el);
            float alpha = cloudAlpha(el) * fade;
            float r = zone.v.radius();
            double height = zone.v.y() + (el == MagicElement.SUN ? 40 : el == MagicElement.SOUL ? 18 : 26);
            // Wind: the whole layer drifts slowly east; puffs fade in and out at the soft edge as they pass.
            float wind = el == MagicElement.STORM ? 0.08F : el == MagicElement.FROST ? 0.06F : 0.025F;
            // Each puff keeps its own lumps as it drifts: the grid slides, and a puff's identity slides with it.
            double travel = time * wind;
            long shift = (long) Math.floor(travel / SPACING);
            float drift = (float) (travel - shift * SPACING);
            int cells = Mth.ceil(r / SPACING) + 1;
            for (int layer = 0; layer < 2; layer++) {
                double y = height + layer * 2.5;
                float lift = layer * SPACING * 0.5F;
                for (int i = -cells; i <= cells; i++) {
                    for (int j = -cells; j <= cells; j++) {
                        long h = ((i - shift) * 73856093L) ^ (j * 19349663L) ^ (layer * 83492791L) ^ (long) (zone.v.x() * 31);
                        float jx = ((h & 0xFF) / 255F - 0.5F) * SPACING * 0.8F, jz = (((h >> 8) & 0xFF) / 255F - 0.5F) * SPACING * 0.8F;
                        float size = PUFF * (0.75F + ((h >> 16) & 0xFF) / 255F * 0.6F);
                        double x = zone.v.x() + i * SPACING + lift + jx + drift, z = zone.v.z() + j * SPACING + lift + jz;
                        double d = Math.sqrt(Mth.square(x - zone.v.x()) + Mth.square(z - zone.v.z()));
                        float edge = (float) Mth.clamp((r - d) / EDGE, 0.0, 1.0);
                        if (edge <= 0F) continue;
                        if (Mth.square(x - cam.x) + Mth.square(z - cam.z) > DRAW * DRAW) continue;
                        edge = edge * edge * (3F - 2F * edge);
                        float density = 0.55F + 0.45F * (((h >> 24) & 0xFF) / 255F);
                        float a = alpha * edge * density * (layer == 0 ? 1F : 0.7F);
                        // Storm clouds darken at the core; the rest stay one colour.
                        int c = el == MagicElement.STORM ? shade(rgb, 0.75F + 0.25F * (1F - edge)) : rgb;
                        puff(pose, vc, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), size,
                                (float) ((h >> 32) & 3) * 90F, c, a);
                    }
                }
            }
        }
        buffers.endBatch(type);
    }

    private static int shade(int rgb, float k) {
        return ((int) (((rgb >> 16) & 0xFF) * k) << 16) | ((int) (((rgb >> 8) & 0xFF) * k) << 8) | (int) ((rgb & 0xFF) * k);
    }

    /** One flat puff, seen from above and below, turned by {@code rotDeg} so the lumps don't line up. */
    private static void puff(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vc,
                             float x, float y, float z, float s, float rotDeg, int rgb, float a) {
        if (a <= 0.01F) return;
        com.mojang.blaze3d.vertex.PoseStack.Pose p = pose.last();
        float cr = ((rgb >> 16) & 0xFF) / 255F, cg = ((rgb >> 8) & 0xFF) / 255F, cb = (rgb & 0xFF) / 255F;
        float co = Mth.cos(rotDeg * Mth.DEG_TO_RAD) * s, si = Mth.sin(rotDeg * Mth.DEG_TO_RAD) * s;
        float[][] q = {{-co + si, -si - co, 0, 1}, {co + si, si - co, 1, 1}, {co - si, si + co, 1, 0}, {-co - si, -si + co, 0, 0}};
        for (float[] c : q) cloudVertex(vc, p, x + c[0], y, z + c[1], c[2], c[3], cr, cg, cb, a, 1);
        for (int i = 3; i >= 0; i--) { float[] c = q[i]; cloudVertex(vc, p, x + c[0], y, z + c[1], c[2], c[3], cr, cg, cb, a, -1); }
    }

    private static void cloudVertex(com.mojang.blaze3d.vertex.VertexConsumer vc, com.mojang.blaze3d.vertex.PoseStack.Pose p,
                                    float x, float y, float z, float u, float v, float r, float g, float b, float a, float ny) {
        vc.addVertex(p, x, y, z).setColor(r, g, b, a).setUv(u, v)
                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(0xF00000).setNormal(p, 0, ny, 0); // sky light only: dark at night
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientWeatherZones.clear();
        inside = insideO = 0;
        insideElement = -1;
    }
}
