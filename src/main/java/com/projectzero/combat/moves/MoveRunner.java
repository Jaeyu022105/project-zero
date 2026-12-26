package com.projectzero.combat.moves;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.ArmorWeightRules;
import com.projectzero.combat.MeleeDamage;
import com.projectzero.combat.ParryService;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.ShieldKind;
import com.projectzero.combat.ShieldRules;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassEvents;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.mastery.WeaponMasteryService;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.hit.HitShape;
import com.projectzero.combat.hit.HitShapes;
import com.projectzero.combat.hit.HitstopService;
import com.projectzero.combat.hit.SwingTracker;
import com.projectzero.combat.sound.HitSounds;
import com.projectzero.combat.sound.Strike;
import com.projectzero.combat.sound.Surface;
import com.projectzero.combat.stamina.StaminaService;
import com.projectzero.fx.Fx;
import com.projectzero.magic.CatalystItem;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative Souls melee move state machine (DESIGN-DOCUMENT.md §26a, Tasks 1–3, 5).
 *
 * <p>Drives wind-up, active hit sweeps (via {@link HitShapes} + {@link SwingTracker}), recovery,
 * super armor, soft lock-on, turn limits, forward root motion, heavy-blade over-rotation (+6t on whiff),
 * charged slam shockwaves, plunge landing discs, input buffering (8t), combo reset (20t),
 * stamina spending, hitstop pause, and shield bash.
 */
public final class MoveRunner {
    private MoveRunner() {}

    public static final int COMBO_RESET_TICKS = 20;
    public static final int INPUT_BUFFER_TICKS = 8;
    public static final int HEAVY_WHIFF_PENALTY_TICKS = 6;
    private static final int PLUNGE_MAX_AIR_TICKS = 80;

    private static final class State {
        @Nullable MoveDef activeMove;
        @Nullable WeaponClass weaponClass;
        ItemStack weapon = ItemStack.EMPTY;
        int swingId;
        int moveTick;
        int windupTicks;
        int activeTicks;
        int recoveryTicks;
        boolean charged;
        boolean running;
        boolean plungePending;
        int plungeAirTicks;
        boolean hitAny;
        /** This swing already counted toward weapon mastery. */
        boolean practiced;
        /** The last blow of the move is landing (always true for a move with one). */
        boolean lastBlow;
        /** This swing already fed the art gauge. */
        boolean artFed;
        boolean activeEffectsPlayed;
        boolean casterFeelSent;
        int hitstopTicks;
        int weaponSlot;
        /** True only while this player's gauntlet strike is landing, so the damage reads as the gauntlet's. */
        boolean gauntletStrike;
        /** The stack whose edge is landing right now: main hand, off hand, or empty for a gauntlet strike. */
        ItemStack strikeWeapon = ItemStack.EMPTY;

        float startYaw;
        float attackYaw;
        @Nullable UUID softLockTargetId;
        float softLockAppliedDeg;

        // Shield bash state (keeps existing shield bash working cleanly).
        @Nullable ShieldKind bashShield;
        @Nullable ShieldKind moveBashShield;
        int bashWindup;
        int bashTick;

        // Combo & input buffer.
        @Nullable MoveDef lastMove;
        @Nullable WeaponClass lastWeaponClass;
        int comboStep;
        long lastMoveEndTick = -1000L;
        @Nullable MoveInput bufferedInput;
        int bufferedSwingId;
        long bufferedUntilTick = -1L;
        float bufferedYaw;
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    public static void handleAttackStart(ServerPlayer player, MoveInput input, int swingId, float clientYaw, float fallDist) {
        if (!player.isAlive() || player.isSpectator()) {
            reject(player);
            return;
        }
        // Mounted players (e.g. riding a wyvern) keep mount combat untouched (Pitfall #4).
        if (player.isPassenger()) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        // Catalysts always go through magic, never melee (Pitfall #3).
        if (CatalystItem.isCatalyst(held)) {
            return;
        }
        if (PoiseService.isStaggered(player) || DodgeService.isRolling(player) || DodgeService.inRecovery(player)) {
            reject(player);
            return;
        }
        if (ParryService.isInRecovery(player) || WeaponClassEvents.isDrawing(player)) {
            reject(player);
            return;
        }

        // Shield bash: attacking while guarding with a shield bashes instead of starting a melee move.
        ShieldKind bashShield = (ParryService.isGuarding(player) || player.isBlocking())
                ? ShieldRules.activeShieldKind(player)
                : null;
        if (bashShield != null) {
            WeaponClass bashWc = WeaponClassRules.forPlayer(player);
            if (bashWc != null) {
                MoveSet bashSet = MoveSetLoader.serverSet(bashWc);
                MoveDef bashMove = bashSet.get(bashSet.shieldBashMove());
                if (bashMove != null) {
                    long bashNow = player.serverLevel().getGameTime();
                    if (!ShieldRules.isBashReady(player, bashNow)) {
                        reject(player);
                        return;
                    }
                    State bst = STATES.computeIfAbsent(player.getUUID(), id -> new State());
                    if (bst.bashShield != null || bst.activeMove != null) {
                        reject(player);
                        return;
                    }
                    ShieldRules.startBashCooldown(player, bashShield, bashNow);
                    startNamedMove(player, bst, bashWc, held, bashMove, MoveInput.LIGHT, swingId, clientYaw, bashNow, bashShield);
                    return;
                }
            }
            beginShieldBash(player, bashShield, held);
            return;
        }

        WeaponClass wc = WeaponClassRules.forPlayer(player);
        if (wc == null) {
            reject(player);
            return;
        }

        long now = player.serverLevel().getGameTime();
        State st = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        if (st.bashShield != null) {
            reject(player);
            return;
        }

        // Upgrade airborne jumping input to plunge when fallen > 3 blocks (Task 3).
        MoveInput resolvedInput = input;
        if ((resolvedInput == MoveInput.JUMPING || resolvedInput == MoveInput.PLUNGE)
                && !player.onGround() && (fallDist > 3.0F || player.fallDistance > 3.0F)) {
            resolvedInput = MoveInput.PLUNGE;
        }

        if (st.activeMove != null) {
            int recoveryStart = st.windupTicks + st.activeTicks;
            int recTick = st.moveTick - recoveryStart;
            if (!st.plungePending && recTick >= st.activeMove.cancelFrom()) {
                // Past cancel_from: start chained move immediately!
                startMove(player, st, wc, held, resolvedInput, swingId, clientYaw, now);
            } else {
                // Buffer one input for 8 ticks (Task 3).
                st.bufferedInput = resolvedInput;
                st.bufferedSwingId = swingId;
                st.bufferedUntilTick = now + INPUT_BUFFER_TICKS;
                st.bufferedYaw = clientYaw;
            }
            return;
        }

        startMove(player, st, wc, held, resolvedInput, swingId, clientYaw, now);
    }

    public static void handleCancel(ServerPlayer player, int swingId) {
        State st = STATES.get(player.getUUID());
        if (st == null) return;
        if (st.activeMove != null && (swingId == 0 || st.swingId == swingId)) {
            if (isFeint(player, st)) {
                StaminaService.refund(player, st.activeMove.stamina() * 0.5F);
                st.lastMoveEndTick = player.serverLevel().getGameTime();      // the combo carries on from here
                st.bufferedInput = null;
            }
            clearActiveMove(player, st, true);
        }
    }

    /** An Adept may pull a swing before it lands by raising the guard: half its stamina comes back. */
    private static boolean isFeint(ServerPlayer player, State st) {
        return st.moveTick < st.windupTicks && canFeint(player, st.weaponClass, st.activeMove)
                && st.weaponSlot == player.getInventory().selected && isSameWeapon(st.weapon, player.getMainHandItem());
    }

    /** Whether {@code player} knows {@code wc} well enough to feint {@code move}. Plunges and arts are committed. */
    public static boolean canFeint(net.minecraft.world.entity.player.Player player, @Nullable WeaponClass wc, MoveDef move) {
        return wc != null && !move.plunge() && !move.pose().isArt() && WeaponMasteryService.hasMastery(wc)
                && WeaponMasteryService.rank(player, wc).ordinal() >= com.projectzero.combat.mastery.WeaponMasteryRank.ADEPT.ordinal();
    }

    /**
     * Attempts to interrupt a wind-up when the player takes damage exceeding {@code PoiseRules.playerPoise}.
     * Respects {@code MoveDef.superArmor()} (Task 3).
     */
    public static boolean interruptWindup(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        if (st == null || st.activeMove == null) return false;
        if (st.moveTick < st.windupTicks && st.activeMove.superArmor()) {
            return false;
        }
        clearActiveMove(player, st, true);
        return true;
    }

    /** Force-cancels any active move (e.g. on player stagger or guard break). */
    public static void forceCancel(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        if (st == null) return;
        if (st.activeMove != null || st.bashShield != null) {
            st.bashShield = null;
            st.bufferedInput = null;
            clearActiveMove(player, st, true);
        }
    }

    /** True if the player is inside a move that has NOT yet reached its {@code cancel_from} recovery tick. */
    public static boolean isInUncancellableMove(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        if (st == null) return false;
        if (st.bashShield != null) return true;
        if (st.activeMove == null) return false;
        if (st.plungePending) return true;
        int recTick = st.moveTick - (st.windupTicks + st.activeTicks);
        return recTick < st.activeMove.cancelFrom();
    }

    public static boolean hasActiveMove(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        return st != null && (st.activeMove != null || st.bashShield != null);
    }

    /** Cancels recovery silently when the player dodge-rolls out of a move after {@code cancel_from}. */
    public static void cancelForDodge(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        if (st == null) return;
        st.bufferedInput = null;
        if (st.activeMove != null) {
            st.lastMove = null;
            st.comboStep = 0;
            clearActiveMove(player, st, false);
        }
    }

    private static void startMove(ServerPlayer player, State st, WeaponClass wc, ItemStack held,
                                  MoveInput input, int swingId, float clientYaw, long now) {
        // Combo resets after 20 ticks without input or when switching weapon class.
        if (st.lastWeaponClass != wc || (st.activeMove == null && now - st.lastMoveEndTick > COMBO_RESET_TICKS)) {
            st.lastMove = null;
            st.comboStep = 0;
        }

        MoveSet set = MoveSetLoader.setFor(player, wc);
        MoveDef prev = st.activeMove != null ? st.activeMove : st.lastMove;
        MoveDef move;
        boolean afterRoll = false;
        if (input == MoveInput.LIGHT && set.afterRollMove() != null && set.get(set.afterRollMove()) != null
                && DodgeService.consumeAfterRollWindow(player, 8)) {
            move = set.get(set.afterRollMove());
            afterRoll = true;
        } else {
            move = set.resolve(input, prev, st.comboStep);
        }
        startNamedMove(player, st, wc, held, move, input, swingId, clientYaw, now, null, afterRoll);
    }

    private static void startNamedMove(ServerPlayer player, State st, WeaponClass wc, ItemStack held,
                                       MoveDef move, MoveInput input, int swingId, float clientYaw, long now,
                                       @Nullable ShieldKind moveBashShield) {
        startNamedMove(player, st, wc, held, move, input, swingId, clientYaw, now, moveBashShield, false);
    }

    private static void startNamedMove(ServerPlayer player, State st, WeaponClass wc, ItemStack held,
                                       MoveDef move, MoveInput input, int swingId, float clientYaw, long now,
                                       @Nullable ShieldKind moveBashShield, boolean afterRoll) {
        MoveSet set = MoveSetLoader.setFor(player, wc);
        if (!StaminaService.trySpend(player, move.stamina())) {
            reject(player);
            return;
        }

        if (move.pose().isArt()) WeaponMasteryService.releaseArt(player, wc, move);

        // Cancel any active guard when swinging.
        ParryService.cancelGuardSilently(player);

        int penalty = ArmorWeightRules.windupPenalty(player, move.windup());
        st.activeMove = move;
        st.weaponClass = wc;
        st.weapon = held.copy();
        st.weaponSlot = player.getInventory().selected;
        st.swingId = swingId;
        st.moveTick = 0;
        st.windupTicks = Math.max(1, move.windup() + penalty);
        st.activeTicks = Math.max(1, move.active());
        st.recoveryTicks = Math.max(1, move.recovery());
        st.charged = input == MoveInput.CHARGED_HEAVY || move.charged();
        st.running = input == MoveInput.RUNNING || player.isSprinting();
        st.plungePending = (input == MoveInput.PLUNGE || move.plunge()) && !player.onGround();
        st.plungeAirTicks = 0;
        st.hitAny = false;
        st.practiced = false;
        st.lastBlow = move.hitTicks().isEmpty();
        st.artFed = false;
        st.activeEffectsPlayed = false;
        st.casterFeelSent = false;
        st.hitstopTicks = 0;
        st.bufferedInput = null;
        st.moveBashShield = moveBashShield;

        float baseYaw = Float.isFinite(clientYaw) ? clientYaw : player.getYRot();
        st.startYaw = baseYaw;
        st.attackYaw = baseYaw;
        st.softLockAppliedDeg = 0.0F;

        double reach = WeaponClassRules.effectiveReach(player, strikeClass(wc, move));
        LivingEntity softTarget = HitShapes.findSoftLockTarget(player, reach, baseYaw);
        st.softLockTargetId = softTarget != null ? softTarget.getUUID() : null;

        // Advance combo tracking for next chain hit.
        st.lastMove = move;
        st.lastWeaponClass = wc;
        if (input == MoveInput.LIGHT && moveBashShield == null && !afterRoll) {
            st.comboStep = (set.lightStepIndex(move.id()) + 1) % Math.max(1, set.lightChain().size());
        } else {
            st.comboStep = 0;
        }

        SwingTracker.beginSwing(player.getUUID(), swingId);

        // Broadcast pose to tracking players (owner already started locally).
        PlayerAnim anim = move.pose();
        if (moveBashShield == null && softTarget != null && ParryService.canRiposte(player, softTarget)) {
            anim = PlayerAnim.RIPOSTE;
        }
        int duration = st.windupTicks + st.activeTicks + st.recoveryTicks;
        ModNetwork.sendToTracking(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM.ordinal(), anim.packMove(st.windupTicks, st.activeTicks), duration));
    }

    private static void beginShieldBash(ServerPlayer player, ShieldKind kind, ItemStack held) {
        long now = player.serverLevel().getGameTime();
        if (!ShieldRules.isBashReady(player, now)) {
            reject(player);
            return;
        }
        State running = STATES.get(player.getUUID());
        if (running != null && running.bashShield != null) return;
        if (!StaminaService.trySpend(player, 14.0F)) {
            reject(player);
            return;
        }
        State st = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        st.activeMove = null;
        st.bashShield = kind;
        st.bashWindup = ShieldRules.stats(kind).bashWindupTicks();
        st.bashTick = 0;
        st.weapon = held.copy();
        ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM.ordinal(), PlayerAnim.SHIELD_BASH.ordinal(), PlayerAnim.SHIELD_BASH.ticks));
    }

    public static void tickPlayer(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        if (st == null) return;
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
            forceCancel(player);
            return;
        }

        long now = player.serverLevel().getGameTime();

        // 1. Shield bash progression.
        if (st.bashShield != null) {
            st.bashTick++;
            if (st.bashTick >= st.bashWindup) {
                finishShieldBash(player, st.bashShield, now);
                st.bashShield = null;
            }
            return;
        }

        if (st.activeMove == null) return;

        // Abort if weapon was swapped mid-move (combo also resets).
        if (st.weaponSlot != player.getInventory().selected || !isSameWeapon(st.weapon, player.getMainHandItem())) {
            st.lastMove = null;
            st.comboStep = 0;
            st.bufferedInput = null;
            clearActiveMove(player, st, true);
            return;
        }

        // Hitstop freezes the move timer without lagging the server (Task 5).
        if (st.hitstopTicks > 0) {
            st.hitstopTicks--;
            return;
        }

        // Plunge attack waits until player lands, then triggers DISC slam.
        if (st.plungePending) {
            st.plungeAirTicks++;
            if (player.onGround() || player.isInWater() || st.plungeAirTicks >= PLUNGE_MAX_AIR_TICKS) {
                st.plungePending = false;
                st.moveTick = st.windupTicks; // Jump straight into active slam ticks.
                st.attackYaw = player.getYRot();
                executePlungeSlamEffects(player, st);
            } else {
                return;
            }
        }

        MoveDef move = st.activeMove;
        WeaponClass wc = st.weaponClass;

        // 2. Wind-up phase: soft lock-on, turn limit, step root motion.
        if (st.moveTick < st.windupTicks) {
            updateWindupFacing(player, st, move);
            // Leaps spring halfway through the wind-up so the body is airborne when the blade comes down;
            // every other move steps on the last wind-up tick, right into the strike.
            int stepTick = (move.leap() || LEAP_POSES.contains(move.pose())) ? st.windupTicks / 2 : st.windupTicks - 1;
            if (st.moveTick == stepTick && Math.abs(move.step()) > 0.01) {
                applyStepMotion(player, st, move);
            }
        }

        // 3. Active phase: sweep HitShape and apply MeleeDamage.
        int activeStart = st.windupTicks;
        int activeEnd = st.windupTicks + st.activeTicks;
        if (st.moveTick >= activeStart && st.moveTick < activeEnd) {
            if (!st.activeEffectsPlayed) {
                st.activeEffectsPlayed = true;
                onActiveStart(player, st, strikeClass(wc, move), move);
            }
            int blow = move.hitTicks().indexOf(st.moveTick - activeStart);
            if (blow >= 0) startBlow(player, st, move, blow);
            if (move.hitTicks().isEmpty() || st.moveTick - activeStart >= move.hitTicks().get(0)) {
                performActiveSweep(player, st, strikeClass(wc, move), move);
            }
        }

        // End of active window: exhaustion + heavy-blade whiff over-rotation (+6 ticks).
        if (st.moveTick == activeEnd) {
            if (st.hitAny) {
                player.causeFoodExhaustion(MeleeDamage.SWING_EXHAUSTION);
            } else if (WeaponClassRules.isHeavyBlade(strikeClass(wc, move))) {
                st.recoveryTicks += HEAVY_WHIFF_PENALTY_TICKS;
            }
        }

        // 4. Recovery phase: accept buffered input after cancel_from.
        if (st.moveTick >= activeEnd) {
            int recTick = st.moveTick - activeEnd;
            if (recTick >= move.cancelFrom() && st.bufferedInput != null) {
                if (now <= st.bufferedUntilTick) {
                    MoveInput nextIn = st.bufferedInput;
                    int nextId = st.bufferedSwingId;
                    float nextYaw = st.bufferedYaw;
                    st.bufferedInput = null;
                    startMove(player, st, wc, player.getMainHandItem(), nextIn, nextId, nextYaw, now);
                    return;
                } else {
                    st.bufferedInput = null;
                }
            }
        }

        st.moveTick++;
        if (st.moveTick >= activeEnd + st.recoveryTicks) {
            st.lastMoveEndTick = now;
            clearActiveMove(player, st, false);
        }
    }

    private static void updateWindupFacing(ServerPlayer player, State st, MoveDef move) {
        // Respect turn_limit relative to starting yaw.
        float desiredYaw = player.getYRot();
        float deltaFromStart = Mth.wrapDegrees(desiredYaw - st.startYaw);
        float clampedDelta = Mth.clamp(deltaFromStart, -move.turnLimit(), move.turnLimit());
        float yaw = st.startYaw + clampedDelta;

        // Soft lock-on: steer body/attack yaw up to 25 degrees toward nearby target in 40 deg cone.
        if (st.softLockTargetId != null) {
            var ent = player.serverLevel().getEntity(st.softLockTargetId);
            if (ent instanceof LivingEntity target && target.isAlive()) {
                double dx = target.getX() - player.getX();
                double dz = target.getZ() - player.getZ();
                if (dx * dx + dz * dz > 0.04) {
                    float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                    float diff = Mth.wrapDegrees(targetYaw - yaw);
                    float maxStep = Math.min(HitShapes.SOFT_LOCK_MAX_TURN_DEG - Math.abs(st.softLockAppliedDeg),
                            Math.max(4.0F, HitShapes.SOFT_LOCK_MAX_TURN_DEG / Math.max(1, st.windupTicks)));
                    if (maxStep > 0.0F) {
                        float step = Mth.clamp(diff, -maxStep, maxStep);
                        st.softLockAppliedDeg += step;
                        yaw += step;
                    }
                }
            }
        }
        st.attackYaw = yaw;
    }

    /** Moves whose pose is a jump (owner playtest 2026-12-14): the step also lifts the body off the ground. */
    private static final java.util.Set<PlayerAnim> LEAP_POSES = java.util.EnumSet.of(
            PlayerAnim.SWORD_LEAP_CLEAVE, PlayerAnim.SPEAR_SKEWER, PlayerAnim.DAGGER_POUNCE,
            PlayerAnim.MACE_LEAP_SLAM, PlayerAnim.TWIN_DIVE, PlayerAnim.HEAVY_METEOR);
    private static final double LEAP_LIFT = 0.48;
    /** Downward strikes whose blade ends in the ground in front of you. */
    private static final java.util.Set<PlayerAnim> OVERHEAD_POSES = java.util.EnumSet.of(
            PlayerAnim.SWORD_OVERHEAD, PlayerAnim.KATANA_OVERHEAD, PlayerAnim.SPEAR_OVERHEAD,
            PlayerAnim.SLAM, PlayerAnim.BLADE_WHEEL, PlayerAnim.CHOP_AVALANCHE, PlayerAnim.HEAVY_METEOR);

    private static void applyStepMotion(ServerPlayer player, State st, MoveDef move) {
        float rad = st.attackYaw * ((float) Math.PI / 180.0F);
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);
        Vec3 cur = player.getDeltaMovement();

        if (st.running && (player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly)) {
            double lunge = WeaponClassRules.runLunge(st.weaponClass);
            player.setDeltaMovement(cur.x * 0.65 + fwdX * lunge, cur.y, cur.z * 0.65 + fwdZ * lunge);
            player.hurtMarked = true;
            player.setSprinting(true);
            ModNetwork.sendToPlayer(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.SPRINT_KEEP.ordinal(), 0, 4));
            return;
        }

        double speed = move.step() * 0.42;
        double up = (move.leap() || LEAP_POSES.contains(move.pose())) && player.onGround() ? LEAP_LIFT : cur.y;
        player.setDeltaMovement(cur.x * 0.5 + fwdX * speed, up, cur.z * 0.5 + fwdZ * speed);
        player.hurtMarked = true;
    }

    /** The next blow of a move with several: everything in reach can be struck again. */
    private static void startBlow(ServerPlayer player, State st, MoveDef move, int blow) {
        SwingTracker.beginSwing(player.getUUID(), st.swingId);
        st.casterFeelSent = false;
        st.lastBlow = blow == move.hitTicks().size() - 1;
        if (blow > 0) {
            HitSounds.swing(player.serverLevel(), player.position().add(0, 1.0, 0), strikeClass(st.weaponClass, move), move,
                    st.lastBlow ? 0.6F : 0.2F, st.lastBlow ? 0.92F : 1.0F + blow * 0.03F);
        }
        if (st.lastBlow && move.shockRingRadius() > 0.0) shockRing(player, st, move);
    }

    private static void shockRing(ServerPlayer player, State st, MoveDef move) {
        spawnGroundSlamShockwave(player, st.attackYaw, HitShape.disc(move.shape().offset(), move.shockRingRadius()));
        applyShockRingStagger(player, st.attackYaw, move);
    }

    private static void onActiveStart(ServerPlayer player, State st, WeaponClass wc, MoveDef move) {
        ServerLevel level = player.serverLevel();
        float weight = Math.min(1.0F, st.windupTicks / 10.0F);
        HitSounds.swing(level, player.position().add(0, 1.0, 0), wc, move, weight, 1.0F);

        // The swing meets the world (owner playtest 2026-12-14): mow the grass it passes through, ring off a
        // wall it strikes before any enemy.
        double reach = WeaponClassRules.effectiveReach(player, wc);
        double nearest = Double.MAX_VALUE;
        for (LivingEntity t : HitShapes.findTargets(player, move.shape(), reach, st.attackYaw)) {
            nearest = Math.min(nearest, t.position().add(0, t.getBbHeight() * 0.5, 0).distanceTo(player.getEyePosition()) - t.getBbWidth() * 0.5);
        }
        if (!move.plunge()) {
            com.projectzero.combat.hit.SlashEnvironment.cutPlants(player, move.shape(), reach, st.attackYaw, wc);
            com.projectzero.combat.hit.SlashEnvironment.wallClang(player, move.shape(), reach, st.attackYaw, wc, nearest);
            if (OVERHEAD_POSES.contains(move.pose()) && player.onGround()) {
                // The blade finishes in the dirt: a small crack where its tip lands.
                float r = st.attackYaw * ((float) Math.PI / 180.0F);
                double d = Math.min(reach, 3.0) * 0.75;
                com.projectzero.combat.hit.SlashEnvironment.crackGround(player.serverLevel(),
                        player.getX() - Mth.sin(r) * d, player.getY() + 0.1, player.getZ() + Mth.cos(r) * d, 1.3);
            }
        }

        // Charged heavy overhead slam DISC shockwave (existing vanilla + Fx particles only).
        if (move.shape().kind() == HitShape.Kind.DISC && (st.charged || move.charged() || move.plunge())) {
            spawnGroundSlamShockwave(player, st.attackYaw, move.shape());
            if (move.shockRingRadius() > 0.0) applyShockRingStagger(player, st.attackYaw, move);
        } else if (move.shockRingRadius() > 0.0 && move.hitTicks().isEmpty()) {
            shockRing(player, st, move);
        }
    }

    private static void executePlungeSlamEffects(ServerPlayer player, State st) {
        if (st.activeMove != null) {
            spawnGroundSlamShockwave(player, st.attackYaw, st.activeMove.shape());
        }
    }

    private static void spawnGroundSlamShockwave(ServerPlayer player, float yaw, HitShape shape) {
        ServerLevel level = player.serverLevel();
        float rad = yaw * ((float) Math.PI / 180.0F);
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);
        double cx = player.getX() + fwdX * shape.offset();
        double cy = player.getY() + 0.12;
        double cz = player.getZ() + fwdZ * shape.offset();
        double r = Math.max(1.5, shape.resolvedRadius(3.5));

        int ringCount = 20;
        for (int i = 0; i < ringCount; i++) {
            double ang = (Math.PI * 2.0 * i) / ringCount;
            double dx = Math.cos(ang);
            double dz = Math.sin(ang);
            level.sendParticles(ParticleTypes.CLOUD,
                    cx + dx * (r * 0.45), cy, cz + dz * (r * 0.45),
                    0, dx * 0.22, 0.08, dz * 0.22, 1.0);
            if (i % 2 == 0) {
                level.sendParticles(Fx.spark(0xFFE0A0, 1.3F),
                        cx + dx * (r * 0.3), cy + 0.15, cz + dz * (r * 0.3),
                        0, dx * 0.35, 0.22, dz * 0.35, 1.0);
            }
        }
        level.playSound(null, cx, cy, cz, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.55F, 1.35F);
        HitJuice.groundImpact(player, new Vec3(cx, cy, cz), r * 3.0);
        com.projectzero.fx.GroundRipple.send(level, new Vec3(cx, cy, cz), Math.min(5.0, r * 1.3));
        com.projectzero.combat.hit.SlashEnvironment.crackGround(level, cx, cy, cz, r * 0.85);
    }

    private static void applyShockRingStagger(ServerPlayer player, float yaw, MoveDef move) {
        double r = Math.max(0.5, move.shockRingRadius());
        float rad = yaw * ((float) Math.PI / 180.0F);
        double cx = player.getX() - Mth.sin(rad) * move.shape().offset();
        double cz = player.getZ() + Mth.cos(rad) * move.shape().offset();
        double cy = player.getY() + 0.5;
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(
                cx - r, cy - 1.5, cz - r, cx + r, cy + 2.0, cz + r);
        for (LivingEntity t : player.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                e -> com.projectzero.combat.hit.HitShapes.isValidTarget(player, e))) {
            // same target rules as every melee hit: no own pets, summons, allies or PvP-off players
            double dx = t.getX() - cx;
            double dz = t.getZ() - cz;
            if (dx * dx + dz * dz > (r + t.getBbWidth() * 0.5) * (r + t.getBbWidth() * 0.5)) continue;
            PoiseService.damagePoise(t, move.poise(), player);
            if (!com.projectzero.combat.BossAffinity.isBoss(t)) {
                PoiseService.forceStagger(t, player, 20);
            }
        }
    }

    /**
     * Still the weapon the move began with? Only the item counts: each hit wears the weapon and may charge or spend
     * its data, and that must not read as a swap (it used to end the move and restart the combo on every hit).
     */
    public static boolean isSameWeapon(ItemStack started, ItemStack held) {
        return ItemStack.isSameItem(started, held);
    }

    /** The class a move lands as: gauntlet strikes hit with the gauntlet's reach and weight, not the held weapon's. */
    private static WeaponClass strikeClass(WeaponClass wc, MoveDef move) {
        return move.gauntlet() ? WeaponClass.GAUNTLET : wc;
    }

    /** True while a gauntlet strike of {@code player}'s is dealing its damage. */
    public static boolean isGauntletStrike(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        return st != null && st.gauntletStrike;
    }

    /** The stack whose blow is landing right now, or what {@code player} holds when no move is. Empty for gauntlets. */
    public static ItemStack strikeWeapon(ServerPlayer player) {
        State st = STATES.get(player.getUUID());
        return st != null && (st.gauntletStrike || !st.strikeWeapon.isEmpty()) ? st.strikeWeapon : player.getMainHandItem();
    }

    /** What {@code player} is hitting with right now: {@link WeaponClassRules#forPlayer}, or the gauntlet mid-strike. */
    public static @Nullable WeaponClass strikeClass(ServerPlayer player) {
        return isGauntletStrike(player) ? WeaponClass.GAUNTLET : WeaponClassRules.forPlayer(player);
    }

    private static void performActiveSweep(ServerPlayer player, State st, WeaponClass wc, MoveDef move) {
        double reach = WeaponClassRules.effectiveReach(player, wc);
        List<LivingEntity> targets = HitShapes.findTargets(player, move.shape(), reach, st.attackYaw);
        HitShapes.breakThings(player, move.shape(), reach, st.attackYaw);
        if (targets.isEmpty()) return;

        HitJuice.Weight maxWeight = null;
        for (LivingEntity target : targets) {
            if (!SwingTracker.markHit(player.getUUID(), st.swingId, target.getUUID())) {
                continue;
            }
            if (st.moveBashShield != null) {
                ShieldRules.markBashHit(target, player.serverLevel().getGameTime());
            }
            MeleeDamage.HitOutcome out;
            st.gauntletStrike = move.gauntlet();
            // The live stack, so its wear and stored charges stick. Same item as st.weapon: tickPlayer checked.
            // A gauntlet strike keeps the wielder's strength but none of the blade's edge: no enchantments, no wear.
            st.strikeWeapon = move.gauntlet() ? ItemStack.EMPTY
                    : move.hand() == MoveDef.Hand.OFF ? player.getOffhandItem() : player.getMainHandItem();
            try {
                out = MeleeDamage.applyHit(
                        player, target, HitShapes.struckPart(player, target, move.shape(), reach, st.attackYaw),
                        st.strikeWeapon, wc, st.lastBlow ? move : move.flurryHit(), 1.0F,
                        st.charged && st.lastBlow, move.plunge());
            } finally {
                st.gauntletStrike = false;
                st.strikeWeapon = ItemStack.EMPTY;
            }
            if (out.landed() || out.guarded()) {
                st.hitAny = true;
            }
            if (out.landed() && !out.guarded()) {
                if (!st.artFed && st.moveBashShield == null) {
                    st.artFed = true;
                    WeaponMasteryService.feedArt(player, wc, move);
                }
                if (!st.practiced && st.moveBashShield == null) {
                    st.practiced = WeaponMasteryService.practice(player, wc, move, target);
                }
                if (move.riposteWindow() > 0) {
                    ParryService.openRiposteWindow(player, target, move.riposteWindow(), false);
                }
                if (st.moveBashShield != null) {
                    HitSounds.hit(player.serverLevel(), null, target.position().add(0, 1.0, 0), Strike.BLUNT,
                            Surface.ofGuard(player), HitJuice.Weight.LIGHT, SoundSource.PLAYERS, 0.9F, 1.0F);
                }
                if (maxWeight == null || out.weight().ordinal() > maxWeight.ordinal()) {
                    maxWeight = out.weight();
                }
            }
        }

        if (maxWeight != null) {
            st.hitstopTicks = Math.max(st.hitstopTicks, maxWeight.stop);
            if (!st.casterFeelSent) {
                st.casterFeelSent = true;
                HitJuice.casterFeel(player, maxWeight);
            }
        }
    }

    private static void finishShieldBash(ServerPlayer player, ShieldKind kind, long now) {
        if (ShieldRules.activeShieldKind(player) != kind) return;
        ShieldRules.Stats bs = ShieldRules.stats(kind);
        ShieldRules.startBashCooldown(player, kind, now);
        List<LivingEntity> targets = HitShapes.findTargets(player, HitShape.arc(0.0, 2.7, 100.0, 1.4), 2.7, player.getYRot());
        if (targets.isEmpty()) {
            HitSounds.swing(player.serverLevel(), player.position().add(0, 1.0, 0), WeaponClass.MACE, null, 0.3F, 1.0F);
            return;
        }
        LivingEntity target = targets.get(0);
        ShieldRules.markBashHit(target, now);
        target.hurt(player.serverLevel().damageSources().playerAttack(player), bs.bashDamage());
        target.knockback(bs.bashKnockback(), player.getX() - target.getX(), player.getZ() - target.getZ());
        PoiseService.damagePoise(target, bs.bashPoiseDamage(), player);
        HitSounds.hit(player.serverLevel(), null, target.position().add(0, 1.0, 0), Strike.BLUNT, Surface.ofGuard(player),
                HitJuice.Weight.HEAVY, SoundSource.PLAYERS, 0.9F, 1.0F);
        ModNetwork.sendToTrackingEntity(target, new SkillVisualPacket(target.getId(),
                ClientSkillVisuals.Kind.HIT_FLASH.ordinal(), 0xFFFFFF, 3));
        ModNetwork.sendToPlayer(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, 3));
    }

    private static void clearActiveMove(ServerPlayer player, State st, boolean broadcastCancel) {
        st.activeMove = null;
        st.weaponClass = null;
        st.weapon = ItemStack.EMPTY;
        st.plungePending = false;
        st.hitstopTicks = 0;
        st.moveBashShield = null;
        SwingTracker.clear(player.getUUID());
        if (broadcastCancel) {
            ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.ANIM_CANCEL.ordinal(), 0, 1));
        }
    }

    private static void reject(ServerPlayer player) {
        ModNetwork.sendToPlayer(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM_CANCEL.ordinal(), 0, 1));
    }

    public static void clear(UUID playerId) {
        STATES.remove(playerId);
        SwingTracker.clear(playerId);
    }

    public static void clearAll() {
        STATES.clear();
        SwingTracker.clearAll();
        HitstopService.clearAll();
        MeleeDamage.clearAll();
    }
}
