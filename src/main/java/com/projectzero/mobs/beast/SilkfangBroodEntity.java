package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Silkfang Brood (D-rank Beast, roster round 1): hand-sized pale spiders. Spawned under a ceiling, a brood
 * climbs up and hangs on a thread until a player walks beneath, then drops on them. They hatch from the
 * Loom Matron's silk nests while she fights.
 */
public class SilkfangBroodEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "silkfang_brood";
    public static final int STATE_HANGING = 1;

    /** Length of the thread above the brood while it hangs, in blocks (client reads it from the state). */
    private double threadTop = 0;
    private boolean triedHang = false;

    public SilkfangBroodEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 3);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BeastRules.BROOD_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BeastRules.BROOD_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, BeastRules.BROOD_SPEED)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable() {
        return this.horizontalCollision;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.2, 1.2, 0.7F) {
            @Override public boolean canUse() { return !isHanging() && super.canUse(); }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override public boolean canUse() { return !isHanging() && super.canUse(); }
        });
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, SilkfangBroodEntity.class, LoomMatronEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isHanging() {
        return beastState() == STATE_HANGING;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        // Gate and natural spawns try to hang; eggs, commands and hatching start on the ground.
        triedHang = !(reason == MobSpawnType.EVENT || reason == MobSpawnType.NATURAL || reason == MobSpawnType.STRUCTURE);
        return out;
    }

    @Override
    protected void beastServerTick() {
        if (!triedHang && this.tickCount > 2) {
            triedHang = true;
            tryHang();
        }
        if (!isHanging()) return;
        this.setDeltaMovement(Vec3.ZERO);
        this.getNavigation().stop();
        Player below = this.level().getNearestPlayer(this.getX(), this.getY() - 3, this.getZ(),
                BeastRules.BROOD_DROP_RADIUS + 3, p -> net.minecraft.world.entity.EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p)
                        && p.getY() < this.getY()
                        && Math.hypot(p.getX() - this.getX(), p.getZ() - this.getZ()) < BeastRules.BROOD_DROP_RADIUS);
        if (below != null || this.hurtTime > 0) drop(below);
    }

    private void tryHang() {
        BlockPos p = this.blockPosition();
        for (int dy = 2; dy <= BeastRules.BROOD_HANG_MAX; dy++) {
            BlockPos up = p.above(dy);
            if (!this.level().getBlockState(up).isAir() && this.level().getBlockState(up).isSolidRender(this.level(), up)) {
                this.setPos(this.getX(), up.getY() - 0.45, this.getZ());
                this.setNoGravity(true);
                threadTop = up.getY();
                setBeastState(STATE_HANGING);
                return;
            }
        }
    }

    private void drop(@Nullable Player target) {
        setBeastState(STATE_NONE);
        this.setNoGravity(false);
        this.playSound(SoundEvents.SPIDER_AMBIENT, 0.8F, 1.7F);
        if (target != null) this.setTarget(target);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("TriedHang", triedHang);
        tag.putDouble("ThreadTop", threadTop);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        triedHang = tag.getBoolean("TriedHang");
        threadTop = tag.getDouble("ThreadTop");
        if (isHanging()) this.setNoGravity(true);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 1.8F; }
    @Override protected float getSoundVolume() { return 0.5F; }
    @Override public String debugLabel() { return "Brood"; }
}
