package com.projectzero.mobs.hydra;

import com.projectzero.ProjectZero;
import com.projectzero.equipment.EquipmentService;
import com.projectzero.equipment.PlayerAccessories;
import com.projectzero.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks brazier-ignited melee weapons (10 s cauterise buff), capstone sealing channels (2 s,
 * interrupted by damage), and the Elder Hydra Eye trophy accessory regeneration effect
 * (DESIGN-DOCUMENT.md §33d).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HydraEvents {
    private HydraEvents() {}

    private record ChannelState(BlockPos capstonePos, UUID hydraId, int ticksDone) {}
    private record EyeRegenState(int delayLeft, int activeLeft) {}

    private static final Map<UUID, Long> ALIGHT_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, ChannelState> CHANNELS = new ConcurrentHashMap<>();
    private static final Map<UUID, EyeRegenState> EYE_REGEN = new ConcurrentHashMap<>();

    public static void igniteWeapon(ServerPlayer player, int ticks) {
        ALIGHT_UNTIL.put(player.getUUID(), player.serverLevel().getGameTime() + ticks);
    }

    public static boolean isWeaponAlight(ServerPlayer player) {
        Long until = ALIGHT_UNTIL.get(player.getUUID());
        if (until == null) return false;
        if (player.serverLevel().getGameTime() >= until) {
            ALIGHT_UNTIL.remove(player.getUUID(), until);
            return false;
        }
        return true;
    }

    public static void startCapstoneChannel(ServerPlayer player, BlockPos pos, MireHydraEntity hydra) {
        CHANNELS.put(player.getUUID(), new ChannelState(pos.immutable(), hydra.getUUID(), 0));
        player.displayClientMessage(Component.literal("Sealing the Elder Head... (stay still)"), true);
        player.serverLevel().playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    @SubscribeEvent
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Damage interrupts capstone sealing channel.
        if (CHANNELS.remove(player.getUUID()) != null) {
            player.displayClientMessage(Component.literal("Capstone channel interrupted!"), true);
        }
        // Elder Hydra Eye: after taking damage, slowly regen health unless Burned.
        if (wearsElderHydraEye(player)) {
            EYE_REGEN.put(player.getUUID(), new EyeRegenState(
                    HydraRules.ELDER_EYE_DELAY_TICKS, HydraRules.ELDER_EYE_DURATION_TICKS));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        ServerLevel sl = player.serverLevel();

        // Subtle flame particles while brazier-ignited weapon buff is active.
        if (isWeaponAlight(player) && sl.getGameTime() % 6 == 0) {
            sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.1, player.getZ(),
                    1, 0.25, 0.2, 0.25, 0.01);
        }

        // Capstone sealing channel tick.
        ChannelState ch = CHANNELS.get(player.getUUID());
        if (ch != null) {
            if (!player.isAlive() || player.blockPosition().distSqr(ch.capstonePos) > HydraRules.CAPSTONE_MAX_DIST * HydraRules.CAPSTONE_MAX_DIST) {
                CHANNELS.remove(player.getUUID());
                player.displayClientMessage(Component.literal("Capstone channel cancelled."), true);
            } else {
                Entity raw = sl.getEntity(ch.hydraId);
                if (!(raw instanceof MireHydraEntity hydra) || !hydra.isElderDowned()) {
                    CHANNELS.remove(player.getUUID());
                } else {
                    int next = ch.ticksDone + 1;
                    if (next % 10 == 0) {
                        int pct = Math.min(100, (next * 100) / HydraRules.CAPSTONE_CHANNEL_TICKS);
                        player.displayClientMessage(Component.literal("Sealing Elder Head: " + pct + "%"), true);
                    }
                    if (next >= HydraRules.CAPSTONE_CHANNEL_TICKS) {
                        CHANNELS.remove(player.getUUID());
                        hydra.sealElderHead(player);
                    } else {
                        CHANNELS.put(player.getUUID(), new ChannelState(ch.capstonePos, ch.hydraId, next));
                    }
                }
            }
        }

        // Elder Hydra Eye regeneration (pauses/off while Burned).
        EyeRegenState eye = EYE_REGEN.get(player.getUUID());
        if (eye != null) {
            if (player.isOnFire() || !wearsElderHydraEye(player)) {
                if (!wearsElderHydraEye(player)) EYE_REGEN.remove(player.getUUID());
                return;
            }
            if (eye.delayLeft > 0) {
                EYE_REGEN.put(player.getUUID(), new EyeRegenState(eye.delayLeft - 1, eye.activeLeft));
            } else if (eye.activeLeft > 0) {
                if (eye.activeLeft % 20 == 0 && player.getHealth() < player.getMaxHealth()) {
                    player.heal(HydraRules.ELDER_EYE_HEAL_PER_SEC);
                }
                EYE_REGEN.put(player.getUUID(), new EyeRegenState(0, eye.activeLeft - 1));
            } else {
                EYE_REGEN.remove(player.getUUID());
            }
        }
    }

    private static boolean wearsElderHydraEye(ServerPlayer player) {
        PlayerAccessories acc = EquipmentService.get(player);
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            if (acc.get(i).is(ModItems.ELDER_HYDRA_EYE.get())) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ALIGHT_UNTIL.remove(id);
        CHANNELS.remove(id);
        EYE_REGEN.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ALIGHT_UNTIL.clear();
        CHANNELS.clear();
        EYE_REGEN.clear();
    }
}
