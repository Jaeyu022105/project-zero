package com.projectzero.mobs.drake;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.drake.climb.ClimbMoveControl;
import com.projectzero.mobs.drake.climb.ClimbNavigation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 1. Gloomhollow Wyvern (cave wyvern, Rank B, 2.2 x 1.6, HP 120, DESIGN-DOCUMENT.md §26d).
 *
 * <p>Clings to walls and roosts upside down on cave ceilings via {@link ClimbMoveControl} +
 * {@link ClimbNavigation}. Wakes when a player passes within 16 blocks or makes combat/sprint noise
 * within 24 blocks, hates direct daylight, and ambushes from above with an unparryable
 * {@code drop_attack}, {@code wing_rake}, and {@code blinding_shriek}.
 */
public class GloomhollowWyvernEntity extends AbstractWyrmEntity {
    private final ClimbNavigation climbNav;
    private final ClimbMoveControl climbControl;
    private int shriekCooldownTicks = 0;
    private boolean dropAttackAirborne = false;
    private int roostSearchCooldown = 20;

    public GloomhollowWyvernEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.GLOOMHOLLOW_WYVERN);
        this.climbNav = new ClimbNavigation(this);
        this.climbControl = new ClimbMoveControl(this, this.climbNav);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        // Immediately look for a cave ceiling to roost on when spawning naturally underground.
        if (spawnType != MobSpawnType.COMMAND && level instanceof ServerLevel) {
            BlockPos roost = climbControl.findNearbyCeilingRoost(6, 12);
            if (roost != null) {
                this.setPos(roost.getX() + 0.5, roost.getY() + 0.1, roost.getZ() + 0.5);
                this.surfaceFrame.attach(roost.above(), net.minecraft.core.Direction.UP);
                this.setMoveState(WyrmKind.MoveState.PERCHED);
                this.syncSurfaceFrame();
            }
        }
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;

        if (shriekCooldownTicks > 0) shriekCooldownTicks--;
        if (this.isVehicle()) return;
        if (runTamedCompanion()) return;

        boolean roosting = (this.getTarget() == null || !this.getTarget().isAlive())
                && this.surfaceFrame.isOnCeiling();
        climbControl.tickServer(roosting);

        // Drop-attack landing shockwave.
        if (dropAttackAirborne && (this.onGround() || this.verticalCollision || this.isInWater())) {
            dropAttackAirborne = false;
            deliverDropSlam();
        }

        // Hates sunlight: if dragged into open daylight, drop aggro and flee underground.
        if (this.level().isDay() && this.level().canSeeSky(this.blockPosition())) {
            LivingEntity tgt = this.getTarget();
            if (tgt != null && this.distanceToSqr(tgt) > 100.0) {
                this.setTarget(null);
            }
            if (this.tickCount % 20 == 0 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.9, this.getZ(),
                        4, 0.5, 0.3, 0.5, 0.02);
            }
            BlockPos shade = findDarkerSpot();
            if (shade != null) {
                this.getNavigation().moveTo(shade.getX() + 0.5, shade.getY(), shade.getZ() + 0.5, 1.25);
            }
            return;
        }

        // Roosting & wake logic when idle without a target.
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            Player wake = findWakeTriggerPlayer();
            if (wake != null) {
                this.setTarget(wake);
                if (this.moveState() == WyrmKind.MoveState.PERCHED) {
                    this.level().playSound(null, this.blockPosition(), SoundEvents.PHANTOM_BITE,
                            SoundSource.HOSTILE, 1.0F, 0.65F);
                }
            } else if (!surfaceFrame.isAttached()) {
                if (--roostSearchCooldown <= 0) {
                    roostSearchCooldown = 60;
                    BlockPos roost = climbControl.findNearbyCeilingRoost(7, 12);
                    if (roost != null && !climbNav.moveToSurface(roost, 1.0)) {
                        this.getNavigation().moveTo(roost.getX() + 0.5, roost.getY(), roost.getZ() + 0.5, 1.0);
                    }
                }
            }
        }
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return;
        double distSq = this.distanceToSqr(target);
        // When clinging to ceiling/wall above target and within drop range, hold briefly so drop_attack picks.
        if (surfaceFrame.isAttached() && this.getY() > target.getY() + 2.0 && distSq <= 64.0) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            return;
        }
        if (distSq > 9.0) {
            if (!climbNav.moveToSurface(target.blockPosition(), 1.15)) {
                this.getNavigation().moveTo(target, 1.15);
            }
        }
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("drop_attack".equals(attack.id())) {
            return surfaceFrame.isAttached() && this.getY() > target.getY() + 1.5;
        }
        if ("blinding_shriek".equals(attack.id())) {
            return shriekCooldownTicks <= 0;
        }
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        LivingEntity target = this.getTarget();

        if ("drop_attack".equals(attack.id())) {
            if (phase == EnemyAttackPhase.WINDUP) {
                // Loud hiss + claws shuffling on ceiling/wall as the 10-tick tell.
                sl.playSound(null, this.blockPosition(), SoundEvents.PHANTOM_AMBIENT,
                        SoundSource.HOSTILE, 1.2F, 0.55F);
                sl.playSound(null, this.blockPosition(), SoundEvents.SILVERFISH_STEP,
                        SoundSource.HOSTILE, 1.0F, 0.65F);
                sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.8, this.getZ(),
                        10, 0.6, 0.3, 0.6, 0.03);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                climbControl.release(20);
                dropAttackAirborne = true;
                if (target != null) {
                    Vec3 to = target.position().subtract(this.position());
                    Vec3 horiz = new Vec3(to.x, 0.0, to.z);
                    double len = horiz.length();
                    if (len > 0.1) horiz = horiz.scale(Math.min(1.0, len / 6.0) / len * 0.65);
                    this.setDeltaMovement(horiz.x, -0.85, horiz.z);
                } else {
                    this.setDeltaMovement(0.0, -0.85, 0.0);
                }
            }
        } else if ("blinding_shriek".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            shriekCooldownTicks = WyrmRules.GLOOMHOLLOW_SHRIEK_COOLDOWN;
            deliverBlindingShriek(sl);
        }
    }

    private void deliverDropSlam() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        sl.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_STUNNED,
                SoundSource.HOSTILE, 1.1F, 0.7F);
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.2, this.getZ(),
                18, 1.2, 0.2, 1.2, 0.05);
        AABB box = this.getBoundingBox().inflate(WyrmRules.GLOOMHOLLOW_DROP_RADIUS, 1.5, WyrmRules.GLOOMHOLLOW_DROP_RADIUS);
        float dmg = (float) (WyrmRules.GLOOMHOLLOW_ATTACK * 1.45);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                ent -> ent != this && ent.isAlive() && !(ent instanceof AbstractWyrmEntity))) {
            e.hurt(this.damageSources().mobAttack(this), dmg);
            PoiseService.damagePoise(e, WyrmRules.GLOOMHOLLOW_DROP_POISE, null);
        }
    }

    private void deliverBlindingShriek(ServerLevel sl) {
        sl.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                SoundSource.HOSTILE, 1.3F, 1.55F);
        Vec3 eye = this.getEyePosition();
        Vec3 look = this.getLookAngle().normalize();
        for (int i = 1; i <= 5; i++) {
            Vec3 p = eye.add(look.scale(i * 1.8));
            sl.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
        AABB box = this.getBoundingBox().inflate(WyrmRules.GLOOMHOLLOW_SHRIEK_RANGE);
        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !(e instanceof AbstractWyrmEntity));
        for (LivingEntity v : victims) {
            Vec3 to = v.getEyePosition().subtract(eye);
            double dist = to.length();
            if (dist > WyrmRules.GLOOMHOLLOW_SHRIEK_RANGE || dist < 0.01) continue;
            if (to.normalize().dot(look) < 0.35) continue; // ~70 deg half-angle cone
            v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, WyrmRules.GLOOMHOLLOW_DARKNESS_TICKS, 0));
            if (v instanceof Player player) {
                player.setSprinting(false);
            }
        }
    }

    @Override
    protected void onRidingTickServer() {
        // Ridden, the rider climbs it (WyrmRiding.travelClimb); its own climb AI stays out of the way.
    }

    private @Nullable Player findWakeTriggerPlayer() {
        if (isTamed()) return null;
        double noiseR = WyrmRules.ROOST_WAKE_NOISE;
        List<Player> players = this.level().getEntitiesOfClass(Player.class,
                this.getBoundingBox().inflate(noiseR),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && canAutoAggroPlayer(p));
        for (Player p : players) {
            double d = this.distanceTo(p);
            if (d <= WyrmRules.ROOST_WAKE_PROXIMITY) return p;
            boolean noisy = p.isSprinting() || p.swinging || (p.tickCount - p.getLastHurtByMobTimestamp() < 40);
            if (noisy && d <= noiseR) return p;
        }
        return null;
    }

    private @Nullable BlockPos findDarkerSpot() {
        BlockPos origin = this.blockPosition();
        for (int i = 0; i < 8; i++) {
            BlockPos cand = origin.offset(
                    this.random.nextInt(17) - 8,
                    -this.random.nextInt(6),
                    this.random.nextInt(17) - 8);
            if (!this.level().canSeeSky(cand) && this.level().getBlockState(cand).isAir()) {
                return cand;
            }
        }
        return null;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        // Cave climber / drop ambusher shrugs off cave falls.
        return false;
    }

    public static boolean canSpawnGloomhollow(EntityType<GloomhollowWyvernEntity> type, ServerLevelAccessor level,
                                              MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (level.canSeeSky(pos)) return false;
        boolean deepCave = pos.getY() < WyrmRules.GLOOMHOLLOW_MAX_SPAWN_Y;
        boolean mistfall = false;
        if (!deepCave && pos.getY() < 80) {
            ServerLevel sl = level instanceof ServerLevel s ? s : (level.getLevel() instanceof ServerLevel u ? u : null);
            if (sl != null) {
                AABB caveBox = new AABB(pos).inflate(28.0);
                mistfall = !sl.getEntitiesOfClass(com.projectzero.mobs.ape.HouzhanEntity.class, caveBox).isEmpty()
                        || !sl.getEntitiesOfClass(com.projectzero.mobs.ape.MistMacaqueEntity.class, caveBox).isEmpty();
            }
        }
        if (!deepCave && !mistfall) return false;
        return canSpawnWild(WyrmKind.GLOOMHOLLOW_WYVERN, level, spawnType, pos, random);
    }
}
