package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.den.block.TollBarsBlock;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tollkeeper (the Pyrehold): one to a storey, and the bars across the stair stay down until it falls. A rush that meets a
 * wall leaves it sitting there for a while.
 */
public class TollkeeperEntity extends WaveHostile implements PyreDemon {
    public static final String MOB_KEY = "tollkeeper";
    /** A block of the bars this one keeps, or null for one that keeps nothing. */
    private @Nullable BlockPos door;

    public TollkeeperEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 45); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.TOLLKEEPER_HEALTH, DenRules.TOLLKEEPER_ATTACK, DenRules.TOLLKEEPER_SPEED, 32)
                .add(Attributes.ARMOR, DenRules.TOLLKEEPER_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.STEP_HEIGHT, 1.0);
    }

    public void keep(BlockPos bars) { door = bars.immutable(); }
    public @Nullable BlockPos door() { return door; }

    @Override protected void registerGoals() { standardGoals(1.05, 3.8, true); }
    @Override public boolean removeWhenFarAway(double d) { return door == null && super.removeWhenFarAway(d); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "maul_fall" -> "slam";
            case "toll_rush" -> "charge";
            case "count_out" -> "quake";
            default -> "sweep";
        };
    }

    @Override
    protected void waveServerTick() {
        var attack = attackController.currentAttack();
        if (attack == null || !attack.id().equals("toll_rush") || attackController.phase() != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 2, 0.6, 0.1, 0.6, 0.01);
        if (!horizontalCollision || attackController.phaseTick() < 2) return;
        PoiseService.forceStagger(this, null, DenRules.WALL_CRASH_TICKS);
        playSound(SoundEvents.ANVIL_LAND, 1.2F, 0.5F);
        sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.6, getZ(), 14, 0.8, 0.6, 0.8, 0.1);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        if (id.equals("count_out")) for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20;
            sl.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(a) * 1.8, getY() + 0.2, getZ() + Math.sin(a) * 1.8, 0, Math.cos(a), 0.05, Math.sin(a), 0.32);
        }
        if (id.equals("maul_fall")) {
            Vec3 at = position().add(getLookAngle().multiply(3, 0, 3));
            sl.sendParticles(ParticleTypes.LAVA, at.x, getY() + 0.3, at.z, 12, 0.6, 0.1, 0.6, 0.1);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (door != null && level() instanceof ServerLevel sl) TollBarsBlock.open(sl, door);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (door != null) tag.putLong("TollDoor", door.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        door = tag.contains("TollDoor") ? BlockPos.of(tag.getLong("TollDoor")) : null;
    }

    @Override public boolean fireImmune() { return true; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
}
