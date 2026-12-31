package com.projectzero.hired;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.leveling.KillCredit;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.XpRewards;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HiredEvents {
    private HiredEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 13) return;
        for (ServerPlayer p : List.copyOf(event.getServer().getPlayerList().getPlayers())) HiredTeams.second(p);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        var dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        if (dead.getPersistentData().getBoolean(MobScaling.GATE_BOSS_KEY)) HiredTeams.bossFell(level, dead);
        if (event.getSource().getEntity() instanceof HiredHunterEntity h && h.employer() != null && KillCredit.of(event) == null) {
            LevelingService.grantXp(h.employer(), Math.max(1, Math.round(XpRewards.forKill(dead, LevelingService.get(h.employer()).level()) * HireRules.KILL_SHARE)));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer p) HiredTeams.left(p); }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("hire")
                .then(Commands.literal("end").executes(c -> { HiredTeams.dismiss(c.getSource().getPlayerOrException(), "dismissed"); return 1; }))
                .then(Commands.literal("info").executes(c -> {
                    String s = HiredTeams.describe(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.literal(s), false);
                    return 1;
                }));
        for (GateRank r : GateRank.values()) {
            root.then(Commands.literal("team").then(Commands.literal(r.name()).executes(c -> HiredTeams.hire(c.getSource().getPlayerOrException(), r, 4, true, false) ? 1 : 0)));
            root.then(Commands.literal("traitors").then(Commands.literal(r.name()).executes(c -> HiredTeams.hire(c.getSource().getPlayerOrException(), r, 4, true, true) ? 1 : 0)));
        }
        event.getDispatcher().register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(root));
    }
}
