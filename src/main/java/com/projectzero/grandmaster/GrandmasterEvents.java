package com.projectzero.grandmaster;

import com.projectzero.ProjectZero;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge event hooks for Grandmaster Paths, Step 4 Sect Master duel restrictions (no consumables,
 * no mounts, no summons), and Martial Sum 6th-stat combat growth & bonuses (DESIGN-DOCUMENT.md §22i).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GrandmasterEvents {
    private GrandmasterEvents() {}

    private static boolean poiseHooked = false;

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!poiseHooked) {
            poiseHooked = true;
            PoiseService.registerOnStagger((mob, breaker) -> {
                if (breaker != null) {
                    GrandmasterService.awardMartialPractice(breaker, GrandmasterRules.XP_POISE_BREAK);
                }
            });
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        GrandmasterService.clearServerCaches();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player instanceof ServerPlayer sp) {
            GrandmasterService.tickPlayer(sp);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        // 1. Apply Martial Sum unarmed & staff damage bonus and slow practice XP on hit.
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            WeaponClass wc = WeaponClassRules.classify(attacker.getMainHandItem(), WeaponFeelRules.attackSpeed(attacker));
            if (wc == WeaponClass.FIST || wc == WeaponClass.GAUNTLET || wc == WeaponClass.STAFF || wc == WeaponClass.SPEAR) {
                double mult = GrandmasterService.unarmedStaffDamageMultiplier(attacker);
                if (mult > 1.0001) {
                    event.setAmount((float) (event.getAmount() * mult));
                }
                if (event.getEntity() instanceof LivingEntity && event.getEntity() != attacker) {
                    GrandmasterService.awardMartialPractice(attacker, GrandmasterRules.XP_UNARMED_OR_STAFF_HIT);
                }
            }
            if (GrandmasterService.handleDuelDamage(attacker, event.getEntity(), event.getAmount())) {
                event.setCanceled(true);
                return;
            }
        }

        // 2. Player taking damage during Step 4 Sect Master duel (non-lethal 15% yield).
        if (event.getEntity() instanceof ServerPlayer victim && GrandmasterService.isInMasterDuel(victim)) {
            if (GrandmasterService.handleDuelDamage(victim, victim, event.getAmount())) {
                event.setCanceled(true);
            }
        }
    }

    /** Blocks food, potions, and drinks during Step 4 Sect Master duel (no consumables). */
    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!GrandmasterService.isInMasterDuel(sp)) return;
        ItemStack stack = event.getItem();
        UseAnim anim = stack.getUseAnimation();
        if (anim == UseAnim.EAT || anim == UseAnim.DRINK
                || stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
            event.setCanceled(true);
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("NO CONSUMABLES"),
                    Component.translatable("message.projectzero.grandmaster.duel_no_consumables")
                            .withStyle(ChatFormatting.YELLOW), null);
        }
    }

    /** Blocks mounting during Step 4 Sect Master duel or Step 2 Unfallen Step. */
    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (!event.isMounting()) return;
        if (!(event.getEntityMounting() instanceof ServerPlayer sp)) return;
        if (GrandmasterService.isInMasterDuel(sp)) {
            event.setCanceled(true);
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("NO MOUNTS"),
                    Component.translatable("message.projectzero.grandmaster.duel_no_mounts")
                            .withStyle(ChatFormatting.YELLOW), null);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && event.getDistance() > 3.0F) {
            GrandmasterService.onPlayerFallDamage(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GrandmasterService.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GrandmasterService.onPlayerDisconnect(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        GrandmasterService.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GrandmasterService.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        GrandmasterCommands.register(event.getDispatcher());
    }
}
