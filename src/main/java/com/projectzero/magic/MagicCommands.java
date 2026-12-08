package com.projectzero.magic;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

/**
 * Magic test commands (MAGIC-COMBAT-PLAN §3a2):
 * {@code /pz wand <element>} (op) gives a creative test wand;
 * {@code /pz magic load <spell>|clear} loads a spell on the held catalyst's left-click (the wheel's server side);
 * {@code /pz magic circle <1-7>}, {@code /pz magic mana} (op) set the Mage Circle and refill mana;
 * {@code /pz magic info} prints the held catalyst and cast numbers.
 */
public final class MagicCommands {
    private MagicCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("wand").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("element", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(MagicElement.values()).map(MagicElement::id), b))
                                .executes(ctx -> giveWand(ctx.getSource(), StringArgumentType.getString(ctx, "element")))))
                // Test kit: a full robe outfit of one set (MAGIC-COMBAT-PLAN §10h).
                .then(Commands.literal("robe").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("set", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(com.projectzero.magic.armor.MageSet.values()).map(com.projectzero.magic.armor.MageSet::id), b))
                                .executes(ctx -> robe(ctx.getSource(), StringArgumentType.getString(ctx, "set"), false))
                                .then(Commands.literal("ascendant")
                                        .executes(ctx -> robe(ctx.getSource(), StringArgumentType.getString(ctx, "set"), true)))))
                .then(Commands.literal("magic")
                        .then(Commands.literal("lesson")
                                .then(Commands.argument("spell", ResourceLocationArgument.id())
                                        .executes(ctx -> lessonPick(ctx.getSource(), ResourceLocationArgument.getId(ctx, "spell")))))
                        .then(Commands.literal("weave")
                                .then(Commands.argument("spell", ResourceLocationArgument.id())
                                        .executes(ctx -> weave(ctx.getSource(), ResourceLocationArgument.getId(ctx, "spell")))))
                        .then(Commands.literal("load")
                                .then(Commands.literal("clear").executes(ctx -> load(ctx.getSource(), null)))
                                .then(Commands.argument("spell", ResourceLocationArgument.id())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                                SkillRegistry.all().stream().filter(Skill::isSpell).map(Skill::id), b))
                                        .executes(ctx -> load(ctx.getSource(), ResourceLocationArgument.getId(ctx, "spell")))))
                        // Writes a spell on a page of the off-hand tome. TODO(Skill Workbench): page writing moves there.
                        .then(Commands.literal("tome")
                                .then(Commands.argument("page", IntegerArgumentType.integer(1, 2))
                                        .then(Commands.literal("clear").executes(ctx -> tome(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "page"), null)))
                                        .then(Commands.argument("spell", ResourceLocationArgument.id())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                                        SkillRegistry.all().stream().filter(Skill::isSpell).map(Skill::id), b))
                                                .executes(ctx -> tome(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page"),
                                                        ResourceLocationArgument.getId(ctx, "spell"))))))
                        .then(Commands.literal("circle").requires(src -> src.hasPermission(2))
                                .then(Commands.argument("circle", IntegerArgumentType.integer(1, CircleRank.MAX))
                                        .executes(ctx -> circle(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "circle")))))
                        .then(Commands.literal("mana").requires(src -> src.hasPermission(2))
                                .executes(ctx -> mana(ctx.getSource())))
                        // Test sandbox: level 200, Circle VII, all spells, no mana cost or cooldowns, the full test kit.
                        .then(Commands.literal("sandbox").requires(src -> src.hasPermission(2))
                                .then(Commands.literal("on").executes(ctx -> sandbox(ctx.getSource(), true, true)))
                                .then(Commands.literal("off").executes(ctx -> sandbox(ctx.getSource(), false, false)))
                                .then(Commands.literal("kit").executes(ctx -> {
                                    MagicSandbox.giveKit(ctx.getSource().getPlayerOrException());
                                    ctx.getSource().sendSuccess(() -> Component.literal("Sandbox kit given."), false);
                                    return 1;
                                })))
                        .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
                        // M11: build an Azure Spire here, set tower standing, bind a deciphered spell at a Skill Workbench.
                        .then(Commands.literal("tower").requires(src -> src.hasPermission(2))
                                .executes(ctx -> tower(ctx.getSource())))
                        .then(Commands.literal("standing").requires(src -> src.hasPermission(2))
                                .then(Commands.argument("value", IntegerArgumentType.integer(0, 1000))
                                        .executes(ctx -> {
                                            ServerPlayer pl = ctx.getSource().getPlayerOrException();
                                            com.projectzero.magic.tower.SpireStanding.set(pl, IntegerArgumentType.getInteger(ctx, "value"));
                                            ctx.getSource().sendSuccess(() -> Component.literal("Tower standing set."), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("workbench")
                                .then(Commands.argument("key", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            ServerPlayer pl = ctx.getSource().getPlayerOrException();
                                            String err = com.projectzero.magic.tower.SkillWorkbenchBlock.bind(pl,
                                                    StringArgumentType.getString(ctx, "key"));
                                            if (err != null) {
                                                ctx.getSource().sendFailure(Component.literal(err));
                                                return 0;
                                            }
                                            return 1;
                                        })))
                        // Picks the element specialty (§7b) for testing; players pick it at the tower examiner (M11).
                        .then(Commands.literal("specialty").requires(src -> src.hasPermission(2))
                                .then(Commands.argument("element", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                new String[]{"sun", "frost", "storm", "hex", "soul", "blight"}, b))
                                        .executes(ctx -> specialty(ctx.getSource(), StringArgumentType.getString(ctx, "element")))))
                        // Spawns the Rift Magus (§8a) 8 blocks ahead as a B-rank boss; "spellblade" a Duskborn Spellblade.
                        .then(Commands.literal("riftmagus").requires(src -> src.hasPermission(2))
                                .executes(ctx -> spawnCaster(ctx.getSource(), true)))
                        .then(Commands.literal("spellblade").requires(src -> src.hasPermission(2))
                                .executes(ctx -> spawnCaster(ctx.getSource(), false)))));
    }

    private static int giveWand(CommandSourceStack src, String raw) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        MagicElement element = MagicElement.byName(raw);
        if (element == null) {
            src.sendFailure(Component.literal("Unknown element '" + raw + "'."));
            return 0;
        }
        Item item = ModItems.testWand(element);
        if (item == null) {
            // TODO(M5, M9): each school's test wand ships with that school.
            src.sendFailure(Component.literal("The " + element.id() + " test wand ships with its school (M5/M9)."));
            return 0;
        }
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        src.sendSuccess(() -> Component.literal("Gave the " + element.id() + " test wand."), false);
        return 1;
    }

    private static int load(CommandSourceStack src, ResourceLocation spell) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        String err = CastService.loadSpell(player, spell);
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(spell == null ? "Left-click: Mana Bolt / hold: Piercing Ray."
                : "Loaded " + Skill.displayName(spell).getString() + " on left-click."), false);
        return 1;
    }

    private static int tome(CommandSourceStack src, int page, @org.jetbrains.annotations.Nullable ResourceLocation spell)
            throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        net.minecraft.world.item.ItemStack off = player.getOffhandItem();
        if (!(off.getItem() instanceof FocusItem f) || f.kind() != FocusItem.Kind.TOME) {
            src.sendFailure(Component.literal("Hold a tome in your off-hand."));
            return 0;
        }
        if (spell != null) {
            Skill skill = SkillRegistry.get(spell);
            if (skill == null || !skill.isSpell()) {
                src.sendFailure(Component.literal("Not a spell: " + spell));
                return 0;
            }
            if (!SkillService.get(player).hasLearned(spell) && !player.isCreative()) {
                src.sendFailure(Component.literal("You have not learned " + skill.displayName().getString() + "."));
                return 0;
            }
        }
        FocusItem.setPage(off, page, spell);
        src.sendSuccess(() -> Component.literal(spell == null ? "Tome page " + page + " cleared."
                : "Tome page " + page + ": " + Skill.displayName(spell).getString() + "."), false);
        return 1;
    }

    private static int circle(CommandSourceStack src, int circle) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        CircleRank.set(player, circle);
        MageProgress.grantRitual(player);
        com.projectzero.equipment.EquipmentService.refreshEffects(player);
        src.sendSuccess(() -> Component.literal("Mage Circle set to " + SkillService.roman(circle) + "."), false);
        return 1;
    }

    private static int sandbox(CommandSourceStack src, boolean on, boolean kit) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        if (on) MagicSandbox.enable(player, kit && !MagicSandbox.on(player));
        else MagicSandbox.disable(player);
        src.sendSuccess(() -> Component.literal(on
                ? "Sandbox ON: level 200, Circle VII, every spell learned, no mana cost, no cooldowns."
                : "Sandbox OFF (level, circle and spells stay)."), false);
        return 1;
    }

    private static int mana(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        SkillService.setMana(player, SkillService.maxMana(player));
        src.sendSuccess(() -> Component.literal("Mana refilled."), false);
        return 1;
    }

    private static int robe(CommandSourceStack src, String name, boolean ascendant) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        com.projectzero.magic.armor.MageSet set = com.projectzero.magic.armor.MageSet.byName(name);
        if (set == null) {
            src.sendFailure(Component.literal("Unknown robe set: " + name));
            return 0;
        }
        for (Item item : com.projectzero.magic.armor.MageArmor.allItems()) {
            ItemStack s = com.projectzero.magic.armor.MageArmor.create(item, set);
            if (ascendant && set.isSchool()) s.set(com.projectzero.registry.ModDataComponents.MAGE_ASCENDANT.get(), true);
            if (!player.getInventory().add(s)) player.drop(s, false);
        }
        src.sendSuccess(() -> Component.literal("Gave a " + set.id() + " robe outfit."), false);
        return 1;
    }

    private static int lessonPick(CommandSourceStack src, ResourceLocation spell) throws CommandSyntaxException {
        String err = MagicLessons.pick(src.getPlayerOrException(), spell);
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        return 1;
    }

    private static int weave(CommandSourceStack src, ResourceLocation spell) throws CommandSyntaxException {
        String err = com.projectzero.magic.armor.RuneloomBlock.weave(src.getPlayerOrException(), spell);
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        return 1;
    }

    private static int spawnCaster(CommandSourceStack src, boolean magus) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        net.minecraft.world.phys.Vec3 at = player.position().add(player.getLookAngle().multiply(8, 0, 8));
        net.minecraft.world.entity.Mob mob;
        if (magus) {
            var m = com.projectzero.registry.ModEntities.RIFT_MAGUS.get().create(level);
            if (m == null) return 0;
            m.dress();
            m.moveTo(at.x, player.getY() + 1, at.z, player.getYRot() + 180F, 0F);
            com.projectzero.gates.GateDungeonArena.applyBossRankScaling(m, com.projectzero.gates.GateRank.B);
            mob = m;
        } else {
            var m = com.projectzero.registry.ModEntities.DUSKBORN_SPELLBLADE.get().create(level);
            if (m == null) return 0;
            m.moveTo(at.x, player.getY(), at.z, player.getYRot() + 180F, 0F);
            com.projectzero.gates.MobScaling.apply(m, com.projectzero.gates.GateRank.B, 55);
            mob = m;
        }
        level.addFreshEntity(mob);
        src.sendSuccess(() -> Component.literal("Spawned " + mob.getType().getDescription().getString() + "."), false);
        return 1;
    }

    private static int tower(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        net.minecraft.core.Direction facing = player.getDirection().getOpposite();
        net.minecraft.core.BlockPos anchor = player.blockPosition().below().relative(player.getDirection(), 22);
        com.projectzero.magic.tower.SpireBuilder.build(player.serverLevel(), anchor, facing);
        src.sendSuccess(() -> Component.literal("Azure Spire built 22 blocks ahead; its courtyard faces you."), false);
        return 1;
    }

    private static int specialty(CommandSourceStack src, String name) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        MagicElement el = MagicElement.byName(name);
        if (el == null) {
            src.sendFailure(Component.literal("Unknown element: " + name));
            return 0;
        }
        String err = MageProgress.setSpecialty(player, el);
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        MageProgress.grantRitual(player);
        src.sendSuccess(() -> Component.literal("Element specialty: " + el.id() + " (+"
                + Math.round(MagicRules.SPECIALTY_POWER * 100) + "% power, weather ritual at Circle V)"), false);
        return 1;
    }

    private static int info(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        CastService.Catalyst cat = CastService.catalyst(player);
        PlayerSkills data = SkillService.get(player);
        int pInt = cat.test() ? (cat.testLevel() - 1) * MagicRules.TEST_INT_PER_LEVEL : MagicRules.intPoints(player);
        String msg = (cat.present() ? (cat.wand() ? "Wand scale" : "Staff scale") + ", power " + String.format("%.2f", cat.power())
                + (cat.test() ? ", TEST mode " + cat.testMode() + " level " + cat.testLevel() : "") : "No catalyst (slots at 70%)")
                + " | INT points " + pInt + " -> spell power +" + Math.round(MagicRules.spellPower(pInt) * 100) + "%"
                + " | cast speed x" + String.format("%.2f", MagicRules.castSpeedMult(MagicRules.agiPoints(player)))
                + " | Perfect Ward " + MagicRules.perfectWardTicks(MagicRules.sensePoints(player), cat.wand()) + "t"
                + " | ward panel HP " + String.format("%.1f", MagicRules.panelHp(SkillService.maxMana(player)))
                + " | mana " + data.currentMana() + "/" + SkillService.maxMana(player)
                + " | Circle " + SkillService.roman(CircleRank.of(player))
                + " | specialty " + (MageProgress.specialty(player) == null ? "none" : MageProgress.specialty(player).id());
        src.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }
}
