package com.projectzero.sea.mobs;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.registry.ModSounds;
import com.projectzero.sea.SeaEvents;
import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillService;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.PartEntity;

import java.util.EnumSet;

/**
 * Lampsnuffer (Rank B, The Drop): six-armed carapace beast with a violet slit eye.
 * 40-tick glow wind-up then pulse in 10 blocks: removes Night Vision and Conduit Power for 6 s,
 * drains 15 mana. Any hit on the {@code eye} part during the wind-up or any Storm hit cancels it.
 *
 * <p>Parts for Claude's model: {@code carapace, eye, arm_1..6}.
 * Synced state: {@code pulsing} ({@link #isPulsing()}).
 */
public class LampsnufferEntity extends WaveSwimmer implements BossHitPart.Owner {
    public static final String MOB_KEY = "lampsnuffer";
    private static final EntityDataAccessor<Boolean> DATA_PULSING =
            SynchedEntityData.defineId(LampsnufferEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(SeaZone.THE_DROP);

    private final BossHitPart<LampsnufferEntity> eyePart;
    private final PartEntity<?>[] parts;
    private int pulseWindupTicks = 0;

    public LampsnufferEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 46);
        this.eyePart = new BossHitPart<>(this, "eye", 0.9F, 0.9F, 1.35F);
        this.parts = new PartEntity<?>[]{eyePart};
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.LAMPSNUFFER_HP, SeaRules.LAMPSNUFFER_ATTACK, SeaRules.LAMPSNUFFER_SPEED, 26.0)
                .add(Attributes.ARMOR, SeaRules.LAMPSNUFFER_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PULSING, false);
    }

    public boolean isPulsing() {
        return this.entityData.get(DATA_PULSING);
    }

    @Override
    protected boolean alwaysGlows() {
        return true;
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.0, 3.0, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return "snuff_pulse".equals(attackId) ? "special" : "bite";
    }

    @Override
    public void aiStep() {
        super.aiStep();
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double ex = this.getX() - Mth.sin(rad) * 1.15;
        double ey = this.getY() + 0.7;
        double ez = this.getZ() + Mth.cos(rad) * 1.15;
        eyePart.place(ex, ey, ez);
    }

    @Override
    protected void waveServerTick() {
        super.waveServerTick();
        if (isPulsing() && this.level() instanceof ServerLevel sl) {
            pulseWindupTicks++;
            if (pulseWindupTicks % 4 == 0) {
                sl.sendParticles(ParticleTypes.WITCH, eyePart.getX(), eyePart.getY() + 0.3, eyePart.getZ(),
                        6, 0.4, 0.4, 0.4, 0.03);
            }
        }
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if (!"snuff_pulse".equals(attackId)) return;
        if (phase == EnemyAttackPhase.WINDUP) {
            this.entityData.set(DATA_PULSING, true);
            pulseWindupTicks = 0;
        } else if (phase == EnemyAttackPhase.STRIKE && isPulsing()) {
            fireSnuffPulse();
            this.entityData.set(DATA_PULSING, false);
        } else if (phase == EnemyAttackPhase.RECOVER || phase == EnemyAttackPhase.IDLE) {
            this.entityData.set(DATA_PULSING, false);
        }
    }

    private void fireSnuffPulse() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        sl.playSound(null, this.blockPosition(), ModSounds.SEA_LAMPSNUFFER_PULSE.get(),
                SoundSource.HOSTILE, 2.0F, 0.85F);
        sl.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 0.9, this.getZ(),
                28, 3.0, 1.5, 3.0, 0.15);
        long now = sl.getGameTime();
        AABB box = this.getBoundingBox().inflate(SeaRules.LAMPSNUFFER_PULSE_RADIUS);
        for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, box,
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            sp.removeEffect(MobEffects.NIGHT_VISION);
            sp.removeEffect(MobEffects.CONDUIT_POWER);
            SeaEvents.markSnuffed(sp, now + SeaRules.LAMPSNUFFER_SNUFF_TICKS);
            PlayerSkills ps = SkillService.get(sp);
            ps.setMana(Math.max(0.0, ps.rawMana() - SeaRules.LAMPSNUFFER_MANA_DRAIN), SkillService.maxMana(sp));
            SkillService.set(sp, ps);
        }
    }

    private void cancelPulse(@javax.annotation.Nullable ServerPlayer breaker) {
        this.entityData.set(DATA_PULSING, false);
        pulseWindupTicks = 0;
        attackController.cancelCurrentAttack();
        PoiseService.forceStagger(this, breaker, SeaRules.LAMPSNUFFER_CANCEL_STAGGER_TICKS);
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.2F, 1.2F);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, eyePart.getX(), eyePart.getY() + 0.4, eyePart.getZ(),
                    16, 0.35, 0.35, 0.35, 0.18);
        }
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        if (!this.level().isClientSide && isPulsing() && "eye".equals(part.partName)) {
            ServerPlayer sp = source.getEntity() instanceof ServerPlayer p ? p : null;
            cancelPulse(sp);
        }
        return super.hurt(source, amount * part.damageMult);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && isPulsing()
                && AffinityService.incomingTags(source, this).contains(DamageTag.STORM)) {
            ServerPlayer sp = source.getEntity() instanceof ServerPlayer p ? p : null;
            cancelPulse(sp);
        }
        return super.hurt(source, amount);
    }

    public static boolean canSpawnLampsnuffer(EntityType<LampsnufferEntity> type, ServerLevelAccessor level,
                                              MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 36, 64);
    }
}
