package com.projectzero.jobs.legendary;

import com.projectzero.ProjectZero;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The lasting parts of the legendary skills (DESIGN-DOCUMENT §31): the Living Saint's vow that refuses one
 * killing blow, the Heavenscorn Tyrant's blood frenzy (lifesteal, a burst round each struck enemy, a little of
 * your own health each second), and Sword Flight's per-tick upkeep ({@link SwordFlight#tick}).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LegendaryEvents {
    private LegendaryEvents() {}

    static final String VOW_KEY = "projectzero:vow_until";
    static final String FRENZY_KEY = "projectzero:frenzy_until";
    private static final String FRENZY_BURST_KEY = "projectzero:frenzy_burst_at";
    /** Part of the melee damage the frenzy heals back, and the burst's share for enemies round the target. */
    static final float FRENZY_LIFESTEAL = 0.15F;
    static final float FRENZY_BURST = 0.4F;
    static final double FRENZY_BURST_RADIUS = 3.0;

    static boolean active(Player p, String key) {
        return p.getPersistentData().getLong(key) > p.level().getGameTime();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !active(player, VOW_KEY)) return;
        event.setCanceled(true);
        player.getPersistentData().remove(VOW_KEY);
        player.setHealth(Math.max(1.0F, player.getMaxHealth() * 0.3F));
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        player.invulnerableTime = 40;
        ServerLevel level = player.serverLevel();
        SkillFx.column(level, player.position(), 5.0, 0.8, 60, SkillFx.dust(LegendarySkillBehaviors.HALLOW, 1.4F));
        SkillFx.shockwave(level, player.position().add(0, 0.1, 0), 0.5, 5.0, 8, SkillFx.dust(LegendarySkillBehaviors.HALLOW, 1.1F));
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.8, 0.5, 0.3);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9F, 1.3F);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        if (target instanceof ServerPlayer flier) SwordFlight.onHurt(flier, event.getAmount());
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player) || !active(player, FRENZY_KEY)) return;
        float dmg = event.getAmount();
        player.heal(dmg * FRENZY_LIFESTEAL);
        long now = player.level().getGameTime();
        // one burst per half second, so bursts don't set each other off
        if (player.getPersistentData().getLong(FRENZY_BURST_KEY) > now) return;
        player.getPersistentData().putLong(FRENZY_BURST_KEY, now + 10);
        ServerLevel level = player.serverLevel();
        SkillFx.shockwave(level, target.position().add(0, 0.3, 0), 0.3, FRENZY_BURST_RADIUS, 5,
                SkillFx.dust(LegendarySkillBehaviors.CRIMSON, 1.0F));
        for (LivingEntity e : LegendarySkillBehaviors.hostilesIn(player, target.position(), FRENZY_BURST_RADIUS)) {
            if (e == target) continue;
            e.hurt(level.damageSources().playerAttack(player), dmg * FRENZY_BURST);
            HitJuice.impact(player, e, LegendarySkillBehaviors.CRIMSON, HitJuice.Weight.LIGHT);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        SwordFlight.tick(player);
        if (player.tickCount % 20 != 0 || !active(player, FRENZY_KEY)) return;
        if (player.getHealth() > 2.0F) player.setHealth(player.getHealth() - 1.0F);   // the price; never kills
        player.serverLevel().sendParticles(SkillFx.dust(LegendarySkillBehaviors.CRIMSON, 1.1F),
                player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.6, 0.4, 0.02);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SwordFlight.stop(player, false);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SwordFlight.stop(player, false);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            SwordFlight.syncTo(target, viewer);
        }
    }
}
