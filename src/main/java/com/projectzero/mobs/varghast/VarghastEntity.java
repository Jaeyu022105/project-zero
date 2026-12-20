package com.projectzero.mobs.varghast;

import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.lairs.ArenaRules;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.mobs.orc.WargEntity;
import com.projectzero.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Varghast, the Unchained Wolf: the Bloodmoon Steppe world boss in the Chainpit (DESIGN-DOCUMENT.md §22c).
 * A colossal wolf held by three chains to anchors on the crater floor.
 * <ul>
 *     <li><b>Phase 1:</b> all three chains hold, so it can only move {@link VarghastRules#TETHER_PHASE_ONE}
 *     from its spot: players learn its bites, swipes and kicks from beyond the chains, but the chain lash
 *     whips a long line out to punish anyone who waits at the edge.</li>
 *     <li><b>Phase 2 (66%):</b> it strains until the chain nearest the player snaps, then charges across
 *     the pit; the two left still hold it inside {@link VarghastRules#TETHER_PHASE_TWO}.</li>
 *     <li><b>Phase 3 (33%):</b> the last chains break, it howls the sky blood-red and Wargs join the fight;
 *     it adds the leap slam and the howl blast.</li>
 * </ul>
 * Open arena (§26e): boss bar to everyone inside the radius, leash, and a Souls reset after 10 s empty.
 */
public class VarghastEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner, LairLord {
    public static final String MOB_KEY = "varghast";
    public static final String PACK_TAG = "projectzero.varghast_pack";
    public static final int ALL_CHAINS = 0b111;

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(VarghastEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(VarghastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(VarghastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(VarghastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CHAINS =
            SynchedEntityData.defineId(VarghastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> DATA_HOME =
            SynchedEntityData.defineId(VarghastEntity.class, EntityDataSerializers.BLOCK_POS);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent;
    private final BossHitPart<VarghastEntity> head;
    private final BossHitPart<VarghastEntity> fore;
    private final BossHitPart<VarghastEntity> hind;
    private final BossHitPart<?>[] parts;

    private boolean homeSet = false;
    private int pendingPhase = 0;
    private int strainSoundTicks = 0;
    private int packRefillTicks = 0;
    private final List<UUID> pack = new ArrayList<>();

    public VarghastEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 600;
        this.bossEvent = new ServerBossEvent(this.getDisplayName(),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setPlayBossMusic(false);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.ABYSSAL.name());
        this.head = new BossHitPart<>(this, "head", VarghastRules.HEAD_SIZE, VarghastRules.HEAD_SIZE, VarghastRules.HEAD_MULT);
        this.fore = new BossHitPart<>(this, "forequarters", VarghastRules.LIMB_SIZE, VarghastRules.HITBOX_HEIGHT * 0.8F, VarghastRules.LIMB_MULT);
        this.hind = new BossHitPart<>(this, "haunches", VarghastRules.LIMB_SIZE, VarghastRules.HITBOX_HEIGHT * 0.75F, VarghastRules.LIMB_MULT);
        this.parts = new BossHitPart<?>[]{head, fore, hind};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, VarghastRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, VarghastRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, VarghastRules.MOVEMENT_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, VarghastRules.KNOCKBACK_RESISTANCE)
                .add(Attributes.ARMOR, VarghastRules.ARMOR)
                .add(Attributes.STEP_HEIGHT, VarghastRules.STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, VarghastRules.FOLLOW_RANGE);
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
        builder.define(DATA_CHAINS, ALL_CHAINS);
        builder.define(DATA_HOME, BlockPos.ZERO);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, VarghastRules.PREFERRED_RANGE, 0.2F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 40.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return VarghastRules.TURN_SPEED;
    }

    @Override
    public int getMaxHeadYRot() {
        return 35;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // the chains run out to the anchors, so it stays drawn while any of them is on screen
        double r = VarghastRules.ANCHOR_RADIUS + VarghastRules.TETHER_PHASE_TWO;
        return super.getBoundingBoxForCulling().inflate(r, 6.0, r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) {
        return distSq < 200.0 * 200.0;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.ABYSSAL.name());
        setHome(this.blockPosition());
        return res;
    }

    private void setHome(BlockPos pos) {
        this.entityData.set(DATA_HOME, pos.immutable());
        this.homeSet = true;
    }

    public BlockPos home() {
        return this.entityData.get(DATA_HOME);
    }

    public int chainMask() {
        return this.entityData.get(DATA_CHAINS);
    }

    /** Where chain {@code i} (0 collar, 1 left cuff, 2 right cuff) is staked into the crater floor. */
    public static Vec3 anchor(BlockPos home, int i) {
        double a = Math.toRadians(90.0 + i * 120.0);
        return new Vec3(home.getX() + 0.5 + Math.cos(a) * VarghastRules.ANCHOR_RADIUS,
                home.getY() + VarghastRules.ANCHOR_HEIGHT,
                home.getZ() + 0.5 + Math.sin(a) * VarghastRules.ANCHOR_RADIUS);
    }

    private double tether() {
        return switch (bossPhase()) {
            case 1 -> VarghastRules.TETHER_PHASE_ONE;
            case 2 -> VarghastRules.TETHER_PHASE_TWO;
            default -> -1.0;
        };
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

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other instanceof WargEntity w && w.getTags().contains(PACK_TAG)) return true;
        return super.isAlliedTo(other);
    }

    @Override
    public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        return defaultValid && !(candidate instanceof WargEntity);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- parts

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        if (amount <= 0.0F) return false;
        float mult = part.damageMult;
        if (part == head && PoiseService.isStaggered(this)) mult = VarghastRules.STAGGER_HEAD_MULT;
        if (part == head && this.level() instanceof ServerLevel sl) {
            sl.playSound(null, part.getX(), part.getY() + 1.0, part.getZ(),
                    SoundEvents.WOLF_HURT, SoundSource.HOSTILE, 1.6F, 0.45F);
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, part.getX(), part.getY() + 2.0, part.getZ(), 6, 0.8, 0.6, 0.8, 0.1);
        }
        return this.hurt(source, amount * mult);
    }

    /** True while the head is down at sword height: through a bite's strike and follow-through, or a stagger. */
    private boolean headLow() {
        EnemyAttackPhase p = syncedAttackPhase();
        if (p == EnemyAttackPhase.STAGGER) return true;
        if (p != EnemyAttackPhase.STRIKE && p != EnemyAttackPhase.END_POSE && p != EnemyAttackPhase.RECOVER) return false;
        String id = syncedAttackId();
        return id.startsWith("bite") || "lunge_bite".equals(id) || "claw_swipe".equals(id);
    }

    private void placeParts() {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        boolean low = headLow();
        double hf = low ? VarghastRules.HEAD_LOW_FORWARD : VarghastRules.HEAD_FORWARD;
        double hy = low ? VarghastRules.HEAD_LOW_Y : VarghastRules.HEAD_Y;
        head.place(this.getX() + fx * hf, this.getY() + hy, this.getZ() + fz * hf);
        fore.place(this.getX() + fx * VarghastRules.FORE_FORWARD, this.getY(), this.getZ() + fz * VarghastRules.FORE_FORWARD);
        hind.place(this.getX() - fx * VarghastRules.HIND_BACK, this.getY(), this.getZ() - fz * VarghastRules.HIND_BACK);
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        placeParts();
        if (this.level().isClientSide()) return;
        ServerLevel sLevel = (ServerLevel) this.level();
        if (!homeSet) setHome(this.blockPosition());
        Vec3 homeVec = Vec3.atBottomCenterOf(home());

        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, homeVec, VarghastRules.ARENA_RADIUS,
                    ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent);
        }
        BossArenaLockService.tickOpenArena(sLevel, this, () -> resetLairFight(home()));

        float hp = this.getHealth() / this.getMaxHealth();
        if (this.isAlive() && pendingPhase == 0) {
            if (bossPhase() == 1 && hp <= VarghastRules.PHASE_TWO_HEALTH_RATIO) pendingPhase = 2;
            else if (bossPhase() == 2 && hp <= VarghastRules.PHASE_THREE_HEALTH_RATIO) pendingPhase = 3;
        }
        if (pendingPhase != 0 && attackController.isIdle() && this.isAlive()) {
            int next = pendingPhase;
            pendingPhase = 0;
            if (next == 2) beginPhaseTwo(sLevel);
            else beginPhaseThree(sLevel);
        }

        attackController.tick();
        tickAttackMotion(sLevel);
        applyTether(sLevel, homeVec);

        if (bossPhase() >= 3) tickPack(sLevel);
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0.0F, 1.0F));
        }
        if (attackController.phase() == EnemyAttackPhase.TRANSITION && attackController.phaseTick() % 3 == 0) {
            sLevel.sendParticles(bossPhase() >= 3 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CRIT,
                    this.getX(), this.getY() + 6.0, this.getZ(), 10, 3.0, 2.0, 3.0, 0.05);
        }
        if (bossPhase() >= 3 && this.tickCount % 3 == 0) {
            sLevel.sendParticles(new DustParticleOptions(new Vector3f(0.75F, 0.08F, 0.08F), 2.0F),
                    this.getX(), this.getY() + 8.0, this.getZ(), 3, 3.0, 1.0, 3.0, 0.0);
        }
    }

    /** Chained: never past the tether from home. The chains go taut and groan when it pulls against them. */
    private void applyTether(ServerLevel level, Vec3 homeVec) {
        double limit = tether();
        if (limit <= 0.0) return;
        double dx = this.getX() - homeVec.x, dz = this.getZ() - homeVec.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d <= limit) return;
        double nx = dx / d, nz = dz / d;
        this.setPos(homeVec.x + nx * limit, this.getY(), homeVec.z + nz * limit);
        Vec3 v = this.getDeltaMovement();
        double out = v.x * nx + v.z * nz;
        if (out > 0) this.setDeltaMovement(v.x - nx * out, v.y, v.z - nz * out);
        if (--strainSoundTicks <= 0) {
            strainSoundTicks = 30;
            level.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 2.0F, 0.4F);
            level.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 2.0F, 0.45F);
        }
    }

    /** The charge and the leap hold their speed through the whole strike (the controller's lunge is one push). */
    private void tickAttackMotion(ServerLevel level) {
        EnemyAttack atk = attackController.currentAttack();
        if (atk == null || attackController.phase() != EnemyAttackPhase.STRIKE) return;
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        if ("chain_charge".equals(atk.id())) {
            this.setDeltaMovement(fx * VarghastRules.CHARGE_SPEED, this.getDeltaMovement().y, fz * VarghastRules.CHARGE_SPEED);
            this.hasImpulse = true;
            if (this.tickCount % 2 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()),
                        this.getX(), this.getY() + 0.3, this.getZ(), 14, 2.5, 0.2, 2.5, 0.15);
            }
        } else if ("leap_slam".equals(atk.id())) {
            this.setDeltaMovement(fx * VarghastRules.LEAP_SPEED, this.getDeltaMovement().y, fz * VarghastRules.LEAP_SPEED);
            this.hasImpulse = true;
        }
    }

    @Override
    public boolean applyLungeDuringAttack(EnemyAttack attack) {
        return !"chain_charge".equals(attack.id()) && !"leap_slam".equals(attack.id());
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        if (phase == EnemyAttackPhase.STRIKE) {
            switch (attack.id()) {
                case "leap_slam" -> {
                    Vec3 v = this.getDeltaMovement();
                    this.setDeltaMovement(v.x, VarghastRules.LEAP_LIFT, v.z);
                    this.hasImpulse = true;
                }
                case "chain_lash" -> {
                    // the collar chain whips out in a long line along the ground
                    for (int i = 2; i <= 24; i += 2) {
                        double px = this.getX() + fx * i, pz = this.getZ() + fz * i;
                        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()),
                                px, this.getY() + 0.4, pz, 4, 0.4, 0.2, 0.4, 0.1);
                        sl.sendParticles(ParticleTypes.CRIT, px, this.getY() + 0.6, pz, 2, 0.3, 0.2, 0.3, 0.1);
                    }
                    sl.playSound(null, this.getX() + fx * 12, this.getY(), this.getZ() + fz * 12,
                            SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
                }
                case "howl_blast" -> {
                    ring(sl, this.position(), 6.0);
                    ring(sl, this.position(), 11.0);
                    ring(sl, this.position(), 16.0);
                }
                default -> {}
            }
        } else if (phase == EnemyAttackPhase.END_POSE) {
            switch (attack.id()) {
                case "leap_slam" -> {
                    ring(sl, this.position(), 5.0);
                    ring(sl, this.position(), 9.0);
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.8F, 0.5F);
                }
                case "bite_c" -> ring(sl, new Vec3(this.getX() + fx * 10, this.getY(), this.getZ() + fz * 10), 3.0);
                default -> {}
            }
        }
    }

    private static void ring(ServerLevel level, Vec3 c, double r) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
        int pts = Math.max(12, (int) (r * 4));
        for (int i = 0; i < pts; i++) {
            double a = i * Math.PI * 2.0 / pts;
            double px = c.x + Math.cos(a) * r, pz = c.z + Math.sin(a) * r;
            level.sendParticles(dust, px, c.y + 0.2, pz, 3, 0.25, 0.15, 0.25, 0.12);
            if (i % 2 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, c.y + 0.2, pz, 1, 0.1, 0.05, 0.1, 0.02);
        }
    }

    // ---------------------------------------------------------------- phases

    private void systemLine(ServerLevel level, String key) {
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(key).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : arenaPlayers(level)) p.sendSystemMessage(line);
    }

    private List<ServerPlayer> arenaPlayers(ServerLevel level) {
        Vec3 c = Vec3.atBottomCenterOf(home());
        double r2 = VarghastRules.ARENA_RADIUS * VarghastRules.ARENA_RADIUS;
        return level.getPlayers(p -> p.isAlive() && !p.isSpectator()
                && (p.getX() - c.x) * (p.getX() - c.x) + (p.getZ() - c.z) * (p.getZ() - c.z) <= r2);
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    /** Strains against the chains; when the strain ends, the one nearest the player snaps. */
    private void beginPhaseTwo(ServerLevel level) {
        this.entityData.set(DATA_BOSS_PHASE, 2);
        attackController.startTransition(VarghastRules.STRAIN_TICKS);
        refillPoise();
        level.playSound(null, this.getX(), this.getY() + 4.0, this.getZ(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 3.0F, 0.35F);
        level.playSound(null, this.getX(), this.getY() + 4.0, this.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    /** The last chains break at once; it howls the sky red, and the pack answers when the howl ends. */
    private void beginPhaseThree(ServerLevel level) {
        this.entityData.set(DATA_BOSS_PHASE, 3);
        for (int i = 0; i < 3; i++) {
            if ((chainMask() & (1 << i)) != 0) snapChain(level, i);
        }
        attackController.startTransition(VarghastRules.HOWL_TICKS);
        refillPoise();
        level.playSound(null, this.getX(), this.getY() + 6.0, this.getZ(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 4.0F, 0.4F);
        level.playSound(null, this.getX(), this.getY() + 6.0, this.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2F, 0.6F);
        systemLine(level, "message.projectzero.varghast.phase_three");
    }

    @Override
    public void onTransitionComplete() {
        if (!(this.level() instanceof ServerLevel level)) return;
        if (bossPhase() == 2 && Integer.bitCount(chainMask()) == 3) {
            snapChain(level, nearestChainToTarget());
            systemLine(level, "message.projectzero.varghast.phase_two");
        } else if (bossPhase() >= 3) {
            packRefillTicks = 0;
            tickPack(level);
        }
    }

    private int nearestChainToTarget() {
        LivingEntity t = this.getTarget();
        Vec3 from = t != null ? t.position() : this.position();
        int best = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            if ((chainMask() & (1 << i)) == 0) continue;
            double d = anchor(home(), i).distanceToSqr(from);
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    private void snapChain(ServerLevel level, int i) {
        this.entityData.set(DATA_CHAINS, chainMask() & ~(1 << i));
        Vec3 a = anchor(home(), i);
        Vec3 mid = a.add(this.position().add(0, 3, 0)).scale(0.5);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()),
                mid.x, mid.y, mid.z, 60, 3.0, 1.5, 3.0, 0.4);
        level.sendParticles(ParticleTypes.EXPLOSION, mid.x, mid.y, mid.z, 2, 1.0, 0.5, 1.0, 0.0);
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 3.0F, 0.4F);
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    /** Phase 3: keeps up to {@link VarghastRules#PACK_SIZE} Wargs in the fight, topping up between howls. */
    private void tickPack(ServerLevel level) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION) return;
        if (--packRefillTicks > 0) return;
        packRefillTicks = VarghastRules.PACK_REFILL_TICKS;
        pack.removeIf(id -> !(level.getEntity(id) instanceof WargEntity w) || !w.isAlive());
        LivingEntity target = this.getTarget();
        int missing = VarghastRules.PACK_SIZE - pack.size();
        for (int n = 0; n < missing; n++) {
            WargEntity warg = ModEntities.WARG.get().create(level);
            if (warg == null) return;
            double a = this.random.nextDouble() * Math.PI * 2.0;
            double x = this.getX() + Math.cos(a) * VarghastRules.PACK_SPAWN_RADIUS;
            double z = this.getZ() + Math.sin(a) * VarghastRules.PACK_SPAWN_RADIUS;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            warg.moveTo(x, y, z, (float) Math.toDegrees(a) + 90.0F, 0.0F);
            warg.finalizeSpawn(level, level.getCurrentDifficultyAt(warg.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            MobScaling.apply(warg, GateRank.A, GateRank.A.maxLevel());
            warg.addTag(PACK_TAG);
            warg.setPersistenceRequired();
            if (target != null) warg.setTarget(target);
            level.addFreshEntity(warg);
            pack.add(warg.getUUID());
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 1.0, z, 12, 0.6, 0.6, 0.6, 0.02);
        }
        if (missing > 0) {
            level.playSound(null, this.getX(), this.getY() + 6.0, this.getZ(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 2.5F, 0.6F);
        }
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
        return switch (attack.id()) {
            case "hind_kick" -> angle >= VarghastRules.BEHIND_MIN_ANGLE;
            case "howl_blast" -> true;
            case "chain_lash" -> chainMask() != 0 && angle <= VarghastRules.FRONT_HALF_ANGLE;
            default -> angle <= VarghastRules.FRONT_HALF_ANGLE;
        };
    }

    @Override
    public boolean invertAttackFacing(EnemyAttack attack) {
        return "hind_kick".equals(attack.id());
    }

    @Override
    public int attackTokenCost(EnemyAttack attack) {
        return 2;
    }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        int phasesAbove = bossPhase() - attack.minPhase();
        return phasesAbove > 0 ? -VarghastRules.PHASE_WINDUP_REDUCTION * phasesAbove : 0;
    }

    // ---------------------------------------------------------------- reset & saving

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.entityData.set(DATA_CHAINS, ALL_CHAINS);
        this.pendingPhase = 0;
        this.setTarget(null);
        this.attackController.reset();
        refillPoise();
        if (this.level() instanceof ServerLevel level) {
            for (UUID id : pack) {
                Entity e = level.getEntity(id);
                if (e != null) e.discard();
            }
        }
        pack.clear();
        Vec3 h = Vec3.atBottomCenterOf(home());
        this.teleportTo(h.x, h.y, h.z);
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel sl) {
            bossEvent.removeAllPlayers();
            BossArenaLockService.unregisterOpenArena(sl, this.getUUID());
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel sl) {
            bossEvent.removeAllPlayers();
            BossArenaLockService.unregisterOpenArena(sl, this.getUUID());
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
        tag.putInt("Chains", chainMask());
        tag.putInt("PendingPhase", pendingPhase);
        tag.put("Home", NbtUtils.writeBlockPos(home()));
        ListTag packTag = new ListTag();
        for (UUID id : pack) packTag.add(NbtUtils.createUUID(id));
        tag.put("Pack", packTag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BossPhase")) this.entityData.set(DATA_BOSS_PHASE, Math.max(1, tag.getInt("BossPhase")));
        if (tag.contains("Chains")) this.entityData.set(DATA_CHAINS, tag.getInt("Chains") & ALL_CHAINS);
        this.pendingPhase = tag.getInt("PendingPhase");
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        pack.clear();
        for (Tag t : tag.getList("Pack", Tag.TAG_INT_ARRAY)) pack.add(NbtUtils.loadUUID(t));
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
    @Override public String debugLabel() { return "Varghast"; }
}
