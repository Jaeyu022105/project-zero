package com.projectzero.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client-only options (config/projectzero-client.toml). Accessibility toggles for hit feel, and ambience. */
public final class ClientConfig {
    private ClientConfig() {}

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue CUSTOM_MENUS;
    public static final ForgeConfigSpec.BooleanValue PANEL_ANIMATIONS;
    public static final ForgeConfigSpec.BooleanValue TITLE_BITE;
    public static final ForgeConfigSpec.BooleanValue TITLE_SOUNDS;
    public static final ForgeConfigSpec.BooleanValue FLOATING_PANELS;
    public static final ForgeConfigSpec.BooleanValue SCREEN_SHAKE;
    public static final ForgeConfigSpec.BooleanValue HIT_FLASH;
    public static final ForgeConfigSpec.BooleanValue GORE;
    public static final ForgeConfigSpec.BooleanValue DOUBLE_TAP_DODGE;
    public static final ForgeConfigSpec.BooleanValue LOCK_ON;
    public static final ForgeConfigSpec.BooleanValue FALLING_LEAVES;
    public static final ForgeConfigSpec.BooleanValue FIREFLIES;
    public static final ForgeConfigSpec.EnumValue<com.projectzero.client.foliage.FoliageDetail> FOLIAGE;
    public static final ForgeConfigSpec.IntValue FOLIAGE_CHUNKS;
    public static final ForgeConfigSpec.BooleanValue PLANT_WIND;
    public static final ForgeConfigSpec.BooleanValue BLOCK_MOTION;
    public static final ForgeConfigSpec.BooleanValue WATERFALL_MIST;
    public static final ForgeConfigSpec.BooleanValue LIVING_FACES;
    public static final ForgeConfigSpec.BooleanValue ROPE_BRIDGE_PHYSICS;
    public static final ForgeConfigSpec.DoubleValue ROPE_BRIDGE_CAMERA;
    public static final ForgeConfigSpec.BooleanValue REALISTIC_CLOUDS;
    public static final ForgeConfigSpec.BooleanValue ATMOSPHERE;
    public static final ForgeConfigSpec.BooleanValue VOLUMETRIC_CLOUDS;
    public static final ForgeConfigSpec.BooleanValue MOVING_SEA;
    public static final ForgeConfigSpec.EnumValue<com.projectzero.client.water.WaterQuality> WATER_QUALITY;
    public static final ForgeConfigSpec.BooleanValue SHADOW_AFTERIMAGE;
    public static final ForgeConfigSpec.BooleanValue NOTICE_CHAT_LINES;
    public static final ForgeConfigSpec.BooleanValue MINIMAP;
    public static final ForgeConfigSpec.BooleanValue HIDE_VANILLA_HEARTS;
    public static final ForgeConfigSpec.IntValue MINIMAP_SIZE;
    public static final ForgeConfigSpec.ConfigValue<Integer> MINIMAP_ZOOM;
    public static final ForgeConfigSpec.BooleanValue MINIMAP_COORDS;
    public static final ForgeConfigSpec.BooleanValue MINIMAP_NORTH_UP;
    public static final ForgeConfigSpec.BooleanValue MAP_RELIEF;
    public static final ForgeConfigSpec.BooleanValue QUEST_TRACKER_COLLAPSED;
    public static final ForgeConfigSpec.IntValue DIALOGUE_TEXT_SPEED;
    public static final ForgeConfigSpec.BooleanValue DIALOGUE_TYPE_SOUND;
    public static final ForgeConfigSpec.BooleanValue SHOULDER_CAMERA;
    public static final ForgeConfigSpec.BooleanValue OTHER_CASTERS_CIRCLES;
    public static final ForgeConfigSpec.BooleanValue CLOUD_REACTIONS;
    public static final ForgeConfigSpec.BooleanValue SPELL_FLASHES;
    public static final ForgeConfigSpec.EnumValue<CinematicLength> ULTIMATE_CINEMATIC;
    public static final ForgeConfigSpec.BooleanValue IMPACT_FRAMES;
    public static final ForgeConfigSpec.BooleanValue GODWAND_ART;
    public static final ForgeConfigSpec.BooleanValue SCREEN_SHADERS;
    public static final ForgeConfigSpec.EnumValue<ParticleQuality> SPELL_PARTICLES;

    public static final ForgeConfigSpec.BooleanValue FAR_VIEW;
    public static final ForgeConfigSpec.BooleanValue HIDE_BEHIND_WALLS;
    public static final ForgeConfigSpec.IntValue FAR_VIEW_CHUNKS;
    public static final ForgeConfigSpec.EnumValue<FarDetail> FAR_VIEW_DETAIL;
    public static final ForgeConfigSpec.DoubleValue FAR_VIEW_HAZE;

    /**
     * How near each level of the far land has to be before the next finer one takes over, in its own tile widths (§43):
     * for the fine levels close by, falling evenly to the seventh and all after it.
     */
    public enum FarDetail {
        LOW(1.1F, 1.1F), MEDIUM(2.2F, 1.6F), HIGH(2.2F, 3F), ULTRA(5.5F, 4.2F);
        private final float near, far;
        FarDetail(float near, float far) {
            this.near = near;
            this.far = far;
        }
        public float reach(int level) { return near + (far - near) * Math.min(1F, level / 6F); }
    }

    /** How many particles, debris chunks and sky circles big spells draw. */
    public enum ParticleQuality { LOW, MEDIUM, HIGH }

    /** How long the ultimate camera pull-out runs (§9g, §9i). */
    public enum CinematicLength { FULL, SHORT, OFF }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("ui");
        NOTICE_CHAT_LINES = b.comment("Also print [System] chat lines for events shown as bottom-right System notices.")
                .define("noticeChatLines", false);
        MINIMAP = b.comment("Show the top-right terrain minimap.").define("minimap", true);
        HIDE_VANILLA_HEARTS = b.comment("Hide the vanilla hearts above the hotbar while the top-left player frame shows your HP",
                        "(the armor row drops into their place; hunger and air stay).")
                .define("hideVanillaHearts", true);
        MINIMAP_SIZE = b.comment("Minimap diameter in GUI pixels (48 to 128).")
                .defineInRange("minimapSize", 72, 48, 128);
        MINIMAP_ZOOM = b.comment("World blocks represented by one minimap pixel (1, 2, or 4).")
                .define("minimapZoom", 1, value -> value instanceof Integer i && (i == 1 || i == 2 || i == 4));
        MINIMAP_COORDS = b.comment("Show coordinates under the minimap's area tab.").define("minimapCoords", true);
        MINIMAP_NORTH_UP = b.comment("Keep north at the top of the minimap. Off (default) turns the map with your view.")
                .define("minimapNorthUp", false);
        MAP_RELIEF = b.comment("Draw the world map as a tilted scale model of the land. Off shows it flat from above.")
                .define("mapRelief", true);
        QUEST_TRACKER_COLLAPSED = b.comment("Show the bounty and story objectives under the minimap as a small icon only.")
                .define("questTrackerCollapsed", false);
        DIALOGUE_TEXT_SPEED = b.comment("Characters per second when NPC dialogue lines type out (10 to 200).")
                .defineInRange("dialogueTextSpeed", 40, 10, 200);
        DIALOGUE_TYPE_SOUND = b.comment("Play a quiet tick sound as NPC dialogue lines type out.")
                .define("dialogueTypeSound", true);
        b.pop();
        b.push("feel");
        SCREEN_SHAKE = b.comment("Small camera shake and FOV punch-in on heavy skill hits.")
                .define("screenShake", true);
        HIT_FLASH = b.comment("White flash and shake on entities hit by skills.")
                .define("hitFlash", true);
        GORE = b.comment("Red blood and rot when creatures are hit. Off keeps bone dust, ichor and sparks.")
                .define("gore", true);
        DOUBLE_TAP_DODGE = b.comment("Double-tap a movement key (W/A/S/D) to dodge roll in that direction.")
                .define("doubleTapDodge", false);
        LOCK_ON = b.comment("Souls-style target lock-on: the lock-on key (default Y) locks your view onto the enemy nearest",
                        "the crosshair and releases it on a second press. Off turns the feature off entirely.")
                .define("lockOn", true);
        b.pop();
        b.push("menus");
        CUSTOM_MENUS = b.comment("Our own title, loading, world list and world creation screens. Off brings back the vanilla ones.")
                .define("customMenus", true);
        PANEL_ANIMATIONS = b.comment("System windows unfold from a line of light and glitch into place. Off: they just appear (also stops the flicker).")
                .define("panelAnimations", true);
        TITLE_BITE = b.comment("Varghast bites the screen the first time you press Singleplayer after starting the game.")
                .define("titleBite", true);
        TITLE_SOUNDS = b.comment("Sounds of the monsters on the title screen. The button in the title's top right corner switches this.")
                .define("titleSounds", true);
        FLOATING_PANELS = b.comment("System windows (Status, Skills, Companions, Story, Hunter's Notes, Rankings, Guild Directory) hang in the air: each moves with you but does not turn with you, and the crosshair clicks it.",
                        "Off: it opens as a normal screen.")
                .define("floatingPanels", true);
        b.pop();
        b.push("ambience");
        FALLING_LEAVES = b.comment("Leaves drift down from trees (and some get pulled into open gates).")
                .define("fallingLeaves", true);
        FIREFLIES = b.comment("Glowing fireflies drift around firefly bushes at night and swarm over water at dusk.")
                .define("fireflies", true);
        LIVING_FACES = b.comment("Eyes that blink and look around, and mouths that move, on people and players.")
                .define("livingFaces", true);
        FOLIAGE = b.comment("Grass, ferns, flowers and leaves that cover the ground near you: OFF, LOW, MEDIUM, HIGH or ULTRA.",
                        "Always off while a shader-pack mod (Iris, Oculus) is loaded.")
                .defineEnum("groundCover", com.projectzero.client.foliage.FoliageDetail.HIGH);
        FOLIAGE_CHUNKS = b.comment("How far the ground cover goes, in chunks.")
                .defineInRange("groundCoverChunks", 6, 2, 16);
        PLANT_WIND = b.comment("Plants, leaves and hanging lanterns move in the wind, and plants part where someone walks. Press F3+A after changing it.")
                .define("plantWind", true);
        BLOCK_MOTION = b.comment("Doors, trapdoors, gates and levers swing instead of jumping from one place to the other.")
                .define("blockMotion", true);
        WATERFALL_MIST = b.comment("White mist and splash at the foot of waterfalls.")
                .define("waterfallMist", true);
        ROPE_BRIDGE_PHYSICS = b.comment("Rope bridges dip, bounce and sway under your steps and in the wind. Off: they hang still.")
                .define("ropeBridgePhysics", true);
        ROPE_BRIDGE_CAMERA = b.comment("How much the view tilts with a rope bridge you stand on. 0 turns it off.")
                .defineInRange("ropeBridgeCamera", 0.5, 0.0, 1.0);
        REALISTIC_CLOUDS = b.comment("Layered soft clouds (low cloud sea, cumulus, altocumulus, cirrus) that follow the weather and time of day,",
                        "in place of the vanilla box clouds. The vanilla Clouds option still picks FANCY, FAST or OFF.",
                        "Always off while a shader-pack mod (Iris, Oculus) is loaded.")
                .define("realisticClouds", true);
        VOLUMETRIC_CLOUDS = b.comment("Draw the clouds as real 3D volumes with a ray-marching shader (light through their depth, hidden by terrain,",
                        "sun glow and light shafts). Off falls back to soft sprite clouds, cheaper on weak GPUs.")
                .define("volumetricClouds", true);
        CLOUD_REACTIONS = b.comment("Clouds answer what happens in them: holes from fire and blasts, trails behind flyers, lightning lighting them from inside.")
                .define("cloudReactions", true);
        MOVING_SEA = b.comment("Draw rolling waves, foam and wakes over the sea. Off: the sea lies flat.")
                .define("movingSea", true);
        WATER_QUALITY = b.comment("How water looks. FANCY: clear water that mirrors the land and sky, with light on its floor. FAST: the same without the mirror",
                        "image and the light on the floor. OFF: the game's own water.")
                .defineEnum("waterQuality", com.projectzero.client.water.WaterQuality.FANCY);
        ATMOSPHERE = b.comment("Aerial haze, golden-hour tint, sun halo and light shafts, and a white-out inside clouds.")
                .define("atmosphere", true);
        b.pop();
        b.push("farView");
        FAR_VIEW = b.comment("Show the land far beyond the render distance, worked out from the world seed, without exploring it.",
                        "Always off while a shader-pack mod (Iris, Oculus) is loaded.")
                .define("farView", true);
        FAR_VIEW_CHUNKS = b.comment("How far that goes, in chunks.")
                .defineInRange("farViewChunks", 2048, 32, 4096);
        FAR_VIEW_DETAIL = b.comment("How fine the far land is drawn: LOW, MEDIUM, HIGH or ULTRA. Lower is easier on the graphics card and the server.")
                .defineEnum("farViewDetail", FarDetail.HIGH);
        FAR_VIEW_HAZE = b.comment("How thick the air over the far land is. 0 is perfectly clear, 1 is normal, 3 is very hazy.")
                .defineInRange("farViewHaze", 1.0, 0.0, 3.0);
        b.pop();
        b.push("speed");
        HIDE_BEHIND_WALLS = b.comment("Do not draw people and creatures that stand wholly behind walls or ground. Turn it off if one is ever missing in plain view.")
                .define("hideBehindWalls", true);
        b.pop();
        b.push("fx");
        SHADOW_AFTERIMAGE = b.comment("Leave a fading shadow copy behind when casting Shadow Step.")
                .define("shadowAfterimage", true);
        b.pop();
        b.push("magic");
        SHOULDER_CAMERA = b.comment("Ease to an over-the-shoulder camera while charging or channelling a spell from first person.")
                .define("shoulderCamera", true);
        OTHER_CASTERS_CIRCLES = b.comment("Draw other players' casting circles (your own and enemy casters' always show).")
                .define("otherCastersCircles", true);
        SPELL_FLASHES = b.comment("Bright flashes on spell release, Perfect Ward and beams.")
                .define("spellFlashes", true);
        ULTIMATE_CINEMATIC = b.comment("Ultimate camera pull-out: FULL (2-4 s), SHORT (about 1 s, straight to the impact) or OFF.")
                .defineEnum("ultimateCinematic", CinematicLength.FULL);
        IMPACT_FRAMES = b.comment("Black-and-white burst frames over the screen when an ultimate or a full-charge spell lands.")
                .define("impactFrames", true);
        GODWAND_ART = b.comment("Use the God Wand art (impact frames, golden falling blades; by HyIsNoob, used with permission) instead of our own.")
                .define("godWandArt", true);
        SCREEN_SHADERS = b.comment("Screen shaders for full-charge spells and ultimates: bloom, a shockwave ripple and a release flash.",
                        "Always off while a shader-pack mod (Iris, Oculus) is loaded.")
                .define("screenShaders", true);
        SPELL_PARTICLES = b.comment("Particle quality of big spells: LOW, MEDIUM or HIGH. Lower draws fewer particles, debris and sky circles",
                        "(useful on weaker PCs during ultimate-scale craters).")
                .defineEnum("spellParticles", ParticleQuality.HIGH);
        b.pop();
        SPEC = b.build();
    }
}
