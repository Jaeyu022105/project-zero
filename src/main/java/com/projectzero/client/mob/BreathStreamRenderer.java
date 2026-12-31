package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.mobs.flight.BreathStream;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Draws every held breath (DESIGN §40): ragged tongues of flame, frost or venom torn off the jaws many times a tick,
 * long and hot near the mouth, swelling and breaking up as they run out, washing sideways over whatever they hit.
 * The shapes are hard-edged pixels from {@code tools/textures/breath_stream.py}, so it reads as Minecraft fire and
 * not as a smooth beam.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BreathStreamRenderer {
    private BreathStreamRenderer() {}

    /** The sheet: age runs across, four different tongues run down. */
    private static final int AGES = 8, SHAPES = 4;
    private static final int PER_TICK = 6;
    private static final int LIFE = 15;
    private static final float DRAG = 0.93F;
    /** Distance a tongue covers over its life, as a multiple of its first step (the sum of DRAG^n). */
    private static final float RUN = (1F - (float) Math.pow(DRAG, LIFE)) / (1F - DRAG);
    private static final double SEEN = 128.0;
    private static final int FLASH = 5;

    private static final Map<BreathStream.Element, RenderType> BODY = new EnumMap<>(BreathStream.Element.class);
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/breath/glow.png"));
    static {
        for (BreathStream.Element e : BreathStream.Element.values()) {
            BODY.put(e, RenderType.entityTranslucentEmissive(
                    ProjectZero.id("textures/entity/breath/" + e.name().toLowerCase(java.util.Locale.ROOT) + ".png")));
        }
    }

    private static final class Tongue {
        final BreathStream.Element element;
        Vec3 at, was, own, carried;
        float age, size, turn;
        final float life, spin;
        final int shape;
        boolean splashed;

        Tongue(BreathStream.Element element, Vec3 at, Vec3 own, Vec3 carried, float age, float life, float size, RandomSource r) {
            this.element = element;
            this.at = this.was = at;
            this.own = own;
            this.carried = carried;
            this.age = age;
            this.life = life;
            this.size = size;
            this.turn = r.nextFloat() * 360F;
            this.spin = (r.nextFloat() - 0.5F) * 16F;
            this.shape = r.nextInt(SHAPES);
        }
    }

    private static final class Source {
        Vec3 mouth;
        int on, off = 99;
        BreathLoopSound sound;
    }

    private static final Map<Integer, Source> SOURCES = new HashMap<>();
    private static final List<Tongue> TONGUES = new ArrayList<>();

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SOURCES.clear();
        TONGUES.clear();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            SOURCES.clear();
            TONGUES.clear();
            return;
        }
        if (mc.isPaused()) return;
        TONGUES.removeIf(t -> !move(level, t));
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof BreathStream.Breather b)) continue;
            boolean on = b.isBreathing() && e.isAlive() && e.distanceToSqr(mc.player) < SEEN * SEEN;
            Source s = SOURCES.get(e.getId());
            if (s == null && !on) continue;
            if (s == null) SOURCES.put(e.getId(), s = new Source());
            blow(level, e, b, s, on);
        }
        for (Iterator<Map.Entry<Integer, Source>> it = SOURCES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Source> s = it.next();
            if (s.getValue().off > 20 || level.getEntity(s.getKey()) == null) it.remove();
        }
    }

    private static void blow(ClientLevel level, Entity e, BreathStream.Breather b, Source s, boolean on) {
        RandomSource r = level.random;
        Vec3 mouth = b.breath().mouthOnScreen(), aim = b.breathAim().normalize();
        BreathStream.Element element = b.breathElement();
        if (!on) {
            s.on = 0;
            s.off++;
            // the last of it curls out of the open jaws
            if (s.off < 12 && r.nextInt(2) == 0) {
                level.addParticle(element == BreathStream.Element.FIRE ? ParticleTypes.SMOKE : ParticleTypes.CLOUD,
                        mouth.x, mouth.y, mouth.z, aim.x * 0.04, 0.03, aim.z * 0.04);
            }
            s.mouth = mouth;
            return;
        }
        s.on++;
        s.off = 0;
        if (s.sound == null || s.sound.isStopped()) {
            s.sound = new BreathLoopSound(e, b);
            Minecraft.getInstance().getSoundManager().play(s.sound);
        }
        float strength = BreathStream.strength(b.breathReserve());
        float scale = Mth.clamp(e.getBbWidth() / 2.0F, 0.7F, 1.7F);
        Vec3 carried = new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo);
        double push = BreathStream.reach(strength) / RUN;
        Vec3 last = s.mouth == null || s.mouth.distanceToSqr(mouth) > 36.0 ? mouth : s.mouth;
        if (s.on == 1) ignite(level, mouth, aim, carried, element, scale);
        for (int i = 0; i < PER_TICK; i++) {
            // Spread over the tick, so a fast flyer leaves one stream and not a clump every tick.
            float part = (i + r.nextFloat()) / PER_TICK;
            // The whole stream wanders a little, and each tongue strays from it.
            double sway = (level.getGameTime() + part) * 0.9;
            Vec3 dir = aim.add(Math.sin(sway) * 0.03 + spread(r, 0.05), Math.cos(sway * 1.3) * 0.03 + spread(r, 0.05),
                    Math.sin(sway * 0.8 + 2) * 0.03 + spread(r, 0.05)).normalize();
            Vec3 own = dir.scale(push * (0.88 + r.nextDouble() * 0.24));
            float back = 1F - part;
            Vec3 at = last.lerp(mouth, part).add(own.scale(back));
            TONGUES.add(new Tongue(element, at, own, carried, back, LIFE * (0.8F + r.nextFloat() * 0.35F),
                    scale * (0.42F + 0.5F * strength), r));
        }
        if (r.nextInt(3) == 0) {
            Vec3 v = aim.scale(0.5 + r.nextDouble() * 0.5).add(carried);
            level.addParticle(speck(element), mouth.x, mouth.y, mouth.z, v.x + spread(r, 0.12), v.y + spread(r, 0.12), v.z + spread(r, 0.12));
        }
        s.mouth = mouth;
    }

    /** The moment it catches: a ring of tongues thrown out round the jaws. */
    private static void ignite(ClientLevel level, Vec3 mouth, Vec3 aim, Vec3 carried, BreathStream.Element element, float scale) {
        Vec3 side = aim.cross(Math.abs(aim.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(aim);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6.0;
            Vec3 out = side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            TONGUES.add(new Tongue(element, mouth, out.scale(0.26 * scale).add(aim.scale(0.18)), carried, 0F, 8F, 0.6F * scale, level.random));
        }
    }

    /** A burst where a bolt of the same element lands. */
    public static void burst(ClientLevel level, Vec3 at, BreathStream.Element element, float scale) {
        RandomSource r = level.random;
        for (int i = 0; i < 16; i++) {
            Vec3 out = new Vec3(r.nextGaussian(), Math.abs(r.nextGaussian()) * 0.8, r.nextGaussian()).normalize();
            TONGUES.add(new Tongue(element, at, out.scale((0.12 + r.nextDouble() * 0.2) * scale), Vec3.ZERO, r.nextFloat() * 2F,
                    9F + r.nextInt(6), (0.7F + r.nextFloat() * 0.4F) * scale, r));
        }
    }

    private static boolean move(ClientLevel level, Tongue t) {
        t.age++;
        t.was = t.at;
        if (t.age >= t.life) return false;
        Vec3 step = t.own.add(t.carried);
        Vec3 to = t.at.add(step);
        if (step.lengthSqr() > 1.0E-4) {
            BlockHitResult hit = level.clip(new ClipContext(t.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    net.minecraft.world.phys.shapes.CollisionContext.empty()));
            if (hit.getType() != HitResult.Type.MISS) {
                RandomSource r = level.random;
                Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                Vec3 along = step.subtract(n.scale(step.dot(n)));
                double speed = Math.min(0.55, step.length());
                // washes out over the surface in every direction, more the way it was going
                Vec3 wild = new Vec3(spread(r, 1), spread(r, 1), spread(r, 1));
                wild = wild.subtract(n.scale(wild.dot(n)));
                t.own = along.scale(0.35).add(wild.scale(speed * 0.55)).add(n.scale(0.035));
                t.carried = Vec3.ZERO;
                to = hit.getLocation().add(n.scale(0.12));
                if (!t.splashed) {
                    t.splashed = true;
                    t.size *= 1.25F;
                    if (r.nextInt(5) == 0) {
                        level.addParticle(speck(t.element), to.x, to.y, to.z, n.x * 0.1 + spread(r, 0.12), n.y * 0.1 + 0.08, n.z * 0.1 + spread(r, 0.12));
                    }
                    if (r.nextInt(7) == 0 && t.element == BreathStream.Element.FIRE) {
                        level.addParticle(ParticleTypes.LARGE_SMOKE, to.x, to.y, to.z, 0, 0.05, 0);
                    }
                }
            }
        }
        t.at = to;
        t.own = t.own.scale(DRAG);
        t.carried = t.carried.scale(0.985);
        // hot air climbs at the end of its run, venom drops, frost sinks a little
        double lift = t.age / t.life;
        t.own = t.own.add(0, switch (t.element) {
            case FIRE -> 0.022 * lift;
            case FROST -> -0.008 * lift;
            case VENOM -> -0.035 * lift;
            case DUST -> -0.012 * lift;
            case BRINE -> -0.045 * lift;
        }, 0);
        t.turn += t.spin;
        return true;
    }

    private static ParticleOptions speck(BreathStream.Element e) {
        return switch (e) {
            case FIRE -> ParticleTypes.LAVA;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case VENOM -> ParticleTypes.ITEM_SLIME;
            case DUST -> ParticleTypes.WHITE_ASH;
            case BRINE -> ParticleTypes.SPLASH;
        };
    }

    private static double spread(RandomSource r, double by) {
        return (r.nextDouble() - 0.5) * 2.0 * by;
    }

    // ---- drawing

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || TONGUES.isEmpty() && SOURCES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack view = new PoseStack();
        view.mulPose(event.getPoseStack());
        PoseStack.Pose pose = view.last();
        // Far ones first: the near, ragged ones then cover them properly.
        List<Tongue> order = new ArrayList<>(TONGUES);
        order.sort((a, b) -> Double.compare(b.at.distanceToSqr(eye), a.at.distanceToSqr(eye)));

        Vector3f right = camera.getLeftVector().negate(new Vector3f()), up = new Vector3f(camera.getUpVector());
        VertexConsumer glow = buffers.getBuffer(GLOW);
        for (Tongue t : order) {
            float k = Mth.clamp((t.age + partial) / t.life, 0F, 1F);
            if (k > 0.75F) continue;
            float bright = 0.20F * (1F - k / 0.75F);
            float s = size(t, k) * 1.5F;
            quad(glow, pose, t.was.lerp(t.at, partial).subtract(eye), right, up, s, s, 0F, 0F, 1F, 1F,
                    red(t.element) * bright, green(t.element) * bright, blue(t.element) * bright, 1F);
        }
        for (Map.Entry<Integer, Source> entry : SOURCES.entrySet()) {
            Source s = entry.getValue();
            if (s.on == 0 || !(mc.level.getEntity(entry.getKey()) instanceof BreathStream.Breather b)) continue;
            // the jaws glow, with a flash as it catches
            float f = Math.max(0F, 1F - (s.on + partial) / FLASH);
            float size = 1.0F + 2.2F * f + 0.12F * Mth.sin((s.on + partial) * 2.3F), bright = 0.5F + 0.5F * f;
            BreathStream.Element e = b.breathElement();
            quad(glow, pose, b.breath().mouthOnScreen().subtract(eye), right, up, size, size, 0F, 0F, 1F, 1F,
                    red(e) * bright, green(e) * bright, blue(e) * bright, 1F);
        }
        buffers.endBatch(GLOW);

        for (Map.Entry<BreathStream.Element, RenderType> kind : BODY.entrySet()) {
            VertexConsumer vc = null;
            for (Tongue t : order) {
                if (t.element != kind.getKey()) continue;
                if (vc == null) vc = buffers.getBuffer(kind.getValue());
                tongue(vc, pose, t, partial, eye, right, up);
            }
            if (vc != null) buffers.endBatch(kind.getValue());
        }
    }

    private static void tongue(VertexConsumer vc, PoseStack.Pose pose, Tongue t, float partial, Vec3 eye, Vector3f right, Vector3f up) {
        float k = Mth.clamp((t.age + partial) / t.life, 0F, 0.999F);
        Vec3 at = t.was.lerp(t.at, partial).subtract(eye);
        // How its flight looks on the screen: from the side it is a long tongue, from behind a round billow.
        Vec3 fly = t.own.lengthSqr() > 1.0E-6 ? t.own.normalize() : Vec3.ZERO;
        float x = (float) (fly.x * right.x + fly.y * right.y + fly.z * right.z);
        float y = (float) (fly.x * up.x + fly.y * up.y + fly.z * up.z);
        float seen = Mth.sqrt(x * x + y * y) * (t.splashed ? 0.4F : 1F - 0.6F * k);
        float turn = seen > 0.3F ? 0F : t.turn * Mth.DEG_TO_RAD;
        float angle = seen > 0.3F ? (float) Mth.atan2(y, x) - Mth.HALF_PI : turn;
        float c = Mth.cos(angle), s = Mth.sin(angle);
        Vector3f across = new Vector3f(right).mul(c).add(new Vector3f(up).mul(s));
        Vector3f along = new Vector3f(up).mul(c).sub(new Vector3f(right).mul(s));
        float size = size(t, k);
        int age = (int) (k * AGES);
        float u = age / (float) AGES, v = t.shape / (float) SHAPES;
        // right in the rider's face it would hide the target, so it thins out next to the camera
        float near = Mth.clamp(((float) at.length() - 1.2F) / 3F, 0F, 1F);
        quad(vc, pose, at, across, along, size, size * (1F + 1.3F * seen), u, v, u + 1F / AGES, v + 1F / SHAPES,
                1F, 1F, 1F, near * (k > 0.8F ? (1F - k) * 5F : 1F));
    }

    /** Thin at the lips, then it billows. */
    private static float size(Tongue t, float k) {
        return t.size * (0.45F + 2.9F * (float) Math.pow(k, 0.8));
    }

    private static float red(BreathStream.Element e) {
        return switch (e) {
            case FIRE -> 1F;
            case FROST -> 0.45F;
            case VENOM -> 0.4F;
            case DUST -> 0.95F;
            case BRINE -> 0.3F;
        };
    }

    private static float green(BreathStream.Element e) {
        return switch (e) {
            case FIRE -> 0.5F;
            case FROST -> 0.8F;
            case VENOM -> 0.9F;
            case DUST -> 0.72F;
            case BRINE -> 0.75F;
        };
    }

    private static float blue(BreathStream.Element e) {
        return switch (e) {
            case FIRE -> 0.14F;
            case FROST -> 1F;
            case VENOM -> 0.2F;
            case DUST -> 0.35F;
            case BRINE -> 0.85F;
        };
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, Vec3 at, Vector3f across, Vector3f along, float w, float h,
                             float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        float x = (float) at.x, y = (float) at.y, z = (float) at.z;
        float ax = across.x * w * 0.5F, ay = across.y * w * 0.5F, az = across.z * w * 0.5F;
        float bx = along.x * h * 0.5F, by = along.y * h * 0.5F, bz = along.z * h * 0.5F;
        vertex(vc, pose, x - ax - bx, y - ay - by, z - az - bz, u0, v1, r, g, b, a);
        vertex(vc, pose, x + ax - bx, y + ay - by, z + az - bz, u1, v1, r, g, b, a);
        vertex(vc, pose, x + ax + bx, y + ay + by, z + az + bz, u1, v0, r, g, b, a);
        vertex(vc, pose, x - ax + bx, y - ay + by, z - az + bz, u0, v0, r, g, b, a);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               float r, float g, float b, float a) {
        vc.addVertex(pose, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0).setNormal(pose, 0F, 1F, 0F);
    }

    /** The rider feels it: a low rumble through the saddle, inside the game-feel shake limit. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientConfig.SCREEN_SHAKE.get()) return;
        if (!(mc.player.getVehicle() instanceof BreathStream.Breather b)) return;
        float partial = (float) event.getPartialTick();
        float amp = 0.22F * b.breath().pose(partial) * BreathStream.strength(b.breathReserve());
        if (amp < 0.01F) return;
        float t = mc.player.tickCount + partial;
        event.setPitch(event.getPitch() + Mth.sin(t * 3.1F) * amp);
        event.setYaw(event.getYaw() + Mth.cos(t * 2.3F) * amp * 0.7F);
    }
}
