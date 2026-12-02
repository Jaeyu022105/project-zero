package com.projectzero.client.fx;

import com.projectzero.ProjectZero;
import com.projectzero.client.ClientSealedZoneCache;
import com.projectzero.fx.Fx;
import com.projectzero.gates.SealedZoneRules;
import com.projectzero.gates.SealedZoneSavedData;
import com.projectzero.network.SealedZoneSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Placeholder client visuals for Sealed Zones (DESIGN-DOCUMENT.md §9):
 * - Spawns dome-edge particles near the player.
 * - Applies a subtle rank-colored fog/sky tint while inside a SEALED zone.
 *
 * <p>TODO(claude-art): replace placeholder particle wall & fog tint with a real translucent
 * rift-light dome renderer reading {@link ClientSealedZoneCache#zones()}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SealedZoneClientFx {
    private SealedZoneClientFx() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null || mc.isPaused()) return;
        if (mc.options.particles().get() == ParticleStatus.MINIMAL) return;

        var zones = ClientSealedZoneCache.zones();
        if (zones.isEmpty()) return;

        RandomSource r = level.random;
        int samples = mc.options.particles().get() == ParticleStatus.DECREASED ? 6 : 16;

        for (SealedZoneSyncPacket.ZoneView z : zones) {
            if (z.stateOrdinal() == SealedZoneSavedData.State.CLEARED.ordinal()) continue;
            double dist = SealedZoneRules.horizontalDistance(z.center(), player.getX(), player.getZ());
            if (Math.abs(dist - z.radius()) > 48.0) continue;

            double baseAngle = Math.atan2(player.getZ() - (z.center().getZ() + 0.5),
                    player.getX() - (z.center().getX() + 0.5));
            int rgb = z.rank().argb() & 0xFFFFFF;
            boolean warning = z.stateOrdinal() == SealedZoneSavedData.State.WARNING.ordinal();

            for (int i = 0; i < samples; i++) {
                double a = baseAngle + (r.nextDouble() - 0.5) * 0.85;
                double px = z.center().getX() + 0.5 + Math.cos(a) * z.radius();
                double pz = z.center().getZ() + 0.5 + Math.sin(a) * z.radius();
                double py = player.getY() - 3.0 + r.nextDouble() * 14.0;
                if (warning) {
                    level.addParticle(ParticleTypes.REVERSE_PORTAL, px, py, pz, 0.0, 0.08, 0.0);
                } else {
                    level.addParticle(Fx.mote(rgb, 1.3F), px, py, pz, 0.0, 0.04, 0.0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        for (SealedZoneSyncPacket.ZoneView z : ClientSealedZoneCache.zones()) {
            if (z.stateOrdinal() != SealedZoneSavedData.State.SEALED.ordinal()) continue;
            if (!SealedZoneRules.isInsideDome(z.center(), z.radius(), player.getX(), player.getY(), player.getZ())) continue;

            int argb = z.rank().argb();
            float tr = ((argb >> 16) & 0xFF) / 255.0F;
            float tg = ((argb >> 8) & 0xFF) / 255.0F;
            float tb = (argb & 0xFF) / 255.0F;
            // Subtle atmospheric tint inside the dome (TODO(claude-art)).
            event.setRed(Mth.lerp(0.28F, event.getRed(), tr * 0.55F));
            event.setGreen(Mth.lerp(0.28F, event.getGreen(), tg * 0.55F));
            event.setBlue(Mth.lerp(0.28F, event.getBlue(), tb * 0.55F));
            return;
        }
    }
}
