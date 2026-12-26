package com.projectzero.gods;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.Comparator;

/** {@code /pz gods}: look at an oath, change it, find a hall, wake or still the nearest idol. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID)
public final class GodCommands {
    private GodCommands() {}

    private interface Act { int run(CommandContext<CommandSourceStack> ctx, ServerPlayer player, God god) throws CommandSyntaxException; }

    private static RequiredArgumentBuilder<CommandSourceStack, String> god(Act act) {
        return Commands.argument("god", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(God.values()).map(God::key), b))
                .executes(ctx -> with(ctx, act));
    }

    private static int with(CommandContext<CommandSourceStack> ctx, Act act) throws CommandSyntaxException {
        God g = God.byKey(StringArgumentType.getString(ctx, "god"));
        if (g == null) {
            ctx.getSource().sendFailure(Component.literal("poseidon, thor, ares or hel"));
            return 0;
        }
        return act.run(ctx, ctx.getSource().getPlayerOrException(), g);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2)).then(Commands.literal("gods")
                .executes(ctx -> status(ctx.getSource()))
                .then(Commands.literal("swear").then(god((ctx, p, g) -> {
                    boolean done = OathService.swear(p, g);
                    ctx.getSource().sendSuccess(() -> Component.literal(done ? "Sworn." : "Refused: " + OathService.refusal(p, g)), false);
                    return done ? 1 : 0;
                })))
                .then(Commands.literal("favour").then(Commands.argument("points", IntegerArgumentType.integer(-2000, 2000)).executes(ctx -> {
                    OathService.favour(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "points"));
                    return status(ctx.getSource());
                })))
                .then(Commands.literal("break").executes(ctx -> {
                    OathService.breakOath(ctx.getSource().getPlayerOrException(), nearest(ctx.getSource()));
                    return 1;
                }))
                .then(Commands.literal("defy").executes(ctx -> {
                    OathService.defy(ctx.getSource().getPlayerOrException(), nearest(ctx.getSource()));
                    return 1;
                }))
                .then(Commands.literal("forget").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    new Oath().save(p);
                    GodPowers.refresh(p);
                    return status(ctx.getSource());
                }))
                .then(Commands.literal("spark").then(god((ctx, p, g) -> {
                    OathService.beaten(p, g);
                    return status(ctx.getSource());
                })))
                .then(Commands.literal("beasts").then(god((ctx, p, g) -> OathService.sendBeasts(p, g) ? 1 : 0)))
                .then(Commands.literal("wake").executes(ctx -> {
                    GodEntity g = nearest(ctx.getSource());
                    if (g != null) g.wake(ctx.getSource().getPlayer());
                    return g != null ? 1 : 0;
                }))
                .then(Commands.literal("sleep").executes(ctx -> {
                    GodEntity g = nearest(ctx.getSource());
                    if (g != null) g.settle();
                    return g != null ? 1 : 0;
                }))
                .then(Commands.literal("return").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    BlockPos at = BlockPos.containing(ctx.getSource().getPosition());
                    int n = 0;
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-40, -12, -40), at.offset(40, 12, 40))) {
                        if (level.getBlockEntity(p) instanceof OathSeatBlockEntity s) {
                            s.comeBackNow();
                            n++;
                        }
                    }
                    return n;
                }))
                .then(Commands.literal("hall").then(god((ctx, p, g) -> hall(ctx.getSource(), p, g, false))
                        .then(Commands.literal("tp").executes(ctx -> with(ctx, (c, p, g) -> hall(c.getSource(), p, g, true))))))));
    }

    private static GodEntity nearest(CommandSourceStack src) {
        return src.getLevel().getEntitiesOfClass(GodEntity.class, net.minecraft.world.phys.AABB.ofSize(src.getPosition(), 160, 160, 160)).stream()
                .min(Comparator.comparingDouble(g -> g.distanceToSqr(src.getPosition()))).orElse(null);
    }

    private static int status(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        Oath o = Oath.of(p);
        long now = OathService.now(p);
        src.sendSuccess(() -> Component.literal("Sworn to " + (o.god == null ? "nobody" : o.god.key() + ", rank " + o.rank() + ", favour " + o.favour)
                + "; sparks " + names(o.sparks) + "; wrath " + names(o.wrath) + (o.defiant ? "; defies them all" : "")
                + (o.cursed(now) ? "; cursed for " + (o.cursedUntil - now) / 1200 + " min" : "")
                + (o.beastsAt > now ? "; beasts in " + (o.beastsAt - now) / 1200 + " min" : "")), false);
        return 1;
    }

    private static String names(int bits) {
        String s = String.join(" ", Arrays.stream(God.values()).filter(g -> (bits & g.bit()) != 0).map(God::key).toList());
        return s.isEmpty() ? "none" : s;
    }

    private static int hall(CommandSourceStack src, ServerPlayer player, God god, boolean go) {
        ServerLevel level = src.getServer().getLevel(Continent.FOURTH.dimension());
        if (level == null) return 0;
        BlockPos from = player.serverLevel() == level ? player.blockPosition() : BlockPos.ZERO;
        long start = System.currentTimeMillis();
        GodHalls.find(level, god, from, p -> {
            if (p == null) {
                player.sendSystemMessage(Component.literal("No hall of " + god.key() + " in reach (" + (System.currentTimeMillis() - start) + " ms)"));   // straight to the player: the search ends long after the command
                return;
            }
            player.sendSystemMessage(Component.literal("Hall of " + god.key() + ": " + p.toShortString() + " (" + (System.currentTimeMillis() - start) + " ms)"));
            if (!go) return;
            for (int cx = (p.getX() >> 4) - 3; cx <= (p.getX() >> 4) + 3; cx++) for (int cz = (p.getZ() >> 4) - 3; cz <= (p.getZ() >> 4) + 3; cz++) {
                for (var there : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (!(there instanceof OathSeatBlockEntity)) continue;
                    var front = there.getBlockState().getValue(OathSeatBlock.FACING);
                    BlockPos to = there.getBlockPos().relative(front, 16);     // on the floor before the idol, looking at it
                    player.teleportTo(level, to.getX() + 0.5, to.getY() - 3, to.getZ() + 0.5, front.getOpposite().toYRot(), -8);
                    return;
                }
            }
            player.teleportTo(level, p.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()) + 1, p.getZ() + 0.5, player.getYRot(), 20);
        });
        return 1;
    }
}
