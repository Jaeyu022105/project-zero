package com.projectzero.npc.schedule;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Op debug command: {@code /pz npc schedule <entity>} (DESIGN-DOCUMENT.md §22i).
 * Displays an NPC's home, workplace, leisure spot, schedule template, and current block/activity.
 */
public final class ScheduleCommands {
    private ScheduleCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("npc")
                        .then(Commands.literal("schedule")
                                .then(Commands.argument("entity", EntityArgument.entity())
                                        .executes(ctx -> inspect(ctx.getSource(),
                                                EntityArgument.getEntity(ctx, "entity")))))));
    }

    private static int inspect(CommandSourceStack src, Entity entity) {
        if (!(entity instanceof ScheduledNpc scheduled)) {
            src.sendFailure(Component.literal(entity.getName().getString()
                    + " does not use the shared NPC schedule system."));
            return 0;
        }
        NpcPlaces p = scheduled.npcPlaces();
        long dayTime = entity.level().getDayTime();
        ScheduleBlock block = scheduled.npcSchedule().blockAt(dayTime);
        NpcActivity act = scheduled.resolveActivity(block, dayTime);
        long tod = Math.floorMod(dayTime, 24000L);
        int hour = (int) ((tod / 1000L + 6L) % 24L);
        int min = (int) ((tod % 1000L) * 60L / 1000L);

        src.sendSuccess(() -> Component.literal("[" + entity.getName().getString() + " · "
                + scheduled.scheduleRoleLabel() + "]").withStyle(ChatFormatting.AQUA), false);
        src.sendSuccess(() -> Component.literal(String.format(
                "  Clock: %02d:%02d (%d) | Block: %s | Activity: %s | Template: %s",
                hour, min, tod, block.label(), act.label(), scheduled.npcSchedule().name()))
                .withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(() -> Component.literal("  Town: " + (p.townId().isEmpty() ? "(none)" : p.townId())
                + " | Home: " + fmt(p.home())
                + " | Work: " + fmt(p.workplace())
                + " | Leisure: " + fmt(p.leisureSpot())
                + (p.dawnSpot() != null ? " | Dawn: " + fmt(p.dawnSpot()) : ""))
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static String fmt(@Nullable BlockPos pos) {
        return pos == null ? "-" : pos.toShortString();
    }
}
