package com.projectzero.affinity;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Forge event hooks for Affinity 2.0: reload listener, melee+skill damage scaling, Curse heal
 * reduction, Hunter's Notes kill tracking, weapon oil tooltips, and {@code /pz notes}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AffinityEvents {
    private AffinityEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(AffinityRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        AffinityService.handleLivingHurt(event);
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide() && AilmentService.isCursed(entity)) {
            event.setAmount(event.getAmount() * AffinityRules.CURSE_HEAL_MULT);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        AilmentService.clearEntity(event.getEntity().getUUID());
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            HuntersNotes.recordKill(player, event.getEntity().getType());
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        HuntersNotes.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HuntersNotes.sync(player, false);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        AilmentService.clearAll();
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || event.getEntity() == null) return;
        String raw = stack.get(ModDataComponents.WEAPON_OIL_ELEMENT.get());
        Long until = stack.get(ModDataComponents.WEAPON_OIL_UNTIL.get());
        if (raw == null || until == null) return;
        long rem = until - event.getEntity().level().getGameTime();
        if (rem <= 0L) return;
        long sec = rem / 20L;
        long mins = sec / 60L;
        long secs = sec % 60L;
        String timeStr = mins > 0 ? (mins + "m " + secs + "s") : (secs + "s");
        event.getToolTip().add(Component.translatable("tooltip.projectzero.weapon_oil_active",
                Component.translatable("affinity.projectzero.tag." + raw), timeStr).withStyle(ChatFormatting.AQUA));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz")
                .then(Commands.literal("notes")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            HuntersNotes.sync(player, true);
                            return 1;
                        })
                        .then(Commands.literal("unlock")
                                .requires(s -> s.hasPermission(2))
                                .then(Commands.argument("entity", ResourceLocationArgument.id())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                                ForgeRegistries.ENTITY_TYPES.getKeys(), b))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ResourceLocation id = ResourceLocationArgument.getId(ctx, "entity");
                                            HuntersNotes.unlockDirect(player, id);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Unlocked Hunter's Notes entry: " + id), false);
                                            return 1;
                                        })))));
    }
}
