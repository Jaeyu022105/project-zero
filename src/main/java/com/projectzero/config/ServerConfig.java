package com.projectzero.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server options (saves/&lt;world&gt;/serverconfig/projectzero-server.toml). Safety caps for world-scale magic
 * (owner, 2026-12-07: spells at the scale of the biggest magic mods, with virtually unlimited range).
 */
public final class ServerConfig {
    private ServerConfig() {}

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue FAR_VIEW, FAR_VIEW_TOWNS;
    public static final ForgeConfigSpec.IntValue FAR_VIEW_CHUNKS, FAR_VIEW_THREADS;
    public static final ForgeConfigSpec.IntValue MAX_CRATER_RADIUS;
    public static final ForgeConfigSpec.IntValue MAX_RANGE;
    public static final ForgeConfigSpec.IntValue BLOCKS_PER_TICK;
    public static final ForgeConfigSpec.IntValue MAX_DEBRIS;
    public static final ForgeConfigSpec.IntValue MAX_BARRAGE;
    public static final ForgeConfigSpec.BooleanValue ULT_POSE_LOCK;
    public static final ForgeConfigSpec.BooleanValue RUIN_WORLD_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue RUIN_BEAM_BREAKS;
    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> RUIN_BEAM_SPARED;
    public static final ForgeConfigSpec.BooleanValue RUIN_CHARGE_STORM;
    public static final ForgeConfigSpec.IntValue RUIN_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue RUIN_GRAND_DAMAGE, RUIN_SCATTER_DAMAGE, RUIN_BEAM_DAMAGE, RUIN_BEAM_RAMP;
    public static final ForgeConfigSpec.ConfigValue<String> RUIN_COLOR_GRAND, RUIN_COLOR_SCATTER, RUIN_COLOR_BEAM;
    public static final ForgeConfigSpec.EnumValue<PvpMode> PVP_MODE;

    /** Server PvP mode for Souls melee & duels (DESIGN-DOCUMENT.md §26a, Task 6). */
    public enum PvpMode { OFF, DUELS, OPEN }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("magic");
        MAX_CRATER_RADIUS = b.comment("Largest crater any spell may carve (blocks of radius). Ultimates reach 80-120 at level 200.")
                .defineInRange("maxCraterRadius", 120, 8, 200);
        MAX_RANGE = b.comment("How far spells reach when aimed (blocks). Ultimates and long spells land wherever the crosshair",
                        "meets the ground out to this distance; far target chunks are loaded while a crater is carved.")
                .defineInRange("maxRange", 256, 32, 512);
        BLOCKS_PER_TICK = b.comment("Blocks all spell craters may break per server tick together. The budget halves on its own",
                        "while the server runs slower than 25 TPS.")
                .defineInRange("blastBlocksPerTick", 2500, 100, 20000);
        MAX_DEBRIS = b.comment("Most flying debris chunks one blast may throw.")
                .defineInRange("maxDebris", 1800, 0, 4000);
        MAX_BARRAGE = b.comment("Most shots one barrage ultimate fires (meteors, rays, bolts, blades).")
                .defineInRange("maxBarrage", 1200, 10, 4000);
        ULT_POSE_LOCK = b.comment("Ultimates hold the caster still in their casting pose through the wind-up.")
                .define("ultimatePoseLock", true);
        b.pop();
        b.comment("Staff of Condensed Ruin").push("condensedRuin");
        RUIN_WORLD_DAMAGE = b.comment("Grand Detonation and Scatter Barrage break blocks (the gamerule projectzero:magicTerrain.condensedRuin also applies).")
                .define("worldDamage", true);
        RUIN_BEAM_BREAKS = b.comment("Ruin Beam bores through blocks.").define("beamBreaksBlocks", true);
        RUIN_BEAM_SPARED = b.comment("Blocks the Ruin Beam never breaks, e.g. [\"minecraft:obsidian\"].")
                .defineListAllowEmpty("beamSparedBlocks", java.util.List.of(), o -> o instanceof String);
        RUIN_CHARGE_STORM = b.comment("Charging Grand Detonation brings rain, thunder and lightning (changes the weather).")
                .define("chargeStorm", true);
        RUIN_COOLDOWN = b.comment("Seconds between Grand Detonations (0: only mana limits it).")
                .defineInRange("detonationCooldownSeconds", 0, 0, 3600);
        RUIN_GRAND_DAMAGE = b.comment("Grand Detonation damage, as a share of maximum mana.").defineInRange("grandDamageFactor", 0.048, 0.0, 10.0);
        RUIN_SCATTER_DAMAGE = b.comment("Scatter Barrage damage per burst, as a share of maximum mana.").defineInRange("scatterDamageFactor", 0.016, 0.0, 10.0);
        RUIN_BEAM_DAMAGE = b.comment("Ruin Beam damage per tick, as a share of maximum mana.").defineInRange("beamDamageFactor", 0.004, 0.0, 10.0);
        RUIN_BEAM_RAMP = b.comment("Ruin Beam damage multiplier for each second on the same target.").defineInRange("beamDamageAcceleration", 1.5, 1.0, 10.0);
        RUIN_COLOR_GRAND = b.comment("Colour of each mode (hex RRGGBB).").define("colorGrand", "FF5A3C");
        RUIN_COLOR_SCATTER = b.define("colorScatter", "FFA531");
        RUIN_COLOR_BEAM = b.define("colorBeam", "C46BFF");
        b.pop();
        b.push("combat");
        PVP_MODE = b.comment("Player-vs-player combat mode: OFF (default for single player), DUELS (/pz duel only), or OPEN (free PvP).")
                .defineEnum("pvpMode", PvpMode.OFF);
        b.pop();
        b.push("farView");
        FAR_VIEW = b.comment("Work out the land beyond the chunks from the world seed and send it to players, so they see it from afar (section 41).")
                .define("farView", true);
        FAR_VIEW_CHUNKS = b.comment("How far players may see that way, in chunks.")
                .defineInRange("farViewChunks", 4096, 32, 4096);
        FAR_VIEW_THREADS = b.comment("Processor threads that work it out. 0 picks by the processor: a third of its threads, at most 6.")
                .defineInRange("farViewThreads", 0, 0, 32);
        FAR_VIEW_TOWNS = b.comment("Also show towns nobody has been to yet.")
                .define("farViewTowns", true);
        b.pop();
        SPEC = b.build();
    }

    /** The config value, or {@code fallback} before the server config has loaded. */
    public static int get(ForgeConfigSpec.IntValue v, int fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int maxCraterRadius() {
        return get(MAX_CRATER_RADIUS, 120);
    }

    public static int maxRange() {
        return get(MAX_RANGE, 256);
    }

    public static int blocksPerTick() {
        return get(BLOCKS_PER_TICK, 2500);
    }

    public static boolean get(ForgeConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double get(ForgeConfigSpec.DoubleValue v, double fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    /** A hex colour option, or {@code fallback} if unset or malformed. */
    public static int color(ForgeConfigSpec.ConfigValue<String> v, int fallback) {
        try {
            return Integer.parseInt(v.get().replace("#", "").trim(), 16) & 0xFFFFFF;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    /** Blocks the Ruin Beam spares. */
    public static java.util.Set<net.minecraft.world.level.block.Block> ruinBeamSpared() {
        java.util.Set<net.minecraft.world.level.block.Block> out = new java.util.HashSet<>();
        try {
            for (String id : RUIN_BEAM_SPARED.get()) {
                net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id);
                if (rl != null && net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(rl)) {
                    out.add(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(rl));
                }
            }
        } catch (IllegalStateException ignored) {
        }
        return out;
    }

    public static int maxBarrage() {
        return get(MAX_BARRAGE, 1200);
    }

    public static int maxDebris() {
        return get(MAX_DEBRIS, 1800);
    }

    public static PvpMode pvpMode() {
        try {
            return PVP_MODE.get();
        } catch (IllegalStateException e) {
            return PvpMode.OFF;
        }
    }
}
