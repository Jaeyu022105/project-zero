package com.projectzero.combat.mastery;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClass;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.stream.Stream;

/** Keeps weapon mastery across deaths and logins, and the op commands {@code /pz mastery [<weapon> <practice> | art]}. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaponMasteryEvents {
    private WeaponMasteryEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WeaponMasteryService.sync(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        WeaponMasteryService.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WeaponMasteryService.sync(player);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("mastery")
                        .executes(ctx -> list(ctx.getSource()))
                        .then(Commands.literal("art").executes(ctx -> fillArt(ctx.getSource())))
                        .then(Commands.argument("weapon", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(families().map(wc -> wc.id), b))
                                .then(Commands.argument("practice", IntegerArgumentType.integer(0, WeaponMasteryRank.MASTER.practice))
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(WeaponMasteryRank.values()).map(r -> "" + r.practice), b))
                                        .executes(ctx -> set(ctx.getSource(), StringArgumentType.getString(ctx, "weapon"),
                                                IntegerArgumentType.getInteger(ctx, "practice")))))));
    }

    private static Stream<WeaponClass> families() {
        return Arrays.stream(WeaponClass.values()).filter(wc -> wc.family() == wc && WeaponMasteryService.hasMastery(wc));
    }

    private static int list(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        families().forEach(wc -> src.sendSuccess(() -> line(player, wc), false));
        return 1;
    }

    private static int set(CommandSourceStack src, String weapon, int practice) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        WeaponClass wc = families().filter(f -> f.id.equals(weapon)).findFirst().orElse(null);
        if (wc == null) {
            src.sendFailure(Component.literal("Unknown weapon: " + weapon));
            return 0;
        }
        WeaponMasteryService.set(player, wc, practice);
        src.sendSuccess(() -> line(player, wc), true);
        return 1;
    }

    /** Fills the art gauge of the weapon in hand, if its wielder is a Master of it. */
    private static int fillArt(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        WeaponClass wc = com.projectzero.combat.WeaponClassRules.forPlayer(player);
        if (wc == null || WeaponMasteryService.rank(player, wc) != WeaponMasteryRank.MASTER) {
            src.sendFailure(Component.literal("Hold a weapon you are a Master of"));
            return 0;
        }
        WeaponMasteryService.feedArt(player, wc, WeaponMasteryService.ART_FULL);
        return 1;
    }

    private static Component line(ServerPlayer player, WeaponClass wc) {
        int practice = WeaponMasteryService.practice(player, wc);
        return Component.literal(WeaponMasteryService.familyName(wc) + ": " + WeaponMasteryRank.of(practice).displayName
                + " (" + practice + ")");
    }
}
