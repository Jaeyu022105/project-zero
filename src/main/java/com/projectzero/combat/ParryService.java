package com.projectzero.combat;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.ParryFeedbackPacket;
import com.projectzero.network.SkillVisualPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative guard, parry window, plain block, and anti-spam recovery logic (DESIGN-DOCUMENT.md §10).
 */
public final class ParryService {
    private ParryService() {}

    private static final Map<UUID, GuardState> STATES = new ConcurrentHashMap<>();
    /** Temporary Task 1 stagger tracker (replaced by PoiseService in Task 2). */
    private static final Map<UUID, Long> TEMP_STAGGER_UNTIL = new ConcurrentHashMap<>();

    public static GuardState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new GuardState());
    }

    public static void clear(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    public static boolean isInRecovery(ServerPlayer player) {
        GuardState s = STATES.get(player.getUUID());
        return s != null && s.inRecovery(player.serverLevel().getGameTime());
    }

    public static boolean isGuarding(ServerPlayer player) {
        GuardState s = STATES.get(player.getUUID());
        return s != null && s.guarding;
    }

    public static void setDebug(ServerPlayer player, boolean enabled) {
        state(player).debug = enabled;
    }

    public static void handleGuardPacket(ServerPlayer player, boolean down) {
        if (!player.isAlive() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        GuardState s = state(player);

        // Rate-limit C2S guard packets to at most once every 2 ticks.
        if (now - s.lastPacketTick < ParryRules.GUARD_PACKET_MIN_INTERVAL_TICKS) {
            return;
        }
        s.lastPacketTick = now;

        if (down) {
            if (s.guarding) return;
            if (s.inRecovery(now)) {
                debugLog(player, s, "GUARD IGNORED (recovery " + (s.recoveryUntil - now) + "t left)");
                return;
            }
            if (!ParryRules.canGuard(player)) return;

            s.guarding = true;
            s.guardStartTick = now;
            s.caughtHit = false;
            // TODO(claude-art): placeholder guard-raise animation mapped to GUARD pose.
            ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), PlayerAnim.GUARD_RAISE.ordinal(), PlayerAnim.GUARD_RAISE.ticks));
        } else {
            endGuard(player, s, now);
        }
    }

    private static void endGuard(ServerPlayer player, GuardState s, long now) {
        if (!s.guarding) return;
        s.guarding = false;
        if (!s.caughtHit) {
            s.recoveryUntil = Math.max(s.recoveryUntil, now + ParryRules.WHIFF_RECOVERY_TICKS);
            debugLog(player, s, "GUARD WHIFF -> recovery " + ParryRules.WHIFF_RECOVERY_TICKS + "t");
        }
    }

    public static void tickPlayer(ServerPlayer player) {
        GuardState s = STATES.get(player.getUUID());
        if (s != null && s.guarding && !ParryRules.canGuard(player)) {
            endGuard(player, s, player.serverLevel().getGameTime());
        }
    }

    /** Temporary Task 1 stagger tick for normal mobs (replaced by PoiseService in Task 2). */
    public static void tickServerLevel(ServerLevel level) {
        if (TEMP_STAGGER_UNTIL.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = TEMP_STAGGER_UNTIL.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (now >= entry.getValue()) {
                Entity e = level.getEntity(entry.getKey());
                if (e instanceof Mob mob) {
                    mob.setNoAi(false);
                }
                it.remove();
            }
        }
    }

    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide()) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        GuardState s = STATES.get(player.getUUID());
        if (s == null || !s.guarding) {
            if (s != null && s.debug) {
                String why = s.inRecovery(now) ? "recovery " + (s.recoveryUntil - now) + "t" : "not guarding";
                debugLog(player, s, "HIT (" + why + ")");
            }
            return;
        }

        long offset = now - s.guardStartTick;
        int window = ParryRules.parryWindowTicks(player);

        if (!isFromFront(player, source)) {
            debugLog(player, s, "HIT (behind, offset=" + offset + "t)");
            return;
        }

        // Direct melee check (expanded into combat/ParryableAttack in Task 3).
        Entity direct = source.getDirectEntity();
        Entity attackerEntity = source.getEntity();
        boolean isDirectMelee = direct instanceof LivingEntity && direct == attackerEntity;

        if (offset >= 0 && offset <= window && isDirectMelee) {
            LivingEntity attacker = (LivingEntity) attackerEntity;
            event.setCanceled(true);
            s.caughtHit = true;

            // Knock attacker back a little.
            attacker.knockback(ParryRules.PARRY_KNOCKBACK,
                    player.getX() - attacker.getX(),
                    player.getZ() - attacker.getZ());

            // Temporary Task 1 mob stagger (replaced by PoiseService.parried in Task 2).
            if (attacker instanceof Mob mob && !BossAffinity.isBoss(mob)) {
                mob.setNoAi(true);
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ParryRules.MOB_STAGGER_TICKS, 4, false, false));
                TEMP_STAGGER_UNTIL.put(mob.getUUID(), now + ParryRules.MOB_STAGGER_TICKS);
            }

            // TODO(claude-art): placeholder parry clang (pitched anvil) and vanilla sparks at contact point.
            Vec3 contact = player.getEyePosition().lerp(attacker.getEyePosition(), 0.45);
            level.playSound(null, contact.x, contact.y, contact.z,
                    SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.55F, 1.75F);
            level.sendParticles(ParticleTypes.CRIT, contact.x, contact.y, contact.z, 10, 0.25, 0.25, 0.25, 0.2);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, contact.x, contact.y, contact.z, 12, 0.25, 0.25, 0.25, 0.25);

            // TODO(claude-art): placeholder parry deflect pose mapped to GUARD.
            ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), PlayerAnim.PARRY_DEFLECT.ordinal(), PlayerAnim.PARRY_DEFLECT.ticks));
            ModNetwork.sendToPlayer(player, new ParryFeedbackPacket(
                    player.getId(), attacker.getId(), ParryFeedbackPacket.KIND_PARRY, 4));

            debugLog(player, s, "PARRY (offset=" + offset + "t / window=" + window + "t)");
            return;
        }

        // Outside parry window (or projectile/non-parryable): plain block.
        if (player.isBlocking()) {
            // Shield keeps vanilla blocking; mark caughtHit so dropping shield does not trigger whiff recovery.
            s.caughtHit = true;
            debugLog(player, s, "BLOCK (vanilla shield, offset=" + offset + "t / window=" + window + "t)");
            return;
        }

        s.caughtHit = true;
        s.pendingBlockTick = now;
        s.guarding = false;
        s.recoveryUntil = now + ParryRules.BLOCK_RECOVERY_TICKS;

        // TODO(claude-art): placeholder plain-block sound.
        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.5F, 1.2F);
        int attackerId = attackerEntity != null ? attackerEntity.getId() : -1;
        ModNetwork.sendToPlayer(player, new ParryFeedbackPacket(
                player.getId(), attackerId, ParryFeedbackPacket.KIND_BLOCK, 2));
        debugLog(player, s, "BLOCK (offset=" + offset + "t / window=" + window + "t, dmg x" + ParryRules.BLOCK_DAMAGE_MULT + ")");
    }

    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide()) return;
        GuardState s = STATES.get(player.getUUID());
        if (s == null) return;
        long now = player.serverLevel().getGameTime();
        if (s.pendingBlockTick == now) {
            s.pendingBlockTick = -1L;
            event.setAmount(event.getAmount() * ParryRules.BLOCK_DAMAGE_MULT);
        }
    }

    private static boolean isFromFront(ServerPlayer player, DamageSource source) {
        Vec3 srcPos = source.getSourcePosition();
        if (srcPos == null && source.getEntity() != null) {
            srcPos = source.getEntity().position();
        }
        if (srcPos == null) return false;
        Vec3 look = player.getLookAngle();
        Vec3 lookXZ = new Vec3(look.x, 0.0, look.z);
        Vec3 toSrcXZ = new Vec3(srcPos.x - player.getX(), 0.0, srcPos.z - player.getZ());
        if (lookXZ.lengthSqr() < 1.0E-5 || toSrcXZ.lengthSqr() < 1.0E-5) return true;
        return lookXZ.normalize().dot(toSrcXZ.normalize()) >= ParryRules.FRONT_DOT_THRESHOLD;
    }

    private static void debugLog(ServerPlayer player, GuardState s, String text) {
        if (!s.debug) return;
        player.sendSystemMessage(Component.literal("[Parry] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
    }
}
