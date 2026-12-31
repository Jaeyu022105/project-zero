package com.projectzero.client.manners;

import com.projectzero.client.manners.HumanClips.Habit;
import com.projectzero.npc.anim.NpcTemperament;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;

import java.util.Random;

/**
 * One person's fidgeting (§48): now and then a small habit, chosen by their nature, the cold, the heat and the rain.
 * Purely what this client draws, so it costs the server nothing.
 */
public final class IdleHabits {
    private static final float OUT = 7F;
    private Habit now, before;
    private float start, nextAt = Float.NaN, cut = -1F;
    private Random random;

    public void stop() { now = null; }

    public boolean playing() { return now != null; }

    /**
     * @param still   standing about with nothing to do; a habit under way is let go when this turns false
     * @param allowed which parts of the body are free
     */
    public void play(PlayerModel<?> m, float[] j, LivingEntity who, float age, boolean still, int allowed, float w,
                     NpcTemperament nature) {
        if (random == null) random = new Random(who.getUUID().getLeastSignificantBits() ^ 0x5DEECE66DL);
        if (Float.isNaN(nextAt) || nextAt - age > 2000F) nextAt = age + 10 + random.nextInt(120);
        if (now != null && (age < start || age - start > now.clip.length)) {
            now = null;
            cut = -1F;
        }
        if (now == null) {
            if (!still || age < nextAt) return;
            now = pick(who, allowed, nature);
            before = now;
            start = age;
            cut = -1F;
            nextAt = age + now.clip.length + (50 + random.nextInt(130)) / nature.expressiveness();
        }
        float t = age - start;
        if (!still && cut < 0F) cut = t;
        float left = cut >= 0F ? 1F - (t - cut) / OUT : 1F;
        if (left <= 0F) {
            now = null;
            cut = -1F;
            return;
        }
        // The arms leave wherever they were (a pocket, a swing), so the clip fades in and out as well.
        float in = Math.min(1F, Math.min(t / 6F, (now.clip.length - t) / OUT));
        HumanLimbs.lay(m, j, now.clip.sample(t), Mth.clamp(in, 0F, 1F) * left * w, now.clip.parts & allowed);
    }

    private Habit pick(LivingEntity who, int allowed, NpcTemperament nature) {
        BlockPos at = who.blockPosition();
        boolean open = who.level().canSeeSky(at);
        Biome biome = who.level().getBiome(at).value();
        boolean cold = biome.coldEnoughToSnow(at), hot = biome.getBaseTemperature() > 1.0F && open && who.level().isDay();
        boolean wet = open && who.level().isRainingAt(at.above());
        Habit pick = null;
        for (int tries = 0; tries < 12 && (pick == null || pick == before || (pick.clip.parts & ~allowed) != 0); tries++) {
            int roll = random.nextInt(100);
            if (wet && roll < 45) pick = Habit.HUDDLE;
            else if (cold && roll < 40) pick = Habit.RUB_HANDS;
            else if (hot && roll < 35) pick = Habit.WIPE_BROW;
            else if (roll < 45) pick = favourite(nature);
            else pick = COMMON[random.nextInt(COMMON.length)];
        }
        return pick == null || (pick.clip.parts & ~allowed) != 0 ? Habit.LOOK_ROUND : pick;
    }

    private static final Habit[] COMMON = {Habit.TILT, Habit.LOOK_ROUND, Habit.LEAN_LEFT, Habit.LEAN_RIGHT, Habit.LEAN_LEFT,
            Habit.LEAN_RIGHT, Habit.SCRATCH_HEAD, Habit.RUB_NECK, Habit.FIX_COLLAR, Habit.DUST_OFF, Habit.ROLL_SHOULDERS,
            Habit.LOOSEN_NECK, Habit.LOOK_UP, Habit.HAND_ON_HIP, Habit.SHRUG};

    private Habit favourite(NpcTemperament nature) {
        Habit[] own = switch (nature) {
            case LIVELY -> new Habit[]{Habit.LOOK_ROUND, Habit.TILT, Habit.HAND_ON_HIP, Habit.SHRUG};
            case CALM -> new Habit[]{Habit.LEAN_LEFT, Habit.LEAN_RIGHT, Habit.LOOK_AT_NAILS, Habit.LOOK_UP};
            case SHY -> new Habit[]{Habit.LOOK_AT_FEET, Habit.RUB_NECK, Habit.FIX_COLLAR, Habit.SCUFF_GROUND};
            case GRUMPY -> new Habit[]{Habit.TAP_FOOT, Habit.HAND_ON_HIP, Habit.LOOSEN_NECK, Habit.SHRUG};
            case DREAMY -> new Habit[]{Habit.LOOK_UP, Habit.YAWN, Habit.TILT, Habit.SCUFF_GROUND};
            case RESTLESS -> new Habit[]{Habit.TAP_FOOT, Habit.LOOK_ROUND, Habit.ROLL_SHOULDERS, Habit.SCUFF_GROUND};
        };
        return own[random.nextInt(own.length)];
    }
}
