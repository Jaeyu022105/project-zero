package com.projectzero.association.board;

import com.projectzero.association.QuestTemplate;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Stores the four paper notice slots on a {@link BountyBoardBlock} and refills empty slots once
 * per Minecraft day from {@link QuestTemplate#STARTERS} (unfiltered by reader rank).
 */
public class BountyBoardBlockEntity extends BlockEntity {
    private final String[] slots = {"", "", "", ""};
    private long lastRefillDay = -1L;

    public BountyBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOUNTY_BOARD.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BountyBoardBlockEntity be) {
        if (level instanceof ServerLevel sl && sl.getGameTime() % BountyRules.BOARD_TICK_INTERVAL == 0L) {
            be.tryRefill(sl);
        }
    }

    /** Refills any empty notice slots if a new Minecraft day has begun (or on initial placement). */
    public boolean tryRefill(ServerLevel level) {
        long day = level.getDayTime() / BountyRules.REFILL_INTERVAL_TICKS;
        if (day == lastRefillDay) return false;
        lastRefillDay = day;

        RandomSource random = level.getRandom();
        var pool = QuestTemplate.STARTERS;
        boolean changed = false;
        if (!pool.isEmpty()) {
            for (int i = 0; i < BountyRules.SLOTS; i++) {
                if (slots[i] == null || slots[i].isEmpty()) {
                    slots[i] = pool.get(random.nextInt(pool.size())).id();
                    changed = true;
                }
            }
        }
        setChanged();
        syncBlockState(level);
        return changed;
    }

    public String slotQuestId(int slot) {
        if (slot < 0 || slot >= BountyRules.SLOTS) return "";
        return slots[slot] == null ? "" : slots[slot];
    }

    /** Removes and returns the quest template id at {@code slot}, or null if already empty. */
    public @Nullable String takeSlot(ServerLevel level, int slot) {
        if (slot < 0 || slot >= BountyRules.SLOTS) return null;
        String id = slots[slot];
        if (id == null || id.isEmpty()) return null;
        slots[slot] = "";
        setChanged();
        syncBlockState(level);
        return id;
    }

    public void syncBlockState(ServerLevel level) {
        BlockState cur = level.getBlockState(worldPosition);
        if (!(cur.getBlock() instanceof BountyBoardBlock)) return;
        BlockState next = cur
                .setValue(BountyBoardBlock.NOTICE_0, !slotQuestId(0).isEmpty())
                .setValue(BountyBoardBlock.NOTICE_1, !slotQuestId(1).isEmpty())
                .setValue(BountyBoardBlock.NOTICE_2, !slotQuestId(2).isEmpty())
                .setValue(BountyBoardBlock.NOTICE_3, !slotQuestId(3).isEmpty());
        if (!next.equals(cur)) {
            level.setBlock(worldPosition, next, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("LastRefillDay", lastRefillDay);
        for (int i = 0; i < BountyRules.SLOTS; i++) {
            tag.putString("Slot" + i, slotQuestId(i));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lastRefillDay = tag.contains("LastRefillDay") ? tag.getLong("LastRefillDay") : -1L;
        for (int i = 0; i < BountyRules.SLOTS; i++) {
            slots[i] = tag.getString("Slot" + i);
        }
    }
}
