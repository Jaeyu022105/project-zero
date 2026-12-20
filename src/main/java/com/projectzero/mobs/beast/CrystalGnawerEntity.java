package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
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
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Crystal Gnawer (E-rank Beast, roster round 1): a dog-sized rodent with amethyst incisors that chews on
 * crystal clusters. Comes in swarms of 5-8 ({@link BeastPacks#spawnGnawerSwarm}); when two of its packmates
 * fall, the rest break and scatter for a while. Its crystal teeth grow back while it chews.
 */
public class CrystalGnawerEntity extends AbstractBeastEntity implements BeastPacks.PackMember {
    public static final String MOB_KEY = "crystal_gnawer";
    public static final int STATE_CHEWING = 1;
    public static final int STATE_FLEEING = 2;

    private int packId;
    private int fallenMates;
    private int fleeTicks;
    private int chewTicks;
    private int chewCooldown = 40;
    private @Nullable BlockPos chewPos;

    public CrystalGnawerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 3);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BeastRules.GNAWER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BeastRules.GNAWER_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, BeastRules.GNAWER_SPEED)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 12.0F, 1.1, 1.45) {
            @Override public boolean canUse() { return fleeTicks > 0 && super.canUse(); }
            @Override public boolean canContinueToUse() { return fleeTicks > 0 && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.15, 1.4, 0.55F) {
            @Override public boolean canUse() { return fleeTicks <= 0 && super.canUse(); }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, CrystalGnawerEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int packId() { return packId; }

    @Override
    public void setPackId(int id) { this.packId = id; }

    /** A packmate died nearby: two of those and the swarm loses its nerve. */
    public void onPackmateDied() {
        fallenMates++;
        if (fallenMates >= BeastRules.GNAWER_FLEE_AFTER_DEATHS && fleeTicks <= 0) {
            fleeTicks = BeastRules.GNAWER_FLEE_TICKS;
            attackController.cancelCurrentAttack();
            this.setTarget(null);
            this.playSound(SoundEvents.RABBIT_HURT, 0.8F, 1.6F);
        }
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return fleeTicks <= 0;
    }

    @Override
    protected void beastServerTick() {
        if (fleeTicks > 0) {
            fleeTicks--;
            if (fleeTicks == 0) fallenMates = 0;    // the swarm regroups and can be rallied again
            setBeastState(STATE_FLEEING);
            return;
        }
        if (this.getTarget() != null) {
            chewTicks = 0;
            chewPos = null;
            setBeastState(STATE_NONE);
            return;
        }
        if (chewTicks > 0) {
            tickChewing();
            return;
        }
        setBeastState(STATE_NONE);
        if (--chewCooldown <= 0) {
            chewCooldown = 60 + this.random.nextInt(80);
            chewPos = findCrystal();
            if (chewPos != null) {
                this.getNavigation().moveTo(chewPos.getX() + 0.5, chewPos.getY(), chewPos.getZ() + 0.5, 0.9);
                chewTicks = BeastRules.GNAWER_CHEW_TICKS + 60;
            }
        }
    }

    private void tickChewing() {
        chewTicks--;
        if (chewPos == null || !isCrystal(this.level().getBlockState(chewPos))) {
            chewTicks = 0;
            return;
        }
        if (this.distanceToSqr(chewPos.getX() + 0.5, chewPos.getY() + 0.5, chewPos.getZ() + 0.5) > 2.6) {
            setBeastState(STATE_NONE);
            return;
        }
        this.getNavigation().stop();
        this.getLookControl().setLookAt(chewPos.getX() + 0.5, chewPos.getY() + 0.5, chewPos.getZ() + 0.5);
        setBeastState(STATE_CHEWING);
        if (this.tickCount % 8 == 0 && this.level() instanceof ServerLevel sLevel) {
            BlockState st = this.level().getBlockState(chewPos);
            sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st),
                    chewPos.getX() + 0.5, chewPos.getY() + 0.4, chewPos.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0.05);
            sLevel.playSound(null, chewPos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 0.5F,
                    1.4F + this.random.nextFloat() * 0.3F);
            // Chewing crystal is how the gnawer's teeth regrow.
            if (this.getHealth() < this.getMaxHealth()) this.heal(0.5F);
        }
    }

    private @Nullable BlockPos findCrystal() {
        BlockPos here = this.blockPosition();
        int r = BeastRules.GNAWER_CHEW_SEARCH;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(here.offset(-r, -2, -r), here.offset(r, 2, r))) {
            if (!isCrystal(this.level().getBlockState(p))) continue;
            double d = p.distSqr(here);
            if (d < bestD) {
                bestD = d;
                best = p.immutable();
            }
        }
        return best;
    }

    private static boolean isCrystal(BlockState st) {
        return st.is(Blocks.AMETHYST_CLUSTER) || st.is(Blocks.LARGE_AMETHYST_BUD) || st.is(Blocks.MEDIUM_AMETHYST_BUD)
                || st.is(Blocks.SMALL_AMETHYST_BUD) || st.is(Blocks.BUDDING_AMETHYST)
                || st.is(ModBlocks.MANA_CRYSTAL.get());
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel sLevel) {
            BeastPacks.onGnawerDied(sLevel, this);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PackId", packId);
        tag.putInt("FallenMates", fallenMates);
        tag.putInt("FleeTicks", fleeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        packId = tag.getInt("PackId");
        fallenMates = tag.getInt("FallenMates");
        fleeTicks = tag.getInt("FleeTicks");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RABBIT_HURT; }
    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.RABBIT_DEATH; }
    @Override
    public float getVoicePitch() { return 0.75F + this.random.nextFloat() * 0.1F; }

    @Override
    public String debugLabel() { return "Gnawer"; }
}
