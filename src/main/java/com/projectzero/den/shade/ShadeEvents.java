package com.projectzero.den.shade;

import com.projectzero.ProjectZero;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.mobs.elder.AncientDragonEntity;
import com.projectzero.mobs.elder.AncientDragonRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.ShadeLookPacket;
import com.projectzero.skills.SkillEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps the raised host on its Monarch's side: whom it can hurt, who can hunt it, and who is credited for its kills. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShadeEvents {
    private ShadeEvents() {}

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        Entity by = event.getSource().getEntity();
        LivingEntity hit = event.getEntity();
        if (by instanceof LivingEntity a && (Shades.is(a) || Shades.is(hit) && !(a instanceof Enemy)) && Shades.sameSide(a, hit)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity by = event.getSource().getEntity();
        if (Shades.is(by) && Shades.owner(by) != null) event.getEntity().setLastHurtByPlayer(Shades.owner(by));
        CrownPowers.onHurt(event.getEntity(), by, event.getAmount());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) return;
        Entity by = event.getSource().getEntity();
        if (dead instanceof Enemy && Shades.is(by) && Shades.owner(by) != null) ShadeService.count(Shades.owner(by), Shades.entryId(by), 1);
        if (Shades.is(dead) && !(dead instanceof DenBossEntity)) ShadeService.onFell(Shades.owner(dead), Shades.entryId(dead));
    }

    /** Raised monsters think here; the others leave their body behind just before they are gone. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob instanceof DenBossEntity || !(mob.level() instanceof ServerLevel level)) return;
        if (Shades.is(mob)) Shades.tick(mob, level);
        else if (mob.deathTime == (mob instanceof AncientDragonEntity ? AncientDragonRules.DEATH_TICKS - 3 : 17) && Shades.leavesBody(mob)) FallenBossEntity.leave(mob, level);
    }

    /** Town guards, golems and pets leave the host alone, and the host never turns on its Monarch; monsters do not care. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity to = event.getNewTarget(), who = event.getEntity();
        if (to == null) return;
        if (Shades.is(to) && Shades.sameSide(to, who) || Shades.is(who) && (Shades.is(to) || to == Shades.owner(who))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onSeen(PlayerEvent.StartTracking event) {
        ShadeLookPacket look = Shades.look(event.getTarget());
        if (look != null && event.getEntity() instanceof ServerPlayer p) ModNetwork.sendToPlayer(p, look);
    }

    /** A bond is not saved, so a raised monster that was written to disk (a crash) must not come back as a wild one. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof Mob m && m instanceof Enemy && !Shades.is(m)
                && m.getPersistentData().getLong(SkillEffects.SUMMON_EXPIRE_TAG) == Long.MAX_VALUE) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide) Shades.unseen(event.getEntity().getId());
        else if (event.getEntity().isRemoved()) Shades.forget(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) MonarchAuthority.onSeen(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !MonarchAuthority.isMonarch(p)) return;
        MonarchAuthority.onSeen(p);
        // the dragon goes with its rider's last breath of this world; they must not fall from where it was when they come back
        if (p.getVehicle() instanceof AncientDragonEntity) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 30));
        for (Mob b : ShadeService.out(p)) Shades.goBackNow(b);
    }

    /** A shade whose Monarch went to another world, or too far for it to follow, sinks away instead of standing in an unloaded place. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player.tickCount % 20 != 0 || !(event.player instanceof ServerPlayer p) || !MonarchAuthority.holds(p, MonarchAuthority.UMBRAL_MONARCH)) return;
        for (Mob b : ShadeService.out(p)) if (b.level() != p.level() || b.distanceToSqr(p) > 64 * 64) Shades.goBackNow(b);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) { ShadeService.copy(event.getOriginal(), event.getEntity()); }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        ShadeService.serverStopped();
        CrownPowers.clear();
        CrownService.clear();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) { CrownPowers.tick(event.getServer()); }

    /** Nobody dies the first time inside the Vesper Monarch's domain. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onNearDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && CrownPowers.spares(p)) event.setCanceled(true);
    }

    /** A Monarch who kills a Monarch, by hand or by shade, takes their authority (§24c). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMonarchDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead)) return;
        Entity by = event.getSource().getEntity();
        ServerPlayer killer = by instanceof ServerPlayer p ? p : by != null && Shades.is(by) ? Shades.owner(by) : null;
        if (killer != null && killer != dead) MonarchAuthority.takenByForce(killer, dead);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) { MonarchCommands.register(event.getDispatcher()); }
}
