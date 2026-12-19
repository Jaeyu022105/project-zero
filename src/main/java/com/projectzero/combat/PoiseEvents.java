package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side Forge event hooks for mob poise damage, stagger attack block, regen, cleanup, and /pz poise. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PoiseEvents {
    private PoiseEvents() {}

    /** Staggered mobs cannot land attacks while staggered (runs before ParryEvents). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && PoiseService.isStaggered(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;

        // Staggered targets (mobs and PvP players) take bonus damage (1.25x), unless this hit is already a riposte finisher.
        if (PoiseService.isStaggered(target) && !ParryService.isRiposteStrikeThisTick(target)) {
            event.setAmount(event.getAmount() * PoiseRules.STAGGERED_DAMAGE_MULT);
        }

        // Direct player melee hits that bypass MeleeDamage (fallback) deal WeaponClass poise damage;
        // custom Souls melee hits apply exact move poise inside MeleeDamage.
        if (!MeleeDamage.isCustomMeleeHitThisTick(target)
                && !ParryService.isRiposteStrikeThisTick(target)
                && !ShieldRules.isBashHitThisTick(target)
                && event.getSource().getDirectEntity() instanceof ServerPlayer attacker
                && event.getSource().getEntity() == attacker) {
            double atkSpeed = WeaponFeelRules.attackSpeed(attacker);
            WeaponClass wc = WeaponClassRules.classify(attacker.getMainHandItem(), atkSpeed);
            double poiseDmg = PoiseRules.meleePoiseDamage(attacker.getMainHandItem(), atkSpeed);
            // Hammers and maces deal triple poise damage against shield-blocking targets (§12b).
            if (wc != null && WeaponClassRules.breaksGuards(wc) && target.isBlocking()) {
                poiseDmg *= 3.0;
            }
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
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        Entity.RemovalReason reason = entity.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) {
            PoiseService.remove(entity);
            ParryableAttack.clear(entity);
            ParryService.clearTarget(entity);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel level) {
            PoiseService.tickServerLevel(level);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        PoiseService.clearAll();
        ParryableAttack.clearAll();
        ParryService.clearAll();
        com.projectzero.combat.hit.HitFeelLayers.clearAll();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        PoiseCommands.register(event.getDispatcher());
        com.projectzero.combat.hit.HitFeelLayers.register(event.getDispatcher());
    }
}
