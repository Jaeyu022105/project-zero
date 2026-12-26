package com.projectzero.combat.sound;

import com.projectzero.ProjectZero;
import com.projectzero.combat.MeleeDamage;
import com.projectzero.combat.ParryService;
import com.projectzero.skills.HitJuice.Weight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * Hit sounds for blows that don't come through {@code HitJuice}: monsters (vanilla ones too), arrows, raised shields.
 * And the net under everything else: a sound that repeats itself exactly gets a nudge in pitch and volume.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HitSoundEvents {
    private HitSoundEvents() {}

    private static boolean isArrow(DamageSource source) {
        return source.getDirectEntity() instanceof AbstractArrow;
    }

    private static boolean isMonsterBlow(DamageSource source) {
        return source.getDirectEntity() instanceof LivingEntity e && !(e instanceof Player)
                && (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || source.is(DamageTypes.STING));
    }

    /** A raised shield that catches a blow. Player blows with a weapon sound from HitJuice, which knows the weapon. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onShieldBlock(ShieldBlockEvent event) {
        LivingEntity guard = event.getEntity();
        if (guard.level().isClientSide() || event.getBlockedDamage() <= 0.0F || MeleeDamage.isCustomMeleeHitThisTick(guard)) return;
        DamageSource source = event.getDamageSource();
        if (isArrow(source) || isMonsterBlow(source) || source.getDirectEntity() instanceof Player) {
            HitSounds.guard(guard, source, Surface.ofGuard(guard));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (!(target.level() instanceof ServerLevel level) || event.getAmount() <= 0.0F) return;
        boolean arrow = isArrow(source);
        if (!arrow && !isMonsterBlow(source)) return;
        if (ParryService.wasBlockedThisTick(target) || HitSounds.guardedThisTick(target)) return;   // already heard on the guard
        if (!arrow && HitSounds.attackHasOwnImpact()) return;
        Entity direct = source.getDirectEntity();
        Weight weight = arrow || event.getAmount() < target.getMaxHealth() * 0.25F ? Weight.LIGHT
                : event.getAmount() < target.getMaxHealth() * 0.5F ? Weight.HEAVY : Weight.FINISHER;
        HitSounds.body(level, direct, target, HitSounds.strikeOf(source), weight, SoundSource.HOSTILE, arrow ? 0.75F : 0.9F);
    }

    /** Arrows knock on wood, ping off stone and iron, thud into earth. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onArrowLands(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow) || !(arrow.level() instanceof ServerLevel level)
                || !(event.getRayTraceResult() instanceof BlockHitResult hit)) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        HitSounds.hit(level, null, hit.getLocation(), Strike.PIERCE, Surface.ofBlock(state, state.getSoundType(level, pos, arrow)),
                Weight.LIGHT, arrow.getSoundSource(), 0.55F, 1.0F);
    }

    // ---------------------------------------------------------------- nothing repeats itself exactly

    private static final long REPEAT_TICKS = 100;
    private static final Map<ResourceLocation, float[]> LAST = new HashMap<>();
    private static final Map<ResourceLocation, Long> LAST_TICK = new HashMap<>();

    /**
     * Spells, monster attacks, rolls and the rest mostly ask for one fixed pitch. When the same sound is asked for at the
     * same pitch again within a few seconds, it plays a little higher or lower than last time. Notes and bells keep theirs.
     */
    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getSound() == null) return;
        SoundSource source = event.getSource();
        if (source != SoundSource.PLAYERS && source != SoundSource.HOSTILE && source != SoundSource.NEUTRAL) return;
        ResourceLocation id = event.getSound().value().getLocation();
        String path = id.getPath();
        if (path.contains("note_block") || path.contains("bell") || path.contains("music") || path.contains("horn")
                || path.startsWith("combat.")) return;
        long now = level.getGameTime();
        float asked = event.getOriginalPitch();
        float[] last = LAST.get(id);
        Long then = LAST_TICK.put(id, now);
        if (last == null || last[0] != asked || then == null || now - then > REPEAT_TICKS || now < then) {
            LAST.put(id, new float[]{asked, 0.0F});
            return;
        }
        float shift = HitSounds.wander(level.random, last[1], HitSounds.PITCH_SPREAD);
        last[1] = shift;
        event.setNewPitch(Math.max(0.5F, asked * (1.0F + shift)));
        float crowd = now == then ? 0.6F : 1.0F;                 // many bodies at once must not pile up into one loud crash
        event.setNewVolume(event.getNewVolume() * crowd * (0.9F + level.random.nextFloat() * 0.15F));
        HitSounds.note(level, path, event.getNewPitch(), event.getNewVolume());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity e) HitSounds.forget(e.getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HitSounds.clearAll();
        LAST.clear();
        LAST_TICK.clear();
    }

    /** Impact sounds in the attack files that only said "something hit you". The others (glass, fire, bells) stay. */
    static boolean isPlainImpact(ResourceLocation id) {
        if (id == null) return true;
        String p = id.getPath();
        return p.startsWith("entity.player.attack") || p.equals("entity.player.hurt") || p.equals("entity.iron_golem.damage")
                || p.equals("entity.ravager.attack") || p.equals("item.trident.hit") || p.equals("block.wood.hit")
                || !BuiltInRegistries.SOUND_EVENT.containsKey(id);
    }
}
