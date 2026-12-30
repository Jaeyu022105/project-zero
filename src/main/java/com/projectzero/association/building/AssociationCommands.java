package com.projectzero.association.building;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** {@code /pz association build [facing] [town tier]} places a Frontier Office at the player's position. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AssociationCommands {
    private AssociationCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AssociationCharterItem.clearPending();
        com.projectzero.association.npc.AssociationStaffEntity.clearServerCaches();
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("association")
                        .then(Commands.literal("build")
                                .executes(ctx -> buildAt(ctx.getSource(), null, 1))
                                .then(Commands.argument("facing", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                List.of("north", "south", "east", "west"), b))
                                        .executes(ctx -> buildAt(ctx.getSource(), StringArgumentType.getString(ctx, "facing"), 1))
                                        .then(Commands.argument("tier", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 4))
                                                .executes(ctx -> buildAt(ctx.getSource(), StringArgumentType.getString(ctx, "facing"),
                                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "tier"))))))));
    }

    private static int buildAt(CommandSourceStack src, String facingRaw, int civTier)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerLevel level = src.getLevel();
        Direction facing = facingRaw == null
                ? src.getPlayerOrException().getDirection().getOpposite()
                : Direction.byName(facingRaw.toLowerCase());
        if (facing == null || !facing.getAxis().isHorizontal()) {
            src.sendFailure(Component.literal("Invalid facing: " + facingRaw + " (use north, south, east, west)."));
            return 0;
        }
        BlockPos anchor = BlockPos.containing(src.getPosition()).below();
        AssociationTier tier = AssociationTier.forCivTier(civTier);
        String blocked = AssociationBuilder.checkFootprint(level, anchor, facing, tier);
        if (blocked != null) {
            src.sendFailure(Component.literal("Cannot build here: " + blocked));
            return 0;
        }
        AssociationBuilder.build(level, anchor, facing, tier);
        src.sendSuccess(() -> Component.literal("Built " + tier.displayName + " (" + tier.width + "x" + tier.depth
                + ", facing " + facing.getName() + ") at " + anchor.toShortString() + "."), false);
        return 1;
    }
}
