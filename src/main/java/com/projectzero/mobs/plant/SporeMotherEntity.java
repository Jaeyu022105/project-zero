package com.projectzero.mobs.plant;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.den.shade.Shades;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.lairs.LairLord;
import com.projectzero.leveling.Stat;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The Spore Mother: C-rank Capwood biome lord (Plant; DESIGN-DOCUMENT.md §22d & §22f).
 * Lives in her Capwood lair (lair framework) and is never spawned by gates or dungeon breaks.
 *
 * <p>Signature attacks:
 * <ul>
 *   <li><b>spore_cloud</b>: releases expanding Blight Poison spore clouds around her.</li>
 *   <li><b>tendril_grab</b>: latches a fungal tendril onto a player and pulls them in; hitting her
 *       snaps the tendril free immediately.</li>
 *   <li><b>hatch_bud</b>: bursts fungal buds into 1–2 {@link SnapjawEntity} (capped at 3 active).</li>
 * </ul>
 */
public class SporeMotherEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "spore_mother";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(SporeMotherEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(SporeMotherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(SporeMotherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_GRABBING =
            SynchedEntityData.defineId(SporeMotherEntity.class, EntityDataSerializers.BOOLEAN);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.spore_mother"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);

    private @Nullable UUID grabbedTargetId;
    private int grabTicksRemaining = 0;

    public SporeMotherEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 95;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, PlantRules.SPORE_MOTHER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, PlantRules.SPORE_MOTHER_ATTACK)
                .add(Attributes.ARMOR, PlantRules.SPORE_MOTHER_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, PlantRules.SPORE_MOTHER_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, PlantRules.SPORE_MOTHER_SPEED)
                .add(Attributes.STEP_HEIGHT, PlantRules.SPORE_MOTHER_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 44.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_GRABBING, false);
    }

    public boolean isGrabbing() {
        return this.entityData.get(DATA_GRABBING);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 0.95, PlantRules.SPORE_MOTHER_PREFERRED_RANGE, 25.0F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return PlantRules.SPORE_MOTHER_TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.5, 1.5, 2.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        bossBar.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        attackController.tick();
        tickTendrilGrab();
    }

    private void tickTendrilGrab() {
        if (grabTicksRemaining <= 0 || grabbedTargetId == null) {
            if (isGrabbing()) this.entityData.set(DATA_GRABBING, false);
            return;
        }
        if (!(this.level() instanceof ServerLevel sLevel)) return;

        Entity victim = sLevel.getEntity(grabbedTargetId);
        if (!(victim instanceof LivingEntity living) || !living.isAlive()
                || living.distanceToSqr(this) > 22.0 * 22.0) {
            releaseGrab(false);
            return;
        }

        grabTicksRemaining--;
        Vec3 toBoss = this.position().add(0.0, this.getBbHeight() * 0.4, 0.0).subtract(living.position().add(0.0, 0.5, 0.0));
        double dist = toBoss.length();
        if (dist > 3.2) {
            Vec3 pull = toBoss.normalize().scale(PlantRules.TENDRIL_PULL_STRENGTH);
            living.setDeltaMovement(pull.x, Math.max(0.04, pull.y * 0.5), pull.z);
            living.hurtMarked = true;
        }
        // Particle trail showing the tendril line between boss and grabbed target.
        for (int i = 1; i <= 7; i++) {
            double frac = i / 8.0;
            Vec3 p = living.position().add(0.0, 0.9, 0.0).lerp(this.position().add(0.0, this.getBbHeight() * 0.55, 0.0), frac);
            sLevel.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        if (grabTicksRemaining <= 0) {
            releaseGrab(false);
        }
    }

    private void releaseGrab(boolean snappedByHit) {
        grabbedTargetId = null;
        grabTicksRemaining = 0;
        this.entityData.set(DATA_GRABBING, false);
        if (snappedByHit && this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.blockPosition(), SoundEvents.VINE_BREAK,
                    SoundSource.HOSTILE, 1.2F, 0.8F);
            sLevel.sendParticles(ParticleTypes.CRIT,
                    this.getX(), this.getY() + 1.4, this.getZ(), 10, 0.5, 0.4, 0.5, 0.1);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && grabbedTargetId != null) {
            // Hitting the Spore Mother / tendril breaks the grab free immediately (§22f).
            releaseGrab(true);
        }
        return hurt;
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("hatch_bud".equals(attack.id()) && Shades.is(this)) return false;       // her buds would be wild
        if ("hatch_bud".equals(attack.id()) && this.level() instanceof ServerLevel sLevel) {
            int active = sLevel.getEntitiesOfClass(SnapjawEntity.class,
                    this.getBoundingBox().inflate(PlantRules.BUD_SCAN_RADIUS), Entity::isAlive).size();
            return active < PlantRules.MAX_HATCHED_SNAPJAWS;
        }
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(this.level() instanceof ServerLevel sLevel)) return;
        switch (attack.id()) {
            case "spore_cloud" -> emitSporeCloud(sLevel);
            case "hatch_bud" -> hatchSnapjawBuds(sLevel);
            default -> {}
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!(this.level() instanceof ServerLevel)) return;
        if ("tendril_grab".equals(attack.id())) {
            this.grabbedTargetId = target.getUUID();
            this.grabTicksRemaining = PlantRules.TENDRIL_GRAB_MAX_TICKS;
            this.entityData.set(DATA_GRABBING, true);
        } else if ("spore_cloud".equals(attack.id())) {
            AilmentService.applyElementalAilment(DamageTag.BLIGHT, target, this);
        }
    }

    private void emitSporeCloud(ServerLevel sLevel) {
        sLevel.sendParticles(ParticleTypes.SNEEZE,
                this.getX(), this.getY() + 1.4, this.getZ(), 42, 2.4, 0.9, 2.4, 0.04);
        sLevel.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                this.getX(), this.getY() + 1.8, this.getZ(), 30, 2.8, 1.0, 2.8, 0.02);
        AABB box = this.getBoundingBox().inflate(PlantRules.SPORE_CLOUD_RADIUS);
        for (LivingEntity e : sLevel.getEntitiesOfClass(LivingEntity.class, box,
                v -> Shades.is(this) ? !Shades.sameSide(this, v) : v instanceof Player p && !p.isCreative() && !p.isSpectator())) {
            AilmentService.applyElementalAilment(DamageTag.BLIGHT, e, this);
        }
    }

    private void hatchSnapjawBuds(ServerLevel sLevel) {
        int existing = sLevel.getEntitiesOfClass(SnapjawEntity.class,
                this.getBoundingBox().inflate(PlantRules.BUD_SCAN_RADIUS), Entity::isAlive).size();
        int toSpawn = Math.min(2, PlantRules.MAX_HATCHED_SNAPJAWS - existing);
        if (toSpawn <= 0) return;

        sLevel.playSound(null, this.blockPosition(), SoundEvents.FUNGUS_BREAK,
                SoundSource.HOSTILE, 1.2F, 0.75F);
        for (int i = 0; i < toSpawn; i++) {
            SnapjawEntity bud = ModEntities.SNAPJAW.get().create(sLevel);
            if (bud == null) continue;
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            double sx = this.getX() + Math.cos(angle) * 4.2;
            double sz = this.getZ() + Math.sin(angle) * 4.2;
            bud.moveTo(sx, this.getY() + 0.2, sz, this.getYRot(), 0.0F);
            bud.reveal(this.getTarget());
            sLevel.sendParticles(ParticleTypes.COMPOSTER, sx, this.getY() + 0.6, sz, 12, 0.3, 0.3, 0.3, 0.05);
            sLevel.addFreshEntity(bud);
        }
    }

    // ---- LairLord ----

    @Override
    public void resetLairFight(BlockPos homePos) {
        releaseGrab(false);
        this.setTarget(null);
        this.attackController.reset();
        // Clean up hatched Snapjaws around the arena.
        if (this.level() instanceof ServerLevel sLevel) {
            for (SnapjawEntity s : sLevel.getEntitiesOfClass(SnapjawEntity.class,
                    this.getBoundingBox().inflate(PlantRules.BUD_SCAN_RADIUS))) {
                s.discard();
            }
        }
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack crown = new ItemStack(ModItems.SPORE_CROWN.get());
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        stats.put(Stat.VITALITY, 4 + player.getRandom().nextInt(3));
        stats.put(Stat.INTELLIGENCE, 3 + player.getRandom().nextInt(3));
        crown.set(ModDataComponents.ACCESSORY_DATA.get(),
                new AccessoryData(JobRarity.RARE, GateRank.C, stats, Optional.empty()));
        if (!player.addItem(crown)) {
            player.drop(crown, false);
        }
        ItemStack shard = new ItemStack(ModItems.AWAKENING_SHARD.get());
        if (!player.addItem(shard)) {
            player.drop(shard, false);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!Shades.is(this) && !this.getPersistentData().getBoolean(com.projectzero.towers.TowerRules.TAG_TOWER_BOSS)) {
            bossBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    // ---- EnemyAttackMob ----

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
}
