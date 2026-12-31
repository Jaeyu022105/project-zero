package com.projectzero.den.shade;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.den.DenEntities;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobRegistry;
import com.projectzero.jobs.JobService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Arrays;

/**
 * Testing the Monarch classes (operators only).
 *   /pz monarch take [class]         become a Monarch (the Umbral one by default), when nobody else is
 *   /pz monarch info                 who holds each authority, and your host
 *   /pz monarch window               the crown window
 *   /pz monarch give &lt;heir&gt;         pass down your newest authority without asking the heir
 *   /pz monarch seize &lt;loser&gt;       as if you had beaten another Monarch
 *   /pz monarch corpse &lt;boss&gt; &lt;rank&gt;  lay the body of a boss or monster at your feet, with its three tries
 */
final class MonarchCommands {
    private MonarchCommands() {}

    private static int take(ServerPlayer p, String name) {
        Job job = JobRegistry.get(ProjectZero.id(name));
        if (job == null || !job.monarch()) return 0;
        JobService.assign(p, job);
        return MonarchAuthority.holds(p, job.id()) ? 1 : 0;
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(Commands.literal("monarch")
                .then(Commands.literal("take").executes(ctx -> take(ctx.getSource().getPlayerOrException(), "umbral_monarch"))
                        .then(Commands.argument("class", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(JobRegistry.all().stream().filter(Job::monarch).map(j -> j.id().getPath()), b))
                                .executes(ctx -> take(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "class")))))
                .then(Commands.literal("window").executes(ctx -> {
                    CrownService.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("give").then(Commands.argument("heir", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer from = ctx.getSource().getPlayerOrException(), to = EntityArgument.getPlayer(ctx, "heir");
                    var held = MonarchAuthority.get(from.server).heldBy(from.getUUID());
                    String no = held.isEmpty() ? "screen.projectzero.crown.none" : MonarchAuthority.refusal(from, to, held.get(held.size() - 1));
                    if (no != null) {
                        ctx.getSource().sendFailure(Component.translatable(no));
                        return 0;
                    }
                    return MonarchAuthority.passDown(from, to, held.get(held.size() - 1)) ? 1 : 0;
                })))
                .then(Commands.literal("seize").then(Commands.argument("loser", EntityArgument.player()).executes(ctx -> {
                    MonarchAuthority.takenByForce(ctx.getSource().getPlayerOrException(), EntityArgument.getPlayer(ctx, "loser"));
                    return 1;
                })))
                .then(Commands.literal("info").executes(ctx -> {
                    for (Component line : CrownService.describe(ctx.getSource().getServer())) ctx.getSource().sendSuccess(() -> line, false);
                    if (ctx.getSource().getEntity() instanceof ServerPlayer p) for (Component line : ShadeService.describe(p)) ctx.getSource().sendSuccess(() -> line, false);
                    return 1;
                }))
                .then(Commands.literal("corpse").then(Commands.argument("boss", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(BuiltInRegistries.ENTITY_TYPE.keySet().stream().filter(k -> k.getNamespace().equals(ProjectZero.MOD_ID)).map(k -> k.getPath()), b))
                        .then(Commands.argument("rank", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(GateRank.values()).map(Enum::name), b))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ProjectZero.id(StringArgumentType.getString(ctx, "boss")));
                                    GateRank rank = GateRank.byName(StringArgumentType.getString(ctx, "rank"));
                                    if (rank == null || !(type.create(p.serverLevel()) instanceof Mob boss) || !Shades.canBeRaised(boss)) {
                                        ctx.getSource().sendFailure(Component.literal("No such rank, or this one cannot be raised."));
                                        return 0;
                                    }
                                    boolean named = Shades.isBoss(type, boss);
                                    if (named) GateDungeonArena.applyBossRankScaling(boss, rank);
                                    else MobScaling.apply(boss, rank, rank.maxLevel());
                                    FallenBossEntity body = new FallenBossEntity(DenEntities.FALLEN_BOSS.get(), p.serverLevel());
                                    body.fill(EntityType.getKey(type), named, rank, rank.maxLevel(), boss.getMaxHealth(), boss.getAttributeValue(Attributes.ATTACK_DAMAGE));
                                    var at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
                                    body.moveTo(at.x, at.y + 0.2, at.z, p.getYRot() + 90, 0);
                                    body.updateChance(p);
                                    p.serverLevel().addFreshEntity(body);
                                    return 1;
                                }))))));
    }
}
