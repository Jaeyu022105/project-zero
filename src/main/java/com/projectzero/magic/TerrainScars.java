package com.projectzero.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Terrain scars left by ultimates (MAGIC-COMBAT-PLAN §6n, §9g): craters, scorch and frost that
 * heal on their own. Each scarred block keeps its original state in saved data and is put back
 * after 30-60 s (or at once when the server stops), only if nobody changed it meanwhile. At most
 * {@link MagicRules#SCAR_CAP} blocks per ultimate; protected zones and spawn protection get none.
 */
public final class TerrainScars extends SavedData {
    private static final String NAME = "projectzero_terrain_scars";

    private static final class Scar {
        final BlockState original;
        final BlockState placed;
        final long restoreAt;

        Scar(BlockState original, BlockState placed, long restoreAt) {
            this.original = original;
            this.placed = placed;
            this.restoreAt = restoreAt;
        }
    }

    private final Map<BlockPos, Scar> scars = new HashMap<>();

    public static TerrainScars get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(TerrainScars::new, TerrainScars::load, null), NAME);
    }

    /**
     * Scars the given blocks: {@code toScar} maps each current state to its scarred state (or null
     * to skip it). Returns how many blocks changed.
     */
    public static int scar(ServerLevel level, ServerPlayer caster, Iterable<BlockPos> positions,
                           Function<BlockState, BlockState> toScar, int budget) {
        return scar(level, caster, positions, toScar, budget, -1L, null);
    }

    /**
     * As {@link #scar(ServerLevel, ServerPlayer, Iterable, Function, int)}, but heals at {@code restoreAt}
     * (game time; negative = the usual 30-60 s) and adds every changed position to {@code changedOut}.
     */
    public static int scar(ServerLevel level, ServerPlayer caster, Iterable<BlockPos> positions,
                           Function<BlockState, BlockState> toScar, int budget, long restoreAt,
                           @org.jetbrains.annotations.Nullable List<BlockPos> changedOut) {
        TerrainScars data = get(level);
        long now = level.getGameTime();
        int changed = 0;
        for (BlockPos raw : positions) {
            if (changed >= budget) break;
            BlockPos pos = raw.immutable();
            if (data.scars.containsKey(pos)) continue;
            BlockState st = level.getBlockState(pos);
            if (st.isAir() || st.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) continue;
            if (!level.mayInteract(caster, pos)) continue;
            if (com.projectzero.gates.SealedZoneService.isProtected(level, pos, 0)) continue;
            BlockState to = toScar.apply(st);
            if (to == null || to == st) continue;
            long at = restoreAt >= 0 ? restoreAt : now + MagicRules.SCAR_RESTORE_MIN_TICKS
                    + level.getRandom().nextInt(MagicRules.SCAR_RESTORE_MAX_TICKS - MagicRules.SCAR_RESTORE_MIN_TICKS);
            data.scars.put(pos, new Scar(st, to, at));
            level.setBlock(pos, to, Block.UPDATE_CLIENTS);
            if (changedOut != null) changedOut.add(pos);
            changed++;
        }
        if (changed > 0) data.setDirty();
        return changed;
    }

    /** Heals scars whose time has come (every 10 ticks). */
    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 10 != 0) return;
        TerrainScars data = get(level);
        if (data.scars.isEmpty()) return;
        long now = level.getGameTime();
        boolean dirty = false;
        for (Iterator<Map.Entry<BlockPos, Scar>> it = data.scars.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Scar> e = it.next();
            if (e.getValue().restoreAt > now) continue;
            if (!level.isLoaded(e.getKey())) continue;
            // Never heal a block into someone standing in the hole: try again a little later.
            Scar s = e.getValue();
            if (!s.original.isAir() && s.placed.isAir() && !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                    new net.minecraft.world.phys.AABB(e.getKey())).isEmpty()) {
                e.setValue(new Scar(s.original, s.placed, now + 40 + level.getRandom().nextInt(60)));
                dirty = true;
                continue;
            }
            restore(level, e.getKey(), s);
            it.remove();
            dirty = true;
        }
        if (dirty) data.setDirty();
    }

    /** Brings these scars' healing forward: each heals at a random time within the next {@code spreadTicks}. */
    public static void healSoon(ServerLevel level, Iterable<BlockPos> positions, int spreadTicks) {
        TerrainScars data = get(level);
        long now = level.getGameTime();
        boolean dirty = false;
        for (BlockPos pos : positions) {
            Scar s = data.scars.get(pos);
            if (s == null) continue;
            long at = now + 1 + level.getRandom().nextInt(Math.max(1, spreadTicks));
            if (at < s.restoreAt) {
                data.scars.put(pos, new Scar(s.original, s.placed, at));
                dirty = true;
            }
        }
        if (dirty) data.setDirty();
    }

    /** Puts every scar back at once (server stopping). */
    public static void restoreAll(ServerLevel level) {
        TerrainScars data = get(level);
        if (data.scars.isEmpty()) return;
        for (Map.Entry<BlockPos, Scar> e : data.scars.entrySet()) restore(level, e.getKey(), e.getValue());
        data.scars.clear();
        data.setDirty();
    }

    private static void restore(ServerLevel level, BlockPos pos, Scar s) {
        // Only if the block is still our scar: a player who mined or built there keeps their change.
        if (level.getBlockState(pos) == s.placed) level.setBlock(pos, s.original, Block.UPDATE_ALL);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<BlockPos, Scar> e : scars.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("Pos", e.getKey().asLong());
            t.put("Original", NbtUtils.writeBlockState(e.getValue().original));
            t.put("Placed", NbtUtils.writeBlockState(e.getValue().placed));
            t.putLong("At", e.getValue().restoreAt);
            list.add(t);
        }
        tag.put("Scars", list);
        return tag;
    }

    public static TerrainScars load(CompoundTag tag, HolderLookup.Provider registries) {
        TerrainScars data = new TerrainScars();
        HolderGetter<Block> blocks = registries.lookupOrThrow(Registries.BLOCK);
        ListTag list = tag.getList("Scars", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            data.scars.put(BlockPos.of(t.getLong("Pos")), new Scar(NbtUtils.readBlockState(blocks, t.getCompound("Original")),
                    NbtUtils.readBlockState(blocks, t.getCompound("Placed")), t.getLong("At")));
        }
        return data;
    }

    /** The top solid block in a disc, for scorch and frost rings. */
    public static List<BlockPos> surfaceDisc(ServerLevel level, BlockPos center, double radius) {
        List<BlockPos> out = new ArrayList<>();
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                int x = center.getX() + dx, z = center.getZ() + dz;
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                if (Math.abs(y - center.getY()) > 6) continue;
                out.add(new BlockPos(x, y, z));
            }
        }
        return out;
    }
}
