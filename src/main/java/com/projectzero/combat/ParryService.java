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
    private record RiposteWindow(UUID parrierId, long expiresAt, boolean requireStagger) {}
    /** Keyed by staggered target UUID -> parrier + expiry tick. */
    private static final Map<UUID, RiposteWindow> RIPOSTE_WINDOWS = new ConcurrentHashMap<>();
    /** Marks a target currently receiving a riposte hurt event so PoiseEvents skips the 1.25x stagger mult. */
    private static final Map<UUID, Long> ACTIVE_RIPOSTE_TICK = new ConcurrentHashMap<>();
    /** Marks a defender who plain-blocked a hit on this tick so MeleeDamage plays block sparks instead of flash. */
    private static final Map<UUID, Long> BLOCKED_THIS_TICK = new ConcurrentHashMap<>();

    public static boolean wasBlockedThisTick(LivingEntity target) {
        Long t = BLOCKED_THIS_TICK.get(target.getUUID());
        return t != null && t == target.level().getGameTime();
    }

    /** Drops guard silently without triggering whiff recovery (e.g. starting an attack or dodge roll). */
    public static void cancelGuardSilently(ServerPlayer player) {
        GuardState s = STATES.get(player.getUUID());
        if (s != null && s.guarding) {
            s.guarding = false;
            s.flatBlade = false;
        }
    }

    /** Force-breaks guard when stamina hits 0 while blocking (Task 4). */
    public static void forceBreakGuard(ServerPlayer player) {
        GuardState s = STATES.get(player.getUUID());
        if (s != null) {
            s.guarding = false;
            s.flatBlade = false;
            s.caughtHit = true;
            s.recoveryUntil = player.serverLevel().getGameTime() + ParryRules.BLOCK_RECOVERY_TICKS * 2L;
        }
        if (player.isUsingItem() && player.getUseItem().getItem() instanceof net.minecraft.world.item.ShieldItem) {
            player.stopUsingItem();
            player.getCooldowns().addCooldown(player.getUseItem().getItem(), 40);
        }
    }

    public static boolean canRiposte(ServerPlayer player, LivingEntity target) {
        return canRiposte(player.getUUID(), target);
    }

    public static boolean canRiposte(UUID playerId, LivingEntity target) {
        RiposteWindow w = RIPOSTE_WINDOWS.get(target.getUUID());
        if (w == null) return false;
        long now = target.level().getGameTime();
        if (now > w.expiresAt || (w.requireStagger && !PoiseService.isStaggered(target))) {
            RIPOSTE_WINDOWS.remove(target.getUUID(), w);
            return false;
        }
        return w.parrierId.equals(playerId);
    }

    /** Opens a riposte finisher window on {@code target} for {@code player} (used by parries and shield bash). */
    public static void openRiposteWindow(ServerPlayer player, LivingEntity target, int durationTicks, boolean requireStagger) {
        if (durationTicks <= 0 || !target.isAlive()) return;
        long now = target.level().getGameTime();
        RIPOSTE_WINDOWS.put(target.getUUID(), new RiposteWindow(player.getUUID(), now + durationTicks, requireStagger));
    }

    public static boolean isRiposteStrikeThisTick(LivingEntity target) {
        Long t = ACTIVE_RIPOSTE_TICK.get(target.getUUID());
        return t != null && t == target.level().getGameTime();
    }

    public static void clearTarget(Entity entity) {
        RIPOSTE_WINDOWS.remove(entity.getUUID());
        ACTIVE_RIPOSTE_TICK.remove(entity.getUUID());
    }

    public static GuardState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new GuardState());
    }

    public static void clearAll() {
        STATES.clear();
        RIPOSTE_WINDOWS.clear();
        ACTIVE_RIPOSTE_TICK.clear();
        BLOCKED_THIS_TICK.clear();
        ShieldRules.clearAll();
    }

    public static void clear(ServerPlayer player) {
        STATES.remove(player.getUUID());
        ShieldRules.clear(player);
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

        if (down) {
            // Rate-limit guard-raise packets only; guard-release (down=false) is always accepted.
            if (now - s.lastDownPacketTick < ParryRules.GUARD_PACKET_MIN_INTERVAL_TICKS) {
                return;
            }
            s.lastDownPacketTick = now;
            if (s.guarding) return;
            if (s.inRecovery(now)) {
                debugLog(player, s, "GUARD IGNORED (recovery " + (s.recoveryUntil - now) + "t left)");
                return;
            }
            if (PoiseService.isStaggered(player)
                    || com.projectzero.combat.dodge.DodgeService.isRolling(player)
                    || com.projectzero.combat.moves.MoveRunner.isInUncancellableMove(player)) {
                return;
            }
            if (!ParryRules.canGuard(player)) return;

            boolean flatBlade = ParryRules.isFlatBladeGuard(player);
            s.guarding = true;
            s.flatBlade = flatBlade;
            s.guardStartTick = now;
            s.guardReadyTick = flatBlade ? now + ParryRules.FLAT_BLADE_RAISE_TICKS : now;
            s.caughtHit = false;
            // TODO(claude-art): placeholder guard-raise / flat-blade guard animations mapped to GUARD pose.
            PlayerAnim anim = flatBlade ? PlayerAnim.FLAT_BLADE_GUARD : PlayerAnim.GUARD_RAISE;
            ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), anim.ticks));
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
        // Apply or clear transient movement slow when raising heavy shields (e.g. Tower Shield).
        var speedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            boolean raised = (s != null && s.guarding) || player.isBlocking();
            ShieldKind shield = raised ? ShieldRules.activeShieldKind(player) : null;
            double penalty = shield != null ? ShieldRules.stats(shield).raisedSpeedPenalty() : 0.0;
            var existing = speedAttr.getModifier(ShieldRules.RAISE_SLOW_ID);
            if (penalty < 0.0) {
                if (existing == null || Math.abs(existing.amount() - penalty) > 1.0E-4) {
                    speedAttr.removeModifier(ShieldRules.RAISE_SLOW_ID);
                    speedAttr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                            ShieldRules.RAISE_SLOW_ID, penalty,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (existing != null) {
                speedAttr.removeModifier(ShieldRules.RAISE_SLOW_ID);
            }
        }
    }

    public static void tickServerLevel(ServerLevel level) {
        // Poise stagger expiration is owned by PoiseService.tickServerLevel.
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

        if (!s.isRaised(now)) {
            debugLog(player, s, "HIT (flat-blade raising, " + (s.guardReadyTick - now) + "t left)");
            return;
        }
        long offset = now - s.guardReadyTick;
        int window = ParryRules.parryWindowTicks(player);

        if (!isFromFront(player, source)) {
            debugLog(player, s, "HIT (behind, offset=" + offset + "t)");
            return;
        }

        Entity attackerEntity = source.getEntity();
        if (offset >= 0 && offset <= window && ParryableAttack.canParry(source, player) && attackerEntity instanceof LivingEntity attacker) {
            event.setCanceled(true);
            s.caughtHit = true;

            // Knock melee attackers back a little (ranged projectiles deflect at contact).
            Entity directEntity = source.getDirectEntity();
            if (directEntity == attacker) {
                attacker.knockback(ParryRules.PARRY_KNOCKBACK,
                        player.getX() - attacker.getX(),
                        player.getZ() - attacker.getZ());
            }

            // Apply poise damage via PoiseService (staggers normal mobs at once, chunks boss poise).
            boolean brokePoise = PoiseService.parried(attacker, player);
            com.projectzero.guide.GuideService.bump(player, "parries", 1);
            com.projectzero.grandmaster.GrandmasterService.awardMartialPractice(
                    player, com.projectzero.grandmaster.GrandmasterRules.XP_PARRY);
            if (brokePoise) {
                openRiposteWindow(player, attacker, ParryRules.RIPOSTE_WINDOW_TICKS, true);
            }

            // TODO(claude-art): placeholder parry clang (pitched anvil) and vanilla sparks at contact point.
            Vec3 contact = (directEntity != null && directEntity != attacker)
                    ? player.getEyePosition().lerp(directEntity.position(), 0.5)
                    : player.getEyePosition().lerp(attacker.getEyePosition(), 0.45);
            level.playSound(null, contact.x, contact.y, contact.z,
                    SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.55F, 1.75F);
            level.sendParticles(ParticleTypes.CRIT, contact.x, contact.y, contact.z, 10, 0.25, 0.25, 0.25, 0.2);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, contact.x, contact.y, contact.z, 12, 0.25, 0.25, 0.25, 0.25);

            // TODO(claude-art): placeholder parry deflect pose mapped to GUARD.
            ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), PlayerAnim.PARRY_DEFLECT.ordinal(), PlayerAnim.PARRY_DEFLECT.ticks));
            ModNetwork.sendToPlayer(player, new ParryFeedbackPacket(
                    player.getId(), attacker.getId(), ParryFeedbackPacket.KIND_PARRY, 4));

            debugLog(player, s, "PARRY (offset=" + offset + "t / window=" + window + "t"
                    + (brokePoise ? ", POISE BREAK!" : "") + ")");
            return;
        }

        // Unblockable damage (explosions, magic, fire, fall, sonic boom, etc.) passes straight through.
        if (!ParryableAttack.canPlainBlock(source)) {
            debugLog(player, s, "HIT (unblockable, offset=" + offset + "t)");
            return;
        }

        // Shield projectile rules: Buckler is too small to block arrows; Tower Shield blocks frontal projectiles completely.
        ShieldKind activeShield = ShieldRules.activeShieldKind(player);
        if (source.is(DamageTypeTags.IS_PROJECTILE) && activeShield != null) {
            if (!ShieldRules.stats(activeShield).blocksProjectiles()) {
                debugLog(player, s, "HIT (buckler cannot block projectiles)");
                return;
            }
            if (activeShield == ShieldKind.TOWER) {
                event.setCanceled(true);
                s.caughtHit = true;
                level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7F, 0.85F);
                debugLog(player, s, "BLOCK (tower shield projectile negated)");
                return;
            }
        }

        // Outside parry window (or unparryable projectile / unparryable attacker): plain block.
        if (player.isBlocking() && activeShield != ShieldKind.BUCKLER) {
            // Shield keeps vanilla blocking; drain stamina for the blocked hit (guard breaks at 0 stamina).
            s.caughtHit = true;
            BLOCKED_THIS_TICK.put(player.getUUID(), now);
            com.projectzero.combat.stamina.StaminaService.drainGuardHit(player, event.getAmount());
            debugLog(player, s, "BLOCK (vanilla shield, offset=" + offset + "t / window=" + window + "t)");
            return;
        }

        float blockMult = ParryRules.plainBlockMultiplier(player);
        s.caughtHit = true;
        s.pendingBlockTick = now;
        BLOCKED_THIS_TICK.put(player.getUUID(), now);
        // Flat-blade guard stays raised until released or guard-broken by empty stamina; plain weapon block drops into recovery.
        if (!s.flatBlade) {
            s.guarding = false;
            s.recoveryUntil = now + ParryRules.BLOCK_RECOVERY_TICKS;
        }
        float blockedPortion = event.getAmount() * (1.0F - blockMult);
        com.projectzero.combat.stamina.StaminaService.drainGuardHit(player, Math.max(1.0F, blockedPortion));

        // TODO(claude-art): placeholder plain-block sound.
        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.5F, 1.2F);
        int attackerId = attackerEntity != null ? attackerEntity.getId() : -1;
        ModNetwork.sendToPlayer(player, new ParryFeedbackPacket(
                player.getId(), attackerId, ParryFeedbackPacket.KIND_BLOCK, 2));
        debugLog(player, s, "BLOCK (offset=" + offset + "t / window=" + window + "t, dmg x" + blockMult + ")");
    }

    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        // 1. Incoming plain-block damage reduction on the defending player.
        if (event.getEntity() instanceof ServerPlayer player) {
            GuardState s = STATES.get(player.getUUID());
            if (s != null) {
                long now = player.serverLevel().getGameTime();
                if (s.pendingBlockTick == now) {
                    s.pendingBlockTick = -1L;
                    event.setAmount(event.getAmount() * ParryRules.plainBlockMultiplier(player));
                }
            }
            // Fall through to riposte check so PvP ripostes also work on staggered players (Task 6).
        }

        // 2. Outgoing riposte finisher check (direct melee strike by the parrier within RIPOSTE_WINDOW_TICKS).
        LivingEntity target = event.getEntity();
        if (!ShieldRules.isBashHitThisTick(target)
                && event.getSource().getDirectEntity() instanceof ServerPlayer attacker
                && event.getSource().getEntity() == attacker
                && canRiposte(attacker, target)) {
            RIPOSTE_WINDOWS.remove(target.getUUID());
            long now = attacker.serverLevel().getGameTime();
            ACTIVE_RIPOSTE_TICK.put(target.getUUID(), now);

            float mult = ParryRules.riposteMultiplier(target);
            event.setAmount(event.getAmount() * mult);

            // End stagger immediately after this riposte hit lands.
            if (PoiseService.isStaggered(target)) {
                PoiseService.endStagger(target);
            }

            // Finisher hitstop + placeholder FX/sound/pose (TODO(claude-art)).
            ServerLevel level = attacker.serverLevel();
            double cy = target.getY() + target.getBbHeight() * 0.55;
            level.playSound(null, target.getX(), cy, target.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.7F);
            level.sendParticles(ParticleTypes.CRIT, target.getX(), cy, target.getZ(), 18, 0.35, 0.35, 0.35, 0.3);
            ModNetwork.sendToTrackingAndSelf(attacker, new SkillVisualPacket(attacker.getId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), PlayerAnim.RIPOSTE.ordinal(), PlayerAnim.RIPOSTE.ticks));
            ModNetwork.sendToTrackingEntity(target, new SkillVisualPacket(target.getId(),
                    ClientSkillVisuals.Kind.HIT_FLASH.ordinal(), 0xFFFFFF, ParryRules.RIPOSTE_HITSTOP_TICKS));
            ModNetwork.sendToPlayer(attacker, new SkillVisualPacket(attacker.getId(),
                    ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, ParryRules.RIPOSTE_HITSTOP_TICKS));
            ModNetwork.sendToPlayer(attacker, new SkillVisualPacket(attacker.getId(),
                    ClientSkillVisuals.Kind.PUNCH.ordinal(), 0, ParryRules.RIPOSTE_HITSTOP_TICKS));
            ModNetwork.sendToPlayer(attacker, new ParryFeedbackPacket(
                    attacker.getId(), target.getId(), ParryFeedbackPacket.KIND_RIPOSTE, ParryRules.RIPOSTE_HITSTOP_TICKS));

            GuardState gs = STATES.get(attacker.getUUID());
            if (gs != null) {
                debugLog(attacker, gs, "RIPOSTE (x" + mult + ")");
            }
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
