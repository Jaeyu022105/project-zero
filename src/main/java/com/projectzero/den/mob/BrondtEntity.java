package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.den.block.QuenchTroughBlock;
import com.projectzero.den.block.SteamVentBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Brondt, the Unpaid Smith (C and B rank, the Cold Foundry). A smith who is his own forge. From half health he opens his
 * furnace and glows: blows barely bite and his touch burns, until somebody lures him to a quench trough. The water breaks
 * his guard and leaves him cold for a while.
 */
public class BrondtEntity extends DenBossEntity {
    public static final String MOB_KEY = "brondt";
    private static final EntityDataAccessor<Boolean> DATA_HOT = SynchedEntityData.defineId(BrondtEntity.class, EntityDataSerializers.BOOLEAN);
    /** Ticks until the fire is back after a quenching. */
    private int cold;

    public BrondtEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 240, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.BRONDT_HEALTH, DenRules.BRONDT_ATTACK, DenRules.BRONDT_SPEED, DenRules.BRONDT_ARMOR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HOT, false);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 4.2, true); }
    @Override public boolean fireImmune() { return true; }
    public boolean isHot() { return entityData.get(DATA_HOT); }
    @Override public int waveForm() { return isHot() ? 2 : 1; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "hanging_blades" -> "invoke";
            case "hammer_sweep" -> "sweep";
            case "hammer_fall" -> "slam";
            case "anvil_ring" -> "quake";
            case "furnace_breath" -> "spit";
            case "open_vents" -> "call";
            default -> "cast";
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, isHot() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount * DenRules.HOT_DAMAGE_TAKEN : amount);
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (isHot()) target.igniteForSeconds(3);
    }

    @Override
    protected void fightTick(ServerLevel level) {
        boolean hot = bossPhase() >= 2 && cold == 0;
        if (cold > 0) cold--;
        if (hot != isHot()) {
            entityData.set(DATA_HOT, hot);
            if (hot) level.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.6F, 0.6F);
        }
        if (!hot) return;
        if (tickCount % 3 == 0) puff(ParticleTypes.FLAME, 3, 0.9);
        if (tickCount % 5 != 0) return;
        int r = Mth.ceil(DenRules.QUENCH_RANGE);
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-r, -1, -r), blockPosition().offset(r, 1, r))) {
            if (level.getBlockState(p).getBlock() instanceof QuenchTroughBlock && p.getCenter().distanceTo(position()) <= DenRules.QUENCH_RANGE + 0.8) {
                quench(level, p.immutable());
                return;
            }
        }
    }

    private void quench(ServerLevel level, BlockPos water) {
        cold = DenRules.QUENCH_COLD_TICKS;
        entityData.set(DATA_HOT, false);
        QuenchTroughBlock.steam(level, water);
        puff(ParticleTypes.CLOUD, 90, 1.6);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.HOSTILE, 2.5F, 0.5F);
        PoiseService.forceStagger(this, getTarget() instanceof ServerPlayer p ? p : null, DenRules.QUENCH_STAGGER_TICKS);
    }

    @Override
    public void resetFight() {
        super.resetFight();
        cold = 0;
        entityData.set(DATA_HOT, false);
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("hanging_blades") || !shooting();
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "anvil_ring" -> {
                for (int i = 0; i < 60; i++) {
                    double a = i * Math.PI / 30;
                    sl.sendParticles(ParticleTypes.LAVA, getX() + Math.cos(a) * 5, getY() + 0.2, getZ() + Math.sin(a) * 5, 1, 0, 0, 0, 0);
                }
                shakeVents(sl, 10);
                for (GlyphShardEntity blade : stuckShards(sl)) blade.light(sl);    // the blades he hung answer the anvil
            }
            case "ladle_throw" -> volley(DenGlobEntity.Kind.EMBER, position().add(facing().scale(1.5)).add(0, 3.4, 0), bossPhase() >= 2 ? 5 : 3, 11, 0.8, 1.2F);
            case "furnace_breath" -> {
                Vec3 along = flatTo(t), side = along.yRot(Mth.HALF_PI);
                for (int i = 0; i < 8; i++) for (int s = -1; s <= 1; s++) {
                    mark(position().add(along.scale(3 + i * 2.1)).add(side.scale(s * (0.8 + i * 0.35))), 1.3, 8 + i * 3, 0.9, ParticleTypes.FLAME, e -> e.igniteForSeconds(3), null);
                }
            }
            case "open_vents" -> {
                shakeVents(sl, 20);
                for (int i = 0; i < 14; i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 2 + random.nextDouble() * 9;
                    mark(t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.7, 20 + i * 3, 0.9, ParticleTypes.CLOUD, e -> {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0));
                        e.hurtMarked = true;
                    }, null);
                }
            }
            case "hanging_blades" -> hangingBlades(sl);
            default -> { }
        }
    }

    /** All the circles of a beat open together: an inner ring of blades, a middle one, an outer one. They wait for the hammer. */
    private void hangingBlades(ServerLevel level) {
        int beats = bossPhase() >= 2 ? 5 : 3;
        for (int b = 0; b < beats; b++) {
            double r = 3.2 + (b < 3 ? b : 4 - b) * 3.6;
            int n = 6 + (b < 3 ? b : 4 - b) * 2;
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n + b * 0.35;
                shot(b * 24, a, position().add(Math.cos(a) * r, 0, Math.sin(a) * r), GlyphShardEntity.Kind.BLADE, 360);
            }
        }
    }

    /** Every vent within {@code r} starts to hiss. */
    private void shakeVents(ServerLevel level, int r) {
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-r, -2, -r), blockPosition().offset(r, 1, r))) {
            var s = level.getBlockState(p);
            if (s.getBlock() instanceof SteamVentBlock) SteamVentBlock.prime(level, p.immutable(), s, DenRules.VENT_DELAY + (int) Math.sqrt(p.distSqr(blockPosition())));
        }
    }

    private Vec3 flatTo(LivingEntity t) {
        Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
        return d.lengthSqr() < 0.01 ? facing() : d.normalize();
    }

    @Override protected SoundEvent roar() { return SoundEvents.RAVAGER_ROAR; }
    @Override public String debugLabel() { return "Brondt"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PIGLIN_BRUTE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.NETHERITE_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PIGLIN_BRUTE_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
}
