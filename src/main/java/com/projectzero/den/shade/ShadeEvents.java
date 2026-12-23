package com.projectzero.den.shade;

import com.projectzero.ProjectZero;
import com.projectzero.den.mob.DenBossEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps the raised host on its Monarch's side: whom it can hurt, who can hunt it, and who is credited for its kills. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShadeEvents {
    private ShadeEvents() {}

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof DenBossEntity b && b.isShade() && DenBossEntity.sameSide(b, event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof DenBossEntity b && b.isShade() && b.getOwner() instanceof ServerPlayer owner) {
            event.getEntity().setLastHurtByPlayer(owner);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead instanceof Enemy && event.getSource().getEntity() instanceof DenBossEntity b && b.isShade() && b.shadeId() != null
                && b.getOwner() instanceof ServerPlayer owner) ShadeService.count(owner, b.shadeId(), 1);
    }

    /** Town guards, golems and pets leave the host alone; monsters do not. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof DenBossEntity b && b.isShade() && DenBossEntity.sameSide(b, event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) MonarchAuthority.onSeen(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !MonarchAuthority.isMonarch(p)) return;
        MonarchAuthority.onSeen(p);
        for (DenBossEntity b : ShadeService.out(p)) b.goBackNow();
    }

    /** A shade whose Monarch went to another world, or too far for it to follow, sinks away instead of standing in an unloaded place. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player.tickCount % 20 != 0 || !(event.player instanceof ServerPlayer p) || !MonarchAuthority.isMonarch(p)) return;
        for (DenBossEntity b : ShadeService.out(p)) if (b.level() != p.level() || b.distanceToSqr(p) > 64 * 64) b.goBackNow();
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) { ShadeService.copy(event.getOriginal(), event.getEntity()); }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { ShadeService.serverStopped(); }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) { MonarchCommands.register(event.getDispatcher()); }
}
