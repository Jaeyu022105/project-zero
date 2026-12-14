package com.projectzero.mobs.drake;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Op debug commands for the six new wyvern, drake, and serpent kinds (§26d):
 * <ul>
 *     <li>{@code /pz wyrm spawn <kind>}</li>
 *     <li>{@code /pz wyrm info} (looked-at wyrm: kind, rank, HP, moveState, surface normal, current attack)</li>
 * </ul>
 */
public final class WyrmCommands {
    private WyrmCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("wyrm")
                        .then(Commands.literal("spawn")
                                .then(Commands.argument("kind", StringArgumentType.word())
                                        .suggests((c, b) -> {
                                            List<String> ids = new ArrayList<>();
                                            for (WyrmKind k : WyrmKind.values()) ids.add(k.id());
                                            return SharedSuggestionProvider.suggest(ids, b);
                                        })
                                        .executes(ctx -> spawnKind(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "kind")))))
                        .then(Commands.literal("info")
                                .executes(ctx -> inspectLookedAt(ctx.getSource())))
                        .then(Commands.literal("tame")
                                .executes(ctx -> tameLookedAt(ctx.getSource())))
                        .then(Commands.literal("grow")
                                .then(Commands.argument("stage", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(AbstractWyrmEntity.Growth.values()).map(g -> g.id), b))
                                        .executes(ctx -> growLookedAt(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "stage")))))));
    }

    private static int spawnKind(CommandSourceStack src, String rawKind)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        WyrmKind kind = WyrmKind.byId(rawKind);
        if (kind == null) {
            src.sendFailure(Component.literal("Unknown wyrm kind '" + rawKind
                    + "'. Valid: gloomhollow_wyvern, reedmire_wyvern, rimecrest_wyvern, cragback_drake, cinderhorn_drake, stormthread_serpent."));
            return 0;
        }
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        AbstractWyrmEntity entity = kind.entityType().create(level);
        if (entity == null) {
            src.sendFailure(Component.literal("Failed to instantiate " + kind.id()));
            return 0;
        }
        Vec3 ahead = player.position().add(player.getLookAngle().scale(4.5));
        double spawnY = kind.bodyPlan() == WyrmKind.BodyPlan.SERPENT ? player.getY() + 4.0 : player.getY();
        entity.moveTo(ahead.x, spawnY, ahead.z, player.getYRot(), 0.0F);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(entity.blockPosition()), MobSpawnType.COMMAND, null);
        level.addFreshEntity(entity);
        src.sendSuccess(() -> Component.literal("Spawned " + kind.displayName()
                + " [" + kind.bodyPlan().name() + ", Rank " + kind.rank().name()
                + ", hitbox " + kind.width() + "x" + kind.height() + "]").withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int inspectLookedAt(CommandSourceStack src)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        AbstractWyrmEntity target = findLookedAtWyrm(player, 32.0);
        if (target == null) {
            src.sendFailure(Component.literal("Look directly at a wyrm within 32 blocks."));
            return 0;
        }
        WyrmKind k = target.wyrmKind();
        Vec3 n = target.surfaceFrame().currentNormal();
        String atk = target.syncedAttackId().isEmpty()
                ? "idle"
                : target.syncedAttackId() + " (" + target.syncedAttackPhase().name() + " t=" + target.syncedPhaseTick() + ")";

        src.sendSuccess(() -> Component.literal("[" + k.displayName() + " · " + k.bodyPlan().name()
                + " · Rank " + k.rank().name() + "]").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
        src.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "  HP: %.1f/%.1f | MoveState: %s | WingReach: %.2f | Hitbox: %.1fx%.1f",
                target.getHealth(), target.getMaxHealth(), target.moveState().id(),
                target.wingReach(), target.getBbWidth(), target.getBbHeight()))
                .withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "  SurfaceNormal: (%.2f, %.2f, %.2f) attached=%s | Attack: %s",
                n.x, n.y, n.z, target.surfaceFrame().isAttached(), atk))
                .withStyle(ChatFormatting.GRAY), false);
        src.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "  Growth: %s (scale=%.2f) | Tamed=%s Saddled=%s | Trust=%d | Habit=%s (t=%d)",
                target.growth().id, target.getScale(), target.isTamed(), target.isSaddled(),
                target.trust(), target.habit().name(), target.habitTick()))
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    /** Tames the looked-at wyrm of a new kind to the command's player (owner 2026-12-14). */
    public static int tameLookedAt(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        AbstractWyrmEntity target = findLookedAtWyrm(player, 32.0);
        if (target == null) {
            src.sendFailure(Component.literal("Look at a wyvern, drake or serpent within 32 blocks."));
            return 0;
        }
        target.tameTo(player);
        src.sendSuccess(() -> Component.literal(target.wyrmKind().displayName() + " is tamed to you. It follows you and won't attack players.")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    /** Sets the looked-at wyrm's growth stage (tames it first if it is wild). */
    public static int growLookedAt(CommandSourceStack src, String rawStage)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        AbstractWyrmEntity target = findLookedAtWyrm(player, 32.0);
        if (target == null) {
            src.sendFailure(Component.literal("Look at a wyvern, drake or serpent within 32 blocks."));
            return 0;
        }
        AbstractWyrmEntity.Growth g = AbstractWyrmEntity.Growth.byId(rawStage);
        if (g == null) {
            src.sendFailure(Component.literal("Unknown stage '" + rawStage + "' (hatchling, young, juvenile, adult)."));
            return 0;
        }
        if (!target.isTamed()) target.tameTo(player);
        target.setGrowth(g);
        src.sendSuccess(() -> Component.literal(target.wyrmKind().displayName() + " is now " + g.id
                + " (" + Math.round(g.scale * 100) + "% size).").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    public static @Nullable AbstractWyrmEntity findLookedAtWyrm(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.5);
        AbstractWyrmEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : player.serverLevel().getEntities(player, box, x -> x.isAlive())) {
            AbstractWyrmEntity wyrm = null;
            if (e instanceof AbstractWyrmEntity w) {
                wyrm = w;
            } else if (e instanceof PartEntity<?> part && part.getParent() instanceof AbstractWyrmEntity w) {
                wyrm = w;
            }
            if (wyrm == null) continue;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 0.01) continue;
            double dot = to.normalize().dot(look);
            if (dot < 0.85) continue;
            double score = dist * (1.05 - dot);
            if (score < bestScore) {
                bestScore = score;
                best = wyrm;
            }
        }
        return best;
    }
}
