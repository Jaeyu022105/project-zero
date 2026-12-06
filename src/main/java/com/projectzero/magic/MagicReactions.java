package com.projectzero.magic;

import com.projectzero.affinity.AilmentService;
import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Elemental reactions (MAGIC-COMBAT-PLAN §7): a spell hit on a target that carries another element's
 * ailment consumes it for an extra effect. Runs just before the hit lands; returns the extra damage
 * to add to it. Bosses take reactions at half strength.
 */
public final class MagicReactions {
    private MagicReactions() {}

    private record Hollow(UUID caster, long until) {}

    private static final Map<UUID, Hollow> HOLLOW = new ConcurrentHashMap<>();
    /** Guards against reactions chaining off their own splash hits. */
    private static boolean inReaction;

    /** The extra damage this hit gets from a reaction (0 if none). Side effects happen here. */
    public static double beforeHit(ServerPlayer caster, LivingEntity target, MagicElement element, double amount) {
        if (inReaction) return 0;
        ServerLevel level = caster.serverLevel();
        double k = BossAffinity.isBoss(target) ? MagicRules.BOSS_REACTION_MULT : 1.0;
        inReaction = true;
        try {
            switch (element) {
                case STORM -> {
                    double bonus = 0;
                    if (AilmentService.isChilled(target)) {
                        AilmentService.consumeChill(target);
                        bonus = amount * MagicRules.SHATTER_BONUS * k;
                        PoiseService.damagePoise(target, MagicRules.SHATTER_POISE * k, caster);
                        level.sendParticles(Fx.shard(MagicElement.FROST.edge, 1.3F), target.getX(), target.getY(0.6), target.getZ(),
                                18, 0.35, 0.4, 0.35, 0.25);
                        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GLASS_BREAK,
                                SoundSource.PLAYERS, 1.0F, 0.8F);
                        announce(caster, "shatter");
                    }
                    if (MagicRules.isWet(target)) conduct(caster, target, amount * MagicRules.CONDUCT_FRACTION * k);
                    return bonus;
                }
                case FROST -> {
                    if (target.isOnFire()) {
                        target.clearFire();
                        double r = MagicRules.STEAM_RADIUS;
                        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(r),
                                e -> MagicDamage.canHit(caster, e))) {
                            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) (MagicRules.STEAM_BLIND_TICKS * k), 0));
                            if (e instanceof Mob mob && mob.getTarget() == caster) mob.setTarget(null);
                        }
                        level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY(0.6), target.getZ(), 30, r * 0.4, 0.5, r * 0.4, 0.02);
                        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.FIRE_EXTINGUISH,
                                SoundSource.PLAYERS, 1.0F, 1.0F);
                        announce(caster, "steam");
                    }
                    return 0;
                }
                case SUN -> {
                    if (target.hasEffect(MobEffects.POISON)) {
                        target.removeEffect(MobEffects.POISON);
                        double dmg = amount * MagicRules.COMBUST_FRACTION * k;
                        double r = MagicRules.COMBUST_RADIUS;
                        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(r),
                                e -> MagicDamage.canHit(caster, e) && e != target)) {
                            MagicDamage.hit(caster, e, dmg, 4.0, MagicElement.SUN, null, com.projectzero.skills.HitJuice.Weight.LIGHT);
                        }
                        level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
                        level.sendParticles(Fx.spark(MagicElement.SUN.edge, 1.2F), target.getX(), target.getY(0.5), target.getZ(),
                                20, 0.5, 0.5, 0.5, 0.3);
                        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GENERIC_EXPLODE.value(),
                                SoundSource.PLAYERS, 0.6F, 1.5F);
                        announce(caster, "combust");
                        return dmg;
                    }
                    return 0;
                }
                case SOUL -> {
                    if (AilmentService.isCursed(target)) {
                        AilmentService.consumeCurse(target);
                        HOLLOW.put(target.getUUID(), new Hollow(caster.getUUID(),
                                level.getGameTime() + (long) (MagicRules.HOLLOW_TICKS * k)));
                        level.sendParticles(Fx.inflow(MagicElement.SOUL.edge, 1.0F), target.getX(), target.getY(0.6), target.getZ(),
                                12, 0.3, 0.4, 0.3, 0);
                        announce(caster, "hollow");
                    }
                    return 0;
                }
                default -> {
                    return 0;
                }
            }
        } finally {
            inReaction = false;
        }
    }

    /** Conduct: the hit jumps to every wet hostile near a wet target (§7). */
    private static void conduct(ServerPlayer caster, LivingEntity from, double dmg) {
        ServerLevel level = caster.serverLevel();
        double r = MagicRules.CONDUCT_RADIUS;
        boolean any = false;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(r),
                e -> e != from && MagicDamage.canHit(caster, e) && MagicRules.isWet(e))) {
            MagicDamage.hit(caster, e, dmg, 2.0, MagicElement.STORM, null, com.projectzero.skills.HitJuice.Weight.LIGHT);
            ModNetwork.sendToTrackingAndSelf(caster, new SpellFxPacket(SpellFxPacket.KIND_ARC, from.getX(), from.getY(0.6), from.getZ(),
                    e.getX(), e.getY(0.6), e.getZ(), 0.12F, MagicElement.STORM.edge, 6, 0));
            any = true;
        }
        if (any) announce(caster, "conduct");
    }

    /**
     * Rupture (Arcane Detonation, §7): deals what is left of the target's ailments at once and
     * consumes them. Returns the damage dealt (0 if it carried nothing).
     */
    public static double rupture(ServerPlayer caster, LivingEntity target, double scale) {
        double dmg = 0;
        if (target.isOnFire()) {
            dmg += target.getRemainingFireTicks() / 20.0;
            target.clearFire();
        }
        MobEffectInstance poison = target.getEffect(MobEffects.POISON);
        if (poison != null) {
            dmg += poison.getDuration() / 25.0 * (poison.getAmplifier() + 1);
            target.removeEffect(MobEffects.POISON);
        }
        int chill = AilmentService.chillStacks(target);
        if (chill > 0 || target.getTicksFrozen() > 0) {
            dmg += 2.0 * Math.max(1, chill);
            AilmentService.consumeChill(target);
        }
        if (AilmentService.isCursed(target)) {
            dmg += 4.0;
            AilmentService.consumeCurse(target);
        }
        if (dmg <= 0) return 0;
        dmg *= scale * (BossAffinity.isBoss(target) ? MagicRules.BOSS_REACTION_MULT : 1.0);
        inReaction = true;
        try {
            MagicDamage.hit(caster, target, dmg, 6.0, MagicElement.ARCANE, null, com.projectzero.skills.HitJuice.Weight.HEAVY);
        } finally {
            inReaction = false;
        }
        return dmg;
    }

    public static boolean isHollow(LivingEntity e) {
        Hollow h = HOLLOW.get(e.getUUID());
        return h != null && e.level().getGameTime() < h.until();
    }

    /** Hollow leaks the target's life force to its caster as mana, once a second. */
    public static void tick(net.minecraft.server.MinecraftServer server) {
        if (HOLLOW.isEmpty() || server.overworld().getGameTime() % 20 != 0) return;
        for (Iterator<Map.Entry<UUID, Hollow>> it = HOLLOW.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Hollow> e = it.next();
            ServerPlayer caster = server.getPlayerList().getPlayer(e.getValue().caster());
            if (caster == null || caster.serverLevel().getGameTime() >= e.getValue().until()) {
                it.remove();
                continue;
            }
            PlayerSkills data = SkillService.get(caster);
            data.setMana(data.rawMana() + MagicRules.HOLLOW_MANA_PER_SECOND, SkillService.maxMana(caster));
            SkillService.set(caster, data);
        }
    }

    public static void clear() {
        HOLLOW.clear();
    }

    private static void announce(ServerPlayer caster, String key) {
        caster.displayClientMessage(Component.translatable("magic.projectzero.reaction." + key)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
    }
}
