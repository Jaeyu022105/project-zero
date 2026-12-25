package com.projectzero.transport.track;

import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The rails one {@link TrackBendBlock} draws ({@link TrackShape} parts). The block at the tip of a set of points also
 * keeps which blocks belong to them ({@link Points}).
 */
public class TrackBendBlockEntity extends BlockEntity {
    public static final ModelProperty<int[]> PARTS = new ModelProperty<>();

    private int[] parts = new int[0];
    /** At the tip of the points only: their moving blocks, the lever stands and the signals. */
    long[] blades = new long[0], stands = new long[0], signals = new long[0];
    /** The branches lie to the right, seen by a train that comes to the tip. */
    boolean right;
    /** A player set the points by hand, for the next train. */
    boolean byHand;

    public TrackBendBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRACK_BEND.get(), pos, state);
    }

    public int[] parts() { return parts; }

    void setParts(int[] p) {
        parts = p;
        setChanged();
    }

    /** Height of the ballast in the middle of the block. */
    double lift() {
        for (int i = 0; i + TrackShape.INTS <= parts.length; i += TrackShape.INTS) {
            if (parts[i] == TrackShape.GRAVEL || parts[i] == TrackShape.DIRT) return (parts[i + 5] + parts[i + 6]) / 2.0 / TrackShape.ONE;
        }
        return 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putIntArray("Parts", parts);
        if (blades.length == 0) return;
        tag.putLongArray("Blades", blades);
        tag.putLongArray("Stands", stands);
        tag.putLongArray("Signals", signals);
        tag.putBoolean("Right", right);
        tag.putBoolean("ByHand", byHand);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        parts = tag.getIntArray("Parts");
        blades = tag.getLongArray("Blades");
        stands = tag.getLongArray("Stands");
        signals = tag.getLongArray("Signals");
        right = tag.getBoolean("Right");
        byHand = tag.getBoolean("ByHand");
        redraw();
    }

    private void redraw() {
        if (level == null || !level.isClientSide()) return;
        requestModelDataUpdate();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
    }

    @Override
    public @NotNull ModelData getModelData() {
        return ModelData.builder().with(PARTS, parts).build();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        CompoundTag t = new CompoundTag();
        t.putIntArray("Parts", parts);
        return t;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
