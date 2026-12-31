package com.projectzero.reach;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.projectzero.reach.world.ReachMap;
import com.projectzero.transport.Takeover;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /pz reach ...}: into the hidden realms and through their towers without a plane, for testing. */
final class ReachCommands {
    private ReachCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        var reach = Commands.literal("reach");
        for (Realm r : Realm.values()) {
            var one = Commands.literal(r == Realm.UPPER ? "upper" : "under").executes(ctx -> {
                ReachTravel.crash(ctx.getSource().getPlayerOrException(), r, new CompoundTag());
                return 1;
            });
            for (String place : new String[]{"town", "tower", "home"}) one.then(Commands.literal(place).executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                ReachMap.Site s = place.equals("town") ? ReachMap.town(r) : ReachMap.home(r);
                if (place.equals("tower")) ReachTowers.toFoot(p, r);
                else p.teleportTo(p.server.getLevel(r.level), s.x() + 0.5, s.y() + 2, s.z() + 30.5, 180F, 0);
                return 1;
            }));
            one.then(Commands.literal("floor").then(Commands.argument("floor", IntegerArgumentType.integer(1, ReachProgress.FLOORS)).executes(ctx -> {
                ReachTowers.toFloor(ctx.getSource().getPlayerOrException(), r, IntegerArgumentType.getInteger(ctx, "floor") - 1, false);
                return 1;
            })));
            one.then(Commands.literal("set").then(Commands.argument("conquered", IntegerArgumentType.integer(0, ReachProgress.FLOORS)).executes(ctx -> {
                ReachProgress.setFloor(ctx.getSource().getPlayerOrException(), r, IntegerArgumentType.getInteger(ctx, "conquered"));
                return 1;
            })));
            reach.then(one);
        }
        reach.then(Commands.literal("leave").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            ReachTravel.goHome(p, Realm.of(p.level()) == Realm.UNDER ? Realm.UNDER : Realm.UPPER);
            return 1;
        }));
        reach.then(Commands.literal("height").then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
            boolean ok = Takeover.lift(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "percent") / 100.0);
            if (!ok) ctx.getSource().sendFailure(Component.literal("Not on a flight."));
            return ok ? 1 : 0;
        })));
        d.register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(reach));
    }
}
