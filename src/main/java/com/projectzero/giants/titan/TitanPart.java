package com.projectzero.giants.titan;

import com.projectzero.mobs.boss.BossHitPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/** A piece of the titan to hit or to take hold of. The hips stand in the way like a rock. */
public class TitanPart extends BossHitPart<TitanEntity> {
    private final boolean solid;

    TitanPart(TitanEntity parent, String name, float width, float height, boolean solid) {
        super(parent, name, width, height, 1F);
        this.solid = solid;
    }

    @Override public boolean canBeCollidedWith() { return solid && getParent().isAlive(); }
    @Override public InteractionResult interact(Player player, InteractionHand hand) { return getParent().grab(player, hand); }
}
