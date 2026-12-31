package com.projectzero.mobs.elder;

import com.projectzero.affinity.AilmentService;
import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.enemy.EnemyAttackRegistry;
import com.projectzero.den.shade.Shades;
import com.projectzero.fx.Fx;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.lairs.ArenaRules;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmKind;
import com.projectzero.mobs.drake.habits.WyrmHabitGoal;
import com.projectzero.mobs.flight.BreathStream;
import com.projectzero.skills.SkillFx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An ancient dragon (DESIGN-DOCUMENT.md §22k): Ashkarron, Merrowgast, Caelthrax or Isvarth. One class for all four; what
 * its breath is made of decides its own art.
 * <ul>
 *     <li><b>Wild</b> it is a world boss with an open arena. On the ground it walks, bites, rakes, slams its tail and
 *     sweeps its breath. In the air each attack is one whole flight. Hurt enough in one flight, it falls.</li>
 *     <li><b>Raised</b> by the Umbral Monarch it is one of their host ({@code den/shade}): much smaller, flown like any
 *     tamed drake, and it can rise under a falling rider and catch them.</li>
 * </ul>
 */
public class AncientDragonEntity extends AbstractWyrmEntity implements BossHitPart.Owner, LairLord {
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(AncientDragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_RAISED =
            SynchedEntityData.defineId(AncientDragonEntity.class, EntityDataSerializers.BOOLEAN);

    /** Something on its way down to {@code at}. */
    private record Glob(Vec3 from, Vec3 at, int landsAt) {}
    /** Ground that burns or poisons until {@code until}. */
    private record Pool(Vec3 at, double radius, int until) {}
    /** A place about to burst, or a bolt that follows someone until it locks. */
    private static final class Mark {
        final @Nullable UUID who;
        final int due;
        Vec3 at;

        Mark(@Nullable UUID who, Vec3 at, int due) {
            this.who = who;
            this.at = at;
            this.due = due;
        }
    }

    private final ServerBossEvent bossEvent;
    private final BossHitPart<AncientDragonEntity> head, neck, hips, tail, tailEnd, leftWing, rightWing;
    private final BossHitPart<?>[] parts;

    private boolean homeSet, touchedDown, flying;
    private BlockPos home = BlockPos.ZERO;
    private Vec3 locked = Vec3.ZERO, flightFrom = Vec3.ZERO, flightTo = Vec3.ZERO;
    private float hurtInFlight;
    private int lessons;
    private final List<Glob> globs = new ArrayList<>();
    private final List<Pool> pools = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    private final List<double[]> rings = new ArrayList<>();
    private final List<Vec3> refuges = new ArrayList<>();
    private final Map<UUID, Integer> lastHit = new HashMap<>();

    // raised only
    private int rising, sinking, catching;
    private double riseTo;

    public AncientDragonEntity(EntityType<? extends Monster> type, Level level, WyrmKind kind) {
        super(type, level, kind);
        this.xpReward = 900;
        this.bossEvent = new ServerBossEvent(type.getDescription(), barColor(), BossEvent.BossBarOverlay.PROGRESS);
        head = new BossHitPart<>(this, "head", 3.6F, 3.4F, AncientDragonRules.HEAD_MULT);
        neck = new BossHitPart<>(this, "neck", 3.4F, 5.0F, 1.0F);
        hips = new BossHitPart<>(this, "haunches", 5.0F, 7.5F, 0.9F);
        tail = new BossHitPart<>(this, "tail", 3.8F, 3.0F, AncientDragonRules.TAIL_MULT);
        tailEnd = new BossHitPart<>(this, "tail_end", 3.4F, 2.6F, AncientDragonRules.TAIL_MULT);
        leftWing = new BossHitPart<>(this, "left_wing", 6.0F, 3.4F, AncientDragonRules.WING_MULT);
        rightWing = new BossHitPart<>(this, "right_wing", 6.0F, 3.4F, AncientDragonRules.WING_MULT);
        this.parts = new BossHitPart<?>[]{head, neck, hips, tail, tailEnd, leftWing, rightWing};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.BEAST.name());
        this.goalSelector.removeAllGoals(g -> g instanceof WyrmHabitGoal);
    }

    public static AttributeSupplier.Builder createAttributes(WyrmKind kind) {
        return attributesFor(kind)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, AncientDragonRules.STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 80.0);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BOSS_PHASE, 1);
        builder.define(DATA_RAISED, false);
    }

    /** True for the four of them. */
    public static boolean isOne(EntityType<?> type) {
        for (WyrmKind k : WyrmKind.values()) if (k.isAncient() && k.entityType() == type) return true;
        return false;
    }

    // ---------------------------------------------------------------- what it is made of

    @Override
    public BreathStream.Element breathElement() {
        return switch (kind) {
            case ASHKARRON -> BreathStream.Element.FIRE;
            case MERROWGAST -> BreathStream.Element.VENOM;
            case CAELTHRAX -> BreathStream.Element.STORM;
            default -> BreathStream.Element.FROST;
        };
    }

    private BossEvent.BossBarColor barColor() {
        return switch (breathElement()) {
            case FIRE -> BossEvent.BossBarColor.RED;
            case VENOM -> BossEvent.BossBarColor.GREEN;
            case STORM -> BossEvent.BossBarColor.PURPLE;
            case FROST -> BossEvent.BossBarColor.BLUE;
        };
    }

    private int color() {
        return switch (breathElement()) {
            case FIRE -> 0xFF7A22;
            case VENOM -> 0x9BD41C;
            case STORM -> 0xB08CFF;
            case FROST -> 0x9FE4FF;
        };
    }

    private ParticleOptions speck() {
        return switch (breathElement()) {
            case FIRE -> ParticleTypes.FLAME;
            case VENOM -> ParticleTypes.ITEM_SLIME;
            case STORM -> ParticleTypes.ELECTRIC_SPARK;
            case FROST -> ParticleTypes.SNOWFLAKE;
        };
    }

    private BlockState debris() {
        return (switch (breathElement()) {
            case FIRE -> Blocks.MAGMA_BLOCK;
            case VENOM -> Blocks.MUD;
            case STORM -> Blocks.CALCITE;
            case FROST -> Blocks.PACKED_ICE;
        }).defaultBlockState();
    }

    private SoundEvent burstSound() {
        return switch (breathElement()) {
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case VENOM -> SoundEvents.SLIME_BLOCK_BREAK;
            case STORM -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case FROST -> SoundEvents.GLASS_BREAK;
        };
    }

    // ---------------------------------------------------------------- size, parts, damage

    public boolean isRaised() { return this.entityData.get(DATA_RAISED); }

    @Override
    protected float fullSize() { return isRaised() ? AncientDragonRules.RAISED_SIZE : AncientDragonRules.SIZE; }

    /** 1 for a wild one. */
    private float bodyShare() { return this.getScale() / AncientDragonRules.SIZE; }

    @Override public float breathScale() { return Math.max(1F, this.getScale() / 1.8F) * (isRaised() ? 1F : 0.85F); }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;   // called from the Entity constructor before the parts exist
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public @Nullable PartEntity<?>[] getParts() { return parts; }
    @Override public boolean partsTouchable() { return !this.isVehicle(); }
    @Override public AABB getBoundingBoxForCulling() { return super.getBoundingBoxForCulling().inflate(30.0 * bodyShare(), 16.0 * bodyShare(), 30.0 * bodyShare()); }
    @Override public boolean shouldRenderAtSqrDistance(double distSq) { return distSq < 220.0 * 220.0; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean canFreeze() { return false; }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean isPushable() { return isRaised() && super.isPushable(); }
    @Override public int getHeadRotSpeed() { return 9; }
    @Override public int getMaxHeadYRot() { return 40; }

    /** A place on its body, in blocks at size 1: ahead, to its left, and up. */
    private Vec3 bodyPoint(double forward, double left, double up) {
        double s = this.getScale();
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        return new Vec3(this.getX() + (fx * forward + fz * left) * s, this.getY() + up * s, this.getZ() + (fz * forward - fx * left) * s);
    }

    private boolean headLow() {
        EnemyAttackPhase p = syncedAttackPhase();
        if (p == EnemyAttackPhase.STAGGER || this.isDeadOrDying()) return true;
        if (p != EnemyAttackPhase.STRIKE && p != EnemyAttackPhase.END_POSE && p != EnemyAttackPhase.RECOVER) return false;
        String id = syncedAttackId();
        return id.contains("bite") || id.startsWith("dive") && p != EnemyAttackPhase.STRIKE;
    }

    private boolean aloft() {
        WyrmKind.MoveState m = moveState();
        return m == WyrmKind.MoveState.FLYING || m == WyrmKind.MoveState.GLIDING;
    }

    private void placeParts() {
        boolean low = headLow(), fly = aloft();
        float share = bodyShare();
        for (BossHitPart<?> p : parts) p.resize(share);
        place(head, low ? bodyPoint(2.9, 0, 0.1) : bodyPoint(3.0, 0, fly ? 1.4 : 2.0));
        place(neck, bodyPoint(1.9, 0, low ? 0.6 : fly ? 1.1 : 1.3));
        place(hips, bodyPoint(-1.0, 0, 0.3));
        place(tail, bodyPoint(-2.4, 0, 0.9));
        place(tailEnd, bodyPoint(-3.8, 0, 0.9));
        double out = fly ? 2.2 : 1.1, up = fly ? 1.4 : 1.3;
        place(leftWing, bodyPoint(fly ? 0.5 : -0.3, out, up));
        place(rightWing, bodyPoint(fly ? 0.5 : -0.3, -out, up));
    }

    private static void place(BossHitPart<?> part, Vec3 at) { part.place(at.x, at.y, at.z); }

    @Override
    public Vec3 breathMouth() {
        if (this.isVehicle()) return this.getEyePosition().add(breathAim().scale(this.getScale() * 2.4));
        return bodyPoint(3.3, 0, aloft() ? 1.8 : 2.1);
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        return this.hurt(source, amount * (part == head && PoiseService.isStaggered(this) ? AncientDragonRules.DOWN_HEAD_MULT : part.damageMult));
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (attackController.phase() == EnemyAttackPhase.TRANSITION || rising > 0 || sinking > 0 || catching > 0) return true;
            if (isRaised() && source.getEntity() != null && source.getEntity().getUUID().equals(ownerId())) return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = this.getHealth();
        boolean landed = super.hurt(source, amount);
        if (!landed || isRaised() || !flying || !(this.level() instanceof ServerLevel level) || !this.isAlive()) return landed;
        hurtInFlight += Math.max(0F, before - this.getHealth());
        if (hurtInFlight < this.getMaxHealth() * AncientDragonRules.FALL_SHARE || attackController.phase() == EnemyAttackPhase.TRANSITION) return true;
        attackController.cancelCurrentAttack();
        PoiseService.forceStagger(this, source.getEntity() instanceof ServerPlayer p ? p : null, AncientDragonRules.FALL_STAGGER_TICKS);
        refuges.clear();
        ground();
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_HURT, SoundSource.HOSTILE, 5.0F, 0.6F);
        teach(level, 1, "message.projectzero.ancient.fell");
        return true;
    }

    // ---------------------------------------------------------------- life

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        setGrowth(Growth.ADULT);
        setHome(this.blockPosition());
        return res;
    }

    private void setHome(BlockPos pos) {
        this.home = pos.immutable();
        this.homeSet = true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        placeParts();
        if (!(this.level() instanceof ServerLevel level)) return;
        if (isRaised()) {
            tickRaised(level);
            return;
        }
        if (!homeSet) setHome(this.blockPosition());
        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, Vec3.atBottomCenterOf(home), AncientDragonRules.ARENA_RADIUS,
                    ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent).headroom = AncientDragonRules.ARENA_HEADROOM;
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(home));
        tickHazards(level);
        if (!this.isAlive()) return;
        float hp = this.getHealth() / this.getMaxHealth();
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0F, 1F));
        }
        int due = hp <= AncientDragonRules.PHASE_THREE ? 3 : hp <= AncientDragonRules.PHASE_TWO ? 2 : 1;
        if (due > bossPhase() && attackController.isIdle() && !PoiseService.isStaggered(this)) nextPhase(level);

        EnemyAttack atk = attackController.currentAttack();
        EnemyAttackPhase phase = attackController.phase();
        if (atk != null && inTheAir(atk.id())) fly(level, atk, phase, attackController.phaseTick());
        else {
            if (flying) ground();
            if (atk != null && phase == EnemyAttackPhase.STRIKE) {
                if ("sweep_breath".equals(atk.id())) breathe(level, atk);
                else if ("shriek_art".equals(atk.id())) art(level, atk, attackController.phaseTick());
            } else if (atk == null) stalk();
        }
        if (this.onGround()) {
            if (moveState() != WyrmKind.MoveState.GROUND && !flying) {
                if (!touchedDown) shake(level, 9.0);                         // a dive has shaken the ground already
                setMoveState(WyrmKind.MoveState.GROUND);
            }
        } else setMoveState(flying && this.getDeltaMovement().y > -0.35 ? WyrmKind.MoveState.FLYING : WyrmKind.MoveState.GLIDING);
        keepHome();
    }

    /** Walks straight at whoever it hunts: its arena is open ground, and no path finder has to carry a body this size. */
    private void stalk() {
        LivingEntity t = this.getTarget();
        if (t == null || !t.isAlive() || !attackController.isIdle() || !this.onGround()) return;
        face(t.position(), 5F);
        this.getLookControl().setLookAt(t, 9F, 40F);
        double d = this.distanceTo(t), angle = angleTo(t);
        if (d < AncientDragonRules.PREFERRED_RANGE || angle > 50) return;
        Vec3 at = inside(t.position());
        this.getMoveControl().setWantedPosition(at.x, this.getY(), at.z, 1.0);
    }

    private void keepHome() {
        double dx = this.getX() - (home.getX() + 0.5), dz = this.getZ() - (home.getZ() + 0.5), d = Math.hypot(dx, dz);
        if (d <= AncientDragonRules.ROAM_RADIUS) return;
        double k = AncientDragonRules.ROAM_RADIUS / d;
        this.setPos(home.getX() + 0.5 + dx * k, this.getY(), home.getZ() + 0.5 + dz * k);
    }

    private void nextPhase(ServerLevel level) {
        int phase = bossPhase() + 1;
        this.entityData.set(DATA_BOSS_PHASE, phase);
        attackController.startTransition(AncientDragonRules.TRANSITION_TICKS);
        refillPoise();
        level.playSound(null, this.getX(), this.getY() + 6, this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.7F);
        level.playSound(null, this.getX(), this.getY() + 6, this.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 5.0F, 0.6F);
        shake(level, 16.0);
        tell(level, "message.projectzero.ancient." + kind.id() + (phase == 2 ? ".phase_two" : ".phase_three"));
    }

    // ---------------------------------------------------------------- in the air

    private static boolean inTheAir(String id) {
        return switch (id) {
            case "dive_fall", "hover_spit", "strafe_breath", "doom_breath" -> true;
            default -> false;
        };
    }

    /** One attack in the air, from the leap to the landing. */
    private void fly(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t) {
        LivingEntity target = this.getTarget();
        Vec3 prey = target != null ? target.position() : locked, middle = Vec3.atBottomCenterOf(home);
        if (phase == EnemyAttackPhase.RECOVER || phase == EnemyAttackPhase.END_POSE) {
            settle(level, "dive_fall".equals(atk.id()));
            return;
        }
        boolean windup = phase == EnemyAttackPhase.WINDUP, strike = phase == EnemyAttackPhase.STRIKE;
        if (windup && t < 9) return;                                        // crouches first
        if (!flying && !touchedDown) {
            flying = true;
            hurtInFlight = 0;
            this.setNoGravity(true);
            this.setDeltaMovement(this.getDeltaMovement().add(0, 0.9, 0));
            shake(level, 13.0);
        }
        if (this.tickCount % 16 == 0) level.playSound(null, this.getX(), this.getY() + 4, this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 4.0F, 0.6F);
        switch (atk.id()) {
            case "dive_fall" -> {
                if (windup) glide(inside(prey).add(0, AncientDragonRules.DIVE_HEIGHT, 0), 0.95, 0.12);
                else if (!strike) {
                    this.setDeltaMovement(this.getDeltaMovement().scale(0.5).add(0, 0.03, 0));
                    circle(level, locked, AncientDragonRules.DIVE_RADIUS, 30, color());
                } else dive(level, atk);
            }
            case "hover_spit" -> {
                double a = this.tickCount * 0.03;
                Vec3 to = middle.add(Math.cos(a) * AncientDragonRules.HOVER_RING, AncientDragonRules.HOVER_HEIGHT, Math.sin(a) * AncientDragonRules.HOVER_RING);
                glide(to, 0.7, 0.1);
                face(windup ? to : prey, 6F);
                if (strike && t % AncientDragonRules.RAIN_INTERVAL == 0 && t < atk.strike() - 6) spit(level);
            }
            case "strafe_breath" -> strafe(level, atk, phase, t, middle);
            case "doom_breath" -> {
                glide(middle.add(0, AncientDragonRules.DOOM_HEIGHT, 0), 0.7, 0.12);
                if (t % 2 == 0) for (Vec3 r : refuges) circle(level, r, AncientDragonRules.REFUGE_RADIUS, 22, 0xFFF6D8);
                Vec3 m = breathMouth();
                if (!strike) {
                    if (t % 2 == 0) level.sendParticles(Fx.inflow(color(), 2.4F), m.x, m.y, m.z, 16, 5.0, 4.0, 5.0, 0.0);
                    if (t % 20 == 10) level.playSound(null, m.x, m.y, m.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 5.0F, 0.5F + t * 0.006F);
                    if (windup && t == 14) {
                        chooseRefuges(level, middle);
                        tell(level, "message.projectzero.ancient.doom");
                    }
                } else if (t == 2) doom(level, atk, middle);
            }
            default -> {}
        }
    }

    /** Eases toward a point: {@code speed} blocks a tick at most, slowing as it arrives. */
    private void glide(Vec3 to, double speed, double ease) {
        Vec3 d = to.subtract(this.position());
        double l = d.length();
        Vec3 want = l < 0.05 ? Vec3.ZERO : d.scale(Math.min(speed, l * 0.14) / l);
        this.setDeltaMovement(this.getDeltaMovement().lerp(want, ease * 2));
        this.hasImpulse = true;
    }

    private Vec3 inside(Vec3 p) {
        double dx = p.x - (home.getX() + 0.5), dz = p.z - (home.getZ() + 0.5), d = Math.hypot(dx, dz), most = AncientDragonRules.ROAM_RADIUS - 2;
        double k = d > most ? most / d : 1.0;
        return new Vec3(home.getX() + 0.5 + dx * k, home.getY(), home.getZ() + 0.5 + dz * k);
    }

    private void ground() {
        flying = false;
        this.setNoGravity(false);
    }

    private void settle(ServerLevel level, boolean dived) {
        if (this.onGround() || touchedDown) {
            if (!touchedDown && !dived) shake(level, 9.0);
            touchedDown = true;
            ground();
            return;
        }
        double drop = Mth.clamp((this.getY() - home.getY()) * 0.08, 0.24, 0.8);
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x * 0.85, -drop, v.z * 0.85);
        this.hasImpulse = true;
    }

    private void dive(ServerLevel level, EnemyAttack atk) {
        if (touchedDown) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 d = locked.subtract(this.position());
        double l = Math.max(0.01, d.length());
        this.setDeltaMovement(d.scale(Math.min(AncientDragonRules.DIVE_SPEED, l) / l));
        this.hasImpulse = true;
        level.sendParticles(Fx.streak(color(), 2.0F), this.getX(), this.getY() + 5, this.getZ(), 12, 4.0, 1.5, 4.0, 0.2);
        if (l > 1.8 && !this.onGround()) return;
        touchedDown = true;
        ground();
        this.setDeltaMovement(Vec3.ZERO);
        shake(level, AncientDragonRules.DIVE_RADIUS + 3, 0);
        burst(level, this.position().add(0, 0.6, 0), 140, 5.0);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1, this.getZ(), 7, 3, 0.5, 3, 0);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
        for (LivingEntity v : near(level, this.position(), AncientDragonRules.DIVE_RADIUS, 3.5)) {
            // a jump clears the shock at the rim, not the claws in the middle
            if (v.distanceToSqr(this.position()) > 36 && !v.onGround()) continue;
            land(level, atk, v, 1F, this.position(), 40, 0.3);
        }
        if (bossPhase() >= 2) leavePool(floorAt(level, this.position()), AncientDragonRules.POOL_RADIUS * 1.6);
    }

    private void spit(ServerLevel level) {
        Vec3 from = breathMouth();
        for (ServerPlayer p : fighters(level)) {
            Vec3 lead = p.position().add(p.getKnownMovement().multiply(10, 0, 10));
            for (int i = 0; i < 2; i++) {
                double a = this.random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 4 + this.random.nextDouble() * 6;
                globs.add(new Glob(from, floorAt(level, lead.add(Math.cos(a) * r, 0, Math.sin(a) * r)), this.tickCount + AncientDragonRules.RAIN_FALL_TICKS + i * 4));
            }
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 3.0F, 0.7F);
    }

    /** Swings out to the edge, then flies one straight line across, raking the ground under its jaw. */
    private void strafe(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 middle) {
        if (phase == EnemyAttackPhase.WINDUP) {
            if (flightFrom.equals(Vec3.ZERO)) {
                Vec3 off = this.position().subtract(middle).multiply(1, 0, 1);
                double a = off.lengthSqr() < 4 ? this.random.nextDouble() * Math.PI * 2 : Math.atan2(off.z, off.x);
                flightFrom = middle.add(Math.cos(a) * AncientDragonRules.STRAFE_REACH, AncientDragonRules.STRAFE_HEIGHT, Math.sin(a) * AncientDragonRules.STRAFE_REACH);
            }
            glide(flightFrom, 1.2, 0.14);
            face(t < 34 ? flightFrom : locked.equals(Vec3.ZERO) ? middle : locked, 8F);
            return;
        }
        if (phase == EnemyAttackPhase.SIGNAL) {
            Vec3 way = locked.subtract(this.position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1 ? middle.subtract(this.position()).multiply(1, 0, 1) : way;
            flightTo = inside(this.position().add(way.normalize().scale(AncientDragonRules.STRAFE_REACH * 2))).add(0, AncientDragonRules.STRAFE_HEIGHT, 0);
            this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
            for (int i = 0; i <= 24; i++) {
                Vec3 p = this.position().lerp(flightTo, i / 24.0);
                level.sendParticles(Fx.glow(color(), 1.3F), p.x, home.getY() + 1.2, p.z, 1, 0.8, 0.0, 0.8, 0.0);
            }
            face(flightTo, 14F);
            return;
        }
        Vec3 d = flightTo.subtract(this.position());
        double pace = flightTo.distanceTo(flightFrom) / Math.max(10, atk.strike() - 8);
        this.setDeltaMovement(d.length() < pace ? d.scale(0.3) : d.normalize().scale(pace));
        this.hasImpulse = true;
        if (d.length() < pace * 2) return;
        face(flightTo, 14F);
        Vec3 m = breathMouth();
        Vec3 hit = floorAt(level, new Vec3(m.x, home.getY(), m.z).add(d.multiply(1, 0, 1).normalize().scale(7)));
        burst(level, hit.add(0, 0.3, 0), 24, 2.2);
        if (t % 4 == 0) level.playSound(null, hit.x, hit.y, hit.z, burstSound(), SoundSource.HOSTILE, 2.2F, 0.7F);
        if (t % 6 == 0) leavePool(hit, AncientDragonRules.POOL_RADIUS);
        for (LivingEntity v : near(level, hit, AncientDragonRules.STRAFE_WIDTH, 3.0)) land(level, atk, v, 1F, hit, 40, 0.3);
    }

    private void chooseRefuges(ServerLevel level, Vec3 middle) {
        refuges.clear();
        double first = this.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < AncientDragonRules.REFUGES; i++) {
            double a = first + i * Math.PI * 2 / AncientDragonRules.REFUGES, r = AncientDragonRules.REFUGE_RING * (0.5 + this.random.nextDouble() * 0.5);
            refuges.add(floorAt(level, middle.add(Math.cos(a) * r, 0, Math.sin(a) * r)));
        }
    }

    private void doom(ServerLevel level, EnemyAttack atk, Vec3 middle) {
        for (int i = 0; i < 260; i++) {
            double a = i * 2.399963, r = Math.sqrt(i / 260.0) * AncientDragonRules.ARENA_RADIUS * 0.8;
            Vec3 at = middle.add(Math.cos(a) * r, 0.3, Math.sin(a) * r);
            if (safe(at)) continue;
            level.sendParticles(i % 3 == 0 ? new BlockParticleOption(ParticleTypes.BLOCK, debris()) : i % 3 == 1 ? speck() : Fx.shard(color(), 3F), at.x, at.y, at.z, 5, 0.8, 1.6, 0.8, 0.08);
        }
        level.playSound(null, middle.x, middle.y + 4, middle.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 6.0F, 0.5F);
        level.playSound(null, middle.x, middle.y + 4, middle.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.5F);
        for (ServerPlayer p : fighters(level)) if (!safe(p.position())) land(level, atk, p, 1F, middle, 40, 0.5);
        pools.removeIf(p -> refuges.stream().anyMatch(r -> r.distanceTo(p.at) < AncientDragonRules.REFUGE_RADIUS + p.radius));
        refuges.clear();
    }

    private boolean safe(Vec3 at) {
        return refuges.stream().anyMatch(r -> Math.hypot(r.x - at.x, r.z - at.z) <= AncientDragonRules.REFUGE_RADIUS + 0.4);
    }

    // ---------------------------------------------------------------- on the ground

    private void breathe(ServerLevel level, EnemyAttack atk) {
        Vec3 m = breathMouth(), aim = breathDirection();
        double flat = Math.max(0.05, aim.horizontalDistance()), dx = aim.x / flat, dz = aim.z / flat;
        Vec3 end = m.add(aim.scale(AncientDragonRules.BREATH_RANGE));
        HitResult wall = level.clip(new ClipContext(m, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            burst(level, wall.getLocation(), 12, 1.6);
            if (attackController.phaseTick() % 8 == 0 && bossPhase() >= 2) leavePool(floorAt(level, wall.getLocation()), AncientDragonRules.POOL_RADIUS);
        }
        double cos = Math.cos(Math.toRadians(AncientDragonRules.BREATH_HALF_WIDTH_DEGREES));
        for (ServerPlayer p : fighters(level)) {
            double px = p.getX() - this.getX(), pz = p.getZ() - this.getZ(), d = Math.hypot(px, pz);
            // under its neck nothing burns
            if (d > AncientDragonRules.BREATH_RANGE || d < 9 || (px * dx + pz * dz) / d < cos || p.getY() > home.getY() + 9) continue;
            if (!inSight(level, m, p)) {
                teach(level, 2, "message.projectzero.ancient.cover");
                continue;
            }
            land(level, atk, p, 1F, m, 30, 0);
        }
    }

    /** The stream swings across; from the air it falls ahead of the jaws. */
    @Override
    protected Vec3 breathDirection() {
        String id = syncedAttackId();
        if (isRaised() || this.isVehicle()) return super.breathDirection();
        EnemyAttack atk = attackController.currentAttack();
        boolean strike = attackController.phase() == EnemyAttackPhase.STRIKE;
        if ("sweep_breath".equals(id)) {
            float t = strike && atk != null ? Mth.clamp(attackController.phaseTick() / (float) Math.max(1, atk.strike()), 0F, 1F) : 0F;
            float turn = (float) Mth.lerp(t, AncientDragonRules.BREATH_SWEEP_DEGREES, -AncientDragonRules.BREATH_SWEEP_DEGREES);
            return Vec3.directionFromRotation(20F, this.getYRot() + turn);
        }
        if ("doom_breath".equals(id)) return Vec3.directionFromRotation(80F, this.getYRot());
        return Vec3.directionFromRotation(55F, this.getYRot());
    }

    /** What each of them does that no other does. */
    private void art(ServerLevel level, EnemyAttack atk, int t) {
        switch (breathElement()) {
            case FIRE -> {
                if (t % 9 == 1) for (ServerPlayer p : fighters(level)) marks.add(new Mark(null, floorAt(level, p.position().add(p.getKnownMovement().multiply(6, 0, 6))), this.tickCount + AncientDragonRules.ERUPTION_DELAY));
            }
            case VENOM -> {
                if (t % 6 == 1) {
                    double a = this.random.nextDouble() * Math.PI * 2, r = 6 + this.random.nextDouble() * 24;
                    marks.add(new Mark(null, floorAt(level, Vec3.atBottomCenterOf(home).add(Math.cos(a) * r, 0, Math.sin(a) * r)), this.tickCount + AncientDragonRules.ERUPTION_DELAY));
                }
                if (t == 4 || t == 28) for (ServerPlayer p : fighters(level)) marks.add(new Mark(null, floorAt(level, p.position()), this.tickCount + AncientDragonRules.ERUPTION_DELAY));
            }
            case STORM -> {
                if (t % 16 == 2) for (ServerPlayer p : fighters(level)) marks.add(new Mark(p.getUUID(), floorAt(level, p.position()), this.tickCount + AncientDragonRules.BOLT_DELAY));
                if (t == 2) teach(level, 4, "message.projectzero.ancient.spread");
            }
            case FROST -> {
                if (t % 15 == 2) {
                    rings.add(new double[]{this.getX(), this.getZ(), 4});
                    level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 4.0F, 0.5F);
                }
                if (t == 2) teach(level, 8, "message.projectzero.ancient.jump");
            }
        }
    }

    // ---------------------------------------------------------------- what lies about

    private void tickHazards(ServerLevel level) {
        EnemyAttack rain = EnemyAttackRegistry.get(kind.id(), "hover_spit"), own = EnemyAttackRegistry.get(kind.id(), "shriek_art");
        globs.removeIf(g -> {
            int left = g.landsAt - this.tickCount;
            if (left > 0) {
                double k = 1.0 - Math.min(1.0, left / (double) AncientDragonRules.RAIN_FALL_TICKS);
                Vec3 p = g.from.lerp(g.at, k).add(0, Math.sin(k * Math.PI) * 5, 0);
                level.sendParticles(Fx.glow(color(), 3.2F), p.x, p.y, p.z, 3, 0.25, 0.25, 0.25, 0.01);
                level.sendParticles(speck(), p.x, p.y, p.z, 4, 0.3, 0.3, 0.3, 0.02);
                if (left % 2 == 0) circle(level, g.at, AncientDragonRules.RAIN_RADIUS, 9, color());
                return false;
            }
            if (rain != null) for (LivingEntity v : near(level, g.at, AncientDragonRules.RAIN_RADIUS, 2.5)) land(level, rain, v, 1F, g.at, 10, 0.15);
            burst(level, g.at.add(0, 0.3, 0), 30, 1.3);
            level.playSound(null, g.at.x, g.at.y, g.at.z, burstSound(), SoundSource.HOSTILE, 1.8F, 0.8F);
            leavePool(g.at, AncientDragonRules.RAIN_RADIUS);
            return true;
        });
        for (Iterator<Mark> it = marks.iterator(); it.hasNext(); ) {
            Mark m = it.next();
            int left = m.due - this.tickCount;
            boolean bolt = m.who != null;
            if (bolt && left > AncientDragonRules.BOLT_LOCK && level.getPlayerByUUID(m.who) instanceof ServerPlayer p && p.isAlive()) m.at = floorAt(level, p.position());
            double r = bolt ? AncientDragonRules.BOLT_RADIUS : AncientDragonRules.ERUPTION_RADIUS;
            if (left > 0) {
                if (left % 2 == 0) circle(level, m.at, r, 14, color());
                level.sendParticles(bolt ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE, m.at.x, m.at.y + 0.2, m.at.z, 3, r * 0.4, 0.1, r * 0.4, 0.02);
                continue;
            }
            it.remove();
            if (own == null) continue;
            if (bolt) strikeBolt(level, own, m.at);
            else {
                for (LivingEntity v : near(level, m.at, r, 4)) land(level, own, v, 1F, m.at, 14, 0.7);
                for (int i = 0; i < 6; i++) level.sendParticles(speck(), m.at.x, m.at.y + i * 0.9, m.at.z, 16, r * 0.3, 0.4, r * 0.3, 0.08);
                burst(level, m.at.add(0, 0.4, 0), 40, r * 0.5);
                level.playSound(null, m.at.x, m.at.y, m.at.z, burstSound(), SoundSource.HOSTILE, 2.4F, 0.5F);
                leavePool(m.at, r);
            }
        }
        for (Iterator<double[]> it = rings.iterator(); it.hasNext(); ) {
            double[] r = it.next();
            double was = r[2];
            r[2] += AncientDragonRules.RING_SPEED;
            int pts = (int) (r[2] * 3.2);
            for (int i = 0; i < pts; i++) {
                double a = i * Math.PI * 2 / pts, x = r[0] + Math.cos(a) * r[2], z = r[1] + Math.sin(a) * r[2];
                level.sendParticles(i % 2 == 0 ? new BlockParticleOption(ParticleTypes.BLOCK, debris()) : ParticleTypes.SNOWFLAKE, x, home.getY() + 0.6, z, 2, 0.15, 0.35, 0.15, 0.04);
            }
            if (own != null) for (ServerPlayer p : fighters(level)) {
                double d = Math.hypot(p.getX() - r[0], p.getZ() - r[1]);
                if (d < was - 0.4 || d > r[2] + 0.4 || p.getY() > home.getY() + 1.85) continue;
                if (land(level, own, p, 1F, new Vec3(r[0], p.getY(), r[1]), 12, 0.2)) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
            }
            if (r[2] > AncientDragonRules.RING_MAX) it.remove();
        }
        float dose = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * AncientDragonRules.POOL_DAMAGE;
        pools.removeIf(p -> {
            if (this.tickCount >= p.until) return true;
            if ((this.tickCount + p.until) % 4 == 0) {
                level.sendParticles(speck(), p.at.x, p.at.y + 0.15, p.at.z, 5, p.radius * 0.45, 0.05, p.radius * 0.45, 0.01);
                level.sendParticles(Fx.glow(color(), 1.6F), p.at.x, p.at.y + 0.1, p.at.z, 3, p.radius * 0.45, 0.02, p.radius * 0.45, 0.0);
            }
            if ((this.tickCount + p.until) % 12 == 0) for (LivingEntity v : near(level, p.at, p.radius, 1.2)) {
                if (!v.onGround() || v.hurtTime > 0) continue;
                if (v.hurt(this.damageSources().indirectMagic(this, this), dose)) afflict(v);
            }
            return false;
        });
    }

    /** Only fire and venom stay where they fall. */
    private void leavePool(Vec3 at, double radius) {
        int ticks = switch (breathElement()) {
            case FIRE -> AncientDragonRules.POOL_TICKS_FIRE;
            case VENOM -> AncientDragonRules.POOL_TICKS_VENOM;
            default -> 0;
        };
        if (ticks == 0 || pools.size() > 24 || pools.stream().anyMatch(p -> p.at.distanceToSqr(at) < 4)) return;
        pools.add(new Pool(at, radius, this.tickCount + ticks));
    }

    /** Whoever stands under it is hit, and so is everyone standing close to them. */
    private void strikeBolt(ServerLevel level, EnemyAttack atk, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        burst(level, at.add(0, 0.4, 0), 30, 1.2);
        for (LivingEntity v : near(level, at, AncientDragonRules.BOLT_RADIUS, 4)) {
            if (!land(level, atk, v, 1F, at, 10, 0.3)) continue;
            for (ServerPlayer p : fighters(level)) {
                if (p == v || p.distanceToSqr(v) > AncientDragonRules.BOLT_ARC * AncientDragonRules.BOLT_ARC) continue;
                SkillFx.line(level, v.getBoundingBox().getCenter(), p.getBoundingBox().getCenter(), 0.4, ParticleTypes.ELECTRIC_SPARK);
                land(level, atk, p, 0.7F, v.position(), 10, 0.2);
            }
        }
    }

    // ---------------------------------------------------------------- shared by the attacks it runs itself

    private void face(Vec3 at, float most) {
        float yaw = (float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * Mth.RAD_TO_DEG) - 90F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, most));
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    private double angleTo(LivingEntity target) {
        float to = (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90F;
        return Math.abs(Mth.wrapDegrees(to - this.getYRot()));
    }

    private boolean inSight(ServerLevel level, Vec3 from, LivingEntity v) {
        return clear(level, from, v.getEyePosition()) || clear(level, from, v.position().add(0, v.getBbHeight() * 0.35, 0));
    }

    private boolean clear(ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private Vec3 floorAt(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(Mth.floor(at.x), home.getY() + 5, Mth.floor(at.z));
        for (int i = 0; i < 12 && level.getBlockState(p).getCollisionShape(level, p).isEmpty(); i++) p.move(0, -1, 0);
        return new Vec3(at.x, p.getY() + 1.0, at.z);
    }

    private List<ServerPlayer> fighters(ServerLevel level) {
        List<ServerPlayer> out = arenaPlayers(level);
        out.removeIf(Player::isCreative);
        return out;
    }

    private List<ServerPlayer> arenaPlayers(ServerLevel level) {
        double cx = home.getX() + 0.5, cz = home.getZ() + 0.5, r2 = AncientDragonRules.ARENA_RADIUS * AncientDragonRules.ARENA_RADIUS;
        return new ArrayList<>(level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.getY() < home.getY() + AncientDragonRules.ARENA_HEADROOM
                && p.getY() > home.getY() - 12 && (p.getX() - cx) * (p.getX() - cx) + (p.getZ() - cz) * (p.getZ() - cz) <= r2));
    }

    /** Players, shades and whatever else it is fighting, within {@code r} on the flat and {@code up} of the floor there. */
    private List<LivingEntity> near(ServerLevel level, Vec3 c, double r, double up) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, up, r), e -> {
            if (e == this || !e.isAlive() || e.isSpectator()) return false;
            if (e instanceof Player p ? p.isCreative() : e != this.getTarget() && !Shades.is(e)) return false;
            return Math.hypot(e.getX() - c.x, e.getZ() - c.z) <= r + e.getBbWidth() * 0.5;
        });
    }

    private void afflict(LivingEntity v) { AilmentService.applyElementalAilment(breathElement().tag, v, this); }

    private boolean land(ServerLevel level, EnemyAttack atk, LivingEntity v, float mult, Vec3 from, int again, double lift) {
        Integer last = lastHit.get(v.getUUID());
        if (last != null && this.tickCount - last < again) return false;
        if (v instanceof ServerPlayer sp && DodgeService.isInvulnerable(sp)) return false;
        lastHit.put(v.getUUID(), this.tickCount);
        if (!v.hurt(this.damageSources().mobAttack(this), (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * atk.damage() * mult))) return false;
        v.knockback(atk.knockback(), from.x - v.getX(), from.z - v.getZ());
        if (lift > 0) {
            v.push(0, lift, 0);
            v.hurtMarked = true;
        }
        if (!"dive_fall".equals(atk.id())) afflict(v);
        level.sendParticles(ParticleTypes.CRIT, v.getX(), v.getY(0.6), v.getZ(), 10, 0.4, 0.5, 0.4, 0.3);
        level.playSound(null, v.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.4F, 0.7F);
        return true;
    }

    private void burst(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, debris()), at.x, at.y, at.z, count, spread, spread * 0.5, spread, 0.2);
        level.sendParticles(speck(), at.x, at.y, at.z, Math.max(2, count / 3), spread, spread * 0.5, spread, 0.1);
        level.sendParticles(Fx.shard(color(), 2.0F), at.x, at.y, at.z, Math.max(1, count / 5), spread, spread * 0.5, spread, 0.12);
    }

    private void circle(ServerLevel level, Vec3 at, double r, int points, int rgb) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points + this.tickCount * 0.1;
            level.sendParticles(Fx.glow(rgb, 1.0F), at.x + Math.cos(a) * r, at.y + 0.2, at.z + Math.sin(a) * r, 1, 0.05, 0, 0.05, 0);
        }
    }

    /** Its weight on the ground, or the wind of its wings: dust thrown out in rings, and everyone close pushed back. */
    private void shake(ServerLevel level, double r) { shake(level, r, 0.6); }

    private void shake(ServerLevel level, double r, double push) {
        BlockState under = level.getBlockState(this.blockPosition().below());
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, under.isAir() ? debris() : under);
        double share = Math.max(0.35, bodyShare());
        for (double d = 4; d <= r; d += 3) {
            int pts = Math.max(12, (int) (d * 4));
            for (int i = 0; i < pts; i++) {
                double a = i * Math.PI * 2 / pts;
                level.sendParticles(dust, this.getX() + Math.cos(a) * d * share, this.getY() + 0.2, this.getZ() + Math.sin(a) * d * share, 3, 0.3, 0.15, 0.3, 0.12);
            }
        }
        if (!isRaised() && push > 0) for (LivingEntity v : near(level, this.position(), r, 4)) {
            Vec3 away = v.position().subtract(this.position()).multiply(1, 0, 1).normalize();
            v.push(away.x * push, 0.15, away.z * push);
            v.hurtMarked = true;
        }
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 4.0F, 0.4F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 4.0F, 0.5F);
    }

    // ---------------------------------------------------------------- attack framework

    @Override public String enemyMobKey() { return isRaised() ? kind.id() + "_raised" : kind.id(); }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    @Override public String debugLabel() { return kind.displayName(); }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (isRaised() || !(this.level() instanceof ServerLevel level)) return;
        if (phase == EnemyAttackPhase.WINDUP) {
            lastHit.clear();
            flightFrom = Vec3.ZERO;
            touchedDown = false;
            refuges.clear();
        }
        LivingEntity t = this.getTarget();
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            Vec3 at = t != null ? t.position() : bodyPoint(3, 0, 0);
            locked = "strafe_breath".equals(attack.id()) ? at : floorAt(level, inside(at));
        }
        if (phase == EnemyAttackPhase.STRIKE && attack.id().startsWith("shriek")) {
            Vec3 m = breathMouth();
            level.playSound(null, m.x, m.y, m.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.6F);
            SkillFx.shockwave(level, this.position().add(0, 0.4, 0), 3, 22, 10, SkillFx.dust(color(), 2F));
        }
        if (phase == EnemyAttackPhase.END_POSE && attack.id().startsWith("tail")) burst(level, bodyPoint(-3.6, 0, 0.1), 60, 5.0);
        if (phase == EnemyAttackPhase.STRIKE && attack.id().contains("buffet")) shake(level, 15);
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (attack.id().contains("breath")) afflict(target);
    }

    @Override public boolean canStartAttack(LivingEntity target) { return isRaised() ? rising <= 0 && sinking <= 0 : this.onGround(); }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if (isRaised()) return angleTo(target) <= 70 || attack.id().startsWith("tail");
        double angle = angleTo(target);
        if (inTheAir(attack.id())) return true;
        if (attack.id().startsWith("tail")) return angle >= AncientDragonRules.BEHIND_MIN_ANGLE;
        if (attack.id().contains("buffet") || attack.id().startsWith("shriek")) return true;
        return angle <= AncientDragonRules.FRONT_HALF_ANGLE;
    }

    /** What it runs itself is not also swung by the shared controller. */
    @Override
    public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        if (isRaised()) return defaultValid && !Shades.sameSide(this, candidate);
        String id = syncedAttackId();
        return defaultValid && !inTheAir(id) && !id.contains("breath") && !id.startsWith("shriek");
    }

    @Override public double verticalReach(EnemyAttack attack) { return isRaised() ? super.verticalReach(attack) : 3.0; }
    @Override public boolean invertAttackFacing(EnemyAttack attack) { return attack.id().startsWith("tail"); }
    @Override public boolean applyLungeDuringAttack(EnemyAttack attack) { return !inTheAir(attack.id()); }
    @Override public boolean lockFacingDuringAttack() { return !inTheAir(syncedAttackId()); }
    @Override public int attackTokenCost(EnemyAttack attack) { return isRaised() ? 1 : 2; }
    @Override public int windupAdjustment(EnemyAttack attack) { return isRaised() || inTheAir(attack.id()) ? 0 : -3 * (bossPhase() - 1); }

    // ---------------------------------------------------------------- raised

    /** It answered its Monarch. Called by {@code Shades.raise} before it joins the world. */
    public void becomeRaised(ServerPlayer owner) {
        this.entityData.set(DATA_RAISED, true);
        this.tameTo(owner);
        this.setSaddled(true);
        this.goalSelector.removeAllGoals(g -> true);
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.25, 4.5, 0.2F));
    }

    /** True while it comes or goes and has no time for anything else. */
    public boolean isBusy() { return rising > 0 || sinking > 0 || catching > 0 || this.isVehicle(); }

    /** Out of the ground where it stands now. */
    public void rise() {
        rising = AncientDragonRules.RISE_TICKS;
        riseTo = this.getY();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setPos(this.getX(), riseTo - this.getBbHeight() * 1.25, this.getZ());
        this.setMoveState(WyrmKind.MoveState.GLIDING);
    }

    /** Out of the ground far below its Monarch, wings folded, and up under them. */
    public void catchRider() {
        catching = AncientDragonRules.CATCH_TICKS;
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setMoveState(WyrmKind.MoveState.FLYING);
    }

    /** Down into the shadow again; {@code Shades} removes it when it is gone. */
    public void sink() {
        if (sinking > 0) return;
        sinking = AncientDragonRules.SINK_TICKS;
        this.ejectPassengers();
        this.noPhysics = true;
        this.setNoGravity(true);
        if (this.level() instanceof ServerLevel level) SkillFx.sigil(level, this.position().add(0, 0.1, 0), this.getBbWidth() * 1.6, 0x5A34D8);
    }

    private void tickRaised(ServerLevel level) {
        if (sinking > 0) {
            sinking--;
            this.setDeltaMovement(0, -this.getBbHeight() * 1.2 / AncientDragonRules.SINK_TICKS, 0);
            return;
        }
        if (rising > 0) {
            rising--;
            double k = 1.0 - rising / (double) AncientDragonRules.RISE_TICKS;
            double y = riseTo - this.getBbHeight() * 1.25 * (1 - k * k * (3 - 2 * k));
            this.setDeltaMovement(0, y - this.getY(), 0);
            if (rising % 2 == 0) level.sendParticles(ParticleTypes.SQUID_INK, this.getX(), riseTo + 0.1, this.getZ(), 10, this.getBbWidth() * 0.6, 0.1, this.getBbWidth() * 0.6, 0.05);
            if (rising > 0) return;
            this.setPos(this.getX(), riseTo + 0.05, this.getZ());
            free();
            shake(level, 9);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 3F, 0.6F);
            return;
        }
        if (catching > 0) {
            catching--;
            if (!(owner() instanceof ServerPlayer who) || !who.isAlive() || who.level() != level || who.onGround() || who.isPassenger() || catching == 0) {
                catching = 0;
                free();
                return;
            }
            who.fallDistance = 0;
            Vec3 fall = who.getKnownMovement(), to = who.position().add(fall.scale(2)).subtract(0, this.getBbHeight() * 0.9, 0).subtract(this.position());
            double l = to.length();
            face(who.position().add(who.getLookAngle().multiply(20, 0, 20)), 12F);
            this.setDeltaMovement(to.scale(Math.min(1.0, (1.1 + Math.abs(fall.y) + (AncientDragonRules.CATCH_TICKS - catching) * 0.05) / Math.max(0.1, l))));
            level.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 1, this.getZ(), 6, 0.8, 0.8, 0.8, 0.02);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1, this.getZ(), 4, 1.2, 0.8, 1.2, 0.02);
            if (l > 4.5) return;
            catching = 0;
            free();
            this.setNoGravity(true);
            who.startRiding(this, true);
            SkillFx.shockwave(level, this.position(), 1, 8, 10, ParticleTypes.SOUL_FIRE_FLAME);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 3F, 0.7F);
            return;
        }
        if (this.isVehicle()) return;
        this.setNoGravity(false);
        this.setMoveState(this.isInWater() ? WyrmKind.MoveState.SWIMMING : this.onGround() ? WyrmKind.MoveState.GROUND : WyrmKind.MoveState.GLIDING);
        Vec3 v = this.getDeltaMovement();
        if (!this.onGround() && v.y < -0.35) this.setDeltaMovement(v.x, -0.35, v.z);   // wings out, it comes down slowly
    }

    private void free() {
        this.noPhysics = false;
        this.setNoGravity(false);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0;
    }

    /** A rider it caught in the air is flying at once. */
    @Override public boolean fliesOnMount() { return isRaised(); }

    @Override
    public boolean breathSpares(Entity other) {
        return super.breathSpares(other) || isRaised() && other instanceof LivingEntity && Shades.sameSide(this, other);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isRaised() || hand != InteractionHand.MAIN_HAND || !player.getUUID().equals(ownerId()) || isBusy()) return InteractionResult.PASS;
        if (!this.level().isClientSide()) {
            this.setTarget(null);
            attackController.reset();
            player.setYRot(this.getYRot());
            player.startRiding(this);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    // ---------------------------------------------------------------- reset & saving

    private void tell(ServerLevel level, String key) {
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(key, this.getType().getDescription()).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : arenaPlayers(level)) p.sendSystemMessage(line);
    }

    private void teach(ServerLevel level, int bit, String key) {
        if ((lessons & bit) != 0) return;
        lessons |= bit;
        tell(level, key);
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    private void clearHazards() {
        globs.clear();
        pools.clear();
        marks.clear();
        rings.clear();
        refuges.clear();
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        lessons = 0;
        clearHazards();
        this.setTarget(null);
        attackController.reset();
        refillPoise();
        ground();
        Vec3 h = Vec3.atBottomCenterOf(home);
        this.teleportTo(h.x, h.y, h.z);
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected void tickDeath() {
        if (isRaised()) {
            super.tickDeath();
            return;
        }
        this.deathTime++;
        if (this.level() instanceof ServerLevel level && this.deathTime % 5 == 0) {
            Vec3 p = bodyPoint(this.random.nextDouble() * 5 - 2.5, this.random.nextGaussian() * 0.5, 0.3 + this.random.nextDouble());
            burst(level, p, 26, 1.6);
        }
        if (this.deathTime >= AncientDragonRules.DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    @Override
    public void die(DamageSource cause) {
        if (isRaised()) for (Entity p : this.getPassengers()) if (p instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
        super.die(cause);
        clearHazards();
        if (!this.level().isClientSide()) ground();
        closeArena();
    }

    @Override
    public void remove(RemovalReason reason) {
        closeArena();
        super.remove(reason);
    }

    private void closeArena() {
        if (isRaised() || !(this.level() instanceof ServerLevel level)) return;
        bossEvent.removeAllPlayers();
        BossArenaLockService.unregisterOpenArena(level, this.getUUID());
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
        this.setNoGravity(false);                                          // saved in flight, it lands
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.BEAST.name());
    }
}
