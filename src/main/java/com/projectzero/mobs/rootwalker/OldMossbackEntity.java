package com.projectzero.mobs.rootwalker;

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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Old Mossback: C-rank Cloud Forest biome lord (Plant; DESIGN-DOCUMENT.md §22d & §22f).
 * Lives in a Cloud Forest lair (lair framework) and is never spawned by gates or dungeon breaks.
 *
 * <p>Signature attacks: {@code root_eruption} (line of erupting roots along the ground),
 * {@code boulder_throw} (heavy {@link RootBoulderEntity}), and {@code moss_shove} (heavy shove
 * that pushes players toward a wall with bonus wall-slam damage).
 */
public class OldMossbackEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "old_mossback";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(OldMossbackEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(OldMossbackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(OldMossbackEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.old_mossback"),
            BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.PROGRESS);

    public OldMossbackEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 110;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, RootwalkerRules.MOSSBACK_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, RootwalkerRules.MOSSBACK_ATTACK)
                .add(Attributes.ARMOR, RootwalkerRules.MOSSBACK_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, RootwalkerRules.MOSSBACK_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, RootwalkerRules.MOSSBACK_SPEED)
                .add(Attributes.STEP_HEIGHT, RootwalkerRules.MOSSBACK_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 44.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 0.95, RootwalkerRules.MOSSBACK_PREFERRED_RANGE, 22.0F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return RootwalkerRules.MOSSBACK_TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(3.0, 1.5, 3.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        bossBar.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        attackController.tick();
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !"root_eruption".equals(attack.id())) return;
        if (!(this.level() instanceof ServerLevel sLevel)) return;

        LivingEntity target = this.getTarget();
        Vec3 dir;
        if (target != null) {
            Vec3 d = target.position().subtract(this.position());
            Vec3 horiz = new Vec3(d.x, 0.0, d.z);
            dir = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : this.getLookAngle();
        } else {
            dir = this.getLookAngle();
        }
        Vec3 flat = new Vec3(dir.x, 0.0, dir.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(1.0, 0.0, 0.0);
        else flat = flat.normalize();

        sLevel.playSound(null, this.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK,
                SoundSource.HOSTILE, 1.4F, 0.65F);

        for (int i = 1; i <= RootwalkerRules.ROOT_LINE_STEPS; i++) {
            double dist = i * RootwalkerRules.ROOT_LINE_STEP_DIST;
            Vec3 pt = this.position().add(flat.scale(dist));
            sLevel.sendParticles(ParticleTypes.COMPOSTER, pt.x, pt.y + 0.4, pt.z, 12, 0.45, 0.45, 0.45, 0.06);
            sLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pt.x, pt.y + 0.2, pt.z, 3, 0.25, 0.2, 0.25, 0.02);
            AABB cell = new AABB(pt.x - 1.5, pt.y - 0.5, pt.z - 1.5, pt.x + 1.5, pt.y + 2.5, pt.z + 1.5);
            for (LivingEntity victim : sLevel.getEntitiesOfClass(LivingEntity.class, cell,
                    e -> e != this && e.isAlive() && !(Shades.is(this) && Shades.sameSide(this, e)))) {
                victim.hurt(this.damageSources().mobAttack(this), RootwalkerRules.ROOT_LINE_DAMAGE);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 16, 4));
            }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!"moss_shove".equals(attack.id()) || !(this.level() instanceof ServerLevel sLevel)) return;
        Vec3 away = target.position().subtract(this.position());
        Vec3 horiz = new Vec3(away.x, 0.0, away.z);
        if (horiz.lengthSqr() < 1.0E-4) return;
        Vec3 push = horiz.normalize().scale(RootwalkerRules.SHOVE_PUSH_STRENGTH);
        target.setDeltaMovement(push.x, 0.26, push.z);
        target.hurtMarked = true;

        // Check if a solid wall sits right behind the shoved target for bonus wall-slam impact.
        BlockPos behind = BlockPos.containing(target.position().add(horiz.normalize().scale(2.2)));
        if (sLevel.getBlockState(behind).isSolid() || sLevel.getBlockState(behind.above()).isSolid()) {
            target.hurt(this.damageSources().flyIntoWall(), RootwalkerRules.WALL_SLAM_BONUS_DAMAGE);
            sLevel.playSound(null, behind, SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.1F, 0.8F);
            sLevel.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(),
                    14, 0.4, 0.4, 0.4, 0.12);
        }
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setTarget(null);
        this.attackController.reset();
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack heartwood = new ItemStack(ModItems.MOSSBACK_HEARTWOOD.get());
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        stats.put(Stat.VITALITY, 5 + player.getRandom().nextInt(3));
        stats.put(Stat.SENSE, 3 + player.getRandom().nextInt(3));
        heartwood.set(ModDataComponents.ACCESSORY_DATA.get(),
                new AccessoryData(JobRarity.RARE, GateRank.C, stats, Optional.empty()));
        if (!player.addItem(heartwood)) {
            player.drop(heartwood, false);
        }
        ItemStack shard = new ItemStack(ModItems.AWAKENING_SHARD.get());
        if (!player.addItem(shard)) {
            player.drop(shard, false);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!Shades.is(this)) bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
}
