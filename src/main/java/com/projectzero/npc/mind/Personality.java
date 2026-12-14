package com.projectzero.npc.mind;

import com.projectzero.npc.anim.NpcTemperament;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Five stable personality traits per NPC in {@code [-1, +1]}, rolled deterministically from UUID
 * at spawn and persisted in NBT (DESIGN-DOCUMENT.md §26c).
 *
 * <p>The existing {@link NpcTemperament} enum is derived from these five traits so old saves and
 * all 30 Life Moments continue working seamlessly.
 */
public record Personality(
        float warmth,
        float nerve,
        float drive,
        float curiosity,
        float temper
) {
    public Personality {
        warmth = clamp(warmth);
        nerve = clamp(nerve);
        drive = clamp(drive);
        curiosity = clamp(curiosity);
        temper = clamp(temper);
    }

    /** Rolls five traits in {@code [-1, +1]} deterministically from {@code uuid}, enforcing {@code minNerve}. */
    public static Personality roll(UUID uuid, float minNerve) {
        long seed = uuid.getMostSignificantBits() * 0x9E3779B97F4A7C15L
                ^ (uuid.getLeastSignificantBits() * 0xBF58476D1CE4E5B9L)
                ^ 0x517CC1B727220A95L;
        Random rng = new Random(seed);
        float warmth = nextTrait(rng);
        float nerve = Math.max(minNerve, nextTrait(rng));
        float drive = nextTrait(rng);
        float curiosity = nextTrait(rng);
        float temper = nextTrait(rng);
        return new Personality(warmth, nerve, drive, curiosity, temper);
    }

    /** Returns a copy whose nerve is at least {@code minNerve} (used for guards & smiths). */
    public Personality withMinNerve(float minNerve) {
        if (nerve >= minNerve) return this;
        return new Personality(warmth, minNerve, drive, curiosity, temper);
    }

    /**
     * Derives the existing {@link NpcTemperament} from the five personality dimensions so Life Moments,
     * animation tempo, and idle breathing reflect the NPC's mind.
     */
    public NpcTemperament deriveTemperament() {
        float lively = warmth * 1.10F + drive * 0.90F + curiosity * 0.35F - temper * 0.20F;
        float grumpy = -warmth * 1.05F + temper * 1.15F - curiosity * 0.25F;
        float shy = -warmth * 0.65F - nerve * 1.10F - temper * 0.35F;
        float dreamy = -drive * 1.00F + curiosity * 0.95F - temper * 0.30F;
        float restless = drive * 0.95F + temper * 0.55F + curiosity * 0.50F - warmth * 0.15F;
        float calm = nerve * 0.55F - Math.abs(temper) * 0.85F - Math.abs(drive) * 0.35F + warmth * 0.35F + 0.15F;

        NpcTemperament best = NpcTemperament.CALM;
        float bestScore = calm;
        if (lively > bestScore) { bestScore = lively; best = NpcTemperament.LIVELY; }
        if (grumpy > bestScore) { bestScore = grumpy; best = NpcTemperament.GRUMPY; }
        if (shy > bestScore) { bestScore = shy; best = NpcTemperament.SHY; }
        if (dreamy > bestScore) { bestScore = dreamy; best = NpcTemperament.DREAMY; }
        if (restless > bestScore) { best = NpcTemperament.RESTLESS; }
        return best;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Warmth", warmth);
        tag.putFloat("Nerve", nerve);
        tag.putFloat("Drive", drive);
        tag.putFloat("Curiosity", curiosity);
        tag.putFloat("Temper", temper);
        return tag;
    }

    public static Personality load(CompoundTag tag, UUID fallbackUuid, float minNerve) {
        if (tag == null || !tag.contains("Warmth")) {
            return roll(fallbackUuid, minNerve);
        }
        return new Personality(
                tag.getFloat("Warmth"),
                Math.max(minNerve, tag.getFloat("Nerve")),
                tag.getFloat("Drive"),
                tag.getFloat("Curiosity"),
                tag.getFloat("Temper")
        );
    }

    public String summary() {
        return String.format(Locale.ROOT,
                "warmth=%+.2f nerve=%+.2f drive=%+.2f curiosity=%+.2f temper=%+.2f",
                warmth, nerve, drive, curiosity, temper);
    }

    private static float nextTrait(Random rng) {
        // Slightly bell-shaped in [-1, 1] by averaging two uniforms so extremes feel special while covering full range.
        float u = (rng.nextFloat() * 2.0F - 1.0F);
        float v = (rng.nextFloat() * 2.0F - 1.0F);
        return clamp((u * 0.72F + v * 0.28F) * 1.15F);
    }

    private static float clamp(float v) {
        return Mth.clamp(v, -1.0F, 1.0F);
    }
}
