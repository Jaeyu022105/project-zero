package com.projectzero.client.manners;

import com.projectzero.client.anim.AnimatedPlayerModel;
import com.projectzero.client.anim.MoveState;
import com.projectzero.manners.WalkStyle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/** Players' walking styles, gestures and small habits on the player model (§49). */
public final class PlayerLife {
    private PlayerLife() {}

    /** Ticks of standing about before the first small habit. */
    private static final int BORED_AFTER = 90;

    private static final class State {
        WalkStyle style = WalkStyle.NORMAL;
        float shown;
        float lastAge = Float.NaN;
        final IdleHabits habits = new IdleHabits();
    }

    private static final Map<AbstractClientPlayer, State> STATES = new WeakHashMap<>();

    public static boolean previewing() { return MannersScreen.previewStyle != null; }
    public static float previewStride() { return MannersScreen.previewStride; }

    public static void walk(AnimatedPlayerModel m, float[] j, AbstractClientPlayer p, float limbSwing, float amount,
                            float age, float pt) {
        if (previewing()) {
            WalkStyles.apply(m, j, MannersScreen.previewStyle, limbSwing * 0.6662F, 1F, age, 1F, 1F);
            return;
        }
        State st = STATES.computeIfAbsent(p, k -> new State());
        MoveState ms = MoveState.of(p);
        WalkStyle want = p.getHealth() <= p.getMaxHealth() * 0.25F && p.isAlive() ? WalkStyle.HURT : PlayerManners.walk(p);
        float since = Float.isNaN(st.lastAge) ? 100F : Mth.clamp(age - st.lastAge, 0F, 20F);
        st.lastAge = age;
        // out of the old walk, then into the new one
        boolean settled = want == st.style;
        st.shown = Mth.approach(st.shown, settled ? 1F : 0F, since / 8F);
        if (!settled && st.shown <= 0F) st.style = want;
        float free = (1F - ms.air(pt)) * (1F - ms.crouch(pt)) * (1F - ms.fly(pt)) * (1F - ms.climb(pt))
                * (1F - 0.45F * ms.sprint(pt)) * (1F - ms.boxing(pt));
        if (p.isPassenger() || p.isUsingItem() || p.isInWater()) free = 0F;
        // A fighter's guard comes before his swagger.
        free *= 1F - 0.8F * ms.ready(pt) * ms.armed(pt);
        float arms = st.style == WalkStyle.HURT ? 1F : 1F - 0.6F * ms.sprint(pt);
        WalkStyles.apply(m, j, st.style, limbSwing * 0.6662F, Mth.clamp(amount * 1.4F, 0F, 1F), age, free * st.shown, arms);
    }

    public static void gestures(AnimatedPlayerModel m, float[] j, AbstractClientPlayer p, boolean busy, float age, float pt) {
        if (previewing()) return;
        State st = STATES.computeIfAbsent(p, k -> new State());
        if (busy || p.isUsingItem() || p.isSleeping() || p.isSwimming() || p.isFallFlying()) {
            PlayerManners.drop(p);
            st.habits.stop();
            return;
        }
        PlayerManners.Doing doing = PlayerManners.doing(p, age);
        if (doing != null) {
            HumanClips.Clip clip = HumanClips.of(doing.gesture.anim);
            int parts = clip != null ? clip.parts : HumanClips.HEAD | HumanClips.BODY | HumanClips.RIGHT | HumanClips.LEFT;
            if (p.isPassenger()) parts &= ~HumanClips.LEGS;
            var pose = clip != null ? clip.sample(doing.elapsed(age)) : com.projectzero.client.anim.npc.NpcPoses.sample(
                    doing.gesture.anim, "", doing.elapsed(age), com.projectzero.npc.anim.NpcTemperament.CALM, 0);
            HumanLimbs.lay(m, j, pose, doing.weight(age), parts);
        }
        MoveState ms = MoveState.of(p);
        boolean still = ms.still > BORED_AFTER && doing == null && !p.isPassenger() && !ms.inFight();
        int allowed = p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty() && ms.stance == null
                ? HumanClips.ALL : HumanClips.HEAD | HumanClips.BODY | HumanClips.LEGS;
        Gaze.of(p).update(p, age, com.projectzero.npc.anim.NpcTemperament.LIVELY, doing == null ? null : doing.gesture.anim,
                p.yBodyRot + m.head.yRot * Mth.RAD_TO_DEG, m.head.xRot * Mth.RAD_TO_DEG);
        st.habits.play(m, j, p, age, still, allowed, 1F, com.projectzero.npc.anim.NpcTemperament.CALM);
    }
}
