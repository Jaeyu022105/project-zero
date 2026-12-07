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

    /** Hard cap so a flood of packets can never stall a frame (more for ultimate-scale debris on better settings). */
    private static int max() {
        return switch (com.projectzero.config.ClientConfig.SPELL_PARTICLES.get()) {
            case LOW -> 256;
            case MEDIUM -> 900;
            case HIGH -> 2400;
        };
    }

    public static final class Fx {
        public final SpellFxPacket m;
        public int age;
        /** Set once a meteor has thrown its landing burst. */
        public boolean landed;

        Fx(SpellFxPacket m) {
            this.m = m;
        }

        public float progress(float partial) {
            return Math.min(1F, (age + partial) / Math.max(1, m.ticks()));
        }
    }

    private static final List<Fx> ACTIVE = new ArrayList<>();

    /** Screen flash and screen-edge cracks for this client (drawn by {@code MagicHudFx}). */
    public static int flashTicks, flashTotal = 1, crackTicks, crackTotal = 1;
    /** Impact frame still showing (counts down one per tick) and how many it started with. */
    public static int impactTicks, impactTotal = 1;

    /** Shows the manga-burst impact frames on this client (if the option allows). */
    public static void impactFrame(int frames) {
        if (!com.projectzero.config.ClientConfig.IMPACT_FRAMES.get()) return;
        impactTicks = impactTotal = Math.max(1, frames);
    }
    public static float flashStrength, crackStrength;

    public static void add(SpellFxPacket m) {
        switch (m.kind()) {
            case SpellFxPacket.KIND_FLASH -> {
                flashTicks = flashTotal = Math.max(1, m.ticks());
                flashStrength = m.width();
                return;
            }
            case SpellFxPacket.KIND_IMPACT_FRAME -> {
                impactFrame(m.ticks());
                ScreenShaders.burst(new net.minecraft.world.phys.Vec3(m.x0(), m.y0(), m.z0()), 1F, false);
                return;
            }
            case SpellFxPacket.KIND_CINEMATIC -> {
                UltimateCamera.start(m);
                ScreenShaders.burst(new net.minecraft.world.phys.Vec3(m.x0(), m.y0() + com.projectzero.magic.MagicRules.ULT_SKY_HEIGHT, m.z0()), 0.8F, true);
                return;
            }
            case SpellFxPacket.KIND_CRACK -> {
                crackTicks = crackTotal = Math.max(1, m.ticks());
                crackStrength = m.width();
                return;
            }
            case SpellFxPacket.KIND_LIFT -> {
                if (m.extra() < 0) {
                    double r2 = (double) m.width() * m.width();
                    ACTIVE.removeIf(f -> f.m.kind() == SpellFxPacket.KIND_LIFT
                            && (f.m.x1() - m.x0()) * (f.m.x1() - m.x0()) + (f.m.z1() - m.z0()) * (f.m.z1() - m.z0()) < r2);
                    return;
                }
            }
            case SpellFxPacket.KIND_SPIRAL -> {
                if (m.extra() < 0) {
                    double r2 = (double) m.width() * m.width();
                    ACTIVE.removeIf(f -> f.m.kind() == SpellFxPacket.KIND_SPIRAL
                            && (f.m.x1() - m.x0()) * (f.m.x1() - m.x0()) + (f.m.y1() - m.y0()) * (f.m.y1() - m.y0())
                            + (f.m.z1() - m.z0()) * (f.m.z1() - m.z0()) < r2);
                    return;
                }
            }
            case SpellFxPacket.KIND_VOID -> {
                if (m.ticks() <= 0) {
                    double r2 = (double) m.width() * m.width();
                    ACTIVE.removeIf(f -> f.m.kind() == SpellFxPacket.KIND_VOID
                            && (f.m.x0() - m.x0()) * (f.m.x0() - m.x0()) + (f.m.y0() - m.y0()) * (f.m.y0() - m.y0())
                            + (f.m.z0() - m.z0()) * (f.m.z0() - m.z0()) < r2);
                    return;
                }
            }
            case SpellFxPacket.KIND_SIGIL -> {
                // A sigil is replaced or removed (ticks 0) at the same spot.
                ACTIVE.removeIf(f -> f.m.kind() == SpellFxPacket.KIND_SIGIL
                        && Math.abs(f.m.x0() - m.x0()) < 0.01 && Math.abs(f.m.y0() - m.y0()) < 0.01 && Math.abs(f.m.z0() - m.z0()) < 0.01);
                if (m.ticks() <= 0) return;
            }
            default -> {}
        }
        if (ACTIVE.size() >= max()) ACTIVE.remove(0);
        ACTIVE.add(new Fx(m));
    }

    public static List<Fx> active() {
        return ACTIVE;
    }

    public static void tick() {
        if (flashTicks > 0) flashTicks--;
        if (crackTicks > 0) crackTicks--;
        if (impactTicks > 0) impactTicks--;
        for (Iterator<Fx> it = ACTIVE.iterator(); it.hasNext(); ) {
            Fx f = it.next();
            if (++f.age >= Math.max(1, f.m.ticks())) it.remove();
        }
    }

    public static void clear() {
        flashTicks = crackTicks = 0;
        ACTIVE.clear();
    }
}
