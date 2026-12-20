package com.projectzero.mobs.scalekin;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Scalekin Brood-priest (C-rank, roster round 2): an old Scalekin in a cloak of shed skins, leaning on a staff
 * hung with egg-shell charms. Mid-fight it lays a clutch ({@code lay_clutch}): {@link ScalekinRules#CLUTCH_SIZE}
 * eggs around it that hatch young warriors after {@link ScalekinRules#EGG_HATCH_TICKS} ticks unless smashed.
 * It keeps its distance and jabs with the staff ({@code staff_jab}) when cornered. Its unhatched eggs go cold
 * when it dies.
 */
public class ScalekinBroodPriestEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "scalekin_brood_priest";

    /** Each laid egg: its block and the game time it hatches. */
    private final List<long[]> eggs = new ArrayList<>();

    public ScalekinBroodPriestEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 26);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, ScalekinRules.PRIEST_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ScalekinRules.PRIEST_ATTACK)
                .add(Attributes.ARMOR, ScalekinRules.PRIEST_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, ScalekinRules.PRIEST_SPEED)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, ScalekinRules.PRIEST_KEEP_DISTANCE, 0.35F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, ScalekinWarriorEntity.class,
                ScalekinSpitterEntity.class, ScalekinBroodPriestEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("lay_clutch".equals(attack.id())) return liveEggs() < ScalekinRules.MAX_LIVE_EGGS;
        return true;
    }

    private int liveEggs() {
        return eggs.size();
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!"lay_clutch".equals(attack.id()) || phase != EnemyAttackPhase.STRIKE) return;
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        int laid = 0;
        for (int tries = 0; tries < 24 && laid < ScalekinRules.CLUTCH_SIZE && liveEggs() < ScalekinRules.MAX_LIVE_EGGS; tries++) {
            double ang = this.random.nextDouble() * Math.PI * 2;
            double dist = 1.5 + this.random.nextDouble() * 1.5;
            BlockPos base = BlockPos.containing(this.getX() + Math.cos(ang) * dist, this.getY(), this.getZ() + Math.sin(ang) * dist);
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos p = base.above(dy);
                if (sLevel.getBlockState(p).isAir() && sLevel.getBlockState(p.below()).isFaceSturdy(sLevel, p.below(), Direction.UP)) {
                    sLevel.setBlock(p, ModBlocks.SCALEKIN_EGG.get().defaultBlockState(), 3);
                    eggs.add(new long[]{p.asLong(), sLevel.getGameTime() + ScalekinRules.EGG_HATCH_TICKS});
                    sLevel.sendParticles(ParticleTypes.SPLASH, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.02);
                    laid++;
                    break;
                }
            }
        }
        if (laid > 0) sLevel.playSound(null, this.blockPosition(), SoundEvents.TURTLE_LAY_EGG, SoundSource.HOSTILE, 1.2F, 0.8F);
    }

    @Override
    protected void beastServerTick() {
        if (!(this.level() instanceof ServerLevel sLevel) || eggs.isEmpty() || this.tickCount % 5 != 0) return;
        long now = sLevel.getGameTime();
        eggs.removeIf(e -> {
            BlockPos p = BlockPos.of(e[0]);
            if (!sLevel.getBlockState(p).is(ModBlocks.SCALEKIN_EGG.get())) return true;   // smashed
            if (now < e[1]) {
                if (e[1] - now < 30 && this.random.nextInt(3) == 0) {
                    sLevel.playSound(null, p, SoundEvents.TURTLE_EGG_CRACK, SoundSource.HOSTILE, 0.7F, 1.0F);
                }
                return false;
            }
            hatch(sLevel, p);
            return true;
        });
    }

    private void hatch(ServerLevel sLevel, BlockPos p) {
        sLevel.removeBlock(p, false);
        sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.SCALEKIN_EGG.get().defaultBlockState()),
                p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, 16, 0.25, 0.25, 0.25, 0.1);
        sLevel.playSound(null, p, SoundEvents.TURTLE_EGG_HATCH, SoundSource.HOSTILE, 1.0F, 0.9F);
        ScalekinWarriorEntity young = ModEntities.SCALEKIN_WARRIOR.get().create(sLevel);
        if (young == null) return;
        young.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, this.random.nextFloat() * 360F, 0);
        young.finalizeSpawn(sLevel, sLevel.getCurrentDifficultyAt(p), MobSpawnType.MOB_SUMMONED, null);
        inheritGate(this, young);
        var scale = young.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(ScalekinRules.HATCHLING_SCALE);
        var hp = young.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(hp.getBaseValue() * ScalekinRules.HATCHLING_HEALTH_SHARE);
        young.setHealth(young.getMaxHealth());
        young.setTarget(this.getTarget());
        sLevel.addFreshEntity(young);
    }

    /** Without the priest's warmth its unhatched eggs go cold and crumble. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel sLevel) {
            for (long[] e : eggs) {
                BlockPos p = BlockPos.of(e[0]);
                if (sLevel.getBlockState(p).is(ModBlocks.SCALEKIN_EGG.get())) sLevel.destroyBlock(p, false);
            }
            eggs.clear();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (long[] e : eggs) {
            CompoundTag t = new CompoundTag();
            t.putLong("Pos", e[0]);
            t.putLong("Hatch", e[1]);
            list.add(t);
        }
        tag.put("Eggs", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        eggs.clear();
        for (Tag t : tag.getList("Eggs", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            eggs.add(new long[]{c.getLong("Pos"), c.getLong("Hatch")});
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.TURTLE_AMBIENT_LAND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override public String debugLabel() { return "Scalekin Brood-priest"; }
}
