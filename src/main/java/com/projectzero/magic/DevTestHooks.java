package com.projectzero.magic;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Developer test tools for the spell scale (operators only).
 * <ul>
 *   <li>{@code /pz magic testcast <spell> [tier]}: fires a spell as you, at full charge (or the given tier),
 *       with no mana, cooldown or wind-up, so every spell's terrain can be checked quickly. Channels run
 *       for 3 s.</li>
 *   <li>With the JVM property {@code projectzero.autotest.script} pointing at a text file, the first player
 *       to join runs its lines ({@code <delay ticks> <command without slash>}) in order: unattended
 *       playtests that log what happened (the crater load reports come from {@link BlockBlast}). Lines added to the
 *       file while the game runs are run too, so a test can be steered from outside.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DevTestHooks {
    private DevTestHooks() {}

    private static boolean scriptRan;

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").then(Commands.literal("magic").then(Commands.literal("testcast")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("spell", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                SkillRegistry.all().stream().filter(Skill::isSpell).map(Skill::id), b))
                        .executes(ctx -> testcast(ctx.getSource(), ResourceLocationArgument.getId(ctx, "spell"), -1))
                        .then(Commands.argument("tier", IntegerArgumentType.integer(0, 9))
                                .executes(ctx -> testcast(ctx.getSource(), ResourceLocationArgument.getId(ctx, "spell"),
                                        IntegerArgumentType.getInteger(ctx, "tier"))))))));
    }

    private static int testcast(CommandSourceStack src, ResourceLocation id, int tierArg) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        Skill skill = SkillRegistry.get(id);
        if (skill == null || !skill.isSpell()) {
            src.sendFailure(Component.literal("Not a spell: " + id));
            return 0;
        }
        SpellSpec spec = skill.spell();
        int maxTier = spec.maxChargeTier();
        int tier = tierArg < 0 ? maxTier : Math.min(tierArg, maxTier);
        int level = MagicRules.level(p);
        CastContext c = new CastContext(p, skill, spec, tier, maxTier, MagicRules.chargeMult(tier, maxTier, false), 1.0, 1.0,
                false, level, MagicRules.intPoints(p), 1.0, 0, 1);
        MagicSpells.SpellBehavior b = MagicSpells.get(skill.behavior());
        MagicSpells.ChannelBehavior ch = MagicSpells.getChannel(skill.behavior());
        boolean ok;
        if (b != null) {
            ok = b.fire(c);
        } else if (ch != null) {
            ok = ch.tick(c, 0);
            for (int t = 1; t < 200; t++) {
                int tt = t;
                MagicScheduler.later(t, () -> {
                    if (p.isAlive()) ch.tick(c, tt);
                });
            }
        } else {
            src.sendFailure(Component.literal("No behaviour for " + id));
            return 0;
        }
        ProjectZero.LOGGER.info("[AutoTest] testcast {} tier {}/{} at level {} -> {}", id, tier, maxTier, level, ok);
        src.sendSuccess(() -> Component.literal("Cast " + skill.displayName().getString() + " (tier " + tier + "): " + ok), false);
        return ok ? 1 : 0;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        String script = System.getProperty("projectzero.autotest.script");
        if (script == null || scriptRan || !(event.getEntity() instanceof ServerPlayer p)) return;
        scriptRan = true;
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(script));
        } catch (java.io.IOException e) {
            ProjectZero.LOGGER.warn("[AutoTest] cannot read {}", script, e);
            return;
        }
        int ticks = schedule(p, lines);
        ProjectZero.LOGGER.info("[AutoTest] scheduled {} lines over {} ticks", lines.size(), ticks);
        follow(p, Path.of(script), lines.size());
    }

    /** Looks at the script twice a second and runs the lines added since; their delays count from then. */
    private static void follow(ServerPlayer p, Path script, int seen) {
        MagicScheduler.later(10, () -> {
            int now = seen;
            try {
                List<String> lines = Files.readAllLines(script);
                if (lines.size() > seen) schedule(p, lines.subList(seen, lines.size()));
                now = lines.size();
            } catch (java.io.IOException e) {
                ProjectZero.LOGGER.warn("[AutoTest] cannot read {}", script, e);
            }
            follow(p, script, now);
        });
    }

    private static int schedule(ServerPlayer p, List<String> lines) {
        int at = 0;
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int sp = line.indexOf(' ');
            if (sp < 0) continue;
            at += Integer.parseInt(line.substring(0, sp));
            String cmd = line.substring(sp + 1);
            MagicScheduler.later(at, () -> {
                ProjectZero.LOGGER.info("[AutoTest] /{}", cmd);
                if (cmd.equals("!quit")) {
                    net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> com.projectzero.client.DevAutoJoin::quit);
                    return;
                }
                if (cmd.startsWith("!shot ")) {
                    net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> com.projectzero.client.DevAutoJoin.shot(cmd.substring(6).strip()));
                    return;
                }
                if (cmd.startsWith("!perf")) {
                    net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> com.projectzero.client.FrameTimer.run(cmd.substring(5)));
                    return;
                }
                if (cmd.startsWith("!set ")) {
                    String[] set = cmd.split(" ");
                    net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> com.projectzero.client.FrameTimer.set(set[1], set[2]));
                    return;
                }
                var source = p.createCommandSourceStack().withPermission(4)
                        .withSource(new net.minecraft.commands.CommandSource() {
                            @Override public void sendSystemMessage(Component text) { ProjectZero.LOGGER.info("[AutoTest] {}", text.getString()); }
                            @Override public boolean acceptsSuccess() { return true; }
                            @Override public boolean acceptsFailure() { return true; }
                            @Override public boolean shouldInformAdmins() { return false; }
                        });
                p.getServer().getCommands().performPrefixedCommand(source, cmd);
            });
        }
        return at;
    }
}
