package com.projectzero.wave.summon;

import com.projectzero.wave.base.WaveTamable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A called summon: bound to its owner and its roster entry, it follows, defends the owner and attacks what the
 * owner attacks. It rises from a System-blue sigil, sinks back when dismissed, and returns to the roster when
 * killed (never lost; it rests on a cooldown). It cannot be fed, bred, leashed or kept: if its owner leaves,
 * it leaves too.
 */
public abstract class AbstractSummon extends WaveTamable {
    private static final EntityDataAccessor<Integer> DATA_FORM =
            SynchedEntityData.defineId(AbstractSummon.class, EntityDataSerializers.INT);

    private @Nullable UUID entryId;
    private int vanishTicks = -1;

    protected AbstractSummon(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder summonAttributes(double speed) {
        return TamableAnimal.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.FLYING_SPEED, 0.6);
    }

    public abstract SummonSpecies species();

    /** Melee summons attack in close; casters and healers set this false and act in {@link #summonTick}. */
    protected boolean melee() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FORM, 1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        if (melee()) this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
        this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6.0F, 2.5F));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        if (melee()) {
            this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
            this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
            this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
        }
    }

    @Override
    public int waveForm() {
        return this.entityData.get(DATA_FORM);
    }

    public void setForm(int form) {
        this.entityData.set(DATA_FORM, Math.max(1, Math.min(3, form)));
    }

    @Override
    public float waveScale() {
        return 1.0F + (waveForm() - 1) * 0.15F;
    }

    public @Nullable UUID entryId() {
        return entryId;
    }

    /** Server: binds the summon to its owner and roster entry and scales it from the entry's level and stats. */
    public void bind(ServerPlayer owner, com.projectzero.companions.CompanionEntry entry) {
        tame(owner);
        entryId = entry.id();
        int form = SummonSpecies.formFor(entry.level());
        setForm(form);
        SummonSpecies sp = species();
        double gradeK = 1.0 + (sp.grade.power - 1.0) * (form / 3.0);
        double hp = (sp.baseHealth + entry.effectiveStat(com.projectzero.leveling.Stat.VITALITY) * 0.6
                + entry.level() * 1.2) * gradeK;
        double dmg = (sp.baseDamage + entry.effectiveStat(com.projectzero.leveling.Stat.STRENGTH) * 0.2
                + entry.level() * 0.3) * gradeK;
        var h = getAttribute(Attributes.MAX_HEALTH);
        if (h != null) h.setBaseValue(Math.max(4.0, hp));
        var d = getAttribute(Attributes.ATTACK_DAMAGE);
        if (d != null) d.setBaseValue(dmg);
        setHealth(getMaxHealth());
        setCustomName(net.minecraft.network.chat.Component.literal(sp.forms[form - 1])
                .withStyle(sp.gradeColor(form)));
        playAction(ACT_SPAWN, 20);
        onBound(owner, form);
    }

    protected void onBound(ServerPlayer owner, int form) {}

    /** Sink back into the sigil, then go. */
    public void dismiss() {
        if (vanishTicks >= 0) return;
        vanishTicks = 16;
        playAction(ACT_VANISH, 0);
        getNavigation().stop();
    }

    @Override
    protected void waveServerTick() {
        if (vanishTicks >= 0) {
            if (vanishTicks-- == 0) discard();
            return;
        }
        LivingEntity owner = getOwner();
        if (!(owner instanceof ServerPlayer sp) || !sp.isAlive() || sp.level() != level()) {
            discard();
            return;
        }
        if (distanceToSqr(owner) > 40 * 40) {
            teleportTo(owner.getX(), owner.getY(), owner.getZ());
        }
        if (tickCount % 20 == 0 && tickCount > 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 0.2, getZ(), 2, 0.3, 0.1, 0.3, 0.02);
        }
        if (tickCount < 20) summonSigil();
        if (tickCount % 100 == 50) SummonService.refreshForm(sp, this);
        summonTick(sp, waveForm());
    }

    /** Per-tick summon behaviour on the server. */
    protected void summonTick(ServerPlayer owner, int form) {}

    private void summonSigil() {
        if (!(level() instanceof ServerLevel sl)) return;
        double r = 1.2;
        for (int i = 0; i < 6; i++) {
            double a = (tickCount * 0.6) + i * Math.PI / 3;
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * r, getY() + 0.05,
                    getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** Nearest living foe of the owner within {@code range}: what the owner fights, or what fights the owner. */
    protected @Nullable LivingEntity ownerFoe(ServerPlayer owner, double range) {
        LivingEntity t = getTarget();
        if (t != null && t.isAlive() && t.distanceToSqr(this) < range * range) return t;
        LivingEntity hit = owner.getLastHurtMob();
        if (hit != null && hit.isAlive() && hit.distanceToSqr(this) < range * range
                && owner.tickCount - owner.getLastHurtMobTimestamp() < 200) return hit;
        LivingEntity by = owner.getLastHurtByMob();
        if (by != null && by.isAlive() && by.distanceToSqr(this) < range * range && by != this) return by;
        return null;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && getOwner() instanceof ServerPlayer owner && entryId != null) {
            SummonService.onSummonFell(owner, entryId, species());
        }
        super.die(source);
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !(target instanceof AbstractSummon s && s.getOwner() == owner)
                && !(target instanceof TamableAnimal ta && ta.isOwnedBy(owner))
                && !(target instanceof Player);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity src = source.getEntity();
        if (src != null && (src == getOwner() || src instanceof AbstractSummon s && s.getOwner() == getOwner())) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (entryId != null) tag.putUUID("SummonEntry", entryId);
        tag.putInt("SummonForm", waveForm());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("SummonEntry")) entryId = tag.getUUID("SummonEntry");
        setForm(tag.getInt("SummonForm"));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
