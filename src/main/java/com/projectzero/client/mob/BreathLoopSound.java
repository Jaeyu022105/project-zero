package com.projectzero.client.mob;

import com.projectzero.mobs.flight.BreathStream;
import com.projectzero.registry.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** The roar of a held breath: one loop that swells as it starts, thins with the breath and dies away on release. */
final class BreathLoopSound extends AbstractTickableSoundInstance {
    private final Entity from;
    private final BreathStream.Breather breather;

    BreathLoopSound(Entity from, BreathStream.Breather breather) {
        super(ModSounds.breath(breather.breathElement()).get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.from = from;
        this.breather = breather;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.15F;
        place();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        boolean on = breather.isBreathing() && from.isAlive() && !from.isRemoved();
        float strength = BreathStream.strength(breather.breathReserve());
        volume = Mth.lerp(on ? 0.4F : 0.22F, volume, on ? 0.55F + 0.55F * strength : 0F);
        pitch = 0.9F + 0.1F * strength;
        if (!on && volume < 0.02F) stop();
        place();
    }

    private void place() {
        x = from.getX();
        y = from.getEyeY();
        z = from.getZ();
    }
}
