package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.registry.ModEntities;
import com.projectzero.towers.boss.FloorBossBehavior;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * **The Last Magistrate** ({@code projectzero:last_magistrate}, A rank in C/B red gates, rank-scaled) —
 * towering marble judge in a cracked robe of verdigris bronze holding a broken stone scale on the
 * throne of The Drowned Colonnade's High Hall (§9, §22i).
 *
 * <p>Multi-bar health (3 bars) managed by {@link com.projectzero.towers.boss.FloorBossController}.
 * Moveset:
 * <ul>
 *   <li><b>weighing</b>: raises the broken stone scale; whichever side of the hall the player stands on is slammed.</li>
 *   <li><b>tide_verdict</b>: floods the High Hall knee-deep temporarily; Brine Lancers rise from the water.</li>
 *   <li><b>sentence</b>: long, unparryable overhead slam with the scale beam and a generous punish window.</li>
 *   <li><b>30% Waterfall Curtain</b>: on final bar at 30% HP, tears the waterfall behind its throne into a pushing water curtain.</li>
 * </ul>
 *
 * <p>TODO(claude-art): towering cracked-marble & verdigris-bronze judge model holding a broken stone scale.
 */
public class LastMagistrateEntity extends Monster implements EnemyAttackMob, FloorBossBehavior {
    public static final String MOB_KEY = "last_magistrate";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(LastMagistrateEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(LastMagistrateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(LastMagistrateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BAR =
            SynchedEntityData.defineId(LastMagistrateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_WATERFALL_TORN =
            SynchedEntityData.defineId(LastMagistrateEntity.class, EntityDataSerializers.BOOLEAN);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);

    private int redSlot = -1;
    private BlockPos hallCenter = BlockPos.ZERO;
    private GateRank gateRank = GateRank.C;
    private boolean managedByController = false;

    // Weighing side memory: -1 = west half of hall, +1 = east half of hall
    private int weighingSide = 1;
    // Tide Verdict temporary knee-deep water blocks
    private final List<BlockPos> floodedBlocks = new ArrayList<>();
    private int floodTicksRemaining = 0;
    // 30% Waterfall curtain push timer
    private int curtainCooldown = 0;

    public LastMagistrateEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 320;
        this.getPersistentData().putString("pz_boss_kind", "construct");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 240.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    public void configureForRedGate(int slot, BlockPos hallCenter, GateRank gateRank) {
        this.redSlot = slot;
        this.hallCenter = hallCenter.immutable();
        this.gateRank = gateRank;
        GateRank effRank = RedGateRules.bossRankFor(gateRank);
        int bossLv = effRank.minLevel() + 4;
        MobScaling.apply(this, effRank, bossLv);
        this.setCustomName(Component.translatable("entity.projectzero.last_magistrate"));
    }

    public int redSlot() { return redSlot; }
    public BlockPos hallCenter() { return hallCenter; }
    public GateRank gateRank() { return gateRank; }
    public int currentBar() { return entityData.get(DATA_BAR); }
    public boolean isWaterfallTorn() { return entityData.get(DATA_WATERFALL_TORN); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, 0);
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BAR, 1);
        builder.define(DATA_WATERFALL_TORN, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EnemyApproachGoal(this, attackController, 1.0, 3.8, 36.0F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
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
        if (level().isClientSide() || !(level() instanceof ServerLevel sLevel)) return;

        attackController.tick();

        // Drain temporary Tide Verdict water once timer expires
        if (floodTicksRemaining > 0) {
            floodTicksRemaining--;
            if (floodTicksRemaining == 0) {
                drainFlood(sLevel);
            }
        }

        // Check 30% HP waterfall tear on final bar (or standalone <= 30% HP)
        boolean finalBar = !managedByController || currentBar() >= RedGateRules.MAGISTRATE_BARS;
        if (!isWaterfallTorn() && finalBar && getHealth() / getMaxHealth() <= RedGateRules.MAGISTRATE_WATERFALL_HP_RATIO) {
            tearWaterfallCurtain(sLevel);
        }

        // Active waterfall curtain periodically pushes players southward across the High Hall!
        if (isWaterfallTorn() && getTarget() != null) {
            curtainCooldown--;
            if (curtainCooldown <= 0) {
                curtainCooldown = RedGateRules.WATERFALL_CURTAIN_INTERVAL;
                pushWaterfallCurtain(sLevel);
            }
        }

        // Telegraph particles during Weighing windup/signal on the targeted half of the hall
        if ("weighing".equals(syncedAttackId())
                && (syncedAttackPhase() == EnemyAttackPhase.WINDUP || syncedAttackPhase() == EnemyAttackPhase.SIGNAL)
                && tickCount % 3 == 0) {
            BlockPos c = effectiveHallCenter();
            int xStart = weighingSide < 0 ? c.getX() - 14 : c.getX() + 1;
            int xEnd = weighingSide < 0 ? c.getX() - 1 : c.getX() + 14;
            for (int i = 0; i < 16; i++) {
                double px = xStart + random.nextDouble() * (xEnd - xStart);
                double pz = c.getZ() - 12 + random.nextDouble() * 24;
                sLevel.sendParticles(ParticleTypes.END_ROD, px, c.getY() + 1.3, pz, 1, 0.1, 0.2, 0.1, 0.01);
            }
        }
    }

    private BlockPos effectiveHallCenter() {
        return hallCenter.equals(BlockPos.ZERO) ? blockPosition() : hallCenter;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(level() instanceof ServerLevel sLevel)) return;
        BlockPos c = effectiveHallCenter();

        switch (attack.id()) {
            case "weighing" -> {
                if (phase == EnemyAttackPhase.WINDUP) {
                    LivingEntity target = getTarget();
                    weighingSide = (target != null && target.getX() < c.getX() + 0.5) ? -1 : 1;
                    sLevel.playSound(null, blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.3F, 0.65F);
                } else if (phase == EnemyAttackPhase.STRIKE) {
                    // Slam the entire weighed half of the High Hall!
                    double minX = weighingSide < 0 ? c.getX() - 15.0 : c.getX() + 0.5;
                    double maxX = weighingSide < 0 ? c.getX() + 0.5 : c.getX() + 15.0;
                    AABB slamBox = new AABB(minX, c.getY(), c.getZ() - 14.0, maxX, c.getY() + 5.0, c.getZ() + 14.0);
                    float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.25F;
                    for (LivingEntity victim : sLevel.getEntitiesOfClass(LivingEntity.class, slamBox,
                            e -> e != this && e.isAlive() && !(e instanceof BrineLancerEntity))) {
                        if (victim.hurt(damageSources().mobAttack(this), dmg)) {
                            victim.setDeltaMovement(victim.getDeltaMovement().add(0.0, 0.45, 0.0));
                            victim.hurtMarked = true;
                        }
                    }
                    double cx = (minX + maxX) * 0.5;
                    sLevel.sendParticles(ParticleTypes.EXPLOSION, cx, c.getY() + 1.5, c.getZ(), 8, 5.0, 0.5, 8.0, 0.05);
                    sLevel.playSound(null, cx, c.getY() + 1.5, c.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4F, 0.55F);
                }
            }
            case "tide_verdict" -> {
                if (phase == EnemyAttackPhase.STRIKE) {
                    triggerTideVerdict(sLevel, c);
                }
            }
            case "sentence" -> {
                if (phase == EnemyAttackPhase.SIGNAL) {
                    sLevel.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.1F, 0.7F);
                } else if (phase == EnemyAttackPhase.STRIKE) {
                    Vec3 ahead = position().add(getLookAngle().scale(3.0));
                    sLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ahead.x, getY() + 0.5, ahead.z, 1, 0, 0, 0, 0);
                    sLevel.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 0.65F);
                }
            }
            default -> {}
        }
    }

    private void triggerTideVerdict(ServerLevel sLevel, BlockPos c) {
        drainFlood(sLevel);
        // Flood knee-deep across the High Hall floor (y = c.getY() + 1)
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                BlockPos p = c.offset(dx, 1, dz);
                if (sLevel.getBlockState(p).isAir()) {
                    sLevel.setBlock(p, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                    floodedBlocks.add(p.immutable());
                }
            }
        }
        floodTicksRemaining = RedGateRules.TIDE_VERDICT_FLOOD_TICKS;
        sLevel.playSound(null, c, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.HOSTILE, 1.4F, 0.7F);

        // Rise 2 Brine Lancers from the flood (capped so the hall doesn't overflow)
        AABB arenaBox = new AABB(c).inflate(20.0, 10.0, 20.0);
        int existing = sLevel.getEntitiesOfClass(BrineLancerEntity.class, arenaBox, BrineLancerEntity::isAlive).size();
        int toSpawn = Math.max(0, Math.min(2, 4 - existing));
        for (int i = 0; i < toSpawn; i++) {
            BrineLancerEntity lancer = ModEntities.BRINE_LANCER.get().create(sLevel);
            if (lancer != null) {
                int sx = i == 0 ? -7 : 7;
                BlockPos sp = c.offset(sx, 1, 4);
                lancer.moveTo(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, 0F, 0F);
                lancer.finalizeSpawn(sLevel, sLevel.getCurrentDifficultyAt(sp), MobSpawnType.EVENT, null);
                MobScaling.apply(lancer, gateRank, gateRank.minLevel() + 2);
                if (getTarget() != null) lancer.setTarget(getTarget());
                sLevel.addFreshEntity(lancer);
                sLevel.sendParticles(ParticleTypes.SPLASH, sp.getX() + 0.5, sp.getY() + 1.0, sp.getZ() + 0.5, 24, 0.8, 0.8, 0.8, 0.15);
            }
        }
    }

    private void drainFlood(ServerLevel sLevel) {
        for (BlockPos p : floodedBlocks) {
            if (sLevel.getBlockState(p).is(Blocks.WATER)) {
                sLevel.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        floodedBlocks.clear();
    }

    private void tearWaterfallCurtain(ServerLevel sLevel) {
        entityData.set(DATA_WATERFALL_TORN, true);
        curtainCooldown = 20;
        BlockPos c = effectiveHallCenter();
        sLevel.playSound(null, c, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.4F, 0.65F);
        sLevel.sendParticles(ParticleTypes.SPLASH, c.getX(), c.getY() + 5, c.getZ() - 12, 80, 6.0, 4.0, 2.0, 0.25);
        for (ServerPlayer sp : sLevel.getEntitiesOfClass(ServerPlayer.class, new AABB(c).inflate(26.0))) {
            sp.sendSystemMessage(Component.literal("[System] The waterfall breaks loose behind the throne!")
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    private void pushWaterfallCurtain(ServerLevel sLevel) {
        BlockPos c = effectiveHallCenter();
        AABB hallBox = new AABB(c.getX() - 14, c.getY(), c.getZ() - 13, c.getX() + 14, c.getY() + 7, c.getZ() + 13);
        // Sweeping spray particles moving southward (+Z) from the waterfall arch
        for (int dx = -10; dx <= 10; dx += 2) {
            sLevel.sendParticles(ParticleTypes.SPLASH, c.getX() + dx, c.getY() + 2.2, c.getZ() - 6, 6, 0.5, 1.2, 3.0, 0.2);
            sLevel.sendParticles(ParticleTypes.CLOUD, c.getX() + dx, c.getY() + 1.5, c.getZ(), 2, 0.4, 0.6, 2.0, 0.08);
        }
        sLevel.playSound(null, c, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1.1F, 0.75F);
        for (Player p : sLevel.getEntitiesOfClass(Player.class, hallBox, Player::isAlive)) {
            if (p.isSpectator() || p.getAbilities().instabuild) continue;
            p.setDeltaMovement(p.getDeltaMovement().add(0.0, 0.14, 0.78));
            p.hurtMarked = true;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide() && level() instanceof ServerLevel sLevel && !floodedBlocks.isEmpty()) {
            drainFlood(sLevel);
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RedSlot", redSlot);
        tag.putLong("HallCenter", hallCenter.asLong());
        tag.putString("GateRank", gateRank.name());
        tag.putBoolean("WaterfallTorn", isWaterfallTorn());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.redSlot = tag.contains("RedSlot") ? tag.getInt("RedSlot") : -1;
        if (tag.contains("HallCenter")) this.hallCenter = BlockPos.of(tag.getLong("HallCenter"));
        GateRank r = GateRank.byName(tag.getString("GateRank"));
        if (r != null) this.gateRank = r;
        entityData.set(DATA_WATERFALL_TORN, tag.getBoolean("WaterfallTorn"));
    }

    // ---- FloorBossBehavior ----

    @Override
    public void setManagedByTowerController(boolean managed) {
        this.managedByController = managed;
    }

    @Override
    public void onFloorBossBarBroken(int newBar, int totalBars) {
        entityData.set(DATA_BAR, newBar);
        if (newBar == 2) {
            attackController.forceNextAttack("tide_verdict");
        } else if (newBar >= 3) {
            attackController.forceNextAttack("sentence");
        }
    }

    @Override
    public void onFloorBossReset() {
        if (level() instanceof ServerLevel sLevel) {
            drainFlood(sLevel);
        }
    }

    // ---- EnemyAttackMob ----

    @Override public int bossPhase() { return currentBar(); }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { entityData.set(DATA_PHASE_TICK, tick); }
}
