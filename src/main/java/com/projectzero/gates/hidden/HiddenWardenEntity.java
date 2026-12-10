package com.projectzero.gates.hidden;

import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.gates.GateRank;
import net.minecraft.ChatFormatting;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The Trial Warden (and "The Kneeling Warden" in Act II's Kneeling Court; DESIGN-DOCUMENT.md §9, §24b).
 *
 * <p>Carries three glowing {@link WardenSealPartEntity} seals on its body (left shoulder, right
 * shoulder, chest core). Breaking all three seals shatters the Warden and passes the Hidden Dungeon trial.
 */
public class HiddenWardenEntity extends Monster {
    private static final EntityDataAccessor<Integer> DATA_SEALS_MASK =
            SynchedEntityData.defineId(HiddenWardenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_KNEELING_COURT =
            SynchedEntityData.defineId(HiddenWardenEntity.class, EntityDataSerializers.BOOLEAN);

    private final WardenSealPartEntity[] seals;
    private final float[] sealHp = {
            HiddenDungeonRules.WARDEN_SEAL_HP,
            HiddenDungeonRules.WARDEN_SEAL_HP,
            HiddenDungeonRules.WARDEN_SEAL_HP
    };

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.hidden_warden").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_6);

    private int hiddenSlot = -1;
    private int slamCooldown = 70;
    private boolean defeatedNotified = false;

    public HiddenWardenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 180;
        this.setPersistenceRequired();
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
        this.seals = new WardenSealPartEntity[]{
                new WardenSealPartEntity(this, 0),
                new WardenSealPartEntity(this, 1),
                new WardenSealPartEntity(this, 2)
        };
        this.setId(ENTITY_COUNTER.getAndAdd(this.seals.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.seals != null) {
            for (int i = 0; i < this.seals.length; i++) {
                this.seals[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public @Nullable PartEntity<?>[] getParts() {
        return this.seals;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HiddenDungeonRules.WARDEN_BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, HiddenDungeonRules.WARDEN_BASE_ATTACK)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.92)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.5)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SEALS_MASK, 0b111);
        builder.define(DATA_KNEELING_COURT, false);
    }

    public void configure(int slot, GateRank rank, boolean kneelingCourt) {
        this.hiddenSlot = slot;
        this.entityData.set(DATA_KNEELING_COURT, kneelingCourt);
        if (kneelingCourt) {
            Component title = Component.translatable("entity.projectzero.kneeling_warden")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            this.setCustomName(title);
            this.bossBar.setName(title);
        }
        double mult = switch (rank) {
            case E -> 0.85;
            case D -> 1.0;
            case C -> 1.5;
            case B -> 2.2;
            case A -> 3.0;
            case S -> 4.0;
        };
        var hpAttr = this.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) {
            hpAttr.setBaseValue(HiddenDungeonRules.WARDEN_BASE_HEALTH * mult);
            this.setHealth(this.getMaxHealth());
        }
        var atkAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkAttr != null) {
            atkAttr.setBaseValue(HiddenDungeonRules.WARDEN_BASE_ATTACK * Math.sqrt(mult));
        }
        for (int i = 0; i < sealHp.length; i++) {
            sealHp[i] = (float) (HiddenDungeonRules.WARDEN_SEAL_HP * Math.sqrt(mult));
        }
    }

    public int hiddenSlot() {
        return hiddenSlot;
    }

    public int intactSealsMask() {
        return this.entityData.get(DATA_SEALS_MASK);
    }

    public int remainingSeals() {
        return Integer.bitCount(intactSealsMask() & 0b111);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.5, 2.0, 2.5);
    }

    private void syncSealParts() {
        int mask = intactSealsMask();
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double rightX = Math.cos(rad);
        double rightZ = Math.sin(rad);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);

        // Seal 0: left flank/shoulder, Seal 1: right flank/shoulder, Seal 2: front lower chest (melee-reachable!)
        Vec3[] positions = {
                this.position().add(-rightX * 1.45 + fwdX * 0.4, 2.0, -rightZ * 1.45 + fwdZ * 0.4),
                this.position().add( rightX * 1.45 + fwdX * 0.4, 2.0,  rightZ * 1.45 + fwdZ * 0.4),
                this.position().add(fwdX * 1.35, 1.3, fwdZ * 1.35)
        };
        for (int i = 0; i < seals.length; i++) {
            boolean intact = (mask & (1 << i)) != 0 && this.isAlive();
            seals[i].setIntact(intact);
            Vec3 p = positions[i];
            seals[i].setPos(p.x, p.y, p.z);
            seals[i].xo = p.x;
            seals[i].yo = p.y;
            seals[i].zo = p.z;
        }
    }

    @Override
    public void tick() {
        super.tick();
        syncSealParts();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sLevel)) return;

        // Boss bar tracks remaining seals & HP together.
        this.bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, this.getHealth() / Math.max(1.0F, this.getMaxHealth()))));
        for (ServerPlayer sp : sLevel.players()) {
            if (sp.distanceToSqr(this) <= 44.0 * 44.0) bossBar.addPlayer(sp);
            else bossBar.removePlayer(sp);
        }

        // Glowing beacon particles on each intact seal so players can clearly aim at them.
        if (this.tickCount % 4 == 0) {
            int mask = intactSealsMask();
            for (int i = 0; i < seals.length; i++) {
                if ((mask & (1 << i)) == 0) continue;
                Vec3 p = seals[i].position().add(0, 0.65, 0);
                sLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.18, 0.18, 0.18, 0.01);
                sLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.02);
            }
        }

        // Heavy shockwave ground slam every ~4 s when a player is close and Warden is not staggered.
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && !PoiseService.isStaggered(this)) {
            if (slamCooldown > 0) {
                slamCooldown--;
            } else if (this.distanceTo(target) <= 6.5) {
                slamCooldown = 85;
                sLevel.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                        SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 1.3F, 0.65F);
                sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.4, this.getZ(),
                        22, 2.2, 0.2, 2.2, 0.08);
                float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.25);
                for (Player p : sLevel.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(5.5, 2.0, 5.5),
                        pl -> pl.isAlive() && !pl.isCreative() && !pl.isSpectator())) {
                    if (p.onGround()) {
                        p.hurt(this.damageSources().mobAttack(this), dmg);
                        p.knockback(1.1, this.getX() - p.getX(), this.getZ() - p.getZ());
                    }
                }
            }
        }
    }

    /** Called when a player strikes one of the three glowing seals on the Warden's body. */
    public boolean hurtSeal(int idx, DamageSource source, float amount) {
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sLevel)) return false;
        int mask = intactSealsMask();
        if (idx < 0 || idx >= 3 || (mask & (1 << idx)) == 0) return false;

        sealHp[idx] -= Math.max(1.0F, amount);
        Vec3 pos = seals[idx].position().add(0, 0.65, 0);
        sLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.0F, 1.2F);
        sLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 10, 0.3, 0.3, 0.3, 0.12);

        if (sealHp[idx] <= 0.0F) {
            int nextMask = mask & ~(1 << idx);
            this.entityData.set(DATA_SEALS_MASK, nextMask);
            sLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4F, 0.85F);
            sLevel.sendParticles(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            sLevel.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 24, 0.5, 0.5, 0.5, 0.15);

            int broken = 3 - Integer.bitCount(nextMask & 0b111);
            ServerPlayer breaker = source.getEntity() instanceof ServerPlayer sp ? sp : null;
            for (ServerPlayer sp : sLevel.players()) {
                if (sp.distanceToSqr(this) <= 44.0 * 44.0) {
                    sp.displayClientMessage(Component.literal("[System] Seal shattered (" + broken + "/3).")
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }

            if (nextMask == 0) {
                // All 3 seals broken: shatter the Warden and pass the trial!
                super.hurt(source, this.getMaxHealth() * 2.0F);
                return true;
            } else {
                PoiseService.forceStagger(this, breaker, HiddenDungeonRules.WARDEN_SEAL_STAGGER_TICKS);
                return super.hurt(source, this.getMaxHealth() * 0.28F);
            }
        }
        return super.hurt(source, Math.max(0.5F, amount * 0.5F));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // While seals remain intact, body hits take reduced damage and slowly chip the closest intact seal.
        if (!this.level().isClientSide() && remainingSeals() > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int mask = intactSealsMask();
            int firstIntact = (mask & 4) != 0 ? 2 : ((mask & 1) != 0 ? 0 : 1);
            sealHp[firstIntact] -= amount * 0.35F;
            if (sealHp[firstIntact] <= 0.0F) {
                return hurtSeal(firstIntact, source, 1.0F);
            }
            return super.hurt(source, amount * 0.35F);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!defeatedNotified && this.level() instanceof ServerLevel sLevel && hiddenSlot >= 0) {
            defeatedNotified = true;
            HiddenDungeonService.onWardenDefeated(sLevel, hiddenSlot);
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        this.bossBar.removeAllPlayers();
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("HiddenSlot", hiddenSlot);
        tag.putInt("SealsMask", intactSealsMask());
        tag.putBoolean("KneelingCourt", this.entityData.get(DATA_KNEELING_COURT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.hiddenSlot = tag.contains("HiddenSlot") ? tag.getInt("HiddenSlot") : -1;
        if (tag.contains("SealsMask")) this.entityData.set(DATA_SEALS_MASK, tag.getInt("SealsMask"));
        if (tag.contains("KneelingCourt")) this.entityData.set(DATA_KNEELING_COURT, tag.getBoolean("KneelingCourt"));
    }
}
