package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side Forge event hooks for mob poise damage, stagger bonus damage, regen, and /pz poise. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PoiseEvents {
    private PoiseEvents() {}

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || target instanceof Player) return;

        // Staggered mobs take bonus damage (1.25x), unless this hit is already a riposte finisher.
        if (PoiseService.isStaggered(target) && !ParryService.isRiposteStrikeThisTick(target)) {
            event.setAmount(event.getAmount() * PoiseRules.STAGGERED_DAMAGE_MULT);
        }

        // Direct player melee hits deal poise damage scaled by WeaponFeelRules.strikeTicks (skip on riposte finisher).
        if (!ParryService.isRiposteStrikeThisTick(target)
                && event.getSource().getDirectEntity() instanceof ServerPlayer attacker
                && event.getSource().getEntity() == attacker) {
            double poiseDmg = PoiseRules.meleePoiseDamage(
                    attacker.getMainHandItem(), WeaponFeelRules.attackSpeed(attacker));
            PoiseService.damagePoise(target, poiseDmg, attacker);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            PoiseService.remove(event.getEntity());
            ParryableAttack.clear(event.getEntity());
            ParryService.clearTarget(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel level) {
            PoiseService.tickServerLevel(level);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        PoiseCommands.register(event.getDispatcher());
    }
}
