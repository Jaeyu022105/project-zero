package com.projectzero.sect;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Loaded daily-life marker posts per level (quarters, dining hall, training yard, meditation spot), so sect
 * members can find where to sleep, eat, train and meditate without scanning chunks (§22i). Posts register
 * themselves when their chunk loads and drop out when it unloads or the post is broken.
 */
public final class SectPlaces {
    private SectPlaces() {}

    private static final Map<Level, Map<SectRole, Set<BlockPos>>> MARKERS = new WeakHashMap<>();

    static synchronized void add(Level level, SectRole role, BlockPos pos) {
        if (level.isClientSide() || role.spawnsNpc()) return;
        MARKERS.computeIfAbsent(level, l -> new EnumMap<>(SectRole.class))
                .computeIfAbsent(role, r -> new HashSet<>()).add(pos.immutable());
    }

    static synchronized void remove(Level level, SectRole role, BlockPos pos) {
        Map<SectRole, Set<BlockPos>> byRole = MARKERS.get(level);
        if (byRole == null) return;
        Set<BlockPos> set = byRole.get(role);
        if (set != null) set.remove(pos);
    }

    /**
     * Picks a marker of {@code role} within {@code radius} of {@code around}. Several members share the
     * nearest few markers, spread by their UUID, so a dormitory with many bed markers fills evenly.
     */
    public static synchronized @Nullable BlockPos pick(Level level, SectRole role, BlockPos around,
                                                       double radius, UUID who) {
        Map<SectRole, Set<BlockPos>> byRole = MARKERS.get(level);
        if (byRole == null) return null;
        Set<BlockPos> set = byRole.get(role);
        if (set == null || set.isEmpty()) return null;
        double r2 = radius * radius;
        List<BlockPos> near = new ArrayList<>();
        for (BlockPos p : set) {
            if (p.distSqr(around) <= r2) near.add(p);
        }
        if (near.isEmpty()) return null;
        near.sort(Comparator.comparingDouble(p -> p.distSqr(around)));
        return near.get(Math.floorMod(who.hashCode(), near.size()));
    }
}
