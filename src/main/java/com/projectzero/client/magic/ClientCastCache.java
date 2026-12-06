package com.projectzero.client.magic;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.network.CastStatePacket;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Casters' circles as the server last described them (MAGIC-COMBAT-PLAN §3b, §9b). No client-only
 * imports: the packet handler touches this class. Drawn by {@link MagicRenderer}.
 */
public final class ClientCastCache {
    private ClientCastCache() {}

    /** How long a finished circle lingers for its collapse, shatter or fade. */
    public static final int END_TICKS = 8;

    public static final class Cast {
        public int phase;
        public int element;
        public int castType;
        public int tier;
        public int maxTier;
        public int windup;
        public float circle;
        public int rank;
        public int flags;
        /** Ticks since the cast began (Opening) and since the current phase began. */
        public int age, phaseAge;
        /** Ticks since a tier snapped in (ring flash). */
        public int tierAge = 99;
        /** Ending: the phase that ended it (RELEASE, BACKLASH, CANCEL, IDLE), or 0 while live. */
        public int endPhase;
        public int endAge;

        public boolean staff() { return (flags & CastStatePacket.FLAG_STAFF) != 0; }
        /** The spell's upgrade tier (1..5, §10f). */
        public int upgrade() { return Math.max(1, (flags >> CastStatePacket.UPGRADE_SHIFT) & 7); }
        public boolean ending() { return endPhase != 0; }
        /**
         * A left-click tap still waiting to see if it becomes a hold: its bolts are conjured around the
         * caster, so no catalyst circle, particles or release flash at all (owner, 2026-12-06). Stays set
         * through the release; cleared when the press turns into a hold (charging).
         */
        public boolean tap;
        /** Set when a held left-click turned into a charge: its circle draws in quickly instead of popping. */
        public boolean fromTap;
    }

    private static final Map<Integer, Cast> CASTS = new HashMap<>();

    public static void apply(CastStatePacket m) {
        Cast c = CASTS.get(m.entityId());
        boolean ends = m.phase() == CastStatePacket.PHASE_RELEASE || m.phase() == CastStatePacket.PHASE_BACKLASH
                || m.phase() == CastStatePacket.PHASE_CANCEL || m.phase() == CastStatePacket.PHASE_IDLE;
        if (c == null || (m.phase() == CastStatePacket.PHASE_OPENING) || (c.ending() && !ends)) {
            c = new Cast();
            CASTS.put(m.entityId(), c);
        }
        if (m.tier() > c.tier) c.tierAge = 0;
        if (m.phase() != c.phase) c.phaseAge = 0;
        c.phase = m.phase();
        c.element = m.element();
        c.castType = m.castType();
        c.tier = m.tier();
        c.maxTier = m.maxTier();
        c.windup = Math.max(1, m.windup());
        c.circle = m.circle() * com.projectzero.magic.MagicRules.CIRCLE_VISUAL_SCALE; // big circles (owner, 2026-12-06)
        c.rank = m.rank();
        c.flags = m.flags();
        boolean strike = (m.flags() & CastStatePacket.FLAG_STRIKE) != 0;
        if (m.phase() == CastStatePacket.PHASE_OPENING) {
            c.tap = strike && m.castType() == com.projectzero.magic.CastType.SNAP.ordinal();
        } else if (m.phase() == CastStatePacket.PHASE_CHARGING && c.tap) {
            c.tap = false;
            c.fromTap = true;
        }
        if (ends) {
            c.endPhase = m.phase();
            c.endAge = 0;
        }

        // Body pose (§9c): the server picks it and sends the ordinal in bits 8+. Enemies keep their own animations.
        if ((m.flags() & CastStatePacket.FLAG_ENEMY) != 0) return;
        int animId = (m.flags() >> 8) & 0xFF;
        PlayerAnim anim = PlayerAnim.byId(animId);
        switch (m.phase()) {
            case CastStatePacket.PHASE_IDLE, CastStatePacket.PHASE_CANCEL ->
                    ClientSkillVisuals.remove(m.entityId(), ClientSkillVisuals.Kind.ANIM);
            case CastStatePacket.PHASE_OPENING -> ClientSkillVisuals.add(m.entityId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), Math.max(anim.ticks, m.windup() + 2));
            case CastStatePacket.PHASE_CHARGING -> {
                // A tier update during the charge keeps the running pose (no restart).
                ClientSkillVisuals.Visual v = ClientSkillVisuals.find(m.entityId(), ClientSkillVisuals.Kind.ANIM);
                if (v == null || v.rgb != anim.ordinal()) ClientSkillVisuals.add(m.entityId(),
                        ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), anim.ticks);
            }
            default -> ClientSkillVisuals.add(m.entityId(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                    anim.ordinal(), anim.ticks);
        }
    }

    public static Map<Integer, Cast> all() {
        return CASTS;
    }

    public static Cast get(int entityId) {
        return CASTS.get(entityId);
    }

    public static void tick() {
        for (Iterator<Cast> it = CASTS.values().iterator(); it.hasNext(); ) {
            Cast c = it.next();
            c.age++;
            c.phaseAge++;
            c.tierAge++;
            if (c.ending() && ++c.endAge > END_TICKS) it.remove();
            else if (!c.ending() && c.age > 20 * 60) it.remove(); // a lost packet never leaves a circle up forever
        }
    }

    public static void clear() {
        CASTS.clear();
    }
}
