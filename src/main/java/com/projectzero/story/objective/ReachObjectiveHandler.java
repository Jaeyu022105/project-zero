package com.projectzero.story.objective;

import com.projectzero.association.AssociationDeskBlock;
import com.projectzero.association.building.AssociationSiteData;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryRules;
import com.projectzero.story.StoryStep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * {@code REACH} objective handler: completes when the player enters {@link StoryStep#radius()} of:
 * <ul>
 *   <li>a named place token (e.g. {@code place:association} / {@code projectzero:association}),</li>
 *   <li>a structure tag ({@code #namespace:path}),</li>
 *   <li>a specific structure id ({@code namespace:path}), or</li>
 *   <li>fixed coordinates ({@code x,y,z}).</li>
 * </ul>
 */
public final class ReachObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "REACH";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result checkPassive(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        String target = step.target();
        if (target == null || target.isEmpty()) return Result.UNCHANGED;
        ServerLevel level = player.serverLevel();
        double radius = step.radius();
        double radiusSq = radius * radius;

        // 0. Dynamic story marker "marker:<id>" (e.g. marker:act3_wardens_camp in Act III Part 2)
        if (target.startsWith("marker:")) {
            String markerId = target.substring("marker:".length());
            BlockPos markerPos = com.projectzero.story.Act3RedGateController.resolveMarker(player, markerId);
            if (markerPos != null && markerPos.distToCenterSqr(player.position()) <= radiusSq) {
                state.setProgress(1);
                return Result.COMPLETED;
            }
            return Result.UNCHANGED;
        }

        // 1. Named place: Hunter Association building, Frontier Town, Shed, or Awakening Stone
        if ("place:association".equalsIgnoreCase(target) || "projectzero:association".equalsIgnoreCase(target)) {
            if (isNearAssociation(player, level, radius)) {
                state.setProgress(1);
                return Result.COMPLETED;
            }
            return Result.UNCHANGED;
        }
        if ("place:town".equalsIgnoreCase(target)) {
            for (var town : com.projectzero.worldgen.town.TownSavedData.get(level).all()) {
                double townR = Math.max(radius, Math.max(town.radius() + 8.0, com.projectzero.worldgen.town.TownRules.TOWN_RADIUS + 4.0));
                if (town.center().distToCenterSqr(player.position()) <= townR * townR) {
                    state.setProgress(1);
                    return Result.COMPLETED;
                }
            }
            return Result.UNCHANGED;
        }
        if ("place:shed".equalsIgnoreCase(target)) {
            BlockPos shed = playerShedSpot(player, level);
            if (shed != null && shed.distToCenterSqr(player.position()) <= radiusSq) {
                state.setProgress(1);
                return Result.COMPLETED;
            }
            return Result.UNCHANGED;
        }
        if ("place:awakening_stone".equalsIgnoreCase(target)) {
            if (isNearAwakeningStone(player, level, radius)) {
                state.setProgress(1);
                return Result.COMPLETED;
            }
            return Result.UNCHANGED;
        }

        // 2. Explicit coordinates "x,y,z"
        BlockPos fixed = parseCoords(target);
        if (fixed != null) {
            if (player.blockPosition().distSqr(fixed) <= radiusSq) {
                state.setProgress(1);
                return Result.COMPLETED;
            }
            return Result.UNCHANGED;
        }

        // 3. Structure tag "#ns:path"
        if (target.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(target.substring(1));
            if (tagId != null) {
                TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, tagId);
                Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
                for (Holder<Structure> holder : reg.getTagOrEmpty(tag)) {
                    if (level.structureManager().getStructureWithPieceAt(player.blockPosition(), holder.value()).isValid()) {
                        state.setProgress(1);
                        return Result.COMPLETED;
                    }
                }
                BlockPos nearest = level.findNearestMapStructure(tag, player.blockPosition(),
                        Math.max(2, (int) Math.ceil(radius / 16.0) + 1), false);
                if (nearest != null) {
                    double dx = player.getX() - (nearest.getX() + 0.5);
                    double dz = player.getZ() - (nearest.getZ() + 0.5);
                    if (dx * dx + dz * dz <= radiusSq) {
                        state.setProgress(1);
                        return Result.COMPLETED;
                    }
                }
            }
            return Result.UNCHANGED;
        }

        // 4. Direct structure id "ns:path" (also handles floor towers such as projectzero:thornkeep).
        ResourceLocation structId = ResourceLocation.tryParse(target);
        if (structId != null) {
            String path = structId.getPath();
            if (com.projectzero.towers.TowerRegistry.get(path) != null) {
                var tData = com.projectzero.towers.TowerSavedData.get(level);
                // Retroactive: if player already climbed any floor of this tower before Act III started, arrive immediately.
                if (tData.highestPlayerClearedFloor(player.getUUID(), path) >= 1) {
                    state.setProgress(1);
                    return Result.COMPLETED;
                }
                for (var inst : tData.instancesOf(path)) {
                    if (!inst.dimension.equals(level.dimension().location())) continue;
                    double dx = player.getX() - (inst.origin.getX() + 0.5);
                    double dz = player.getZ() - (inst.origin.getZ() + 0.5);
                    if (dx * dx + dz * dz <= radiusSq) {
                        state.setProgress(1);
                        return Result.COMPLETED;
                    }
                }
            }
            Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            Structure structure = reg.get(ResourceKey.create(Registries.STRUCTURE, structId));
            if (structure != null
                    && level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure).isValid()) {
                state.setProgress(1);
                return Result.COMPLETED;
            }
        }
        return Result.UNCHANGED;
    }

    @Override
    public @Nullable BlockPos findMarker(ServerPlayer player, StoryAct act, StoryStep step) {
        String target = step.target();
        if (target == null || target.isEmpty()) return null;
        ServerLevel level = player.serverLevel();

        if (target.startsWith("marker:")) {
            return com.projectzero.story.Act3RedGateController.resolveMarker(player, target.substring("marker:".length()));
        }

        if ("place:association".equalsIgnoreCase(target) || "projectzero:association".equalsIgnoreCase(target)) {
            BlockPos saved = AssociationSiteData.get(level).nearest(player.blockPosition());
            if (saved != null) return saved;
            AABB box = player.getBoundingBox().inflate(StoryRules.TALK_MARKER_SEARCH_RADIUS);
            List<AssociationStaffEntity> staff = level.getEntitiesOfClass(AssociationStaffEntity.class, box);
            return staff.stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                    .map(e -> e.blockPosition().immutable())
                    .orElse(null);
        }
        if ("place:town".equalsIgnoreCase(target) || "place:awakening_stone".equalsIgnoreCase(target)) {
            var nearest = com.projectzero.worldgen.town.TownSavedData.get(level).findNearest(player.blockPosition());
            return nearest != null ? nearest.center() : null;
        }
        if ("place:shed".equalsIgnoreCase(target)) {
            return playerShedSpot(player, level);
        }

        BlockPos fixed = parseCoords(target);
        if (fixed != null) return fixed;

        if (target.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(target.substring(1));
            if (tagId != null) {
                TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, tagId);
                return level.findNearestMapStructure(tag, player.blockPosition(), StoryRules.STRUCTURE_SEARCH_CHUNKS, false);
            }
        }
        ResourceLocation directId = ResourceLocation.tryParse(target);
        if (directId != null && com.projectzero.towers.TowerRegistry.get(directId.getPath()) != null) {
            return com.projectzero.towers.TowerSavedData.get(level).findNearestBuiltOrPending(
                    level.dimension().location(), player.blockPosition(), directId.getPath());
        }
        return null;
    }

    private static boolean isNearAssociation(ServerPlayer player, ServerLevel level, double radius) {
        double radiusSq = radius * radius;
        // 1. Saved Association building centers (built via /pz association build or Charter)
        for (BlockPos site : AssociationSiteData.get(level).sites()) {
            if (site.distToCenterSqr(player.position()) <= radiusSq) return true;
        }
        // 2. Nearby Association staff NPC
        double staffR = Math.max(radius, StoryRules.ASSOCIATION_STAFF_REACH_RADIUS);
        List<AssociationStaffEntity> staff = level.getEntitiesOfClass(
                AssociationStaffEntity.class, player.getBoundingBox().inflate(staffR));
        for (AssociationStaffEntity npc : staff) {
            if (npc.isAlive() && npc.distanceToSqr(player) <= staffR * staffR) return true;
        }
        // 3. Fallback: hand-placed AssociationDeskBlock nearby
        int scan = Math.min(StoryRules.ASSOCIATION_DESK_SCAN_RADIUS, Math.max(4, (int) Math.ceil(radius)));
        BlockPos origin = player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -scan; dx <= scan; dx += 2) {
                for (int dz = -scan; dz <= scan; dz += 2) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (level.isLoaded(cursor) && level.getBlockState(cursor).getBlock() instanceof AssociationDeskBlock) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static @Nullable BlockPos playerShedSpot(ServerPlayer player, ServerLevel level) {
        var data = com.projectzero.worldgen.town.TownSavedData.get(level);
        var assigned = data.shedFor(player.getUUID());
        if (assigned != null) return assigned.shedPos();
        var nearest = data.findNearest(player.blockPosition());
        if (nearest != null && !nearest.shedSpots().isEmpty()) {
            return nearest.shedSpots().get(0);
        }
        return null;
    }

    private static boolean isNearAwakeningStone(ServerPlayer player, ServerLevel level, double radius) {
        double rSq = radius * radius;
        var nearest = com.projectzero.worldgen.town.TownSavedData.get(level).findNearest(player.blockPosition());
        if (nearest != null) {
            // Plaza formation is centered at town.center().above(); check horizontal distance generously for crystal foot.
            double dx = player.getX() - (nearest.center().getX() + 0.5);
            double dz = player.getZ() - (nearest.center().getZ() + 0.5);
            double dy = Math.abs(player.getY() - (nearest.center().getY() + 1.0));
            if (dx * dx + dz * dz <= (radius + 2.5) * (radius + 2.5) && dy <= 6.0) {
                return true;
            }
        }
        // Fallback: any Awakening Stone crystal block within reach (works even with frontierStart off).
        int scan = Math.min(8, Math.max(3, (int) Math.ceil(radius)));
        BlockPos origin = player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy <= 4; dy++) {
            for (int dx = -scan; dx <= scan; dx++) {
                for (int dz = -scan; dz <= scan; dz++) {
                    if (dx * dx + dz * dz > rSq + 2.0) continue;
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (level.isLoaded(cursor)) {
                        var st = level.getBlockState(cursor);
                        if (st.is(com.projectzero.registry.ModBlocks.AWAKENING_CRYSTAL.get())
                                || st.is(com.projectzero.registry.ModBlocks.AWAKENING_CORE.get())
                                || st.is(com.projectzero.registry.ModBlocks.AWAKENING_CRYSTAL_DEEP.get())) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static @Nullable BlockPos parseCoords(String raw) {
        String[] parts = raw.split(",");
        if (parts.length != 3) return null;
        try {
            int x = Integer.parseInt(parts[0].trim());
            int y = Integer.parseInt(parts[1].trim());
            int z = Integer.parseInt(parts[2].trim());
            return new BlockPos(x, y, z);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
