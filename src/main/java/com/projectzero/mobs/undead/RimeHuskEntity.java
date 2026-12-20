package com.projectzero.mobs.undead;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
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
 * Rime Husk (C-rank Undead, roster round 2): a dead thing frozen inside a shell of grey-blue rime, icicles
 * hanging from its jaw and arms. Its claws freeze ({@code rime_claw}) and its breath frosts the ground in front of
 * it ({@code frost_breath}). Fire or Sun thaws the shell ({@link #STATE_THAWED}): armor gone, slower, dripping.
 * In the cold it knits the rime back. When it dies it shatters in a burst of ice shards; step back.
 */
public class RimeHuskEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "rime_husk";
    public static final int STATE_THAWED = 1;
    private static final ResourceLocation THAW_ARMOR = ResourceLocation.fromNamespaceAndPath("projectzero", "rime_thaw_armor");
    private static final ResourceLocation THAW_SPEED = ResourceLocation.fromNamespaceAndPath("projectzero", "rime_thaw_speed");

    private int thawTicks;

    public RimeHuskEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 22);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, UndeadRules.HUSK_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, UndeadRules.HUSK_ATTACK)
                .add(Attributes.ARMOR, UndeadRules.HUSK_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, UndeadRules.HUSK_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 2.2, 0.15F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, RimeHuskEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    public boolean isThawed() {
        return thawTicks > 0;
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (target.canFreeze()) {
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 80, target.getTicksFrozen() + UndeadRules.HUSK_FREEZE_PER_HIT));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide) {
            var tags = AffinityService.incomingTags(source, this);
            if (source.is(DamageTypeTags.IS_FIRE) || tags.contains(DamageTag.SUN)) thaw();
        }
        return super.hurt(source, amount);
    }

    private void thaw() {
        boolean was = isThawed();
        thawTicks = UndeadRules.THAW_TICKS;
        if (was) return;
        var armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null && !armor.hasModifier(THAW_ARMOR)) {
            armor.addTransientModifier(new AttributeModifier(THAW_ARMOR, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(THAW_SPEED)) {
            speed.addTransientModifier(new AttributeModifier(THAW_SPEED, -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        this.playSound(SoundEvents.GLASS_BREAK, 1.0F, 0.6F);
    }

    private void refreeze() {
        var armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(THAW_ARMOR);
        var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(THAW_SPEED);
        this.playSound(SoundEvents.POWDER_SNOW_PLACE, 1.0F, 0.6F);
    }

    @Override
    protected void beastServerTick() {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        if (thawTicks > 0) {
            setBeastState(STATE_THAWED);
            if (this.tickCount % 4 == 0) {
                sLevel.sendParticles(ParticleTypes.DRIPPING_WATER, this.getX(), this.getY() + 1.2, this.getZ(), 2, 0.3, 0.5, 0.3, 0);
            }
            if (--thawTicks == 0) refreeze();
            return;
        }
        setBeastState(STATE_NONE);
        if (this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()
                && (sLevel.getBiome(this.blockPosition()).value().coldEnoughToSnow(this.blockPosition())
                    || this.getBlockStateOn().is(Blocks.PACKED_ICE) || this.getBlockStateOn().is(Blocks.BLUE_ICE)
                    || this.getBlockStateOn().is(Blocks.ICE) || this.getBlockStateOn().is(Blocks.SNOW_BLOCK))) {
            this.heal(UndeadRules.COLD_REGEN);
            sLevel.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0, this.getZ(), 4, 0.3, 0.5, 0.3, 0.01);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                this.getX(), this.getY() + 1.0, this.getZ(), 40, 0.6, 0.7, 0.6, 0.2);
        sLevel.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0, this.getZ(), 20, 1.2, 0.6, 1.2, 0.05);
        sLevel.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4F, 0.5F);
        for (LivingEntity v : sLevel.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(UndeadRules.SHATTER_RADIUS),
                e -> e != this && e.isAlive() && !(e instanceof RimeHuskEntity))) {
            v.hurt(this.damageSources().freeze(), UndeadRules.SHATTER_DAMAGE);
            if (v.canFreeze()) v.setTicksFrozen(Math.max(v.getTicksFrozen(), UndeadRules.SHATTER_FREEZE + v.getTicksRequiredToFreeze() / 2));
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.STRAY_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.STRAY_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.STRAY_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
    @Override public String debugLabel() { return "Rime Husk"; }
}
