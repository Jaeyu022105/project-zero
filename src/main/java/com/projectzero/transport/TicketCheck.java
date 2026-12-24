package com.projectzero.transport;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The conductor at a rider's seat (DESIGN-DOCUMENT §16f): asks for the ticket, clips it and wishes a good journey. The
 * walk itself is {@link TrainCrew.Route}; this only says the lines when it gets to a player.
 */
final class TicketCheck {
    /** Ticks after the conductor stops at the seat: the greeting, the punch, the good-bye. */
    private static final int ASK = 6, PUNCH = 44, WISH = 74;

    private final TrainCrew crew;
    private final TrainConsist consist;

    TicketCheck(TrainCrew crew, TrainConsist consist) {
        this.crew = crew;
        this.consist = consist;
    }

    /** Once a tick for each rider in their seat. */
    void tick(ServerPlayer player, int seat, int round, String destName) {
        int s = Math.floorMod(seat, consist.seats.size());
        for (TrainCrew.Member m : crew.members) {
            if (m.route() == null) continue;
            for (TrainCrew.Check c : m.route().checks) {
                if (c.seat() != s) continue;
                String modern = m.modern() ? "_modern" : "";
                switch (round - c.tick()) {
                    case ASK -> say(player, m, Component.translatable("dialogue.projectzero.train.check.ask" + modern));
                    case PUNCH -> {
                        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 0.6F, 1.7F);
                        say(player, m, Component.translatable("dialogue.projectzero.train.check.punch" + modern, destName, s + 1));
                    }
                    case WISH -> say(player, m, Component.translatable("dialogue.projectzero.train.check.wish" + modern));
                    default -> { }
                }
            }
        }
    }

    private static void say(ServerPlayer player, TrainCrew.Member m, MutableComponent line) {
        player.sendSystemMessage(Component.literal("[" + m.name() + " — Conductor] ").withStyle(ChatFormatting.AQUA)
                .append(line.withStyle(ChatFormatting.GRAY)));
    }
}
