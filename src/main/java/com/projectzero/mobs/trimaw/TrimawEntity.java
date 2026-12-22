package com.projectzero.mobs.trimaw;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.lairs.ArenaRules;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Trimaw, Warden of the Scalding Gate: the Geyser Basin world boss (DESIGN-DOCUMENT.md §22e), a three-headed
 * hound of hide and hot-spring crust asleep in a vent cavern. The fight teaches affinities:
 * <ul>
 *     <li>Its health is its three heads', a third each, on three boss bars. The body passes on only part of a hit.</li>
 *     <li>Every {@link TrimawHead} fears one element and shrugs off its own. An elemental hit anywhere on the
 *     body reaches the head that fears it.</li>
 *     <li>A dead head hangs, its attacks are gone for good and the body rages: faster, shorter wind-ups, and new
 *     attacks of its own (the vent burst with two heads left, the blind charge with one). It falls with the last head.</li>
 * </ul>
 */
public class TrimawEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner, LairLord {
    public static final String MOB_KEY = "trimaw";
    private static final int HEADS = 3;
    private static final int ALL_DEAD = (1 << HEADS) - 1;
    private static final net.minecraft.resources.ResourceLocation RAGE_SPEED_ID =
            com.projectzero.ProjectZero.id("trimaw_rage");

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(TrimawEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(TrimawEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(TrimawEntity.class, EntityDataSerializers.INT);
    /** Bit {@code head.ordinal()} is set once that head is dead. */
    private static final EntityDataAccessor<Integer> DATA_DEAD_HEADS =
            SynchedEntityData.defineId(TrimawEntity.class, EntityDataSerializers.INT);

    /** A geyser marked on the floor, erupting when {@code ticks} reaches zero. */
    private static final class Geyser {
        final Vec3 pos;
        int ticks;

        Geyser(Vec3 pos, int ticks) {
            this.pos = pos;
            this.ticks = ticks;
        }
    }

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent[] bars = new ServerBossEvent[HEADS];
    private final BossHitPart<?>[] headParts = new BossHitPart<?>[HEADS];
    private final BossHitPart<TrimawEntity> fore;
    private final BossHitPart<TrimawEntity> hind;
    private final BossHitPart<?>[] parts;

    /** Each head's health as a share of its full third. Null while the superclass constructor runs. */
    private float[] headHealth;
    /** The head the current hit lands on, or -1. */
    private int hitHead = -1;
    private boolean loading = false;
    private boolean homeSet = false;
    private BlockPos home = BlockPos.ZERO;
    private final List<Geyser> geysers = new ArrayList<>();
    private final Set<UUID> breathHits = new HashSet<>();
    /** Bits 0-2: that head's weakness has been called out this fight; bits 3-5: its own element. */
    private int lessons = 0;

    public TrimawEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 650;
        this.headHealth = new float[]{1.0F, 1.0F, 1.0F};
        for (int i = 0; i < HEADS; i++) {
            TrimawHead h = TrimawHead.byIndex(i);
            bars[i] = new ServerBossEvent(Component.translatable("entity.projectzero.trimaw.head." + h.key),
                    h.barColor, BossEvent.BossBarOverlay.PROGRESS);
            headParts[i] = new BossHitPart<>(this, h.key + "_head", TrimawRules.HEAD_SIZE, TrimawRules.HEAD_SIZE, 1.0F);
        }
        this.fore = new BossHitPart<>(this, "forequarters", TrimawRules.LIMB_SIZE, TrimawRules.HITBOX_HEIGHT * 0.8F, 1.0F);
        this.hind = new BossHitPart<>(this, "haunches", TrimawRules.LIMB_SIZE, TrimawRules.HITBOX_HEIGHT * 0.75F, 1.0F);
        this.parts = new BossHitPart<?>[]{headParts[0], headParts[1], headParts[2], fore, hind};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.INFERNAL.name());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, TrimawRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, TrimawRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, TrimawRules.MOVEMENT_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, TrimawRules.KNOCKBACK_RESISTANCE)
                .add(Attributes.ARMOR, TrimawRules.ARMOR)
                .add(Attributes.STEP_HEIGHT, TrimawRules.STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, TrimawRules.FOLLOW_RANGE);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;   // called from the Entity constructor before the parts exist
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public @Nullable PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_DEAD_HEADS, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, TrimawRules.PREFERRED_RANGE, 0.2F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 40.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return TrimawRules.TURN_SPEED;
    }

    @Override
    public int getMaxHeadYRot() {
        return 35;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(10.0, 4.0, 10.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) {
        return distSq < 160.0 * 160.0;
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

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Clouds and splashes, its own sulfur included, do nothing to it; poison from a weapon still takes. */
    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    // ---------------------------------------------------------------- the heads' health

    public int deadHeads() {
        return this.entityData.get(DATA_DEAD_HEADS);
    }

    public boolean isHeadDead(TrimawHead head) {
        return (deadHeads() & (1 << head.ordinal())) != 0;
    }

    private int lowestLivingHead() {
        int best = -1;
        for (int i = 0; i < HEADS; i++) {
            if (headHealth[i] > 0.0F && (best < 0 || headHealth[i] < headHealth[best])) best = i;
        }
        return best;
    }

    /**
     * Its health is the sum of its heads' health, so every loss is taken from one head (the one that was hit) and
     * never spills into the next, and healing goes to a living head. Dead heads only come back with a full reset.
     */
    @Override
    public void setHealth(float value) {
        if (headHealth == null || loading || this.level().isClientSide()) {
            super.setHealth(value);
            return;
        }
        float max = this.getMaxHealth(), current = this.getHealth(), third = max / HEADS;
        if (value >= max - 0.01F) {
            java.util.Arrays.fill(headHealth, 1.0F);
        } else if (value < current) {
            int h = hitHead >= 0 && headHealth[hitHead] > 0.0F ? hitHead : lowestLivingHead();
            if (h >= 0) {
                headHealth[h] -= (current - value) / third;
                if (headHealth[h] * third < 0.5F) headHealth[h] = 0.0F;
            }
        } else if (value > current) {
            int h = lowestLivingHead();
            if (h >= 0) headHealth[h] = Math.min(1.0F, headHealth[h] + (value - current) / third);
        }
        super.setHealth((headHealth[0] + headHealth[1] + headHealth[2]) * third);
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        for (int i = 0; i < HEADS; i++) {
            if (part == headParts[i] && headHealth[i] > 0.0F) return hurtHead(TrimawHead.byIndex(i), source, amount, true);
        }
        return this.hurt(source, amount);
    }

    /** A hit on the body: an element looks for the head that fears it, anything else goes to the head nearest the attacker. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (hitHead >= 0 || this.level().isClientSide() || headHealth == null) return super.hurt(source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            java.util.Arrays.fill(headHealth, 0.0F);   // /kill and the void take all three
            return super.hurt(source, amount);
        }
        TrimawHead head = TrimawHead.fearing(AffinityService.incomingTags(source, this), deadHeads());
        if (head == null) head = nearestLivingHead(source.getSourcePosition());
        if (head == null) return super.hurt(source, amount);
        return hurtHead(head, source, amount * TrimawRules.BODY_MULT, false);
    }

    private @Nullable TrimawHead nearestLivingHead(@Nullable Vec3 from) {
        TrimawHead best = null;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < HEADS; i++) {
            if (headHealth[i] <= 0.0F) continue;
            double d = from == null ? headHealth[i] : headParts[i].distanceToSqr(from);
            if (d < bestD) {
                bestD = d;
                best = TrimawHead.byIndex(i);
            }
        }
        return best;
    }

    private boolean hurtHead(TrimawHead head, DamageSource source, float amount, boolean direct) {
        if (amount <= 0.0F) return false;
        Set<DamageTag> tags = AffinityService.incomingTags(source, this);
        float mult = head.multiplier(tags);
        float stagger = direct && PoiseService.isStaggered(this) ? TrimawRules.STAGGER_HEAD_MULT : 1.0F;
        this.hitHead = head.ordinal();
        boolean landed;
        try {
            landed = this.hurt(source, amount * mult * stagger);
        } finally {
            this.hitHead = -1;
        }
        if (landed && this.level() instanceof ServerLevel sl) {
            BossHitPart<?> part = headParts[head.ordinal()];
            if (mult != 1.0F && source.getEntity() instanceof ServerPlayer player) {
                ModNetwork.sendToPlayer(player, new SkillVisualPacket(this.getId(),
                        ClientSkillVisuals.Kind.TAG.ordinal(), mult > 1.0F ? 1 : 0, 24));
                teach(sl, head, mult > 1.0F);
            }
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, part.getX(), part.getY() + 1.6, part.getZ(),
                    mult > 1.0F ? 10 : 4, 0.7, 0.5, 0.7, 0.1);
            sl.playSound(null, part.getX(), part.getY() + 1.0, part.getZ(),
                    mult > 1.0F ? SoundEvents.RAVAGER_HURT : SoundEvents.HOGLIN_HURT, SoundSource.HOSTILE, 1.6F, 0.55F);
        }
        return landed;
    }

    /** Says once per fight what each head fears, and what feeds it, the first time someone finds out. */
    private void teach(ServerLevel level, TrimawHead head, boolean weak) {
        int bit = 1 << (head.ordinal() + (weak ? 0 : HEADS));
        if ((lessons & bit) != 0) return;
        lessons |= bit;
        systemLine(level, "message.projectzero.trimaw." + (weak ? "weak." : "own.") + head.key);
    }

    // ---------------------------------------------------------------- parts

    /** True while {@code head} is down at sword height: through its own strike and recovery, or any stagger. */
    private boolean headLow(TrimawHead head) {
        EnemyAttackPhase p = syncedAttackPhase();
        if (p == EnemyAttackPhase.STAGGER || isHeadDead(head)) return true;
        if (p != EnemyAttackPhase.STRIKE && p != EnemyAttackPhase.END_POSE && p != EnemyAttackPhase.RECOVER) return false;
        return TrimawHead.ofAttack(syncedAttackId()) == head;
    }

    private Vec3 bodyPoint(double forward, double left, double up) {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        return new Vec3(this.getX() + fx * forward + fz * left, this.getY() + up, this.getZ() + fz * forward - fx * left);
    }

    private void placeParts() {
        for (int i = 0; i < HEADS; i++) {
            TrimawHead h = TrimawHead.byIndex(i);
            boolean low = headLow(h);
            boolean hanging = isHeadDead(h);
            Vec3 p = bodyPoint(low && !hanging ? h.lowForward : h.forward - (hanging ? 1.5 : 0.0),
                    low && !hanging ? h.lowLeft : h.left, low ? 0.6 : h.up);
            headParts[i].place(p.x, p.y, p.z);
        }
        Vec3 f = bodyPoint(TrimawRules.FORE_FORWARD, 0, 0), b = bodyPoint(-TrimawRules.HIND_BACK, 0, 0);
        fore.place(f.x, f.y, f.z);
        hind.place(b.x, b.y, b.z);
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        placeParts();
        if (this.level().isClientSide()) {
            chimneySmoke();
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (!homeSet) setHome(this.blockPosition());

        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, Vec3.atBottomCenterOf(home), TrimawRules.ARENA_RADIUS,
                    ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS).headroom = TrimawRules.ARENA_HEADROOM;
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(home));

        if (this.isAlive()) {
            for (int i = 0; i < HEADS; i++) {
                if (headHealth[i] <= 0.0F && (deadHeads() & (1 << i)) == 0) headFalls(level, TrimawHead.byIndex(i));
            }
        }
        attackController.tick();
        tickAttackMotion(level);
        keepToCavern(level);
        tickGeysers(level);
        if (this.tickCount % 5 == 0) tickBars(level);
    }

    /** The three bars follow the heads and show only to players down in the cavern. */
    private void tickBars(ServerLevel level) {
        List<ServerPlayer> inside = arenaPlayers(level);
        for (int i = 0; i < HEADS; i++) {
            bars[i].setProgress(Mth.clamp(headHealth[i], 0.0F, 1.0F));
            for (ServerPlayer p : List.copyOf(bars[i].getPlayers())) {
                if (!inside.contains(p) || headHealth[i] <= 0.0F) bars[i].removePlayer(p);
            }
            if (headHealth[i] > 0.0F) {
                for (ServerPlayer p : inside) bars[i].addPlayer(p);
            }
        }
    }

    /** Steam from the back vents; thick and lit with embers once it rages. */
    private void chimneySmoke() {
        if (this.isDeadOrDying() || this.tickCount % 2 != 0) return;
        int rage = Integer.bitCount(deadHeads());
        for (int n = 0; n <= rage; n++) {
            Vec3 p = bodyPoint(2.6 - this.random.nextInt(4) * 1.6, (this.random.nextDouble() - 0.5) * 2.4, 10.6);
            this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 0.0, 0.05 + rage * 0.03, 0.0);
            if (rage > 0) this.level().addParticle(ParticleTypes.LAVA, p.x, p.y, p.z, 0.0, 0.0, 0.0);
        }
    }

    private void headFalls(ServerLevel level, TrimawHead head) {
        this.entityData.set(DATA_DEAD_HEADS, deadHeads() | (1 << head.ordinal()));
        if (deadHeads() == ALL_DEAD) return;
        geysers.clear();
        refillPoise();
        attackController.startTransition(TrimawRules.HEAD_DEATH_TICKS);
        updateRage();
        BossHitPart<?> part = headParts[head.ordinal()];
        level.sendParticles(ParticleTypes.EXPLOSION, part.getX(), part.getY() + 1.5, part.getZ(), 3, 1.0, 0.8, 1.0, 0.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                part.getX(), part.getY() + 1.5, part.getZ(), 60, 1.4, 1.0, 1.4, 0.2);
        level.playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.RAVAGER_DEATH, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.0F, 0.6F);
        systemLine(level, "message.projectzero.trimaw.dead." + head.key);
    }

    private void updateRage() {
        var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(RAGE_SPEED_ID);
        int lost = Integer.bitCount(deadHeads());
        if (lost > 0) {
            speed.addTransientModifier(new AttributeModifier(RAGE_SPEED_ID, TrimawRules.ENRAGE_SPEED_BONUS * lost,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /** The heads howl their grief once the reeling ends. */
    @Override
    public void onTransitionComplete() {
        if (!(this.level() instanceof ServerLevel level)) return;
        level.playSound(null, this.getX(), this.getY() + 6.0, this.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 4.0F, 0.5F);
        ring(level, this.position(), 6.0);
        ring(level, this.position(), 10.0);
    }

    // ---------------------------------------------------------------- attacks

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel level)) return;
        if (phase == EnemyAttackPhase.SIGNAL && "steam_geysers".equals(attack.id())) markGeysers(level);
        if (phase == EnemyAttackPhase.STRIKE) {
            switch (attack.id()) {
                case "flame_breath" -> breathHits.clear();
                case "sulfur_spit" -> spitClouds(level);
                case "pounce" -> {
                    Vec3 v = this.getDeltaMovement();
                    this.setDeltaMovement(v.x, TrimawRules.POUNCE_LIFT, v.z);
                    this.hasImpulse = true;
                }
                case "vent_burst" -> {
                    for (double r = 3.0; r <= 12.0; r += 3.0) steamRing(level, this.position(), r);
                    level.playSound(null, this.getX(), this.getY() + 4.0, this.getZ(),
                            SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.7F);
                }
                default -> {}
            }
        } else if (phase == EnemyAttackPhase.END_POSE) {
            switch (attack.id()) {
                case "pounce", "paw_slam", "paw_slam_b" -> {
                    ring(level, this.position(), 6.0);
                    ring(level, this.position(), 10.5);
                    level.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6F, 0.5F);
                }
                case "steam_snap" -> ring(level, bodyPoint(TrimawHead.STEAM.lowForward, 0, 0), 3.0);
                default -> {}
            }
        }
    }

    private void tickAttackMotion(ServerLevel level) {
        EnemyAttack atk = attackController.currentAttack();
        if (atk == null || attackController.phase() != EnemyAttackPhase.STRIKE) return;
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        switch (atk.id()) {
            case "pounce" -> {
                this.setDeltaMovement(fx * TrimawRules.POUNCE_SPEED, this.getDeltaMovement().y, fz * TrimawRules.POUNCE_SPEED);
                this.hasImpulse = true;
            }
            case "blind_charge" -> {
                if (attackController.phaseTick() > 3 && this.horizontalCollision) {
                    crash(level);
                    return;
                }
                this.setDeltaMovement(fx * TrimawRules.CHARGE_SPEED, this.getDeltaMovement().y, fz * TrimawRules.CHARGE_SPEED);
                this.hasImpulse = true;
                if (this.tickCount % 2 == 0) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                            this.getX(), this.getY() + 0.3, this.getZ(), 14, 2.5, 0.2, 2.5, 0.15);
                }
            }
            case "flame_breath" -> breathe(level, atk);
            default -> {}
        }
    }

    /** The gate is wide enough for its body, so its own ground ends short of it; a charge stops there as at the wall. */
    private void keepToCavern(ServerLevel level) {
        double dx = this.getX() - (home.getX() + 0.5), dz = this.getZ() - (home.getZ() + 0.5), d = Math.hypot(dx, dz);
        if (d <= TrimawRules.ROAM_RADIUS) return;
        double k = TrimawRules.ROAM_RADIUS / d;
        this.setPos(home.getX() + 0.5 + dx * k, this.getY(), home.getZ() + 0.5 + dz * k);
        EnemyAttack atk = attackController.currentAttack();
        if (atk != null && attackController.phase() == EnemyAttackPhase.STRIKE && "blind_charge".equals(atk.id())) {
            crash(level);
        }
    }

    /** A charge that meets the wall rings its skull: a big bite out of its poise, often a stagger. */
    private void crash(ServerLevel level) {
        this.setDeltaMovement(Vec3.ZERO);
        Vec3 p = bodyPoint(9.0, 0, 3.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                p.x, p.y, p.z, 120, 3.0, 2.5, 3.0, 0.3);
        level.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 4, 2.0, 1.5, 2.0, 0.0);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.5F, 0.4F);
        attackController.cancelCurrentAttack();
        attackController.putCooldown("blind_charge", 200);
        ServerPlayer lured = this.getTarget() instanceof ServerPlayer sp ? sp : null;
        PoiseService.damagePoise(this, PoiseService.maxPoise(this) * TrimawRules.WALL_CRASH_POISE, lured);
    }

    /** The jet swings from its right to its left over the strike; each player is burned once, and a roll goes through it. */
    private void breathe(ServerLevel level, EnemyAttack atk) {
        float t = Mth.clamp(attackController.phaseTick() / (float) Math.max(1, atk.strike()), 0.0F, 1.0F);
        double swing = Mth.lerp(t, TrimawRules.BREATH_SWEEP_DEGREES, -TrimawRules.BREATH_SWEEP_DEGREES);
        double yaw = Math.toRadians(this.getYRot() + swing);
        double dx = -Math.sin(yaw), dz = Math.cos(yaw);
        Vec3 mouth = bodyPoint(TrimawHead.FLAME.forward + 1.5, TrimawHead.FLAME.left * 0.6, 2.4);
        for (int i = 0; i < 9; i++) {
            double d = 1.0 + i * (TrimawRules.BREATH_RANGE - 9.0) / 8.0;
            double spread = 0.15 + d * 0.09;
            level.sendParticles(ParticleTypes.FLAME, mouth.x + dx * d, mouth.y - d * 0.1, mouth.z + dz * d, 5, spread, spread * 0.6, spread, 0.03);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.LARGE_SMOKE, mouth.x + dx * d, mouth.y + 0.6, mouth.z + dz * d, 2, spread, spread, spread, 0.02);
        }
        if (attackController.phaseTick() % 5 == 0) {
            level.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.8F, 0.5F);
        }
        double cos = Math.cos(Math.toRadians(TrimawRules.BREATH_HALF_WIDTH_DEGREES));
        float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * TrimawRules.BREATH_DAMAGE);
        for (ServerPlayer p : arenaPlayers(level)) {
            if (p.isCreative() || breathHits.contains(p.getUUID())) continue;
            double px = p.getX() - this.getX(), pz = p.getZ() - this.getZ(), d = Math.hypot(px, pz);
            if (d > TrimawRules.BREATH_RANGE || d < 0.1 || (px * dx + pz * dz) / d < cos) continue;
            if (p.getY() > this.getY() + 6.0 || DodgeService.isInvulnerable(p) || !this.hasLineOfSight(p)) continue;
            breathHits.add(p.getUUID());
            if (p.hurt(this.damageSources().mobAttack(this), dmg)) p.igniteForSeconds(5.0F);
        }
    }

    private void markGeysers(ServerLevel level) {
        for (ServerPlayer p : arenaPlayers(level)) {
            for (int i = 0; i < TrimawRules.GEYSERS_PER_PLAYER; i++) {
                double a = this.random.nextDouble() * Math.PI * 2.0;
                double r = i == 0 ? 0.0 : 3.0 + this.random.nextDouble() * (TrimawRules.GEYSER_SCATTER - 3.0);
                addGeyser(level, p.getX() + Math.cos(a) * r, p.getY() + 1.0, p.getZ() + Math.sin(a) * r, i * 5);
            }
        }
        level.playSound(null, this.getX(), this.getY() + 4.0, this.getZ(), SoundEvents.LAVA_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    private void addGeyser(ServerLevel level, double x, double y, double z, int delay) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        for (int i = 0; i < 8 && level.getBlockState(m).getCollisionShape(level, m).isEmpty(); i++) m.move(0, -1, 0);
        geysers.add(new Geyser(new Vec3(x, m.getY() + 1.0, z), TrimawRules.GEYSER_WARNING_TICKS + delay));
    }

    private void tickGeysers(ServerLevel level) {
        for (Iterator<Geyser> it = geysers.iterator(); it.hasNext(); ) {
            Geyser g = it.next();
            if (--g.ticks > 0) {
                // the warning: a bubbling ring that tightens as the pressure builds
                double r = TrimawRules.GEYSER_RADIUS * (0.45 + 0.55 * g.ticks / TrimawRules.GEYSER_WARNING_TICKS);
                for (int i = 0; i < 6; i++) {
                    double a = (this.tickCount * 0.35) + i * Math.PI / 3.0;
                    level.sendParticles(ParticleTypes.SPLASH, g.pos.x + Math.cos(a) * r, g.pos.y + 0.15, g.pos.z + Math.sin(a) * r, 2, 0.1, 0.0, 0.1, 0.0);
                }
                level.sendParticles(ParticleTypes.CLOUD, g.pos.x, g.pos.y + 0.1, g.pos.z, 1, 0.5, 0.0, 0.5, 0.02);
                continue;
            }
            it.remove();
            for (int i = 0; i < 10; i++) {
                level.sendParticles(ParticleTypes.CLOUD, g.pos.x, g.pos.y + i * 0.8, g.pos.z, 6, 0.6, 0.3, 0.6, 0.06);
                level.sendParticles(ParticleTypes.SPLASH, g.pos.x, g.pos.y + i * 0.8, g.pos.z, 8, 0.7, 0.3, 0.7, 0.2);
            }
            level.playSound(null, g.pos.x, g.pos.y, g.pos.z, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.HOSTILE, 2.0F, 0.6F);
            level.playSound(null, g.pos.x, g.pos.y, g.pos.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.4F, 0.5F);
            AABB box = new AABB(g.pos, g.pos).inflate(TrimawRules.GEYSER_RADIUS, 0.0, TrimawRules.GEYSER_RADIUS).expandTowards(0, 6.0, 0);
            float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * TrimawRules.GEYSER_DAMAGE);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box, p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
                if (DodgeService.isInvulnerable(p)) continue;
                if (p.hurt(this.damageSources().mobAttack(this), dmg)) {
                    scald(p);
                    p.setDeltaMovement(p.getDeltaMovement().x, TrimawRules.GEYSER_LIFT, p.getDeltaMovement().z);
                    p.hurtMarked = true;
                    p.fallDistance = 0.0F;
                }
            }
        }
    }

    private static void scald(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
    }

    private void spitClouds(ServerLevel level) {
        List<ServerPlayer> targets = arenaPlayers(level);
        targets.removeIf(ServerPlayer::isCreative);
        Vec3 mouth = bodyPoint(TrimawHead.SULFUR.forward + 2.0, TrimawHead.SULFUR.left * 0.7, 3.0);
        for (int i = 0; i < TrimawRules.CLOUDS; i++) {
            Vec3 at = targets.isEmpty() ? bodyPoint(14.0, 0, 0) : targets.get(i % targets.size()).position();
            // the first lands on its mark, the rest cut off the ways out
            if (i >= Math.max(1, targets.size())) {
                double a = this.random.nextDouble() * Math.PI * 2.0;
                at = at.add(Math.cos(a) * 6.0, 0.0, Math.sin(a) * 6.0);
            }
            AreaEffectCloud cloud = new AreaEffectCloud(level, at.x, at.y + 0.1, at.z);
            cloud.setOwner(this);
            cloud.setRadius(TrimawRules.CLOUD_RADIUS);
            cloud.setWaitTime(TrimawRules.CLOUD_WAIT_TICKS);
            cloud.setDuration(TrimawRules.CLOUD_TICKS);
            cloud.setRadiusPerTick(-TrimawRules.CLOUD_RADIUS * 0.4F / TrimawRules.CLOUD_TICKS);
            cloud.setParticle(new DustParticleOptions(new Vector3f(0.86F, 0.80F, 0.18F), 1.8F));
            cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
            level.addFreshEntity(cloud);
            for (int s = 0; s <= 12; s++) {
                double t = s / 12.0;
                Vec3 p = mouth.lerp(at, t).add(0, 5.0 * t * (1.0 - t), 0);
                level.sendParticles(new DustParticleOptions(new Vector3f(0.86F, 0.80F, 0.18F), 2.0F), p.x, p.y, p.z, 3, 0.2, 0.2, 0.2, 0.0);
            }
        }
        level.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 2.5F, 0.5F);
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        TrimawHead h = TrimawHead.ofAttack(attack.id());
        if (h == TrimawHead.FLAME) target.igniteForSeconds(4.0F);
        else if (h == TrimawHead.SULFUR) target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
        else if (h == TrimawHead.STEAM || "vent_burst".equals(attack.id())) scald(target);
    }

    private static void ring(ServerLevel level, Vec3 c, double r) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState());
        int pts = Math.max(12, (int) (r * 4));
        for (int i = 0; i < pts; i++) {
            double a = i * Math.PI * 2.0 / pts;
            level.sendParticles(dust, c.x + Math.cos(a) * r, c.y + 0.2, c.z + Math.sin(a) * r, 3, 0.25, 0.15, 0.25, 0.12);
        }
    }

    private static void steamRing(ServerLevel level, Vec3 c, double r) {
        int pts = Math.max(12, (int) (r * 5));
        for (int i = 0; i < pts; i++) {
            double a = i * Math.PI * 2.0 / pts;
            level.sendParticles(ParticleTypes.CLOUD, c.x + Math.cos(a) * r, c.y + 0.6, c.z + Math.sin(a) * r, 3, 0.4, 0.8, 0.4, 0.05);
        }
    }

    // ---------------------------------------------------------------- attack picking

    private double angleTo(LivingEntity target) {
        double dx = target.getX() - this.getX(), dz = target.getZ() - this.getZ();
        float toTarget = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        return Math.abs(Mth.wrapDegrees(toTarget - this.getYRot()));
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        TrimawHead head = TrimawHead.ofAttack(attack.id());
        if (head != null && isHeadDead(head)) return false;          // a dead head is silent for good
        double angle = angleTo(target);
        return switch (attack.id()) {
            case "flame_snap" -> deadHeads() == 0 && angle <= TrimawRules.FRONT_HALF_ANGLE;   // one, two, three: needs all of them
            case "tail_club" -> angle >= TrimawRules.BEHIND_MIN_ANGLE;
            case "steam_geysers", "sulfur_spit", "vent_burst" -> true;
            default -> angle <= TrimawRules.FRONT_HALF_ANGLE;
        };
    }

    @Override
    public boolean invertAttackFacing(EnemyAttack attack) {
        return "tail_club".equals(attack.id());
    }

    @Override
    public boolean applyLungeDuringAttack(EnemyAttack attack) {
        return !"pounce".equals(attack.id()) && !"blind_charge".equals(attack.id());
    }

    @Override
    public int attackTokenCost(EnemyAttack attack) {
        return 2;
    }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        return -TrimawRules.ENRAGE_WINDUP_REDUCTION * (bossPhase() - 1);
    }

    // ---------------------------------------------------------------- reset & saving

    private void systemLine(ServerLevel level, String key) {
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(key).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : arenaPlayers(level)) p.sendSystemMessage(line);
    }

    private List<ServerPlayer> arenaPlayers(ServerLevel level) {
        double cx = home.getX() + 0.5, cz = home.getZ() + 0.5, r2 = TrimawRules.ARENA_RADIUS * TrimawRules.ARENA_RADIUS;
        return new ArrayList<>(level.getPlayers(p -> p.isAlive() && !p.isSpectator()
                && Math.abs(p.getY() - home.getY()) <= TrimawRules.ARENA_HEIGHT
                && (p.getX() - cx) * (p.getX() - cx) + (p.getZ() - cz) * (p.getZ() - cz) <= r2));
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_DEAD_HEADS, 0);
        this.lessons = 0;
        this.geysers.clear();
        this.setTarget(null);
        this.attackController.reset();
        refillPoise();
        updateRage();
        Vec3 h = Vec3.atBottomCenterOf(home);
        this.teleportTo(h.x, h.y, h.z);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void closeArena(ServerLevel level) {
        for (ServerBossEvent bar : bars) bar.removeAllPlayers();
        BossArenaLockService.unregisterOpenArena(level, this.getUUID());
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel sl) {
            this.entityData.set(DATA_DEAD_HEADS, ALL_DEAD);
            geysers.clear();
            closeArena(sl);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel sl) closeArena(sl);
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        for (int i = 0; i < HEADS; i++) tag.putFloat("Head_" + TrimawHead.byIndex(i).key, headHealth[i]);
        tag.putInt("DeadHeads", deadHeads());
        tag.put("Home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        loading = true;   // the saved health is already the sum of the heads
        try {
            super.readAdditionalSaveData(tag);
        } finally {
            loading = false;
        }
        for (int i = 0; i < HEADS; i++) {
            String key = "Head_" + TrimawHead.byIndex(i).key;
            if (tag.contains(key)) headHealth[i] = tag.getFloat(key);
        }
        this.entityData.set(DATA_DEAD_HEADS, tag.getInt("DeadHeads") & ALL_DEAD);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        updateRage();
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.INFERNAL.name());
    }

    // ---------------------------------------------------------------- EnemyAttackMob

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int t) { this.entityData.set(DATA_PHASE_TICK, t); }
    /** One phase per head lost: 1 with all three, 3 with one. */
    @Override public int bossPhase() { return Math.min(3, 1 + Integer.bitCount(deadHeads())); }
    @Override public String debugLabel() { return "Trimaw"; }
}
