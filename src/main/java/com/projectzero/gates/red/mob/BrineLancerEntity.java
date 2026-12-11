package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/**
 * Brine Lancer ({@code projectzero:brine_lancer}) — coral-crusted spear warden fighting in the
 * shallows of The Drowned Colonnade, pulling players off sandbars into deep lagoon channels (§9).
 * TODO(claude-art): coral-encrusted Aurelline spear warden model and texture.
 */
public class BrineLancerEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "brine_lancer";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(BrineLancerEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(BrineLancerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(BrineLancerEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);

    public BrineLancerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 22;
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TRIDENT));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 44.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 5.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, 0);
        builder.define(DATA_PHASE_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new EnemyApproachGoal(this, attackController, 1.15, 2.8, 24.0F));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) {
            attackController.tick();
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!"lancer_undertow".equals(attack.id())) return;
        if (!(level() instanceof ServerLevel sLevel)) return;

        // Pull target toward the nearest deeper water tile (or toward the lancer if already wading in water).
        Vec3 pullGoal = findNearbyDeepWater(sLevel, target.blockPosition());
        if (pullGoal == null) pullGoal = this.position();
        Vec3 dir = pullGoal.subtract(target.position());
        double horiz = Math.hypot(dir.x, dir.z);
        if (horiz > 0.1) {
            Vec3 impulse = new Vec3(dir.x / horiz * 1.15, 0.22, dir.z / horiz * 1.15);
            target.setDeltaMovement(target.getDeltaMovement().add(impulse));
            target.hurtMarked = true;
        }
        sLevel.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 0.6, target.getZ(), 18, 0.5, 0.3, 0.5, 0.15);
        sLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED,
                SoundSource.HOSTILE, 0.9F, 0.9F);
    }

    private static Vec3 findNearbyDeepWater(ServerLevel level, BlockPos from) {
        BlockPos best = null;
        int bestDepth = 0;
        for (int dx = -8; dx <= 8; dx += 2) {
            for (int dz = -8; dz <= 8; dz += 2) {
                BlockPos p = from.offset(dx, 0, dz);
                if (!level.getFluidState(p).is(Fluids.WATER)) continue;
                int depth = 0;
                for (int d = 0; d < 4; d++) {
                    if (level.getFluidState(p.below(d)).is(Fluids.WATER)) depth++;
                }
                if (depth > bestDepth) {
                    bestDepth = depth;
                    best = p;
                }
            }
        }
        return best == null ? null : Vec3.atCenterOf(best);
    }

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { entityData.set(DATA_PHASE_TICK, tick); }
}
