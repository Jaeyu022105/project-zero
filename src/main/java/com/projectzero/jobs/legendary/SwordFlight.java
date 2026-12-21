package com.projectzero.jobs.legendary;

import com.google.gson.JsonObject;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.leveling.Stat;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import com.projectzero.combat.PoiseService;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillFx;
import com.projectzero.skills.SkillService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Sword Cultivator line (DESIGN-DOCUMENT §31): ride a flying sword, and the Sword Ascendant's orbiting sword
 * array. Flight is vanilla ability flight the server turns on and off; all state sits in the player's
 * persistent data, so a crash mid-flight resumes cleanly on login instead of leaving free flight behind.
 * The sword under the feet and the array are {@link ClientSkillVisuals.Kind#SWORD_RIDE} /
 * {@link ClientSkillVisuals.Kind#SWORD_ARRAY} visuals, refreshed while they last.
 */
public final class SwordFlight {
    private SwordFlight() {}

    private static final String KEY = "projectzero:sword_flight";
    /** Damage in one hit that knocks you off the sword. */
    public static final float KNOCK_OFF_DAMAGE = 6.0F;
    private static final float VANILLA_FLY_SPEED = 0.05F;
    private static final int RIDE_VISUAL_TICKS = 60;

    public static boolean riding(ServerPlayer player) {
        return player.getPersistentData().contains(KEY);
    }

    /** The skill: take off on the sword, or (when riding) step off it. Stepping off costs nothing. */
    static boolean toggle(ServerPlayer player, Skill skill, JsonObject params) {
        if (riding(player)) {
            stop(player, true);
            return false;
        }
        if (player.isInWater() || player.isPassenger() || player.isFallFlying() || player.isSpectator()) return false;
        Abilities ab = player.getAbilities();
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("granted", !ab.mayfly);   // creative players already fly: leave their abilities alone
        tag.putFloat("drain", GsonHelper.getAsFloat(params, "mana_per_second", 3.0F));
        tag.putFloat("speed", GsonHelper.getAsFloat(params, "flying_speed", 0.08F));
        tag.putInt("age", 0);
        player.getPersistentData().put(KEY, tag);
        ab.mayfly = true;
        ab.flying = true;
        if (tag.getBoolean("granted")) ab.setFlyingSpeed(tag.getFloat("speed"));
        player.onUpdateAbilities();
        player.setDeltaMovement(player.getDeltaMovement().x, 0.55, player.getDeltaMovement().z);
        player.hurtMarked = true;
        player.fallDistance = 0F;
        ServerLevel level = player.serverLevel();
        SkillFx.shockwave(level, player.position().add(0, 0.1, 0), 0.3, 2.5, 5, SkillFx.dust(LegendarySkillBehaviors.JADE, 0.9F));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_1.value(),
                SoundSource.PLAYERS, 0.7F, 1.5F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(),
                SoundSource.PLAYERS, 0.8F, 1.4F);
        sendRide(player, RIDE_VISUAL_TICKS);
        return true;
    }

    static void tick(ServerPlayer player) {
        if (!riding(player)) return;
        CompoundTag tag = player.getPersistentData().getCompound(KEY);
        int age = tag.getInt("age") + 1;
        tag.putInt("age", age);
        Abilities ab = player.getAbilities();
        if (player.isSpectator() || player.isInWater() || player.isPassenger() || player.isFallFlying()) {
            stop(player, true);
            return;
        }
        // Landed, or double-tapped jump to stop flying: step off.
        if ((age > 10 && player.onGround()) || (age > 2 && !ab.flying)) {
            stop(player, false);
            return;
        }
        if (age == 1 && !ab.mayfly) {   // resumed after a crash or restart: turn flight back on
            ab.mayfly = true;
            ab.flying = true;
            ab.setFlyingSpeed(tag.getFloat("speed"));
            player.onUpdateAbilities();
        }
        player.fallDistance = 0F;
        if (age % 20 == 0 && !player.isCreative()) {
            double mana = SkillService.get(player).rawMana();
            double drain = tag.getFloat("drain");
            if (mana < drain) {
                SkillService.setMana(player, 0);
                stop(player, true);
                return;
            }
            SkillService.setMana(player, mana - drain);
        }
        if (age % 40 == 0) sendRide(player, RIDE_VISUAL_TICKS);
        if (age % 3 == 0) {
            Vec3 back = Vec3.directionFromRotation(0, player.getYRot()).scale(-0.9);
            player.serverLevel().sendParticles(SkillFx.dust(LegendarySkillBehaviors.JADE, 0.7F),
                    player.getX() + back.x, player.getY() - 0.05, player.getZ() + back.z, 2, 0.12, 0.02, 0.12, 0.0);
        }
    }

    /** Ends the ride. {@code soft}: you were thrown or ran dry in the air, so you drift down slowly. */
    public static void stop(ServerPlayer player, boolean soft) {
        if (!riding(player)) return;
        CompoundTag tag = player.getPersistentData().getCompound(KEY);
        player.getPersistentData().remove(KEY);
        Abilities ab = player.getAbilities();
        if (tag.getBoolean("granted") && !player.isCreative() && !player.isSpectator()) {
            ab.mayfly = false;
            ab.flying = false;
            ab.setFlyingSpeed(VANILLA_FLY_SPEED);
            player.onUpdateAbilities();
        }
        player.fallDistance = 0F;
        if (!player.onGround() && (soft || player.getDeltaMovement().y < 0)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, true));
        }
        sendRide(player, 0);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(),
                SoundSource.PLAYERS, 0.6F, 0.9F);
    }

    /** A heavy hit throws you off the sword. */
    static void onHurt(ServerPlayer player, float amount) {
        if (riding(player) && amount >= KNOCK_OFF_DAMAGE) stop(player, true);
    }

    static void syncTo(ServerPlayer target, ServerPlayer viewer) {
        if (riding(target)) ModNetwork.sendToPlayer(viewer, visual(target, ClientSkillVisuals.Kind.SWORD_RIDE, RIDE_VISUAL_TICKS));
    }

    private static void sendRide(ServerPlayer player, int ticks) {
        ModNetwork.sendToTrackingAndSelf(player, visual(player, ClientSkillVisuals.Kind.SWORD_RIDE, ticks));
    }

    private static SkillVisualPacket visual(ServerPlayer player, ClientSkillVisuals.Kind kind, int ticks) {
        return new SkillVisualPacket(player.getId(), kind.ordinal(), LegendarySkillBehaviors.JADE, ticks);
    }

    // ---- Sword Ascendant: Myriad Sword Array ----

    /** Swords circle you for {@code duration_ticks}; every {@code fire_every_ticks} one flies at the nearest enemy
     *  in range and returns to the ring. */
    static boolean castArray(ServerPlayer player, Skill skill, JsonObject params) {
        int duration = GsonHelper.getAsInt(params, "duration_ticks", 200);
        int swords = GsonHelper.getAsInt(params, "swords", 6);
        double range = GsonHelper.getAsDouble(params, "range", 16.0);
        int every = Math.max(4, GsonHelper.getAsInt(params, "fire_every_ticks", 12));
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 8.0);
        float dmg = LegendarySkillBehaviors.scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 0.7), Stat.AGILITY, 0.2);
        ServerLevel level = player.serverLevel();
        // rgb carries the sword count for the client ring
        ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.SWORD_ARRAY.ordinal(), Mth.clamp(swords, 1, 12), duration));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.2F, 0.7F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(),
                SoundSource.PLAYERS, 1.0F, 1.2F);
        SkillFx.spiral(level, player.position(), 2.2, 1.4, 2, 20, SkillFx.dust(LegendarySkillBehaviors.JADE, 0.9F));
        for (int t = every; t <= duration; t += every) {
            final int shot = t / every;
            SkillFx.later(t, () -> {
                if (!player.isAlive() || player.serverLevel() != level) return;
                LivingEntity target = LegendarySkillBehaviors.hostilesIn(player, player.position(), range).stream()
                        .filter(player::hasLineOfSight)
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
                if (target == null) return;
                double a = shot * Mth.TWO_PI / Mth.clamp(swords, 1, 12) + level.getGameTime() * 0.15;
                Vec3 from = player.position().add(Math.cos(a) * 1.4, 1.7, Math.sin(a) * 1.4);
                Vec3 to = target.getBoundingBox().getCenter();
                SkillFx.line(level, from, to, 0.35, SkillFx.dust(LegendarySkillBehaviors.JADE, 0.8F));
                target.hurt(level.damageSources().playerAttack(player), dmg);
                PoiseService.damagePoise(target, poise, player);
                HitJuice.impact(player, target, LegendarySkillBehaviors.JADE, HitJuice.Weight.LIGHT);
                level.playSound(null, to.x, to.y, to.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.7F, 1.4F);
            });
        }
        return true;
    }
}
