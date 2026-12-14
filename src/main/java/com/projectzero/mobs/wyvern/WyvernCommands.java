package com.projectzero.mobs.wyvern;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Operator test commands for Wyvern taming, growth, and inspection (§23f).
 * {@code /pz wyvern tame} tames the looked-at young wyvern; {@code /pz wyvern grow <stage>} sets stage.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WyvernCommands {
    private WyvernCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("wyvern")
                        .then(Commands.literal("tame")
                                .executes(ctx -> tameLookedAt(ctx.getSource())))
                        .then(Commands.literal("grow")
                                .then(Commands.argument("stage", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                java.util.stream.Stream.of("hatchling", "young", "juvenile", "adult"), b))
                                        .executes(ctx -> growLookedAt(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "stage")))))
                        .then(Commands.literal("info")
                                .executes(ctx -> infoLookedAt(ctx.getSource())))));
    }

    private static int tameLookedAt(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        YoungWyvernEntity wyvern = findLookedAtWyvern(player, 24.0);
        if (wyvern == null) {
            // The new kinds (§26d) share this command: hand them to WyrmCommands.
            if (com.projectzero.mobs.drake.WyrmCommands.findLookedAtWyrm(player, 32.0) != null) {
                return com.projectzero.mobs.drake.WyrmCommands.tameLookedAt(source);
            }
            source.sendFailure(Component.translatable("command.projectzero.wyvern.none"));
            return 0;
        }
        if (wyvern.isWildAdult()) {
            source.sendFailure(Component.translatable("notice.projectzero.wyvern.wild_adult_reject"));
            return 0;
        }
        if (!wyvern.tameTo(player)) {
            source.sendFailure(Component.translatable("command.projectzero.wyvern.tame_failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.projectzero.wyvern.tamed"), false);
        return 1;
    }

    private static int growLookedAt(CommandSourceStack source, String rawStage) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        YoungWyvernEntity wyvern = findLookedAtWyvern(player, 24.0);
        if (wyvern == null) {
            if (com.projectzero.mobs.drake.WyrmCommands.findLookedAtWyrm(player, 32.0) != null) {
                return com.projectzero.mobs.drake.WyrmCommands.growLookedAt(source, rawStage);
            }
            source.sendFailure(Component.translatable("command.projectzero.wyvern.none"));
            return 0;
        }
        WyvernGrowthStage stage = WyvernGrowthStage.byName(rawStage);
        if (stage == null) {
            source.sendFailure(Component.literal("Unknown stage: " + rawStage + " (use young, juvenile, or adult)"));
            return 0;
        }
        if (!wyvern.isTamed()) {
            wyvern.tameTo(player);
        }
        wyvern.setGrowthStage(stage);
        source.sendSuccess(() -> Component.translatable("command.projectzero.wyvern.grew",
                Component.translatable("wyvern.projectzero.stage." + stage.id())), false);
        return 1;
    }

    private static int infoLookedAt(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        YoungWyvernEntity wyvern = findLookedAtWyvern(player, 24.0);
        if (wyvern == null) {
            if (com.projectzero.mobs.drake.WyrmCommands.findLookedAtWyrm(player, 32.0) != null) {
                return com.projectzero.mobs.drake.WyrmCommands.inspectLookedAt(source);
            }
            source.sendFailure(Component.translatable("command.projectzero.wyvern.none"));
            return 0;
        }
        String summary = String.format(
                "Wyvern [tamed=%s, stage=%s (%.0f%%, scale=%.2f), fed=%dt, owner=%s, trust=%d/%d, calm=%dt, sitting=%s, hp=%.1f/%.1f]",
                wyvern.isTamed(),
                wyvern.growthStage().id(), wyvern.growthProgress() * 100.0F, wyvern.growthScale(),
                wyvern.fedTicks(),
                wyvern.getOwnerUUID() != null ? wyvern.getOwnerUUID().toString().substring(0, 8) : "none",
                wyvern.trust(), wyvern.trustRequired(), wyvern.calmTicks(), wyvern.isSitting(),
                wyvern.getHealth(), wyvern.getMaxHealth());
        source.sendSuccess(() -> Component.literal(summary), false);
        return 1;
    }

    static @Nullable YoungWyvernEntity findLookedAtWyvern(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0);
        List<YoungWyvernEntity> candidates = player.level().getEntitiesOfClass(
                YoungWyvernEntity.class, search, Entity -> Entity.isAlive());

        YoungWyvernEntity best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (YoungWyvernEntity w : candidates) {
            Optional<Vec3> hit = w.getBoundingBox().inflate(0.6).clip(eye, end);
            if (hit.isPresent()) {
                double d = eye.distanceToSqr(hit.get());
                if (d < bestDistSq) {
                    bestDistSq = d;
                    best = w;
                }
            }
        }
        if (best != null) return best;

        // Fallback: closest wyvern roughly in front within 10 blocks.
        for (YoungWyvernEntity w : candidates) {
            double d = eye.distanceToSqr(w.position());
            if (d > 100.0) continue;
            Vec3 to = w.position().subtract(eye).normalize();
            if (look.dot(to) > 0.65 && d < bestDistSq) {
                bestDistSq = d;
                best = w;
            }
        }
        return best;
    }
}
