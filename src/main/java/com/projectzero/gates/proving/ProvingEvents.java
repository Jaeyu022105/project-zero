package com.projectzero.gates.proving;

import com.mojang.brigadier.CommandDispatcher;
import com.projectzero.ProjectZero;
import com.projectzero.gates.GateService;
import com.projectzero.towers.boss.FloorBossController;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge bus events and op debug commands for the solo Proving Gate (§5).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ProvingEvents {
    private ProvingEvents() {}

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ProvingGateService.clearRuntimeState();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel sl && sl.dimension().equals(GateService.DUNGEON)) {
            ProvingGateService.tickDungeon(sl);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob boss) || !(boss.level() instanceof ServerLevel sl)) return;
        FloorBossController ctrl = ProvingGateService.controllerForBoss(boss.getUUID());
        if (ctrl == null) return;
        if (event.getSource().getEntity() instanceof ServerPlayer sp) {
            ctrl.recordParticipant(sp);
        }
        if (ctrl.interceptDamage(sl, boss, event.getAmount())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerCommands(event.getDispatcher());
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("proving")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.literal("open")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String err = ProvingGateService.openProvingGate(p, true);
                                    if (err != null) {
                                        ctx.getSource().sendFailure(Component.literal(err));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal("Opened a Proving Gate for " + p.getGameProfile().getName())
                                            .withStyle(ChatFormatting.WHITE), true);
                                    return 1;
                                }))
                        .then(Commands.literal("reset")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    p.getPersistentData().remove(ProvingGateService.LAST_PROVING_TICK_KEY);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Reset Proving Gate weekly cooldown.")
                                            .withStyle(ChatFormatting.AQUA), true);
                                    return 1;
                                }))));
    }
}
