package com.projectzero.mobs.rainmane;

import com.projectzero.anim.BodyTrail;
import com.projectzero.anim.SpringChain;
import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.fx.Fx;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.lairs.ArenaRules;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Rainmane, the Sky River: a long Chinese dragon, wingless, with four clawed legs (DESIGN-DOCUMENT §26g).
 *
 * <p><b>How it moves.</b> Only the head flies. It always travels nose first along a heading that can turn just so
 * fast, and the body is laid along the path it flew ({@link BodyTrail}), with a wave running from neck to tail on
 * top. So when the head circles a player the whole body closes round them as a ring.
 *
 * <p><b>How it fights.</b> A bite dive, a low pass that rakes with the claws, a tail lash, a sweeping river breath,
 * and the coil: it rings the target, closes the ring, then shoots straight up out of the middle. At half health it
 * calls the storm and adds rain that falls in marked columns. After every move it glides low and slow with its head
 * in reach. The head passes through terrain but steers over the ground.
 */
public class RainmaneEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner, LairLord {
    public static final String MOB_KEY = "rainmane";
    private static final int WATER = 0x9FE3FF;
    private static final int GOLD = 0xFFD870;

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(RainmaneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(RainmaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(RainmaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(RainmaneEntity.class, EntityDataSerializers.INT);
    /** Where the current attack is aimed: the tail's landing spot, or the end of the breath. */
    private static final EntityDataAccessor<Vector3f> DATA_AIM =
            SynchedEntityData.defineId(RainmaneEntity.class, EntityDataSerializers.VECTOR3);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent;
    private final BossHitPart<?>[] parts;

    // ---- body, both sides. The last entry is the tail plume.
    private final double[] linkDistance = RainmaneRules.linkDistances();
    private final BodyTrail trail = new BodyTrail(linkDistance[RainmaneRules.LINKS] + 4.0);
    private final Vec3[] body = new Vec3[RainmaneRules.LINKS + 1];
    private final Vec3[] bodyOld = new Vec3[RainmaneRules.LINKS + 1];
    private float tailWeight = 0F;
    private Vec3 tailGoal = Vec3.ZERO;
    private final Vec3[] lash = new Vec3[25];
    private final double[] lashLength = new double[25];

    // ---- secondary motion read by the renderer: hair, whiskers and legs trail behind turns and climbs
    private final SpringChain.Links swayYaw = new SpringChain.Links(9, 0.40F, 0.42F, 55F);
    private final SpringChain.Links swayPitch = new SpringChain.Links(9, 0.40F, 0.42F, 45F);
    private final SpringChain.Joint legSwing = new SpringChain.Joint(new SpringChain.Tuning(0.12F, 0.80F, 40F));
    private float jawOpen, jawOpenOld, clawReach, clawReachOld;
    private double speedOld = 0;

    // ---- server flight
    private Vec3 heading = Vec3.ZERO;
    private double speed = 0.3;
    private float orbit = 0F;
    private int orbitDir = 1;
    private @Nullable Vec3 lookAt = null;

    // ---- server fight
    private boolean homeSet = false;
    private BlockPos home = BlockPos.ZERO;
    private boolean pendingStorm = false;
    private boolean fromBody = false;
    private Vec3 locked = Vec3.ZERO;
    private Vec3 lockedFrom = Vec3.ZERO;
    private final Map<UUID, Integer> lastHit = new HashMap<>();
    private final List<Rain> rain = new ArrayList<>();

    /** One marked column of falling rain. */
    private record Rain(Vec3 at, int landsAt) {}

    public RainmaneEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 650;
        this.noPhysics = true;
        this.setNoGravity(true);
        this.bossEvent = new ServerBossEvent(this.getDisplayName(),
                BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.AQUATIC.name());
        this.parts = new BossHitPart<?>[RainmaneRules.LINKS / 2];
        for (int i = 0; i < parts.length; i++) {
            float size = Math.max(1.4F, RainmaneRules.LINK_HITBOX * RainmaneRules.girth(i * 2));
            parts[i] = new BossHitPart<>(this, "body" + i, size, size, 1.0F);
        }
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, RainmaneRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, RainmaneRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, RainmaneRules.ARMOR)
                .add(Attributes.FOLLOW_RANGE, RainmaneRules.FOLLOW_RANGE);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;   // called from the Entity constructor before the parts exist
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return parts; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BOSS_PHASE, 1);
        builder.define(DATA_AIM, new Vector3f());
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        setHome(this.blockPosition());
        return res;
    }

    private void setHome(BlockPos pos) {
        this.home = pos.immutable();
        this.homeSet = true;
    }

    // ---------------------------------------------------------------- what a flying river is not

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public boolean isPushedByFluid(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean removeWhenFarAway(double distSq) { return false; }
    @Override protected @Nullable SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDER_DRAGON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override protected float getSoundVolume() { return 2.5F; }
    @Override public float getVoicePitch() { return 0.75F + this.random.nextFloat() * 0.1F; }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return super.isInvulnerableTo(source);
    }

    /** The head only goes where {@link #steer} sends it: no friction, gravity or collision. */
    @Override
    public void travel(Vec3 input) {
        if (this.isControlledByLocalInstance()) this.move(MoverType.SELF, this.getDeltaMovement());
    }

    // ---------------------------------------------------------------- damage taken

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        fromBody = true;
        try {
            return this.hurt(source, amount * part.damageMult);
        } finally {
            fromBody = false;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!fromBody) amount *= PoiseService.isStaggered(this) ? RainmaneRules.STAGGER_HEAD_MULT : RainmaneRules.HEAD_MULT;
        return super.hurt(source, amount);
    }

    // ---------------------------------------------------------------- body

    public Vec3 headCentre() {
        return this.position().add(0, RainmaneRules.HEAD_HEIGHT * 0.5, 0);
    }

    /** Head centre between ticks. */
    public Vec3 headCentre(float partial) {
        return this.getPosition(partial).add(0, RainmaneRules.HEAD_HEIGHT * 0.5, 0);
    }

    /** Middle of link {@code i} between ticks; index {@link RainmaneRules#LINKS} is the root of the tail plume. */
    public Vec3 link(int i, float partial) {
        if (body[i] == null) return headCentre(partial);
        return bodyOld[i].lerp(body[i], partial);
    }

    public Vec3 aim() {
        Vector3f v = this.entityData.get(DATA_AIM);
        return new Vec3(v.x, v.y, v.z);
    }

    private void setAim(Vec3 v) {
        this.entityData.set(DATA_AIM, new Vector3f((float) v.x, (float) v.y, (float) v.z));
    }

    public float swayYaw(int i, float partial) { return swayYaw.get(i, partial); }
    public float swayPitch(int i, float partial) { return swayPitch.get(i, partial); }
    public float legSwing(float partial) { return legSwing.get(partial); }
    public float jawOpen(float partial) { return Mth.lerp(partial, jawOpenOld, jawOpen); }
    /** 0 = legs swept back in flight, 1 = claws thrown forward to grab. */
    public float clawReach(float partial) { return Mth.lerp(partial, clawReachOld, clawReach); }
    public double flightSpeed() { return speedOld; }

    /** Lays the body along the flown path, adds the travelling wave and the tail lash, and moves the hitboxes. */
    private void tickBody() {
        Vec3 head = headCentre();
        Vec3 nose = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
        Vec3 back = heading.lengthSqr() > 0.01 ? heading.scale(-1) : new Vec3(-nose.x, 0.3, -nose.z);
        boolean fresh = trail.isEmpty();
        trail.push(head, back);
        System.arraycopy(body, 0, bodyOld, 0, body.length);
        trail.sample(linkDistance, body);

        double age = this.level().getGameTime();
        updateTailGoal();
        Vec3 ahead = head;
        Vec3 rawAhead = head;
        for (int i = 0; i < body.length; i++) {
            Vec3 raw = body[i];
            float along = i / (float) RainmaneRules.LINKS;
            Vec3 dir = rawAhead.subtract(raw);
            double h = Math.max(1.0E-4, Math.sqrt(dir.x * dir.x + dir.z * dir.z));
            // the wave: up and down like a swimmer, with a smaller sideways sway, growing toward the tail
            double amp = 0.10 + 0.75 * along;
            double up = Math.sin(age * 0.13 - i * 0.38) * amp;
            double side = Math.sin(age * 0.09 - i * 0.27 + 1.3) * amp * 0.7;
            Vec3 want = raw.add(-dir.z / h * side, up, dir.x / h * side);
            if (tailWeight > 0F && i > RainmaneRules.LASH_ANCHOR) {
                if (i == RainmaneRules.LASH_ANCHOR + 1) bendLash(ahead);
                want = want.lerp(lashAt(linkDistance[i] - linkDistance[RainmaneRules.LASH_ANCHOR]), tailWeight * tailWeight * (3 - 2 * tailWeight));
            }
            // keep every link its own distance from the one ahead, whatever pulled on it
            double gap = i == 0 ? linkDistance[0] : linkDistance[i] - linkDistance[i - 1];
            Vec3 d = want.subtract(ahead);
            double len = d.length();
            Vec3 at = len < 1.0E-4 ? want : ahead.add(d.scale(gap / len));
            body[i] = at;
            ahead = at;
            rawAhead = raw;
        }
        if (fresh) System.arraycopy(body, 0, bodyOld, 0, body.length);
        for (int i = 0; i < parts.length; i++) {
            Vec3 c = body[i * 2];
            parts[i].place(c.x, c.y - parts[i].getBbHeight() * 0.5, c.z);
            if (fresh) parts[i].snapOld();
        }
    }

    /**
     * Bends the arch the body makes for the lash: up from the shoulders, over, and down to where the tip should be.
     * The arch rises just as high as it takes to use up all of the body behind the shoulders.
     */
    private void bendLash(Vec3 from) {
        double length = linkDistance[RainmaneRules.LINKS] - linkDistance[RainmaneRules.LASH_ANCHOR];
        double low = 0, high = 60;
        for (int n = 0; n < 9; n++) {
            double rise = (low + high) * 0.5;
            Vec3 a = from.add(0, rise, 0), b = tailGoal.add(0, rise, 0);
            Vec3 last = from;
            double sum = 0;
            lashLength[0] = 0;
            lash[0] = from;
            for (int k = 1; k < lash.length; k++) {
                double t = k / (double) (lash.length - 1), u = 1 - t;
                Vec3 at = from.scale(u * u * u).add(a.scale(3 * u * u * t)).add(b.scale(3 * u * t * t)).add(tailGoal.scale(t * t * t));
                sum += at.distanceTo(last);
                lash[k] = last = at;
                lashLength[k] = sum;
            }
            if (sum > length) high = rise; else low = rise;
        }
    }

    /** The point {@code along} blocks down the arch from the shoulders. */
    private Vec3 lashAt(double along) {
        int k = 1;
        while (k < lash.length - 1 && lashLength[k] < along) k++;
        double span = Math.max(1.0E-4, lashLength[k] - lashLength[k - 1]);
        return lash[k - 1].lerp(lash[k], Mth.clamp((along - lashLength[k - 1]) / span, 0, 1));
    }

    /** The tail lash: rises over the target through the wind-up, holds, comes down in the strike, then eases home. */
    private void updateTailGoal() {
        float goal = 0F;
        if ("tail_lash".equals(syncedAttackId())) {
            EnemyAttackPhase p = syncedAttackPhase();
            int t = syncedPhaseTick();
            Vec3 aim = aim();
            Vec3 raised = aim.add(0, RainmaneRules.LASH_LIFT, 0);
            switch (p) {
                case WINDUP -> { goal = 1F; tailGoal = raised; }
                // dips a little further back before it lets go
                case SIGNAL -> { goal = 1F; tailGoal = raised.add(0, 0.18 * t, 0); }
                case STRIKE -> {
                    goal = 1F;
                    double k = Mth.clamp((t + 1) / 4.0, 0, 1);
                    tailGoal = raised.lerp(aim.add(0, 0.6, 0), k * k);
                }
                case END_POSE -> { goal = 1F; tailGoal = aim.add(0, 0.6, 0); }
                default -> goal = 0F;
            }
        }
        tailWeight = goal > tailWeight ? Math.min(goal, tailWeight + 0.05F) : Math.max(goal, tailWeight - 0.035F);
    }

    /** Springs, jaw and claws, ticked on the client for the renderer. */
    private void tickMotion() {
        swayYaw.tick(Mth.wrapDegrees(this.getYRot() - this.yRotO) * 5F);
        swayPitch.tick((this.getXRot() - this.xRotO) * 5F);
        double now = this.position().distanceTo(new Vec3(this.xo, this.yo, this.zo));
        legSwing.tick((float) Mth.clamp((now - speedOld) * 60.0, -12, 12));
        speedOld = now;

        String id = syncedAttackId();
        EnemyAttackPhase p = syncedAttackPhase();
        boolean open = switch (id) {
            case "bite_dive" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE && syncedPhaseTick() < 11;
            case "river_breath" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE || p == EnemyAttackPhase.WINDUP && syncedPhaseTick() > 10;
            case "cloudburst" -> p == EnemyAttackPhase.WINDUP || p == EnemyAttackPhase.SIGNAL;
            case "coil" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE && syncedPhaseTick() > RainmaneRules.COIL_BURST_TICK;
            default -> p == EnemyAttackPhase.TRANSITION || p == EnemyAttackPhase.STAGGER;
        };
        jawOpenOld = jawOpen;
        jawOpen = Mth.lerp(open ? 0.30F : 0.45F, jawOpen, open || this.isDeadOrDying() ? 1F : 0F);
        boolean reach = "claw_rake".equals(id) && (p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE)
                || "bite_dive".equals(id) && p == EnemyAttackPhase.STRIKE;
        clawReachOld = clawReach;
        clawReach = Mth.lerp(0.22F, clawReach, reach ? 1F : 0F);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        for (Vec3 v : body) if (v != null) box = box.minmax(new AABB(v, v));
        return box.inflate(6.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) {
        return distSq < 220.0 * 220.0;
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level) {
            if (!this.isDeadOrDying()) tickFight(level);
            else steer(this.position().add(heading.x * 6, 14, heading.z * 6), 0.3, 5, 0.06);
            applyFlight(level);
        }
        tickBody();
        if (this.level().isClientSide()) {
            tickMotion();
            clientWeather();
        }
    }

    private void tickFight(ServerLevel level) {
        if (!homeSet) setHome(this.blockPosition());
        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, Vec3.atBottomCenterOf(home), RainmaneRules.ARENA_RADIUS,
                    ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent);
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(home));

        float hp = this.getHealth() / this.getMaxHealth();
        if (bossPhase() == 1 && hp <= RainmaneRules.PHASE_TWO_HEALTH_RATIO) pendingStorm = true;
        if (pendingStorm && attackController.isIdle()) beginStorm(level);

        lookAt = null;
        attackController.tick();
        EnemyAttack atk = attackController.currentAttack();
        switch (attackController.phase()) {
            case TRANSITION -> {
                // climbs in a rising spiral over its home and roars the storm in
                orbit += 0.09F;
                Vec3 c = Vec3.atBottomCenterOf(home);
                steer(new Vec3(c.x + Math.cos(orbit) * 11, ground(c.x, c.z) + 26, c.z + Math.sin(orbit) * 11), 0.9, 9, 0.1);
            }
            case STAGGER -> {
                Vec3 p = this.position();
                steer(new Vec3(p.x + heading.x * 5, ground(p.x, p.z) + 1.0, p.z + heading.z * 5), 0.10, 6, 0.2);
            }
            case IDLE -> flyIdle();
            default -> {
                if (atk != null) flyAttack(level, atk, attackController.phase(), attackController.phaseTick());
            }
        }
        tickRain(level);
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0F, 1F));
        }
    }

    // ---------------------------------------------------------------- flight

    private double ground(double x, double z) {
        return this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    /** Turns the heading toward {@code dest} by at most {@code maxDeg} and eases the speed. */
    private void steer(Vec3 dest, double wantSpeed, double maxDeg, double ease) {
        if (heading.lengthSqr() < 0.01) heading = Vec3.directionFromRotation(0, this.getYRot());
        Vec3 to = dest.subtract(this.position());
        if (to.lengthSqr() > 0.04) {
            Vec3 want = to.normalize();
            double dot = Mth.clamp(heading.dot(want), -1, 1);
            double angle = Math.acos(dot), max = Math.toRadians(maxDeg);
            if (angle <= max) {
                heading = want;
            } else {
                Vec3 ortho = want.subtract(heading.scale(dot));
                if (ortho.lengthSqr() < 1.0E-5) ortho = new Vec3(-heading.z, 0.2, heading.x);   // dead astern: pick a side
                heading = heading.scale(Math.cos(max)).add(ortho.normalize().scale(Math.sin(max))).normalize();
            }
        }
        speed += (wantSpeed - speed) * ease;
    }

    /** Moves along the heading, keeps off the ground and points the head (which may look aside from the path). */
    private void applyFlight(ServerLevel level) {
        if (heading.lengthSqr() < 0.01) return;
        Vec3 p = this.position();
        double floor = Math.max(ground(p.x, p.z), ground(p.x + heading.x * 3, p.z + heading.z * 3))
                + RainmaneRules.GROUND_CLEARANCE - RainmaneRules.HEAD_HEIGHT * 0.5;
        Vec3 v = heading.scale(speed);
        if (p.y + v.y < floor) {
            v = new Vec3(v.x, Math.min(0.9, (floor - p.y) * 0.4), v.z);
            heading = new Vec3(heading.x, Math.max(heading.y, 0.02), heading.z).normalize();
        }
        this.setDeltaMovement(v);
        this.hasImpulse = true;

        Vec3 look = heading;
        if (lookAt != null) {
            Vec3 to = lookAt.subtract(headCentre()).normalize();
            double dot = Mth.clamp(heading.dot(to), -1, 1);
            double max = Math.toRadians(65);
            if (Math.acos(dot) <= max) look = to;
            else {
                Vec3 ortho = to.subtract(heading.scale(dot));
                if (ortho.lengthSqr() > 1.0E-5) look = heading.scale(Math.cos(max)).add(ortho.normalize().scale(Math.sin(max)));
            }
        }
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Math.asin(Mth.clamp(look.y, -1, 1)) * Mth.RAD_TO_DEG);
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 16F));
        this.setXRot(Mth.approachDegrees(this.getXRot(), pitch, 12F));
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    private void flyIdle() {
        LivingEntity target = this.getTarget();
        double wave = Math.sin(this.tickCount * 0.07) * 3.0;
        if (target == null || !target.isAlive()) {
            orbit += RainmaneRules.PATROL_SPEED / RainmaneRules.PATROL_RADIUS * orbitDir;
            double x = home.getX() + Math.cos(orbit) * RainmaneRules.PATROL_RADIUS;
            double z = home.getZ() + Math.sin(orbit) * RainmaneRules.PATROL_RADIUS;
            steer(new Vec3(x, ground(x, z) + RainmaneRules.PATROL_HEIGHT + wave * 1.6, z), RainmaneRules.PATROL_SPEED, 5, 0.08);
            return;
        }
        // rides a ring round the target, a step ahead of its own bearing, rising and dipping
        double bearing = Math.atan2(this.getZ() - target.getZ(), this.getX() - target.getX()) + 0.55 * orbitDir;
        double x = target.getX() + Math.cos(bearing) * RainmaneRules.CIRCLE_RADIUS;
        double z = target.getZ() + Math.sin(bearing) * RainmaneRules.CIRCLE_RADIUS;
        double y = Math.max(target.getY(), ground(x, z)) + RainmaneRules.CIRCLE_HEIGHT + wave;
        steer(new Vec3(x, y, z), RainmaneRules.CIRCLE_SPEED, 7, 0.08);
        lookAt = target.getEyePosition();
    }

    /** Low and slow past the target with the head in reach: every attack ends here. */
    private void flyRest() {
        LivingEntity target = this.getTarget();
        Vec3 c = target != null ? target.position() : Vec3.atBottomCenterOf(home);
        double bearing = Math.atan2(this.getZ() - c.z, this.getX() - c.x) + 0.7 * orbitDir;
        double x = c.x + Math.cos(bearing) * 6.0, z = c.z + Math.sin(bearing) * 6.0;
        double gap = this.position().distanceTo(c);
        steer(new Vec3(x, ground(x, z) + RainmaneRules.REST_HEIGHT - RainmaneRules.HEAD_HEIGHT * 0.5, z),
                gap > 12 ? 0.7 : RainmaneRules.REST_SPEED, 9, 0.12);
        if (target != null) lookAt = target.getEyePosition();
    }

    private void flyAttack(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t) {
        LivingEntity target = this.getTarget();
        Vec3 tp = target != null ? target.position() : locked;
        Vec3 flat = this.position().subtract(tp).multiply(1, 0, 1);
        Vec3 away = flat.lengthSqr() > 0.01 ? flat.normalize() : new Vec3(1, 0, 0);

        if (phase == EnemyAttackPhase.RECOVER) {
            flyRest();
            return;
        }
        boolean windup = phase == EnemyAttackPhase.WINDUP;
        boolean signal = phase == EnemyAttackPhase.SIGNAL;
        boolean strike = phase == EnemyAttackPhase.STRIKE;
        switch (atk.id()) {
            case "bite_dive" -> {
                if (windup) {
                    steer(tp.add(away.scale(16)).add(0, 10, 0), 0.62, 11, 0.12);
                    lookAt = target != null ? target.getEyePosition() : null;
                } else if (signal) {
                    steer(locked, 0.10, 20, 0.35);         // hangs, draws its neck round, then drops
                    lookAt = locked;
                } else if (strike) {
                    boolean passed = locked.subtract(this.position()).dot(heading) < 0;
                    if (passed) steer(this.position().add(heading.x * 12, 4, heading.z * 12), 1.1, 12, 0.2);
                    else steer(locked.add(0, -0.4, 0), RainmaneRules.DIVE_SPEED, t < 3 ? 26 : 5, 0.45);
                    Vec3 mouth = headCentre().add(this.getLookAngle().scale(RainmaneRules.MOUTH_FORWARD * 0.6));
                    for (LivingEntity v : victims(level, mouth, RainmaneRules.BITE_RADIUS)) land(level, atk, v, 1F, mouth, 100, 0.25);
                } else {
                    steer(this.position().add(heading.x * 10, 3, heading.z * 10), 0.5, 8, 0.15);
                }
            }
            case "claw_rake" -> {
                if (windup) {
                    steer(tp.add(away.scale(20)).add(0, 8, 0), 0.75, 11, 0.12);
                    lookAt = target != null ? target.getEyePosition() : null;
                } else if (signal) {
                    steer(locked.add(0, RainmaneRules.RAKE_HEIGHT, 0), 0.22, 18, 0.3);
                } else if (strike) {
                    // a level pass right over the spot, long enough for both pairs of claws to come through
                    Vec3 dir = locked.subtract(lockedFrom).multiply(1, 0, 1).normalize();
                    double done = this.position().subtract(locked).dot(dir);
                    steer(locked.add(dir.scale(Math.max(10, done + 12))).add(0, RainmaneRules.RAKE_HEIGHT - 1.5 + (done > 14 ? (done - 14) * 0.4 : 0), 0),
                            RainmaneRules.RAKE_SPEED, t < 4 ? 18 : 6, 0.35);
                    rake(level, atk);
                } else {
                    steer(this.position().add(heading.x * 10, 1, heading.z * 10), 0.6, 6, 0.1);
                }
            }
            case "tail_lash" -> {
                if (windup) setAim(tp);
                // the head slows and curls round to watch while the back half does the work
                steer(tp.add(away.scale(12)).add(new Vec3(-away.z, 0, away.x).scale(6.0 * orbitDir)).add(0, 6, 0), 0.26, 8, 0.12);
                lookAt = tp;
                if (strike && t >= 2) lash(level, atk);
                if (phase == EnemyAttackPhase.END_POSE && t == 0) tailLanded(level);
            }
            case "river_breath" -> {
                if (windup) {
                    steer(tp.add(away.scale(17)).add(0, 9, 0), t < 16 ? 0.6 : 0.2, 10, 0.12);
                    lookAt = tp;
                    if (t > 8) {
                        Vec3 m = mouth();
                        level.sendParticles(Fx.inflow(WATER, 1.2F), m.x, m.y, m.z, 4, 1.6, 1.6, 1.6, 0.0);
                    }
                } else {
                    steer(tp.add(away.scale(17)).add(0, 9, 0), 0.10, 6, 0.2);
                    Vec3 dir = locked.subtract(lockedFrom).multiply(1, 0, 1).normalize();
                    double k = strike ? t / (double) Math.max(1, atk.strike() - 1) : signal ? 0 : 1;
                    Vec3 end = locked.add(dir.scale(Mth.lerp(k, -RainmaneRules.BREATH_BEFORE, RainmaneRules.BREATH_PAST)));
                    end = new Vec3(end.x, Math.abs(ground(end.x, end.z) - locked.y) < 6 ? ground(end.x, end.z) : locked.y, end.z);
                    setAim(end);
                    lookAt = end;
                    if (strike) breath(level, atk, end);
                }
            }
            case "coil" -> flyCoil(level, atk, phase, t, tp);
            case "cloudburst" -> {
                orbit += 0.05F * orbitDir;
                steer(tp.add(Math.cos(orbit) * 13, 17, Math.sin(orbit) * 13), 0.62, 9, 0.1);
                if (windup && t % 3 == 0) {
                    Vec3 h = headCentre();
                    level.sendParticles(ParticleTypes.CLOUD, h.x, h.y + 2, h.z, 8, 4, 1, 4, 0.02);
                }
                if (strike && t % 7 == 0 && t < atk.strike() - RainmaneRules.RAIN_FALL_TICKS) markRain(level, target, tp);
            }
            default -> flyIdle();
        }
    }

    /** Rings the target, closes the ring in a spiral, then shoots straight up out of the middle. */
    private void flyCoil(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 tp) {
        if (phase == EnemyAttackPhase.END_POSE) {
            steer(this.position().add(heading.x * 8 + 1, 3, heading.z * 8), 0.8, 9, 0.1);
            return;
        }
        boolean strike = phase == EnemyAttackPhase.STRIKE;
        Vec3 c = phase == EnemyAttackPhase.WINDUP ? tp : locked;
        double r = RainmaneRules.COIL_RADIUS;
        if (strike && t > RainmaneRules.COIL_CLOSE_TICK) {
            double k = Mth.clamp((t - RainmaneRules.COIL_CLOSE_TICK) / (double) (RainmaneRules.COIL_BURST_TICK - RainmaneRules.COIL_CLOSE_TICK - 6), 0, 1);
            r = Mth.lerp(k, RainmaneRules.COIL_RADIUS, RainmaneRules.COIL_TIGHT);
        }
        if (strike && t >= RainmaneRules.COIL_BURST_TICK) {
            steer(new Vec3(c.x, this.getY() + 24, c.z), 1.5, 24, 0.25);
            if (t == RainmaneRules.COIL_BURST_TICK + 2) burst(level, atk, c);
            return;
        }
        double bearing = Math.atan2(this.getZ() - c.z, this.getX() - c.x) + Math.min(0.9, 4.5 / r) * orbitDir;
        double y = c.y + 0.3 + (strike ? Mth.clamp((t - 30) / 40.0, 0, 1) * 1.8 : 0.6);
        steer(new Vec3(c.x + Math.cos(bearing) * r, y, c.z + Math.sin(bearing) * r),
                strike ? RainmaneRules.COIL_SPEED : 0.95, strike ? 19 : 12, 0.15);
        if (!strike) return;
        // the wall of scales itself hurts to touch
        for (LivingEntity v : victims(level, c, RainmaneRules.COIL_RADIUS + 4)) {
            if (touching(v, RainmaneRules.COIL_TOUCH)) land(level, atk, v, 1F, nearestLink(v.position()), 14, 0.15);
        }
        if (t % 2 == 0) {
            Vec3 h = headCentre();
            level.sendParticles(Fx.streak(WATER, 1.4F), h.x, h.y, h.z, 3, 1.2, 1.2, 1.2, 0.05);
            level.sendParticles(ParticleTypes.CLOUD, h.x, h.y - 1.2, h.z, 2, 0.8, 0.2, 0.8, 0.03);
        }
    }

    // ---------------------------------------------------------------- strikes

    private Vec3 mouth() {
        return headCentre().add(this.getLookAngle().scale(RainmaneRules.MOUTH_FORWARD));
    }

    private List<LivingEntity> victims(ServerLevel level, Vec3 c, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1), e -> {
            if (e == this || !e.isAlive() || e.isSpectator()) return false;
            if (e instanceof Player p ? p.isCreative() : e != this.getTarget()) return false;
            AABB b = e.getBoundingBox();
            double x = Mth.clamp(c.x, b.minX, b.maxX) - c.x, y = Mth.clamp(c.y, b.minY, b.maxY) - c.y, z = Mth.clamp(c.z, b.minZ, b.maxZ) - c.z;
            return x * x + y * y + z * z <= r * r;
        });
    }

    /** One hit of {@code atk}: skipped while rolling, or within {@code again} ticks of its last hit on the same victim. */
    private boolean land(ServerLevel level, EnemyAttack atk, LivingEntity v, float mult, Vec3 from, int again, double lift) {
        Integer last = lastHit.get(v.getUUID());
        if (last != null && this.tickCount - last < again) return false;
        if (v instanceof ServerPlayer sp && DodgeService.isInvulnerable(sp)) return false;
        lastHit.put(v.getUUID(), this.tickCount);
        float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * atk.damage() * mult);
        if (!v.hurt(this.damageSources().mobAttack(this), dmg)) return false;
        v.knockback(atk.knockback(), from.x - v.getX(), from.z - v.getZ());
        if (lift > 0) {
            v.push(0, lift, 0);
            v.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.CRIT, v.getX(), v.getY(0.6), v.getZ(), 10, 0.4, 0.5, 0.4, 0.3);
        if (atk.sounds().impact() != null) {
            SoundEvent s = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(atk.sounds().impact());
            if (s != null) level.playSound(null, v.blockPosition(), s, SoundSource.HOSTILE, 1.4F, 0.8F);
        }
        return true;
    }

    private boolean touching(LivingEntity v, double r) {
        return nearestLink(v.position().add(0, v.getBbHeight() * 0.5, 0)).distanceTo(v.position().add(0, v.getBbHeight() * 0.5, 0)) < r;
    }

    private Vec3 nearestLink(Vec3 p) {
        Vec3 best = headCentre();
        for (Vec3 b : body) if (b != null && b.distanceToSqr(p) < best.distanceToSqr(p)) best = b;
        return best;
    }

    /** Both pairs of claws hang low under the pass and tear through whatever is standing there. */
    private void rake(ServerLevel level, EnemyAttack atk) {
        for (int link : new int[]{RainmaneRules.FRONT_LEGS, RainmaneRules.HIND_LEGS}) {
            Vec3 at = body[link];
            if (at == null) continue;
            Vec3 dir = body[link - 1].subtract(at).normalize();
            Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize().scale(RainmaneRules.CLAW_SIDE);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 claw = at.add(side.scale(s)).add(dir.scale(1.5)).add(0, -RainmaneRules.CLAW_DROP, 0);
                for (LivingEntity v : victims(level, claw, RainmaneRules.RAKE_RADIUS)) land(level, atk, v, 1F, at, 100, 0.2);
                BlockPos under = BlockPos.containing(claw.x, claw.y - 1.2, claw.z);
                BlockState state = level.getBlockState(under);
                if (!state.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), claw.x, under.getY() + 1.1, claw.z, 6, 0.6, 0.1, 0.6, 0.15);
                }
            }
        }
    }

    private void lash(ServerLevel level, EnemyAttack atk) {
        for (int i = RainmaneRules.LINKS - 9; i <= RainmaneRules.LINKS; i++) {
            for (LivingEntity v : victims(level, body[i], RainmaneRules.LASH_RADIUS)) land(level, atk, v, 1F, body[i - 4], 100, 0.35);
        }
    }

    private void tailLanded(ServerLevel level) {
        Vec3 a = aim();
        BlockState state = level.getBlockState(BlockPos.containing(a.x, a.y - 0.6, a.z));
        for (int i = 0; i < 28; i++) {
            double ang = i * Math.PI * 2 / 28;
            if (!state.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        a.x + Math.cos(ang) * 2.4, a.y + 0.2, a.z + Math.sin(ang) * 2.4, 3, 0.4, 0.2, 0.4, 0.2);
            }
        }
        level.sendParticles(ParticleTypes.CLOUD, a.x, a.y + 0.3, a.z, 18, 1.6, 0.2, 1.6, 0.08);
        level.playSound(null, a.x, a.y, a.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6F, 0.7F);
    }

    private void breath(ServerLevel level, EnemyAttack atk, Vec3 end) {
        Vec3 from = mouth();
        Vec3 d = end.subtract(from);
        double len2 = Math.max(1.0E-3, d.lengthSqr());
        for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(3), e -> e != this && e.isAlive())) {
            Vec3 c = v.position().add(0, v.getBbHeight() * 0.5, 0);
            Vec3 on = from.add(d.scale(Mth.clamp(c.subtract(from).dot(d) / len2, 0, 1)));
            if (victims(level, on, RainmaneRules.BREATH_RADIUS).contains(v)) land(level, atk, v, 1F, from, 8, 0.0);
        }
        level.sendParticles(ParticleTypes.SPLASH, end.x, end.y + 0.3, end.z, 24, 1.2, 0.3, 1.2, 0.4);
        level.sendParticles(ParticleTypes.CLOUD, end.x, end.y + 0.4, end.z, 5, 0.9, 0.3, 0.9, 0.1);
        level.sendParticles(Fx.streak(WATER, 1.3F), end.x, end.y + 0.6, end.z, 4, 1.0, 0.6, 1.0, 0.2);
        if (this.tickCount % 6 == 0) level.playSound(null, end.x, end.y, end.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 1.6F, 0.7F);
    }

    private void burst(ServerLevel level, EnemyAttack atk, Vec3 c) {
        for (LivingEntity v : victims(level, c.add(0, 1, 0), RainmaneRules.COIL_BURST_RADIUS)) land(level, atk, v, 2.6F, c, 6, 0.95);
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI * 2 / 40;
            level.sendParticles(ParticleTypes.CLOUD, c.x + Math.cos(a) * 3, c.y + 0.3, c.z + Math.sin(a) * 3, 0, Math.cos(a), 0.15, Math.sin(a), 0.45);
        }
        level.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.5, c.z, 120, 3.0, 0.5, 3.0, 0.6);
        level.sendParticles(Fx.streak(WATER, 2.0F), c.x, c.y + 2, c.z, 30, 1.6, 2.5, 1.6, 0.2);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 2.0F, 0.8F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void markRain(ServerLevel level, @Nullable LivingEntity target, Vec3 tp) {
        Vec3 lead = target != null ? target.getDeltaMovement().multiply(8, 0, 8) : Vec3.ZERO;
        rain.add(new Rain(onGround(tp.add(lead), tp.y), this.tickCount + RainmaneRules.RAIN_FALL_TICKS));
        for (int i = 0; i < 2; i++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = 4 + this.random.nextDouble() * 6;
            rain.add(new Rain(onGround(tp.add(Math.cos(a) * r, 0, Math.sin(a) * r), tp.y), this.tickCount + RainmaneRules.RAIN_FALL_TICKS));
        }
    }

    private Vec3 onGround(Vec3 p, double nearY) {
        double g = ground(p.x, p.z);
        return new Vec3(p.x, Math.abs(g - nearY) < 8 ? g : nearY, p.z);
    }

    /** Rain gathers over a spot (falling drops you can see and hear), then comes down in one column. */
    private void tickRain(ServerLevel level) {
        rain.removeIf(r -> {
            int left = r.landsAt - this.tickCount;
            Vec3 a = r.at;
            if (left > 0) {
                level.sendParticles(ParticleTypes.FALLING_WATER, a.x, a.y + 5, a.z, 5, 1.1, 1.0, 1.1, 0);
                level.sendParticles(ParticleTypes.SPLASH, a.x, a.y + 0.1, a.z, 4, 1.1, 0.05, 1.1, 0);
                return false;
            }
            EnemyAttack atk = com.projectzero.combat.enemy.EnemyAttackRegistry.get(MOB_KEY, "cloudburst");
            if (atk != null) {
                for (LivingEntity v : victims(level, a.add(0, 1, 0), RainmaneRules.RAIN_RADIUS)) land(level, atk, v, 1F, a, 8, 0.3);
            }
            for (int y = 0; y < 12; y++) level.sendParticles(Fx.streak(WATER, 1.6F), a.x, a.y + y, a.z, 2, 0.4, 0.4, 0.4, 0.02);
            level.sendParticles(ParticleTypes.SPLASH, a.x, a.y + 0.3, a.z, 50, 1.1, 0.4, 1.1, 0.5);
            level.playSound(null, a.x, a.y, a.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1.2F, 0.8F);
            return true;
        });
    }

    // ---------------------------------------------------------------- the storm (phase 2)

    private void beginStorm(ServerLevel level) {
        pendingStorm = false;
        this.entityData.set(DATA_BOSS_PHASE, 2);
        attackController.startTransition(RainmaneRules.STORM_TICKS);
        refillPoise();
        level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 0.6F);
        level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 5.0F, 0.7F);
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable("message.projectzero.rainmane.phase_two").withStyle(ChatFormatting.WHITE));
        Vec3 c = Vec3.atBottomCenterOf(home);
        for (ServerPlayer p : level.players()) {
            if (p.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) <= RainmaneRules.ARENA_RADIUS) p.sendSystemMessage(line);
        }
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    /** Client: mist trails off the body, and once the storm is called rain falls wherever it flies. */
    private void clientWeather() {
        if (body[0] == null) return;
        Level level = this.level();
        for (int n = 0; n < 2; n++) {
            Vec3 b = body[this.random.nextInt(RainmaneRules.LINKS)];
            level.addParticle(ParticleTypes.CLOUD, b.x + this.random.nextGaussian(), b.y - 0.8, b.z + this.random.nextGaussian(), 0, 0.01, 0);
        }
        if (bossPhase() >= 2) {
            for (int n = 0; n < 14; n++) {
                Vec3 b = body[this.random.nextInt(RainmaneRules.LINKS)];
                level.addParticle(ParticleTypes.FALLING_WATER, true, b.x + this.random.nextGaussian() * 3, b.y - 1.5, b.z + this.random.nextGaussian() * 3, 0, 0, 0);
            }
        }
        if (this.isDeadOrDying()) {
            // it comes apart into rain from the tail forward (the renderer hides the same links)
            int i = Mth.clamp((int) (RainmaneRules.LINKS * (1F - this.deathTime / (RainmaneRules.DEATH_TICKS * 0.85F))), 0, RainmaneRules.LINKS - 1);
            Vec3 b = body[i];
            for (int n = 0; n < 24; n++) {
                level.addParticle(ParticleTypes.FALLING_WATER, true, b.x + this.random.nextGaussian(), b.y + this.random.nextGaussian(), b.z + this.random.nextGaussian(), 0, 0, 0);
                if (n % 6 == 0) level.addParticle(Fx.glow(n % 12 == 0 ? GOLD : WATER, 1.6F), true, b.x + this.random.nextGaussian(), b.y + this.random.nextGaussian(), b.z + this.random.nextGaussian(), 0, 0.05, 0);
            }
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= RainmaneRules.DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            this.remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- attack framework

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.WINDUP) {
            lastHit.clear();
            // turn the way the head is already going, so rings and coils never double back on themselves
            LivingEntity t = this.getTarget();
            if (t != null && heading.lengthSqr() > 0.01) {
                Vec3 r = this.position().subtract(t.position());
                orbitDir = r.x * heading.z - r.z * heading.x >= 0 ? 1 : -1;
            }
        }
        if (phase == EnemyAttackPhase.SIGNAL) {
            LivingEntity t = this.getTarget();
            locked = t != null ? t.position() : this.position().add(heading.scale(10));
            lockedFrom = this.position();
            setAim(locked);
        }
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !"tail_lash".equals(attack.id()) || this.distanceTo(target) < RainmaneRules.LASH_REACH;
    }

    /** Every strike here follows the drawn body ({@link #land}), so the framework's own cone never hits. */
    @Override public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) { return false; }
    @Override public boolean applyLungeDuringAttack(EnemyAttack attack) { return false; }
    @Override public boolean lockFacingDuringAttack() { return false; }
    @Override public int attackTokenCost(EnemyAttack attack) { return 2; }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        return bossPhase() >= 2 && attack.minPhase() < 2 ? -RainmaneRules.PHASE_TWO_WINDUP_REDUCTION : 0;
    }

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int t) { this.entityData.set(DATA_PHASE_TICK, t); }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    @Override public String debugLabel() { return "Rainmane"; }

    // ---------------------------------------------------------------- reset & saving

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.pendingStorm = false;
        this.rain.clear();
        this.setTarget(null);
        this.attackController.reset();
        refillPoise();
        // no teleport: the patrol ring brings it home, so the body never snaps
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null && bossEvent != null) bossEvent.setName(name);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        closeArena();
    }

    @Override
    public void remove(RemovalReason reason) {
        closeArena();
        super.remove(reason);
    }

    private void closeArena() {
        if (this.level() instanceof ServerLevel level) {
            bossEvent.removeAllPlayers();
            BossArenaLockService.unregisterOpenArena(level, this.getUUID());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
        if (homeSet) tag.put("Home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BossPhase")) this.entityData.set(DATA_BOSS_PHASE, Mth.clamp(tag.getInt("BossPhase"), 1, 2));
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.AQUATIC.name());
        if (this.hasCustomName()) bossEvent.setName(this.getDisplayName());
    }
}
