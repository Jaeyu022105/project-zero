package com.projectzero.mobs.hydra;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.entity.PartEntity;

/**
 * One head/stump hitbox of {@link MireHydraEntity} (DESIGN-DOCUMENT.md §33d).
 * Index {@code 0} is the Elder Head; indices {@code 1..8} are ordinary heads.
 */
public class HydraHeadPart extends PartEntity<MireHydraEntity> {
    public final int headIndex;
    public final boolean isElder;
    public final String partName;
    private final EntityDimensions size;

    public HydraHeadPart(MireHydraEntity parent, int headIndex, boolean isElder) {
        super(parent);
        this.headIndex = headIndex;
        this.isElder = isElder;
        this.partName = isElder ? "elder_head" : "head_" + headIndex;
        float dim = isElder ? HydraRules.ELDER_HEAD_SIZE : HydraRules.ORDINARY_HEAD_SIZE;
        this.size = EntityDimensions.scalable(dim, dim);
        this.refreshDimensions();
    }

    public void place(double x, double y, double z) {
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return this.getParent().isHeadPickable(headIndex);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        return this.getParent().hurtHead(this, source, amount);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (this.getParent().isHeadStump(headIndex)
                && (held.is(Items.TORCH) || held.is(Items.SOUL_TORCH) || held.is(Items.FLINT_AND_STEEL))) {
            if (!this.level().isClientSide) {
                this.getParent().cauteriseStump(headIndex, player);
                if (held.is(Items.FLINT_AND_STEEL)) {
                    held.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.interact(player, hand);
    }

    @Override
    public boolean is(Entity other) {
        return this == other || this.getParent() == other;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
