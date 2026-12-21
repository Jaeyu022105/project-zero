package com.projectzero.sea.mobs;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Silt Snapper (Rank D, Shallows & Kelp floors): buried ambusher like {@code DelveEelEntity}.
 * Lunges when a swimmer passes within 4 blocks above; a miss leaves it stuck in the open for 30 ticks (1.5 s).
 *
 * <p>Parts for Claude's model: {@code body, jaw_upper, jaw_lower, eyes, tail_fin}.
 * Synced state: {@code buried} ({@link #isBuried()}), {@code stuck} ({@link #isStuck()}).
 */
public class SiltSnapperEntity extends WaveSwimmer {
    public static final String MOB_KEY = "silt_snapper";
    private static final EntityDataAccessor<Boolean> DATA_BURIED =
            SynchedEntityData.defineId(SiltSnapperEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STUCK =
            SynchedEntityData.defineId(SiltSnapperEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(SeaZone.SUNLIT_SHALLOWS, SeaZone.KELP_REACHES);

    private int stuckTicks = 0;
    private int surfacedTicks = 0;
    private boolean lungeHit = false;

    public SiltSnapperEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 14);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.SNAPPER_HP, SeaRules.SNAPPER_ATTACK, SeaRules.SNAPPER_SPEED, 16.0)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, SeaRules.SNAPPER_ARMOR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BURIED, false);
        builder.define(DATA_STUCK, false);
    }

    public boolean isBuried() { return this.entityData.get(DATA_BURIED); }
    public boolean isStuck() { return this.entityData.get(DATA_STUCK); }

    @Override
    protected void registerGoals() {
        standardGoals(1.0, 2.2, true);
    }

    @Override
    protected boolean canFightNow() {
        return !isStuck() && !isBuried();
    }

    @Override
    protected boolean canWanderNow() {
        return !isStuck() && !isBuried();
    }

    @Override
    protected String styleFor(String attackId) {
        return "sand_lunge".equals(attackId) ? "charge" : "bite";
    }

    @Override
    protected void waveServerTick() {
        super.waveServerTick();
        if (stuckTicks > 0) {
            stuckTicks--;
            this.setDeltaMovement(this.getDeltaMovement().scale(0.3));
            this.getNavigation().stop();
            if (stuckTicks == 0) this.entityData.set(DATA_STUCK, false);
            return;
        }

        LivingEntity t = this.getTarget();
        boolean nearAbove = t != null && t.isAlive() && t.distanceToSqr(this) <= SeaRules.SNAPPER_AMBUSH_HEIGHT * SeaRules.SNAPPER_AMBUSH_HEIGHT
                && t.getY() >= this.getY() - 1.0;

        if (isBuried()) {
            this.getNavigation().stop();
            this.setDeltaMovement(Vec3.ZERO);
            if (nearAbove) {
                this.entityData.set(DATA_BURIED, false);
                playAction(ACT_SPAWN, 10);
                surfacedTicks = 100;
                sandBurst(16);
                attackController.tryStartAttack("sand_lunge");
            }
            return;
        }

        if (t != null && t.isAlive()) {
            surfacedTicks = 80;
        } else if (surfacedTicks > 0) {
            surfacedTicks--;
        } else if (isOnSandyFloor()) {
            this.entityData.set(DATA_BURIED, true);
            playAction(ACT_HIDE, 0);
            sandBurst(12);
        }
    }

    private boolean isOnSandyFloor() {
        var below = this.level().getBlockState(this.blockPosition().below());
        return below.is(BlockTags.SAND) || below.is(Blocks.GRAVEL) || below.is(Blocks.MUD);
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if ("sand_lunge".equals(attackId)) {
            if (phase == EnemyAttackPhase.WINDUP) {
                lungeHit = false;
            } else if (phase == EnemyAttackPhase.STRIKE) {
                LivingEntity t = this.getTarget();
                if (t != null) {
                    Vec3 dir = t.position().subtract(this.position()).normalize();
                    this.setDeltaMovement(dir.scale(0.95));
                    this.hurtMarked = true;
                }
            } else if (phase == EnemyAttackPhase.RECOVER && !lungeHit) {
                // Miss punish: stuck in the open for 30 ticks (1.5 s).
                stuckTicks = SeaRules.SNAPPER_STUCK_TICKS;
                this.entityData.set(DATA_STUCK, true);
                this.level().playSound(null, this.blockPosition(), SoundEvents.SAND_FALL, SoundSource.HOSTILE, 0.9F, 0.65F);
            }
        }
    }

    @Override
    public void onAttackHit(com.projectzero.combat.enemy.EnemyAttack attack, LivingEntity target) {
        if ("sand_lunge".equals(attack.id())) lungeHit = true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, isBuried() ? amount * 0.4F : amount);
    }

    private void sandBurst(int n) {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()),
                    this.getX(), this.getY() + 0.15, this.getZ(), n, 0.4, 0.15, 0.4, 0.08);
        }
    }

    public static boolean canSpawnSnapper(EntityType<SiltSnapperEntity> type, ServerLevelAccessor level,
                                          MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 1, 24);
    }
}
