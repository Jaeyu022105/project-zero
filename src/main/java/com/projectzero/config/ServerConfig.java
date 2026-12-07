package com.projectzero.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server options (saves/&lt;world&gt;/serverconfig/projectzero-server.toml). Safety caps for world-scale magic
 * (owner, 2026-12-07: spells at the scale of the biggest magic mods, with virtually unlimited range).
 */
public final class ServerConfig {
    private ServerConfig() {}

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAX_CRATER_RADIUS;
    public static final ForgeConfigSpec.IntValue MAX_RANGE;
    public static final ForgeConfigSpec.IntValue BLOCKS_PER_TICK;
    public static final ForgeConfigSpec.IntValue MAX_DEBRIS;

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

    public static int maxDebris() {
        return get(MAX_DEBRIS, 1800);
    }
}
