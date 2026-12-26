package com.projectzero.client;

import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The game itself plays one fixed clank to a player whose raised shield catches a blow. The server already sends the
 * sound of that very weapon on that very shield ({@code combat.sound.HitSounds}), so the fixed one stays silent.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShieldBlockSound {
    private ShieldBlockSound() {}

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        var player = Minecraft.getInstance().player;
        if (sound == null || player == null || sound.getSource() != SoundSource.PLAYERS
                || !sound.getLocation().equals(SoundEvents.SHIELD_BLOCK.getLocation())) return;
        if (player.isBlocking() && player.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) < 0.01) event.setSound(null);
    }
}
