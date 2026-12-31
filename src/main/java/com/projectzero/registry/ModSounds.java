package com.projectzero.registry;

import com.projectzero.ProjectZero;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Our sound events (owner 2026-12-07: "modify the current sounds we have to be more scary"). Each one is
 * defined in sounds.json as vanilla sound events replayed much lower and heavier (no game audio files are
 * copied); {@link com.projectzero.magic.DreadSounds} layers them with delayed echoes.
 */
public final class ModSounds {
    private ModSounds() {}

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ProjectZero.MOD_ID);

    public static final RegistryObject<SoundEvent> CHARGE_DRONE = reg("magic.charge_drone");
    public static final RegistryObject<SoundEvent> HEARTBEAT = reg("magic.heartbeat");
    public static final RegistryObject<SoundEvent> ULT_WINDUP = reg("magic.ult_windup");
    public static final RegistryObject<SoundEvent> SHRIEK = reg("magic.shriek");
    public static final RegistryObject<SoundEvent> RELEASE_BOOM = reg("magic.release_boom");
    public static final RegistryObject<SoundEvent> RELEASE_THUNDER = reg("magic.release_thunder");
    public static final RegistryObject<SoundEvent> RUMBLE = reg("magic.rumble");
    public static final RegistryObject<SoundEvent> DREAD = reg("magic.dread");
    public static final RegistryObject<SoundEvent> SUN = reg("magic.sun");
    public static final RegistryObject<SoundEvent> FROST = reg("magic.frost");
    public static final RegistryObject<SoundEvent> STORM = reg("magic.storm");
    public static final RegistryObject<SoundEvent> HEX = reg("magic.hex");
    public static final RegistryObject<SoundEvent> SOUL = reg("magic.soul");
    public static final RegistryObject<SoundEvent> BLIGHT = reg("magic.blight");
    public static final RegistryObject<SoundEvent> ARCANE = reg("magic.arcane");
    public static final RegistryObject<SoundEvent> GEOMANCY = reg("magic.geomancy");

    /** The sirens' song, a loop for each of the three voices (tools/sounds/siren_song.py). */
    public static final java.util.List<RegistryObject<SoundEvent>> SIREN_SONG = java.util.List.of(reg("siren.song_high"), reg("siren.song_mid"), reg("siren.song_low"));
    public static final RegistryObject<SoundEvent> SIREN_SCREAM = reg("siren.scream");
    public static final RegistryObject<SoundEvent> SIREN_HURT = reg("siren.hurt");
    public static final RegistryObject<SoundEvent> SIREN_DEATH = reg("siren.death");

    // Houzhan fight staging cues (placeholder pitched vanilla sounds; music paused per owner).
    public static final RegistryObject<SoundEvent> HOUZHAN_INTRO = reg("boss.houzhan.intro");
    public static final RegistryObject<SoundEvent> HOUZHAN_PHASE_TWO = reg("boss.houzhan.phase_two");
    public static final RegistryObject<SoundEvent> HOUZHAN_STRETCH = reg("boss.houzhan.stretch");
    public static final RegistryObject<SoundEvent> HOUZHAN_PILLAR_SLAM = reg("boss.houzhan.pillar_slam");
    public static final RegistryObject<SoundEvent> HOUZHAN_DEATH = reg("boss.houzhan.death");
    public static final RegistryObject<SoundEvent> HOUZHAN_LEDGE_GRIP = reg("boss.houzhan.ledge_grip");
    public static final RegistryObject<SoundEvent> HOUZHAN_PLUNGE_WINDUP = reg("boss.houzhan.plunge_windup");
    public static final RegistryObject<SoundEvent> HOUZHAN_STAFF_WHEEL = reg("boss.houzhan.staff_wheel");
    public static final RegistryObject<SoundEvent> HOUZHAN_PERCH_EXTEND = reg("boss.houzhan.perch_extend");
    public static final RegistryObject<SoundEvent> HOUZHAN_PERCH_TOPPLE = reg("boss.houzhan.perch_topple");

    // TODO(claude-sound): deep sea leviathan calls, Lampsnuffer pulse, and Mire Hydra roar (§33a, §33b, §33d).
    public static final RegistryObject<SoundEvent> SEA_HOLLOWCRY_CALL = reg("sea.hollowcry_call");
    public static final RegistryObject<SoundEvent> SEA_MOORBACK_CALL = reg("sea.moorback_call");
    public static final RegistryObject<SoundEvent> SEA_LAMPSNUFFER_PULSE = reg("sea.lampsnuffer_pulse");
    public static final RegistryObject<SoundEvent> TRAIN_HORN = reg("train.horn");
    public static final RegistryObject<SoundEvent> TRAIN_WHISTLE = reg("train.whistle");
    /** A guard's pea whistle (tools/sounds/guard_whistle.py). */
    public static final RegistryObject<SoundEvent> GUARD_WHISTLE = reg("guard.whistle");
    private static final RegistryObject<SoundEvent> BREATH_FIRE = reg("wyrm.breath_fire");
    private static final RegistryObject<SoundEvent> BREATH_FROST = reg("wyrm.breath_frost");
    private static final RegistryObject<SoundEvent> BREATH_VENOM = reg("wyrm.breath_venom");
    private static final RegistryObject<SoundEvent> BREATH_STORM = reg("wyrm.breath_storm");
    public static final RegistryObject<SoundEvent> HYDRA_ROAR = reg("boss.hydra.roar");

    /** The loop under a dragon's held breath. */
    public static RegistryObject<SoundEvent> breath(com.projectzero.mobs.flight.BreathStream.Element element) {
        return switch (element) {
            case FIRE -> BREATH_FIRE;
            case FROST -> BREATH_FROST;
            case VENOM -> BREATH_VENOM;
            case STORM -> BREATH_STORM;
        };
    }

    private static RegistryObject<SoundEvent> reg(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(ProjectZero.id(path)));
    }
}
