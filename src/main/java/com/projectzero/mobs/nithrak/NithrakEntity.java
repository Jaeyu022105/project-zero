package com.projectzero.mobs.nithrak;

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
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Nithrak, the Root-Gnawer: a wingless wyrm of basalt and amethyst under the Dead World Tree (DESIGN-DOCUMENT §22e).
 *
 * <p><b>How it moves.</b> The head swims through rock as if it were water and the body follows the exact path it took
 * ({@link BodyTrail}), so its back rises out of the floor in loops. Nothing underground can be hit.
 *
 * <p><b>How it fights.</b> The floor tells where it is: broken stone jumps over whatever part lies shallow. It erupts
 * under players, leaps from one side to the other, falls on them like a tree, lunges and spits crystal. At two thirds
 * health it gnaws the roof down, at one third it erupts three times running. <b>The lesson:</b> a lunge that meets one
 * of the great roots (polished basalt) buries its tusks there, and it hangs caught with its head in reach.
 */
public class NithrakEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner, LairLord {
    public static final String MOB_KEY = "nithrak";
    private static final int VIOLET = 0xB98CFF;

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(NithrakEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(NithrakEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(NithrakEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(NithrakEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CAUGHT =
            SynchedEntityData.defineId(NithrakEntity.class, EntityDataSerializers.BOOLEAN);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent;
    private final BossHitPart<?>[] parts;

    // ---- body, both sides. The last entry is the tail.
    private final double[] linkDistance = NithrakRules.linkDistances();
    private final BodyTrail trail = new BodyTrail(linkDistance[NithrakRules.LINKS] + 4.0);
    private final Vec3[] body = new Vec3[NithrakRules.LINKS + 1];
    private final Vec3[] bodyOld = new Vec3[NithrakRules.LINKS + 1];

    // ---- secondary motion read by the renderer
    private final SpringChain.Links swayYaw = new SpringChain.Links(4, 0.35F, 0.5F, 50F);
    private final SpringChain.Links swayPitch = new SpringChain.Links(4, 0.35F, 0.5F, 50F);
    private float jawOpen, jawOpenOld;

    // ---- server
    private Vec3 heading = Vec3.ZERO;
    private double speed = 0.3;
    private float orbit = 0F;
    private int orbitDir = 1;
    private @Nullable Vec3 lookAt = null;
    private boolean headUnder = true;
    private boolean homeSet = false;
    private BlockPos home = BlockPos.ZERO;
    private int caughtTicks = 0;
    private boolean taughtRoots = false;
    private boolean landed = false;
    private boolean fromBody = false;
    private Vec3 locked = Vec3.ZERO;
    private Vec3 lockedFrom = Vec3.ZERO;
    private final Map<UUID, Integer> lastHit = new HashMap<>();
    private final List<Falling> falling = new ArrayList<>();

    /** A crystal in the air, or a piece of the roof on its way down. {@code from} is where it left. */
    private record Falling(String attack, Vec3 from, Vec3 at, int landsAt, int flight, double radius) {}

    public NithrakEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 700;
        this.noPhysics = true;
        this.setNoGravity(true);
        this.bossEvent = new ServerBossEvent(this.getDisplayName(),
                BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());   // stone all through: same matchups as its affinity file
        this.parts = new BossHitPart<?>[NithrakRules.LINKS];
        for (int i = 0; i < parts.length; i++) {
            float size = NithrakRules.LINK_HITBOX * NithrakRules.girth(i);
            parts[i] = new BossHitPart<>(this, "body" + i, size, size, 1.0F);
        }
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, NithrakRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, NithrakRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, NithrakRules.ARMOR)
                .add(Attributes.FOLLOW_RANGE, NithrakRules.FOLLOW_RANGE);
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
        builder.define(DATA_CAUGHT, false);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // it feels footsteps through the stone, so it needs no line of sight
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        setHome(this.blockPosition());
        this.setPos(this.getX(), this.getY() + NithrakRules.DEEP, this.getZ());   // it is found under the floor, not on it
        return res;
    }

    private void setHome(BlockPos pos) {
        this.home = pos.immutable();
        this.homeSet = true;
    }

    // ---------------------------------------------------------------- what a wyrm in the rock is not

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public boolean isPushedByFluid(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean removeWhenFarAway(double distSq) { return false; }
    @Override protected @Nullable SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.DEEPSLATE_BREAK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }
    @Override protected float getSoundVolume() { return 2.5F; }
    @Override public float getVoicePitch() { return 0.55F + this.random.nextFloat() * 0.1F; }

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
        if (!fromBody) amount *= caughtTicks > 0 || PoiseService.isStaggered(this) ? NithrakRules.CAUGHT_HEAD_MULT : NithrakRules.HEAD_MULT;
        return super.hurt(source, amount);
    }

    // ---------------------------------------------------------------- body

    public Vec3 headCentre() {
        return this.position().add(0, NithrakRules.HEAD_HEIGHT * 0.5, 0);
    }

    public Vec3 headCentre(float partial) {
        return this.getPosition(partial).add(0, NithrakRules.HEAD_HEIGHT * 0.5, 0);
    }

    /** Middle of link {@code i} between ticks; index {@link NithrakRules#LINKS} is the root of the tail. */
    public Vec3 link(int i, float partial) {
        if (body[i] == null) return headCentre(partial);
        return bodyOld[i].lerp(body[i], partial);
    }

    public float swayYaw(int i, float partial) { return swayYaw.get(i, partial); }
    public float swayPitch(int i, float partial) { return swayPitch.get(i, partial); }
    public float jawOpen(float partial) { return Mth.lerp(partial, jawOpenOld, jawOpen); }
    /** Its tusks are buried in a great root. */
    public boolean isCaught() { return this.entityData.get(DATA_CAUGHT); }

    private void tickBody() {
        Vec3 back = heading.lengthSqr() > 0.01 ? heading.scale(-1) : new Vec3(0, -1, 0);
        boolean fresh = trail.isEmpty();
        trail.push(headCentre(), back);
        System.arraycopy(body, 0, bodyOld, 0, body.length);
        trail.sample(linkDistance, body);
        if (fresh) System.arraycopy(body, 0, bodyOld, 0, body.length);
        for (int i = 0; i < parts.length; i++) {
            parts[i].place(body[i].x, body[i].y - parts[i].getBbHeight() * 0.5, body[i].z);
            if (fresh) parts[i].snapOld();
        }
    }

    private void tickMotion() {
        swayYaw.tick(Mth.wrapDegrees(this.getYRot() - this.yRotO) * 5F);
        swayPitch.tick((this.getXRot() - this.xRotO) * 5F);
        String id = syncedAttackId();
        EnemyAttackPhase p = syncedAttackPhase();
        boolean open = switch (id) {
            case "erupt", "erupt_chain" -> p == EnemyAttackPhase.STRIKE;
            case "lunge" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE;
            case "breach" -> p == EnemyAttackPhase.STRIKE && syncedPhaseTick() < 26;
            case "shard_spit" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE || p == EnemyAttackPhase.WINDUP && syncedPhaseTick() > 14;
            case "root_fall" -> p == EnemyAttackPhase.STRIKE && syncedPhaseTick() / 5 % 2 == 0;      // it chews
            case "crush" -> p == EnemyAttackPhase.SIGNAL;
            default -> p == EnemyAttackPhase.TRANSITION;
        };
        jawOpenOld = jawOpen;
        jawOpen = Mth.lerp(open ? 0.35F : 0.5F, jawOpen, open && !isCaught() || this.isDeadOrDying() ? 1F : 0F);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        for (Vec3 v : body) if (v != null) box = box.minmax(new AABB(v, v));
        return box.inflate(6.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) {
        return distSq < 160.0 * 160.0;
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level) {
            if (!this.isDeadOrDying()) tickFight(level);
            else steer(new Vec3(this.getX() + heading.x * 6, floorAt(this.getX(), this.getZ()) + 0.4, this.getZ() + heading.z * 6), 0.05, 5, 0.1);
            applyMove(level);
        }
        tickBody();
        if (this.level().isClientSide()) {
            tickMotion();
            clientDust();
        }
    }

    private void tickFight(ServerLevel level) {
        if (!homeSet) setHome(this.blockPosition());
        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, Vec3.atBottomCenterOf(home), NithrakRules.ARENA_RADIUS,
                    ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent).headroom = NithrakRules.ARENA_HEADROOM;
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(home));
        tickFalling(level);
        shoulderAside(level);
        float hp = this.getHealth() / this.getMaxHealth();
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0F, 1F));
        }
        lookAt = null;
        if (caughtTicks > 0) {
            tickCaught(level);
            return;
        }
        int due = hp <= NithrakRules.PHASE_THREE ? 3 : hp <= NithrakRules.PHASE_TWO ? 2 : 1;
        if (due > bossPhase() && attackController.isIdle()) nextPhase(level);

        attackController.tick();
        EnemyAttack atk = attackController.currentAttack();
        int t = attackController.phaseTick();
        switch (attackController.phase()) {
            case TRANSITION -> {
                // it winds up round the hanging taproot and roars down at everyone
                orbit += 0.13F;
                steer(new Vec3(home.getX() + 0.5 + Math.cos(orbit) * 9, home.getY() + Math.min(17, 2 + t * 0.35), home.getZ() + 0.5 + Math.sin(orbit) * 9),
                        0.95, 14, 0.15);
                LivingEntity target = this.getTarget();
                if (t > NithrakRules.TRANSITION_TICKS / 2 && target != null) lookAt = target.getEyePosition();
            }
            case STAGGER -> lieLow(0.05);
            case IDLE -> swim();
            default -> {
                if (atk != null) act(level, atk, attackController.phase(), t);
            }
        }
    }

    // ---------------------------------------------------------------- moving

    /** The floor under a spot: the top of the solid ground nearest its own floor's height. */
    private double floorAt(double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(Mth.floor(x), home.getY() + 5, Mth.floor(z));
        if (solid(p)) return home.getY();      // inside a root or the wall
        for (int y = home.getY() + 5; y > home.getY() - 10; y--) {
            if (solid(p.setY(y - 1))) return y;
        }
        return home.getY();
    }

    private boolean solid(BlockPos p) {
        return !this.level().getBlockState(p).getCollisionShape(this.level(), p).isEmpty();
    }

    private Vec3 floor(Vec3 p, double up) {
        return new Vec3(p.x, floorAt(p.x, p.z) + up, p.z);
    }

    /** Pulls a spot back inside the hollow. */
    private Vec3 inside(Vec3 p) {
        double dx = p.x - home.getX() - 0.5, dz = p.z - home.getZ() - 0.5, d = Math.hypot(dx, dz);
        if (d <= NithrakRules.ROAM_RADIUS) return p;
        double k = NithrakRules.ROAM_RADIUS / d;
        return new Vec3(home.getX() + 0.5 + dx * k, p.y, home.getZ() + 0.5 + dz * k);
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

    private void applyMove(ServerLevel level) {
        if (heading.lengthSqr() < 0.01) return;
        this.setDeltaMovement(heading.scale(speed));
        this.hasImpulse = true;
        Vec3 look = heading;
        if (lookAt != null) {
            Vec3 to = lookAt.subtract(headCentre()).normalize();
            double dot = Mth.clamp(heading.dot(to), -1, 1), max = Math.toRadians(80);
            if (Math.acos(dot) <= max) look = to;
            else {
                Vec3 ortho = to.subtract(heading.scale(dot));
                if (ortho.lengthSqr() > 1.0E-5) look = heading.scale(Math.cos(max)).add(ortho.normalize().scale(Math.sin(max)));
            }
        }
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Math.asin(Mth.clamp(look.y, -1, 1)) * Mth.RAD_TO_DEG);
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 18F));
        this.setXRot(Mth.approachDegrees(this.getXRot(), pitch, 16F));
        this.yBodyRot = this.yHeadRot = this.getYRot();

        // the floor bursts wherever the head comes through it
        boolean under = solid(BlockPos.containing(headCentre()));
        if (under != headUnder) {
            headUnder = under;
            Vec3 at = floor(this.position(), 0.2);
            if (Math.abs(at.y - this.getY()) < 7) burst(level, at, under ? 60 : 110, under ? 1.6F : 2.4F);
        }
        if (under && this.tickCount % 14 == 0) {
            level.playSound(null, this.getX(), floorAt(this.getX(), this.getZ()), this.getZ(), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 1.4F, 0.5F);
        }
    }

    private void burst(ServerLevel level, Vec3 at, int amount, float volume) {
        BlockState state = level.getBlockState(BlockPos.containing(at.x, at.y - 0.8, at.z));
        if (!state.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, amount, 2.2, 0.5, 2.2, 0.35);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, amount / 6, 1.8, 0.2, 1.8, 0.03);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, volume, 0.5F);
    }

    /** Between attacks: round and round its prey, up through the floor and down again. */
    private void swim() {
        LivingEntity target = this.getTarget();
        double wave = NithrakRules.SWIM_MIDDLE + Math.sin(this.tickCount * 0.085) * NithrakRules.SWIM_WAVE;
        boolean hunting = target != null && target.isAlive();
        Vec3 c = hunting ? target.position() : Vec3.atBottomCenterOf(home);
        double bearing = Math.atan2(this.getZ() - c.z, this.getX() - c.x) + 0.6 * orbitDir;
        Vec3 to = inside(c.add(Math.cos(bearing) * NithrakRules.SWIM_RADIUS, 0, Math.sin(bearing) * NithrakRules.SWIM_RADIUS));
        steer(floor(to, wave), hunting ? NithrakRules.SWIM_SPEED : NithrakRules.SWIM_SPEED * 0.6, 9, 0.1);
    }

    /** Flat on the floor with its head in reach: how every attack ends. */
    private void lieLow(double crawl) {
        LivingEntity target = this.getTarget();
        Vec3 ahead = inside(this.position().add(heading.multiply(1, 0, 1).scale(7)));
        double y = floorAt(this.getX(), this.getZ()) + 0.2;
        steer(new Vec3(ahead.x, y, ahead.z), Math.abs(this.getY() - y) > 2.5 ? 0.75 : crawl, 16, 0.18);
        if (target != null) lookAt = target.position().add(0, 0.8, 0);
    }

    private void act(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t) {
        LivingEntity target = this.getTarget();
        Vec3 tp = target != null ? target.position() : locked;
        Vec3 flat = this.position().subtract(tp).multiply(1, 0, 1);
        Vec3 away = flat.lengthSqr() > 0.01 ? flat.normalize() : new Vec3(1, 0, 0);
        Vec3 toward = locked.subtract(lockedFrom).multiply(1, 0, 1);
        toward = toward.lengthSqr() > 0.01 ? toward.normalize() : away.scale(-1);

        if (phase == EnemyAttackPhase.RECOVER || phase == EnemyAttackPhase.END_POSE) {
            if ("breach".equals(atk.id()) && phase == EnemyAttackPhase.RECOVER && t < 26) {
                steer(floor(inside(this.position().add(toward.scale(8))), 3), 0.9, 15, 0.1);          // comes round and up again
            } else if ("root_fall".equals(atk.id()) || "breach".equals(atk.id()) && phase == EnemyAttackPhase.END_POSE) {
                steer(floor(inside(this.position().add(heading.scale(8))), 1), 0.9, 12, 0.1);
            } else {
                lieLow(NithrakRules.REST_SPEED);
            }
            return;
        }
        boolean windup = phase == EnemyAttackPhase.WINDUP, signal = phase == EnemyAttackPhase.SIGNAL, strike = phase == EnemyAttackPhase.STRIKE;
        switch (atk.id()) {
            case "erupt" -> erupt(level, atk, tp, windup ? t : 100, signal, strike ? t : -1);
            case "erupt_chain" -> {
                int k = t % NithrakRules.CHAIN_TICKS;
                if (!strike) erupt(level, atk, tp, t, signal, -1);
                else {
                    if (k == NithrakRules.CHAIN_LOCK) locked = tp;
                    erupt(level, atk, tp, k, k >= NithrakRules.CHAIN_LOCK && k < NithrakRules.CHAIN_LOCK + 6, k - NithrakRules.CHAIN_LOCK - 6);
                }
            }
            case "lunge" -> {
                if (windup) {
                    // comes up out of the floor and draws its neck back like a snake
                    steer(floor(inside(tp.add(away.scale(17))), t < 12 ? 2 : 6.5), t < 16 ? 0.95 : 0.25, 16, 0.18);
                    lookAt = tp.add(0, 1, 0);
                } else if (signal) {
                    steer(this.position().add(away.scale(4)).add(0, 2, 0), 0.22, 10, 0.3);
                    lookAt = locked;
                } else if (strike) {
                    Vec3 end = locked.add(toward.scale(NithrakRules.LUNGE_PAST));
                    steer(new Vec3(end.x, floorAt(this.getX(), this.getZ()) + 0.3, end.z), NithrakRules.LUNGE_SPEED, t < 4 ? 40 : 6, 0.5);
                    bite(level, atk);
                    if (caughtIn(level)) return;
                    Vec3 in = inside(this.position());
                    if (in.distanceToSqr(this.position()) > 16) speed *= 0.6;
                }
            }
            case "breach" -> {
                if (windup) steer(floor(inside(tp.add(away.scale(NithrakRules.BREACH_SPAN + 3))), NithrakRules.DEEP), 1.25, 18, 0.2);
                else if (signal) steer(this.position().add(toward.scale(3)).add(0, 6, 0), 0.4, 24, 0.3);
                else if (strike) {
                    double k = (t + 5) / (double) atk.strike();
                    Vec3 at = lockedFrom.lerp(locked.add(toward.scale(NithrakRules.BREACH_SPAN)), Math.min(1.1, k));
                    double y = Mth.lerp(k, -7, -10) + Math.sin(Math.min(Math.PI * 1.2, k * Math.PI)) * (NithrakRules.BREACH_HEIGHT + 8);
                    boolean above = this.getY() > floorAt(this.getX(), this.getZ()) - 1;
                    steer(new Vec3(at.x, home.getY() + y, at.z), NithrakRules.BREACH_SPEED, 22, 0.35);
                    bite(level, atk);
                    brush(level, atk);
                    if (above && !landed && heading.y < -0.3 && this.getY() + heading.y * speed < floorAt(this.getX(), this.getZ()) + 0.5) plunge(level, atk);
                }
            }
            case "crush" -> {
                if (windup) {
                    steer(floor(inside(tp.add(away.scale(11))), t < 10 ? 0 : 15), t < 10 ? 1.1 : 0.8, 24, 0.2);
                    lookAt = t > 12 ? tp : null;
                } else if (signal) {
                    steer(this.position().add(away.scale(2)).add(0, 5, 0), 0.16, 12, 0.3);
                    lookAt = locked;
                } else if (strike) {
                    Vec3 end = locked.add(toward.scale(3));
                    steer(new Vec3(end.x, floorAt(end.x, end.z), end.z), 2.3, 45, 0.6);
                    if (!landed && this.getY() < floorAt(this.getX(), this.getZ()) + 1.2) crush(level, atk, toward);
                }
            }
            case "shard_spit" -> {
                steer(floor(inside(tp.add(away.scale(18))), 7), windup && t < 18 ? 0.95 : 0.12, 16, 0.2);
                lookAt = tp.add(0, 1, 0);
                if (windup && t > 10) {
                    Vec3 m = mouth();
                    level.sendParticles(Fx.inflow(VIOLET, 1.4F), m.x, m.y, m.z, 5, 1.8, 1.8, 1.8, 0.0);
                }
                if (strike && t % 6 == 0 && t < atk.strike() - 4) spit(level, tp, t / 6);
            }
            case "root_fall" -> {
                orbit += 0.09F * orbitDir;
                Vec3 c = Vec3.atBottomCenterOf(home);
                steer(c.add(Math.cos(orbit) * 13, NithrakRules.BREACH_HEIGHT + 9, Math.sin(orbit) * 13), 0.95, 15, 0.12);
                if (strike) {
                    Vec3 m = mouth();
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), m.x, m.y, m.z, 8, 1.4, 1, 1.4, 0.1);
                    if (t % 5 == 0) level.playSound(null, m.x, m.y, m.z, SoundEvents.BASALT_BREAK, SoundSource.HOSTILE, 2.5F, 0.5F);
                    if (t % 7 == 0) dropRoof(level, tp);
                }
            }
            default -> swim();
        }
    }

    // ---------------------------------------------------------------- strikes

    private Vec3 mouth() {
        return headCentre().add(this.getLookAngle().scale(NithrakRules.MOUTH_FORWARD));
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

    private void bite(ServerLevel level, EnemyAttack atk) {
        Vec3 m = headCentre().add(this.getLookAngle().scale(NithrakRules.MOUTH_FORWARD * 0.6));
        for (LivingEntity v : victims(level, m, NithrakRules.BITE_RADIUS)) land(level, atk, v, 1F, headCentre(), 100, 0.3);
    }

    /** Nobody can stand inside it: the body shoves whoever it overlaps out to the nearer side. */
    private void shoulderAside(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            Vec3 c = p.position().add(0, p.getBbHeight() * 0.5, 0), at = headCentre(), ahead = at, along = heading;
            double r = NithrakRules.HEAD_SIZE * 0.5;
            for (int i = 0; i < NithrakRules.LINKS && body[i] != null; i++) {
                Vec3 d = body[i].subtract(ahead);
                Vec3 on = ahead.add(d.scale(Mth.clamp(c.subtract(ahead).dot(d) / Math.max(1.0E-3, d.lengthSqr()), 0, 1)));
                if (on.distanceToSqr(c) < at.distanceToSqr(c)) {
                    at = on;
                    r = NithrakRules.LINK_HITBOX * 0.5 * NithrakRules.girth(i);
                    along = d;
                }
                ahead = body[i];
            }
            double deep = r + 0.7 - at.distanceTo(c);
            if (deep <= 0) continue;
            // sideways off a body lying along the floor, straight away from one standing up out of it
            Vec3 side = new Vec3(-along.z, 0, along.x);
            Vec3 out = c.subtract(at).multiply(1, 0, 1);
            if (side.lengthSqr() > along.lengthSqr() * 0.3) out = side.normalize().scale(out.dot(side) >= 0 ? 1 : -1);
            else if (out.lengthSqr() < 0.01) out = new Vec3(1, 0, 0);
            Vec3 push = out.normalize().scale(Math.min(0.55, 0.18 + deep * 0.2));
            p.setDeltaMovement(push.x, p.getDeltaMovement().y, push.z);
            p.hurtMarked = true;
        }
    }

    /** The body itself, sweeping past in a leap. */
    private void brush(ServerLevel level, EnemyAttack atk) {
        for (int i = 0; i < body.length; i++) {
            double r = NithrakRules.LINK_HITBOX * 0.5 * (i < NithrakRules.LINKS ? NithrakRules.girth(i) : 0.6);
            for (LivingEntity v : victims(level, body[i], r)) land(level, atk, v, 0.5F, body[i], 30, 0.15);
        }
    }

    /**
     * Follows under the prey while the stone over it shakes, stops dead under one spot, then comes straight up through it.
     * {@code follow} counts the chase; {@code up} counts from the moment it lets go, below zero until then.
     */
    private void erupt(ServerLevel level, EnemyAttack atk, Vec3 tp, int follow, boolean held, int up) {
        if (up >= 0) {
            steer(new Vec3(locked.x, home.getY() + 40, locked.z), up < 9 ? NithrakRules.ERUPT_SPEED : 0.7, 70, 0.6);
            double y = floorAt(locked.x, locked.z);
            if (up < 12 && mouth().y > y - 1.5 && headCentre().y < y + 5) {
                for (LivingEntity v : victims(level, new Vec3(locked.x, y + 1, locked.z), NithrakRules.ERUPT_RADIUS)) land(level, atk, v, 1F, new Vec3(locked.x, y, locked.z), 12, 1.0);
            }
            return;
        }
        Vec3 spot = held ? locked : tp;
        steer(floor(spot, NithrakRules.DEEP), held ? 0.35 : 1.35, 30, 0.3);
        Vec3 at = floor(spot, 0.15);
        double size = held ? 1.4 : 2.6;
        BlockState state = level.getBlockState(BlockPos.containing(at.x, at.y - 0.8, at.z));
        if ((held || follow > 8) && !state.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, held ? 22 : 9, size, 0.05, size, held ? 0.3 : 0.12);
            if (held) level.sendParticles(Fx.streak(VIOLET, 1.4F), at.x, at.y + 0.4, at.z, 3, size, 0.2, size, 0.15);
        }
        if (this.tickCount % (held ? 3 : 7) == 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, held ? 2.2F : 1.2F, held ? 0.6F : 0.45F);
    }

    private void plunge(ServerLevel level, EnemyAttack atk) {
        landed = true;
        Vec3 at = floor(this.position(), 0.2);
        shock(level, at, NithrakRules.PLUNGE_RADIUS);
        for (LivingEntity v : victims(level, at, NithrakRules.PLUNGE_RADIUS)) {
            if (v.onGround()) land(level, atk, v, 0.7F, at, 20, 0.45);       // jump it, roll it, or be elsewhere
        }
    }

    private void crush(ServerLevel level, EnemyAttack atk, Vec3 toward) {
        landed = true;
        for (double d = -3; d <= NithrakRules.CRUSH_LENGTH; d += 1.5) {
            Vec3 at = floor(lockedFrom.add(toward.scale(d)), 0.2);
            BlockState state = level.getBlockState(BlockPos.containing(at.x, at.y - 0.8, at.z));
            if (!state.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 16, 2.4, 0.1, 2.4, 0.3);
            for (LivingEntity v : victims(level, at.add(0, 1, 0), NithrakRules.CRUSH_WIDTH)) land(level, atk, v, 1F, lockedFrom, 100, 0.35);
        }
        shock(level, floor(this.position(), 0.2), 6);
    }

    private void shock(ServerLevel level, Vec3 at, double r) {
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI * 2 / 36;
            level.sendParticles(ParticleTypes.CLOUD, at.x + Math.cos(a) * 2, at.y + 0.1, at.z + Math.sin(a) * 2, 0, Math.cos(a), 0.04, Math.sin(a), r * 0.09);
        }
        burst(level, at, 90, 2.4F);
    }

    /** A fan of crystal, the middle one led onto the prey's path; each volley leans the other way. */
    private void spit(ServerLevel level, Vec3 tp, int volley) {
        Vec3 from = mouth();
        LivingEntity target = this.getTarget();
        Vec3 lead = target != null ? target.getDeltaMovement().multiply(NithrakRules.SHARD_FLIGHT * 0.8, 0, NithrakRules.SHARD_FLIGHT * 0.8) : Vec3.ZERO;
        Vec3 d = tp.add(lead).subtract(from).multiply(1, 0, 1);
        for (int i = -2; i <= 2; i++) {
            Vec3 at = floor(from.multiply(1, 0, 1).add(0, tp.y, 0).add(d.yRot((float) (i * 0.26 + (volley % 2 == 0 ? 0 : 0.13)))), 0);
            falling.add(new Falling("shard_spit", from, at, this.tickCount + NithrakRules.SHARD_FLIGHT, NithrakRules.SHARD_FLIGHT, NithrakRules.SHARD_RADIUS));
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 2.5F, 0.6F);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 2.5F, 0.5F);
    }

    /** Knots of dead root come down on the prey and round it. */
    private void dropRoof(ServerLevel level, Vec3 tp) {
        for (int i = 0; i < 3; i++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 5 + this.random.nextDouble() * 9;
            Vec3 at = floor(inside(tp.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 0);
            falling.add(new Falling("root_fall", at, at, this.tickCount + NithrakRules.ROCK_FALL_TICKS, NithrakRules.ROCK_FALL_TICKS, NithrakRules.ROCK_RADIUS));
            // a block falls about 25 blocks in ROCK_FALL_TICKS; under a lower roof it starts lower and just lands first
            BlockPos top = BlockPos.containing(at.x, at.y + 1, at.z);
            int up = 0;
            while (up < 24 && level.getBlockState(top.above(up + 1)).getCollisionShape(level, top.above(up + 1)).isEmpty()) up++;
            for (BlockPos off : new BlockPos[]{BlockPos.ZERO, new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, -1, 0)}) {
                FallingBlockEntity rock = FallingBlockEntity.fall(level, top.above(up).offset(off), Blocks.BASALT.defaultBlockState());
                rock.disableDrop();
            }
        }
    }

    /** Everything on its way down: drawn as it travels, its landing spot marked, then it hits. */
    private void tickFalling(ServerLevel level) {
        falling.removeIf(f -> {
            int left = f.landsAt - this.tickCount;
            boolean shard = "shard_spit".equals(f.attack);
            BlockState stuff = (shard ? Blocks.AMETHYST_BLOCK : Blocks.BASALT).defaultBlockState();
            if (left > 0) {
                if (shard) {
                    double k = 1 - left / (double) f.flight;
                    Vec3 p = f.from.lerp(f.at, k).add(0, Math.sin(k * Math.PI) * 3.0, 0);
                    level.sendParticles(Fx.shard(VIOLET, 2.6F), p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.01);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stuff), p.x, p.y, p.z, 4, 0.15, 0.15, 0.15, 0.02);
                    level.sendParticles(Fx.glow(VIOLET, 0.8F), f.at.x, f.at.y + 0.1, f.at.z, 1, f.radius * 0.4, 0, f.radius * 0.4, 0);
                } else {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, stuff), f.at.x, f.at.y + 5, f.at.z, 3, f.radius * 0.5, 2.5, f.radius * 0.5, 0);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stuff), f.at.x, f.at.y + 0.1, f.at.z, 3, f.radius * 0.5, 0, f.radius * 0.5, 0.02);
                }
                return false;
            }
            EnemyAttack atk = com.projectzero.combat.enemy.EnemyAttackRegistry.get(MOB_KEY, f.attack);
            if (atk != null) {
                for (LivingEntity v : victims(level, f.at.add(0, 0.8, 0), f.radius)) land(level, atk, v, 1F, f.at, 10, 0.2);
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stuff), f.at.x, f.at.y + 0.3, f.at.z, shard ? 24 : 50, f.radius * 0.5, 0.4, f.radius * 0.5, 0.3);
            level.playSound(null, f.at.x, f.at.y, f.at.z, shard ? SoundEvents.AMETHYST_BLOCK_BREAK : SoundEvents.BASALT_BREAK, SoundSource.HOSTILE, 1.8F, 0.6F);
            return true;
        });
    }

    // ---------------------------------------------------------------- the great roots

    /** True once a lunge has run its tusks into a great root: it hangs there, caught. */
    private boolean caughtIn(ServerLevel level) {
        BlockPos at = null;
        Vec3 look = this.getLookAngle();
        for (double d = 2; d <= NithrakRules.MOUTH_FORWARD + 1 && at == null; d += 1) {
            BlockPos p = BlockPos.containing(headCentre().add(look.scale(d)).add(0, -0.5, 0));
            if (level.getBlockState(p).is(Blocks.POLISHED_BASALT)) at = p;
        }
        if (at == null) return false;
        ServerPlayer lured = this.getTarget() instanceof ServerPlayer sp ? sp : null;
        attackController.cancelCurrentAttack();
        attackController.putCooldown("lunge", 160);
        caughtTicks = NithrakRules.CAUGHT_TICKS;
        this.entityData.set(DATA_CAUGHT, true);
        speed = 0;
        PoiseService.damagePoise(this, PoiseService.maxPoise(this) * NithrakRules.CAUGHT_POISE, lured);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.POLISHED_BASALT.defaultBlockState()),
                at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 120, 1.4, 1.4, 1.4, 0.4);
        level.playSound(null, at, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.4F);
        level.playSound(null, at, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2.0F, 0.9F);
        if (!taughtRoots) {
            taughtRoots = true;
            tell(level, "message.projectzero.nithrak.caught");
        }
        return true;
    }

    private void tickCaught(ServerLevel level) {
        caughtTicks--;
        speed = 0;
        // wrenches at the root in bouts, harder as it works loose
        int bout = caughtTicks % 22;
        if (bout < 7) {
            float pull = (bout % 2 == 0 ? 1F : -1F) * (caughtTicks < 40 ? 5F : 2.5F);
            this.setYRot(this.getYRot() + pull);
            this.yBodyRot = this.yHeadRot = this.getYRot();
            Vec3 m = mouth();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.POLISHED_BASALT.defaultBlockState()), m.x, m.y, m.z, 8, 0.8, 0.8, 0.8, 0.1);
            if (bout == 0) level.playSound(null, m.x, m.y, m.z, SoundEvents.BASALT_BREAK, SoundSource.HOSTILE, 2F, 0.5F);
        }
        if (caughtTicks > 0) return;
        this.entityData.set(DATA_CAUGHT, false);
        heading = this.getLookAngle().multiply(-1, 0, -1).add(0, -1.2, 0).normalize();      // tears free, back and down
        burst(level, mouth(), 80, 1.8F);
    }

    // ---------------------------------------------------------------- phases

    private void nextPhase(ServerLevel level) {
        int phase = bossPhase() + 1;
        this.entityData.set(DATA_BOSS_PHASE, phase);
        attackController.startTransition(NithrakRules.TRANSITION_TICKS);
        refillPoise();
        level.playSound(null, home, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 5.0F, 0.5F);
        level.playSound(null, home, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4.0F, 0.5F);
        tell(level, phase == 2 ? "message.projectzero.nithrak.phase_two" : "message.projectzero.nithrak.phase_three");
    }

    private void tell(ServerLevel level, String key) {
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(key).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceTo(Vec3.atBottomCenterOf(home)) <= NithrakRules.ARENA_RADIUS) p.sendSystemMessage(line);
        }
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    /** Client: stone jumps over any part of it that lies just under the floor, and it crumbles as it dies. */
    private void clientDust() {
        if (body[0] == null) return;
        Level level = this.level();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int n = 0; n < 6; n++) {
            int i = this.random.nextInt(NithrakRules.LINKS);
            Vec3 b = body[i];
            if (b.distanceToSqr(bodyOld[i]) < 0.02) continue;
            double x = b.x + this.random.nextGaussian() * 1.4, z = b.z + this.random.nextGaussian() * 1.4;
            p.set(x, b.y, z);
            if (!solid(p)) continue;
            for (int up = 0; up < 6; up++) {
                BlockState state = level.getBlockState(p);
                p.move(0, 1, 0);
                if (solid(p)) continue;
                for (int k = 0; k < 4; k++) {
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), true, x + this.random.nextGaussian() * 0.5, p.getY() + 0.1, z + this.random.nextGaussian() * 0.5,
                            0, 0.25 + this.random.nextDouble() * 0.2, 0);
                }
                break;
            }
        }
        if (this.isDeadOrDying()) {
            int i = Mth.clamp((int) (NithrakRules.LINKS * (1F - this.deathTime / (NithrakRules.DEATH_TICKS * 0.85F))), 0, NithrakRules.LINKS - 1);
            Vec3 b = body[i];
            for (int n = 0; n < 30; n++) {
                BlockState s = (n % 4 == 0 ? Blocks.AMETHYST_BLOCK : Blocks.BASALT).defaultBlockState();
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), true, b.x + this.random.nextGaussian() * 1.5, b.y + this.random.nextGaussian() * 1.5, b.z + this.random.nextGaussian() * 1.5, 0, 0.1, 0);
            }
            if (this.deathTime % 5 == 0) level.playLocalSound(b.x, b.y, b.z, SoundEvents.BASALT_BREAK, SoundSource.HOSTILE, 2F, 0.5F, false);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= NithrakRules.DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    // ---------------------------------------------------------------- attack framework

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.WINDUP) {
            lastHit.clear();
            landed = false;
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
        }
    }

    @Override public int windupAdjustment(EnemyAttack attack) { return -3 * (bossPhase() - 1); }

    /** Every strike here follows the drawn body ({@link #land}), so the framework's own cone never hits. */
    @Override public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) { return false; }
    @Override public boolean applyLungeDuringAttack(EnemyAttack attack) { return false; }
    @Override public boolean lockFacingDuringAttack() { return false; }
    @Override public int attackTokenCost(EnemyAttack attack) { return 2; }

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int t) { this.entityData.set(DATA_PHASE_TICK, t); }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    @Override public String debugLabel() { return "Nithrak"; }

    // ---------------------------------------------------------------- reset & saving

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.entityData.set(DATA_CAUGHT, false);
        this.caughtTicks = 0;
        this.taughtRoots = false;
        this.falling.clear();
        this.setTarget(null);
        this.attackController.reset();
        refillPoise();
        // no teleport: its idle round brings it home, so the body never snaps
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
        if (tag.contains("BossPhase")) this.entityData.set(DATA_BOSS_PHASE, Mth.clamp(tag.getInt("BossPhase"), 1, 3));
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());   // stone all through: same matchups as its affinity file
        if (this.hasCustomName()) bossEvent.setName(this.getDisplayName());
    }
}
