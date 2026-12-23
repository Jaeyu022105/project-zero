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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Arrays;

/**
 * Testing the Umbral Monarch (operators only).
 *   /pz monarch take                 become the Umbral Monarch, when nobody else is
 *   /pz monarch info                 who holds the authority, and your host
 *   /pz monarch corpse &lt;boss&gt; &lt;rank&gt;  lay the body of a boss or monster at your feet, with its three tries
 */
final class MonarchCommands {
    private MonarchCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(Commands.literal("monarch")
                .then(Commands.literal("take").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    Job job = JobRegistry.get(MonarchAuthority.UMBRAL_MONARCH);
                    if (job == null) return 0;
                    JobService.assign(p, job);
                    return MonarchAuthority.isMonarch(p) ? 1 : 0;
                }))
                .then(Commands.literal("info").executes(ctx -> {
                    MonarchAuthority a = MonarchAuthority.get(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Umbral Monarch: " + (a.holder() == null ? "nobody" : a.holderName())), false);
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
