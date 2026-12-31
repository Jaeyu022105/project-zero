package com.projectzero.continent;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.projectzero.ProjectZero;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** {@code /pz continent seals|seal <n>|reset|start <n>}: an op's look at, and hand in, their own progress. For testing. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ContinentCommands {
    private ContinentCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("continent")
                        .then(Commands.literal("seals").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            for (ContinentRules r : ContinentRules.values()) {
                                int[] at = ContinentProgress.progress(p, r);
                                String line = r.number() + " (" + r.band() + "): open " + ContinentProgress.open(p, r.number()) + ", reached "
                                        + ContinentProgress.reached(p, r.number()) + ", seal " + ContinentProgress.hasSeal(p, r.number())
                                        + " " + at[0] + "/" + at[1] + (r.bossTypes().isEmpty() ? " gates" : " bosses")
                                        + (ContinentProgress.start(p) == r.number() ? ", awakened here" : "");
                                ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                            }
                            for (int n = 2; n <= ContinentRules.values().length; n++) {
                                Component no = com.projectzero.transport.FlightService.seal(p, n);
                                String to = "Flight to " + n + ": ";
                                ctx.getSource().sendSuccess(() -> Component.literal(to).append(no == null ? Component.literal("allowed") : no), false);
                            }
                            return 1;
                        }))
                        .then(Commands.literal("seal").then(Commands.argument("seal", IntegerArgumentType.integer(1, 4)).executes(ctx -> {
                            ContinentProgress.grant(ctx.getSource().getPlayerOrException(), ContinentRules.byNumber(IntegerArgumentType.getInteger(ctx, "seal")));
                            ctx.getSource().sendSuccess(() -> Component.literal("Seal granted."), false);
                            return 1;
                        })))
                        .then(Commands.literal("reset").executes(ctx -> {
                            ContinentProgress.revoke(ctx.getSource().getPlayerOrException());
                            ctx.getSource().sendSuccess(() -> Component.literal("Seals, bosses and opened continents forgotten."), false);
                            return 1;
                        }))));
    }
}
