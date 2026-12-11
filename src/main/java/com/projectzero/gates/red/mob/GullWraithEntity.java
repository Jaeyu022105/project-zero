package com.projectzero.gates.red.mob;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Gull-wraith ({@code projectzero:gull_wraith}) — fast spectral seabird sweeping over the lagoon
 * of The Drowned Colonnade (§9). Circles high, dives in fast slashes, and climbs back out.
 * TODO(claude-art): pale-feathered spectral gull-wraith 3D model and textures.
 */
public class GullWraithEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "gull_wraith";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(GullWraithEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(GullWraithEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(GullWraithEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private int retreatTicks = 0;

    public GullWraithEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 20;
        this.moveControl = new FlyingMoveControl(this, 24, true);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.FLYING_SPEED, 0.65)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 7.5)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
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
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 20.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // Aerial flyer: immune to fall damage.
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        attackController.tick();
        if (retreatTicks > 0) retreatTicks--;

        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            Vec3 desired;
            if (retreatTicks > 0) {
                // Climb high and circle after a swoop
                double angle = (tickCount * 0.12) + getId();
                desired = target.position().add(Math.cos(angle) * 9.0, 6.5, Math.sin(angle) * 9.0);
            } else {
                // Swoop cleanly into melee range
                desired = target.position().add(0.0, 1.1, 0.0);
            }
            Vec3 delta = desired.subtract(position());
            double len = delta.length();
            if (len > 0.25) {
                double speed = retreatTicks > 0 ? 0.34 : 0.42;
                setDeltaMovement(getDeltaMovement().scale(0.75).add(delta.scale(speed / len * 0.25)));
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
        } else if (getY() < 74.0) {
            setDeltaMovement(getDeltaMovement().x * 0.9, 0.08, getDeltaMovement().z * 0.9);
        }
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.RECOVER) {
            retreatTicks = 36;
            if (level() instanceof ServerLevel sLevel) {
                sLevel.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 6, 0.3, 0.2, 0.3, 0.04);
            }
        }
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
