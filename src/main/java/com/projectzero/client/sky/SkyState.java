package com.projectzero.client.sky;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModList;
import org.joml.Vector3f;

/**
 * The overworld sky's mood, worked out once a frame from the time of day and the weather (owner, 2026-12-19):
 * where the sun or moon is, what colour its light is, how dark the cloud undersides are, how much of the sky
 * the clouds cover, how high they sit and how tall they grow, where the wind pushes them, and whether a low
 * cloud sea fills the valleys this morning. {@link SkyClouds} and {@link SkyAtmosphere} only read it.
 *
 * <p>Clear day: high scattered cumulus, white tops and blue-grey bellies. Dawn and dusk: gold and ember light,
 * violet undersides, a warm haze. Night: moonlit silver on dark clouds. Rain: grey cover that drops lower and
 * thickens. Thunder: near-black towers. Every value eases, so weather turns over a minute, not a frame.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SkyState {
    private SkyState() {}

    // ---- ticked (smoothed) ----
    private static double windX, windZ, windXO, windZO;
    private static float inCloud, inCloudO;
    private static float sea, seaO;

    // ---- per frame ----
    /** Unit vector toward the sun; the moon is its opposite. */
    public static final Vector3f SUN = new Vector3f(0, 1, 0);
    /** Unit vector toward whichever light is lighting the clouds now (sun by day, moon by night). */
    public static final Vector3f LIGHT_DIR = new Vector3f(0, 1, 0);
    /** Colour of the lit side of a cloud. */
    public static final Vector3f LIGHT = new Vector3f(1, 1, 1);
    /** Colour of the shaded side and the belly of a cloud. */
    public static final Vector3f SHADE = new Vector3f(0.6F, 0.65F, 0.72F);
    /** Sun elevation (-1 below, 1 overhead), daylight 0..1, golden hour 0..1, night 0..1. */
    public static float elevation, day, dusk, night;
    public static float rain, thunder;
    /** Strength of the glow round the moon, 0 (new moon, day, storm) to 1 (clear full moon night). */
    public static float moonGlow;
    /** Share of the sky under cumulus, 0..1. */
    public static float coverage;
    /** Cumulus base and how tall the tallest cells grow (blocks). */
    public static float cloudBase, cloudThickness;
    /** Low cloud sea strength (0..1) and its top height. */
    public static float seaStrength, seaY;
    /** How thick the cloud sea is, the noise value where it opens into holes, and how high its billows stand (blocks). */
    public static float seaThick, seaHole, seaBillow;
    /** How far the high thin clouds are lifted, for the taller sky of the third continent. */
    public static float lift;
    /** Wind push this frame, in blocks, and the unit wind direction. */
    public static double windOffX, windOffZ;
    public static float windDirX = 1, windDirZ = 0;
    /** Slow change in the cloud shapes themselves. */
    public static float evolve;
    /** How deep inside a cloud the camera is, 0..1. */
    public static float cameraInCloud;

    private static Boolean shaderMod;

    /** Our sky only runs in the real overworld, not in dimensions that borrow its effects (gate caves, the Library). */
    public static boolean active(ClientLevel level) {
        if (level == null || !com.projectzero.worldgen.continent.Continent.isContinent(level)) return false;
        if (shaderMod == null) shaderMod = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
        return !shaderMod;
    }

    /** The third continent, whose valleys lie under a sea of clouds. */
    public static boolean skyLand(ClientLevel level) {
        return level.dimension() == com.projectzero.worldgen.continent.Continent.THIRD.dimension();
    }

    public static boolean cloudsOn(ClientLevel level) {
        return active(level) && ClientConfig.REALISTIC_CLOUDS.get();
    }

    public static boolean atmosphereOn(ClientLevel level) {
        return active(level) && ClientConfig.ATMOSPHERE.get();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;
        windXO = windX;
        windZO = windZ;
        inCloudO = inCloud;
        seaO = sea;
        if (!active(level)) return;
        // The wind veers slowly over the days and blows harder in rain and storms.
        double t = level.getDayTime() / 24000.0;
        float ang = (float) (0.6 + Math.sin(t * 0.37) * 0.9 + Math.sin(t * 1.13 + 2.0) * 0.35);
        windDirX = Mth.cos(ang);
        windDirZ = Mth.sin(ang);
        float speed = 0.05F + level.getRainLevel(1F) * 0.07F + level.getThunderLevel(1F) * 0.12F;
        windX += windDirX * speed;
        windZ += windDirZ * speed;
        // Keep the offset small enough for float maths without a visible jump (the noise repeats every 2^16 blocks).
        if (Math.abs(windX) > 30000 || Math.abs(windZ) > 30000) {
            windX = windXO = 0;
            windZ = windZO = 0;
        }

        // A low cloud sea some mornings (and after rain): from dawn until mid-morning.
        long dayTime = Math.floorMod(level.getDayTime(), 24000L);
        long dayIndex = Math.floorDiv(level.getDayTime() + 1000L, 24000L);
        boolean seaDay = Math.floorMod(dayIndex * 2654435761L, 100L) < 45;
        float morning = dayTime >= 22500 ? (dayTime - 22500) / 1500F : dayTime < 3500 ? 1F - Mth.clamp((dayTime - 2000) / 1500F, 0F, 1F) : 0F;
        float seaTarget = Math.max(seaDay ? morning : 0F, level.getRainLevel(1F) * 0.55F * (1F - level.getThunderLevel(1F)));
        if (skyLand(level)) sea = 1F;                 // the third continent's cloud sea never lifts (§36e)
        else sea += (seaTarget - sea) * 0.004F;

        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        float target = !ClientConfig.REALISTIC_CLOUDS.get() ? 0F
                : SkyVolume.active(level) ? SkyVolume.densityAt(eye.x, eye.y, eye.z) : SkyClouds.densityAt(eye.x, eye.y, eye.z);
        inCloud += (target - inCloud) * 0.12F;
    }

    /** Works out this frame's sky. Call before drawing clouds or fog. */
    public static void update(ClientLevel level, float partial, Vec3 cam) {
        float angle = level.getTimeOfDay(partial) * Mth.TWO_PI;
        SUN.set(-Mth.sin(angle), Mth.cos(angle), 0F);
        elevation = SUN.y;
        rain = level.getRainLevel(partial);
        thunder = level.getThunderLevel(partial);
        float wet = Math.max(rain, thunder);

        day = smooth(-0.18F, 0.22F, elevation);
        night = 1F - smooth(-0.28F, 0.02F, elevation);
        moonGlow = level.getMoonBrightness() * night * (1F - wet * 0.85F);
        dusk = 1F - smooth(0F, 0.42F, Math.abs(elevation + 0.04F));
        evolve = (float) ((level.getGameTime() + partial) / 24000.0);

        // Light colour along the sun's path: noon white, gold, ember at the horizon, violet twilight, moonlight.
        float e = elevation;
        if (e > 0.38F) LIGHT.set(1.00F, 0.97F, 0.91F);
        else if (e > 0.13F) mix(LIGHT, 1.00F, 0.76F, 0.46F, 1.00F, 0.97F, 0.91F, (e - 0.13F) / 0.25F);
        else if (e > 0F) mix(LIGHT, 1.00F, 0.47F, 0.27F, 1.00F, 0.76F, 0.46F, e / 0.13F);
        else if (e > -0.13F) mix(LIGHT, 0.62F, 0.40F, 0.58F, 1.00F, 0.47F, 0.27F, (e + 0.13F) / 0.13F);
        else if (e > -0.3F) mix(LIGHT, 0.20F, 0.24F, 0.36F, 0.62F, 0.40F, 0.58F, (e + 0.3F) / 0.17F);
        else LIGHT.set(0.20F, 0.24F, 0.36F);
        LIGHT_DIR.set(SUN);
        if (e < -0.1F) LIGHT_DIR.negate();

        // Cloud bellies: blue-grey by day, violet at golden hour, ink at night.
        float sr = Mth.lerp(dusk, 0.60F, 0.44F), sg = Mth.lerp(dusk, 0.65F, 0.31F), sb = Mth.lerp(dusk, 0.75F, 0.45F);
        SHADE.set(Mth.lerp(day, 0.035F, sr), Mth.lerp(day, 0.045F, sg), Mth.lerp(day, 0.08F, sb));

        // Weather: the light goes grey and dim, the bellies go slate, storms near black.
        float grey = (LIGHT.x * 0.3F + LIGHT.y * 0.59F + LIGHT.z * 0.11F);
        float bright = 0.35F + 0.65F * day;
        mix(LIGHT, grey * 0.78F, grey * 0.80F, grey * 0.84F, LIGHT.x, LIGHT.y, LIGHT.z, 1F - wet * 0.85F);
        mix(SHADE, 0.34F * bright, 0.36F * bright, 0.40F * bright, SHADE.x, SHADE.y, SHADE.z, 1F - rain * 0.9F);
        LIGHT.mul(1F - thunder * 0.45F);
        SHADE.mul(1F - thunder * 0.5F);

        // Cover, height and growth.
        float drift = (float) Math.sin(evolve * 1.7) * 0.1F + (float) Math.sin(evolve * 0.43 + 1.3) * 0.08F;
        coverage = Mth.clamp(0.42F + drift + rain * 0.42F + thunder * 0.2F, 0.12F, 0.97F);
        // Fair-weather clouds pass over the highest ranges (y 360); rain and storms hang on them (§40).
        cloudBase = 360F - rain * 96F - thunder * 40F;
        cloudThickness = 110F + rain * 40F + thunder * 110F;

        float s = Mth.lerp(partial, seaO, sea);
        seaStrength = s * (1F - thunder);
        seaY = 168F - rain * 10F;
        seaThick = 30F;
        seaHole = 0.42F;
        seaBillow = 0F;
        lift = 0F;
        if (skyLand(level)) {
            seaStrength = s;
            seaY = com.projectzero.worldgen.terrain.SkyLandFunction.CLOUD_SEA;
            seaThick = 34F;
            seaHole = 0.45F - wet * 0.15F;            // rain closes the holes
            seaBillow = 26F;
            lift = 110F;
            // The peaks are the reason to be up here, so little else hangs above the sea on a clear day.
            coverage = Mth.clamp(0.16F + drift * 0.6F + rain * 0.6F + thunder * 0.2F, 0.05F, 0.97F);
            cloudBase = 500F - rain * 40F;
        }

        windOffX = Mth.lerp(partial, windXO, windX);
        windOffZ = Mth.lerp(partial, windZO, windZ);
        cameraInCloud = Mth.lerp(partial, inCloudO, inCloud);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        windX = windZ = windXO = windZO = 0;
        inCloud = inCloudO = sea = seaO = 0;
        CloudMarks.clear();
    }

    static float smooth(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private static void mix(Vector3f out, float ar, float ag, float ab, float br, float bg, float bb, float t) {
        t = Mth.clamp(t, 0F, 1F);
        out.set(ar + (br - ar) * t, ag + (bg - ag) * t, ab + (bb - ab) * t);
    }
}
