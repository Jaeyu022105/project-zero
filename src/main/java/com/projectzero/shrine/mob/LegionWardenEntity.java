package com.projectzero.shrine.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.fx.GroundRipple;
import com.projectzero.shrine.ShrineRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A stone soldier of the Sovereigns' Warden Legions (DESIGN-DOCUMENT §32f). It stands in rank as a statue until someone
 * walks up to it or strikes one of its row; then the gold in its seams lights and the row steps down from its plinths.
 * The captain carries a tower shield: blows from the front lose half their force.
 */
public class LegionWardenEntity extends WaveHostile {
    private static final EntityDataAccessor<Boolean> STANDING = SynchedEntityData.defineId(LegionWardenEntity.class, EntityDataSerializers.BOOLEAN);
    private final boolean captain;
    private int waking;
    private boolean faced;

    public LegionWardenEntity(EntityType<? extends Monster> type, Level level, boolean captain) {
        super(type, level, captain ? "legion_captain" : "legion_warden", captain ? 42 : 20);
        this.captain = captain;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes(boolean captain) {
        return (captain ? hostileAttributes(ShrineRules.CAPTAIN_HEALTH, ShrineRules.CAPTAIN_ATTACK, ShrineRules.CAPTAIN_SPEED, 30).add(Attributes.ARMOR, ShrineRules.CAPTAIN_ARMOR)
                : hostileAttributes(ShrineRules.WARDEN_HEALTH, ShrineRules.WARDEN_ATTACK, ShrineRules.WARDEN_SPEED, 26).add(Attributes.ARMOR, ShrineRules.WARDEN_ARMOR))
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STANDING, true);
    }

    public boolean standing() { return entityData.get(STANDING); }

    @Override protected void registerGoals() { standardGoals(1.05, captain ? 3.4 : 2.9, true); }
    @Override protected boolean canFightNow() { return !standing() && waking <= 0; }
    @Override protected boolean canWanderNow() { return false; }
    @Override public boolean waveStone() { return standing(); }
    @Override protected boolean isImmobile() { return super.isImmobile() || standing() || waking > 0; }
    @Override public boolean isPushable() { return !standing() && super.isPushable(); }
    @Override public boolean canBeCollidedWith() { return standing() && isAlive(); }
    @Override public boolean canBeSeenAsEnemy() { return !standing() && super.canBeSeenAsEnemy(); }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "halberd_thrust", "rank_thrust" -> "thrust";
            case "halberd_sweep" -> "sweep";
            case "shield_ram" -> "shove";
            case "ground_order" -> "quake";
            default -> "slam";
        };
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (standing()) {
            if (!faced) {                                                    // statues of one row look the same way
                faced = true;
                float yaw = Math.round(getYRot() / 90F) * 90F;
                setYRot(yaw);
                yBodyRot = yHeadRot = yaw;
            }
            yBodyRot = yHeadRot = getYRot();
            if (tickCount % 8 != 0) return;
            double r = captain ? ShrineRules.CAPTAIN_WAKE_RANGE : ShrineRules.WARDEN_WAKE_RANGE;
            Player near = sl.getNearestPlayer(getX(), getY(), getZ(), r, e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && p.isAlive() && !(p.isCrouching() && p.distanceToSqr(this) > 9));
            if (near != null && Math.abs(near.getY() - getY()) < 5 && hasLineOfSight(near)) wake(sl, near, true);
            return;
        }
        if (waking > 0 && --waking == 0 && getTarget() == null) setTarget(sl.getNearestPlayer(this, 20));
    }

    /** Steps out of the stone; with {@code row} the ones beside it follow, one after another. */
    public void wake(ServerLevel level, LivingEntity foe, boolean row) {
        if (!standing()) return;
        entityData.set(STANDING, false);
        waking = ShrineRules.WARDEN_WAKE_TICKS;
        playAction(ACT_ALERT, waking);
        if (!(foe instanceof Player p && p.isCreative())) setTarget(foe);
        level.playSound(null, blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.8F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_SANDSTONE.defaultBlockState()), getX(), getY() + 1.4, getZ(), 50, 0.6, 1, 0.6, 0.1);
        if (!row) return;
        int k = 0;
        for (LegionWardenEntity w : level.getEntitiesOfClass(LegionWardenEntity.class, getBoundingBox().inflate(captain ? 11 : 6.5, 3, captain ? 11 : 6.5), w -> w != this && w.standing())) {
            com.projectzero.skills.SkillFx.later(8 + 9 * k++, () -> { if (w.isAlive() && foe.isAlive()) w.wake(level, foe, false); });
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (standing() && level() instanceof ServerLevel sl && source.getEntity() instanceof LivingEntity foe && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            wake(sl, foe, true);
            amount *= 0.5F;
        } else if (captain && source.getSourcePosition() != null && !source.is(DamageTypeTags.BYPASSES_ARMOR) && !com.projectzero.combat.PoiseService.isStaggered(this)) {
            Vec3 d = source.getSourcePosition().subtract(position()).multiply(1, 0, 1).normalize();
            if (d.dot(Vec3.directionFromRotation(0, yBodyRot)) > 0.35) {
                amount *= ShrineRules.SHIELD_MULT;
                if (!level().isClientSide) level().playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1F, 0.6F);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.STRIKE && id.equals("ground_order") && level() instanceof ServerLevel sl) GroundRipple.send(sl, position(), 6);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Standing", standing());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(STANDING, !tag.contains("Standing") || tag.getBoolean("Standing"));
        if (tag.contains("Standing")) faced = true;
    }

    @Override protected SoundEvent getAmbientSound() { return standing() ? null : SoundEvents.STONE_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DEEPSLATE_BRICKS_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    @Override public float getVoicePitch() { return captain ? 0.55F : 0.7F; }
}
