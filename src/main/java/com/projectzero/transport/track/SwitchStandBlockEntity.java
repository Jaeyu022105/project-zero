package com.projectzero.transport.track;

import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Which points a {@link SwitchStandBlock} works, and which of their branches it sets them for. */
public class SwitchStandBlockEntity extends BlockEntity {
    private @Nullable BlockPos tip;
    private int branch;

    public SwitchStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SWITCH_STAND.get(), pos, state);
    }

    void bind(BlockPos tip, int branch) {
        this.tip = tip;
        this.branch = branch;
        setChanged();
    }

    @Nullable BlockPos tip() { return tip; }

    int branch() { return branch; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        if (tip == null) return;
        tag.putLong("Tip", tip.asLong());
        tag.putInt("Branch", branch);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        tip = tag.contains("Tip") ? BlockPos.of(tag.getLong("Tip")) : null;
        branch = tag.getInt("Branch");
    }
}
