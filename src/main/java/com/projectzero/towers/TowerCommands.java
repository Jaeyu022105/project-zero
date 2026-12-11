package com.projectzero.towers;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Debug commands for floor towers (DESIGN-DOCUMENT.md §21c):
 * <ul>
 *   <li>{@code /pz tower build <tower_id>} — places the tower near you</li>
 *   <li>{@code /pz tower floor <n>} — puts you at the foot/entry of floor n of the nearest tower</li>
 *   <li>{@code /pz tower reset <tower_id>} — resets progress and re-seals all floors</li>
 * </ul>
 */
public final class TowerCommands {
    private TowerCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("tower")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("build")
                                .then(Commands.argument("tower", StringArgumentType.word())
                                        .executes(ctx -> build(ctx.getSource(), StringArgumentType.getString(ctx, "tower"))))
                                .executes(ctx -> build(ctx.getSource(), "thornkeep")))
                        .then(Commands.literal("floor")
                                .then(Commands.argument("number", IntegerArgumentType.integer(1, 20))
                                        .executes(ctx -> teleportToFloor(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "number")))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("tower", StringArgumentType.word())
                                        .executes(ctx -> reset(ctx.getSource(), StringArgumentType.getString(ctx, "tower"))))
                                .executes(ctx -> reset(ctx.getSource(), "thornkeep")))));
    }

    private static int build(CommandSourceStack src, String towerId) {
        TowerDefinition def = TowerRegistry.get(towerId);
        if (def == null) {
            src.sendFailure(Component.literal("Unknown floor tower: " + towerId));
            return 0;
        }
        ServerLevel level = src.getLevel();
        BlockPos base = BlockPos.containing(src.getPosition());
        // Place tower 34 blocks North (-Z) of the player so its South entrance opens right in front of them!
        BlockPos origin = new BlockPos(base.getX(), Math.max(TowerRules.MIN_SURFACE_Y, base.getY()), base.getZ() - (def.outerRadius() + 12));
        TowerSavedData.TowerInstance inst = TowerService.buildLive(level, towerId, origin);
        if (inst == null) {
            src.sendFailure(Component.literal("Failed to build tower: " + towerId));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Built floor tower '" + towerId + "' at " + origin.toShortString()
                + " (entrance faces south toward you)."), true);
        return 1;
    }

    private static int teleportToFloor(CommandSourceStack src, int floorNumber) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
        ServerLevel level = player.serverLevel();
        TowerSavedData.TowerInstance nearest = TowerSavedData.get(level)
                .findNearest(level.dimension().location(), player.blockPosition(), null);
        if (nearest == null) {
            src.sendFailure(Component.literal("No floor tower found in this dimension. Run /pz tower build thornkeep first."));
            return 0;
        }
        TowerDefinition def = TowerRegistry.get(nearest.towerId);
        if (def == null || floorNumber < 1 || floorNumber > def.floorCount()) {
            src.sendFailure(Component.literal("Invalid floor number " + floorNumber + " for tower " + nearest.towerId));
            return 0;
        }
        BlockPos entry = TowerBuilder.floorEntryPos(nearest.origin, def, floorNumber);
        float yaw = TowerBuilder.entryZSign(floorNumber) > 0 ? 180.0F : 0.0F;
        player.teleportTo(level, entry.getX() + 0.5, entry.getY(), entry.getZ() + 0.5, yaw, 0.0F);
        src.sendSuccess(() -> Component.literal("Moved to " + nearest.towerId + " floor " + floorNumber + "."), false);
        return 1;
    }

    private static int reset(CommandSourceStack src, String towerId) {
        int count = TowerService.resetTower(src.getLevel(), towerId);
        if (count == 0 && TowerRegistry.get(towerId) == null) {
            src.sendFailure(Component.literal("Unknown floor tower: " + towerId));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Reset floor tower '" + towerId + "' (" + count + " instance(s) re-sealed)."), true);
        return 1;
    }
}
