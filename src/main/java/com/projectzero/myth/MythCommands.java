package com.projectzero.myth;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Operator diagnostics and spawning commands for Continent 1 myth encounters (§33e). */
public final class MythCommands {
    private MythCommands() {}

    public static final List<String> MYTH_IDS = List.of(
            "tarnmare", "stiffwalker", "gravewrapped", "talisman_torn",
            "shrikeflock", "snatchwing", "onestilt", "hookwing",
            "hoardmaw", "lumenhoof", "lorehorn",
            "marblewidow", "mismane", "thricemaw"
    );

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("myth").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("standing").executes(context -> standing(context.getSource())))
                        .then(Commands.literal("spawn")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(MYTH_IDS, b))
                                        .executes(ctx -> spawn(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))));
    }

    private static int standing(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
        MythStanding.Check check = MythStanding.check(player);
        source.sendSuccess(() -> Component.literal("Myth standing: " + check.good() + " (" + check.reason() + ")"), false);
        return check.good() ? 1 : 0;
    }

    private static int spawn(CommandSourceStack source, String rawId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        String id = rawId.trim();
        ResourceLocation key = id.contains(":") ? ResourceLocation.tryParse(id) : ProjectZero.id(id);
        if (key == null || !ForgeRegistries.ENTITY_TYPES.containsKey(key)) {
            source.sendFailure(Component.literal("Unknown myth entity id: " + rawId));
            return 0;
        }
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(key);
        if (type == null) {
            source.sendFailure(Component.literal("Entity type missing: " + key));
            return 0;
        }
        Entity entity = type.create(level);
        if (entity == null) {
            source.sendFailure(Component.literal("Failed to create entity: " + key));
            return 0;
        }
        entity.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        if (entity instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.COMMAND, null);
        }
        level.addFreshEntity(entity);
        source.sendSuccess(() -> Component.literal("Spawned " + key + " at " + player.blockPosition().toShortString()), false);
        return 1;
    }
}
