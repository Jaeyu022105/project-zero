package com.projectzero.mobs.drake;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Suncowl (DESIGN-DOCUMENT.md §26h): a long-legged runner of the second continent's dry country with a painted
 * hood down its neck. It would rather run than fly, and it opens the hood before it strikes.
 *
 * <p>{@code cowl_flash} throws the sun back off the open hood and blinds whoever looks at it; {@code sprint_rake} is a
 * long run past with the claws out; {@code dust_breath} is hot sand; {@code tail_lash} covers its back.
 */
public class SuncowlDrakeEntity extends RoamingWyrmEntity {
    public SuncowlDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.SUNCOWL_DRAKE, new Roam(24.0, 12.0, 0.42, 600, 2000, 1.05, false));
        this.maneuvers = new WyrmManeuvers(this, new WyrmManeuvers.Kit("dust_breath", "dive_strike", "wing_buffet", WyrmRules.SUNCOWL_BREATH_RANGE, 0.48, true));
    }

    @Override
    protected double chase() {
        return 1.45;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        switch (attack.id()) {
            case "dive_strike" -> diveStrike(phase, 1.5F);
            case "cowl_flash" -> {
                Vec3 hood = this.getEyePosition().add(Vec3.directionFromRotation(0F, this.getYRot()).scale(0.6));
                if (phase == EnemyAttackPhase.WINDUP) {
                    this.setSpecialFlashTicks(14);
                    sl.playSound(null, this.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.HOSTILE, 1.6F, 0.6F);
                } else if (phase == EnemyAttackPhase.SIGNAL) {
                    sl.sendParticles(ParticleTypes.END_ROD, hood.x, hood.y, hood.z, 14, 0.8, 0.8, 0.8, 0.02);
                } else if (phase == EnemyAttackPhase.STRIKE) {
                    sl.sendParticles(ParticleTypes.FLASH, hood.x, hood.y, hood.z, 1, 0, 0, 0, 0);
                    sl.sendParticles(ParticleTypes.END_ROD, hood.x, hood.y, hood.z, 40, 0.3, 0.3, 0.3, 0.35);
                }
            }
            case "sprint_rake" -> {
                if (phase == EnemyAttackPhase.STRIKE) kickUpDust(sl, 24);
                else if (phase == EnemyAttackPhase.WINDUP) kickUpDust(sl, 8);
            }
            case "dust_breath" -> {
                if (phase == EnemyAttackPhase.STRIKE) inCone(sl, WyrmRules.SUNCOWL_BREATH_RANGE, 0.42, this::scour);
            }
            default -> { }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("dust_breath".equals(attack.id())) scour(target);
        // it only blinds someone who is looking at it
        if ("cowl_flash".equals(attack.id())
                && target.getLookAngle().dot(this.getEyePosition().subtract(target.getEyePosition()).normalize()) > 0.2) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, WyrmRules.SUNCOWL_BLIND_TICKS, 0));
        }
    }

    private void scour(LivingEntity target) {
        AilmentService.applyElementalAilment(DamageTag.SUN, target, this);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
    }

    private void kickUpDust(ServerLevel sl, int count) {
        BlockState under = sl.getBlockState(this.getBlockPosBelowThatAffectsMyMovement());
        if (under.isAir()) under = Blocks.SAND.defaultBlockState();
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), getX(), getY() + 0.2, getZ(), count, 1.1, 0.2, 1.1, 0.12);
    }

    public static boolean canSpawnSuncowl(EntityType<SuncowlDrakeEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnRoaming(WyrmKind.SUNCOWL_DRAKE, 60, level, spawnType, pos, random);
    }
}
