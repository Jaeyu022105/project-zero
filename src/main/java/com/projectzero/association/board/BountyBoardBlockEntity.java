package com.projectzero.association.board;

import com.projectzero.association.QuestTemplate;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores free-pinned paper notices on a {@link BountyBoardBlock} panel, refills up to
 * {@link BountyRules#NOTICES_PER_PANEL} once per Minecraft day, and syncs the notice list to clients.
 */
public class BountyBoardBlockEntity extends BlockEntity {
    private final List<PinnedNotice> notices = new ArrayList<>();
    private long lastRefillDay = -1L;

    public BountyBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOUNTY_BOARD.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BountyBoardBlockEntity be) {
        if (level instanceof ServerLevel sl && sl.getGameTime() % BountyRules.BOARD_TICK_INTERVAL == 0L) {
            be.tryRefill(sl);
        }
    }

    public List<PinnedNotice> notices() {
        return Collections.unmodifiableList(notices);
    }

    /** Tops this panel up to {@link BountyRules#NOTICES_PER_PANEL} on a new Minecraft day (or first load). */
    public boolean tryRefill(ServerLevel level) {
        long day = level.getServer().overworld().getDayTime() / BountyRules.REFILL_INTERVAL_TICKS;
        if (day == lastRefillDay) return false;
        lastRefillDay = day;

        RandomSource random = level.getRandom();
        boolean rogueUnlocked = level.getServer().getPlayerList().getPlayers().stream()
                .anyMatch(p -> com.projectzero.story.PlayerStory.get(p).hasFlag("ashen_hand_exposed"));
        // Bigger towns have harder work on the wall as well as the usual. A board outside any town counts as a small one.
        var town = com.projectzero.worldgen.town.TownSavedData.get(level).findNearest(worldPosition);
        int tier = town != null && town.center().distSqr(worldPosition) < (double) (town.radius() + 48) * (town.radius() + 48) ? town.tier() : 1;
        var pool = QuestTemplate.STARTERS.stream()
                .filter(q -> !q.contract() && q.townTier() <= tier)
                .filter(q -> q.requiredFlag() == null || ("ashen_hand_exposed".equals(q.requiredFlag()) && rogueUnlocked))
                .toList();
        BlockState state = getBlockState();
        float[] bounds = BountyRules.centerBounds(state);
        boolean changed = false;

        if (!pool.isEmpty() && bounds[1] >= bounds[0] && bounds[3] >= bounds[2]) {
            while (notices.size() < BountyRules.NOTICES_PER_PANEL) {
                float[] spot = pickRandomFreeSpot(state, bounds, random);
                if (spot == null) break;
                QuestTemplate pick = pool.get(random.nextInt(pool.size()));
                // of two draws the one meant for a town this size wins more often
                QuestTemplate other = pool.get(random.nextInt(pool.size()));
                if (other.townTier() > pick.townTier()) pick = other;
                String questId = pick.id();
                float tilt = (random.nextFloat() * 2.0F - 1.0F) * BountyRules.MAX_TILT_DEG;
                int pin = random.nextInt(BountyRules.PIN_COLOR_COUNT);
                notices.add(new PinnedNotice(questId, spot[0], spot[1], tilt, pin, ""));
                changed = true;
            }
        }
        setChanged();
        if (changed) {
            syncToClients(level);
        }
        return changed;
    }

    private float @Nullable [] pickRandomFreeSpot(BlockState state, float[] bounds, RandomSource random) {
        for (int attempt = 0; attempt < 48; attempt++) {
            float u = bounds[0] + random.nextFloat() * (bounds[1] - bounds[0]);
            float v = bounds[2] + random.nextFloat() * (bounds[3] - bounds[2]);
            if (BountyRules.canPlace(state, notices, u, v)) {
                return new float[]{u, v};
            }
        }
        // Fallback scan over a coarse grid so corner panels reliably reach NOTICES_PER_PANEL.
        for (int gx = 0; gx <= 4; gx++) {
            for (int gy = 0; gy <= 4; gy++) {
                float u = bounds[0] + (gx / 4.0F) * (bounds[1] - bounds[0]);
                float v = bounds[2] + (gy / 4.0F) * (bounds[3] - bounds[2]);
                if (BountyRules.canPlace(state, notices, u, v)) {
                    return new float[]{u, v};
                }
            }
        }
        return null;
    }

    /** Returns the index of the topmost notice whose rectangle contains (u, v), or -1 if bare cork. */
    public int noticeIndexAt(float u, float v) {
        for (int i = notices.size() - 1; i >= 0; i--) {
            if (notices.get(i).contains(u, v)) {
                return i;
            }
        }
        return -1;
    }

    public @Nullable PinnedNotice noticeAt(int index) {
        if (index < 0 || index >= notices.size()) return null;
        return notices.get(index);
    }

    /** Removes and returns the notice at {@code index}, syncing the gap to tracking clients. */
    public @Nullable PinnedNotice takeNotice(ServerLevel level, int index) {
        if (index < 0 || index >= notices.size()) return null;
        PinnedNotice removed = notices.remove(index);
        setChanged();
        syncToClients(level);
        return removed;
    }

    /** Attempts to pin a notice onto this panel if under max capacity and within overlap/frame limits. */
    public boolean pinNotice(ServerLevel level, BlockState state, PinnedNotice notice) {
        if (notices.size() >= BountyRules.MAX_NOTICES_PER_PANEL) return false;
        if (!BountyRules.canPlace(state, notices, notice.u(), notice.v())) return false;
        notices.add(notice);
        setChanged();
        syncToClients(level);
        return true;
    }

    public void syncToClients(ServerLevel level) {
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("LastRefillDay", lastRefillDay);
        ListTag list = new ListTag();
        for (PinnedNotice n : notices) {
            list.add(n.save());
        }
        tag.put("Notices", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        notices.clear();
        if (!tag.contains("Notices", Tag.TAG_LIST)) {
            // Old world migration: trigger a refill on the next tick/click.
            lastRefillDay = -1L;
            return;
        }
        lastRefillDay = tag.contains("LastRefillDay") ? tag.getLong("LastRefillDay") : -1L;
        ListTag list = tag.getList("Notices", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            PinnedNotice n = PinnedNotice.load(list.getCompound(i));
            if (!n.questId().isEmpty()) {
                notices.add(n);
            }
        }
    }
}
