package com.projectzero.wave.summon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A summon that flies: hovers near its owner, never takes fall damage. */
public abstract class FlyingSummon extends AbstractSummon {
    protected FlyingSummon(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void summonTick(net.minecraft.server.level.ServerPlayer owner, int form) {
        // Stay at shoulder height above the owner when idle.
        if (getTarget() == null && getNavigation().isDone() && distanceToSqr(owner) < 36) {
            double a = tickCount * 0.05 + getId();
            getMoveControl().setWantedPosition(owner.getX() + Math.cos(a) * 1.8, owner.getY() + 2.2,
                    owner.getZ() + Math.sin(a) * 1.8, 0.6);
        }
        flyerTick(owner, form);
    }

    protected void flyerTick(net.minecraft.server.level.ServerPlayer owner, int form) {}
}
