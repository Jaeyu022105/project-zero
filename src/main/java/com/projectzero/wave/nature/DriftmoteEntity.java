package com.projectzero.wave.nature;

import com.projectzero.wave.base.WaveFlyer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * Driftmote (nature, ambient): a tiny mote of drifting light, like pollen with a heartbeat. Harmless; it gathers
 * near mana (corruption zones, gates) and scatters when touched.
 */
public class DriftmoteEntity extends WaveFlyer {
    public DriftmoteEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyerAttributes(1, 0.25);
    }

    @Override
    protected void waveServerTick() {
        if (tickCount % 8 == 0 && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity entity) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return distance > 48 * 48;
    }
}
