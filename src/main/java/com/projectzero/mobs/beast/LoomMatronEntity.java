package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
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
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Loom Matron (D-rank mini-boss, Beast, roster round 1): a hunched spider with a loom of glowing web on her
 * back. She throws snaring web nets ({@code web_snare}, slows hard), bites ({@code fang_strike}) and rears
 * into a leg sweep ({@code loom_sweep}). When she first notices a hunter she spins {@link BeastRules#MATRON_NESTS}
 * silk nests around her lair; while any nest stands, brood keep hatching from it. Burn the nests (or tear them
 * down) to stop the brood.
 */
public class LoomMatronEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "loom_matron";

    private final List<BlockPos> nests = new ArrayList<>();
    private boolean nestsSpun = false;
    private int hatchTicks = BeastRules.MATRON_HATCH_INTERVAL / 2;

    public LoomMatronEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 40);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BeastRules.MATRON_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BeastRules.MATRON_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, BeastRules.MATRON_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, BeastRules.MATRON_KB_RESIST)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 3.2, 0.3F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, SilkfangBroodEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int attackTokenCost(EnemyAttack attack) {
        return 2;
    }

    @Override
    protected void beastServerTick() {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        LivingEntity target = this.getTarget();
        if (target == null) return;
        if (!nestsSpun) {
            nestsSpun = true;
            spinNests(sLevel);
        }
        if (this.tickCount % 20 == 0) {
            nests.removeIf(p -> !sLevel.getBlockState(p).is(ModBlocks.SILK_NEST.get()));
        }
        if (nests.isEmpty() || --hatchTicks > 0) return;
        hatchTicks = BeastRules.MATRON_HATCH_INTERVAL;
        int live = sLevel.getEntitiesOfClass(SilkfangBroodEntity.class, this.getBoundingBox().inflate(16)).size();
        if (live >= BeastRules.MATRON_BROOD_CAP) return;
        BlockPos nest = nests.get(this.random.nextInt(nests.size()));
        SilkfangBroodEntity brood = ModEntities.SILKFANG_BROOD.get().create(sLevel);
        if (brood == null) return;
        brood.moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, this.random.nextFloat() * 360F, 0);
        brood.finalizeSpawn(sLevel, sLevel.getCurrentDifficultyAt(nest), MobSpawnType.MOB_SUMMONED, null);
        brood.setTarget(target);
        copyGateTags(brood);
        sLevel.addFreshEntity(brood);
        sLevel.sendParticles(ParticleTypes.WHITE_ASH, nest.getX() + 0.5, nest.getY() + 0.5, nest.getZ() + 0.5,
                12, 0.3, 0.3, 0.3, 0.02);
        sLevel.playSound(null, nest, SoundEvents.FROGSPAWN_HATCH, SoundSource.HOSTILE, 0.9F, 1.2F);
    }

    /** Brood hatched in a gate count as gate monsters of the same rank and level as their Matron. */
    private void copyGateTags(SilkfangBroodEntity brood) {
        var src = this.getPersistentData();
        var dst = brood.getPersistentData();
        for (String key : List.of(com.projectzero.gates.MobScaling.GATE_MONSTER_KEY,
                com.projectzero.gates.GateDungeonArena.DUNGEON_SLOT_KEY)) {
            if (src.contains(key)) dst.put(key, src.get(key).copy());
        }
        var rank = com.projectzero.gates.MobScaling.getRank(this);
        if (rank != null) {
            com.projectzero.gates.MobScaling.apply(brood, rank, com.projectzero.gates.MobScaling.effectiveLevel(this));
        }
    }

    private void spinNests(ServerLevel sLevel) {
        int r = BeastRules.MATRON_NEST_RADIUS;
        for (int tries = 0; tries < 40 && nests.size() < BeastRules.MATRON_NESTS; tries++) {
            double ang = this.random.nextDouble() * Math.PI * 2;
            int dist = 3 + this.random.nextInt(r - 2);
            BlockPos base = BlockPos.containing(this.getX() + Math.cos(ang) * dist, this.getY(), this.getZ() + Math.sin(ang) * dist);
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos p = base.above(dy);
                if (sLevel.getBlockState(p).isAir() && sLevel.getBlockState(p.below()).isFaceSturdy(sLevel, p.below(), net.minecraft.core.Direction.UP)) {
                    sLevel.setBlock(p, ModBlocks.SILK_NEST.get().defaultBlockState(), 3);
                    nests.add(p.immutable());
                    sLevel.sendParticles(ParticleTypes.WHITE_ASH, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.01);
                    break;
                }
            }
        }
        if (!nests.isEmpty()) {
            sLevel.playSound(null, this.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.HOSTILE, 1.0F, 0.6F);
        }
    }

    /** Nests are hers: when she dies they wither and drop their silk. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel sLevel) {
            for (BlockPos p : nests) {
                if (sLevel.getBlockState(p).is(ModBlocks.SILK_NEST.get())) sLevel.destroyBlock(p, true);
            }
            for (SilkfangBroodEntity b : sLevel.getEntitiesOfClass(SilkfangBroodEntity.class, new AABB(this.blockPosition()).inflate(20))) {
                b.setTarget(null);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("NestsSpun", nestsSpun);
        ListTag list = new ListTag();
        for (BlockPos p : nests) list.add(LongTag.valueOf(p.asLong()));
        tag.put("Nests", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nestsSpun = tag.getBoolean("NestsSpun");
        nests.clear();
        for (Tag t : tag.getList("Nests", Tag.TAG_LONG)) nests.add(BlockPos.of(((LongTag) t).getAsLong()));
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 0.55F; }
    @Override public String debugLabel() { return "Matron"; }
}
