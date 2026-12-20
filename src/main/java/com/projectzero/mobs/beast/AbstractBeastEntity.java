package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Shared base for the round 1 gate beasts (Crystal Gnawer, Lantern Crawler, Silkfang Brood, Loom Matron,
 * Tusked Rampager, Gravemoth): the synced five-phase attack state every {@link EnemyAttackMob} needs, plus one
 * synced "state" number each beast uses for its own body language (chewing, hanging on a thread, dazed, fleeing).
 * Attacks are data in {@code data/projectzero/enemy_attacks/<mob key>/}.
 */
public abstract class AbstractBeastEntity extends Monster implements EnemyAttackMob {
    public static final int STATE_NONE = 0;

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(AbstractBeastEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(AbstractBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(AbstractBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(AbstractBeastEntity.class, EntityDataSerializers.INT);

    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final String mobKey;

    protected AbstractBeastEntity(EntityType<? extends Monster> type, Level level, String mobKey, int xp) {
        super(type, level);
        this.mobKey = mobKey;
        this.xpReward = xp;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_STATE, STATE_NONE);
    }

    /** The beast's own body-language state, synced to the client for its model. */
    public int beastState() {
        return this.entityData.get(DATA_STATE);
    }

    protected void setBeastState(int state) {
        if (beastState() != state) this.entityData.set(DATA_STATE, state);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            beastServerTick();
            attackController.tick();
        }
    }

    /** Per-tick server behaviour before the attack controller runs. */
    protected void beastServerTick() {}

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BeastState", beastState());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBeastState(tag.getInt("BeastState"));
    }

    /**
     * A mob that this one calls, lays or hatches inside a gate counts as a gate monster of the same rank and
     * level: copy the gate tags and apply the same {@link com.projectzero.gates.MobScaling}.
     */
    public static void inheritGate(net.minecraft.world.entity.LivingEntity parent, net.minecraft.world.entity.Mob child) {
        var src = parent.getPersistentData();
        var dst = child.getPersistentData();
        for (String key : java.util.List.of(com.projectzero.gates.MobScaling.GATE_MONSTER_KEY,
                com.projectzero.gates.GateDungeonArena.DUNGEON_SLOT_KEY)) {
            if (src.contains(key)) dst.put(key, src.get(key).copy());
        }
        var rank = com.projectzero.gates.MobScaling.getRank(parent);
        if (rank != null) {
            com.projectzero.gates.MobScaling.apply(child, rank, com.projectzero.gates.MobScaling.effectiveLevel(parent));
        }
    }

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return mobKey; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
}
