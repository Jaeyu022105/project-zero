package com.projectzero.mobs.drake;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 6. Stormthread Serpent (Eastern wingless sky serpent, Rank A, HP 260, DESIGN-DOCUMENT.md §26d).
 *
 * <p>Multipart entity: a {@code 1.2 x 1.2} head plus {@value WyrmRules#SERPENT_SEGMENT_COUNT}
 * trailing {@link SerpentSegmentEntity} body links that taper like a real serpent's body
 * ({@link WyrmRules#serpentTaper}): about 25 blocks at size 1, 50 as an adult. Always airborne,
 * weaving through the sky in a smooth 3D sine wave and never landing.
 *
 * <p>Weak spot: hitting the head deals {@code 1.5x} damage; hitting any body segment deals
 * {@code 1.0x} shared health damage. Attacks: {@code lightning_arcs} (10-tick bright flash tell,
 * discharges between adjacent segments), {@code coil_squeeze} (loops around target; broken by
 * hitting the head for &ge; 6 damage or dodge-rolling out), and {@code bite_dive}.
 */
public class StormthreadSerpentEntity extends AbstractWyrmEntity {
    private final SerpentSegmentEntity[] segments;
    private float segmentScale = -1F;
    private Vec3 patrolAnchor = null;
    private float swimPhase = 0.0F;
    private boolean bypassHeadMult = false;

    // Active coil-squeeze state.
    private int coilTicksRemaining = 0;
    private float coilAngle = 0.0F;
    private @Nullable LivingEntity coiledTarget = null;

    public StormthreadSerpentEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.STORMTHREAD_SERPENT);
        this.segments = new SerpentSegmentEntity[WyrmRules.SERPENT_SEGMENT_COUNT];
        for (int i = 0; i < segments.length; i++) {
            segments[i] = new SerpentSegmentEntity(this, i);
        }
        this.setId(ENTITY_COUNTER.getAndAdd(this.segments.length + 1) + 1);
        this.setNoGravity(true);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.segments != null) {
            for (int i = 0; i < this.segments.length; i++) {
                if (this.segments[i] != null) {
                    this.segments[i].setId(id + i + 1);
                }
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.segments;
    }

    public SerpentSegmentEntity[] segments() {
        return this.segments;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 28.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 16, true, false, this::canAutoAggroPlayer));
    }

    /** Body segment damage: 1.0x shared health. */
    public boolean hurtFromSegment(SerpentSegmentEntity segment, DamageSource source, float amount) {
        bypassHeadMult = true;
        try {
            return super.hurt(source, amount);
        } finally {
            bypassHeadMult = false;
        }
    }

    /** Head damage: 1.5x weak-spot multiplier; also breaks an active coil_squeeze if amount >= 6. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float effective = bypassHeadMult ? amount : amount * WyrmRules.SERPENT_HEAD_DAMAGE_MULT;
        boolean hit = super.hurt(source, effective);
        if (hit && !bypassHeadMult && coilTicksRemaining > 0 && effective >= WyrmRules.SERPENT_COIL_BREAK_HEAD_DAMAGE) {
            breakCoil(true);
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        this.setNoGravity(true);
        this.setMoveState(WyrmKind.MoveState.FLYING);
        swimPhase += 0.11F;

        if (!this.level().isClientSide()) {
            if (patrolAnchor == null) {
                patrolAnchor = this.position();
            }

            if (coilTicksRemaining > 0) {
                tickCoilSqueeze();
            } else {
                LivingEntity target = this.getTarget();
                if (target == null || !target.isAlive()) {
                    // Graceful sine-wave patrol loop high in the sky.
                    float orbit = swimPhase * 0.22F;
                    double rx = patrolAnchor.x + Math.cos(orbit) * 20.0;
                    double rz = patrolAnchor.z + Math.sin(orbit) * 20.0;
                    int surfY = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(rx), Mth.floor(rz));
                    double ry = Math.max(patrolAnchor.y, surfY + 18.0) + Math.sin(swimPhase * 1.3F) * 3.5;
                    steerSineToward(new Vec3(rx, ry, rz), 0.42);
                }
            }

            // Ambient electric sparks during lightning_arcs flash tell.
            if (this.specialFlashTicks() > 0 && this.level() instanceof ServerLevel sl) {
                for (int i = 0; i < segments.length; i += 2) {
                    SerpentSegmentEntity seg = segments[i];
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                            seg.getX(), seg.getY() + 0.6, seg.getZ(), 2, 0.3, 0.3, 0.3, 0.04);
                }
            }
        }

        updateSegmentsFollowHead();
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (coilTicksRemaining > 0 || target == null || !target.isAlive()) return;
        float orbit = swimPhase * 0.35F;
        double dist = this.distanceTo(target);
        if (dist > 16.0) {
            steerSineToward(target.position().add(0.0, 5.5 + Math.sin(swimPhase) * 2.0, 0.0), 0.50);
        } else {
            double ox = target.getX() + Math.cos(orbit) * 8.5;
            double oz = target.getZ() + Math.sin(orbit) * 8.5;
            double oy = target.getY() + 4.5 + Math.sin(swimPhase * 1.6F) * 2.4;
            steerSineToward(new Vec3(ox, oy, oz), 0.44);
        }
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if (coilTicksRemaining > 0) return false;
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        LivingEntity target = this.getTarget();

        switch (attack.id()) {
            case "lightning_arcs" -> {
                if (phase == EnemyAttackPhase.WINDUP) {
                    // 10-tick bright flash tell down every segment.
                    this.setSpecialFlashTicks(WyrmRules.SERPENT_ARC_TELL_TICKS + 4);
                    sl.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                            SoundSource.HOSTILE, 0.9F, 1.55F);
                } else if (phase == EnemyAttackPhase.STRIKE) {
                    dischargeSegmentLightning(sl);
                }
            }
            case "coil_squeeze" -> {
                if (phase == EnemyAttackPhase.STRIKE && target != null && target.isAlive()) {
                    coiledTarget = target;
                    coilTicksRemaining = WyrmRules.SERPENT_COIL_DURATION_TICKS;
                    coilAngle = (float) Mth.atan2(this.getZ() - target.getZ(), this.getX() - target.getX());
                    sl.playSound(null, target.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                            SoundSource.HOSTILE, 0.95F, 1.35F);
                }
            }
            case "bite_dive" -> {
                if (phase == EnemyAttackPhase.STRIKE && target != null) {
                    Vec3 dir = target.position().add(0.0, 0.8, 0.0).subtract(this.position());
                    double len = Math.max(0.1, dir.length());
                    this.setDeltaMovement(dir.scale(1.10 / len));
                }
            }
            default -> {}
        }
    }

    private void dischargeSegmentLightning(ServerLevel sl) {
        sl.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.HOSTILE, 1.0F, 1.4F);
        Set<UUID> hitOnce = new HashSet<>();
        Vec3 prev = this.position().add(0.0, 0.6, 0.0);
        for (SerpentSegmentEntity seg : segments) {
            Vec3 cur = seg.position().add(0.0, 0.6, 0.0);
            Vec3 mid = prev.lerp(cur, 0.5);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, mid.x, mid.y, mid.z, 6, 0.35, 0.35, 0.35, 0.08);
            AABB chordBox = new AABB(prev, cur).inflate(1.35);
            for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class, chordBox,
                    e -> e != this && e.isAlive() && !(e instanceof AbstractWyrmEntity))) {
                if (!hitOnce.add(victim.getUUID())) continue;
                if (victim instanceof ServerPlayer sp && DodgeService.isInvulnerable(sp)) continue;
                victim.hurt(this.damageSources().lightningBolt(), (float) WyrmRules.SERPENT_ARC_STEP_DAMAGE);
                AilmentService.applyElementalAilment(DamageTag.STORM, victim, this);
            }
            prev = cur;
        }
    }

    private void tickCoilSqueeze() {
        coilTicksRemaining--;
        if (coiledTarget == null || !coiledTarget.isAlive()) {
            breakCoil(false);
            return;
        }
        // Player can escape by dodge-rolling out or leaving the loop radius.
        if (coiledTarget instanceof ServerPlayer sp && DodgeService.isRolling(sp)) {
            breakCoil(true);
            return;
        }
        double dist = this.distanceTo(coiledTarget);
        if (dist > WyrmRules.SERPENT_COIL_RADIUS + 4.5) {
            breakCoil(false);
            return;
        }

        // Orbit tightly around the coiled victim so the front of the body wraps into a glowing ring.
        coilAngle += 0.28F;
        double tx = coiledTarget.getX() + Math.cos(coilAngle) * WyrmRules.SERPENT_COIL_RADIUS * 0.68;
        double tz = coiledTarget.getZ() + Math.sin(coilAngle) * WyrmRules.SERPENT_COIL_RADIUS * 0.68;
        double ty = coiledTarget.getY() + 1.2 + Math.sin(coilAngle * 2.0F) * 0.6;
        steerSineToward(new Vec3(tx, ty, tz), 0.72);

        if (coilTicksRemaining % 15 == 0 && this.level() instanceof ServerLevel sl) {
            coiledTarget.hurt(this.damageSources().mobAttack(this), WyrmRules.SERPENT_COIL_TICK_DAMAGE);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    coiledTarget.getX(), coiledTarget.getY() + 1.0, coiledTarget.getZ(),
                    8, 0.5, 0.5, 0.5, 0.06);
        }
    }

    private void breakCoil(boolean staggeredBreak) {
        coilTicksRemaining = 0;
        coiledTarget = null;
        if (staggeredBreak && this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BREAK,
                    SoundSource.HOSTILE, 0.9F, 1.2F);
            // Pull back slightly after being broken out of a coil.
            this.setDeltaMovement(this.getLookAngle().scale(-0.6).add(0.0, 0.45, 0.0));
        }
    }

    private void steerSineToward(Vec3 dest, double speed) {
        Vec3 diff = dest.subtract(this.position());
        double len = diff.length();
        if (len < 0.15) return;
        Vec3 forward = diff.scale(1.0 / len);
        Vec3 side = new Vec3(-forward.z, 0.0, forward.x);
        double sideLen = side.length();
        if (sideLen > 1.0E-4) side = side.scale(1.0 / sideLen);
        Vec3 weave = side.scale(Math.sin(swimPhase * 1.4F) * 0.14)
                .add(0.0, Math.cos(swimPhase * 1.1F) * 0.08, 0.0);
        Vec3 desired = forward.scale(speed).add(weave);
        this.setDeltaMovement(this.getDeltaMovement().lerp(desired, 0.20));
        float targetYaw = (float) (Mth.atan2(desired.z, desired.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.rotLerp(0.22F, this.getYRot(), targetYaw));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    /** Updates every trailing body link along a constrained follow-the-leader chain; links sit closer
     *  together as the body thins toward the tail, so the smaller links still overlap. */
    private void updateSegmentsFollowHead() {
        double scale = this.getScale();
        if (this.getScale() != segmentScale) {             // size or growth changed: resize the body hitboxes
            segmentScale = this.getScale();
            for (SerpentSegmentEntity seg : segments) seg.refreshDimensions();
        }
        Vec3 leaderPos = this.position();
        Vec3 backward = Vec3.directionFromRotation(0.0F, this.getYRot()).scale(-1.0);
        if (backward.lengthSqr() < 1.0E-4) backward = new Vec3(0.0, 0.0, 1.0);

        double behind = 0.0;
        for (int i = 0; i < segments.length; i++) {
            SerpentSegmentEntity seg = segments[i];
            double spacing = WyrmRules.serpentSpacing(i) * scale;
            behind += spacing;
            Vec3 oldPos = seg.position();
            seg.xo = oldPos.x;
            seg.yo = oldPos.y;
            seg.zo = oldPos.z;
            seg.xOld = oldPos.x;
            seg.yOld = oldPos.y;
            seg.zOld = oldPos.z;
            seg.yRotO = seg.getYRot();

            Vec3 newPos;
            if (oldPos.distanceToSqr(leaderPos) > 400.0 || (oldPos.x == 0.0 && oldPos.y == 0.0 && oldPos.z == 0.0)) {
                newPos = this.position().add(backward.scale(behind));
            } else {
                Vec3 delta = oldPos.subtract(leaderPos);
                double d = delta.length();
                if (d < 1.0E-4) {
                    newPos = leaderPos.add(backward.scale(spacing));
                } else {
                    newPos = leaderPos.add(delta.scale(spacing / d));
                }
            }
            seg.setPos(newPos.x, newPos.y, newPos.z);
            Vec3 face = leaderPos.subtract(newPos);
            float yaw = (float) (Mth.atan2(face.z, face.x) * Mth.RAD_TO_DEG) - 90.0F;
            seg.setYRot(yaw);
            leaderPos = newPos;
        }
    }

    /** The whole body, not just the head, so the tail still draws when the head is off screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        for (SerpentSegmentEntity seg : segments) box = box.minmax(seg.getBoundingBox());
        return box.inflate(1.5 * this.getScale());
    }

    /** A 50-block body is visible from far off; the default distance check only looks at the small head box. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        double d = 160.0 * getViewScale();
        return distSqr < d * d;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    public static boolean canSpawnStormthread(EntityType<StormthreadSerpentEntity> type, ServerLevelAccessor level,
                                              MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (!level.canSeeSky(pos) || pos.getY() < 80) return false;
        return canSpawnWild(WyrmKind.STORMTHREAD_SERPENT, level, spawnType, pos, random);
    }
}
