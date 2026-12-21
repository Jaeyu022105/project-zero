package com.projectzero.anim;

import net.minecraft.util.Mth;

/**
 * Secondary motion for anything that should lag behind its body and settle: necks, tails, manes,
 * whiskers, crests, saddle straps, banners and capes (DESIGN-DOCUMENT §32c, from the 2026-12-21 rigging
 * reference: one bone chain, then a spring per chain with stiffness, damping and gravity).
 *
 * <p>Two pieces, both ticked once per game tick and read with a partial tick for smooth rendering:
 * <ul>
 *   <li>{@link Joint}: one damped spring angle in degrees, pushed by a force each tick (a turn, a climb,
 *       a hit) and pulled back to rest. Good for a neck that leads into turns.</li>
 *   <li>{@link Links}: a chain whose first link eases toward a lead angle and every later link eases
 *       toward the one before, so a swing runs down the chain like a wave. Good for tails and cloth.</li>
 * </ul>
 * Common-side and allocation-free after construction, so an entity can own one and the model can read it.
 * The tuning numbers belong to the rig or the entity, not here.
 */
public final class SpringChain {
    private SpringChain() {}

    /** Spring tuning: pull back to rest per tick, velocity kept per tick (0..1), and the swing limit in degrees. */
    public record Tuning(float stiffness, float damping, float limit) {}

    /** One damped spring angle (degrees). */
    public static final class Joint {
        private final Tuning tuning;
        private float angle, prevAngle, velocity;

        public Joint(Tuning tuning) {
            this.tuning = tuning;
        }

        /**
         * Advances one tick. {@code force} is this tick's push (for example minus the body's yaw change times a
         * gain, or a constant for gravity); the spring then pulls the angle back toward zero.
         */
        public void tick(float force) {
            prevAngle = angle;
            velocity = (velocity + force - angle * tuning.stiffness()) * tuning.damping();
            angle = Mth.clamp(angle + velocity, -tuning.limit(), tuning.limit());
        }

        /** A sudden kick (degrees per tick) added on top of the next tick, for hits and landings. */
        public void kick(float impulse) {
            velocity += impulse;
        }

        public float get(float partialTick) {
            return Mth.lerp(partialTick, prevAngle, angle);
        }

        public void reset() {
            angle = prevAngle = velocity = 0F;
        }
    }

    /** A chain of links (degrees) where each link follows the one before it. */
    public static final class Links {
        private final float[] angle, prevAngle;
        private final float leadFollow, follow, limit;

        /**
         * @param count      number of links
         * @param leadFollow how far the first link eases toward the lead each tick (0..1)
         * @param follow     how far every later link eases toward the link before it each tick (0..1);
         *                   lower is floppier, like cloth, higher is stiffer, like a bony tail
         * @param limit      the lead is clamped to +-limit degrees
         */
        public Links(int count, float leadFollow, float follow, float limit) {
            this.angle = new float[count];
            this.prevAngle = new float[count];
            this.leadFollow = leadFollow;
            this.follow = follow;
            this.limit = limit;
        }

        /** Advances one tick toward {@code lead} (degrees), the angle the body wants the first link at. */
        public void tick(float lead) {
            System.arraycopy(angle, 0, prevAngle, 0, angle.length);
            for (int i = angle.length - 1; i >= 1; i--) {
                angle[i] = Mth.lerp(follow, angle[i], angle[i - 1]);
            }
            angle[0] = Mth.lerp(leadFollow, angle[0], Mth.clamp(lead, -limit, limit));
        }

        public int count() {
            return angle.length;
        }

        public float get(int link, float partialTick) {
            int i = Mth.clamp(link, 0, angle.length - 1);
            return Mth.lerp(partialTick, prevAngle[i], angle[i]);
        }

        public void reset() {
            java.util.Arrays.fill(angle, 0F);
            java.util.Arrays.fill(prevAngle, 0F);
        }
    }
}
