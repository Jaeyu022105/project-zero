package com.projectzero.combat.sound;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.skills.HitJuice.Weight;
import com.projectzero.skills.SkillFx;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.Locale;

/**
 * For listening: {@code /pz sounds play <strike> <surface>} plays eight blows in a row, {@code /pz sounds tour <strike>}
 * one weapon on every surface, {@code /pz sounds log} names each combat sound in chat as it plays.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SoundCommands {
    private SoundCommands() {}

    private static final int BLOWS = 8, BLOW_TICKS = 6, TOUR_TICKS = 16;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var strikes = Arrays.stream(Strike.values()).map(s -> s.id).toList();
        var surfaces = Arrays.stream(Surface.values()).map(s -> s.id).toList();
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("sounds")
                        .then(Commands.literal("log").executes(ctx -> {
                            HitSounds.log = !HitSounds.log;
                            ctx.getSource().sendSuccess(() -> Component.literal("Combat sound log " + (HitSounds.log ? "on" : "off")), false);
                            return 1;
                        }))
                        .then(Commands.literal("tour").then(Commands.argument("strike", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(strikes, b))
                                .executes(ctx -> tour(ctx.getSource(), StringArgumentType.getString(ctx, "strike")))))
                        .then(Commands.literal("play").then(Commands.argument("strike", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(strikes, b))
                                .then(Commands.argument("surface", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(surfaces, b))
                                        .executes(ctx -> play(ctx.getSource(), StringArgumentType.getString(ctx, "strike"),
                                                StringArgumentType.getString(ctx, "surface"))))))));
    }

    private static int play(CommandSourceStack src, String strike, String surface) {
        Strike k = find(Strike.values(), strike);
        Surface s = find(Surface.values(), surface);
        if (k == null || s == null) {
            src.sendFailure(Component.literal("No such weapon or surface."));
            return 0;
        }
        for (int i = 0; i < BLOWS; i++) later(src, 1 + i * BLOW_TICKS, k, s, false);
        return BLOWS;
    }

    private static int tour(CommandSourceStack src, String strike) {
        Strike k = find(Strike.values(), strike);
        if (k == null) {
            src.sendFailure(Component.literal("No such weapon."));
            return 0;
        }
        int t = 1;
        for (Surface s : Surface.values()) {
            later(src, t, k, s, true);
            later(src, t + BLOW_TICKS, k, s, false);
            t += TOUR_TICKS;
        }
        return Surface.values().length;
    }

    private static void later(CommandSourceStack src, int ticks, Strike k, Surface s, boolean name) {
        SkillFx.later(ticks, () -> {
            ServerPlayer p = src.getPlayer();
            Vec3 at = p == null ? src.getPosition() : p.getEyePosition().add(p.getLookAngle().scale(2));
            if (name && p != null) p.displayClientMessage(Component.literal(k.id + " on " + s.id), true);
            HitSounds.hit(src.getLevel(), null, at, k, s, Weight.LIGHT, SoundSource.PLAYERS, 1.0F, 1.0F);
        });
    }

    private static <E extends Enum<E>> E find(E[] all, String id) {
        for (E e : all) if (e.name().toLowerCase(Locale.ROOT).equals(id)) return e;
        return null;
    }
}
