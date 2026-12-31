package com.projectzero.skills;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
import com.projectzero.fx.Fx;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Signature active skills for all 11 advanced job forms (DESIGN-DOCUMENT.md §5).
 * Each skill changes how its job fights in boss encounters rather than giving passive numbers.
 */
public final class AdvancedSkillBehaviors {
    private AdvancedSkillBehaviors() {}

    public static void registerAll() {
        SkillBehaviors.register(ProjectZero.id("earthshatter_palm"), AdvancedSkillBehaviors::castEarthshatterPalm);
        SkillBehaviors.register(ProjectZero.id("vault_volley"), AdvancedSkillBehaviors::castVaultVolley);
        SkillBehaviors.register(ProjectZero.id("ley_convergence"), AdvancedSkillBehaviors::castLeyConvergence);
        SkillBehaviors.register(ProjectZero.id("shield_reckoning"), AdvancedSkillBehaviors::castShieldReckoning);
        SkillBehaviors.register(ProjectZero.id("flashing_feint"), AdvancedSkillBehaviors::castFlashingFeint);
        SkillBehaviors.register(ProjectZero.id("apex_rally"), AdvancedSkillBehaviors::castApexRally);
        SkillBehaviors.register(ProjectZero.id("hex_reap"), AdvancedSkillBehaviors::castHexReap);
        SkillBehaviors.register(ProjectZero.id("cyclonic_step"), AdvancedSkillBehaviors::castCyclonicStep);
        SkillBehaviors.register(ProjectZero.id("phantom_flurry"), AdvancedSkillBehaviors::castPhantomFlurry);
        SkillBehaviors.register(ProjectZero.id("ossuary_tether"), AdvancedSkillBehaviors::castOssuaryTether);
        SkillBehaviors.register(ProjectZero.id("radiant_anvil"), AdvancedSkillBehaviors::castRadiantAnvil);
        SkillBehaviors.register(ProjectZero.id("rouse"), com.projectzero.den.shade.ShadeService::castRouse);
        SkillBehaviors.register(ProjectZero.id("muster"), com.projectzero.den.shade.ShadeService::castMuster);
        SkillBehaviors.register(ProjectZero.id("wings_of_the_fallen"), com.projectzero.den.shade.ShadeService::castWings);
    }

    private static float scaledAttack(ServerPlayer player, double mult, Stat scaleStat, double statRatio) {
        double base = Math.max(4.0, player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        int statVal = LevelingService.get(player).get(scaleStat);
        return (float) (base * mult + statVal * statRatio);
    }

    private static List<LivingEntity> hostilesIn(ServerPlayer player, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isAlliedTo(player) && e instanceof Mob);
    }

    /** Ironbreaker (Brawler): shock-palm cone that breaks poise/shields and pops enemies up for a juggle. */
    private static boolean castEarthshatterPalm(ServerPlayer player, Skill skill, JsonObject params) {
        double range = GsonHelper.getAsDouble(params, "range", 6.0);
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 32.0);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.45), Stat.STRENGTH, 0.25);

        ServerLevel level = player.serverLevel();
        Vec3 look = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        Vec3 fwd = look.lengthSqr() > 1.0E-4 ? look.normalize() : Vec3.directionFromRotation(0, player.getYRot());
        Vec3 impact = player.position().add(fwd.scale(2.5));

        for (LivingEntity e : hostilesIn(player, impact, range)) {
            Vec3 to = e.position().subtract(player.position());
            if (to.lengthSqr() > 0.25 && to.normalize().dot(fwd) < 0.15) continue;
            e.hurt(level.damageSources().playerAttack(player), dmg);
            PoiseService.damagePoise(e, poise, player);
            e.setDeltaMovement(fwd.x * 0.2, 0.62, fwd.z * 0.2);
            e.hurtMarked = true;
        }
        SkillFx.shockwave(level, impact.add(0, 0.15, 0), 0.5, range, 7, SkillFx.dust(SkillFx.EMBER, 1.1F));
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.1F, 0.65F);
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    /** Windreaver (Slinger): backflip disengage with brief i-frames while firing a 3-bolt fan volley. */
    private static boolean castVaultVolley(ServerPlayer player, Skill skill, JsonObject params) {
        double backSpeed = GsonHelper.getAsDouble(params, "back_speed", 1.1);
        double arrowDmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 0.9), Stat.AGILITY, 0.2);

        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        horiz = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : Vec3.directionFromRotation(0, player.getYRot());

        player.setDeltaMovement(-horiz.x * backSpeed, 0.65, -horiz.z * backSpeed);
        player.hurtMarked = true;
        player.invulnerableTime = Math.max(player.invulnerableTime, 8);

        float[] spreads = {-0.14F, 0.0F, 0.14F};
        for (float yawOff : spreads) {
            Vec3 dir = look.yRot(yawOff);
            Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), null);
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            arrow.setBaseDamage(arrowDmg);
            arrow.shoot(dir.x, dir.y, dir.z, 2.4F, 0.6F);
            level.addFreshEntity(arrow);
        }
        level.sendParticles(Fx.streak(SkillFx.WIND, 1.2F), player.getX(), player.getY() + 0.8, player.getZ(),
                14, 0.4, 0.3, 0.4, 0.06);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.25F);
        return true;
    }

    /** Sigilweaver (Arcanist): resonant snare ring that slows foes, siphons mana per target, and bursts. */
    private static boolean castLeyConvergence(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 6.5);
        int manaPerHit = GsonHelper.getAsInt(params, "mana_per_target", 8);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.25), Stat.INTELLIGENCE, 0.35);

        ServerLevel level = player.serverLevel();
        Vec3 center = player.position().add(player.getLookAngle().scale(4.5));
        int hits = 0;
        for (LivingEntity e : hostilesIn(player, center, radius)) {
            e.hurt(level.damageSources().magic(), dmg);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            Vec3 pull = center.subtract(e.position()).scale(0.28);
            e.setDeltaMovement(pull.x, 0.15, pull.z);
            e.hurtMarked = true;
            hits++;
        }
        if (hits > 0) {
            SkillService.setMana(player, SkillService.get(player).currentMana() + hits * manaPerHit);
        }
        SkillFx.shockwave(level, center.add(0, 0.2, 0), radius, 0.5, 8, SkillFx.dust(SkillFx.STORM, 1.0F));
        level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.85F);
        return true;
    }

    /** Ironbastion (Bulwark): taunt + absorption brace + heavy poise-breaking shockwave pushback. */
    private static boolean castShieldReckoning(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 7.0);
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 38.0);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.15), Stat.VITALITY, 0.3);

        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));

        for (LivingEntity e : hostilesIn(player, player.position(), radius)) {
            if (e instanceof Mob m) m.setTarget(player);
            e.hurt(level.damageSources().playerAttack(player), dmg);
            PoiseService.damagePoise(e, poise, player);
            e.knockback(1.1, player.getX() - e.getX(), player.getZ() - e.getZ());
        }
        SkillFx.shockwave(level, player.position().add(0, 0.2, 0), 0.6, radius, 8, SkillFx.dust(SkillFx.GOLD, 1.1F));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.95F, 0.75F);
        return true;
    }

    /** Blademaster (Duelist): instant blink-flank behind nearest target with a crisp poise-breaking cross-cut. */
    private static boolean castFlashingFeint(ServerPlayer player, Skill skill, JsonObject params) {
        double range = GsonHelper.getAsDouble(params, "range", 9.0);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.5), Stat.AGILITY, 0.3);
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 24.0);

        ServerLevel level = player.serverLevel();
        LivingEntity target = hostilesIn(player, player.position(), range).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .orElse(null);
        if (target == null) return false;

        Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8));
        player.teleportTo(level, behind.x, target.getY(), behind.z,
                (float) (Math.toDegrees(Math.atan2(target.getZ() - behind.z, target.getX() - behind.x)) - 90.0), 0.0F);
        player.invulnerableTime = Math.max(player.invulnerableTime, 6);
        target.hurt(level.damageSources().playerAttack(player), dmg);
        PoiseService.damagePoise(target, poise, player);

        level.sendParticles(Fx.streak(SkillFx.WIND, 1.4F), target.getX(), target.getY() + 1.0, target.getZ(),
                18, 0.5, 0.4, 0.5, 0.08);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.35F);
        return true;
    }

    /** Packlord (Beastcaller): rallies all nearby owned companions onto your looked-at target with Speed/Strength/heal. */
    private static boolean castApexRally(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 24.0);
        int dur = GsonHelper.getAsInt(params, "duration_ticks", 160);

        ServerLevel level = player.serverLevel();
        LivingEntity focus = hostilesIn(player, player.position().add(player.getLookAngle().scale(6.0)), 14.0).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .orElse(null);

        AABB box = player.getBoundingBox().inflate(radius);
        int rallied = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box,
                m -> m.isAlive() && m instanceof OwnableEntity own && player.getUUID().equals(own.getOwnerUUID()))) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, 1));
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 1));
            mob.heal(mob.getMaxHealth() * 0.25F);
            if (focus != null) mob.setTarget(focus);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, mob.getX(), mob.getY() + 0.8, mob.getZ(), 10, 0.4, 0.4, 0.4, 0.05);
            rallied++;
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur / 2, 0));
        SkillFx.shockwave(level, player.position().add(0, 0.2, 0), 0.5, 7.0, 6, SkillFx.dust(SkillFx.GOLD, 1.0F));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.0F, 0.9F + rallied * 0.05F);
        return true;
    }

    /** Dreadedge (Hexblade): crescent hex-wave that applies Curse and detonates extra damage + heal on afflicted foes. */
    private static boolean castHexReap(ServerPlayer player, Skill skill, JsonObject params) {
        double range = GsonHelper.getAsDouble(params, "range", 8.5);
        float baseDmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.35), Stat.INTELLIGENCE, 0.3);

        ServerLevel level = player.serverLevel();
        Vec3 look = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        Vec3 fwd = look.lengthSqr() > 1.0E-4 ? look.normalize() : Vec3.directionFromRotation(0, player.getYRot());
        float totalHeal = 0.0F;

        for (LivingEntity e : hostilesIn(player, player.position().add(fwd.scale(4.0)), range * 0.65)) {
            boolean alreadyAfflicted = AilmentService.isCursed(e) || !e.getActiveEffects().isEmpty();
            float dmg = alreadyAfflicted ? baseDmg * 1.45F : baseDmg;
            if (e.hurt(level.damageSources().magic(), dmg)) {
                AilmentService.applyElementalAilment(DamageTag.HEX, e, player);
                if (alreadyAfflicted) totalHeal += 2.0F;
            }
        }
        if (totalHeal > 0.0F) player.heal(Math.min(8.0F, totalHeal));
        SkillFx.shockwave(level, player.position().add(fwd.scale(3.0)).add(0, 0.8, 0), 0.4, 5.5, 6, SkillFx.dust(SkillFx.SHADOW, 1.1F));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.85F, 1.2F);
        return true;
    }

    /** Galewarden (Stormweaver): lightning updraft launch + chaining storm strikes onto enemies below. */
    private static boolean castCyclonicStep(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 8.5);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.35), Stat.INTELLIGENCE, 0.35);

        ServerLevel level = player.serverLevel();
        Vec3 origin = player.position();
        player.setDeltaMovement(player.getDeltaMovement().x * 0.6, 1.05, player.getDeltaMovement().z * 0.6);
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0));

        for (LivingEntity e : hostilesIn(player, origin, radius)) {
            e.hurt(level.damageSources().lightningBolt(), dmg);
            AilmentService.applyElementalAilment(DamageTag.STORM, e, player);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 12, 0.4, 0.6, 0.4, 0.12);
        }
        SkillFx.shockwave(level, origin.add(0, 0.2, 0), 0.5, radius, 7, SkillFx.dust(SkillFx.STORM, 1.1F));
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 1.2F, 1.1F);
        return true;
    }

    /** Nightrend (Veilstalker): shadow flurry striking up to 3 nearby hostiles from behind in rapid sequence. */
    private static boolean castPhantomFlurry(ServerPlayer player, Skill skill, JsonObject params) {
        double range = GsonHelper.getAsDouble(params, "range", 12.0);
        int maxTargets = GsonHelper.getAsInt(params, "max_targets", 3);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.25), Stat.AGILITY, 0.3);

        ServerLevel level = player.serverLevel();
        List<LivingEntity> targets = hostilesIn(player, player.position(), range).stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .limit(maxTargets)
                .toList();
        if (targets.isEmpty()) return false;

        LivingEntity last = null;
        for (LivingEntity t : targets) {
            t.hurt(level.damageSources().playerAttack(player), dmg);
            PoiseService.damagePoise(t, 12.0, player);
            level.sendParticles(Fx.streak(SkillFx.SHADOW, 1.4F), t.getX(), t.getY() + 1.0, t.getZ(), 14, 0.5, 0.5, 0.5, 0.06);
            last = t;
        }
        if (last != null) {
            Vec3 behind = last.position().subtract(last.getLookAngle().multiply(1, 0, 1).normalize().scale(1.6));
            player.teleportTo(level, behind.x, last.getY(), behind.z, player.getYRot(), player.getXRot());
            player.invulnerableTime = Math.max(player.invulnerableTime, 8);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.35F);
        return true;
    }

    /** Ashsovereign (Gravewarden): drags nearby enemies into an ashen anchor, sapping Strength and restoring mana. */
    private static boolean castOssuaryTether(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 9.0);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.3), Stat.INTELLIGENCE, 0.35);

        ServerLevel level = player.serverLevel();
        Vec3 anchor = player.position().add(player.getLookAngle().scale(5.0));
        int caught = 0;
        for (LivingEntity e : hostilesIn(player, anchor, radius)) {
            Vec3 pull = anchor.subtract(e.position()).scale(0.45);
            e.setDeltaMovement(pull.x, 0.2, pull.z);
            e.hurtMarked = true;
            e.hurt(level.damageSources().magic(), dmg);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            AilmentService.applyElementalAilment(DamageTag.SOUL, e, player);
            caught++;
        }
        if (caught > 0) SkillService.setMana(player, SkillService.get(player).currentMana() + caught * 10);
        SkillFx.shockwave(level, anchor.add(0, 0.2, 0), radius, 0.6, 8, SkillFx.dust(SkillFx.SHADOW, 1.2F));
        level.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.4F, 0.8F);
        return true;
    }

    /** Dawnforged (Sunbreaker): blazing leap slam that shatters poise, ignites foes, and cleanses debuffs. */
    private static boolean castRadiantAnvil(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 7.5);
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 42.0);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.65), Stat.STRENGTH, 0.35);

        ServerLevel level = player.serverLevel();
        // Cleanse harmful effects on cast
        List<MobEffectInstance> harmful = player.getActiveEffects().stream()
                .filter(inst -> inst.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .toList();
        for (MobEffectInstance inst : harmful) {
            player.removeEffect(inst.getEffect());
        }

        Vec3 look = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        Vec3 fwd = look.lengthSqr() > 1.0E-4 ? look.normalize() : Vec3.directionFromRotation(0, player.getYRot());
        Vec3 impact = player.position().add(fwd.scale(4.0));
        player.setDeltaMovement(fwd.x * 0.9, 0.45, fwd.z * 0.9);
        player.hurtMarked = true;

        for (LivingEntity e : hostilesIn(player, impact, radius)) {
            e.hurt(level.damageSources().playerAttack(player), dmg);
            PoiseService.damagePoise(e, poise, player);
            AilmentService.applyElementalAilment(DamageTag.SUN, e, player);
            e.igniteForSeconds(4);
        }
        SkillFx.shockwave(level, impact.add(0, 0.2, 0), 0.5, radius, 9, SkillFx.dust(SkillFx.SUN, 1.25F));
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.2F, 0.9F);
        return true;
    }
}
