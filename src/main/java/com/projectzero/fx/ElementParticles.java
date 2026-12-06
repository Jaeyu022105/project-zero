package com.projectzero.fx;

import com.projectzero.magic.MagicElement;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Each element's own particles (owner, 2026-12-06: "fire with fire effects etc"). One palette for
 * circles, spell trails and impacts: Sun burns (flames, embers, smoke), Frost snows (flakes, ice
 * glints), Storm crackles (electric sparks), Hex smokes violet (witch motes, ink), Soul sheds wisps
 * (soul fire), Blight drips spores (leaves, spores, drops), Geomancy sheds grit (stone chips, ash),
 * Arcane leaves runes. Works on both sides: clients add particles, the server sends them.
 */
public final class ElementParticles {
    private ElementParticles() {}

    @FunctionalInterface
    public interface Emitter {
        void emit(ParticleOptions p, double x, double y, double z, double vx, double vy, double vz);
    }

    /** A client-side emitter (trails, circles). */
    public static Emitter client(Level level) {
        return level::addParticle;
    }

    /** A server-side emitter: each particle is sent with its own velocity. */
    public static Emitter server(ServerLevel level) {
        return (p, x, y, z, vx, vy, vz) -> level.sendParticles(p, x, y, z, 0, vx, vy, vz, 1.0);
    }

    /** {@code n} element particles around (x, y, z), spread over {@code spread} blocks, pushed outward by {@code push}. */
    public static void burst(Emitter out, MagicElement el, double cx, double cy, double cz, RandomSource rnd, int n,
                             double spread, double push) {
        for (int i = 0; i < n; i++) {
            double ox = (rnd.nextDouble() - 0.5) * spread, oy = (rnd.nextDouble() - 0.5) * spread, oz = (rnd.nextDouble() - 0.5) * spread;
            double x = cx + ox, y = cy + oy, z = cz + oz;
            double len = Math.max(1.0E-3, Math.sqrt(ox * ox + oy * oy + oz * oz));
            double vx = ox / len * push, vy = oy / len * push, vz = oz / len * push;
            switch (el) {
                case SUN -> {
                    out.emit(rnd.nextInt(3) == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, x, y, z, vx, 0.03 + vy, vz);
                    if (rnd.nextInt(3) == 0) out.emit(Fx.spark(0xFFB347, 0.6F), x, y, z, vx * 1.5, 0.08 + vy, vz * 1.5);
                    if (rnd.nextInt(5) == 0) out.emit(ParticleTypes.SMOKE, x, y, z, vx * 0.3, 0.04, vz * 0.3);
                }
                case FROST -> {
                    out.emit(ParticleTypes.SNOWFLAKE, x, y, z, vx, -0.01 + vy, vz);
                    if (rnd.nextInt(2) == 0) out.emit(Fx.shard(0xDDF2FF, 0.55F), x, y, z, vx * 1.3, vy * 1.3, vz * 1.3);
                }
                case STORM -> {
                    out.emit(ParticleTypes.ELECTRIC_SPARK, x, y, z, vx * 3, vy * 3, vz * 3);
                    if (rnd.nextInt(3) == 0) out.emit(Fx.spark(0xC9D8FF, 0.55F), x, y, z, vx * 2, vy * 2, vz * 2);
                }
                case HEX -> {
                    out.emit(Fx.mote(0x6E2BB8, 1.0F), x, y, z, vx * 0.5, -0.015 + vy * 0.5, vz * 0.5);
                    if (rnd.nextInt(2) == 0) out.emit(ParticleTypes.WITCH, x, y, z, vx, 0.02, vz);
                    if (rnd.nextInt(5) == 0) out.emit(ParticleTypes.SQUID_INK, x, y, z, vx * 0.2, 0, vz * 0.2);
                }
                case SOUL -> {
                    out.emit(rnd.nextInt(2) == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL, x, y, z, vx, 0.02 + vy, vz);
                    if (rnd.nextInt(3) == 0) out.emit(Fx.firefly(0x9FFFF0, 0.7F), x, y, z, vx, 0.03, vz);
                }
                case BLIGHT -> {
                    out.emit(Fx.leaf(0x6BBF3A, 0.7F), x, y, z, vx, -0.02 + vy, vz);
                    if (rnd.nextInt(2) == 0) out.emit(ParticleTypes.SPORE_BLOSSOM_AIR, x, y, z, vx * 0.3, 0, vz * 0.3);
                    if (rnd.nextInt(4) == 0) out.emit(Fx.drop(0x8FD14F, 0.6F), x, y, z, 0, -0.05, 0);
                }
                case GEOMANCY -> {
                    out.emit(Fx.shard(0x9C8460, 0.75F), x, y, z, vx * 1.2, -0.03 + vy, vz * 1.2);
                    if (rnd.nextInt(2) == 0) out.emit(ParticleTypes.ASH, x, y, z, vx, 0, vz);
                }
                default -> {
                    out.emit(Fx.rune(0x7FD8FF, 0.6F), x, y, z, vx, vy, vz);
                    if (rnd.nextInt(3) == 0) out.emit(Fx.glow(0xFFFFFF, 0.4F), x, y, z, 0, 0, 0);
                }
            }
        }
    }

    /** A spell landing: a burst of its element plus a few big pieces (a puff of fire, a spray of ice...). */
    public static void impact(ServerLevel level, MagicElement el, double x, double y, double z, float size) {
        // Big spells: the same particle count spread wider, plus one big flash of the element's colour.
        float big = com.projectzero.magic.MagicRules.SPELL_VISUAL_SCALE;
        int n = 6 + (int) (size * 10);
        burst(server(level), el, x, y, z, level.random, n, (0.4 + size) * big, (0.12 + size * 0.1) * big);
        level.sendParticles(com.projectzero.fx.Fx.glow(el.edge, (0.8F + size) * big * 1.5F), x, y, z, 1, 0, 0, 0, 0);
        switch (el) {
            case SUN -> level.sendParticles(ParticleTypes.LAVA, x, y, z, 2, 0.1, 0.1, 0.1, 0);
            case FROST -> level.sendParticles(ParticleTypes.ITEM_SNOWBALL, x, y, z, 6, 0.15, 0.15, 0.15, 0.1);
            case STORM -> level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
            case HEX -> level.sendParticles(ParticleTypes.DRAGON_BREATH, x, y, z, 6, 0.2, 0.2, 0.2, 0.01);
            case SOUL -> level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 2, 0.1, 0.1, 0.1, 0.02);
            case BLIGHT -> level.sendParticles(ParticleTypes.ITEM_SLIME, x, y, z, 6, 0.2, 0.2, 0.2, 0.05);
            case GEOMANCY -> level.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 1, 0, 0, 0, 0);
            default -> {}
        }
    }

    /** Each element's own landing sound. TODO(sound): our own impact set; these are vanilla placeholders. */
    public static SoundEvent impactSound(MagicElement el) {
        return switch (el) {
            case SUN -> SoundEvents.FIRECHARGE_USE;
            case FROST -> SoundEvents.GLASS_BREAK;
            case STORM -> SoundEvents.TRIDENT_HIT;
            case HEX -> SoundEvents.WITHER_SHOOT;
            case SOUL -> SoundEvents.SOUL_ESCAPE.value();
            case BLIGHT -> SoundEvents.SLIME_SQUISH_SMALL;
            case GEOMANCY -> SoundEvents.STONE_BREAK;
            default -> SoundEvents.AMETHYST_CLUSTER_HIT;
        };
    }

    public static void impactSound(ServerLevel level, MagicElement el, double x, double y, double z, float volume) {
        level.playSound(null, x, y, z, impactSound(el), SoundSource.PLAYERS, volume, el == MagicElement.HEX ? 1.6F : 1.2F);
    }
}
