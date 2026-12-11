package com.projectzero.gates.red;

import com.projectzero.ProjectZero;
import com.projectzero.towers.boss.FloorBossController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge bus events for Red Gate Worlds (§9):
 * reload listener, commands, Magistrate multi-bar interception, dimension tick, and red-gate death return.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RedGateEvents {
    private static final String DIED_IN_RED_GATE_KEY = ProjectZero.MOD_ID + ":died_in_red_gate";

    private RedGateEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new RedWorldRegistry());
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        RedGateCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        RedGateService.clearRuntimeState();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel sLevel && sLevel.dimension().equals(RedGateService.RED_GATE)) {
            RedGateService.tickRedGateDimension(sLevel);
        }
    }

    /** Routes damage on The Last Magistrate through its 3-bar FloorBossController. */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob boss) || !(boss.level() instanceof ServerLevel sLevel)) return;
        FloorBossController ctrl = RedGateService.controllerForBoss(boss.getUUID());
        if (ctrl == null) return;
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            ctrl.recordParticipant(attacker);
        }
        if (ctrl.interceptDamage(sLevel, boss, event.getAmount())) {
            event.setCanceled(true);
        }
    }

    /** Preserves red-gate return coordinates across death so dying returns the player to the gate entrance. */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        CompoundTag oldData = event.getOriginal().getPersistentData();
        if (event.getOriginal().level().dimension().equals(RedGateService.RED_GATE)
                && oldData.contains(ProjectZero.MOD_ID + ":red_gate_return")) {
            event.getEntity().getPersistentData().put(ProjectZero.MOD_ID + ":red_gate_return",
                    oldData.getCompound(ProjectZero.MOD_ID + ":red_gate_return").copy());
            event.getEntity().getPersistentData().putBoolean(DIED_IN_RED_GATE_KEY, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && sp.getPersistentData().getBoolean(DIED_IN_RED_GATE_KEY)) {
            sp.getPersistentData().remove(DIED_IN_RED_GATE_KEY);
            RedGateService.returnFromRedGate(sp);
        }
    }
}
