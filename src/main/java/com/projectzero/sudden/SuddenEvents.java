package com.projectzero.sudden;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.keyed.KeyGateService;
import com.projectzero.gates.keyed.KeyRules;
import com.projectzero.leveling.KillCredit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.function.Predicate;

/** Keeps the clocks of Sudden Quests, counts what falls, and drops Rift Keys from gate bosses. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SuddenEvents {
    private SuddenEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        boolean second = event.getServer().getTickCount() % 20 == 7;
        for (ServerPlayer p : List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            SuddenQuests.tick(p);
            if (second) SuddenQuests.second(p);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        ServerPlayer by = SuddenQuests.behind(event.getSource().getEntity());
        SuddenQuests.died(dead, by != null ? by : KillCredit.of(event));
        dropKey(level, dead);
    }

    private static void dropKey(ServerLevel level, LivingEntity dead) {
        var tag = dead.getPersistentData();
        ServerLevel dungeon = level.getServer().getLevel(GateService.DUNGEON);
        if (!tag.getBoolean(MobScaling.GATE_BOSS_KEY) || !tag.contains(GateDungeonArena.DUNGEON_SLOT_KEY) || dungeon == null) return;
        var rec = DungeonSavedData.get(dungeon).record(tag.getInt(GateDungeonArena.DUNGEON_SLOT_KEY));
        if (rec == null || rec.keyOwner != null || rec.proving || level.random.nextFloat() >= KeyRules.BOSS_DROP) return;
        ItemEntity drop = new ItemEntity(level, dead.getX(), dead.getY() + 0.5, dead.getZ(), KeyGateService.key(rec.rank));
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer p) SuddenQuests.left(p); }

    /** Rests, purchases and readings outlive a death. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        var from = event.getOriginal().getPersistentData();
        for (String k : List.copyOf(from.getAllKeys())) {
            if (k.startsWith(ProjectZero.MOD_ID + ":sudden_") || k.equals(com.projectzero.store.StoreService.KEY) || k.equals(com.projectzero.association.reading.ManaReading.KEY)) event.getEntity().getPersistentData().put(k, from.get(k).copy());
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { SuddenQuests.clear(); }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("sudden")
                .then(Commands.literal("finish").executes(c -> run(c.getSource(), SuddenQuests::finish)))
                .then(Commands.literal("drop").executes(c -> run(c.getSource(), SuddenQuests::drop)))
                .then(Commands.literal("info").executes(c -> say(c.getSource(), SuddenQuests.describe(c.getSource().getPlayerOrException()))));
        for (SuddenKind k : SuddenKind.values()) if (k != SuddenKind.BETRAYED) root.then(Commands.literal(k.id).executes(c -> run(c.getSource(), p -> SuddenQuests.start(p, k))));
        var key = Commands.literal("key");
        for (GateRank r : GateRank.values()) key.then(Commands.literal(r.name()).executes(c -> run(c.getSource(), p -> p.getInventory().add(KeyGateService.key(r)))));
        event.getDispatcher().register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(root).then(key));
    }

    private static int run(CommandSourceStack source, Predicate<ServerPlayer> what) throws CommandSyntaxException {
        boolean ok = what.test(source.getPlayerOrException());
        return say(source, ok ? "done" : "that cannot happen here");
    }

    private static int say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
