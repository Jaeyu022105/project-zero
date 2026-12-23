package com.projectzero.mobs.ruinhorn;

import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.den.shade.Shades;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.MobScaling;
import com.projectzero.mobs.boss.BossHitPart;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ruinhorn, the Gatebreaker: the A/S gate boss (DESIGN-DOCUMENT.md §10, §22a). A four-legged rift beast that
 * shoulders gates open from the inside, plated in broken gate stone. Five-phase attacks from
 * {@code enemy_attacks/ruinhorn/}: phase 1 learns the player its gore, stomp, tail sweep and charge;
 * phase 2 (at 50%, after a rear-up roar) remixes them faster and adds the rear-up quake, a three-hit gore
 * chain and rift breath. Its head and tail club are separate hitboxes; the head is the weak point and lies
 * on the ground while it is staggered. Locks and resets its boss cavern like the Riftbound Sentinel.
 */
public class RuinhornEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner {
    public static final String MOB_KEY = "ruinhorn";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(RuinhornEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(RuinhornEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(RuinhornEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(RuinhornEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent;
    private final BossHitPart<RuinhornEntity> head;
    private final BossHitPart<RuinhornEntity> tailClub;
    private final BossHitPart<?>[] parts;

    private boolean pendingPhaseTwo = false;
    private @Nullable Vec3 homePos;
    private int barSyncTicks = 0;

    public RuinhornEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 160;
        this.bossEvent = new ServerBossEvent(this.getDisplayName(),
                BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setPlayBossMusic(false);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.ABYSSAL.name());
        this.head = new BossHitPart<>(this, "head", RuinhornRules.HEAD_SIZE, RuinhornRules.HEAD_SIZE, RuinhornRules.HEAD_MULT);
        this.tailClub = new BossHitPart<>(this, "tail_club", RuinhornRules.TAIL_SIZE, RuinhornRules.TAIL_SIZE, RuinhornRules.TAIL_MULT);
        this.parts = new BossHitPart<?>[]{head, tailClub};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, RuinhornRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, RuinhornRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, RuinhornRules.MOVEMENT_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, RuinhornRules.KNOCKBACK_RESISTANCE)
                .add(Attributes.ARMOR, RuinhornRules.ARMOR)
                .add(Attributes.STEP_HEIGHT, RuinhornRules.STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, RuinhornRules.FOLLOW_RANGE);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;   // called from the Entity constructor before the parts exist
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public @Nullable PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BOSS_PHASE, 1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, RuinhornRules.PREFERRED_RANGE, 0.2F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 20.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return RuinhornRules.TURN_SPEED;
    }

    @Override
    public int getMaxHeadYRot() {
        return 40;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(6.0, 2.0, 6.0);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.ABYSSAL.name());
        this.homePos = this.position();
        return res;
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null && bossEvent != null) bossEvent.setName(name);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    // ---------------------------------------------------------------- parts

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        if (amount <= 0.0F) return false;
        float mult = part.damageMult;
        if (part == head && PoiseService.isStaggered(this)) mult = RuinhornRules.STAGGER_HEAD_MULT;
        if (mult > 1.05F && this.level() instanceof ServerLevel sl) {
            sl.playSound(null, part.getX(), part.getY() + 1.0, part.getZ(),
                    SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.2F, 0.8F);
            sl.sendParticles(ParticleTypes.WITCH, part.getX(), part.getY() + 1.4, part.getZ(), 10, 0.6, 0.5, 0.6, 0.05);
        }
        return this.hurt(source, amount * mult);
    }

    private void placeParts() {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        boolean down = syncedAttackPhase() == EnemyAttackPhase.STAGGER;
        double hf = down ? RuinhornRules.STAGGER_HEAD_FORWARD : RuinhornRules.HEAD_FORWARD;
        double hy = down ? RuinhornRules.STAGGER_HEAD_Y : RuinhornRules.HEAD_Y;
        head.place(this.getX() + fx * hf, this.getY() + hy, this.getZ() + fz * hf);
        tailClub.place(this.getX() - fx * RuinhornRules.TAIL_BACK, this.getY() + RuinhornRules.TAIL_Y,
                this.getZ() - fz * RuinhornRules.TAIL_BACK);
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        placeParts();
        if (this.level().isClientSide()) return;
        ServerLevel sLevel = (ServerLevel) this.level();
        if (homePos == null) homePos = this.position();

        if (bossPhase() == 1 && !Shades.is(this) && !pendingPhaseTwo && this.isAlive()
                && this.getHealth() <= this.getMaxHealth() * RuinhornRules.PHASE_TWO_HEALTH_RATIO) {
            pendingPhaseTwo = true;
        }
        if (pendingPhaseTwo && attackController.isIdle() && this.isAlive()) {
            pendingPhaseTwo = false;
            beginPhaseTwo(sLevel);
        }

        attackController.tick();
        tickAttackEffects(sLevel);

        if (bossPhase() >= 2 && this.tickCount % 4 == 0) {
            // the rift seams blaze: motes leak from the cracks along its back
            sLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + this.getBbHeight() * 0.9,
                    this.getZ(), 2, 1.4, 0.4, 1.4, 0.01);
        }

        if (++barSyncTicks >= 5) {
            barSyncTicks = 0;
            if (!Shades.is(this)) updateBossBar(sLevel);
            tickDungeonArenaLock(sLevel);
        }
    }

    /** Breath stream and transition roar effects that run every tick of their phase. */
    private void tickAttackEffects(ServerLevel level) {
        EnemyAttackPhase phase = attackController.phase();
        EnemyAttack atk = attackController.currentAttack();
        if (phase == EnemyAttackPhase.TRANSITION && attackController.phaseTick() % 3 == 0) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 3.0, this.getZ(),
                    12, 2.0, 1.5, 2.0, 0.08);
        }
        if (atk == null) return;
        if ("rift_breath".equals(atk.id())) {
            Vec3 mouth = mouthPos();
            if (phase == EnemyAttackPhase.SIGNAL) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, mouth.x, mouth.y, mouth.z, 4, 0.3, 0.3, 0.3, 0.02);
            } else if (phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE) {
                float rad = this.getYRot() * Mth.DEG_TO_RAD;
                double fx = -Mth.sin(rad), fz = Mth.cos(rad);
                for (int i = 0; i < 10; i++) {
                    double d = 1.0 + this.random.nextDouble() * 10.0;
                    double spread = d * 0.32;
                    double px = mouth.x + fx * d + (this.random.nextDouble() - 0.5) * spread;
                    double pz = mouth.z + fz * d + (this.random.nextDouble() - 0.5) * spread;
                    double py = mouth.y - d * 0.18 + (this.random.nextDouble() - 0.5) * spread * 0.5;
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, px, py, pz, 1, 0.1, 0.1, 0.1, 0.0);
                    if (i % 3 == 0) level.sendParticles(ParticleTypes.WITCH, px, py, pz, 1, 0.1, 0.1, 0.1, 0.0);
                }
            }
        }
    }

    private Vec3 mouthPos() {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(this.getX() - Mth.sin(rad) * 5.6, this.getY() + 3.0, this.getZ() + Mth.cos(rad) * 5.6);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        if (phase != EnemyAttackPhase.STRIKE) return;
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        switch (attack.id()) {
            case "forefoot_stomp" -> {
                Vec3 foot = new Vec3(this.getX() + fx * 3.0, this.getY(), this.getZ() + fz * 3.0);
                ring(sl, foot, 3.5);
                ring(sl, foot, 6.0);
                sl.playSound(null, foot.x, foot.y, foot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
            }
            case "rear_quake" -> {
                ring(sl, this.position(), 4.0);
                ring(sl, this.position(), 7.0);
                ring(sl, this.position(), 10.0);
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.8F, 0.45F);
            }
            case "gore_c" -> {
                Vec3 hit = new Vec3(this.getX() + fx * 6.0, this.getY(), this.getZ() + fz * 6.0);
                ring(sl, hit, 2.5);
                sl.playSound(null, hit.x, hit.y, hit.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
            }
            case "ram_charge" -> sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()),
                    this.getX(), this.getY() + 0.2, this.getZ(), 30, 2.0, 0.2, 2.0, 0.2);
            default -> {}
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("rift_breath".equals(attack.id())) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, RuinhornRules.BREATH_WEAKNESS_TICKS, 0), this);
        }
    }

    private static void ring(ServerLevel level, Vec3 c, double r) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState());
        int pts = Math.max(12, (int) (r * 4));
        for (int i = 0; i < pts; i++) {
            double a = i * Math.PI * 2.0 / pts;
            double px = c.x + Math.cos(a) * r, pz = c.z + Math.sin(a) * r;
            level.sendParticles(dust, px, c.y + 0.2, pz, 3, 0.25, 0.15, 0.25, 0.12);
            if (i % 2 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, c.y + 0.2, pz, 1, 0.1, 0.05, 0.1, 0.02);
        }
    }

    private void beginPhaseTwo(ServerLevel level) {
        this.entityData.set(DATA_BOSS_PHASE, 2);
        attackController.startTransition(RuinhornRules.TRANSITION_TICKS);
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
        level.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(),
                SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.HOSTILE, 1.5F, 0.6F);
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable("message.projectzero.ruinhorn.phase_two").withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : playersForBossBar(level)) p.sendSystemMessage(line);
    }

    // ---------------------------------------------------------------- attack picking

    private double angleTo(LivingEntity target) {
        double dx = target.getX() - this.getX(), dz = target.getZ() - this.getZ();
        float toTarget = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        return Math.abs(Mth.wrapDegrees(toTarget - this.getYRot()));
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        double angle = angleTo(target);
        if ("tail_sweep".equals(attack.id())) return angle >= RuinhornRules.BEHIND_MIN_ANGLE;
        if ("rear_quake".equals(attack.id())) return true;
        return angle <= RuinhornRules.FRONT_HALF_ANGLE;
    }

    @Override
    public boolean invertAttackFacing(EnemyAttack attack) {
        return "tail_sweep".equals(attack.id());
    }

    @Override
    public int attackTokenCost(EnemyAttack attack) {
        return 2;
    }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        int d = 0;
        if (bossPhase() >= 2 && attack.minPhase() == 1) d -= RuinhornRules.PHASE_TWO_WINDUP_REDUCTION;
        if (MobScaling.getRank(this) == GateRank.S) d -= RuinhornRules.S_RANK_WINDUP_REDUCTION;
        return d;
    }

    // ---------------------------------------------------------------- boss bar & arena

    private void updateBossBar(ServerLevel level) {
        bossEvent.setName(this.getDisplayName());
        bossEvent.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
        List<ServerPlayer> desired = playersForBossBar(level);
        Set<ServerPlayer> desiredSet = new HashSet<>(desired);
        for (ServerPlayer current : List.copyOf(bossEvent.getPlayers())) {
            if (!desiredSet.contains(current)) bossEvent.removePlayer(current);
        }
        for (ServerPlayer p : desired) bossEvent.addPlayer(p);
    }

    private List<ServerPlayer> playersForBossBar(ServerLevel level) {
        AABB arena = arenaBounds(level);
        if (arena != null) {
            return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && arena.contains(p.position()));
        }
        double rSq = RuinhornRules.BOSS_BAR_RADIUS * RuinhornRules.BOSS_BAR_RADIUS;
        return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) <= rSq);
    }

    private @Nullable AABB arenaBounds(ServerLevel level) {
        if (!level.dimension().equals(GateService.DUNGEON)) return null;
        if (!this.getPersistentData().contains(GateDungeonArena.DUNGEON_SLOT_KEY)) return null;
        int slot = this.getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY);
        DungeonSavedData.DungeonRecord rec = DungeonSavedData.get(level).record(slot);
        if (rec == null || rec.sea) return null;
        return GateDungeonArena.bossArenaBounds(slot, rec.size, rec.sea);
    }

    private void tickDungeonArenaLock(ServerLevel level) {
        if (!level.dimension().equals(GateService.DUNGEON)) return;
        if (!this.getPersistentData().contains(GateDungeonArena.DUNGEON_SLOT_KEY)) return;
        int slot = this.getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY);
        DungeonSavedData.DungeonRecord rec = DungeonSavedData.get(level).record(slot);
        if (rec == null || rec.sea || rec.cleared) return;
        AABB arena = GateDungeonArena.bossArenaBounds(slot, rec.size, rec.sea);
        List<ServerPlayer> anyInside = level.getPlayers(p -> p.isAlive() && !p.isSpectator() && arena.contains(p.position()));
        if (!BossArenaLockService.isLocked(level, slot)) {
            if (this.getTarget() instanceof ServerPlayer sp && sp.isAlive() && arena.contains(sp.position())) {
                BossArenaLockService.lockArena(level, slot);
            }
        } else if (anyInside.isEmpty()) {
            BossArenaLockService.unlockArena(level, slot);
            resetFight();
        }
    }

    /** Souls reset: full health, phase 1, back to its spot. */
    public void resetFight() {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.pendingPhaseTwo = false;
        this.setTarget(null);
        this.attackController.reset();
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
        if (homePos != null) {
            this.teleportTo(homePos.x, homePos.y, homePos.z);
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel sl) {
            bossEvent.removeAllPlayers();
            if (sl.dimension().equals(GateService.DUNGEON)
                    && this.getPersistentData().contains(GateDungeonArena.DUNGEON_SLOT_KEY)) {
                BossArenaLockService.unlockArena(sl, this.getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY));
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide()) bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
        tag.putBoolean("PendingPhaseTwo", pendingPhaseTwo);
        if (homePos != null) {
            tag.putDouble("HomeX", homePos.x);
            tag.putDouble("HomeY", homePos.y);
            tag.putDouble("HomeZ", homePos.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BossPhase")) this.entityData.set(DATA_BOSS_PHASE, Math.max(1, tag.getInt("BossPhase")));
        this.pendingPhaseTwo = tag.getBoolean("PendingPhaseTwo");
        if (tag.contains("HomeX")) homePos = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.ABYSSAL.name());
        if (this.hasCustomName()) bossEvent.setName(this.getDisplayName());
    }

    // ---------------------------------------------------------------- EnemyAttackMob

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int t) { this.entityData.set(DATA_PHASE_TICK, t); }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    @Override public String debugLabel() { return "Ruinhorn"; }
}
