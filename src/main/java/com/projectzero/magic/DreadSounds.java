package com.projectzero.magic;

import com.projectzero.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

/**
 * Scarier spell sound (owner, 2026-12-07: "modify the current sounds we have to be more scary"). Every
 * layer is one of our sound events ({@link ModSounds}: vanilla sounds pitched far down in sounds.json);
 * this class stacks them per tier and fakes reverb with two quieter, lower replays over ~20 ticks.
 * <ul>
 *   <li>Charge: a low rising drone and a heartbeat.</li>
 *   <li>Ultimate wind-up: a distant roar and a shriek.</li>
 *   <li>Release: the element's voice, a layered boom and thunder.</li>
 *   <li>Aftermath: a long rumble; ultimates are heard hundreds of blocks away (volume sets the range,
 *       16 blocks per point).</li>
 * </ul>
 */
public final class DreadSounds {
    private DreadSounds() {}

    /** How big the moment is. */
    public enum Tier { BOLT, MID, FULL, ULT }

    public static SoundEvent element(MagicElement el) {
        RegistryObject<SoundEvent> s = switch (el) {
            case SUN -> ModSounds.SUN;
            case FROST -> ModSounds.FROST;
            case STORM -> ModSounds.STORM;
            case HEX -> ModSounds.HEX;
            case SOUL -> ModSounds.SOUL;
            case BLIGHT -> ModSounds.BLIGHT;
            case GEOMANCY -> ModSounds.GEOMANCY;
            default -> ModSounds.ARCANE;
        };
        return s.get();
    }

    /**
     * Every spell sound goes through here: pitched down (×{@link MagicRules#DREAD_PITCH}), a little louder,
     * and louder ones get a low echo, so the existing spell sounds read heavier and more ominous.
     */
    public static void spell(net.minecraft.world.level.Level level, double x, double y, double z, SoundEvent ev, float volume, float pitch) {
        float p = Math.max(MagicRules.DREAD_MIN_PITCH, pitch * MagicRules.DREAD_PITCH);
        float v = volume * MagicRules.DREAD_VOLUME;
        level.playSound(null, x, y, z, ev, SoundSource.PLAYERS, v, p);
        if (v >= MagicRules.DREAD_ECHO_FROM && level instanceof ServerLevel sl) {
            MagicScheduler.later(MagicRules.DREAD_ECHO_TICKS, () -> sl.playSound(null, x, y, z, ev, SoundSource.PLAYERS, v * 0.4F, p * 0.9F));
        }
    }

    public static void spell(net.minecraft.world.level.Level level, double x, double y, double z,
                             net.minecraft.core.Holder<SoundEvent> ev, float volume, float pitch) {
        spell(level, x, y, z, ev.value(), volume, pitch);
    }

    /** One sound now, then two lower, quieter echoes. */
    public static void echo(ServerLevel level, Vec3 at, SoundEvent ev, float volume, float pitch) {
        play(level, at, ev, volume, pitch);
        MagicScheduler.later(MagicRules.DREAD_ECHO_TICKS, () -> play(level, at, ev, volume * 0.5F, pitch * 0.94F));
        MagicScheduler.later(MagicRules.DREAD_ECHO_TICKS * 2 + 4, () -> play(level, at, ev, volume * 0.25F, pitch * 0.88F));
    }

    public static void play(ServerLevel level, Vec3 at, SoundEvent ev, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, ev, SoundSource.PLAYERS, volume, pitch);
    }

    /** Charging: a drone that climbs with the charge, and a heartbeat. {@code k} is 0-1. */
    public static void charge(ServerLevel level, Vec3 at, float k) {
        play(level, at, ModSounds.CHARGE_DRONE.get(), 0.8F + k, 0.7F + 0.5F * k);
        play(level, at, ModSounds.HEARTBEAT.get(), 1.2F + k, 1.0F);
    }

    /** An ultimate gathering: a roar far off and a shriek, heard across the area. */
    public static void windup(ServerLevel level, Vec3 at, double radius) {
        float range = (float) Math.max(4.0, radius / 8.0);
        echo(level, at, ModSounds.ULT_WINDUP.get(), range, 1.0F);
        MagicScheduler.later(10, () -> play(level, at, ModSounds.SHRIEK.get(), range * 0.6F, 0.9F));
        play(level, at, ModSounds.HEARTBEAT.get(), range * 0.5F, 0.8F);
    }

    /** A spell lands: its element, then booms and thunder by size, then the long rumble. */
    public static void release(ServerLevel level, Vec3 at, MagicElement el, Tier tier) {
        float v = switch (tier) {
            case BOLT -> 1.2F;
            case MID -> 3.0F;
            case FULL -> 6.0F;
            case ULT -> MagicRules.DREAD_ULT_VOLUME;
        };
        play(level, at, element(el), v, 1.0F);
        if (tier == Tier.BOLT) return;
        echo(level, at, ModSounds.RELEASE_BOOM.get(), v, 1.0F);
        if (tier == Tier.MID) return;
        echo(level, at, ModSounds.RELEASE_THUNDER.get(), v, 1.0F);
        MagicScheduler.later(16, () -> play(level, at, ModSounds.RUMBLE.get(), v, 1.0F));
        if (tier == Tier.ULT) {
            MagicScheduler.later(6, () -> play(level, at, ModSounds.DREAD.get(), v * 0.7F, 1.0F));
            MagicScheduler.later(40, () -> play(level, at, ModSounds.RUMBLE.get(), v * 0.8F, 0.85F));
            MagicScheduler.later(80, () -> play(level, at, ModSounds.RUMBLE.get(), v * 0.5F, 0.75F));
        }
    }

    /** The tier of a crater of this radius. */
    public static Tier tierOf(double radius) {
        if (radius > MagicRules.TERRAIN_FULL_RADIUS * 1.3) return Tier.ULT;
        if (radius > MagicRules.TERRAIN_MID_RADIUS * 1.2) return Tier.FULL;
        if (radius > MagicRules.TERRAIN_BOLT_RADIUS * 1.5) return Tier.MID;
        return Tier.BOLT;
    }
}
