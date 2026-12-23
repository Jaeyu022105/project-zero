package com.projectzero.combat.enemy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers the enemy attack JSON reload listener and {@code /pz enemy debug|attack <id>} commands.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EnemyAttackEvents {
    private EnemyAttackEvents() {}

    private static final Set<UUID> DEBUG_PLAYERS = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(EnemyAttackRegistry.INSTANCE);
        event.addListener(com.projectzero.combat.enemy.glyph.EnemyGlyphs.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerCommands(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DEBUG_PLAYERS.remove(event.getEntity().getUUID());
        EnemyAttackTokens.releaseForTarget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        EnemyAttackTokens.release(event.getEntity().getUUID());
        EnemyAttackTokens.releaseForTarget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        EnemyAttackTokens.release(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        DEBUG_PLAYERS.clear();
        EnemyAttackTokens.clearAll();
    }

    /** Sends a debug chat line to any player with {@code /pz enemy debug} active for whom {@code mob} is nearest within 32 blocks. */
    public static void broadcastDebug(Mob mob, String text) {
        if (DEBUG_PLAYERS.isEmpty() || !(mob.level() instanceof ServerLevel level)) return;
        double rSq = EnemyAttackRules.DEBUG_SEARCH_RADIUS * EnemyAttackRules.DEBUG_SEARCH_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (!DEBUG_PLAYERS.contains(player.getUUID())) continue;
            if (player.distanceToSqr(mob) > rSq) continue;
            Mob nearest = findNearestFrameworkMob(player);
            if (nearest == mob) {
                player.sendSystemMessage(Component.literal("[Enemy] ").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
            }
        }
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("enemy")
                        .then(Commands.literal("debug")
                                .executes(ctx -> toggleDebug(ctx.getSource())))
                        .then(Commands.literal("attack")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> forceAttack(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")))))));
    }

    private static int toggleDebug(CommandSourceStack src) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.literal("Player only."));
            return 0;
        }
        boolean enabled;
        if (DEBUG_PLAYERS.remove(player.getUUID())) {
            enabled = false;
        } else {
            DEBUG_PLAYERS.add(player.getUUID());
            enabled = true;
        }
        src.sendSuccess(() -> Component.literal("Enemy attack debug: " + (enabled ? "ON" : "OFF"))
                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
        return 1;
    }

    private static int forceAttack(CommandSourceStack src, String attackId) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.literal("Player only."));
            return 0;
        }
        Mob mob = findNearestFrameworkMob(player);
        if (!(mob instanceof EnemyAttackMob enemy)) {
            src.sendFailure(Component.literal("No framework enemy within " + (int) EnemyAttackRules.DEBUG_SEARCH_RADIUS + " blocks."));
            return 0;
        }
        EnemyAttack found = EnemyAttackRegistry.get(enemy.enemyMobKey(), attackId);
        if (found == null) {
            src.sendFailure(Component.literal("Unknown attack '" + attackId + "' for " + enemy.enemyMobKey() + "."));
            return 0;
        }
        enemy.attackController().forceNextAttack(attackId);
        src.sendSuccess(() -> Component.literal("Queued '" + attackId + "' on " + enemy.debugLabel() + ".")
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static @Nullable Mob findNearestFrameworkMob(ServerPlayer player) {
        double r = EnemyAttackRules.DEBUG_SEARCH_RADIUS;
        List<Mob> mobs = player.serverLevel().getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(r),
                m -> m instanceof EnemyAttackMob && m.isAlive());
        return mobs.stream()
                .min(Comparator.comparingDouble(m -> m.distanceToSqr(player)))
                .orElse(null);
    }
}
