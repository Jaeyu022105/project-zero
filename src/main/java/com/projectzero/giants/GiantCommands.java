package com.projectzero.giants;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.projectzero.ProjectZero;
import com.projectzero.giants.titan.TitanEntity;
import com.projectzero.gods.GodHalls;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;

/** {@code /pz cyclops tp|wake} and {@code /pz titan tp|wake|sleep}: finds the island and the pit, and stirs who lives there. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID)
public final class GiantCommands {
    private GiantCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("pz").requires(src -> src.hasPermission(2));
        root.then(place("cyclops", "cyclops_island").then(Commands.literal("wake").executes(ctx -> {
            CyclopsEntity c = nearest(ctx.getSource(), CyclopsEntity.class);
            if (c != null) c.wake(ctx.getSource().getPlayer());
            return c == null ? 0 : 1;
        })));
        root.then(place("titan", "titans_pit").then(Commands.literal("wake").executes(ctx -> {
            TitanEntity t = nearest(ctx.getSource(), TitanEntity.class);
            if (t != null) t.wake(ctx.getSource().getPlayer());
            return t == null ? 0 : 1;
        })).then(Commands.literal("sleep").executes(ctx -> {
            TitanEntity t = nearest(ctx.getSource(), TitanEntity.class);
            if (t != null) t.settle();
            return t == null ? 0 : 1;
        })).then(Commands.literal("climb").then(Commands.argument("seal", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 3)).executes(ctx -> {
            TitanEntity t = nearest(ctx.getSource(), TitanEntity.class);
            if (t != null) t.put(ctx.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "seal"));
            return t == null ? 0 : 1;
        }))));
        event.getDispatcher().register(root);
    }

    private static <T extends Entity> T nearest(CommandSourceStack src, Class<T> type) {
        return src.getLevel().getEntitiesOfClass(type, net.minecraft.world.phys.AABB.ofSize(src.getPosition(), 200, 200, 200)).stream()
                .min(Comparator.comparingDouble(g -> g.distanceToSqr(src.getPosition()))).orElse(null);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> place(String name, String structure) {
        return Commands.literal(name).executes(ctx -> find(ctx.getSource(), structure, false))
                .then(Commands.literal("tp").executes(ctx -> find(ctx.getSource(), structure, true)));
    }

    private static int find(CommandSourceStack src, String structure, boolean go) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getServer().getLevel(Continent.FOURTH.dimension());
        if (level == null) return 0;
        BlockPos from = player.serverLevel() == level ? player.blockPosition() : BlockPos.ZERO;
        GodHalls.find(level, ResourceKey.create(Registries.STRUCTURE, ProjectZero.id(structure)), from, p -> {
            player.sendSystemMessage(Component.literal(p == null ? "No " + structure + " in reach" : structure + ": " + p.toShortString()));
            if (p == null || !go) return;
            int z = p.getZ() - 49;
            level.getChunk(p.getX() >> 4, z >> 4);   // the height is only known once the land is there
            player.teleportTo(level, p.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), z) + 1, z + 0.5, 0, 0);
        });
        return 1;
    }
}
