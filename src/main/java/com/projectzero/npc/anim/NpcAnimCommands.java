package com.projectzero.npc.anim;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.npc.moments.NpcMomentDefinition;
import com.projectzero.npc.moments.NpcMomentRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Review &amp; QA debug commands for NPC animations and Life Moments:
 * <ul>
 *     <li>{@code /pz npc anim <entity> <animation>} — forces an animation on an NPC for review.</li>
 *     <li>{@code /pz npc anim list} — lists all available {@link NpcAnimId}s.</li>
 *     <li>{@code /pz npc moment <entity> <moment>} — makes an NPC find the nearest fitting perch and do it.</li>
 *     <li>{@code /pz npc moment list} — lists all loaded JSON Life Moments.</li>
 * </ul>
 */
public final class NpcAnimCommands {
    private NpcAnimCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("npc")
                        .then(Commands.literal("anim")
                                .then(Commands.literal("list")
                                        .executes(ctx -> listAnims(ctx.getSource())))
                                .then(Commands.argument("entity", EntityArgument.entity())
                                        .then(Commands.argument("animation", StringArgumentType.word())
                                                .suggests((c, b) -> {
                                                    List<String> ids = new ArrayList<>();
                                                    for (NpcAnimId a : NpcAnimId.values()) ids.add(a.id());
                                                    return SharedSuggestionProvider.suggest(ids, b);
                                                })
                                                .executes(ctx -> forceAnim(
                                                        ctx.getSource(),
                                                        EntityArgument.getEntity(ctx, "entity"),
                                                        StringArgumentType.getString(ctx, "animation"))))))
                        .then(Commands.literal("moment")
                                .then(Commands.literal("list")
                                        .executes(ctx -> listMoments(ctx.getSource())))
                                .then(Commands.argument("entity", EntityArgument.entity())
                                        .then(Commands.argument("moment", StringArgumentType.word())
                                                .suggests((c, b) -> {
                                                    List<String> ids = new ArrayList<>();
                                                    for (NpcMomentDefinition def : NpcMomentRegistry.all()) ids.add(def.id());
                                                    return SharedSuggestionProvider.suggest(ids, b);
                                                })
                                                .executes(ctx -> forceMoment(
                                                        ctx.getSource(),
                                                        EntityArgument.getEntity(ctx, "entity"),
                                                        StringArgumentType.getString(ctx, "moment"))))))));
    }

    private static int listAnims(CommandSourceStack source) {
        StringBuilder sb = new StringBuilder();
        NpcAnimId[] all = NpcAnimId.values();
        for (int i = 0; i < all.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(all[i].id());
        }
        source.sendSuccess(() -> Component.literal("NPC Animations (" + all.length + "): " + sb)
                .withStyle(ChatFormatting.AQUA), false);
        return all.length;
    }

    private static int forceAnim(CommandSourceStack source, Entity target, String animRaw) {
        if (!(target instanceof AnimatedNpc npc)) {
            source.sendFailure(Component.literal(target.getDisplayName().getString() + " is not an AnimatedNpc."));
            return 0;
        }
        NpcAnimId anim = NpcAnimId.byId(animRaw);
        if (anim == null) {
            source.sendFailure(Component.literal("Unknown NPC animation '" + animRaw + "'. Use /pz npc anim list."));
            return 0;
        }
        npc.forceDebugAnim(anim, anim == NpcAnimId.NONE ? 0 : NpcAnimRules.DEBUG_FORCE_TICKS);
        source.sendSuccess(() -> Component.literal("Forced animation '" + anim.id() + "' on "
                + target.getDisplayName().getString() + " (temperament: " + npc.temperament().id() + ").")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int listMoments(CommandSourceStack source) {
        var all = NpcMomentRegistry.all();
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (NpcMomentDefinition def : all) {
            if (i++ > 0) sb.append(", ");
            sb.append(def.id()).append(" [").append(def.perch().id()).append("]");
        }
        source.sendSuccess(() -> Component.literal("NPC Life Moments (" + all.size() + "): " + sb)
                .withStyle(ChatFormatting.GOLD), false);
        return all.size();
    }

    private static int forceMoment(CommandSourceStack source, Entity target, String momentId) {
        if (!(target instanceof AnimatedNpc npc)) {
            source.sendFailure(Component.literal(target.getDisplayName().getString() + " is not an AnimatedNpc."));
            return 0;
        }
        NpcMomentDefinition def = NpcMomentRegistry.get(momentId);
        if (def == null) {
            source.sendFailure(Component.literal("Unknown NPC moment '" + momentId + "'. Use /pz npc moment list."));
            return 0;
        }
        npc.forceDebugAnim(NpcAnimId.NONE, 0);
        npc.queueForcedMoment(def.id());
        source.sendSuccess(() -> Component.literal("Queued life moment '" + def.id() + "' (perch: "
                + def.perch().id() + ") on " + target.getDisplayName().getString()
                + " (temperament: " + npc.temperament().id() + ").")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }
}
