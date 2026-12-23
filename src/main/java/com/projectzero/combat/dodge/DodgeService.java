package com.projectzero.combat.dodge;

import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.mastery.WeaponMasteryRank;
import com.projectzero.combat.mastery.WeaponMasteryService;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.ParryService;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.combat.stamina.StaminaRules;
import com.projectzero.combat.stamina.StaminaService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative dodge roll &amp; backstep state machine, stamina validation,
 * movement impulse, and i-frame damage cancellation (DESIGN-DOCUMENT.md §26a, Task 4).
 */
public final class DodgeService {
    private DodgeService() {}

    private static final class DodgeState {
        long rollingUntil = -1L;
        long iframesUntil = -1L;
        long recoveryUntil = -1L;
        boolean wasBackstep;
        boolean afterRollConsumed = true;
        double dirX;
        double dirZ;
        double speed;
        /** This dodge already let a blow through. */
        boolean slipped;
    }

    private static final Map<UUID, DodgeState> STATES = new ConcurrentHashMap<>();

    public static boolean isRolling(ServerPlayer player) {
        DodgeState s = STATES.get(player.getUUID());
        return s != null && player.serverLevel().getGameTime() < s.rollingUntil;
    }

    public static boolean isInvulnerable(ServerPlayer player) {
        DodgeState s = STATES.get(player.getUUID());
        return s != null && player.serverLevel().getGameTime() < s.iframesUntil;
    }

    public static boolean inRecovery(ServerPlayer player) {
        DodgeState s = STATES.get(player.getUUID());
        return s != null && player.serverLevel().getGameTime() < s.recoveryUntil;
    }

    /** Game time at which the player's last roll or backstep ended (or will end), or -1 if there was none. */
    public static long lastDodgeEnd(ServerPlayer player) {
        DodgeState s = STATES.get(player.getUUID());
        return s == null ? -1L : s.recoveryUntil;
    }

    /** Consumes a one-shot after-roll attack window within {@code windowTicks} after a roll (not backstep) ends. */
    public static boolean consumeAfterRollWindow(ServerPlayer player, int windowTicks) {
        DodgeState s = STATES.get(player.getUUID());
        if (s == null || s.wasBackstep || s.afterRollConsumed) return false;
        long now = player.serverLevel().getGameTime();
        if (now >= s.recoveryUntil && now <= s.recoveryUntil + windowTicks) {
            s.afterRollConsumed = true;
            return true;
        }
        return false;
    }

    public static void handleDodgeRequest(ServerPlayer player, float rawDirX, float rawDirZ, boolean backstep) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSwimming() || player.isFallFlying() || player.isSleeping()) {
            reject(player);
            return;
        }
        if (PoiseService.isStaggered(player)) {
            reject(player);
            return;
        }
        long now = player.serverLevel().getGameTime();
        DodgeState s = STATES.computeIfAbsent(player.getUUID(), id -> new DodgeState());
        if (now < s.recoveryUntil) {
            reject(player);
            return;
        }
        // A roll can cancel an active melee move only after cancel_from; otherwise wait.
        if (MoveRunner.isInUncancellableMove(player)) {
            reject(player);
            return;
        }

        float staminaCost = backstep ? StaminaRules.BACKSTEP_COST : StaminaRules.ROLL_COST;
        if (!StaminaService.trySpend(player, staminaCost)) {
            reject(player);
            return;
        }

        // Cancel active move recovery or guard when dodge begins.
        MoveRunner.cancelForDodge(player);
        ParryService.cancelGuardSilently(player);

        DodgeRules.Spec spec = DodgeRules.specFor(player, backstep);
        double dx = rawDirX;
        double dz = rawDirZ;
        double len = Math.hypot(dx, dz);
        if (len < 1.0E-4 || backstep) {
            float rad = player.getYRot() * ((float) Math.PI / 180.0F);
            // Backstep travels directly backward from look yaw.
            dx = Math.sin(rad);
            dz = -Math.cos(rad);
        } else {
            dx /= len;
            dz /= len;
        }

        s.dirX = dx;
        s.dirZ = dz;
        s.speed = DodgeRules.horizontalSpeed(spec);
        s.rollingUntil = now + spec.durationTicks();
        s.iframesUntil = now + spec.iframeTicks();
        s.recoveryUntil = now + spec.durationTicks() + spec.extraRecoveryTicks();
        s.wasBackstep = backstep;
        s.afterRollConsumed = backstep;
        s.slipped = false;

        applyRollVelocity(player, s, 1.0);

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35F, backstep ? 1.55F : 1.25F);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.15, player.getZ(),
                backstep ? 4 : 7, 0.25, 0.08, 0.25, 0.04);

        PlayerAnim anim = backstep ? PlayerAnim.BACKSTEP : PlayerAnim.DODGE_ROLL;
        ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), spec.durationTicks()));
    }

    private static void reject(ServerPlayer player) {
        ModNetwork.sendToPlayer(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM_CANCEL.ordinal(), 0, 1));
    }

    public static void tickPlayer(ServerPlayer player) {
        DodgeState s = STATES.get(player.getUUID());
        if (s == null) return;
        long now = player.serverLevel().getGameTime();
        if (now < s.rollingUntil) {
            long rem = s.rollingUntil - now;
            double taper = rem <= 2 ? 0.55 : 1.0;
            applyRollVelocity(player, s, taper);
        } else if (now >= s.recoveryUntil + 40L) {
            STATES.remove(player.getUUID(), s);
        }
    }

    private static void applyRollVelocity(ServerPlayer player, DodgeState s, double scale) {
        Vec3 cur = player.getDeltaMovement();
        player.setDeltaMovement(s.dirX * s.speed * scale, cur.y, s.dirZ * s.speed * scale);
        player.hurtMarked = true;
    }

    /**
     * Cancels incoming damage during roll/backstep i-frames (Task 4).
     * Allows void, /kill, bypasses_invulnerability, and already-applied DoT ailments through.
     */
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        if (!isInvulnerable(player)) return;
        DamageSource source = event.getSource();
        if (bypassesRollIframes(source)) return;
        event.setCanceled(true);
        DodgeState s = STATES.get(player.getUUID());
        if (s != null && !s.slipped && source.getEntity() != null && source.getEntity() != player) {
            s.slipped = true;
            slip(player, s);
        }
    }

    /** A blow went through where an Adept was a moment ago (§26a "mastery"): the dodge costs nothing and feeds the art. */
    private static void slip(ServerPlayer player, DodgeState s) {
        WeaponClass wc = WeaponClassRules.forPlayer(player);
        if (wc == null || !WeaponMasteryService.hasMastery(wc)
                || WeaponMasteryService.rank(player, wc) == WeaponMasteryRank.NOVICE) return;
        StaminaService.refund(player, s.wasBackstep ? StaminaRules.BACKSTEP_COST : StaminaRules.ROLL_COST);
        WeaponMasteryService.feedArt(player, wc, WeaponMasteryService.SLIP_ART);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.7F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.9, player.getZ(), 10, 0.3, 0.4, 0.3, 0.06);
    }

    public static boolean bypassesRollIframes(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) return true;
        // Already-applied DoT ailments (Burn, Poison, Wither, Freeze, Starve, Drown, Suffocation).
        return source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.FREEZE)
                || source.is(DamageTypes.STARVE)
                || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.IN_WALL)
                || (source.is(DamageTypes.MAGIC) && source.getEntity() == null);
    }

    public static void clear(UUID playerId) {
        STATES.remove(playerId);
    }

    public static void clearAll() {
        STATES.clear();
    }
}
