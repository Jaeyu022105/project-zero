package com.projectzero.mobs.undead;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
import net.minecraft.world.level.block.Blocks;

/**
 * Salt-walker (C-rank Undead, roster round 2, DESIGN-DOCUMENT.md §22f): a dead thing walking the Salt Flats
 * inside a thick white crust of salt. The crust is a pool of {@link UndeadRules#CRUST_POINTS} that soaks hits
 * (Blunt cracks it twice as fast); water and rain dissolve it. Crusted it is slow and tough ({@link #STATE_NONE});
 * bare ({@link #STATE_BARE}) it is fast and frail. Its blows leave a salt thirst (Hunger).
 * Attacks: {@code salt_swipe} (a heavy crusted arm) and {@code brine_grab} (a two-handed lunge).
 */
public class SaltWalkerEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "salt_walker";
    public static final int STATE_BARE = 1;
    private static final ResourceLocation BARE_SPEED = ResourceLocation.fromNamespaceAndPath("projectzero", "salt_bare_speed");
    private static final EntityDataAccessor<Float> DATA_CRUST =
            SynchedEntityData.defineId(SaltWalkerEntity.class, EntityDataSerializers.FLOAT);

    private float crust = UndeadRules.CRUST_POINTS;

    public SaltWalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 22);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, UndeadRules.SALT_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, UndeadRules.SALT_ATTACK)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.MOVEMENT_SPEED, UndeadRules.SALT_SPEED_CRUSTED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CRUST, 1F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 2.2, 0.2F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, SaltWalkerEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 0..1 crust left, synced: the model thins the crust plates with it. */
    public float crustFraction() {
        return this.entityData.get(DATA_CRUST);
    }

    public boolean isBare() {
        return crust <= 0F;
    }

    private void setCrust(float value) {
        boolean wasBare = isBare();
        crust = Mth.clamp(value, 0F, UndeadRules.CRUST_POINTS);
        this.entityData.set(DATA_CRUST, crust / UndeadRules.CRUST_POINTS);
        if (!wasBare && isBare()) shed();
    }

    /** The last of the crust falls away: it straightens up and quickens. */
    private void shed() {
        var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(BARE_SPEED)) {
            speed.addTransientModifier(new AttributeModifier(BARE_SPEED,
                    UndeadRules.SALT_SPEED_BARE - UndeadRules.SALT_SPEED_CRUSTED, AttributeModifier.Operation.ADD_VALUE));
        }
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                    this.getX(), this.getY() + 1.0, this.getZ(), 30, 0.4, 0.6, 0.4, 0.15);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.DRIPSTONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || isBare() || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            return super.hurt(source, isBare() && !this.level().isClientSide ? amount * UndeadRules.BARE_DAMAGE_MULT : amount);
        }
        boolean blunt = AffinityService.incomingTags(source, this).contains(DamageTag.BLUNT);
        float soak = amount * (1F - UndeadRules.CRUST_BLEED) * (blunt ? 2F : 1F);
        boolean ok = super.hurt(source, amount * UndeadRules.CRUST_BLEED);
        if (ok) {
            setCrust(crust - soak);
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                        this.getX(), this.getY() + 1.2, this.getZ(), 8, 0.3, 0.4, 0.3, 0.1);
            }
        }
        return ok;
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.HUNGER, UndeadRules.THIRST_TICKS, 1));
    }

    @Override
    protected void beastServerTick() {
        setBeastState(isBare() ? STATE_BARE : STATE_NONE);
        if (isBare() || this.tickCount % 10 != 0 || !(this.level() instanceof ServerLevel sLevel)) return;
        if (this.isInWaterRainOrBubble()) {
            setCrust(crust - UndeadRules.CRUST_DISSOLVE);
            sLevel.sendParticles(ParticleTypes.FALLING_WATER, this.getX(), this.getY() + 1.4, this.getZ(), 3, 0.3, 0.4, 0.3, 0);
            if (this.random.nextInt(3) == 0) sLevel.playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.4F, 1.6F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Crust", crust);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Crust")) setCrust(tag.getFloat("Crust"));
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.HUSK_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return isBare() ? SoundEvents.HUSK_HURT : SoundEvents.DRIPSTONE_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.HUSK_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
    @Override public String debugLabel() { return "Salt-walker"; }
}
