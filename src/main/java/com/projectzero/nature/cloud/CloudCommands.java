package com.projectzero.nature.cloud;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.projectzero.ProjectZero;
import com.projectzero.network.CloudStirPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * {@code /pz clouds fire|frost|force|wake|lightning|blast [radius]}: does it to the clouds along the line you look, to see
 * the effects without a dragon or a storm. {@code blast} and {@code lightning} go off {@link #AHEAD} blocks ahead.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CloudCommands {
    private CloudCommands() {}

    private static final double REACH = 600, AHEAD = 120;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> clouds = Commands.literal("clouds");
        add(clouds, "fire", CloudStirPacket.FIRE, 14F);
        add(clouds, "frost", CloudStirPacket.FROST, 24F);
        add(clouds, "force", CloudStirPacket.FORCE, 14F);
        add(clouds, "wake", CloudStirPacket.WAKE, 9F);
        add(clouds, "lightning", CloudStirPacket.SPARK, 6F);
        add(clouds, "blast", CloudStirPacket.BLAST, 35F);
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2)).then(clouds));
    }

    private static void add(LiteralArgumentBuilder<CommandSourceStack> to, String name, byte kind, float radius) {
        to.then(Commands.literal(name).executes(ctx -> run(ctx.getSource(), name, kind, radius))
                .then(Commands.argument("radius", FloatArgumentType.floatArg(2F, 80F))
                        .executes(ctx -> run(ctx.getSource(), name, kind, FloatArgumentType.getFloat(ctx, "radius")))));
    }

    private static int run(CommandSourceStack src, String name, byte kind, float radius) {
        Vec3 eye = src.getEntity() == null ? src.getPosition() : src.getEntity().getEyePosition();
        Vec3 look = Vec3.directionFromRotation(src.getRotation());
        boolean spot = kind == CloudStirPacket.BLAST || kind == CloudStirPacket.SPARK;
        Vec3 a = spot ? eye.add(look.scale(AHEAD)) : eye.add(look.scale(4)), b = spot ? a : eye.add(look.scale(REACH));
        CloudStir.send(src.getLevel(), new CloudStirPacket(kind, -1, a, b, radius, 1));
        src.sendSuccess(() -> Component.literal("Clouds: " + name), false);
        return 1;
    }
}
