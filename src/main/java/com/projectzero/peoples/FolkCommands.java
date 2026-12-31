package com.projectzero.peoples;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Operator commands to look at the elves and dwarves and their trials without the windows:
 * {@code /pz folk list}, {@code /pz folk talk <role>}, {@code /pz folk choose <role> <option>}, {@code /pz folk trial}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FolkCommands {
    private FolkCommands() {}

    private static final double REACH = 160;

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(Commands.literal("folk")
                .then(Commands.literal("list").executes(c -> list(c.getSource())))
                .then(Commands.literal("trial").executes(c -> say(c.getSource(), FolkTrials.describe(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("talk").then(Commands.argument("role", StringArgumentType.word())
                        .executes(c -> talk(c.getSource(), StringArgumentType.getString(c, "role"), null))))
                .then(Commands.literal("choose").then(Commands.argument("role", StringArgumentType.word()).then(Commands.argument("option", StringArgumentType.word())
                        .executes(c -> talk(c.getSource(), StringArgumentType.getString(c, "role"), StringArgumentType.getString(c, "option"))))))));
    }

    private static int say(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static java.util.stream.Stream<FolkEntity> near(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(FolkEntity.class, p.getBoundingBox().inflate(REACH)).stream().sorted(Comparator.comparingDouble(p::distanceToSqr));
    }

    private static int list(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        StringBuilder out = new StringBuilder();
        near(src.getPlayerOrException()).forEach(f -> out.append(f.role().id()).append(' ').append(f.folkName()).append(" at ").append(f.blockPosition().toShortString())
                .append(' ').append(f.currentScheduleBlock()).append(f.isSleeping() ? " asleep" : "").append('\n'));
        return say(src, out.isEmpty() ? "nobody near" : out.toString().trim());
    }

    private static int talk(CommandSourceStack src, String role, @Nullable String option) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FolkEntity folk = near(p).filter(f -> f.role().id().equals(role)).findFirst().orElse(null);
        if (folk == null) return say(src, "no " + role + " near");
        DialogueView view = option == null ? FolkDialogue.open(folk, p) : FolkDialogue.choose(folk, p, option);
        if (view == null) return say(src, "(the talk ends)");
        StringBuilder out = new StringBuilder(view.speakerName().getString()).append(", ").append(view.speakerTitle().getString()).append(": ").append(view.line().getString());
        for (DialogueOption o : view.options()) out.append("\n  [").append(o.id()).append("] ").append(o.label().getString());
        return say(src, out.toString());
    }
}
