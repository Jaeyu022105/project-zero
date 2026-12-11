package com.projectzero.guilds;

import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Block entity tying a placed {@link GuildChestBlock} to its owning guild UUID.
 * The actual shared item inventory lives on {@link GuildData} so all chests in a hall share storage safely.
 */
public class GuildChestBlockEntity extends BlockEntity {
    private @Nullable UUID guildId;

    public GuildChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GUILD_CHEST.get(), pos, state);
    }

    public @Nullable UUID guildId() {
        return guildId;
    }

    public void setGuildId(@Nullable UUID guildId) {
        this.guildId = guildId;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (guildId != null) tag.putUUID("GuildId", guildId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.guildId = tag.hasUUID("GuildId") ? tag.getUUID("GuildId") : null;
    }
}
