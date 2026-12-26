package com.projectzero.wave.base;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import com.projectzero.wave.WaveActionState;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Base for the wave's hostiles (dungeon and overworld): the Souls attack framework from Phase 2
 * ({@link AbstractBeastEntity}: data-driven attacks with wind-up, signal, strike, end pose, recover, parry and
 * poise), with the wave's animation contract on top. During an attack the animator plays coil / strike /
 * recover in the attack's style; otherwise the mob's own action (hide, special) shows.
 */
public abstract class WaveHostile extends AbstractBeastEntity implements WaveAnimated {
    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(WaveHostile.class, EntityDataSerializers.INT);

    protected final WaveActionState actions = new WaveActionState(this, DATA_ACTION);

    protected WaveHostile(EntityType<? extends Monster> type, Level level, String mobKey, int xp) {
        super(type, level, mobKey, xp);
    }

    public static AttributeSupplier.Builder hostileAttributes(double health, double attack, double speed, double follow) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, attack)
                .add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, follow);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        WaveActionState.define(builder, DATA_ACTION);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (actions != null) actions.onSynced(key);
    }

    @Override
    protected void beastServerTick() {
        actions.serverTick();
        waveServerTick();
    }

    protected void waveServerTick() {}

    /** The usual hostile goals: approach and fight with the attack framework, wander, hunt players. */
    protected void standardGoals(double speed, double preferredDistance, boolean huntPlayers) {
        this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        this.goalSelector.addGoal(2, new com.projectzero.combat.enemy.EnemyApproachGoal(this, attackController, speed,
                preferredDistance, 0.5F) {
            @Override public boolean canUse() { return canFightNow() && super.canUse(); }
            @Override public boolean canContinueToUse() { return canFightNow() && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override public boolean canUse() { return canWanderNow() && super.canUse(); }
        });
        this.goalSelector.addGoal(6, new SniffGoal());
        this.goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this,
                net.minecraft.world.entity.player.Player.class, 8.0F));
        this.goalSelector.addGoal(8, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this).setAlertOthers());
        if (huntPlayers) {
            this.targetSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this,
                    net.minecraft.world.entity.player.Player.class, 10, true, false, this::wantsToHunt));
        }
    }

    /** With nobody to hunt it stops now and then and reads the ground. */
    private class SniffGoal extends net.minecraft.world.entity.ai.goal.Goal {
        SniffGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && canWanderNow() && onGround() && waveAction() == ACT_NONE && getRandom().nextInt(180) == 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
            actions.set(ACT_SNIFF, 40 + getRandom().nextInt(35));
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && waveAction() == ACT_SNIFF;
        }

        @Override
        public void stop() {
            if (waveAction() == ACT_SNIFF) actions.set(ACT_NONE, 0);
        }
    }

    /** Hidden or flipped mobs override these to sit still. */
    protected boolean canFightNow() {
        return true;
    }

    protected boolean canWanderNow() {
        return true;
    }

    protected boolean wantsToHunt(net.minecraft.world.entity.LivingEntity target) {
        return true;
    }

    public void playAction(int action, int ticks) {
        actions.set(action, ticks);
    }

    /** The style for each attack id (defaults to a bite). */
    protected String styleFor(String attackId) {
        return "bite";
    }

    @Override
    public int waveAction() {
        EnemyAttackPhase p = syncedAttackPhase();
        String id = syncedAttackId();
        if (id != null && !id.isEmpty()) {
            switch (p) {
                case WINDUP, SIGNAL -> { return ACT_COIL; }
                case STRIKE, END_POSE -> { return ACT_STRIKE; }
                case RECOVER -> { return ACT_RECOVER; }
                default -> { }
            }
        }
        return actions.action();
    }

    @Override
    public float waveActionTime(float partialTick) {
        String id = syncedAttackId();
        if (id != null && !id.isEmpty() && syncedAttackPhase() != EnemyAttackPhase.IDLE) {
            // Coil spans wind-up and signal, strike spans strike and end pose: the second phase of each pair
            // continues from a fully reached pose instead of starting the ease again.
            EnemyAttackPhase p = syncedAttackPhase();
            int carry = (p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.END_POSE) ? 100 : 0;
            return carry + syncedPhaseTick() + partialTick;
        }
        return actions.time(partialTick);
    }

    @Override
    public String waveAttackStyle() {
        String id = syncedAttackId();
        return id == null || id.isEmpty() ? "bite" : styleFor(id);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        onWavePhase(attack.id(), phase);
    }

    /** Server hook when an attack enters a phase (spit a projectile, spawn a cloud, leap...). */
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {}
}
