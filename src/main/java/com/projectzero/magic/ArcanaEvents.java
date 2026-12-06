package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Damage hooks of the batch 3 spells: Evasive Blink and Foresight dodge, Reversal turns harm into
 * healing, Fate Bender cheats one death, Adaptive Ward learns damage types, Pain Link shares wounds,
 * Binding Pact turns a bound foe's blows back on it, Soul Ledger marks a foe for a heavy hit. Also the
 * registry of mobs frozen by Transmute and Polygon Seal, so their AI always comes back.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArcanaEvents {
    private ArcanaEvents() {}

    static final Map<UUID, Long> EVASIVE = new HashMap<>();
    static final Map<UUID, int[]> FORESIGHT = new HashMap<>();   // {charges}
    static final Map<UUID, Long> FORESIGHT_UNTIL = new HashMap<>();
    static final Map<UUID, Long> REVERSAL = new HashMap<>();
    static final Map<UUID, Long> FATE = new HashMap<>();
    static final Map<UUID, Long> ADAPTIVE = new HashMap<>();
    static final Map<UUID, Set<String>> ADAPTED = new HashMap<>();
    /** Bound foe -> caster (Binding Pact). */
    static final Map<UUID, ServerPlayer> PACTS = new HashMap<>();
    /** Marked foe -> caster (Soul Ledger). */
    static final Map<UUID, ServerPlayer> LEDGER = new HashMap<>();
    static final List<Link> LINKS = new ArrayList<>();
    /** Mobs we turned AI off for, with the tick to turn it back on. */
    static final Map<Mob, Long> FROZEN = new HashMap<>();

    record Link(ServerPlayer caster, Set<UUID> members, long until) {}

    private static boolean sharing;

    static long now(ServerPlayer p) {
        return p.serverLevel().getGameTime();
    }

    static void freeze(Mob m, int ticks) {
        if (m.isNoAi() && !FROZEN.containsKey(m)) return; // already AI-less for some other reason
        m.setNoAi(true);
        FROZEN.put(m, m.level().getGameTime() + ticks);
    }

    static void tickFrozen() {
        if (FROZEN.isEmpty()) return;
        FROZEN.entrySet().removeIf(e -> {
            Mob m = e.getKey();
            if (!m.isAlive() || m.level().getGameTime() >= e.getValue()) {
                m.setNoAi(false);
                return true;
            }
            return false;
        });
        LINKS.removeIf(l -> !l.caster.isAlive() || l.caster.serverLevel().getGameTime() > l.until);
    }

    static void clear(ServerPlayer p) {
        UUID id = p.getUUID();
        EVASIVE.remove(id);
        FORESIGHT.remove(id);
        FORESIGHT_UNTIL.remove(id);
        REVERSAL.remove(id);
        FATE.remove(id);
        ADAPTIVE.remove(id);
        ADAPTED.remove(id);
        PACTS.values().removeIf(c -> c == p);
        LEDGER.values().removeIf(c -> c == p);
        LINKS.removeIf(l -> l.caster == p);
    }

    static void clearAll() {
        FROZEN.keySet().forEach(m -> m.setNoAi(false));
        FROZEN.clear();
        EVASIVE.clear();
        FORESIGHT.clear();
        FORESIGHT_UNTIL.clear();
        REVERSAL.clear();
        FATE.clear();
        ADAPTIVE.clear();
        ADAPTED.clear();
        PACTS.clear();
        LEDGER.clear();
        LINKS.clear();
    }

    private static boolean live(Map<UUID, Long> map, ServerPlayer p) {
        Long until = map.get(p.getUUID());
        if (until == null) return false;
        if (now(p) > until) {
            map.remove(p.getUUID());
            return false;
        }
        return true;
    }

    /** Dodges: Evasive Blink (one hit, any kind) and Foresight (melee, a few charges). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        DamageSource src = event.getSource();
        if (live(EVASIVE, p)) {
            EVASIVE.remove(p.getUUID());
            Entity from = src.getEntity() != null ? src.getEntity() : src.getDirectEntity();
            Vec3 away = from != null ? p.position().subtract(from.position()).multiply(1, 0, 1) : p.getLookAngle().scale(-1);
            away = away.lengthSqr() < 1.0E-3 ? p.getLookAngle().scale(-1).multiply(1, 0, 1) : away.normalize();
            blinkTo(p, p.position().add(away.scale(MagicRules.EVASIVE_DISTANCE)));
            event.setCanceled(true);
            return;
        }
        if (src.getDirectEntity() instanceof LivingEntity attacker && live(FORESIGHT_UNTIL, p)) {
            int[] charges = FORESIGHT.get(p.getUUID());
            if (charges != null && charges[0] > 0) {
                charges[0]--;
                Vec3 to = attacker.position().subtract(p.position()).multiply(1, 0, 1);
                to = to.lengthSqr() < 1.0E-3 ? p.getLookAngle() : to.normalize();
                Vec3 side = new Vec3(-to.z, 0, to.x).scale(p.getRandom().nextBoolean() ? 2.2 : -2.2);
                blinkTo(p, p.position().add(side));
                ServerLevel level = p.serverLevel();
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY(1.0), p.getZ(), 14, 0.3, 0.5, 0.3, 0.05);
                event.setCanceled(true);
                if (charges[0] <= 0) {
                    FORESIGHT.remove(p.getUUID());
                    FORESIGHT_UNTIL.remove(p.getUUID());
                }
            }
        }
    }

    static void blinkTo(ServerPlayer p, Vec3 want) {
        Vec3 spot = ArcanaKit.standable(p.serverLevel(), want);
        if (spot == null) spot = p.position();
        Vec3 from = p.position().add(0, 1, 0);
        ArcanaKit.teleport(p, spot);
        ArcanaKit.fx(p, SpellFxPacket.KIND_BLINK, from, spot.add(0, 1, 0), 0.5, MagicElement.ARCANE.edge, 8, 0);
        ArcanaKit.sound(p.serverLevel(), spot, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.6F);
    }

    /** Reversal, Adaptive Ward, Soul Ledger and Pain Link. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        if (victim instanceof ServerPlayer p) {
            if (live(REVERSAL, p) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                p.heal(event.getAmount() * MagicRules.REVERSAL_HEAL);
                p.serverLevel().sendParticles(ParticleTypes.HEART, p.getX(), p.getY(1.1), p.getZ(), 3, 0.4, 0.3, 0.4, 0);
                event.setCanceled(true);
                return;
            }
            if (live(ADAPTIVE, p)) {
                String type = event.getSource().getMsgId();
                Set<String> known = ADAPTED.computeIfAbsent(p.getUUID(), k -> new HashSet<>());
                if (known.contains(type)) {
                    event.setAmount(event.getAmount() * (1.0F - MagicRules.ADAPTIVE_RESIST));
                    p.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, p.getX(), p.getY(0.6), p.getZ(), 8, 0.3, 0.4, 0.3, 0.1);
                } else {
                    known.add(type);
                }
            }
        }
        Entity attacker = event.getSource().getEntity();
        ServerPlayer marker = LEDGER.get(victim.getUUID());
        if (marker != null && attacker == marker) {
            LEDGER.remove(victim.getUUID());
            event.setAmount(event.getAmount() * MagicRules.LEDGER_MULT);
            ImpactFrames.onHit(marker, victim, true);
        }
        ServerPlayer bound = PACTS.get(attacker == null ? null : attacker.getUUID());
        if (bound != null && victim == bound && attacker instanceof LivingEntity foe && !sharing) {
            sharing = true;
            try {
                MagicDamage.hit(bound, foe, event.getAmount(), 0, MagicElement.HEX, null, HitJuice.Weight.LIGHT);
            } finally {
                sharing = false;
            }
        }
    }

    /** Pain Link: what lands on one linked foe lands, halved, on the others. Fate Bender: one death cheated. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        if (victim instanceof ServerPlayer p && event.getAmount() >= p.getHealth() && live(FATE, p)) {
            FATE.remove(p.getUUID());
            event.setAmount(0);
            p.setHealth(Math.max(p.getHealth(), MagicRules.FATE_HEALTH));
            p.removeAllEffects();
            ArcanaKit.fx(p, SpellFxPacket.KIND_FLASH, p.position(), Vec3.ZERO, 0.6, MagicElement.HEX.edge, 8, 0);
            ArcanaKit.ring(p, p.position(), 0.5, 6, MagicElement.HEX, 16);
            ArcanaKit.sound(p.serverLevel(), p.position(), SoundEvents.TOTEM_USE, 0.8F, 0.6F);
            Vec3 back = p.getLookAngle().multiply(-1, 0, -1);
            blinkTo(p, p.position().add(back.normalize().scale(6)));
            return;
        }
        if (sharing || LINKS.isEmpty()) return;
        for (Link l : new ArrayList<>(LINKS)) {
            if (!l.members.contains(victim.getUUID())) continue;
            ServerLevel level = (ServerLevel) victim.level();
            float share = event.getAmount() * MagicRules.PAIN_LINK_SHARE;
            sharing = true;
            try {
                for (UUID id : l.members) {
                    if (id.equals(victim.getUUID())) continue;
                    if (level.getEntity(id) instanceof LivingEntity other && other.isAlive()) {
                        MagicDamage.hit(l.caster, other, share, 0, MagicElement.HEX, null, HitJuice.Weight.LIGHT);
                        ArcanaKit.fx(l.caster, SpellFxPacket.KIND_ARC, victim.position().add(0, victim.getBbHeight() * 0.6, 0),
                                other.position().add(0, other.getBbHeight() * 0.6, 0), 0.08, MagicElement.HEX.edge, 6, 0);
                    }
                }
            } finally {
                sharing = false;
            }
        }
    }
}
