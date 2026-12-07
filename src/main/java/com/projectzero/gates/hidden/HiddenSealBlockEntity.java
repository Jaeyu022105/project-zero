package com.projectzero.gates.hidden;

import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Server-authoritative state for a {@link HiddenSealBlock}: stores rank, key cost, linked
 * hidden dungeon slot, and handles unsealing + entry into {@code projectzero:dungeon}.
 */
public class HiddenSealBlockEntity extends BlockEntity {
    private GateRank rank = GateRank.C;
    private int shardCost = HiddenDungeonRules.OVERWORLD_SEAL_SHARD_COST;
    private int linkedSlot = -1;
    private boolean doubleDungeon = false;

    public HiddenSealBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HIDDEN_SEAL.get(), pos, state);
    }

    public void configure(GateRank rank, int shardCost, boolean doubleDungeon) {
        this.rank = rank == null ? GateRank.C : rank;
        this.shardCost = Math.max(0, shardCost);
        this.doubleDungeon = doubleDungeon;
        setChanged();
    }

    public void interact(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        ServerLevel dungeonLevel = level.getServer().getLevel(GateService.DUNGEON);
        if (dungeonLevel == null) return;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);

        if (linkedSlot >= 0) {
            DungeonSavedData.DungeonRecord existing = data.record(linkedSlot);
            if (existing != null && existing.cleared) {
                player.displayClientMessage(Component.literal("The hidden seal has gone cold.")
                        .withStyle(ChatFormatting.GRAY), true);
                return;
            }
        }

        // Step 1: Unseal dormant ruin seal if not yet awakened.
        if (!state.getValue(HiddenSealBlock.AWAKENED)) {
            if (shardCost > 0 && !player.isCreative()) {
                int have = countManaShards(player);
                if (have < shardCost) {
                    player.displayClientMessage(Component.literal(
                            "Requires " + shardCost + " Mana Crystal Shards to break this hidden seal (you have " + have + ").")
                            .withStyle(ChatFormatting.RED), true);
                    return;
                }
                consumeManaShards(player, shardCost);
            }

            level.setBlock(pos, state.setValue(HiddenSealBlock.AWAKENED, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.1F, 0.85F);
            level.sendParticles(ParticleTypes.PORTAL,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 45, 0.8, 0.8, 0.8, 0.12);
            Component sub = Component.literal(rank.name() + "-Rank Hidden Dungeon — right-click again to enter.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("HIDDEN SEAL AWAKENED"), sub, sub);
            setChanged();
            return;
        }

        // Step 2: Allocate & build hidden dungeon on first entry, then teleport player inside.
        DungeonSavedData.DungeonRecord rec = linkedSlot >= 0 ? data.record(linkedSlot) : null;
        if (rec == null) {
            rec = data.allocate(rank, GateSize.LARGE, level.dimension().location(), pos, true, false);
            rec.surges = HiddenDungeonRules.HIDDEN_DUNGEON_SURGE_BONUS;
            rec.hidden = true;
            this.linkedSlot = rec.slot;
            data.setDirty();
            setChanged();
        }
        if (!rec.built) {
            GateDungeonArena.buildAndPopulate(dungeonLevel, rec.slot, rec.rank, rec.size, rec.sea, rec.surges);
            data.markBuilt(rec.slot);
        }

        // Overworld ruin seals: remember the way back, or the exit rift drops the player at world spawn.
        // A Double Dungeon seal sits inside the dungeon dimension, so the outer gate's return point is kept.
        GateService.saveReturnPoint(player);
        player.getPersistentData().putInt(GateService.ACTIVE_SLOT_KEY, rec.slot);
        Vec3 target = GateDungeonArena.entranceSpawn(rec.slot);
        player.teleportTo(dungeonLevel, target.x, target.y, target.z, 0.0F, 0.0F);
        player.getPersistentData().putLong(GateService.COOLDOWN_KEY,
                dungeonLevel.getGameTime() + GateRules.PORTAL_COOLDOWN_TICKS);

        Component title = Component.literal(doubleDungeon ? "DOUBLE DUNGEON" : "HIDDEN DUNGEON")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
        Component sub = Component.literal(rec.rank.name() + "-Rank — Far greater danger awaits.")
                .withStyle(ChatFormatting.LIGHT_PURPLE);
        SystemNotices.system(player, NoticeType.WARNING, title, sub, sub);
    }

    private static int countManaShards(ServerPlayer player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(ModItems.MANA_CRYSTAL_SHARD.get())) total += st.getCount();
        }
        return total;
    }

    private static void consumeManaShards(ServerPlayer player, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!st.is(ModItems.MANA_CRYSTAL_SHARD.get())) continue;
            int take = Math.min(remaining, st.getCount());
            st.shrink(take);
            remaining -= take;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Rank", rank.name());
        tag.putInt("ShardCost", shardCost);
        tag.putInt("LinkedSlot", linkedSlot);
        tag.putBoolean("DoubleDungeon", doubleDungeon);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Rank")) {
            try { this.rank = GateRank.valueOf(tag.getString("Rank")); } catch (IllegalArgumentException ignored) {}
        }
        if (tag.contains("ShardCost")) this.shardCost = tag.getInt("ShardCost");
        if (tag.contains("LinkedSlot")) this.linkedSlot = tag.getInt("LinkedSlot");
        this.doubleDungeon = tag.getBoolean("DoubleDungeon");
    }
}
