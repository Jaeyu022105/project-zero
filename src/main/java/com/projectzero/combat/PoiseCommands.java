package com.projectzero.combat;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.Locale;

/** {@code /pz poise <entity selector>} prints current/max poise and stagger state (debug only; no HUD bar). */
public final class PoiseCommands {
    private PoiseCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("poise")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> inspect(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"))))));
    }

    private static int inspect(CommandSourceStack src, Collection<? extends Entity> targets) {
        int shown = 0;
        for (Entity e : targets) {
            if (!(e instanceof LivingEntity living) || living instanceof Player) continue;
            double cur = PoiseService.currentPoise(living);
            double max = PoiseService.maxPoise(living);
            boolean staggered = PoiseService.isStaggered(living);
            long rem = PoiseService.staggerTicksRemaining(living);
            String line = String.format(Locale.ROOT, "%s: poise %.1f / %.1f%s",
                    living.getDisplayName().getString(), cur, max,
                    staggered ? " [STAGGERED " + rem + "t]" : "");
            src.sendSuccess(() -> Component.literal(line), false);
            shown++;
        }
        if (shown == 0) {
            src.sendFailure(Component.literal("No non-player living entities matched."));
        }
        return shown;
    }
}
