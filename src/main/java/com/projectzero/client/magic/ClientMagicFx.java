package com.projectzero.client.magic;

import com.projectzero.network.SpellFxPacket;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * One-off spell meshes (beams, shockwave rings, blink streaks) waiting to be drawn by
 * {@link MagicRenderer}. No client-only imports: the packet handler touches this class.
 */
public final class ClientMagicFx {
    private ClientMagicFx() {}

    /** Hard cap so a flood of packets can never stall a frame. */
    private static final int MAX = 64;

    public static final class Fx {
        public final SpellFxPacket m;
        public int age;

        Fx(SpellFxPacket m) {
            this.m = m;
        }

        public float progress(float partial) {
            return Math.min(1F, (age + partial) / Math.max(1, m.ticks()));
        }
    }

    private static final List<Fx> ACTIVE = new ArrayList<>();

    public static void add(SpellFxPacket m) {
        if (ACTIVE.size() >= MAX) ACTIVE.remove(0);
        ACTIVE.add(new Fx(m));
    }

    public static List<Fx> active() {
        return ACTIVE;
    }

    public static void tick() {
        for (Iterator<Fx> it = ACTIVE.iterator(); it.hasNext(); ) {
            Fx f = it.next();
            if (++f.age >= Math.max(1, f.m.ticks())) it.remove();
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
