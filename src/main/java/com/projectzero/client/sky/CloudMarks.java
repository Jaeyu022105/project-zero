package com.projectzero.client.sky;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.network.CloudStirPacket;
import com.projectzero.transport.SkyCraftEntity;
import com.projectzero.transport.TrainConsist;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What has happened to the clouds (DESIGN §44): holes, trails, thickened spots and the light inside them. Marks live in the
 * clouds' own space, so they drift with the wind. Each frame they are packed into a small float texture that
 * {@code shaders/core/sky_volume} reads ({@link #pack}); the sprite clouds and the white-out read the same marks from here.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CloudMarks {
    private CloudMarks() {}

    // ---- the data texture: one column per mark, light or body, these rows
    static final int COLUMNS = 40, ROWS = 8;
    static final int MARK_A = 0, MARK_B = 1, MARK_C = 2, LIGHT_A = 3, LIGHT_B = 4, LIGHT_C = 5, BODY_A = 6, BODY_B = 7;
    static final int MAX_LIGHTS = 4, MAX_BODIES = 12;

    /** Ticks a hole takes to blow open, and the share of its life it stays open before it closes. */
    private static final float OPENING = 10F, OPEN_SHARE = 0.35F;
    private static final int FIRE_LIFE = 1500, BLAST_LIFE = 2200, WAKE_LIFE = 700, FROST_LIFE = 1500, FORCE_LIFE = 1100;
    private static final int EMBER_TICKS = 130, RING_TICKS = 70;
    private static final float RING_SPEED = 0.8F;
    /** How far light from a bolt, a fire, a blast and a flicker in a storm carries through cloud, in blocks. */
    private static final float BOLT_RANGE = 170F, FIRE_RANGE = 55F, BLAST_RANGE = 120F, SHEET_RANGE = 270F;
    /** Average ticks between flickers in a full storm. */
    private static final int STORM_FLICKER = 16;

    private static final class Mark {
        byte kind;
        int source;
        /** Cloud space: x and z have the wind taken off. */
        double ax, ay, az, bx, by, bz;
        float radius;
        int life;
        double bornA, bornB;
        boolean ring;

        float size(double now, boolean atB) {
            float age = (float) (now - (atB ? bornB : bornA));
            if (age < 0F || age >= life) return 0F;
            float in = 1F - Mth.clamp(age / OPENING, 0F, 1F);
            float out = SkyState.smooth(1F, OPEN_SHARE, age / life);
            return radius * (1F - in * in) * out;
        }

        float heat(double now) {
            return kind != CloudStirPacket.FIRE && kind != CloudStirPacket.BLAST ? 0F
                    : Mth.square(1F - Mth.clamp((float) (now - bornB) / EMBER_TICKS, 0F, 1F));
        }
    }

    private static final class Light {
        double ax, ay, az, bx, by, bz;
        float r, g, b, power, range;
        double born;
        int life, seed, source = -1;
        boolean bolt;

        float now(double time) {
            float age = (float) (time - born);
            if (age < 0F || age >= life) return 0F;
            float fade = 1F - age / life;
            if (!bolt) return power * fade;
            if (!ClientConfig.SPELL_FLASHES.get() || Minecraft.getInstance().options.hideLightningFlash().get()) {
                return power * 0.3F * Mth.sin(Mth.PI * age / life);       // one slow glow instead of a flicker
            }
            // a few return strokes, each dying quickly
            float stroke = age / 3.2F;
            int n = (int) stroke;
            float hit = n == 0 ? 1F : SkyTextures.hash(seed, n) > 0.42F ? 0.35F + 0.65F * SkyTextures.hash(n, seed) : 0.08F;
            return power * hit * (float) Math.exp(-(stroke - n) * 1.5F) * Mth.sqrt(fade);
        }
    }

    private record Rumble(double at, float volume, float pitch, Vec3 from) {}

    private static final List<Mark> MARKS = new ArrayList<>();
    private static final List<Light> LIGHTS = new ArrayList<>();
    private static final List<Rumble> RUMBLES = new ArrayList<>();
    private static ClientLevel world;
    private static double clock;
    private static double windX, windZ;

    /** This frame's counts, as the shader wants them. */
    static int marks, lights, bodies;
    /** How many of the first marks are holes wide enough to let a sunbeam through. */
    static int beams;

    static boolean on() {
        return ClientConfig.CLOUD_REACTIONS.get();
    }

    // ------------------------------------------------------------------ what happens

    /** A stretch from the server. */
    public static void stir(CloudStirPacket m) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !on() || !SkyState.cloudsOn(level)) return;
        begin(level);
        if (m.kind() == CloudStirPacket.SPARK) {
            spark(m);
            return;
        }
        if (!cloudy(m.a(), m.b(), m.radius())) return;
        Mark mark = extend(m);
        if (mark == null) {
            mark = new Mark();
            mark.kind = m.kind();
            mark.source = m.source();
            mark.ax = m.a().x - windX;
            mark.ay = m.a().y;
            mark.az = m.a().z - windZ;
            mark.bornA = clock - m.ticks();
            mark.radius = m.radius();
            mark.ring = m.kind() == CloudStirPacket.BLAST;
            mark.life = switch (m.kind()) {
                case CloudStirPacket.FIRE -> FIRE_LIFE;
                case CloudStirPacket.BLAST -> BLAST_LIFE;
                case CloudStirPacket.WAKE -> WAKE_LIFE;
                case CloudStirPacket.FROST -> FROST_LIFE;
                default -> FORCE_LIFE;
            };
            add(mark);
        }
        mark.bx = m.b().x - windX;
        mark.by = m.b().y;
        mark.bz = m.b().z - windZ;
        mark.bornB = clock;
        if (m.kind() == CloudStirPacket.FIRE) glow(m, 1.0F, 0.42F, 0.12F, 1.5F, FIRE_RANGE, 16);
        if (m.kind() == CloudStirPacket.BLAST) glow(m, 1.0F, 0.55F, 0.22F, 3.2F, BLAST_RANGE, 26);
        if (m.kind() == CloudStirPacket.WAKE) dive(m);
    }

    /** The same flyer or bolt going on in about the same direction: its mark grows instead of a new one starting. */
    private static Mark extend(CloudStirPacket m) {
        double ax = m.a().x - windX, az = m.a().z - windZ, bx = m.b().x - windX, bz = m.b().z - windZ;
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark k = MARKS.get(i);
            if (k.kind != m.kind() || k.ring) continue;
            if (m.source() < 0) {
                // a held beam or breath over the same line keeps its hole open
                double near = Mth.square(k.radius * 0.8);
                if (sq(k.ax - ax, k.ay - m.a().y, k.az - az) < near && sq(k.bx - bx, k.by - m.b().y, k.bz - bz) < near) {
                    k.bornA = k.bornB = Math.max(k.bornA, clock - OPENING);
                    k.radius = Math.max(k.radius, m.radius());
                    return k;
                }
                continue;
            }
            if (k.source != m.source() || clock - k.bornB > 30 || sq(k.bx - ax, k.by - m.a().y, k.bz - az) > 4) continue;
            double ux = k.bx - k.ax, uy = k.by - k.ay, uz = k.bz - k.az, vx = bx - ax, vy = m.b().y - m.a().y, vz = bz - az;
            double turn = (ux * vx + uy * vy + uz * vz) / Math.max(1e-6, Math.sqrt(sq(ux, uy, uz) * sq(vx, vy, vz)));
            return turn > 0.985 && sq(ux, uy, uz) < 160 * 160 ? k : null;
        }
        return null;
    }

    private static void add(Mark mark) {
        if (MARKS.size() >= COLUMNS) {
            // the one nearest its end goes; trails before holes
            MARKS.remove(MARKS.stream().min(Comparator.comparingDouble(k ->
                    (k.life - (clock - k.bornB)) * (k.kind == CloudStirPacket.WAKE ? 0.4 : 1.0))).orElseThrow());
        }
        MARKS.add(mark);
    }

    /** Steeply through the top or the bottom of a layer at speed: the cloud jumps back in a ring. */
    private static void dive(CloudStirPacket m) {
        Vec3 way = m.b().subtract(m.a());
        if (Math.abs(way.y) < way.length() * 0.55 || way.length() / m.ticks() < 0.7) return;
        for (float y : new float[]{SkyState.seaStrength > 0.1F ? SkyState.seaY - SkyState.seaBillow * 0.4F : Float.NaN, SkyState.cloudBase + 6F}) {
            if (!((m.a().y - y) * (m.b().y - y) < 0)) continue;
            Vec3 at = m.a().lerp(m.b(), (y - m.a().y) / way.y);
            Mark ring = new Mark();
            ring.kind = CloudStirPacket.FORCE;
            ring.source = -2;
            ring.ax = ring.bx = at.x - windX;
            ring.ay = y - 4;
            ring.by = y + 4;
            ring.az = ring.bz = at.z - windZ;
            ring.radius = Math.min(40F, m.radius() * 2.2F);
            ring.life = FORCE_LIFE;
            ring.bornA = ring.bornB = clock;
            ring.ring = true;
            add(ring);
        }
    }

    private static void glow(CloudStirPacket m, float r, float g, float b, float power, float range, int life) {
        Light light = null;
        if (m.source() >= 0) for (Light l : LIGHTS) if (l.source == m.source()) light = l;
        if (light == null) LIGHTS.add(light = new Light());
        light.source = m.source();
        Vec3 from = m.b().lerp(m.a(), Math.min(1.0, 24.0 / Math.max(1.0, m.a().distanceTo(m.b()))));
        place(light, m.source() < 0 ? m.a() : from, m.b());
        light.r = r;
        light.g = g;
        light.b = b;
        light.power = power;
        light.range = range;
        light.born = clock;
        light.life = life;
    }

    /** Lightning: a bolt that struck the ground lights every layer it came through; one aimed into a cloud lights it there. */
    private static void spark(CloudStirPacket m) {
        RandomSource rnd = world.random;
        if (m.a().distanceToSqr(m.b()) > 1) {
            if (cloudy(m.a(), m.b(), m.radius())) bolt(m.a(), m.b(), 4F, BOLT_RANGE);
            return;
        }
        Vec3 at = m.a();
        if (cloudy(at, at, 12F)) bolt(at.add(0, -12, 0), at.add(rnd.nextGaussian() * 22, 18, rnd.nextGaussian() * 22), 5F, BOLT_RANGE);
        double up = SkyState.cloudBase + 14 + rnd.nextFloat() * 18;
        for (double y : new double[]{SkyState.seaStrength > 0.1F ? SkyState.seaY - 14 : Double.NaN, up}) {
            if (!(at.y < y - 12)) continue;
            Vec3 a = new Vec3(at.x, y, at.z), b = new Vec3(at.x + rnd.nextGaussian() * 40, y + 6 + rnd.nextFloat() * 26, at.z + rnd.nextGaussian() * 40);
            if (cloudy(a, b, 20F)) bolt(a, b, 5F, BOLT_RANGE);
        }
    }

    private static void bolt(Vec3 a, Vec3 b, float power, float range) {
        Light l = new Light();
        place(l, a, b);
        l.r = 0.80F;
        l.g = 0.88F;
        l.b = 1.0F;
        l.power = power;
        l.range = range;
        l.born = clock;
        l.life = 14 + world.random.nextInt(8);
        l.seed = world.random.nextInt(4096);
        l.bolt = true;
        LIGHTS.add(l);
    }

    private static void place(Light l, Vec3 a, Vec3 b) {
        l.ax = a.x - windX;
        l.ay = a.y;
        l.az = a.z - windZ;
        l.bx = b.x - windX;
        l.by = b.y;
        l.bz = b.z - windZ;
    }

    /** Whether a stretch meets any cloud, holes not counted. */
    private static boolean cloudy(Vec3 a, Vec3 b, float radius) {
        int n = (int) Mth.clamp(a.distanceTo(b) / 8, 1, 60);
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.lerp(b, i / (double) n);
            for (int up = -1; up <= 1; up++) {
                if (SkyVolume.wholeDensityAt(p.x, p.y + up * radius * 0.7, p.z) > 0.03F) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ every tick

    private static void begin(ClientLevel level) {
        if (world != level) {
            clear();
            world = level;
        }
        clock = level.getGameTime();
        // The wind starts over from zero now and then; the clouds jump with it, so what was in them goes.
        if (sq(windX - SkyState.windOffX, 0, windZ - SkyState.windOffZ) > 64 * 64) {
            MARKS.clear();
            LIGHTS.clear();
        }
        windX = SkyState.windOffX;
        windZ = SkyState.windOffZ;
    }

    static void clear() {
        MARKS.clear();
        LIGHTS.clear();
        RUMBLES.clear();
        marks = lights = bodies = beams = 0;
        world = null;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;
        if (!on() || !SkyState.cloudsOn(level)) {
            if (world != null) clear();
            return;
        }
        begin(level);
        MARKS.removeIf(k -> clock - k.bornB >= k.life);
        LIGHTS.removeIf(l -> clock - l.born >= l.life);
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        for (int i = RUMBLES.size() - 1; i >= 0; i--) {
            Rumble r = RUMBLES.get(i);
            if (clock < r.at) continue;
            RUMBLES.remove(i);
            Vec3 at = eye.add(r.from.subtract(eye).normalize().scale(12));
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, r.volume, r.pitch, false);
        }
        storm(level, eye);
        snow(level, eye);
    }

    /** Thunderclouds flicker by themselves, near and far, with the rumble following at the speed of sound. */
    private static void storm(ClientLevel level, Vec3 eye) {
        float storm = level.getThunderLevel(1F) * level.getRainLevel(1F);
        RandomSource rnd = level.random;
        if (storm < 0.3F || rnd.nextFloat() * STORM_FLICKER > storm) return;
        float turn = rnd.nextFloat() * Mth.TWO_PI;
        double far = 70 + 800 * rnd.nextFloat();
        // where a sea of clouds lies below the storm, some of it is in there
        boolean below = SkyState.seaStrength > 0.5F && rnd.nextFloat() < 0.4F;
        double y = below ? SkyState.seaY - 8 - rnd.nextFloat() * 14 : SkyState.cloudBase + 14 + rnd.nextFloat() * SkyState.cloudThickness * 0.45F;
        Vec3 at = new Vec3(eye.x + Mth.cos(turn) * far, y, eye.z + Mth.sin(turn) * far);
        if (SkyVolume.wholeDensityAt(at.x, at.y, at.z) < 0.05F) return;
        float along = rnd.nextFloat() * Mth.TWO_PI, length = 25 + rnd.nextFloat() * 70;
        bolt(at, at.add(Mth.cos(along) * length, rnd.nextGaussian() * (below ? 4 : 14), Mth.sin(along) * length), 3.5F + rnd.nextFloat() * 4F, below ? BOLT_RANGE : SHEET_RANGE);
        if (rnd.nextFloat() < 0.5F) {
            RUMBLES.add(new Rumble(clock + far / 17, (float) Mth.clampedLerp(0.5, 0.06, far / 900), 0.45F + rnd.nextFloat() * 0.2F, at));
        }
    }

    /** Snow falls out of cloud that frost has thickened. */
    private static void snow(ClientLevel level, Vec3 eye) {
        for (Mark k : MARKS) {
            if (k.kind != CloudStirPacket.FROST || eye.y > Math.max(k.ay, k.by)) continue;
            double x = eye.x - windX, z = eye.z - windZ;
            double dx = k.bx - k.ax, dz = k.bz - k.az;
            double t = Mth.clamp(((x - k.ax) * dx + (z - k.az) * dz) / Math.max(1e-3, dx * dx + dz * dz), 0, 1);
            float wide = Mth.lerp((float) t, k.size(clock, false), k.size(clock, true)) * 1.6F;
            if (wide < 2F || sq(x - k.ax - dx * t, 0, z - k.az - dz * t) > Mth.square(wide + 24)) continue;
            for (int i = 0; i < 10; i++) {
                double px = eye.x + (level.random.nextDouble() - 0.5) * 48, pz = eye.z + (level.random.nextDouble() - 0.5) * 48;
                if (sq(px - windX - k.ax - dx * t, 0, pz - windZ - k.az - dz * t) > wide * wide) continue;
                double py = Math.min(eye.y + 4 + level.random.nextDouble() * 14, Mth.lerp(t, k.ay, k.by));
                level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, SkyState.windDirX * 0.04, -0.12, SkyState.windDirZ * 0.04);
            }
        }
    }

    // ------------------------------------------------------------------ for the CPU's own cloud questions

    /** 0..1: how much of the cloud is gone at a point of the world. */
    static float openAt(double wx, double wy, double wz) {
        if (MARKS.isEmpty()) return 0F;
        double x = wx - windX, z = wz - windZ;
        float open = 0F;
        for (Mark k : MARKS) {
            if (k.kind == CloudStirPacket.FROST) continue;
            double dx = k.bx - k.ax, dy = k.by - k.ay, dz = k.bz - k.az;
            float t = (float) Mth.clamp(((x - k.ax) * dx + (wy - k.ay) * dy + (z - k.az) * dz) / Math.max(1e-3, sq(dx, dy, dz)), 0, 1);
            float r = Mth.lerp(t, k.size(clock, false), k.size(clock, true));
            if (r < 0.3F) continue;
            float d = (float) Math.sqrt(sq(x - k.ax - dx * t, wy - k.ay - dy * t, z - k.az - dz * t));
            open = Math.max(open, SkyState.smooth(r * 1.1F, r * 0.65F, d));
        }
        return open;
    }

    /** Adds the light the clouds give off at a point right now to {@code rgb}. */
    static void lightAt(double wx, double wy, double wz, double time, float[] rgb) {
        for (Light l : LIGHTS) {
            float power = l.now(time);
            if (power < 0.01F) continue;
            double x = wx - windX, z = wz - windZ, dx = l.bx - l.ax, dy = l.by - l.ay, dz = l.bz - l.az;
            double t = Mth.clamp(((x - l.ax) * dx + (wy - l.ay) * dy + (z - l.az) * dz) / Math.max(1e-3, sq(dx, dy, dz)), 0, 1);
            float d = (float) Math.sqrt(sq(x - l.ax - dx * t, wy - l.ay - dy * t, z - l.az - dz * t)) / l.range;
            float k = power * (float) Math.exp(-d * 2.2F) / (1F + 10F * d * d);
            rgb[0] += l.r * k;
            rgb[1] += l.g * k;
            rgb[2] += l.b * k;
        }
    }

    static boolean lit() {
        return !LIGHTS.isEmpty();
    }

    // ------------------------------------------------------------------ for the shader

    /** Writes this frame's marks, lights and the bodies that shade them, all relative to the camera. */
    static void pack(FloatBuffer out, ClientLevel level, Vec3 cam, float partial) {
        marks = lights = bodies = beams = 0;
        if (world != level || !on()) return;
        double time = clock + partial;
        double ox = cam.x - SkyState.windOffX, oz = cam.z - SkyState.windOffZ;
        // The widest open holes first: the sunbeams only look at those.
        if (MARKS.size() > 1) MARKS.sort(Comparator.comparingDouble(k -> k.kind == CloudStirPacket.FROST ? 1 : -k.size(clock, true)));
        for (Mark k : MARKS) {
            float ra = k.size(time, false), rb = k.size(time, true);
            if (ra < 0.3F && rb < 0.3F) continue;
            float age = (float) (time - k.bornB);
            float ring = k.ring && age < RING_TICKS ? k.radius + age * RING_SPEED : 0F;
            put(out, marks, MARK_A, k.ax - ox, k.ay - cam.y, k.az - oz, ra);
            put(out, marks, MARK_B, k.bx - ox, k.by - cam.y, k.bz - oz, rb);
            // heat, ring radius, ring strength, and how it is: below 0 frost, above 0 how far a trail has curled up
            put(out, marks, MARK_C, k.heat(time), ring, 1F - Mth.clamp(age / RING_TICKS, 0F, 1F),
                    k.kind == CloudStirPacket.FROST ? -1F : k.kind == CloudStirPacket.WAKE ? 0.5F + Math.min(age / 90F, 1.4F) : 0F);
            if (k.kind != CloudStirPacket.FROST && Math.max(ra, rb) > 5F && beams == marks && beams < 6) beams++;
            if (++marks >= COLUMNS) break;
        }
        if (LIGHTS.isEmpty()) return;
        LIGHTS.sort(Comparator.comparingDouble(l -> -l.now(time) / (200 + Math.sqrt(sq(l.ax - ox, l.ay - cam.y, l.az - oz)))));
        for (Light l : LIGHTS) {
            float power = l.now(time);
            if (power < 0.01F) continue;
            put(out, lights, LIGHT_A, l.ax - ox, l.ay - cam.y, l.az - oz, power);
            put(out, lights, LIGHT_B, l.bx - ox, l.by - cam.y, l.bz - oz, l.range);
            put(out, lights, LIGHT_C, l.r, l.g, l.b, 0F);
            if (++lights >= MAX_LIGHTS) break;
        }
        if (lights > 0) bodies(out, level, cam, partial, ox, oz);
    }

    private record Body(Vec3 a, Vec3 b, float r) {}

    /** Creatures and craft near a light, as rounded rods: a trunk, and the wings of whatever is flying on them. */
    private static void bodies(FloatBuffer out, ClientLevel level, Vec3 cam, float partial, double ox, double oz) {
        List<Body> found = new ArrayList<>();
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity || e instanceof SkyCraftEntity) || e.isInvisible() || e.isSpectator() || e.getY() < 110) continue;
            Vec3 at = e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0);
            boolean near = false;
            for (Light l : LIGHTS) near |= sq(at.x - l.ax - windX, at.y - l.ay, at.z - l.az - windZ) < Mth.square(l.range * 1.2);
            if (!near) continue;
            if (e instanceof SkyCraftEntity craft) {
                TrainConsist c = craft.consist();
                if (c == null) continue;
                double[] p = craft.world(0, c.height * 0.55, c.width * 0.5), q = craft.world(c.length, c.height * 0.55, c.width * 0.5);
                if (p != null && q != null) found.add(new Body(new Vec3(p[0], p[1], p[2]), new Vec3(q[0], q[1], q[2]), Math.max(2F, Math.min(c.width, c.height) * 0.42F)));
                continue;
            }
            PartEntity<?>[] parts = e.getParts();
            if (parts != null && parts.length > 2) {
                // a long body: rods from one part to the next, as few as still follow its bends
                int step = Math.max(1, Mth.ceil(parts.length / 7F));
                for (int i = 0; i + 1 < parts.length; i += step) {
                    Entity p = parts[i], q = parts[Math.min(parts.length - 1, i + step)];
                    Vec3 a = p.getBoundingBox().getCenter(), b = q.getBoundingBox().getCenter();
                    if (a.distanceToSqr(b) < 900) found.add(new Body(a, b, Math.max(0.5F, p.getBbWidth() * 0.45F)));
                }
                continue;
            }
            float w = e.getBbWidth(), h = e.getBbHeight();
            if (w < h * 0.7F) {
                found.add(new Body(at.add(0, -h * 0.35, 0), at.add(0, h * 0.35, 0), w * 0.45F));     // upright, like a player
                continue;
            }
            Vec3 ahead = Vec3.directionFromRotation(e.getViewXRot(partial) * 0.5F, e.getViewYRot(partial));
            found.add(new Body(at.subtract(ahead.scale(w * 1.3)), at.add(ahead.scale(w * 1.3)), Math.min(w, h) * 0.3F));
            if (w > 1.5F && !e.onGround()) {
                Vec3 side = new Vec3(-ahead.z, 0.12, ahead.x).normalize();
                found.add(new Body(at.subtract(side.scale(w * 2.2)), at.add(side.scale(w * 2.2)), w * 0.2F));
            }
        }
        found.sort(Comparator.comparingDouble(b -> -b.r));
        for (Body b : found) {
            put(out, bodies, BODY_A, b.a.x - cam.x, b.a.y - cam.y, b.a.z - cam.z, b.r);
            put(out, bodies, BODY_B, b.b.x - cam.x, b.b.y - cam.y, b.b.z - cam.z, 0F);
            if (++bodies >= MAX_BODIES) break;
        }
    }

    private static void put(FloatBuffer out, int column, int row, double x, double y, double z, float w) {
        int i = (row * COLUMNS + column) * 4;
        out.put(i, (float) x).put(i + 1, (float) y).put(i + 2, (float) z).put(i + 3, w);
    }

    private static double sq(double x, double y, double z) {
        return x * x + y * y + z * z;
    }
}
