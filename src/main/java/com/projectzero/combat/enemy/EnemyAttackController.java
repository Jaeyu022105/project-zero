package com.projectzero.combat.enemy;

import com.projectzero.ProjectZero;
import com.projectzero.combat.ParryableAttack;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.glyph.EnemyGlyphs;
import com.projectzero.wave.WaveAnimated;
import com.projectzero.wave.base.WaveHostile;
import com.projectzero.combat.sound.HitSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-authoritative five-phase enemy attack state machine (DESIGN-DOCUMENT.md §10, game-feel §1).
 * Supports melee cone/ring strikes and ranged projectile volleys with aim-lock at SIGNAL,
 * shared per-target attack tokens, knockback on hit, and mob behaviour hooks.
 */
public final class EnemyAttackController {
    private final Mob mob;
    private final EnemyAttackMob owner;

    private @Nullable EnemyAttack currentAttack;
    private EnemyAttackPhase phase = EnemyAttackPhase.IDLE;
    private int phaseTick = 0;
    private int phaseDuration = 0;
    private float lockedYaw = 0.0F;
    private @Nullable Vec3 lockedTargetPos;
    private boolean firedProjectileThisStrike = false;
    /** The blow of this strike still has to reach the ground (§40). */
    private boolean rippleDue = false;
    private boolean leftGround = false;

    private final Set<UUID> hitThisStrike = new HashSet<>();
    private boolean hitAnythingThisStrike = false;
    private final Map<String, Long> cooldowns = new HashMap<>();

    private @Nullable String lastAttackId;
    private int consecutiveSameCount = 0;
    private @Nullable String forcedAttackId;

    private long idleReadyTick = 0L;
    /** Until when it only stares at what it has just noticed, and when it last had someone to fight. */
    private long noticingUntil = 0L;
    private long lastHunted = -1000L;
    private int transitionTicks = 0;

    public EnemyAttackController(Mob mob, EnemyAttackMob owner) {
        this.mob = mob;
        this.owner = owner;
    }

    public EnemyAttackPhase phase() {
        return phase;
    }

    public @Nullable EnemyAttack currentAttack() {
        return currentAttack;
    }

    public int phaseTick() {
        return phaseTick;
    }

    public boolean isIdle() {
        return phase == EnemyAttackPhase.IDLE;
    }

    /** It has just seen its prey: it stops, lifts its head and stares before it comes. */
    public boolean isNoticing() {
        return mob.level().getGameTime() < noticingUntil;
    }

    public boolean isAttacking() {
        return phase.isActiveAttack();
    }

    public boolean hitAnythingThisStrike() {
        return hitAnythingThisStrike;
    }

    public void forceNextAttack(String attackId) {
        this.forcedAttackId = attackId;
    }

    /** Starts {@code attackId} immediately if idle and off cooldown (used by player-ridden mounts). */
    public boolean tryStartAttack(String attackId) {
        if (mob.level().isClientSide() || !mob.isAlive() || phase != EnemyAttackPhase.IDLE) return false;
        long now = mob.level().getGameTime();
        if (now < cooldowns.getOrDefault(attackId, 0L)) return false;
        EnemyAttack atk = EnemyAttackRegistry.get(owner.enemyMobKey(), attackId);
        if (atk == null) return false;
        startAttack(atk, mob.getTarget(), false);
        return true;
    }

    /** Remaining cooldown ticks for {@code attackId}, or 0 if ready. */
    public long cooldownRemaining(String attackId) {
        long ready = cooldowns.getOrDefault(attackId, 0L);
        return Math.max(0L, ready - mob.level().getGameTime());
    }

    /** Enters a non-combat transition state (e.g. boss phase 2 roar or channel) for {@code ticks} ticks. */
    public void startTransition(int ticks) {
        com.projectzero.magic.EnemyCasting.interrupted(mob);
        EnemyGlyphs.interrupted(mob, owner, currentAttack, phase);
        ParryableAttack.clear(mob);
        EnemyAttackTokens.release(mob);
        currentAttack = null;
        lockedTargetPos = null;
        phase = EnemyAttackPhase.TRANSITION;
        phaseTick = 0;
        phaseDuration = Math.max(1, ticks);
        transitionTicks = phaseDuration;
        mob.getNavigation().stop();
        sync();
        EnemyAttackEvents.broadcastDebug(mob, owner.debugLabel() + ": TRANSITION " + phaseDuration + "t");
    }

    /** Stops the active attack and returns to IDLE while preserving attack cooldowns and history. */
    public void cancelCurrentAttack() {
        com.projectzero.magic.EnemyCasting.interrupted(mob);
        EnemyGlyphs.interrupted(mob, owner, currentAttack, phase);
        ParryableAttack.clear(mob);
        EnemyAttackTokens.release(mob);
        currentAttack = null;
        lockedTargetPos = null;
        phase = EnemyAttackPhase.IDLE;
        phaseTick = 0;
        phaseDuration = 0;
        hitThisStrike.clear();
        hitAnythingThisStrike = false;
        firedProjectileThisStrike = false;
        sync();
    }

    /** Applies a cooldown to {@code attackId} without waiting for RECOVER (used by maneuver-driven attacks). */
    public void putCooldown(String attackId, int ticks) {
        if (attackId == null || ticks <= 0) return;
        cooldowns.put(attackId, mob.level().getGameTime() + ticks);
    }

    /** Resets all combat state back to idle (used when a dungeon boss resets). */
    public void reset() {
        com.projectzero.magic.EnemyCasting.interrupted(mob);
        EnemyGlyphs.interrupted(mob, owner, currentAttack, phase);
        ParryableAttack.clear(mob);
        EnemyAttackTokens.release(mob);
        currentAttack = null;
        lockedTargetPos = null;
        phase = EnemyAttackPhase.IDLE;
        phaseTick = 0;
        phaseDuration = 0;
        transitionTicks = 0;
        forcedAttackId = null;
        lastAttackId = null;
        consecutiveSameCount = 0;
        cooldowns.clear();
        hitThisStrike.clear();
        hitAnythingThisStrike = false;
        firedProjectileThisStrike = false;
        idleReadyTick = 0L;
        sync();
    }

    /** Must be called every server tick from the owning mob's {@code aiStep()}. */
    public void tick() {
        if (mob.level().isClientSide() || !mob.isAlive()) return;
        long now = mob.level().getGameTime();
        watch(now);

        // 1. Stagger always interrupts active attacks (not boss phase transitions).
        if (phase != EnemyAttackPhase.TRANSITION && PoiseService.isStaggered(mob)) {
            if (phase != EnemyAttackPhase.STAGGER) {
                enterStagger();
            } else {
                phaseTick++;
                mob.getNavigation().stop();
                sync();
            }
            return;
        }
        if (phase == EnemyAttackPhase.STAGGER) {
            enterIdle(now);
            return;
        }

        // 2. Boss phase transition / channel.
        if (phase == EnemyAttackPhase.TRANSITION) {
            mob.getNavigation().stop();
            phaseTick++;
            transitionTicks--;
            sync();
            if (transitionTicks <= 0) {
                enterIdle(now);
                owner.onTransitionComplete();
            }
            return;
        }

        // 3. Idle: run idle behaviour hook, then check for a forced or eligible attack.
        if (phase == EnemyAttackPhase.IDLE) {
            LivingEntity target = mob.getTarget();
            owner.tickIdleBehaviour(target);

            if (forcedAttackId != null) {
                EnemyAttack forced = EnemyAttackRegistry.get(owner.enemyMobKey(), forcedAttackId);
                forcedAttackId = null;
                if (forced != null) {
                    startAttack(forced, target, false);
                    return;
                }
            }
            if (target != null && target.isAlive() && now >= idleReadyTick && owner.canStartAttack(target)) {
                double dist = mob.distanceTo(target);
                EnemyAttack chosen = pickAttack(target, dist, now);
                if (chosen != null) {
                    int cost = owner.attackTokenCost(chosen);
                    if (EnemyAttackTokens.tryAcquire(mob, target, chosen.isProjectile() || chosen.isSpell(), cost, now)) {
                        startAttack(chosen, target, false);
                        return;
                    }
                }
            }
            sync();
            return;
        }

        // 4. Active five-phase attack progression.
        EnemyAttack atk = currentAttack;
        if (atk == null) {
            enterIdle(now);
            return;
        }

        mob.getNavigation().stop();

        switch (phase) {
            case WINDUP -> {
                LivingEntity target = mob.getTarget();
                if (target != null && target.isAlive()) {
                    trackTargetYaw(target);
                }
                phaseTick++;
                if (phaseTick >= phaseDuration) {
                    lockedYaw = mob.getYRot();
                    lockedTargetPos = target != null && target.isAlive()
                            ? new Vec3(target.getX(), target.getY(0.6), target.getZ())
                            : null;
                    enterPhase(atk, EnemyAttackPhase.SIGNAL);
                } else {
                    sync();
                }
            }
            case SIGNAL -> {
                applyLockedYaw();
                phaseTick++;
                if (phaseTick >= phaseDuration) {
                    enterPhase(atk, EnemyAttackPhase.STRIKE);
                    applyStrikeLunge(atk);
                } else {
                    sync();
                }
            }
            case STRIKE -> {
                applyLockedYaw();
                if (atk.isProjectile()) {
                    if (!firedProjectileThisStrike) {
                        firedProjectileThisStrike = true;
                        fireProjectiles(atk);
                    }
                } else {
                    performStrikeHitCheck(atk);
                }
                tickRipple(atk);
                // A clean parry that breaks poise will stagger the mob mid-strike.
                if (PoiseService.isStaggered(mob)) {
                    enterStagger();
                    return;
                }
                phaseTick++;
                if (phaseTick >= phaseDuration) {
                    enterPhase(atk, EnemyAttackPhase.END_POSE);
                } else {
                    sync();
                }
            }
            case END_POSE -> {
                applyLockedYaw();
                phaseTick++;
                if (phaseTick >= phaseDuration) {
                    if (atk.hasChain()) {
                        EnemyAttack next = EnemyAttackRegistry.get(owner.enemyMobKey(), atk.chain());
                        LivingEntity target = mob.getTarget();
                        if (next != null && (target == null || target.isAlive())) {
                            startAttack(next, target, true);
                            return;
                        }
                    }
                    enterPhase(atk, EnemyAttackPhase.RECOVER);
                } else {
                    sync();
                }
            }
            case RECOVER -> {
                applyLockedYaw();
                phaseTick++;
                if (phaseTick >= phaseDuration) {
                    cooldowns.put(atk.id(), now + atk.cooldown());
                    idleReadyTick = now + EnemyAttackRules.POST_ATTACK_IDLE_TICKS;
                    enterIdle(now);
                } else {
                    sync();
                }
            }
            default -> enterIdle(now);
        }
    }

    /** Keeps the hunting stance in step with the target, and gives a fresh sighting its moment (§17g). */
    private void watch(long now) {
        LivingEntity target = mob.getTarget();
        boolean hunting = target != null && target.isAlive();
        if (mob.isAggressive() != hunting) mob.setAggressive(hunting);
        if (!hunting) return;
        boolean fresh = now - lastHunted > 200L;
        lastHunted = now;
        if (!fresh || phase != EnemyAttackPhase.IDLE || forcedAttackId != null || mob.isVehicle() || mob.isPassenger()) return;
        if (mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return;
        // someone who hit it, or stands right in front of it, gets no pause
        if (mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 60) return;
        if (mob.distanceTo(target) < 5.0 + mob.getBbWidth() * 0.5) return;
        int stare = EnemyAttackRules.NOTICE_TICKS + mob.getRandom().nextInt(EnemyAttackRules.NOTICE_SPREAD);
        noticingUntil = now + stare;
        idleReadyTick = Math.max(idleReadyTick, noticingUntil);
        if (mob instanceof WaveHostile wave && wave.waveAction() == WaveAnimated.ACT_NONE) wave.playAction(WaveAnimated.ACT_ALERT, stare);
    }

    private void startAttack(EnemyAttack atk, @Nullable LivingEntity target, boolean isChain) {
        currentAttack = atk;
        hitThisStrike.clear();
        hitAnythingThisStrike = false;
        firedProjectileThisStrike = false;
        lockedTargetPos = null;

        if (!isChain) {
            if (atk.id().equals(lastAttackId)) {
                consecutiveSameCount++;
            } else {
                lastAttackId = atk.id();
                consecutiveSameCount = 1;
            }
        }

        if (target != null && target.isAlive()) {
            trackTargetYaw(target);
        }
        lockedYaw = mob.getYRot();

        int windupDur = atk.durationOf(EnemyAttackPhase.WINDUP, owner.windupAdjustment(atk));
        if (!atk.parryable()) {
            ParryableAttack.markUnparryable(mob, windupDur + atk.signal() + atk.strike() + 2);
        } else {
            ParryableAttack.clear(mob);
        }

        mob.getNavigation().stop();
        enterPhase(atk, EnemyAttackPhase.WINDUP);
    }

    private void enterPhase(EnemyAttack atk, EnemyAttackPhase nextPhase) {
        phase = nextPhase;
        phaseTick = 0;
        phaseDuration = atk.durationOf(nextPhase, owner.windupAdjustment(atk));
        if (nextPhase == EnemyAttackPhase.STRIKE) {
            hitThisStrike.clear();
            hitAnythingThisStrike = false;
            firedProjectileThisStrike = false;
            rippleDue = atk.ripple() > 0.0;
            leftGround = !mob.onGround();
        }
        sync();
        playPhaseSound(atk, nextPhase);
        com.projectzero.magic.EnemyCasting.onPhase(mob, atk, nextPhase);
        EnemyGlyphs.onPhase(mob, owner, atk, nextPhase, phaseDuration);
        owner.onAttackPhaseStart(atk, nextPhase);
        EnemyAttackEvents.broadcastDebug(mob,
                owner.debugLabel() + ": " + atk.id() + " " + nextPhase.name() + " " + phaseDuration + "t");
    }

    private void enterStagger() {
        com.projectzero.magic.EnemyCasting.interrupted(mob);
        EnemyGlyphs.interrupted(mob, owner, currentAttack, phase);
        ParryableAttack.clear(mob);
        EnemyAttackTokens.release(mob);
        currentAttack = null;
        lockedTargetPos = null;
        phase = EnemyAttackPhase.STAGGER;
        phaseTick = 0;
        phaseDuration = (int) Math.max(1L, PoiseService.staggerTicksRemaining(mob));
        mob.getNavigation().stop();
        sync();
        EnemyAttackEvents.broadcastDebug(mob, owner.debugLabel() + ": STAGGER " + phaseDuration + "t");
    }

    private void enterIdle(long now) {
        com.projectzero.magic.EnemyCasting.interrupted(mob);
        EnemyGlyphs.interrupted(mob, owner, currentAttack, phase);
        ParryableAttack.clear(mob);
        EnemyAttackTokens.release(mob);
        currentAttack = null;
        lockedTargetPos = null;
        phase = EnemyAttackPhase.IDLE;
        phaseTick = 0;
        phaseDuration = 0;
        sync();
    }

    private void sync() {
        owner.setSyncedAttackId(currentAttack != null ? currentAttack.id() : "");
        owner.setSyncedAttackPhase(phase);
        owner.setSyncedPhaseTick(phaseTick);
    }

    private void trackTargetYaw(LivingEntity target) {
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        if (dx * dx + dz * dz < 1.0E-5) return;
        float desired = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float next = Mth.approachDegrees(mob.getYRot(), desired, EnemyAttackRules.WINDUP_TURN_RATE_DEG);
        mob.setYRot(next);
        mob.yBodyRot = next;
        mob.yHeadRot = next;
    }

    /**
     * Sends the ground rolling away from a blow that lands on it. Short strikes land as they start; a leap lands when
     * its feet touch down again, or at the latest when the strike runs out.
     */
    private void tickRipple(EnemyAttack atk) {
        if (!rippleDue || !(mob.level() instanceof ServerLevel level)) return;
        if (!mob.onGround()) leftGround = true;
        boolean last = phaseTick + 1 >= phaseDuration;
        if (phaseDuration > SHORT_STRIKE_TICKS && !last && !(leftGround && mob.onGround())) return;
        rippleDue = false;
        Vec3 at = mob.position();
        if (!atk.isArea()) {
            float rad = lockedYaw * Mth.DEG_TO_RAD;
            double out = atk.reach() * 0.6;
            at = at.add(-Mth.sin(rad) * out, 0.0, Mth.cos(rad) * out);
        }
        com.projectzero.fx.GroundRipple.send(level, at, atk.ripple());
    }

    private static final int SHORT_STRIKE_TICKS = 6;

    private void applyLockedYaw() {
        if (!owner.lockFacingDuringAttack()) return;
        mob.setYRot(lockedYaw);
        mob.yBodyRot = lockedYaw;
        mob.yHeadRot = lockedYaw;
    }

    private void applyStrikeLunge(EnemyAttack atk) {
        if (atk.lunge() <= 0.0 || !owner.applyLungeDuringAttack(atk)) return;
        float rad = lockedYaw * ((float) Math.PI / 180.0F);
        double vx = -Mth.sin(rad) * atk.lunge();
        double vz = Mth.cos(rad) * atk.lunge();
        Vec3 cur = mob.getDeltaMovement();
        mob.setDeltaMovement(vx, Math.max(cur.y, 0.05), vz);
        mob.hasImpulse = true;
    }

    /** Fires {@code spec.count()} projectiles toward the position locked at SIGNAL start. */
    private void fireProjectiles(EnemyAttack atk) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        EnemyAttack.ProjectileSpec spec = atk.projectile();
        if (spec == null) return;

        Vec3 customOrigin = owner.customProjectileOrigin(atk);
        Vec3 origin = customOrigin != null ? customOrigin : new Vec3(mob.getX(), mob.getEyeY() - 0.15, mob.getZ());
        Vec3 customAim = owner.customAimDirection(atk);
        Vec3 aimDir;
        if (customAim != null && customAim.lengthSqr() > 1.0E-5) {
            aimDir = customAim;
        } else if (lockedTargetPos != null) {
            Vec3 delta = lockedTargetPos.subtract(origin);
            double horiz = Math.hypot(delta.x, delta.z);
            double arcLift = spec.gravity() ? horiz * 0.14 : 0.0;
            aimDir = new Vec3(delta.x, delta.y + arcLift, delta.z);
        } else {
            float rad = lockedYaw * ((float) Math.PI / 180.0F);
            aimDir = new Vec3(-Mth.sin(rad), 0.05, Mth.cos(rad));
        }
        if (aimDir.lengthSqr() < 1.0E-5) {
            aimDir = new Vec3(0.0, 0.0, 1.0);
        }

        double baseDmg = mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float finalDmg = (float) Math.max(0.5, baseDmg * atk.damage());
        int count = spec.count();
        float spreadRad = spec.spread() * ((float) Math.PI / 180.0F);
        float startAngle = count > 1 ? -spreadRad * (count - 1) * 0.5F : 0.0F;

        for (int i = 0; i < count; i++) {
            float angle = startAngle + i * spreadRad;
            Vec3 shotDir = angle == 0.0F ? aimDir : aimDir.yRot(angle);
            Projectile proj = createProjectile(level, spec, finalDmg, atk.parryable(), atk.knockback());
            if (proj == null) continue;
            proj.setPos(origin.x, origin.y, origin.z);
            proj.setNoGravity(!spec.gravity());
            proj.shoot(shotDir.x, shotDir.y, shotDir.z, spec.speed(), spec.inaccuracy());
            level.addFreshEntity(proj);
        }
    }

    private @Nullable Projectile createProjectile(ServerLevel level, EnemyAttack.ProjectileSpec spec,
                                                  float damage, boolean parryable, double knockback) {
        if (ProjectZero.id("sling_stone").equals(spec.entity())) {
            return new SlingStoneEntity(level, mob, damage, parryable, knockback);
        }
        if (ProjectZero.id("poison_seed").equals(spec.entity())) {
            return new com.projectzero.mobs.plant.PoisonSeedEntity(level, mob, damage, parryable, knockback);
        }
        if (ProjectZero.id("brine_spit").equals(spec.entity())) {
            return new com.projectzero.mobs.scalekin.BrineSpitEntity(level, mob, damage, parryable);
        }
        if (ProjectZero.id("web_snare").equals(spec.entity())) {
            return new com.projectzero.mobs.beast.WebSnareEntity(level, mob, damage, parryable);
        }
        if (ProjectZero.id("root_boulder").equals(spec.entity())) {
            return new com.projectzero.mobs.rootwalker.RootBoulderEntity(level, mob, damage, parryable, knockback);
        }
        if (ProjectZero.id("dusk_bolt").equals(spec.entity())) {
            boolean curse = mob instanceof com.projectzero.mobs.duskborn.HexweaverEntity;
            return new com.projectzero.mobs.duskborn.DuskBoltEntity(level, mob, damage, parryable, knockback, curse);
        }
        if (ProjectZero.id("wyvern_bolt").equals(spec.entity())) {
            return new com.projectzero.mobs.wyvern.WyvernBoltEntity(level, mob, damage, parryable, knockback);
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(spec.entity());
        Entity created = type.create(level);
        if (created instanceof Projectile proj) {
            proj.setOwner(mob);
            return proj;
        }
        return new SlingStoneEntity(level, mob, damage, parryable, knockback);
    }

    private void performStrikeHitCheck(EnemyAttack atk) {
        if (!(mob.level() instanceof ServerLevel level)) return;

        double reach = atk.reach();
        AABB box = mob.getBoundingBox().inflate(reach + 1.0, Math.max(EnemyAttackRules.HITBOX_VERTICAL_MARGIN,
                owner.verticalReach(atk) + 0.3), reach + 1.0);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box, e ->
                e != mob && e.isAlive() && !e.isSpectator() && isValidVictim(e));

        float facingYaw = owner.lockFacingDuringAttack() ? lockedYaw : mob.getYRot();
        float rad = facingYaw * ((float) Math.PI / 180.0F);
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);
        if (owner.invertAttackFacing(atk)) {
            fwdX = -fwdX;
            fwdZ = -fwdZ;
        }
        double cosHalfArc = atk.isArea() ? -2.0 : Math.cos(Math.toRadians(atk.arc() * 0.5));

        double baseDmg = mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float finalDmg = atk.damage() <= 0.0 ? 0.0F : (float) Math.max(0.5, baseDmg * atk.damage());

        for (LivingEntity target : candidates) {
            if (hitThisStrike.contains(target.getUUID())) continue;

            // Ground-only attacks miss airborne targets (jumping beats them).
            if (atk.groundOnly() && !target.onGround()) continue;

            double dx = target.getX() - mob.getX();
            double dz = target.getZ() - mob.getZ();
            double horizDist = Math.hypot(dx, dz);
            double effectiveReach = reach + target.getBbWidth() * 0.5;
            if (horizDist > effectiveReach) continue;

            // Vertical overlap check.
            double vertical = owner.verticalReach(atk);
            double mobMinY = mob.getY() - vertical;
            double mobMaxY = mob.getY() + mob.getBbHeight() + vertical;
            if (target.getY() > mobMaxY || (target.getY() + target.getBbHeight()) < mobMinY) continue;

            if (!atk.isArea() && horizDist > 0.25) {
                double dot = (dx * fwdX + dz * fwdZ) / horizDist;
                if (dot < cosHalfArc) continue;
            }

            // Task 6 point 3: mobs respect player dodge roll i-frames during strike active frames.
            if (target instanceof net.minecraft.server.level.ServerPlayer sp
                    && com.projectzero.combat.dodge.DodgeService.isInvulnerable(sp)) {
                continue;
            }

            hitThisStrike.add(target.getUUID());
            boolean landed;
            if (finalDmg > 0.0F) {
                HitSounds.begin(mob, atk);
                try {
                    landed = target.hurt(mob.damageSources().mobAttack(mob), finalDmg);
                } finally {
                    HitSounds.end();
                }
            } else {
                // Zero-damage utility/debuff attacks (e.g. Hexer curse) still resolve hit callback.
                landed = true;
            }
            if (landed) {
                hitAnythingThisStrike = true;
                if (finalDmg > 0.0F && atk.knockback() > 0.0) {
                    target.knockback(atk.knockback(), mob.getX() - target.getX(), mob.getZ() - target.getZ());
                }
                // Plain blows were heard inside hurt(), as this weapon on that armour. Only special impacts play here.
                if (finalDmg <= 0.0F || HitSounds.hasOwnImpact(atk)) {
                    playSoundAt(level, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                            atk.sounds().impact(), 1.0F, 1.0F);
                }
                owner.onAttackHit(atk, target);
            }
        }
    }

    private boolean isValidVictim(LivingEntity candidate) {
        // The Umbral Monarch's shades hit monsters and never their own side; monsters hit shades back (§9g).
        if (com.projectzero.den.shade.Shades.is(mob)) return !com.projectzero.den.shade.Shades.sameSide(mob, candidate);
        if (com.projectzero.den.shade.Shades.is(candidate)) return true;
        boolean defaultValid;
        if (candidate instanceof Player p) {
            defaultValid = !p.isCreative() && !p.isSpectator();
        } else {
            defaultValid = candidate == mob.getTarget();
        }
        return owner.isValidAttackVictim(candidate, defaultValid);
    }

    private @Nullable EnemyAttack pickAttack(LivingEntity target, double dist, long now) {
        List<EnemyAttack> all = EnemyAttackRegistry.attacksFor(owner.enemyMobKey());
        if (all.isEmpty()) return null;

        int bossPhase = owner.bossPhase();
        List<EnemyAttack> eligible = new ArrayList<>();
        List<EnemyAttack> fallbackSame = new ArrayList<>();

        for (EnemyAttack atk : all) {
            if (atk.weight() <= 0) continue;
            if (atk.minPhase() > bossPhase) continue;
            if (dist < atk.minRange() || dist > atk.maxRange()) continue;
            long ready = cooldowns.getOrDefault(atk.id(), 0L);
            if (now < ready) continue;
            if (!owner.canPickAttack(atk, target)) continue;

            if (atk.id().equals(lastAttackId) && consecutiveSameCount >= EnemyAttackRules.MAX_CONSECUTIVE_SAME_ATTACK) {
                fallbackSame.add(atk);
            } else {
                eligible.add(atk);
            }
        }

        List<EnemyAttack> pool = !eligible.isEmpty() ? eligible : fallbackSame;
        if (pool.isEmpty()) return null;

        int totalWeight = 0;
        for (EnemyAttack atk : pool) totalWeight += atk.weight();
        int roll = mob.getRandom().nextInt(totalWeight);
        int acc = 0;
        for (EnemyAttack atk : pool) {
            acc += atk.weight();
            if (roll < acc) return atk;
        }
        return pool.get(pool.size() - 1);
    }

    private void playPhaseSound(EnemyAttack atk, EnemyAttackPhase p) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        ResourceLocation soundId = switch (p) {
            case WINDUP -> atk.sounds().windup();
            case SIGNAL -> atk.sounds().signal();
            case STRIKE -> atk.sounds().strike();
            default -> null;
        };
        playSoundAt(level, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), soundId, 0.9F, 1.0F);
    }

    private static void playSoundAt(ServerLevel level, double x, double y, double z,
                                    @Nullable ResourceLocation soundId, float volume, float pitch) {
        if (soundId == null) return;
        SoundEvent se = BuiltInRegistries.SOUND_EVENT.get(soundId);
        if (se != null) {
            level.playSound(null, x, y, z, se, SoundSource.HOSTILE, volume, pitch);
        }
    }
}
