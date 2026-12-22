package com.projectzero.mobs.glasswing;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.enemy.EnemyAttackRegistry;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Glasswing, the Crystal Dragon: the Crystal Tundra world boss (DESIGN-DOCUMENT.md §22e). Two lessons:
 * <ul>
 *     <li><b>Its wings are glass.</b> Each wing is a hit part with crystal of its own ({@link GlasswingRules#WING_SHARE}).
 *     Break one, best with something blunt, and it can't fly until the blades grow back. Break it in the air and it falls.</li>
 *     <li><b>The vault's pillars are cover.</b> Its breath and, in the last phase, the White Glare only reach
 *     what they can see.</li>
 * </ul>
 * It walks like any mob; each attack in the air is one whole flight, from the leap (wind-up) to the landing (recovery).
 */
public class GlasswingEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner, LairLord {
    public static final String MOB_KEY = "glasswing";
    private static final int AQUA = 0x7FE6FF, ROSE = 0xFFB4DC, WHITE = 0xF2FCFF;
    public static final int LEFT = 0, RIGHT = 1;

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(GlasswingEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(GlasswingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(GlasswingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(GlasswingEntity.class, EntityDataSerializers.INT);
    /** Bit 0: the left wing is broken; bit 1: the right one. */
    private static final EntityDataAccessor<Integer> DATA_BROKEN =
            SynchedEntityData.defineId(GlasswingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLYING =
            SynchedEntityData.defineId(GlasswingEntity.class, EntityDataSerializers.BOOLEAN);

    /** A shard on its way down to {@code at}. */
    private record Shard(Vec3 from, Vec3 at, int landsAt) {}

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.projectzero.glasswing"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final BossHitPart<GlasswingEntity> head, neck, hips, tail, tailEnd, leftWing, rightWing;
    private final BossHitPart<?>[] parts;

    private boolean homeSet = false;
    private BlockPos home = BlockPos.ZERO;
    /** What is left of each wing's crystal, 1 to 0. */
    private final float[] wing = {1F, 1F};
    private int regrow = 0;
    private boolean fromPart = false;
    private int lessons = 0;
    private Vec3 locked = Vec3.ZERO, flightFrom = Vec3.ZERO, flightTo = Vec3.ZERO;
    private boolean touchedDown = false;
    private final List<Shard> shards = new ArrayList<>();
    private final Map<UUID, Integer> lastHit = new HashMap<>();

    public GlasswingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 750;
        head = new BossHitPart<>(this, "head", 3.2F, 3.0F, GlasswingRules.HEAD_MULT);
        neck = new BossHitPart<>(this, "neck", 2.8F, 4.6F, 1.0F);
        hips = new BossHitPart<>(this, "haunches", 4.0F, 6.0F, 0.9F);
        tail = new BossHitPart<>(this, "tail", 3.0F, 2.6F, 0.7F);
        tailEnd = new BossHitPart<>(this, "tail_end", 3.0F, 2.2F, 0.6F);
        leftWing = new BossHitPart<>(this, "left_wing", 4.4F, 3.2F, GlasswingRules.WING_MULT);
        rightWing = new BossHitPart<>(this, "right_wing", 4.4F, 3.2F, GlasswingRules.WING_MULT);
        this.parts = new BossHitPart<?>[]{head, neck, hips, tail, tailEnd, leftWing, rightWing};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlasswingRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, GlasswingRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, GlasswingRules.MOVEMENT_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, GlasswingRules.KNOCKBACK_RESISTANCE)
                .add(Attributes.ARMOR, GlasswingRules.ARMOR)
                .add(Attributes.STEP_HEIGHT, GlasswingRules.STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, GlasswingRules.FOLLOW_RANGE);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;   // called from the Entity constructor before the parts exist
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public @Nullable PartEntity<?>[] getParts() { return parts; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BOSS_PHASE, 1);
        builder.define(DATA_BROKEN, 0);
        builder.define(DATA_FLYING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, GlasswingRules.PREFERRED_RANGE, 0.2F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 40.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override public int getHeadRotSpeed() { return GlasswingRules.TURN_SPEED; }
    @Override public int getMaxHeadYRot() { return 40; }
    @Override public AABB getBoundingBoxForCulling() { return super.getBoundingBoxForCulling().inflate(22.0, 14.0, 22.0); }
    @Override public boolean shouldRenderAtSqrDistance(double distSq) { return distSq < 160.0 * 160.0; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean canFreeze() { return false; }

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

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return super.isInvulnerableTo(source);
    }

    // ---------------------------------------------------------------- damage and wings

    public boolean isWingBroken(int side) {
        return (this.entityData.get(DATA_BROKEN) & (1 << side)) != 0;
    }

    public boolean isFlying() {
        return this.entityData.get(DATA_FLYING);
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        int side = part == leftWing ? LEFT : part == rightWing ? RIGHT : -1;
        float mult = part == head && PoiseService.isStaggered(this) ? GlasswingRules.DOWN_HEAD_MULT : part.damageMult;
        boolean blunt = side >= 0 && AffinityService.incomingTags(source, this).contains(DamageTag.BLUNT);
        float before = this.getHealth();
        fromPart = true;
        boolean landed;
        try {
            landed = this.hurt(source, amount * mult);
        } finally {
            fromPart = false;
        }
        if (landed && side >= 0 && this.level() instanceof ServerLevel level && this.isAlive()) {
            float dealt = Math.max(0F, before - this.getHealth()) / mult;
            crackWing(level, side, dealt * (blunt ? GlasswingRules.BLUNT_WING_MULT : 1F), source);
        }
        return landed;
    }

    private void crackWing(ServerLevel level, int side, float amount, DamageSource source) {
        if (isWingBroken(side)) return;
        BossHitPart<?> part = side == LEFT ? leftWing : rightWing;
        wing[side] -= amount / (this.getMaxHealth() * GlasswingRules.WING_SHARE);
        splinter(level, part.position().add(0, 1.5, 0), 14, 1.4);
        level.playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 0.6F + 0.5F * Math.max(0, wing[side]));
        if (wing[side] > 0) return;

        wing[side] = 0;
        this.entityData.set(DATA_BROKEN, this.entityData.get(DATA_BROKEN) | (1 << side));
        regrow = GlasswingRules.WING_REGROW_TICKS;
        boolean fell = isFlying();
        ServerPlayer by = source.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (attackController.phase() != EnemyAttackPhase.TRANSITION) {
            attackController.cancelCurrentAttack();
            PoiseService.forceStagger(this, by, fell ? GlasswingRules.FALL_STAGGER_TICKS : GlasswingRules.BREAK_STAGGER_TICKS);
        }
        ground();
        splinter(level, part.position().add(0, 1.5, 0), 160, 4.0);
        level.playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        level.playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        teach(level, 1, "message.projectzero.glasswing.wing_broken");
    }

    /** Stops flying where it is; gravity does the rest. */
    private void ground() {
        this.setNoGravity(false);
        this.entityData.set(DATA_FLYING, false);
    }

    private void tickWings(ServerLevel level) {
        if (regrow <= 0 || --regrow > 0) return;
        this.entityData.set(DATA_BROKEN, 0);
        wing[LEFT] = wing[RIGHT] = 1F;
        for (BossHitPart<?> w : new BossHitPart<?>[]{leftWing, rightWing}) {
            level.sendParticles(Fx.inflow(AQUA, 1.6F), w.getX(), w.getY() + 2, w.getZ(), 40, 2.5, 2.0, 2.5, 0.0);
        }
        level.playSound(null, this.getX(), this.getY() + 4, this.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 4.0F, 0.6F);
        tell(level, "message.projectzero.glasswing.wings_grown");
    }

    private void teach(ServerLevel level, int bit, String key) {
        if ((lessons & bit) != 0) return;
        lessons |= bit;
        tell(level, key);
    }

    // ---------------------------------------------------------------- parts

    private Vec3 bodyPoint(double forward, double left, double up) {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        return new Vec3(this.getX() + fx * forward + fz * left, this.getY() + up, this.getZ() + fz * forward - fx * left);
    }

    /** True while its head is down where a sword reaches it. */
    private boolean headLow() {
        EnemyAttackPhase p = syncedAttackPhase();
        if (p == EnemyAttackPhase.STAGGER || this.isDeadOrDying()) return true;
        if (p != EnemyAttackPhase.STRIKE && p != EnemyAttackPhase.END_POSE && p != EnemyAttackPhase.RECOVER) return false;
        return switch (syncedAttackId()) {
            case "bite", "bite_b" -> true;
            case "dive", "white_glare" -> p != EnemyAttackPhase.STRIKE;
            default -> false;
        };
    }

    private void placeParts() {
        boolean low = headLow(), fly = isFlying();
        place(head, low ? bodyPoint(10.5, 0, 0.2) : bodyPoint(11.0, 0, fly ? 7.0 : 8.8));
        place(neck, bodyPoint(6.6, 0, low ? 2.0 : fly ? 4.5 : 5.0));
        place(hips, bodyPoint(-4.2, 0, 0.4));
        place(tail, bodyPoint(-9.5, 0, 2.0));
        place(tailEnd, bodyPoint(-15.5, 0, 1.6));
        // folded they lie along its sides; open they reach out, and low enough to hit as it comes in
        // and round the light, while the glare gathers, they are wrapped in front of it
        boolean wrapped = fly && "white_glare".equals(syncedAttackId()) && syncedAttackPhase() == EnemyAttackPhase.WINDUP;
        double ahead = wrapped ? 3.0 : fly ? 1.0 : -1.5, out = wrapped ? 3.4 : fly ? 8.5 : 4.6, up = wrapped ? 1.2 : fly ? 5.0 : 2.4;
        place(leftWing, bodyPoint(ahead, out, up));
        place(rightWing, bodyPoint(ahead, -out, up));
    }

    private static void place(BossHitPart<?> part, Vec3 at) {
        part.place(at.x, at.y, at.z);
    }

    private Vec3 mouth() {
        return bodyPoint(12.8, 0, isFlying() ? 7.6 : 8.6);
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        placeParts();
        if (!(this.level() instanceof ServerLevel level)) {
            clientGlitter();
            return;
        }
        if (!homeSet) setHome(this.blockPosition());
        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, Vec3.atBottomCenterOf(home), GlasswingRules.ARENA_RADIUS,
                    ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent).headroom = GlasswingRules.ARENA_HEADROOM;
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(home));
        tickShards(level);
        if (!this.isAlive()) return;
        float hp = this.getHealth() / this.getMaxHealth();
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0F, 1F));
        }
        tickWings(level);
        int due = hp <= GlasswingRules.PHASE_THREE ? 3 : hp <= GlasswingRules.PHASE_TWO ? 2 : 1;
        if (due > bossPhase() && attackController.isIdle() && !PoiseService.isStaggered(this)) nextPhase(level);

        attackController.tick();
        EnemyAttack atk = attackController.currentAttack();
        if (atk != null && inTheAir(atk.id())) fly(level, atk, attackController.phase(), attackController.phaseTick());
        else {
            if (this.isNoGravity()) ground();
            if (atk != null && "shard_breath".equals(atk.id()) && attackController.phase() == EnemyAttackPhase.STRIKE) breathe(level, atk);
        }
        keepToVault();
    }

    private void keepToVault() {
        double dx = this.getX() - (home.getX() + 0.5), dz = this.getZ() - (home.getZ() + 0.5), d = Math.hypot(dx, dz);
        if (d <= GlasswingRules.ROAM_RADIUS) return;
        double k = GlasswingRules.ROAM_RADIUS / d;
        this.setPos(home.getX() + 0.5 + dx * k, this.getY(), home.getZ() + 0.5 + dz * k);
    }

    private void nextPhase(ServerLevel level) {
        int phase = bossPhase() + 1;
        this.entityData.set(DATA_BOSS_PHASE, phase);
        attackController.startTransition(GlasswingRules.TRANSITION_TICKS);
        // it roars its blades back
        if (regrow > 0) regrow = 1;
        refillPoise();
        level.playSound(null, this.getX(), this.getY() + 6, this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 1.1F);
        level.playSound(null, this.getX(), this.getY() + 6, this.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 5.0F, 0.5F);
        tell(level, phase == 2 ? "message.projectzero.glasswing.phase_two" : "message.projectzero.glasswing.phase_three");
    }

    /** Client: light caught in the blades, and crystal shed as it dies. */
    private void clientGlitter() {
        boolean dying = this.isDeadOrDying();
        for (BossHitPart<?> w : new BossHitPart<?>[]{leftWing, rightWing}) {
            if (isWingBroken(w == leftWing ? LEFT : RIGHT) && !dying) continue;
            if (!dying && this.random.nextInt(3) != 0) continue;
            this.level().addParticle(this.random.nextInt(4) == 0 ? Fx.spark(ROSE, 0.7F) : Fx.spark(AQUA, 0.7F), true, w.getX() + this.random.nextGaussian() * 2.4,
                    w.getY() + 1.5 + this.random.nextGaussian() * 1.4, w.getZ() + this.random.nextGaussian() * 2.4, 0, -0.02, 0);
        }
        if (dying) {
            for (int n = 0; n < 12; n++) {
                Vec3 p = bodyPoint(Mth.lerp(this.random.nextDouble(), -14, 10), this.random.nextGaussian() * 2.5, 1.5 + this.random.nextDouble() * 5);
                this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, (n % 3 == 0 ? Blocks.AMETHYST_BLOCK : Blocks.BLUE_ICE).defaultBlockState()),
                        true, p.x, p.y, p.z, 0, 0.15, 0);
            }
            if (this.deathTime % 6 == 0) this.level().playLocalSound(this.getX(), this.getY() + 3, this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2F, 0.5F, false);
        }
    }

    // ---------------------------------------------------------------- in the air

    private static boolean inTheAir(String id) {
        return switch (id) {
            case "dive", "shard_rain", "strafe", "white_glare" -> true;
            default -> false;
        };
    }

    /** One attack in the air, from the leap to the landing. */
    private void fly(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t) {
        LivingEntity target = this.getTarget();
        Vec3 prey = target != null ? target.position() : locked;
        Vec3 middle = Vec3.atBottomCenterOf(home);
        if (phase == EnemyAttackPhase.RECOVER || phase == EnemyAttackPhase.END_POSE) {
            settle(level, "dive".equals(atk.id()));
            return;
        }
        if (phase == EnemyAttackPhase.WINDUP && t < 9) return;             // crouches first
        if (!this.isNoGravity()) {
            this.setNoGravity(true);
            this.entityData.set(DATA_FLYING, true);
            touchedDown = false;
            gust(level, 11.0);
        }
        if (this.tickCount % 14 == 0) {
            level.playSound(null, this.getX(), this.getY() + 4, this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 3.0F, 0.8F);
            level.playSound(null, this.getX(), this.getY() + 4, this.getZ(), SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.HOSTILE, 2.0F, 0.7F);
        }
        boolean strike = phase == EnemyAttackPhase.STRIKE, windup = phase == EnemyAttackPhase.WINDUP;
        switch (atk.id()) {
            case "dive" -> {
                if (windup) glide(inside(prey).add(0, GlasswingRules.DIVE_HEIGHT, 0), 0.75, 0.12);
                else if (!strike) {
                    // hangs over the marked spot
                    this.setDeltaMovement(this.getDeltaMovement().scale(0.5).add(0, 0.03, 0));
                    mark(level, locked, GlasswingRules.DIVE_RADIUS, 26);
                } else dive(level, atk);
            }
            case "shard_rain" -> {
                double a = this.tickCount * 0.035;
                glide(middle.add(Math.cos(a) * 12, GlasswingRules.HOVER_HEIGHT, Math.sin(a) * 12), 0.6, 0.1);
                if (strike && t % GlasswingRules.RAIN_INTERVAL == 0 && t < atk.strike() - 6) rain(level, atk);
            }
            case "strafe" -> strafe(level, atk, phase, t, middle);
            case "white_glare" -> {
                glide(middle.add(0, GlasswingRules.GLARE_HEIGHT, 0), 0.6, 0.12);
                Vec3 heart = bodyPoint(3.0, 0, 5.0);
                if (!strike) {
                    if (t % 2 == 0) level.sendParticles(Fx.inflow(t % 4 == 0 ? ROSE : WHITE, 2.0F), heart.x, heart.y, heart.z, 14, 5.0, 4.0, 5.0, 0.0);
                    if (t % 20 == 10) level.playSound(null, heart.x, heart.y, heart.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 5.0F, 0.6F + t * 0.008F);
                    if (windup && t == 12) tell(level, "message.projectzero.glasswing.glare");
                } else if (t == 1) glare(level, atk, heart);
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
        double dx = p.x - (home.getX() + 0.5), dz = p.z - (home.getZ() + 0.5), d = Math.hypot(dx, dz);
        double k = d > GlasswingRules.ROAM_RADIUS - 3 ? (GlasswingRules.ROAM_RADIUS - 3) / d : 1.0;
        return new Vec3(home.getX() + 0.5 + dx * k, home.getY(), home.getZ() + 0.5 + dz * k);
    }

    /** Comes down after a flight; after a dive it is down already, its claws and jaw sunk in the ice. */
    private void settle(ServerLevel level, boolean dived) {
        if (this.onGround() || touchedDown) {
            if (!touchedDown && !dived) {
                gust(level, 8.0);
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 3.0F, 0.5F);
            }
            touchedDown = true;
            ground();
            return;
        }
        double drop = Mth.clamp((this.getY() - home.getY()) * 0.10, 0.22, 0.7);
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x * 0.8, -drop, v.z * 0.8);
        this.hasImpulse = true;
    }

    private void dive(ServerLevel level, EnemyAttack atk) {
        if (touchedDown) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 d = locked.subtract(this.position());
        double l = Math.max(0.01, d.length());
        this.setDeltaMovement(d.scale(Math.min(GlasswingRules.DIVE_SPEED, l) / l));
        this.hasImpulse = true;
        level.sendParticles(Fx.streak(AQUA, 1.8F), this.getX(), this.getY() + 5, this.getZ(), 10, 4.0, 1.5, 4.0, 0.2);
        if (l > 1.6 && !this.onGround()) return;
        touchedDown = true;
        ground();
        this.setDeltaMovement(Vec3.ZERO);
        for (double r = 2.5; r <= GlasswingRules.DIVE_RADIUS; r += 2.0) ring(level, this.position(), r);
        splinter(level, this.position().add(0, 0.6, 0), 120, 4.5);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1, this.getZ(), 6, 3, 0.5, 3, 0);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.6F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3.0F, 0.6F);
        for (LivingEntity v : near(level, this.position(), GlasswingRules.DIVE_RADIUS, 3.0)) {
            // a jump clears the shock at the rim, not the claws in the middle
            if (v.distanceToSqr(this.position()) > 25 && !v.onGround()) continue;
            land(level, atk, v, 1F, this.position(), 40, 0.45);
        }
    }

    private void rain(ServerLevel level, EnemyAttack atk) {
        Vec3 from = bodyPoint(0, 0, 4.0);
        for (ServerPlayer p : fighters(level)) {
            // one where the player is heading, the rest around
            Vec3 lead = p.position().add(p.getKnownMovement().multiply(9, 0, 9));
            for (int i = 0; i < GlasswingRules.RAIN_SHARDS; i++) {
                double a = this.random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 3.5 + this.random.nextDouble() * 6;
                Vec3 at = inside(lead.add(Math.cos(a) * r, 0, Math.sin(a) * r));
                if (i == 0) at = new Vec3(lead.x, home.getY(), lead.z);
                shards.add(new Shard(from.add(this.random.nextGaussian() * 6, this.random.nextDouble() * 2, this.random.nextGaussian() * 6),
                        floorAt(level, at), this.tickCount + GlasswingRules.RAIN_FALL_TICKS + i * 3));
            }
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 3.0F, 0.8F);
    }

    private void tickShards(ServerLevel level) {
        shards.removeIf(s -> {
            int left = s.landsAt - this.tickCount;
            if (left > 0) {
                double k = Math.pow(1.0 - Math.min(1.0, left / (double) GlasswingRules.RAIN_FALL_TICKS), 1.7);
                Vec3 p = s.from.lerp(s.at, k);
                level.sendParticles(Fx.shard(left % 3 == 0 ? ROSE : AQUA, 3.0F), p.x, p.y, p.z, 4, 0.15, 0.4, 0.15, 0.01);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), p.x, p.y, p.z, 2, 0.1, 0.3, 0.1, 0.0);
                if (left % 2 == 0) mark(level, s.at, GlasswingRules.RAIN_RADIUS, 7);
                return false;
            }
            EnemyAttack atk = EnemyAttackRegistry.get(MOB_KEY, "shard_rain");
            if (atk != null) for (LivingEntity v : near(level, s.at, GlasswingRules.RAIN_RADIUS, 2.5)) land(level, atk, v, 1F, s.at, 8, 0.15);
            splinter(level, s.at.add(0, 0.3, 0), 26, 1.1);
            level.playSound(null, s.at.x, s.at.y, s.at.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.8F, 0.7F);
            return true;
        });
    }

    /** Swings out to the vault's edge, then flies one straight line across it, raking the floor under its jaw. */
    private void strafe(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 middle) {
        if (phase == EnemyAttackPhase.WINDUP) {
            if (t == 9 || flightFrom.equals(Vec3.ZERO)) {
                // from whichever side of the vault it is on already
                Vec3 off = this.position().subtract(middle).multiply(1, 0, 1);
                double a = off.lengthSqr() < 4 ? this.random.nextDouble() * Math.PI * 2 : Math.atan2(off.z, off.x);
                flightFrom = middle.add(Math.cos(a) * GlasswingRules.STRAFE_REACH, GlasswingRules.STRAFE_HEIGHT, Math.sin(a) * GlasswingRules.STRAFE_REACH);
            }
            glide(flightFrom, 1.1, 0.14);
            return;
        }
        if (phase == EnemyAttackPhase.SIGNAL) {
            // the line it is about to fly, drawn on the ice
            Vec3 way = locked.subtract(this.position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1 ? middle.subtract(this.position()).multiply(1, 0, 1) : way;
            flightTo = inside(this.position().add(way.normalize().scale(GlasswingRules.STRAFE_REACH * 2))).add(0, GlasswingRules.STRAFE_HEIGHT, 0);
            this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
            for (int i = 0; i <= 20; i++) {
                Vec3 p = this.position().lerp(flightTo, i / 20.0);
                level.sendParticles(Fx.glow(ROSE, 1.2F), p.x, home.getY() + 1.2, p.z, 1, 0.6, 0.0, 0.6, 0.0);
            }
            face(flightTo);
            return;
        }
        Vec3 d = flightTo.subtract(this.position());
        double pace = flightTo.distanceTo(flightFrom) / Math.max(10, atk.strike() - 8);
        this.setDeltaMovement(d.length() < pace ? d.scale(0.3) : d.normalize().scale(pace));
        this.hasImpulse = true;
        if (d.length() < pace * 2) return;
        face(flightTo);
        Vec3 m = mouth();
        Vec3 hit = floorAt(level, new Vec3(m.x, home.getY(), m.z).add(d.multiply(1, 0, 1).normalize().scale(2.5)));
        for (int i = 0; i < 7; i++) {
            Vec3 p = m.lerp(hit, i / 6.0);
            level.sendParticles(Fx.shard(i % 2 == 0 ? AQUA : WHITE, 2.4F), p.x, p.y, p.z, 5, 0.3 + i * 0.12, 0.3, 0.3 + i * 0.12, 0.05);
        }
        splinter(level, hit.add(0, 0.3, 0), 22, 1.8);
        if (t % 4 == 0) level.playSound(null, hit.x, hit.y, hit.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.8F);
        for (LivingEntity v : near(level, hit, GlasswingRules.STRAFE_WIDTH, 3.0)) if (inSight(level, m, v)) land(level, atk, v, 1F, hit, 40, 0.3);
    }

    private void face(Vec3 at) {
        float yaw = (float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * Mth.RAD_TO_DEG) - 90F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 14F));
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    /** Every blade flares at once: all it can see is hit. Whoever has crystal or ice between is not. */
    private void glare(ServerLevel level, EnemyAttack atk, Vec3 heart) {
        level.sendParticles(ParticleTypes.FLASH, heart.x, heart.y, heart.z, 3, 1, 1, 1, 0);
        for (int i = 0; i < 260; i++) {
            double a = i * 2.399963, y = 0.5 - i / 260.0, r = Math.sqrt(Math.max(0, 1 - y * y));
            double far = 6 + (i % 5) * 7;
            level.sendParticles(Fx.streak(i % 3 == 0 ? ROSE : WHITE, 1.6F), heart.x + Math.cos(a) * r * far, heart.y + y * far * 0.7, heart.z + Math.sin(a) * r * far, 1, 0.3, 0.3, 0.3, 0.3);
        }
        level.playSound(null, heart.x, heart.y, heart.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 5.0F, 1.3F);
        level.playSound(null, heart.x, heart.y, heart.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 5.0F, 0.5F);
        for (ServerPlayer p : fighters(level)) {
            if (!inSight(level, heart, p)) continue;
            if (land(level, atk, p, 1F, heart, 40, 0.4)) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
        }
    }

    // ---------------------------------------------------------------- on the ground

    private void breathe(ServerLevel level, EnemyAttack atk) {
        float t = Mth.clamp(attackController.phaseTick() / (float) Math.max(1, atk.strike()), 0F, 1F);
        double yaw = Math.toRadians(this.getYRot() + Mth.lerp(t, GlasswingRules.BREATH_SWEEP_DEGREES, -GlasswingRules.BREATH_SWEEP_DEGREES));
        double dx = -Math.sin(yaw), dz = Math.cos(yaw);
        Vec3 m = bodyPoint(11.5, 0, 5.0);
        Vec3 end = m.add(dx * (GlasswingRules.BREATH_RANGE - 9), 1.2 - (m.y - home.getY()), dz * (GlasswingRules.BREATH_RANGE - 9));
        // the jet itself stops at a pillar, and that is how a player learns it does
        HitResult wall = level.clip(new ClipContext(m, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double reach = wall.getType() == HitResult.Type.MISS ? 1.0 : wall.getLocation().distanceTo(m) / Math.max(0.1, end.distanceTo(m));
        for (int i = 0; i < 12; i++) {
            double k = i / 11.0;
            if (k > reach) break;
            Vec3 p = m.lerp(end, k);
            double spread = 0.2 + k * 1.3;
            level.sendParticles(Fx.shard(i % 3 == 0 ? WHITE : AQUA, 2.2F), p.x, p.y, p.z, 4, spread, spread * 0.6, spread, 0.04);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 3, spread, spread, spread, 0.02);
        }
        if (reach < 1.0) splinter(level, wall.getLocation(), 14, 0.8);
        if (attackController.phaseTick() % 4 == 0) level.playSound(null, m.x, m.y, m.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 2.5F, 0.5F);
        double cos = Math.cos(Math.toRadians(GlasswingRules.BREATH_HALF_WIDTH_DEGREES));
        for (ServerPlayer p : fighters(level)) {
            double px = p.getX() - this.getX(), pz = p.getZ() - this.getZ(), d = Math.hypot(px, pz);
            if (d > GlasswingRules.BREATH_RANGE || d < 3 || (px * dx + pz * dz) / d < cos || p.getY() > home.getY() + 7) continue;
            if (!inSight(level, m, p)) {
                teach(level, 2, "message.projectzero.glasswing.cover");
                continue;
            }
            if (land(level, atk, p, 1F, m, 40, 0)) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
    }

    // ---------------------------------------------------------------- shared by the attacks it runs itself

    private boolean inSight(ServerLevel level, Vec3 from, LivingEntity v) {
        return clear(level, from, v.getEyePosition()) || clear(level, from, v.position().add(0, v.getBbHeight() * 0.35, 0));
    }

    private boolean clear(ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private Vec3 floorAt(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(Mth.floor(at.x), home.getY() + 3, Mth.floor(at.z));
        for (int i = 0; i < 7 && level.getBlockState(p).getCollisionShape(level, p).isEmpty(); i++) p.move(0, -1, 0);
        return new Vec3(at.x, p.getY() + 1.0, at.z);
    }

    private List<ServerPlayer> fighters(ServerLevel level) {
        List<ServerPlayer> out = arenaPlayers(level);
        out.removeIf(Player::isCreative);
        return out;
    }

    private List<ServerPlayer> arenaPlayers(ServerLevel level) {
        double cx = home.getX() + 0.5, cz = home.getZ() + 0.5, r2 = GlasswingRules.ARENA_RADIUS * GlasswingRules.ARENA_RADIUS;
        return new ArrayList<>(level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.getY() < home.getY() + GlasswingRules.ARENA_HEADROOM
                && p.getY() > home.getY() - 12 && (p.getX() - cx) * (p.getX() - cx) + (p.getZ() - cz) * (p.getZ() - cz) <= r2));
    }

    /** Players, and whatever else it is fighting, within {@code r} on the flat and {@code up} of the floor there. */
    private List<LivingEntity> near(ServerLevel level, Vec3 c, double r, double up) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, up, r), e -> {
            if (e == this || !e.isAlive() || e.isSpectator()) return false;
            if (e instanceof Player p ? p.isCreative() : e != this.getTarget()) return false;
            return Math.hypot(e.getX() - c.x, e.getZ() - c.z) <= r + e.getBbWidth() * 0.5;
        });
    }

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
        level.playSound(null, v.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.4F, 0.7F);
        return true;
    }

    private void splinter(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), at.x, at.y, at.z, count, spread, spread * 0.5, spread, 0.2);
        level.sendParticles(Fx.shard(AQUA, 2.0F), at.x, at.y, at.z, Math.max(2, count / 4), spread, spread * 0.5, spread, 0.12);
        level.sendParticles(Fx.shard(ROSE, 1.6F), at.x, at.y, at.z, Math.max(1, count / 8), spread, spread * 0.5, spread, 0.12);
    }

    private void mark(ServerLevel level, Vec3 at, double r, int points) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points + this.tickCount * 0.12;
            level.sendParticles(Fx.glow(ROSE, 0.9F), at.x + Math.cos(a) * r, at.y + 0.2, at.z + Math.sin(a) * r, 1, 0.05, 0, 0.05, 0);
        }
    }

    private static void ring(ServerLevel level, Vec3 c, double r) {
        int pts = Math.max(12, (int) (r * 4));
        BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        for (int i = 0; i < pts; i++) {
            double a = i * Math.PI * 2 / pts;
            level.sendParticles(snow, c.x + Math.cos(a) * r, c.y + 0.2, c.z + Math.sin(a) * r, 3, 0.25, 0.15, 0.25, 0.12);
        }
    }

    /** The wind of its wings: snow blown out in a ring, and everyone close pushed back. */
    private void gust(ServerLevel level, double r) {
        for (double d = 4; d <= r; d += 3.5) ring(level, this.position(), d);
        for (LivingEntity v : near(level, this.position(), r, 4)) {
            Vec3 away = v.position().subtract(this.position()).multiply(1, 0, 1).normalize();
            v.push(away.x * 0.6, 0.15, away.z * 0.6);
            v.hurtMarked = true;
        }
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 4.0F, 0.6F);
    }

    // ---------------------------------------------------------------- attack framework

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel level)) return;
        if (phase == EnemyAttackPhase.WINDUP) {
            lastHit.clear();
            flightFrom = Vec3.ZERO;
            touchedDown = false;
        }
        if (phase == EnemyAttackPhase.SIGNAL) {
            LivingEntity t = this.getTarget();
            Vec3 at = inside(t != null ? t.position() : bodyPoint(12, 0, 0));
            locked = "strafe".equals(attack.id()) && t != null ? t.position() : floorAt(level, at);
        }
        if (phase == EnemyAttackPhase.END_POSE && ("wing_slash".equals(attack.id()) || "tail_sweep".equals(attack.id()))) {
            Vec3 c = "tail_sweep".equals(attack.id()) ? bodyPoint(-12, 0, 0) : bodyPoint(8, 0, 0);
            splinter(level, c.add(0, 1, 0), 40, 5.0);
        }
    }

    private double angleTo(LivingEntity target) {
        float to = (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90F;
        return Math.abs(Mth.wrapDegrees(to - this.getYRot()));
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if (inTheAir(attack.id())) return this.entityData.get(DATA_BROKEN) == 0;      // no wings, no flying
        double angle = angleTo(target);
        if ("tail_sweep".equals(attack.id())) return angle >= GlasswingRules.BEHIND_MIN_ANGLE;
        if ("wing_slash".equals(attack.id())) return angle <= 100 && this.entityData.get(DATA_BROKEN) != 3;
        return angle <= GlasswingRules.FRONT_HALF_ANGLE;
    }

    @Override
    public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        return defaultValid && !inTheAir(attackController.currentAttack() == null ? "" : attackController.currentAttack().id())
                && !"shard_breath".equals(syncedAttackId());
    }

    @Override public boolean invertAttackFacing(EnemyAttack attack) { return "tail_sweep".equals(attack.id()); }
    @Override public boolean applyLungeDuringAttack(EnemyAttack attack) { return !inTheAir(attack.id()); }
    @Override public boolean lockFacingDuringAttack() { return !"strafe".equals(syncedAttackId()); }
    @Override public int attackTokenCost(EnemyAttack attack) { return 2; }
    @Override public int windupAdjustment(EnemyAttack attack) { return inTheAir(attack.id()) ? 0 : -3 * (bossPhase() - 1); }

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int t) { this.entityData.set(DATA_PHASE_TICK, t); }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    @Override public String debugLabel() { return "Glasswing"; }

    // ---------------------------------------------------------------- reset & saving

    private void tell(ServerLevel level, String key) {
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(key).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : arenaPlayers(level)) p.sendSystemMessage(line);
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.entityData.set(DATA_BROKEN, 0);
        wing[LEFT] = wing[RIGHT] = 1F;
        regrow = 0;
        lessons = 0;
        shards.clear();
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
        this.deathTime++;
        if (this.deathTime >= GlasswingRules.DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        shards.clear();
        if (!this.level().isClientSide()) ground();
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
        tag.putInt("Broken", this.entityData.get(DATA_BROKEN));
        tag.putInt("Regrow", regrow);
        tag.putFloat("LeftWing", wing[LEFT]);
        tag.putFloat("RightWing", wing[RIGHT]);
        if (homeSet) tag.put("Home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BossPhase")) {
            this.entityData.set(DATA_BOSS_PHASE, Mth.clamp(tag.getInt("BossPhase"), 1, 3));
            this.entityData.set(DATA_BROKEN, tag.getInt("Broken") & 3);
            regrow = tag.getInt("Regrow");
            wing[LEFT] = tag.getFloat("LeftWing");
            wing[RIGHT] = tag.getFloat("RightWing");
        }
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        this.setNoGravity(false);                                          // saved in flight, it lands
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
        if (this.hasCustomName()) bossEvent.setName(this.getDisplayName());
    }
}
