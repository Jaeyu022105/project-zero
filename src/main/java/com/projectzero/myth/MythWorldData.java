package com.projectzero.myth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Per-level persistent state for §33e world objects:
 * <ul>
 *     <li>Snatchwing cliff nests holding stolen items (decay after 3 in-game days, dropping everything).</li>
 *     <li>Temporary flowers placed by Lumenhoof (vanish after 2 minutes).</li>
 * </ul>
 */
public final class MythWorldData extends SavedData {
    private static final String NAME = "projectzero_myth_world";

    public static final class Nest {
        public final BlockPos pos;
        public final long createdTick;
        public final List<ItemStack> items = new ArrayList<>();

        public Nest(BlockPos pos, long createdTick) {
            this.pos = pos.immutable();
            this.createdTick = createdTick;
        }
    }

    private final Map<Long, Nest> nests = new HashMap<>();
    private final Map<Long, Long> tempFlowers = new HashMap<>();

    public static MythWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(MythWorldData::new, MythWorldData::load, null), NAME);
    }

    // ---- Snatchwing nests ----

    public void registerNest(ServerLevel level, BlockPos pos) {
        long key = pos.asLong();
        if (!nests.containsKey(key)) {
            nests.put(key, new Nest(pos, level.getGameTime()));
            setDirty();
        }
    }

    public @Nullable Nest getNest(BlockPos pos) {
        return nests.get(pos.asLong());
    }

    public void addStolenItem(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return;
        Nest nest = nests.computeIfAbsent(pos.asLong(), k -> new Nest(pos, level.getGameTime()));
        nest.items.add(stack.copy());
        setDirty();
    }

    /** Drops every item in the nest at its position and clears the stored list (keeps nest block). */
    public int retrieveNestItems(ServerLevel level, BlockPos pos) {
        Nest nest = nests.get(pos.asLong());
        if (nest == null || nest.items.isEmpty()) return 0;
        int dropped = dropItems(level, pos, nest.items);
        nest.items.clear();
        setDirty();
        return dropped;
    }

    /** Removes a nest completely and drops any items still stored inside. */
    public void destroyNest(ServerLevel level, BlockPos pos, boolean clearBlocks) {
        Nest nest = nests.remove(pos.asLong());
        if (nest != null) {
            dropItems(level, pos, nest.items);
            setDirty();
        }
        if (clearBlocks && level.isLoaded(pos)) {
            BlockState s = level.getBlockState(pos);
            if (s.is(Blocks.HAY_BLOCK)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos p = pos.offset(dx, 0, dz);
                    if (level.getBlockState(p).is(Blocks.OAK_LEAVES) || level.getBlockState(p).is(Blocks.DEAD_BUSH)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    // ---- Lumenhoof temporary flowers ----

    public void addTempFlower(BlockPos pos, long expireTick) {
        tempFlowers.put(pos.asLong(), expireTick);
        setDirty();
    }

    // ---- Periodic tick ----

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        boolean changed = false;

        if (!nests.isEmpty()) {
            List<BlockPos> expiredNests = new ArrayList<>();
            for (Nest nest : nests.values()) {
                if (now - nest.createdTick >= MythRules.SNATCHWING_NEST_DECAY_TICKS && level.isLoaded(nest.pos)) {
                    expiredNests.add(nest.pos);
                }
            }
            for (BlockPos pos : expiredNests) {
                destroyNest(level, pos, true);
                changed = true;
            }
        }

        if (!tempFlowers.isEmpty()) {
            Iterator<Map.Entry<Long, Long>> it = tempFlowers.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Long, Long> e = it.next();
                if (now >= e.getValue()) {
                    BlockPos pos = BlockPos.of(e.getKey());
                    if (level.isLoaded(pos)) {
                        BlockState s = level.getBlockState(pos);
                        if (s.is(net.minecraft.tags.BlockTags.SMALL_FLOWERS)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        }
                        it.remove();
                        changed = true;
                    }
                }
            }
        }

        if (changed) setDirty();
    }

    private static int dropItems(ServerLevel level, BlockPos pos, List<ItemStack> items) {
        int count = 0;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                ItemEntity ie = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, stack.copy());
                ie.setDefaultPickUpDelay();
                level.addFreshEntity(ie);
                count++;
            }
        }
        return count;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag nestList = new ListTag();
        for (Nest nest : nests.values()) {
            CompoundTag nt = new CompoundTag();
            nt.putInt("x", nest.pos.getX());
            nt.putInt("y", nest.pos.getY());
            nt.putInt("z", nest.pos.getZ());
            nt.putLong("t", nest.createdTick);
            ListTag itemList = new ListTag();
            for (ItemStack stack : nest.items) {
                if (!stack.isEmpty()) {
                    itemList.add(stack.save(registries));
                }
            }
            nt.put("items", itemList);
            nestList.add(nt);
        }
        tag.put("Nests", nestList);

        ListTag flowerList = new ListTag();
        for (Map.Entry<Long, Long> e : tempFlowers.entrySet()) {
            CompoundTag ft = new CompoundTag();
            ft.putLong("p", e.getKey());
            ft.putLong("e", e.getValue());
            flowerList.add(ft);
        }
        tag.put("Flowers", flowerList);
        return tag;
    }

    private static MythWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        MythWorldData data = new MythWorldData();
        ListTag nestList = tag.getList("Nests", Tag.TAG_COMPOUND);
        for (int i = 0; i < nestList.size(); i++) {
            CompoundTag nt = nestList.getCompound(i);
            BlockPos pos = new BlockPos(nt.getInt("x"), nt.getInt("y"), nt.getInt("z"));
            Nest nest = new Nest(pos, nt.getLong("t"));
            ListTag itemList = nt.getList("items", Tag.TAG_COMPOUND);
            for (int j = 0; j < itemList.size(); j++) {
                ItemStack.parse(registries, itemList.getCompound(j)).ifPresent(nest.items::add);
            }
            data.nests.put(pos.asLong(), nest);
        }
        ListTag flowerList = tag.getList("Flowers", Tag.TAG_COMPOUND);
        for (int i = 0; i < flowerList.size(); i++) {
            CompoundTag ft = flowerList.getCompound(i);
            data.tempFlowers.put(ft.getLong("p"), ft.getLong("e"));
        }
        return data;
    }
}
