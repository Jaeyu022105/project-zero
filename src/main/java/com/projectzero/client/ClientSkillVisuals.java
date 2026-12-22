package com.projectzero.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Active skill visuals on entities, ticked on the client. No client-only imports: the packet
 * handler touches this class on both sides. Drawn by {@link SkillVisualRenderer}.
 */
public final class ClientSkillVisuals {
    private ClientSkillVisuals() {}

    /** Visual kinds; the ordinal goes over the network. */
    public enum Kind {
        /** A big shield emblem that pops up in front of the entity and fades. */
        SHIELD_POP,
        /** A hex-lattice aura bubble around the entity. */
        BUBBLE,
        /** Hit reaction: white flash then a short shake in place (our hitstop). */
        HIT_FLASH,
        /** A crescent slash arc swept around the entity, facing its look direction at the start. */
        SLASH,
        /** Camera shake for the local player (heavy hits). */
        SHAKE,
        /** FOV punch-in that snaps back (finishers). */
        PUNCH,
        /** A player body animation; rgb carries the {@code PlayerAnim} ordinal (attacks: {@code PlayerAnim.packMove}). */
        ANIM,
        /** A lingering skill mark on an enemy's body; rgb top byte = mark style (+0x80 = minimal, bosses). */
        MARK,
        /** A floating WEAK (rgb 1) or RESIST (rgb 0) tag above a boss, for the attacker. */
        TAG,
        /** Remove a pending player attack animation after its wind-up was cancelled. */
        ANIM_CANCEL,
        /** Keep the local player's sprint state active right after a run-slash (no flicker). */
        SPRINT_KEEP,
        /** Freeze the entity's active ANIM pose timer for a few ticks (melee hitstop). */
        HITSTOP,
        /**
         * Whole-body flinch away from a hit (§29b); rgb packs the hit yaw, weight, rim and which hit
         * feel layers are off (see {@code HitJuice.flinchBits}). Appended: the ordinal goes over the network.
         */
        FLINCH,
        /** Riding a flying sword (Sword Cultivator, §31): the sword under the feet and the riding stance.
         *  Refreshed by the server while the ride lasts; ticks 0 removes it. Appended. */
        SWORD_RIDE,
        /** Sword Ascendant's orbiting swords; rgb is the sword count. Appended. */
        SWORD_ARRAY;

        public static Kind byId(int id) {
            Kind[] all = values();
            return id >= 0 && id < all.length ? all[id] : BUBBLE;
        }
    }

    public static final class Visual {
        public final int entityId;
        public final Kind kind;
        public final int rgb;
        public final int total;
        public int age;
        /** Facing locked on first draw (slash arcs); NaN until then. */
        public float yaw = Float.NaN;
        /** Slash arcs: 0 forehand (right to left), 1 backhand (left to right), 2 overhead chop. */
        public int variant;
        /** Attacks: ticks before the first hit and ticks that hit; 0 for every other animation. */
        public int windup, active;
        /** The body as the animation this one replaced left it, so chained moves flow; null if there was none. */
        public com.projectzero.client.anim.PoseTiming.Frame from;
        /** Built on first use by {@code PoseTiming}. */
        public com.projectzero.client.anim.PoseTiming.Timeline timeline;
        /** Plunges: how long the fall has lasted. */
        public int airTicks;
        public boolean hanging;

        Visual(int entityId, Kind kind, int rgb, int total) {
            this.entityId = entityId;
            this.kind = kind;
            this.rgb = rgb;
            this.total = Math.max(1, total);
        }

        /** 0..1 through its life, with partial ticks (frozen while hitstopped). */
        public float progress(float partialTick) {
            float pt = (hanging || kind == Kind.ANIM && isHitstopped(entityId)) ? 0F : partialTick;
            return Math.min(1F, (age + pt) / total);
        }
    }

    private static final List<Visual> ACTIVE = new ArrayList<>();

    public static Visual add(int entityId, int kind, int rgb, int ticks) {
        Kind k = Kind.byId(kind);
        if (k == Kind.ANIM_CANCEL) {
            remove(entityId, Kind.ANIM);
            return null;
        }
        if ((k == Kind.SWORD_RIDE || k == Kind.SWORD_ARRAY) && ticks <= 0) {
            remove(entityId, k);
            return null;
        }
        int windup = 0, active = 0;
        com.projectzero.client.anim.PoseTiming.Frame from = null;
        if (k == Kind.ANIM) {
            windup = rgb >> 12 & 0xFF;
            active = rgb >> 20 & 0xFF;
            rgb &= 0xFFF;
            Visual old = find(entityId, Kind.ANIM);
            if (old != null) from = com.projectzero.client.anim.PoseTiming.frame(old, 0F);
        }
        // One bubble per entity: a recast refreshes it.
        if (k == Kind.BUBBLE || k == Kind.HIT_FLASH || k == Kind.SHAKE || k == Kind.PUNCH || k == Kind.ANIM || k == Kind.MARK || k == Kind.TAG || k == Kind.HITSTOP || k == Kind.FLINCH
                || k == Kind.SWORD_RIDE || k == Kind.SWORD_ARRAY)
            ACTIVE.removeIf(v -> v.entityId == entityId && v.kind == k);
        Visual v = new Visual(entityId, k, rgb, ticks);
        v.windup = windup;
        v.active = active;
        v.from = from;
        ACTIVE.add(v);
        return v;
    }

    public static void remove(int entityId, Kind kind) {
        ACTIVE.removeIf(v -> v.entityId == entityId && v.kind == kind);
    }

    public static List<Visual> active() {
        return ACTIVE;
    }

    /** The newest visual of this kind on the entity, or null. */
    public static Visual find(int entityId, Kind kind) {
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            Visual v = ACTIVE.get(i);
            if (v.entityId == entityId && v.kind == kind) return v;
        }
        return null;
    }

    public static void tick() {
        for (Iterator<Visual> it = ACTIVE.iterator(); it.hasNext(); ) {
            Visual v = it.next();
            if (v.kind == Kind.ANIM && isHitstopped(v.entityId)) {
                continue;
            }
            if (v.kind == Kind.ANIM && com.projectzero.client.anim.PoseTiming.hangsInAir(v)) continue;
            if (++v.age >= v.total) it.remove();
        }
    }

    public static boolean isHitstopped(int entityId) {
        return find(entityId, Kind.HITSTOP) != null;
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
