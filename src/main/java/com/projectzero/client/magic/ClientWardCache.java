package com.projectzero.client.magic;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.network.WardStatePacket;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Lattice Wards as the server last described them (MAGIC-COMBAT-PLAN §5a, §9e). No client-only
 * imports: the packet handler touches this class. Drawn by {@link MagicRenderer}.
 */
public final class ClientWardCache {
    private ClientWardCache() {}

    public static final int FADE_TICKS = 6;

    public static final class Ward {
        public boolean active;
        public float[] hp = new float[0];
        public int[] flash = new int[0];
        public int[] shatter = new int[0];
        public int element;
        /** Ticks since raised (unfold), since dropped (fade), since a Perfect Ward / break. */
        public int age, dropAge, perfectAge = 99, breakAge = 99;
        /** The hex dome that snaps out where the last blow landed: its panel, age, and whether it got through. */
        public int domePanel, domeAge = 99;
        public boolean domePierced;
    }

    private static final Map<Integer, Ward> WARDS = new HashMap<>();

    /** Durability of this player's own shell for the HUD; it outlives the lowered ward. */
    public static float[] ownHp = new float[0];
    /** Ticks since the own shell last changed. */
    public static int ownAge = 999;
    public static int ownId = -1;

    public static void apply(WardStatePacket m) {
        int n = m.hp().length;
        if (m.entityId() == ownId) {
            ownHp = new float[n];
            for (int i = 0; i < n; i++) ownHp[i] = (m.hp()[i] & 0xFF) / 255F;
            ownAge = 0;
        }
        // Mending while the ward is down is for the HUD only: nothing to draw round the caster.
        if (!m.active() && m.event() == WardStatePacket.EVENT_REGROW && !WARDS.containsKey(m.entityId())) return;
        Ward w = WARDS.computeIfAbsent(m.entityId(), k -> new Ward());
        if (w.hp.length != n) {
            w.hp = new float[n];
            w.flash = new int[n];
            w.shatter = new int[n];
            java.util.Arrays.fill(w.flash, 99);
            java.util.Arrays.fill(w.shatter, 99);
        }
        for (int i = 0; i < n; i++) w.hp[i] = (m.hp()[i] & 0xFF) / 255F;
        w.element = m.element();
        boolean was = w.active;
        w.active = m.active();
        if (w.active && !was) {
            w.age = 0;
            w.dropAge = 0;
        }
        if (!w.active && was) w.dropAge = 0;
        int p = m.panel();
        switch (m.event()) {
            case WardStatePacket.EVENT_HIT -> { if (p >= 0 && p < n) { w.flash[p] = 0; dome(w, p, false); } }
            case WardStatePacket.EVENT_SHATTER, WardStatePacket.EVENT_PIERCE -> {
                if (p >= 0 && p < n) {
                    w.shatter[p] = 0;
                    dome(w, p, m.event() == WardStatePacket.EVENT_PIERCE);
                }
            }
            case WardStatePacket.EVENT_PERFECT -> {
                w.perfectAge = 0;
                ClientSkillVisuals.add(m.entityId(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                        PlayerAnim.WARD_PERFECT.ordinal(), PlayerAnim.WARD_PERFECT.ticks);
            }
            case WardStatePacket.EVENT_BREAK -> {
                w.breakAge = 0;
                java.util.Arrays.fill(w.shatter, 0);
                ClientSkillVisuals.add(m.entityId(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                        PlayerAnim.WARD_BREAK.ordinal(), PlayerAnim.WARD_BREAK.ticks);
            }
            default -> {}
        }
        if (w.active && m.event() == WardStatePacket.EVENT_RAISE) {
            ClientSkillVisuals.add(m.entityId(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                    PlayerAnim.WARD_RAISE.ordinal(), PlayerAnim.WARD_RAISE.ticks);
        }
        if (!w.active && m.event() != WardStatePacket.EVENT_BREAK) {
            ClientSkillVisuals.Visual v = ClientSkillVisuals.find(m.entityId(), ClientSkillVisuals.Kind.ANIM);
            if (v != null && v.rgb == PlayerAnim.WARD_RAISE.ordinal()) {
                ClientSkillVisuals.remove(m.entityId(), ClientSkillVisuals.Kind.ANIM);
            }
        }
    }

    private static void dome(Ward w, int panel, boolean pierced) {
        w.domePanel = panel;
        w.domeAge = 0;
        w.domePierced = pierced;
    }

    public static Map<Integer, Ward> all() {
        return WARDS;
    }

    public static boolean isWarding(int entityId) {
        Ward w = WARDS.get(entityId);
        return w != null && w.active;
    }

    public static void tick() {
        ownAge++;
        for (Iterator<Map.Entry<Integer, Ward>> it = WARDS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Ward> e = it.next();
            Ward w = e.getValue();
            w.age++;
            w.perfectAge++;
            w.breakAge++;
            w.domeAge++;
            for (int i = 0; i < w.flash.length; i++) {
                w.flash[i]++;
                w.shatter[i]++;
            }
            if (w.active) {
                // After a Perfect Ward pose ends, the raised pose comes back while the ward is up.
                if (ClientSkillVisuals.find(e.getKey(), ClientSkillVisuals.Kind.ANIM) == null) {
                    ClientSkillVisuals.add(e.getKey(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                            PlayerAnim.WARD_RAISE.ordinal(), PlayerAnim.WARD_RAISE.ticks);
                }
            } else if (++w.dropAge > Math.max(FADE_TICKS, 12)) {
                it.remove();
            }
        }
    }

    public static void clear() {
        WARDS.clear();
        ownHp = new float[0];
        ownAge = 999;
    }
}
