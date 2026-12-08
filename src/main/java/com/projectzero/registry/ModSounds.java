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

    private static RegistryObject<SoundEvent> reg(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(ProjectZero.id(path)));
    }
}
