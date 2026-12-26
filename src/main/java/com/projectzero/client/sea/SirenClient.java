package com.projectzero.client.sea;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.siren.SirenEntity;
import com.projectzero.mobs.siren.SirenSong;
import com.projectzero.registry.ModSounds;
import com.projectzero.sea.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** The sirens' song in the listener's own game (DESIGN-DOCUMENT §36p): one voice for each singer, and feet that follow it. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SirenClient {
    private SirenClient() {}

    private static final Map<Integer, Voice> VOICES = new HashMap<>();

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null) {
            VOICES.clear();
            return;
        }
        if (mc.isPaused()) return;
        for (Iterator<Voice> it = VOICES.values().iterator(); it.hasNext(); ) if (it.next().isStopped()) it.remove();
        if (me.tickCount % 10 == 0) {
            for (SirenEntity s : mc.level.getEntitiesOfClass(SirenEntity.class, me.getBoundingBox().inflate(110), SirenEntity::isSinging)) {
                if (VOICES.containsKey(s.getId())) continue;
                Voice v = new Voice(s);
                VOICES.put(s.getId(), v);
                mc.getSoundManager().play(v);
            }
        }
        follow(me);
    }

    /** Off a ship the song turns the head and walks, or swims, the listener toward it. A ship's own wheel is turned in {@link ShipEntity}. */
    private static void follow(LocalPlayer me) {
        float hold = SirenSong.hold(me);
        if (hold <= 0 || me.isSpectator()) return;
        SirenEntity s = SirenSong.singer(me.level(), me.position());
        if (s == null) return;
        boolean aboard = me.isPassenger();
        float off = SirenSong.off(me.position(), me.getYRot(), s.position());
        // on deck the head only drifts a little: the hands are what she has
        float turn = Mth.clamp(off * 0.05F, -3F, 3F) * hold * (aboard ? 0.25F : 1F);
        me.setYRot(me.getYRot() + turn);
        if (aboard) return;
        Vec3 way = s.position().subtract(me.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 9) return;
        double push = (me.isInWater() ? 0.022 : me.onGround() ? 0.055 : 0.006) * hold;
        me.setDeltaMovement(me.getDeltaMovement().add(way.normalize().scale(push)));
    }

    /** Swells when she begins and dies away when she stops. */
    private static final class Voice extends AbstractTickableSoundInstance {
        private final SirenEntity from;

        Voice(SirenEntity from) {
            super(ModSounds.SIREN_SONG.get(from.voice() % ModSounds.SIREN_SONG.size()).get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
            this.from = from;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.02F;
            place();
        }

        @Override public boolean canStartSilent() { return true; }

        @Override
        public void tick() {
            boolean on = from.isSinging() && !from.isRemoved();
            volume = Mth.approach(volume, on ? 1F : 0F, on ? 0.02F : 0.07F);
            if (!on && volume <= 0.01F) stop();
            place();
        }

        private void place() {
            x = from.getX();
            y = from.getEyeY();
            z = from.getZ();
        }
    }
}
