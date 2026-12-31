package com.projectzero.client.foliage;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * What grows on the ground of a biome (§48): which grasses, how high and how thick, and what stands between them in
 * patches. The numbers are pictures of {@code textures/misc/foliage.png}, see {@code tools/textures/foliage.py}.
 */
record GroundCover(int[] grass, float height, float density, List<Patch> patches, int litter) {

    /** Something that grows in drifts: only where its own noise is over {@code from}, there on {@code chance} of the blocks. */
    record Patch(int[] pictures, float chance, float from, float height, float width, int salt) {}

    static final int TURF = 4, SEDGE = 5, SEEDS = 6, DRY = 7, FERN = 8, FERN_LOW = 9, BROAD = 10, BROAD_LOW = 11, CLOVER = 12, ROSETTE = 13, NETTLE = 14,
            LEAVES = 15, DAISY = 16, BUTTERCUP = 17, FLAX = 18, POPPY = 19, CAMPION = 20, SAGE = 21, HEATHER = 22, RED = 23, ORANGE = 24, GOLD = 25,
            COTTON = 26, REED = 27, RED_LEAVES = 28, PETALS = 29, NEEDLES = 30, PALE = 31;
    private static final int[] MEADOW = {0, 1, 2, 3, 0, 2}, SHORT = {TURF, 3, 0, TURF}, DRY_GRASS = {DRY, 1, DRY, 2, SEEDS}, WET = {SEDGE, SEDGE, 2, REED};

    private static final Map<Biome, GroundCover> KNOWN = new IdentityHashMap<>();

    static void forget() { KNOWN.clear(); }

    static GroundCover of(Holder<Biome> biome) {
        return KNOWN.computeIfAbsent(biome.value(), b -> make(biome));
    }

    /** Under moss and podzol, whatever the biome. */
    static final GroundCover MOSS = new GroundCover(new int[]{CLOVER, CLOVER, BROAD_LOW, ROSETTE}, 0.55F, 0.55F,
            List.of(new Patch(new int[]{FERN, FERN_LOW}, 0.5F, 0.55F, 0.9F, 1.1F, 3)), -1);
    static final GroundCover PODZOL = new GroundCover(new int[]{FERN_LOW, 3, CLOVER}, 0.7F, 0.22F,
            List.of(new Patch(new int[]{FERN, FERN, FERN_LOW}, 0.75F, 0.50F, 1.1F, 1.3F, 3), new Patch(new int[]{BROAD, BROAD_LOW}, 0.6F, 0.62F, 0.8F, 1.2F, 4)), LEAVES);

    private static GroundCover make(Holder<Biome> holder) {
        String name = holder.unwrapKey().map(k -> k.location()).map(ResourceLocation::getPath).orElse("");
        float warm = holder.value().getBaseTemperature();
        List<Patch> p = new ArrayList<>();
        if (has(name, "dark_forest", "gloam", "elderwood", "old_cedar", "old_growth", "mangrove", "drowned_grove", "capwood")) {
            p.add(new Patch(new int[]{BROAD, BROAD_LOW, BROAD}, 0.80F, 0.52F, 0.85F, 1.3F, 1));
            p.add(new Patch(new int[]{FERN, FERN, FERN_LOW}, 0.70F, 0.55F, 1.15F, 1.4F, 2));
            p.add(new Patch(new int[]{NETTLE, CLOVER}, 0.40F, 0.60F, 0.8F, 1.1F, 3));
            return new GroundCover(MEADOW, 0.60F, 0.38F, p, LEAVES);
        }
        if (has(name, "swamp", "marsh", "mere", "paddy", "bog")) {
            p.add(new Patch(new int[]{REED, SEDGE}, 0.60F, 0.55F, 1.35F, 1.0F, 1));
            p.add(new Patch(new int[]{ROSETTE, CLOVER}, 0.50F, 0.58F, 0.7F, 1.2F, 2));
            return new GroundCover(WET, 1.0F, 0.75F, p, -1);
        }
        if (has(name, "amber", "redmaple", "maple", "autumn")) {
            p.add(new Patch(new int[]{RED, ORANGE, RED}, 0.55F, 0.52F, 0.95F, 1.2F, 1));
            p.add(new Patch(new int[]{GOLD, ORANGE}, 0.45F, 0.58F, 0.85F, 1.1F, 2));
            p.add(new Patch(new int[]{FERN_LOW}, 0.40F, 0.60F, 0.9F, 1.2F, 3));
            return new GroundCover(MEADOW, 0.75F, 0.62F, p, RED_LEAVES);
        }
        if (has(name, "blossom", "cherry", "peach", "jade")) {
            p.add(new Patch(new int[]{CAMPION, DAISY}, 0.45F, 0.54F, 0.85F, 1.0F, 1));
            p.add(new Patch(new int[]{CLOVER, BROAD_LOW}, 0.45F, 0.58F, 0.6F, 1.2F, 2));
            return new GroundCover(MEADOW, 0.78F, 0.85F, p, PETALS);
        }
        if (has(name, "heather", "moor", "fell", "heights")) {
            p.add(new Patch(new int[]{HEATHER}, 0.85F, 0.44F, 0.9F, 1.4F, 1));
            p.add(new Patch(new int[]{COTTON}, 0.25F, 0.64F, 0.9F, 1.0F, 2));
            return new GroundCover(new int[]{3, DRY, 0, TURF, 1}, 0.70F, 0.75F, p, -1);
        }
        if (holder.is(BiomeTags.IS_SAVANNA) || has(name, "savanna", "steppe", "mesa", "badland")) {
            p.add(new Patch(new int[]{SEEDS, DRY}, 0.60F, 0.50F, 1.35F, 1.0F, 1));
            p.add(new Patch(new int[]{ORANGE}, 0.18F, 0.66F, 0.7F, 1.0F, 2));
            return new GroundCover(DRY_GRASS, 1.0F, 0.70F, p, -1);
        }
        if (holder.is(BiomeTags.IS_JUNGLE) || has(name, "jungle", "bamboo", "rain", "cloud_forest", "karst")) {
            p.add(new Patch(new int[]{BROAD, BROAD, NETTLE}, 0.75F, 0.46F, 1.15F, 1.7F, 1));
            p.add(new Patch(new int[]{FERN, FERN_LOW}, 0.65F, 0.54F, 1.3F, 1.6F, 2));
            return new GroundCover(MEADOW, 0.85F, 0.70F, p, NEEDLES);
        }
        if (holder.is(BiomeTags.IS_TAIGA) || has(name, "pine", "fir", "spruce", "taiga", "cedar")) {
            p.add(new Patch(new int[]{FERN, FERN_LOW, FERN}, 0.65F, 0.52F, 1.0F, 1.3F, 1));
            p.add(new Patch(new int[]{CLOVER, BROAD_LOW}, 0.45F, 0.60F, 0.6F, 1.1F, 2));
            return new GroundCover(new int[]{3, 0, TURF, 1}, 0.65F, 0.55F, p, NEEDLES);
        }
        if (has(name, "spirit", "mana", "crater", "pillar", "skyfall")) {
            p.add(new Patch(new int[]{PALE, FLAX}, 0.40F, 0.55F, 0.9F, 1.0F, 1));
            p.add(new Patch(new int[]{SEEDS}, 0.35F, 0.58F, 1.2F, 1.0F, 2));
            return new GroundCover(MEADOW, 0.85F, 0.85F, p, -1);
        }
        if (holder.is(BiomeTags.IS_FOREST) || has(name, "forest", "birk", "wood", "grove")) {
            p.add(new Patch(new int[]{FERN_LOW, FERN}, 0.45F, 0.58F, 0.95F, 1.2F, 1));
            p.add(new Patch(name.contains("birch") || name.contains("birk") ? new int[]{DAISY, FLAX, BUTTERCUP} : new int[]{BUTTERCUP, SAGE}, 0.30F, 0.56F, 0.85F, 1.0F, 2));
            p.add(new Patch(new int[]{CLOVER, BROAD_LOW}, 0.55F, 0.56F, 0.65F, 1.2F, 3));
            p.add(new Patch(new int[]{RED, ORANGE}, 0.25F, 0.68F, 0.8F, 1.1F, 4));
            return new GroundCover(MEADOW, 0.70F, 0.72F, p, LEAVES);
        }
        if (warm < 0.15F) return new GroundCover(SHORT, 0.60F, 0.55F, p, -1);
        // open country
        p.add(new Patch(new int[]{SEEDS, SEEDS, 2}, 0.55F, 0.56F, 1.25F, 1.0F, 1));
        p.add(new Patch(new int[]{DAISY, BUTTERCUP}, 0.28F, 0.56F, 0.85F, 1.0F, 2));
        p.add(new Patch(new int[]{POPPY}, 0.22F, 0.66F, 0.95F, 1.0F, 3));
        p.add(new Patch(new int[]{SAGE, FLAX}, 0.25F, 0.64F, 0.95F, 1.0F, 4));
        p.add(new Patch(new int[]{RED, ORANGE}, 0.22F, 0.69F, 0.8F, 1.1F, 5));
        p.add(new Patch(new int[]{CLOVER, ROSETTE}, 0.45F, 0.60F, 0.6F, 1.2F, 6));
        return new GroundCover(MEADOW, 0.82F, 0.92F, p, -1);
    }

    private static boolean has(String name, String... parts) {
        for (String s : parts) if (name.contains(s)) return true;
        return false;
    }

    // ------------------------------------------------------------------ noise

    static int hash(int x, int z, int salt) {
        int h = x * 0x27d4eb2d ^ z * 0x165667b1 ^ salt * 0x9e3779b9;
        h = (h ^ h >>> 15) * 0x2c1b3c6d;
        h = (h ^ h >>> 12) * 0x297a2d39;
        return h ^ h >>> 15;
    }

    /** Soft patches about {@code size} blocks wide, 0..1. */
    static float noise(float x, float z, float size, int salt) {
        x /= size;
        z /= size;
        int ix = Mth.floor(x), iz = Mth.floor(z);
        float fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        return Mth.lerp(fz, Mth.lerp(fx, unit(ix, iz, salt), unit(ix + 1, iz, salt)), Mth.lerp(fx, unit(ix, iz + 1, salt), unit(ix + 1, iz + 1, salt)));
    }

    private static float unit(int x, int z, int salt) { return (hash(x, z, salt) & 0xFFFF) / 65535F; }
}
