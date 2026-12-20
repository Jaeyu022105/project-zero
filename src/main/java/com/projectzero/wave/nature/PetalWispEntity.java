package com.projectzero.wave.nature;

import com.projectzero.wave.base.WaveFlyer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.EnumSet;

/**
 * Petal Wisp (nature, flower meadows and old ruins): a drifting bloom of light. When a player lingers near it,
 * it floats off slowly toward the nearest hidden container (chest, barrel...) within 32 blocks, pausing to let
 * them follow, and circles it once it arrives.
 */
public class PetalWispEntity extends WaveFlyer {
    private BlockPos lead;
    private int scanCd;

    public PetalWispEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyerAttributes(4, 0.4);
    }

    @Override
    protected void addOwnGoals() {
        this.goalSelector.addGoal(3, new LeadGoal());
    }

    @Override
    protected void waveServerTick() {
        if (tickCount % 5 == 0 && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY(), getZ(), 1, 0.2, 0.2, 0.2, 0.0);
        }
        if (--scanCd <= 0) {
            scanCd = 100;
            lead = level().getNearestPlayer(this, 8) != null ? findContainer() : null;
        }
    }

    private BlockPos findContainer() {
        BlockPos best = null;
        double bd = 32 * 32;
        int cx = blockPosition().getX() >> 4, cz = blockPosition().getZ() >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (!level().hasChunk(cx + dx, cz + dz)) continue;
                LevelChunk chunk = level().getChunk(cx + dx, cz + dz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof BaseContainerBlockEntity c) || c.isEmpty()) continue;
                    double d = be.getBlockPos().distSqr(blockPosition());
                    if (d < bd) {
                        bd = d;
                        best = be.getBlockPos();
                    }
                }
            }
        }
        return best;
    }

    private class LeadGoal extends Goal {
        LeadGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return lead != null;
        }

        @Override
        public void tick() {
            if (lead == null) return;
            Player p = level().getNearestPlayer(PetalWispEntity.this, 12);
            double toChest = lead.distToCenterSqr(position());
            if (toChest < 4) {
                double a = tickCount * 0.1;
                getMoveControl().setWantedPosition(lead.getX() + 0.5 + Math.cos(a) * 1.2, lead.getY() + 1.6,
                        lead.getZ() + 0.5 + Math.sin(a) * 1.2, 0.4);
                if (tickCount % 40 == 0) playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.7F);
            } else if (p != null && p.distanceToSqr(PetalWispEntity.this) < 7 * 7) {
                var d = net.minecraft.world.phys.Vec3.atCenterOf(lead).subtract(position()).normalize().scale(2.0);
                getMoveControl().setWantedPosition(getX() + d.x, lead.getY() + 1.5, getZ() + d.z, 0.5);
            }
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_RESONATE;
    }
}
