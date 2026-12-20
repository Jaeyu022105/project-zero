package com.projectzero.mobs.vowless;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Shared rules of the Vowless Knights (Sworn, Lancer, Banneret):
 * <ul>
 *   <li><b>The flame.</b> A cold blue flame fills the helm. It is a pool on top of health
 *   ({@link VowlessRules#FLAME_SHARE} of max health). Sun and Blunt hits burn it fast; when it goes out the
 *   empty armor falls apart, whatever health is left.</li>
 *   <li><b>The salute.</b> When a knight first takes a hunter as its foe it stops and salutes
 *   ({@link #STATE_SALUTE}) before its first blow.</li>
 *   <li><b>The duel line.</b> Knights with the same foe fight one at a time: the champion (the closest knight
 *   that is not a Banneret) engages, the others hold a line facing the hunter. Strike a waiting knight and it
 *   takes the affront and joins in.</li>
 * </ul>
 */
public abstract class AbstractVowlessKnightEntity extends AbstractBeastEntity {
    public static final int STATE_SALUTE = 1;
    public static final int STATE_HOLDING = 2;
    public static final int STATE_CHARGING = 3;

    private static final EntityDataAccessor<Float> DATA_FLAME =
            SynchedEntityData.defineId(AbstractVowlessKnightEntity.class, EntityDataSerializers.FLOAT);

    private float flame = -1F;
    private int saluteTicks;
    private int affrontTicks;
    private boolean saluted;
    private @Nullable LivingEntity lastFoe;
    private boolean extinguishing;

    protected AbstractVowlessKnightEntity(EntityType<? extends Monster> type, Level level, String mobKey, int xp) {
        super(type, level, mobKey, xp);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLAME, 1F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HoldTheLineGoal());
        addCombatGoals();
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AbstractVowlessKnightEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Adds the knight's approach goal at priority 2. */
    protected abstract void addCombatGoals();

    /** Banneret: never steps out as champion, it leads the line. */
    protected boolean canBeChampion() {
        return true;
    }

    // ---------------------------------------------------------------- the flame

    public float maxFlame() {
        return this.getMaxHealth() * VowlessRules.FLAME_SHARE;
    }

    /** 0..1, synced: the model scales the helm flame with it. */
    public float flameFraction() {
        return this.entityData.get(DATA_FLAME);
    }

    private void syncFlame() {
        this.entityData.set(DATA_FLAME, Mth.clamp(flame / Math.max(1F, maxFlame()), 0F, 1F));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || extinguishing) return super.hurt(source, amount);
        if (flame < 0) flame = maxFlame();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity le ? le : null;
        if (attacker != null && attacker == this.getTarget() && !isChampion()) affrontTicks = VowlessRules.AFFRONT_TICKS;
        float dealt = modifyIncoming(source, amount);
        var tags = AffinityService.incomingTags(source, this);
        boolean breaker = tags.contains(DamageTag.SUN) || tags.contains(DamageTag.BLUNT);
        boolean ok = super.hurt(source, dealt);
        if (ok && this.isAlive()) {
            flame -= dealt * (breaker ? VowlessRules.FLAME_DRAIN_MULT : VowlessRules.FLAME_OTHER_MULT);
            syncFlame();
            if (breaker && this.level() instanceof ServerLevel sLevel) {
                sLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getEyeY(), this.getZ(), 6, 0.15, 0.15, 0.15, 0.03);
            }
            if (flame <= 0) extinguish(source);
        }
        return ok;
    }

    /** Per-knight damage changes (the Sworn's shield). */
    protected float modifyIncoming(DamageSource source, float amount) {
        return amount;
    }

    private void extinguish(DamageSource source) {
        extinguishing = true;
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.SOUL, this.getX(), this.getEyeY(), this.getZ(), 14, 0.2, 0.3, 0.2, 0.04);
            sLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getEyeY(), this.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.6F, 0.6F);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.HOSTILE, 1.6F, 0.5F);
        }
        // The flame was all that held it together: the armor collapses, credited to the hunter.
        super.hurt(source, this.getHealth() + 1000F);
        extinguishing = false;
    }

    // ---------------------------------------------------------------- salute and duel line

    public boolean isSaluting() {
        return saluteTicks > 0;
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return !isSaluting() && isChampion();
    }

    /** True when this knight should be fighting now rather than holding the line. */
    public boolean isChampion() {
        LivingEntity foe = this.getTarget();
        if (foe == null) return true;
        if (affrontTicks > 0) return true;
        if (!canBeChampion()) return false;
        AbstractVowlessKnightEntity champ = championFor(foe);
        return champ == null || champ == this;
    }

    private @Nullable AbstractVowlessKnightEntity championFor(LivingEntity foe) {
        List<AbstractVowlessKnightEntity> line = this.level().getEntitiesOfClass(AbstractVowlessKnightEntity.class,
                foe.getBoundingBox().inflate(VowlessRules.DUEL_SEARCH_RADIUS),
                k -> k.isAlive() && k.getTarget() == foe && k.canBeChampion());
        return line.stream().min(Comparator.comparingDouble((AbstractVowlessKnightEntity k) -> k.distanceToSqr(foe))
                .thenComparingInt(k -> k.getId())).orElse(null);
    }

    @Override
    protected void beastServerTick() {
        if (flame < 0) {
            flame = maxFlame();
            syncFlame();
        }
        if (affrontTicks > 0) affrontTicks--;
        LivingEntity foe = this.getTarget();
        if (foe != lastFoe) {
            lastFoe = foe;
            if (foe != null && !saluted) {
                saluted = true;
                saluteTicks = VowlessRules.SALUTE_TICKS;
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.2F, 0.7F);
            }
            if (foe == null) saluted = false;
        }
        if (saluteTicks > 0) {
            saluteTicks--;
            this.getNavigation().stop();
            if (foe != null) this.getLookControl().setLookAt(foe, 30F, 30F);
            setBeastState(STATE_SALUTE);
            return;
        }
        knightServerTick();
    }

    /** Per-knight state after the salute and line logic. Default: holding or none. */
    protected void knightServerTick() {
        setBeastState(this.getTarget() != null && !isChampion() ? STATE_HOLDING : STATE_NONE);
    }

    /** Waiting knights stand in a line facing the hunter, sword lowered, and step in when their turn comes. */
    private class HoldTheLineGoal extends Goal {
        HoldTheLineGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && !isSaluting() && !isChampion();
        }

        @Override
        public void tick() {
            LivingEntity foe = getTarget();
            if (foe == null) return;
            Vec3 away = position().subtract(foe.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
            away = away.normalize();
            Vec3 side = new Vec3(-away.z, 0, away.x);
            double lateral = ((getId() % 5) - 2) * VowlessRules.LINE_SPACING;
            Vec3 spot = foe.position().add(away.scale(VowlessRules.LINE_DISTANCE)).add(side.scale(lateral));
            if (distanceToSqr(spot) > 1.5) getNavigation().moveTo(spot.x, spot.y, spot.z, 0.8);
            else getNavigation().stop();
            getLookControl().setLookAt(foe, 30F, 30F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Flame", flame);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flame = tag.contains("Flame") ? tag.getFloat("Flame") : -1F;
        if (flame >= 0) syncFlame();
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SOUL_ESCAPE.value(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ARMOR_EQUIP_IRON.value(); }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SKELETON_DEATH; }
    @Override protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        this.playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.35F, 0.6F);
    }
    @Override public float getVoicePitch() { return 0.6F; }
}
