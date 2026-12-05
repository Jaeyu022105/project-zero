package com.projectzero.mobs.slime;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Base class for Project Zero core-bearing slimes (DESIGN-DOCUMENT.md §22f).
 *
 * <ul>
 *   <li>A visible core orbits inside the jelly body ({@link #coreLocalOffset(float)}).</li>
 *   <li><b>Blunt</b> hits deal full damage only when the attacker's aim ray intersects the core.</li>
 *   <li><b>Slash / Pierce</b> hits deal reduced damage and split large/medium slimes into two
 *       smaller slimes (up to {@link SlimeRules#MAX_SPLIT_TIER} splits).</li>
 *   <li>Each {@link SlimeKind} adds its own biome trait (Mana, Brine, Sulfur, Bog, Rime).</li>
 * </ul>
 */
public abstract class AbstractCoreSlimeEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "core_slime";
    private static final String TAG_SPLIT_TIER = "SplitTier";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(AbstractCoreSlimeEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(AbstractCoreSlimeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(AbstractCoreSlimeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SPLIT_TIER =
            SynchedEntityData.defineId(AbstractCoreSlimeEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private int splitGraceTicks = 0;
    private boolean sulfurBurstTriggered = false;

    protected AbstractCoreSlimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public abstract SlimeKind slimeKind();

    public static AttributeSupplier.Builder createAttributes(SlimeKind kind) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.baseHealth())
                .add(Attributes.ATTACK_DAMAGE, kind.baseAttack())
                .add(Attributes.MOVEMENT_SPEED, kind.baseSpeed())
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.20);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_SPLIT_TIER, SlimeRules.MAX_SPLIT_TIER);
    }

    public int splitTier() {
        return this.entityData.get(DATA_SPLIT_TIER);
    }

    public void setSplitTier(int tier) {
        int clamped = Mth.clamp(tier, 0, SlimeRules.MAX_SPLIT_TIER);
        this.entityData.set(DATA_SPLIT_TIER, clamped);
        this.refreshDimensions();
        applyTierStats(clamped);
    }

    private void applyTierStats(int tier) {
        SlimeKind kind = slimeKind();
        AttributeInstance maxHp = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            double scaled = Math.max(4.0, kind.baseHealth() * SlimeRules.healthScaleForTier(tier));
            maxHp.setBaseValue(scaled);
            if (this.getHealth() > scaled) {
                this.setHealth((float) scaled);
            }
        }
        AttributeInstance atk = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.setBaseValue(Math.max(1.5, kind.baseAttack() * SlimeRules.attackScaleForTier(tier)));
        }
        this.xpReward = tier == 2 ? 10 : (tier == 1 ? 6 : 3);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SPLIT_TIER.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        float s = SlimeRules.sizeForTier(splitTier());
        return EntityDimensions.scalable(s, s);
    }

    /**
     * Local offset (in blocks) of the moving core relative to the slime's geometric center.
     * Deterministic from tickCount + entityId so server hit detection and client rendering match.
     */
    public Vec3 coreLocalOffset(float partialTick) {
        float size = SlimeRules.sizeForTier(splitTier());
        double orbit = size * SlimeRules.CORE_ORBIT_FRACTION;
        double t = (this.tickCount + partialTick) * 0.11 + (this.getId() & 31) * 0.7;
        double ox = Math.cos(t) * orbit;
        double oy = Math.sin(t * 1.4) * (orbit * 0.65);
        double oz = Math.sin(t) * orbit;
        return new Vec3(ox, oy, oz);
    }

    /** World-space position of the moving core center. */
    public Vec3 coreWorldPosition(float partialTick) {
        float size = SlimeRules.sizeForTier(splitTier());
        Vec3 local = coreLocalOffset(partialTick);
        return new Vec3(this.getX() + local.x, this.getY() + size * 0.5 + local.y, this.getZ() + local.z);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.05, 2.2, 30.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnData);
        if (spawnType != MobSpawnType.CONVERSION) {
            setSplitTier(SlimeRules.MAX_SPLIT_TIER);
            this.setHealth(this.getMaxHealth());
        }
        return data;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (splitGraceTicks > 0) splitGraceTicks--;

        attackController.tick();

        // Sulfur Slime: bursts if burning!
        if (slimeKind() == SlimeKind.SULFUR && !sulfurBurstTriggered && this.isOnFire() && this.isAlive()) {
            triggerSulfurBurst();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || amount <= 0.0F) {
            return super.hurt(source, amount);
        }

        Set<DamageTag> tags = AffinityService.incomingTags(source, this);
        SlimeKind kind = slimeKind();

        // Sulfur Slime: Sun hits ignite and trigger the no-block-damage burst.
        if (kind == SlimeKind.SULFUR && !sulfurBurstTriggered
                && (tags.contains(DamageTag.SUN) || source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE))) {
            triggerSulfurBurst();
            return true;
        }

        // Mana Slime: Storm pops it cleanly for bonus damage instead of splitting.
        if (kind == SlimeKind.MANA && tags.contains(DamageTag.STORM)) {
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(),
                        18, 0.4, 0.4, 0.4, 0.15);
                sLevel.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                        SoundSource.HOSTILE, 0.65F, 1.6F);
            }
            return super.hurt(source, amount * SlimeRules.MANA_STORM_POP_MULTIPLIER);
        }

        boolean isBlunt = tags.contains(DamageTag.BLUNT);
        boolean isSlashOrPierce = tags.contains(DamageTag.SLASH) || tags.contains(DamageTag.PIERCE);
        boolean hasElement = tags.stream().anyMatch(DamageTag::isElemental);

        // Blunt attacks must aim at the moving core to deal full damage.
        if (isBlunt && !hasElement) {
            Entity attacker = source.getEntity();
            if (attacker instanceof LivingEntity living && !aimHitsCore(living)) {
                if (this.level() instanceof ServerLevel sLevel) {
                    sLevel.playSound(null, this.blockPosition(), SoundEvents.SLIME_SQUISH,
                            SoundSource.HOSTILE, 0.9F, 0.65F);
                }
                return super.hurt(source, amount * SlimeRules.BLUNT_MISS_MULTIPLIER);
            }
            // Core hit!
            if (this.level() instanceof ServerLevel sLevel) {
                Vec3 c = coreWorldPosition(0.0F);
                sLevel.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 10, 0.15, 0.15, 0.15, 0.1);
                sLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK,
                        SoundSource.HOSTILE, 0.85F, 1.35F);
            }
            return super.hurt(source, amount);
        }

        // Slash / Pierce (or any Physical on Mana Slime) splits big/medium slimes instead of hurting much.
        boolean triggersSplit = isSlashOrPierce || (kind == SlimeKind.MANA && isBlunt);
        if (triggersSplit && !hasElement) {
            if (splitTier() > 0 && splitGraceTicks <= 0 && amount >= SlimeRules.SPLIT_MIN_DAMAGE) {
                splitIntoSmaller(source.getEntity());
                return true;
            }
            return super.hurt(source, amount * SlimeRules.SLASH_PIERCE_MULTIPLIER);
        }

        return super.hurt(source, amount);
    }

    /** Ray-vs-sphere test from the attacker's eye along their look vector against the moving core. */
    private boolean aimHitsCore(LivingEntity attacker) {
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = attacker.getLookAngle().normalize();
        Vec3 core = coreWorldPosition(0.0F);
        Vec3 toCore = core.subtract(eye);
        double proj = toCore.dot(look);
        if (proj < 0.0 || proj > 8.0) return false;
        Vec3 closest = eye.add(look.scale(proj));
        double coreRadius = SlimeRules.sizeForTier(splitTier()) * SlimeRules.CORE_HIT_FRACTION
                + SlimeRules.CORE_AIM_FORGIVENESS;
        return closest.distanceToSqr(core) <= coreRadius * coreRadius;
    }

    private void splitIntoSmaller(@Nullable Entity attacker) {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        int nextTier = splitTier() - 1;
        if (nextTier < 0) return;

        sLevel.playSound(null, this.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.1F, 1.25F);
        sLevel.sendParticles(ParticleTypes.ITEM_SLIME,
                this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(),
                16, 0.35, 0.25, 0.35, 0.08);

        for (int i = 0; i < 2; i++) {
            Entity spawned = this.getType().create(sLevel);
            if (!(spawned instanceof AbstractCoreSlimeEntity child)) continue;
            double side = (i == 0 ? -0.45 : 0.45);
            child.moveTo(this.getX() + side, this.getY() + 0.1, this.getZ() + (i == 0 ? 0.25 : -0.25),
                    this.getYRot(), this.getXRot());
            child.setSplitTier(nextTier);
            child.setHealth(child.getMaxHealth());
            child.splitGraceTicks = SlimeRules.SPLIT_GRACE_TICKS;
            child.setDeltaMovement(side * 0.55, 0.28, (i == 0 ? 0.2 : -0.2));
            if (attacker instanceof LivingEntity living && !(attacker instanceof Player p && p.isCreative())) {
                child.setTarget(living);
            }
            sLevel.addFreshEntity(child);
        }
        this.discard();
    }

    private void triggerSulfurBurst() {
        if (sulfurBurstTriggered || !(this.level() instanceof ServerLevel sLevel)) return;
        sulfurBurstTriggered = true;
        // ExplosionInteraction.NONE guarantees zero block damage (§22f).
        sLevel.explode(this, this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(),
                SlimeRules.SULFUR_BURST_RADIUS, false, Level.ExplosionInteraction.NONE);
        AABB box = this.getBoundingBox().inflate(SlimeRules.SULFUR_BURST_RADIUS);
        List<LivingEntity> victims = sLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive());
        for (LivingEntity v : victims) {
            v.hurt(this.damageSources().explosion(this, this), SlimeRules.SULFUR_BURST_DAMAGE);
            v.igniteForSeconds(3.0F);
        }
        this.discard();
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        switch (slimeKind()) {
            case BRINE -> {
                // Slippery salt footing: brief Speed + forward/sideways slide impulse.
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SlimeRules.BRINE_SLIP_TICKS, 0));
                Vec3 dir = target.position().subtract(this.position());
                Vec3 horiz = new Vec3(dir.x, 0.0, dir.z);
                if (horiz.lengthSqr() > 1.0E-4) {
                    Vec3 push = horiz.normalize().scale(SlimeRules.BRINE_SLIDE_IMPULSE);
                    target.setDeltaMovement(target.getDeltaMovement().add(push.x, 0.08, push.z));
                    target.hurtMarked = true;
                }
                sLevel.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 0.1, target.getZ(),
                        8, 0.35, 0.05, 0.35, 0.02);
            }
            case BOG -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        SlimeRules.BOG_SLOW_TICKS, SlimeRules.BOG_SLOW_AMPLIFIER));
                sLevel.sendParticles(ParticleTypes.ITEM_SLIME, target.getX(), target.getY() + 0.5, target.getZ(),
                        8, 0.3, 0.2, 0.3, 0.05);
            }
            case RIME -> AilmentService.applyElementalAilment(DamageTag.FROST, target, this);
            default -> {}
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_SPLIT_TIER, splitTier());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_SPLIT_TIER)) {
            setSplitTier(tag.getInt(TAG_SPLIT_TIER));
        }
    }

    // ---- EnemyAttackMob ----

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
}
