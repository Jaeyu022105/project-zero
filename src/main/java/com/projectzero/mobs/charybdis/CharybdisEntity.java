package com.projectzero.mobs.charybdis;

import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.lairs.ArenaRules;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.sea.SeaLeviathanTracker;
import com.projectzero.sea.ship.ShipEntity;
import com.projectzero.sea.swell.SeaService;
import com.projectzero.sea.swell.Whirl;
import com.projectzero.sea.swell.WhirlService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Charybdis (DESIGN-DOCUMENT §36o): a mouth in the floor of the sea that drinks it and gives it back. The owner asked for
 * her by name; the look and the fight are ours.
 *
 * <p><b>Where she is.</b> She never leaves her place. She keeps a whirlpool open ({@link WhirlService}) and lies at the
 * bottom of it, so she rises and sinks as it closes and opens. Asleep it is a shallow eddy a skipper can still see and
 * go round.
 *
 * <p><b>How she fights.</b> Six arms reach out of the pit and come down on ships or sweep the sea; she spits the stones
 * and wrecks of her gullet; and she drinks: the pit opens to its full depth and drags everything down to her teeth.
 * Then she must spew it all out again. The pit shuts, a column of water goes up, and she is left lying at the surface,
 * spent. That is the time to strike.
 */
public class CharybdisEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner, LairLord {
    public static final String MOB_KEY = "charybdis";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.BOOLEAN);
    /** The middle of her pit, at still water. */
    private static final EntityDataAccessor<BlockPos> DATA_HOME =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.BLOCK_POS);
    /** Where the current blow is aimed. */
    private static final EntityDataAccessor<Vector3f> DATA_AIM =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.VECTOR3);
    /** The arm that strikes. */
    private static final EntityDataAccessor<Integer> DATA_ARM =
            SynchedEntityData.defineId(CharybdisEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent;
    /** Seven round the lip, then six along every arm. */
    private final BossHitPart<?>[] parts;
    private static final int LIP_PARTS = 7, ARM_PARTS = 6;

    // ---- both sides
    private final ArmCurve[] arms = new ArmCurve[CharybdisRules.ARMS];
    private double lift = CharybdisRules.LIP_LIFT, liftOld = lift, mawY, mawYOld;
    private boolean placed = false;
    // ---- read by the renderer
    private float gape, gapeOld, anger, angerOld, grind, grindOld;

    // ---- server fight
    private boolean homeSet = false, pendingRage = false, fromPart = false;
    private float lipBlow = 1F;
    private int alone = 0;
    private final Map<UUID, Integer> lastHit = new HashMap<>();

    public CharybdisEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 1400;
        this.noPhysics = true;
        this.setNoGravity(true);
        this.bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.AQUATIC.name());
        for (int k = 0; k < arms.length; k++) arms[k] = new ArmCurve();
        this.parts = new BossHitPart<?>[LIP_PARTS + CharybdisRules.ARMS * ARM_PARTS];
        for (int i = 0; i < LIP_PARTS; i++) parts[i] = new BossHitPart<>(this, "lip" + i, 5.4F, 4.2F, 1.0F);
        for (int i = LIP_PARTS; i < parts.length; i++) {
            float size = Math.max(1.8F, 3.6F * CharybdisRules.girth(armLink(i)));
            parts[i] = new BossHitPart<>(this, "arm" + i, size, size, CharybdisRules.ARM_MULT);
        }
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    private static int armLink(int part) { return ((part - LIP_PARTS) % ARM_PARTS) * 3 + 2; }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, CharybdisRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, CharybdisRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, CharybdisRules.ARMOR)
                .add(Attributes.FOLLOW_RANGE, CharybdisRules.FOLLOW_RANGE);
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
        builder.define(DATA_ARM, 0);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_HOME, BlockPos.ZERO);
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
        this.entityData.set(DATA_HOME, pos.immutable());
        this.homeSet = true;
    }

    private Vec3 home() { return Vec3.atBottomCenterOf(this.entityData.get(DATA_HOME)); }

    /** Lays her down under {@code middle}, asleep. */
    public void sleepAt(BlockPos middle) {
        setHome(middle);
        this.entityData.set(DATA_ASLEEP, true);
        this.moveTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0F, 0F);
    }

    public boolean isAsleep() { return this.entityData.get(DATA_ASLEEP); }

    // ---------------------------------------------------------------- what she is not

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public boolean isPushedByFluid(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean removeWhenFarAway(double distSq) { return false; }
    @Override public boolean startRiding(Entity vehicle, boolean force) { return false; }
    @Override public void travel(Vec3 input) {}
    @Override protected @Nullable SoundEvent getAmbientSound() { return isAsleep() ? null : SoundEvents.ELDER_GUARDIAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ELDER_GUARDIAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override protected float getSoundVolume() { return 4.0F; }
    @Override public float getVoicePitch() { return 0.35F + this.random.nextFloat() * 0.1F; }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        fromPart = true;
        lipBlow = part.damageMult;
        try {
            return this.hurt(source, amount);
        } finally {
            fromPart = false;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        amount *= fromPart ? lipBlow : CharybdisRules.GULLET_MULT;
        if (isSpent() || PoiseService.isStaggered(this)) amount *= CharybdisRules.SPENT_MULT;
        boolean hit = super.hurt(source, amount);
        if (hit && isAsleep() && this.level() instanceof ServerLevel level) wake(level);
        return hit;
    }

    /** She has given the sea back and lies at the surface. */
    public boolean isSpent() {
        return "spew".equals(syncedAttackId()) && syncedAttackPhase() == EnemyAttackPhase.RECOVER;
    }

    // ---------------------------------------------------------------- where everything is, both sides

    /** The middle of the maw at the height of the lip, between ticks. */
    public Vec3 maw(float partial) {
        Vec3 h = home();
        return new Vec3(h.x, placed ? Mth.lerp(partial, mawYOld, mawY) : getY(), h.z);
    }

    public Vec3 armRoot(int k, float partial) { return arms[k].rootOld.lerp(arms[k].root, partial); }
    /** Middle of link {@code i} of an arm; index {@link CharybdisRules#ARM_LINKS} is where its club begins. */
    public Vec3 arm(int k, int i, float partial) { return arms[k].link(i, partial); }
    /** 0 shut to 1 as wide as she goes. */
    public float gape(float partial) { return Mth.lerp(partial, gapeOld, gape); }
    public float anger(float partial) { return Mth.lerp(partial, angerOld, anger); }
    /** How far the rows of teeth have turned, radians. */
    public float grind(float partial) { return Mth.lerp(partial, grindOld, grind); }

    public Vec3 aim() {
        Vector3f v = this.entityData.get(DATA_AIM);
        return new Vec3(v.x, v.y, v.z);
    }

    private void setAim(Vec3 v) { this.entityData.set(DATA_AIM, new Vector3f((float) v.x, (float) v.y, (float) v.z)); }

    private double still() {
        SeaService.Sea sea = SeaService.of(this.level());
        return sea != null ? sea.cover.still() : home().y;
    }

    /** What floats, floats here: the swell, or the still water she is asked about on land. */
    private double surface(double x, double z) {
        SeaService.Sea sea = SeaService.of(this.level());
        return sea != null ? sea.surface(x, z) : home().y;
    }

    private void tickShape() {
        Vec3 h = home();
        SeaService.Sea sea = SeaService.of(this.level());
        EnemyAttackPhase p = syncedAttackPhase();
        String id = syncedAttackId();
        boolean spewing = "spew".equals(id) && p != EnemyAttackPhase.WINDUP;
        double want = this.isDeadOrDying() ? CharybdisRules.SPEW_LIFT - Math.max(0, deathTime - 50) * 0.16
                : isAsleep() ? CharybdisRules.SLEEP_LIFT : spewing || p == EnemyAttackPhase.STAGGER ? CharybdisRules.SPEW_LIFT : CharybdisRules.LIP_LIFT;
        liftOld = lift;
        lift += (want - lift) * 0.10;
        double bottom = sea == null ? h.y : sea.cover.still() + sea.swell.whirl.dip(h.x, h.z);
        mawYOld = placed ? mawY : bottom + lift;
        mawY = bottom + lift;

        double age = this.level().getGameTime();
        for (int k = 0; k < arms.length; k++) {
            double a = k * Math.PI * 2 / arms.length + 0.3;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 root = new Vec3(h.x, mawY - 2.6, h.z).add(out.scale(CharybdisRules.ARM_ROOT));
            double ease = 0.07, most = 1.6, loose = isSpent() ? 0.5 : 1;
            Vec3 goal = restingTip(k, a, h, age);
            if (k == this.entityData.get(DATA_ARM)) {
                Vec3 strike = strikingTip(id, p, syncedPhaseTick(), h);
                if (strike != null) {
                    goal = strike;
                    loose = p == EnemyAttackPhase.WINDUP ? 0.6 : 0;
                    boolean fast = p == EnemyAttackPhase.STRIKE;
                    ease = fast ? 0.55 : 0.14;
                    most = fast ? 7.0 : 2.6;
                }
            }
            arms[k].tick(root, out, goal, ease, most, age + k * 23, loose);
        }
        for (int i = 0; i < parts.length; i++) {
            Vec3 c;
            if (i < LIP_PARTS) {
                double a = i * Math.PI * 2 / LIP_PARTS;
                c = new Vec3(h.x + Math.cos(a) * CharybdisRules.LIP_RADIUS, mawY, h.z + Math.sin(a) * CharybdisRules.LIP_RADIUS);
            } else c = arms[(i - LIP_PARTS) / ARM_PARTS].link[armLink(i)];
            parts[i].place(c.x, c.y - parts[i].getBbHeight() * 0.5, c.z);
            if (!placed) parts[i].snapOld();
        }
        placed = true;
    }

    /** Where an arm's tip drifts when it has nothing to do. */
    private Vec3 restingTip(int k, double a, Vec3 h, double age) {
        EnemyAttackPhase p = syncedAttackPhase();
        String id = syncedAttackId();
        double sway = a + 0.30 * Math.sin(age * 0.017 + k * 1.9), r, y;
        if (isAsleep()) {
            // stretched out flat under the water, so that nothing of her shows but the eddy
            r = CharybdisRules.ARM_REACH - 3 + 2 * Math.sin(age * 0.02 + k);
            y = still() - 14 + 1.5 * Math.sin(age * 0.023 + k * 2.1);
        } else if (this.isDeadOrDying()) {
            r = 40;
            y = still() + 6 - deathTime * 0.35;
        } else if (isSpent() || p == EnemyAttackPhase.STAGGER) {
            // they lie on the sea, worn out
            r = 42;
            double x = h.x + Math.cos(sway) * r, z = h.z + Math.sin(sway) * r;
            y = surface(x, z) + 0.4;
        } else if ("swallow".equals(id)) {
            // spread wide, and beckoning
            r = 40 + 5 * Math.sin(age * 0.09 + k);
            y = still() + 15 + 5 * Math.sin(age * 0.11 + k * 1.7);
        } else if ("spew".equals(id)) {
            r = 26;
            y = still() + 24;
        } else {
            r = 31 + 5 * Math.sin(age * 0.031 + k * 1.3);
            y = still() + 8 + 5 * Math.sin(age * 0.043 + k * 2.4);
        }
        return new Vec3(h.x + Math.cos(sway) * r, y, h.z + Math.sin(sway) * r);
    }

    /** Where the tip of the striking arm has to be; null when the attack is not an arm's. */
    private @Nullable Vec3 strikingTip(String id, EnemyAttackPhase p, int t, Vec3 h) {
        Vec3 aim = aim();
        boolean storm = "arm_storm".equals(id);
        if ("arm_slam".equals(id) || storm) {
            Vec3 raised = aim.add(0, CharybdisRules.SLAM_LIFT, 0), down = aim.add(0, 0.6, 0);
            int into = storm ? t % CharybdisRules.STORM_STEP - (CharybdisRules.STORM_STEP - CharybdisRules.SLAM_FALL) : t;
            return switch (p) {
                case WINDUP, SIGNAL -> raised.add(0, p == EnemyAttackPhase.SIGNAL ? 0.4 * t : 0, 0);
                case STRIKE -> into < 0 ? raised : down;
                case END_POSE -> down;
                default -> null;
            };
        }
        if ("arm_sweep".equals(id) && p != EnemyAttackPhase.RECOVER) {
            Vec3 d = aim.subtract(h).multiply(1, 0, 1);
            double mid = Math.atan2(d.z, d.x), r = Mth.clamp(d.length() + 4, 20, CharybdisRules.ARM_REACH);
            int way = this.entityData.get(DATA_ARM) % 2 == 0 ? 1 : -1;
            double k = p == EnemyAttackPhase.STRIKE ? Mth.clamp((t + 1) / 26.0, 0, 1) : p == EnemyAttackPhase.END_POSE ? 1 : 0;
            double a = mid + way * Mth.lerp(k * k * (3 - 2 * k), -CharybdisRules.SWEEP_HALF, CharybdisRules.SWEEP_HALF);
            double x = h.x + Math.cos(a) * r, z = h.z + Math.sin(a) * r;
            return new Vec3(x, surface(x, z) + (p == EnemyAttackPhase.WINDUP ? 7 : 1.0), z);
        }
        return null;
    }

    private void tickLook() {
        EnemyAttackPhase p = syncedAttackPhase();
        String id = syncedAttackId();
        boolean strike = p == EnemyAttackPhase.STRIKE, drinking = "swallow".equals(id) && p != EnemyAttackPhase.END_POSE;
        float open = isAsleep() ? 0F : this.isDeadOrDying() ? 0.5F : drinking ? 1F : "spew".equals(id) ? strike ? 1F : isSpent() ? 0.35F : 0.05F
                : "stone_spit".equals(id) && (strike || p == EnemyAttackPhase.SIGNAL) ? 0.8F : 0.30F;
        // she chews on what comes down
        if (drinking && strike) open -= 0.45F * Math.max(0F, Mth.sin(syncedPhaseTick() * Mth.TWO_PI / CharybdisRules.BITE_STEP));
        gapeOld = gape;
        gape = Mth.lerp(0.25F, gape, open);
        angerOld = anger;
        anger = Mth.lerp(0.05F, anger, isAsleep() || this.isDeadOrDying() ? 0F : drinking || bossPhase() >= 2 ? 1F : isSpent() ? 0.2F : 0.5F);
        grindOld = grind;
        grind += isAsleep() ? 0.004F : drinking ? 0.13F : 0.025F;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        Vec3 h = home();
        return new AABB(h.x, still() - 34, h.z, h.x, still() + 48, h.z).inflate(62, 0, 62);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) { return distSq < 300.0 * 300.0; }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level() instanceof ServerLevel level) {
            if (!homeSet) setHome(this.blockPosition());
            if (!this.isDeadOrDying()) tickFight(level);
            keepPit(level);
        }
        tickShape();
        Vec3 h = home();
        this.setPos(h.x, mawY - CharybdisRules.BODY_HEIGHT * 0.5, h.z);
        this.setYRot(0F);
        this.yBodyRot = this.yHeadRot = 0F;
        if (this.level().isClientSide()) {
            tickLook();
            clientWater();
        }
    }

    /** She stays where her pit is: nothing the server says about her place moves her on this side. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (!placed) super.lerpTo(x, y, z, yRot, xRot, steps);
    }

    private void keepPit(ServerLevel level) {
        SeaService.Sea sea = SeaService.of(level);
        if (sea == null) return;
        Vec3 h = home();
        String id = syncedAttackId();
        EnemyAttackPhase p = syncedAttackPhase();
        float want = bossPhase() >= 2 ? CharybdisRules.PIT_RAGE : CharybdisRules.PIT_AWAKE, pull = CharybdisRules.PULL_AWAKE, pace = 0.008F;
        if (this.isDeadOrDying() || p == EnemyAttackPhase.STAGGER) {
            want = 0;
            pull = 0;
            pace = 0.02F;
        } else if (isAsleep()) {
            want = CharybdisRules.PIT_ASLEEP;
            pull = CharybdisRules.PULL_ASLEEP;
        } else if ("swallow".equals(id)) {
            want = CharybdisRules.PIT_SWALLOW;
            pull = p == EnemyAttackPhase.STRIKE ? CharybdisRules.PULL_SWALLOW : 1.2F;
            pace = 0.012F;
        } else if ("spew".equals(id)) {
            want = 0;
            pull = 0;
            pace = 0.03F;
        }
        // the blocks are cleared once, when somebody comes near, and the sheet of water moves in the room that leaves
        if (p == EnemyAttackPhase.TRANSITION && attackController.phaseTick() < 40 && sea.swell.whirl.open < 0.4F) want = CharybdisRules.PIT_ASLEEP;
        WhirlService.hold(level, h.x, h.z, want, pace, pull, this.isDeadOrDying() ? 0F : 1F, 60);
        sea.swell.whirl.hole = this.deathTime > 90 || isAsleep() ? 0F : (float) CharybdisRules.HOLE;
    }

    private void tickFight(ServerLevel level) {
        Vec3 c = home();
        if (this.tickCount % 200 == 0) SeaLeviathanTracker.get(level).claim(level, MOB_KEY, Mth.floor(c.x), Mth.floor(c.z), this.getUUID());
        if (isAsleep()) {
            sleep(level, c);
            return;
        }
        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, c, CharybdisRules.ARENA_RADIUS, ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent);
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(this.entityData.get(DATA_HOME)));

        float hp = this.getHealth() / this.getMaxHealth();
        if (bossPhase() == 1 && hp <= CharybdisRules.PHASE_TWO_HEALTH_RATIO) pendingRage = true;
        if (pendingRage && attackController.isIdle()) beginRage(level);
        SeaService.Sea sea = SeaService.of(level);
        if (sea != null && bossPhase() >= 2) sea.stirredUntil = level.getGameTime() + 100;

        // whoever has died, gone into creative or left is let go, or she would wait up for them for ever
        if (this.getTarget() != null && !this.canAttack(this.getTarget())) this.setTarget(null);
        LivingEntity target = this.getTarget();
        boolean nobody = target == null || !target.isAlive() || target.position().subtract(c).multiply(1, 0, 1).length() > CharybdisRules.ARENA_RADIUS;
        alone = nobody && attackController.isIdle() ? alone + 1 : 0;
        if (alone > 300) {
            alone = 0;
            resetLairFight(this.entityData.get(DATA_HOME));
            return;
        }

        attackController.tick();
        EnemyAttack atk = attackController.currentAttack();
        if (atk != null) strikeWith(level, atk, attackController.phase(), attackController.phaseTick(), c);
        // whatever comes down to her teeth is bitten, fight or no fight
        if (!isSpent() && !"spew".equals(syncedAttackId()) && this.tickCount % CharybdisRules.BITE_STEP == 0) bite(level, c);
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0F, 1F));
        }
    }

    private void sleep(ServerLevel level, Vec3 c) {
        this.setTarget(null);
        if (this.tickCount % 10 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || p.getRootVehicle() instanceof com.projectzero.transport.AirshipEntity) continue;
            double d = p.position().subtract(c).multiply(1, 0, 1).length();
            if (d < CharybdisRules.WAKE_RADIUS && p.getY() < still() + 14) {
                wake(level);
                this.setTarget(p);
                return;
            }
            if (d < 110 && this.tickCount % 160 == 0) p.playNotifySound(SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.5F, 0.35F);
        }
    }

    private void wake(ServerLevel level) {
        this.entityData.set(DATA_ASLEEP, false);
        attackController.startTransition(CharybdisRules.WAKE_TICKS);
        roar(level, "message.projectzero.charybdis.wake");
    }

    // ---------------------------------------------------------------- her attacks

    private void strikeWith(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 c) {
        LivingEntity target = this.getTarget();
        boolean strike = phase == EnemyAttackPhase.STRIKE;
        switch (atk.id()) {
            case "arm_slam" -> {
                if (phase == EnemyAttackPhase.WINDUP && target != null) aimAt(target, 0);
                if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) shadow(level, aim());
                if (strike && t == CharybdisRules.SLAM_FALL) slamLands(level, atk);
            }
            case "arm_storm" -> {
                if (phase == EnemyAttackPhase.WINDUP && target != null) aimAt(target, 0);
                if (strike) {
                    int into = t % CharybdisRules.STORM_STEP;
                    // each blow has its own arm, and is aimed where its prey is going
                    if (into == 0 && t > 0 && target != null) {
                        this.entityData.set(DATA_ARM, (this.entityData.get(DATA_ARM) + (t / CharybdisRules.STORM_STEP % 2 == 0 ? 5 : 2)) % CharybdisRules.ARMS);
                        aimAt(target, 12);
                    }
                    if (into == CharybdisRules.STORM_STEP - 1) slamLands(level, atk);
                }
                if (!(phase == EnemyAttackPhase.RECOVER || phase == EnemyAttackPhase.END_POSE)) shadow(level, aim());
            }
            case "arm_sweep" -> {
                if (phase == EnemyAttackPhase.WINDUP && target != null) setAim(target.position());
                if (strike) sweep(level, atk);
            }
            case "stone_spit" -> spit(level, target, phase, t, c);
            case "swallow" -> {
                if (phase == EnemyAttackPhase.WINDUP && t == 0) roar(level, null);
                if (strike && t % 20 == 0) level.playSound(null, c.x, still(), c.z, SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.HOSTILE, 5.0F, 0.4F);
            }
            case "spew" -> spew(level, atk, phase, t, c);
            default -> {}
        }
    }

    private void aimAt(LivingEntity target, int ahead) {
        Entity mover = target.getRootVehicle();
        Vec3 p = target.position().add(new Vec3(mover.getX() - mover.xOld, 0, mover.getZ() - mover.zOld).scale(ahead));
        setAim(new Vec3(p.x, surface(p.x, p.z), p.z));
    }

    /** Water pours off the raised arm on the place where it will come down. */
    private void shadow(ServerLevel level, Vec3 a) {
        level.sendParticles(ParticleTypes.FALLING_WATER, a.x, a.y + 16, a.z, 10, 2.4, 2.0, 2.4, 0);
        level.sendParticles(ParticleTypes.SPLASH, a.x, a.y + 0.3, a.z, 12, 2.4, 0.1, 2.4, 0);
    }

    private void slamLands(ServerLevel level, EnemyAttack atk) {
        ArmCurve arm = arms[this.entityData.get(DATA_ARM)];
        Vec3 a = aim();
        for (int i = CharybdisRules.ARM_LINKS - 5; i <= CharybdisRules.ARM_LINKS; i++) {
            for (LivingEntity v : victims(level, arm.link[i], CharybdisRules.SLAM_RADIUS)) land(level, atk, v, 1F, home(), 30, 0.35);
        }
        for (LivingEntity v : victims(level, a, CharybdisRules.SLAM_SPLASH)) land(level, atk, v, 0.8F, a, 30, 0.45);
        Vec3 side = a.subtract(home()).multiply(1, 0, 1).normalize();
        rock(level, a, CharybdisRules.SLAM_SPLASH, CharybdisRules.SHIP_SLAM, new Vec3(-side.z, 0, side.x).scale(0.3), 0.16, 12);
        splash(level, a, 6, 1.8);
        ring(level, a, 3, 0.6);
        level.playSound(null, a.x, a.y, a.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.55F);
    }

    private void sweep(ServerLevel level, EnemyAttack atk) {
        ArmCurve arm = arms[this.entityData.get(DATA_ARM)];
        for (int i = CharybdisRules.ARM_LINKS - 9; i <= CharybdisRules.ARM_LINKS; i++) {
            Vec3 at = arm.link[i], go = at.subtract(arm.old[i]).multiply(1, 0, 1);
            Vec3 way = go.lengthSqr() > 0.01 ? go.normalize() : Vec3.ZERO;
            for (LivingEntity v : victims(level, at, CharybdisRules.SWEEP_RADIUS)) land(level, atk, v, 1F, at.subtract(way), 40, 0.4);
            rock(level, at, CharybdisRules.SWEEP_RADIUS, CharybdisRules.SHIP_SWEEP, way.scale(0.6), 0.12, 60);
            if (i % 2 == 0 && Math.abs(at.y - surface(at.x, at.z)) < 3) splash(level, new Vec3(at.x, surface(at.x, at.z), at.z), 1.6, 0.4);
        }
    }

    private void spit(ServerLevel level, @Nullable LivingEntity target, EnemyAttackPhase phase, int t, Vec3 c) {
        Vec3 mouth = new Vec3(c.x, mawY + 2, c.z);
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, mouth.x, mouth.y, mouth.z, 10, 3, 1, 3, 0.5);
            return;
        }
        if (phase != EnemyAttackPhase.STRIKE || t % CharybdisRules.STONE_STEP != 0 || target == null) return;
        Entity mover = target.getRootVehicle();
        Vec3 run = new Vec3(mover.getX() - mover.xOld, 0, mover.getZ() - mover.zOld);
        for (int n = 0; n < (bossPhase() >= 2 ? 2 : 1); n++) {
            // the first right where they are headed, the others round it
            double wide = t == 0 && n == 0 ? 0 : 9, a = this.random.nextDouble() * Math.PI * 2;
            Vec3 to = target.position().add(run.scale(CharybdisRules.STONE_FLIGHT * 0.8)).add(Math.cos(a) * wide, 0, Math.sin(a) * wide);
            MaelstromStoneEntity.hurl(level, this, mouth, new Vec3(to.x, surface(to.x, to.z), to.z));
        }
        splash(level, mouth, 4, 1.2);
        level.playSound(null, c.x, still(), c.z, SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 4.0F, 0.4F);
    }

    /** Called by her stones where they come down. */
    void stoneLanded(ServerLevel level, Vec3 at) {
        EnemyAttack atk = com.projectzero.combat.enemy.EnemyAttackRegistry.get(MOB_KEY, "stone_spit");
        if (atk != null) for (LivingEntity v : victims(level, at, CharybdisRules.STONE_RADIUS)) land(level, atk, v, 1F, at, 8, 0.4);
        rock(level, at, CharybdisRules.STONE_RADIUS, CharybdisRules.SHIP_STONE, Vec3.ZERO, 0.10, 8);
        splash(level, at, 3.5, 1.2);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState()),
                at.x, at.y + 0.6, at.z, 40, 1.2, 0.8, 1.2, 0.2);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    private void bite(ServerLevel level, Vec3 c) {
        EnemyAttack atk = com.projectzero.combat.enemy.EnemyAttackRegistry.get(MOB_KEY, "swallow");
        SeaService.Sea sea = SeaService.of(level);
        if (atk == null || sea == null || sea.swell.whirl.open < 0.5F) return;
        Vec3 maw = new Vec3(c.x, mawY - 1, c.z);
        for (LivingEntity v : victims(level, maw, CharybdisRules.BITE_RADIUS)) land(level, atk, v, 1F, v.position(), 8, 0);
        rock(level, maw, CharybdisRules.BITE_RADIUS - 2, CharybdisRules.SHIP_BITE, Vec3.ZERO, 0.08, 10);
    }

    /** The sea comes back up: the pit shuts, a column stands over it, and a ring of water runs out from its foot. */
    private void spew(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 c) {
        double top = still();
        if (phase == EnemyAttackPhase.WINDUP) {
            level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, c.x, mawY + 1, c.z, 30, 5, 2, 5, 0.6);
            level.sendParticles(ParticleTypes.CLOUD, c.x, mawY + 1, c.z, 6, 4, 0.5, 4, 0.05);
            return;
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        if (t == 0) {
            attackController.putCooldown("swallow", 560);
            splash(level, new Vec3(c.x, top, c.z), 10, 2.0);
            SeaService.Sea sea = SeaService.of(level);
            if (sea != null) sea.swell.whirl.sendRing(6.5F);
            level.playSound(null, c.x, top, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 7.0F, 0.4F);
            level.playSound(null, c.x, top, c.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 6.0F, 0.5F);
        }
        if (t < 8) {
            // whoever stood in the throat goes up with the water
            for (LivingEntity v : victims(level, new Vec3(c.x, top, c.z), CharybdisRules.SPEW_RADIUS)) {
                Vec3 out = v.position().subtract(c).multiply(1, 0, 1);
                if (land(level, atk, v, 1F, c, 100, 0)) {
                    out = out.lengthSqr() > 0.01 ? out.normalize() : new Vec3(1, 0, 0);
                    v.push(out.x * 0.9, 1.5, out.z * 0.9);
                    v.hurtMarked = true;
                }
            }
        }
        double r = Whirl.RING_START + Whirl.RING_SPEED * t;
        if (t > CharybdisRules.SPEW_RUN) return;
        double left = 1 - t / (CharybdisRules.SPEW_RUN * 1.3);
        for (int i = 0; i < 44; i++) {
            double a = (i + this.random.nextDouble()) * Math.PI * 2 / 44, x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r, y = surface(x, z);
            level.sendParticles(ParticleTypes.CLOUD, x, y + 0.6, z, 0, Math.cos(a), 0.35 * left, Math.sin(a), 0.8);
            level.sendParticles(ParticleTypes.SPLASH, x, y + 0.4, z, 4, 0.8, 0.5 + left, 0.8, 0.3);
        }
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, new AABB(c, c).inflate(r + 4, 40, r + 4))) {
            Vec3 d = ship.position().subtract(c).multiply(1, 0, 1);
            if (Math.abs(d.length() - r) > 5 || !again(ship, 80)) continue;
            Vec3 out = d.lengthSqr() > 0.01 ? d.normalize() : new Vec3(1, 0, 0);
            ship.shove(out.scale(0.35 + 0.75 * left), 0.12 + 0.12 * left);
            ship.hurt(this.damageSources().mobAttack(this), (float) (CharybdisRules.SHIP_WAVE * (0.5 + left)));
        }
        for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 3, 12, r + 3), this::prey)) {
            Vec3 d = v.position().subtract(c).multiply(1, 0, 1);
            if (v.isPassenger() || Math.abs(d.length() - r) > 2.5 || v.getY() > surface(v.getX(), v.getZ()) + 1.6) continue;
            if (!land(level, atk, v, (float) (0.35 * left + 0.1), c, 100, 0)) continue;
            Vec3 out = d.normalize();
            v.push(out.x * 0.9 * left, 0.5, out.z * 0.9 * left);
            v.hurtMarked = true;
        }
    }

    // ---------------------------------------------------------------- strikes

    private boolean prey(LivingEntity e) {
        if (e == this || !e.isAlive() || e.isSpectator()) return false;
        return e instanceof Player p ? !p.isCreative() : e == this.getTarget();
    }

    private List<LivingEntity> victims(ServerLevel level, Vec3 c, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1), e -> prey(e) && e.getBoundingBox().distanceToSqr(c) <= r * r);
    }

    private boolean again(Entity e, int ticks) {
        Integer last = lastHit.get(e.getUUID());
        if (last != null && this.tickCount - last < ticks) return false;
        lastHit.put(e.getUUID(), this.tickCount);
        return true;
    }

    /** One hit of {@code atk}: skipped while rolling, or within {@code again} ticks of its last hit on the same victim. */
    private boolean land(ServerLevel level, EnemyAttack atk, LivingEntity v, float mult, Vec3 from, int again, double lift) {
        if (v instanceof ServerPlayer sp && DodgeService.isInvulnerable(sp)) return false;
        if (!again(v, again)) return false;
        float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * atk.damage() * mult);
        if (!v.hurt(this.damageSources().mobAttack(this), dmg)) return false;
        v.knockback(atk.knockback(), from.x - v.getX(), from.z - v.getZ());
        if (lift > 0) {
            v.push(0, lift, 0);
            v.hurtMarked = true;
        }
        if (atk.sounds().impact() != null) {
            SoundEvent s = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(atk.sounds().impact());
            if (s != null) level.playSound(null, v.blockPosition(), s, SoundSource.HOSTILE, 1.4F, 0.8F);
        }
        return true;
    }

    /** What a blow does to the ships it finds. */
    private void rock(ServerLevel level, Vec3 at, double r, float damage, Vec3 push, double over, int again) {
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, new AABB(at, at).inflate(r + 14))) {
            Vec3 d = at.subtract(ship.position());
            double yaw = Math.toRadians(ship.getYRot());
            double along = Mth.clamp(-Math.sin(yaw) * d.x + Math.cos(yaw) * d.z, -ship.kind.length * 0.5, ship.kind.length * 0.5);
            if (ship.world(0, ship.kind.side * 0.5, along).distanceTo(at) > r + ship.kind.beam * 0.5 || !again(ship, again)) continue;
            ship.shove(push, over);
            ship.hurt(this.damageSources().mobAttack(this), damage);
        }
    }

    private void splash(ServerLevel level, Vec3 at, double r, double force) {
        int n = (int) (14 * r * Math.min(2, 0.4 + force));
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.4, at.z, n, r * 0.5, 0.3, r * 0.5, 0.4 + force * 0.3);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.6, at.z, n / 4, r * 0.4, 0.3, r * 0.4, 0.05 + 0.08 * force);
        level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 2 + force * 2, at.z, n / 2, r * 0.6, 1 + force, r * 0.6, 0);
    }

    private void ring(ServerLevel level, Vec3 a, double r, double speed) {
        for (int i = 0; i < 40; i++) {
            double ang = i * Math.PI * 2 / 40;
            level.sendParticles(ParticleTypes.CLOUD, a.x + Math.cos(ang) * r, a.y + 0.4, a.z + Math.sin(ang) * r, 0, Math.cos(ang), 0.12, Math.sin(ang), speed);
        }
    }

    // ---------------------------------------------------------------- her rage (phase 2)

    private void beginRage(ServerLevel level) {
        pendingRage = false;
        this.entityData.set(DATA_BOSS_PHASE, 2);
        attackController.startTransition(CharybdisRules.RAGE_TICKS);
        refillPoise();
        level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8.0F, 0.6F);
        roar(level, "message.projectzero.charybdis.phase_two");
    }

    private void roar(ServerLevel level, @Nullable String line) {
        Vec3 c = home();
        level.playSound(null, c.x, still(), c.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 6.0F, 0.4F);
        level.playSound(null, c.x, still(), c.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 6.0F, 0.45F);
        if (line == null) return;
        Component text = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(line).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : level.players()) {
            if (p.position().subtract(c).multiply(1, 0, 1).length() <= CharybdisRules.ARENA_RADIUS) p.sendSystemMessage(text);
        }
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    /** Client: spray over the maw, water off the arms, and the column she spews. */
    private void clientWater() {
        if (SeaService.of(this.level()) == null || isAsleep()) return;
        Level level = this.level();
        Vec3 c = maw(1F);
        for (int n = 0; n < 5; n++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = CharybdisRules.LIP_RADIUS + this.random.nextDouble() * 5;
            level.addParticle(n == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH, true, c.x + Math.cos(a) * r, surface(c.x + Math.cos(a) * r, c.z + Math.sin(a) * r) + 0.4, c.z + Math.sin(a) * r, 0, 0.12, 0);
        }
        for (int n = 0; n < 9; n++) {
            Vec3 b = arms[this.random.nextInt(arms.length)].link[this.random.nextInt(CharybdisRules.ARM_LINKS)];
            if (b == null) continue;
            double top = surface(b.x, b.z);
            if (b.y > top + 1) level.addParticle(ParticleTypes.FALLING_WATER, true, b.x + this.random.nextGaussian() * 0.7, b.y - 0.8, b.z + this.random.nextGaussian() * 0.7, 0, 0, 0);
            else if (b.y > top - 1.5) level.addParticle(ParticleTypes.SPLASH, true, b.x + this.random.nextGaussian() * 1.4, top + 0.3, b.z + this.random.nextGaussian() * 1.4, 0, 0.1, 0);
        }
        float column = column(1F);
        if (column > 0) {
            double h = CharybdisRules.SPEW_HEIGHT * column;
            for (int n = 0; n < 46; n++) {
                double a = this.random.nextDouble() * Math.PI * 2, y = this.random.nextDouble(), r = 4.4 + 5 * y * y;
                double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
                level.addParticle(n % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.FALLING_WATER, true, x, c.y + y * h, z, Math.cos(a) * 0.15, 0.5 * (1 - y), Math.sin(a) * 0.15);
            }
            // it spreads at the top and rains back
            for (int n = 0; n < 24; n++) {
                double a = this.random.nextDouble() * Math.PI * 2, r = this.random.nextDouble() * 16;
                level.addParticle(n % 4 == 0 ? ParticleTypes.CLOUD : ParticleTypes.FALLING_WATER, true, c.x + Math.cos(a) * r, c.y + h - r * 0.4, c.z + Math.sin(a) * r, Math.cos(a) * 0.4, 0.1, Math.sin(a) * 0.4);
            }
        }
    }

    /** How high the column of water stands over her, 0 to 1. */
    public float column(float partial) {
        if (!"spew".equals(syncedAttackId())) return 0F;
        float t = syncedPhaseTick() + partial;
        return switch (syncedAttackPhase()) {
            case STRIKE -> Mth.clamp(t / 9F, 0F, 1F) * Mth.clamp((50F - t) / 16F, 0F, 1F);
            default -> 0F;
        };
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= CharybdisRules.DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    // ---------------------------------------------------------------- attack framework

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.WINDUP) return;
        lastHit.clear();
        LivingEntity t = this.getTarget();
        if (t == null) return;
        Vec3 d = t.position().subtract(home());
        double a = Math.atan2(d.z, d.x);
        // the arm that grows nearest to where they are; a sweep comes from beside them
        int arm = Math.floorMod(Math.round((float) ((a - 0.3) / (Math.PI * 2) * CharybdisRules.ARMS)), CharybdisRules.ARMS);
        this.entityData.set(DATA_ARM, "arm_slam".equals(attack.id()) && this.random.nextBoolean() ? (arm + 1) % CharybdisRules.ARMS : arm);
        setAim(t.position());
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        double d = target.position().subtract(home()).multiply(1, 0, 1).length();
        return switch (attack.id()) {
            case "arm_slam", "arm_sweep", "arm_storm" -> d > 14 && d < CharybdisRules.ARM_REACH;
            case "swallow" -> SeaService.of(this.level()) != null && d < 70;
            default -> true;
        };
    }

    /** Every strike here follows what is drawn ({@link #land}), so the framework's own cone never hits. */
    @Override public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) { return false; }
    @Override public boolean applyLungeDuringAttack(EnemyAttack attack) { return false; }
    @Override public boolean lockFacingDuringAttack() { return false; }
    @Override public int attackTokenCost(EnemyAttack attack) { return 2; }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        return bossPhase() >= 2 && attack.minPhase() < 2 ? -CharybdisRules.PHASE_TWO_WINDUP_REDUCTION : 0;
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
    @Override public String debugLabel() { return "Charybdis"; }

    // ---------------------------------------------------------------- reset & saving

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.pendingRage = false;
        this.setTarget(null);
        this.attackController.reset();
        refillPoise();
        this.entityData.set(DATA_ASLEEP, true);
        closeArena();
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
        Vec3 c = home();
        if (this.level() instanceof ServerLevel level) SeaLeviathanTracker.get(level).markKilled(level, MOB_KEY, Mth.floor(c.x), Mth.floor(c.z));
    }

    /** What she leaves hangs in the light over the closing pit, or it would sink into it. */
    @Override
    public @Nullable ItemEntity spawnAtLocation(ItemStack stack, float up) {
        ItemEntity item = super.spawnAtLocation(stack, up);
        if (item != null) {
            Vec3 h = home();
            item.setPos(h.x, still() + 1.6, h.z);
            item.setDeltaMovement(Vec3.ZERO);
            item.setNoGravity(true);
            item.setGlowingTag(true);
            item.setUnlimitedLifetime();
        }
        return item;
    }

    @Override
    public void remove(RemovalReason reason) {
        closeArena();
        SeaService.Sea sea = this.level().isClientSide() ? null : SeaService.of(this.level());
        if (sea != null) sea.swell.whirl.hole = 0F;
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
        if (homeSet) tag.put("Home", NbtUtils.writeBlockPos(this.entityData.get(DATA_HOME)));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        // nobody was there: she drank herself back to sleep
        if (homeSet && this.level() instanceof ServerLevel) {
            this.setHealth(this.getMaxHealth());
            sleepAt(this.entityData.get(DATA_HOME));
        }
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.AQUATIC.name());
        if (this.hasCustomName()) bossEvent.setName(this.getDisplayName());
    }
}
