package com.projectzero.magic;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side Forge hooks for casting, wards and Mana Skin. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MagicEvents {
    private MagicEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player instanceof ServerPlayer player) {
            MagicSandbox.tick(player);
            CastService.tick(player);
            com.projectzero.magic.armor.MageArmor.tick(player);
            WardService.tick(player);
            WardService.tickManaSkin(player);
            StanceService.tick(player);
            MoteService.tick(player);
            if (player.tickCount % 100 == 0) MageProgress.tickCircle(player);
        }
    }

    /** Before parry (HIGH): i-frames and the Lattice Ward get first look at every hit. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (Ultimates.aegisAbsorb(event)) {
            event.setCanceled(true);
            return;
        }
        WardService.onLivingAttack(event);
    }

    /** First on the damage itself: only the share of the blow that broke through the ward goes on. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onWardLeak(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            event.setAmount(WardService.leaked(player, event.getSource(), event.getAmount()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.isCanceled()) {
            // Spell resistance from robes (§10h): magic damage only, capped at 40%.
            var src = event.getSource();
            boolean magic = src.is(net.minecraft.tags.DamageTypeTags.WITCH_RESISTANT_TO)
                    || src.getEntity() instanceof net.minecraft.world.entity.Mob mob && EnemyCasting.isCasting(mob);
            if (magic) {
                double resist = com.projectzero.magic.armor.MageArmor.spellResist(player);
                if (resist > 0) event.setAmount((float) (event.getAmount() * (1.0 - resist)));
            }
            CastService.onHurt(player, event.getAmount());
            ManaControl.markCombat(player);
        }
        // Curse Brand: +10% damage from the brand's caster (§6f).
        if (!event.isCanceled() && !event.getEntity().level().isClientSide()) {
            float mult = SchoolSpellsTwo.brandMult(event.getEntity(), event.getSource().getEntity());
            if (mult != 1F) event.setAmount(event.getAmount() * mult);
        }
        // Seeker Motes fire at whatever their caster hits (§6a).
        if (!event.isCanceled() && event.getSource().getEntity() instanceof ServerPlayer attacker
                && !(event.getSource().getDirectEntity() instanceof SpellProjectileEntity bolt && bolt.kind() == SpellProjectileEntity.KIND_MOTE)) {
            MoteService.onOwnerHit(attacker, event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!event.isCanceled()) WardService.onLivingDamage(event);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        MagicScheduler.tick(event.getServer());
        MagicReactions.tick(event.getServer());
        SigilService.tick(event.getServer());
        for (net.minecraft.server.level.ServerLevel level : event.getServer().getAllLevels()) TerrainScars.tick(level);
        WeatherZoneService.tick(event.getServer());
        Ultimates.tickAegis(event.getServer());
        BlockBlast.tick();
        GrandSpells.tick(event.getServer());
        BladeDomain.tick(event.getServer());
        ArcanaKit.tick(event.getServer());
        ArcanaEvents.tickFrozen();
    }

    /** Ultimate scars heal at once when the server stops, so a crater never outlives the session by accident. */
    @SubscribeEvent
    public static void onServerStopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
        BlockBlast.clear();
        GrandSpells.clearAll();
        WorldbreakerSpells.clearAll();
        Singularity.clearAll();
        ArcanaKit.clearAll();
        SecretArts.clearAll();
        BladeDomain.endAll(event.getServer());
        for (net.minecraft.server.level.ServerLevel level : event.getServer().getAllLevels()) TerrainScars.restoreAll(level);
    }

    /** Ailment auras: chilled, cursed and hollow targets show what they carry (owner, 2026-12-06). */
    @SubscribeEvent
    public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        var e = event.getEntity();
        if (e.tickCount % 6 != 0 || e.level().isClientSide()) return;
        if (com.projectzero.affinity.AilmentService.hasAura(e)) com.projectzero.affinity.AilmentService.aura(e);
        if (MagicReactions.isHollow(e) && e.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, e.getX(), e.getY(0.8), e.getZ(), 1,
                    e.getBbWidth() * 0.4, 0.3, e.getBbWidth() * 0.4, 0.02);
        }
    }

    /** Hollow (Curse then Soul): the target cannot heal (§7). */
    @SubscribeEvent
    public static void onHeal(net.minecraftforge.event.entity.living.LivingHealEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (MagicReactions.isHollow(event.getEntity()) || WeatherZoneService.stopsRecovery(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        double miasma = WeatherZoneService.healMult(event.getEntity());
        if (miasma < 1.0) event.setAmount((float) (event.getAmount() * miasma));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        // The Apprentice's First Lesson counts monsters defeated by spells (§10a0).
        if (event.getEntity() instanceof net.minecraft.world.entity.monster.Enemy
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)
                && event.getSource().getEntity() instanceof ServerPlayer caster) {
            MagicLessons.spellKill(caster);
        }
        if (event.getEntity() instanceof net.minecraft.world.entity.Mob mob && !mob.level().isClientSide()) {
            EnemyCasting.clear(mob);
            WeatherZoneService.onDeath(mob);
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            CastState s = CastService.peek(player);
            if (s != null) s.clearCast(); // no refund (§14)
            StanceService.clear(player);
            MoteService.clear(player);
            WeatherZoneService.endFor(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        int circle = event.getOriginal().getPersistentData().getInt(CircleRank.KEY);
        if (circle > 0) event.getEntity().getPersistentData().putInt(CircleRank.KEY, circle);
        if (MagicSandbox.on(event.getOriginal())) event.getEntity().getPersistentData().putBoolean(MagicSandbox.KEY, true);
        MageProgress.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BladeDomain.onLogout(player);
            WorldbreakerSpells.clear(player);
            Singularity.clear(player);
            ArcanaKit.clear(player);
            PathSpells.clear(player);
            CastService.clear(player);
            ConjuredBolts.forget(player);
            GrandSpells.clear(player);
            WardService.clear(player);
            StanceService.clear(player);
            MoteService.clear(player);
            ManaControl.clear(player);
            MageProgress.clear(player);
            SchoolSpellsTwo.clear(player);
            WeatherZoneService.endFor(player);
            com.projectzero.magic.armor.MageArmor.clear(player);
        }
    }

    /** Robe pieces change max mana: resync the mana bar. */
    @SubscribeEvent
    public static void onEquipmentChange(net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSlot().isArmor()
                && (com.projectzero.magic.armor.MageArmor.isMage(event.getFrom()) || com.projectzero.magic.armor.MageArmor.isMage(event.getTo()))) {
            com.projectzero.skills.SkillService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WeatherZoneService.sync(player);
            BladeDomain.onLogin(player);
            MagicScheduler.later(20, () -> MagicSandbox.firstJoin(player));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WorldbreakerSpells.clear(player);
            Singularity.clear(player);
            ArcanaKit.clear(player);
            PathSpells.clear(player);
            CastService.clear(player);
            ConjuredBolts.forget(player);
            GrandSpells.clear(player);
            WardService.clear(player);
            StanceService.clear(player);
            MoteService.clear(player);
            WeatherZoneService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CastState s = CastService.peek(player);
            if (s != null) s.clearCast();
            WardService.clear(player);
            StanceService.clear(player);
            MoteService.clear(player);
            WeatherZoneService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CastService.clearAll();
        WardService.clearAll();
        MagicScheduler.clear();
        MagicReactions.clear();
        SigilService.clearAll();
        StanceService.clearAll();
        MoteService.clearAll();
        EnemyCasting.clearAll();
        WardingSpells.clearAll();
        ManaControl.clearAll();
        MageProgress.clearAll();
        SchoolSpellsTwo.clearAll();
        WeatherZoneService.clearAll();
        Ultimates.clearAll();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        MagicCommands.register(event.getDispatcher());
    }
}
