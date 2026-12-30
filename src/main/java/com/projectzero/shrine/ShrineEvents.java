package com.projectzero.shrine;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.den.shade.Shades;
import com.projectzero.shrine.guardian.GuardianHooks;
import com.projectzero.shrine.item.GravebornEdgeItem;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What the shrines listen for: beasts dying, blows struck during a guardian's test, the swords' own powers. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShrineEvents {
    private ShrineEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ShrineMarks.lookBack(p);
        GuardianHooks.seen(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { GuardianHooks.gone(e.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) ShrineMarks.sync(p); }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        GuardianHooks.clear();
        MoonGate.clear();
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) { if (e.getEntity() instanceof ServerPlayer p) GuardianHooks.struck(p); }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewTarget() instanceof ServerPlayer p && GuardianHooks.leftInPeace(p)) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        var source = e.getSource();
        if (source.getEntity() instanceof ServerPlayer p) {
            if (e.getEntity() != p) GuardianHooks.struck(p);
            if (source.getDirectEntity() != p) return;
            ItemStack held = p.getMainHandItem();
            float mult = 1;
            if (held.getItem() instanceof GravebornEdgeItem) mult += GravebornEdgeItem.steps(held) * ShrineRules.GRAVEBORN_STEP;
            if (p.hasEffect(ShrineContent.SUN_BLESSING.getHolder().orElseThrow())) mult *= ShrineRules.SUN_BLESSING_MULT;
            if (mult != 1) e.setAmount(e.getAmount() * mult);
        } else if (source.getEntity() instanceof LivingEntity by && Shades.is(by) && by.level() instanceof ServerLevel level) {
            // The host strikes harder beside a Monarch who carries the Graveborn Edge.
            var id = by instanceof OwnableEntity o ? o.getOwnerUUID() : Shades.ownerId(by);
            if (id != null && level.getPlayerByUUID(id) instanceof ServerPlayer owner && owner.getMainHandItem().getItem() instanceof GravebornEdgeItem
                    && owner.distanceToSqr(by) < ShrineRules.GRAVEBORN_HOST_RANGE * ShrineRules.GRAVEBORN_HOST_RANGE) e.setAmount(e.getAmount() * ShrineRules.GRAVEBORN_HOST_MULT);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || dead instanceof ServerPlayer) return;
        ServerPlayer killer = e.getSource().getEntity() instanceof ServerPlayer p ? p : null;
        if (killer != null && dead instanceof Enemy && killer.getMainHandItem().getItem() instanceof GravebornEdgeItem) GravebornEdgeItem.addKill(killer.getMainHandItem());
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        int beast = id.getNamespace().equals(ProjectZero.MOD_ID) ? ShrineMarks.BEASTS.indexOf(id.getPath()) : -1;
        if (beast < 0 || Shades.is(dead)) return;
        for (ServerPlayer p : level.players()) {
            if (p == killer || p.isAlive() && !p.isSpectator() && p.distanceToSqr(dead) < ShrineRules.CHAIN_CREDIT_RANGE * ShrineRules.CHAIN_CREDIT_RANGE) ShrineMarks.beast(p, beast);
        }
    }

    /** {@code /pz shrine …}: for tests. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(Commands.literal("shrine")
                .then(Commands.literal("chains").then(Commands.argument("what", StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.List.of("free", "forget"), b)).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            if (StringArgumentType.getString(c, "what").equals("free")) ShrineMarks.freeAll(p);
                            else ShrineMarks.forget(p);
                            c.getSource().sendSuccess(() -> Component.literal("Chains fallen: " + Integer.bitCount(ShrineMarks.fallen(p)) + " of 5"), false);
                            return 1;
                        })))
                .then(Commands.literal("guardian").then(Commands.argument("what", StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.List.of("moss_shell_sleeper", "lanternwhale", "hoarfang", "release", "ready"), b)).executes(c -> {
                            String out = GuardianHooks.command(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "what"));
                            c.getSource().sendSuccess(() -> Component.literal(out), false);
                            return 1;
                        })))));
    }
}
