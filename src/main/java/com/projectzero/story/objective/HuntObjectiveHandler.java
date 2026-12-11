package com.projectzero.story.objective;

import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * {@code HUNT} objective handler: counts kills matching either an entity type id
 * ({@code minecraft:zombie}) or an entity type tag ({@code #projectzero:gate_monsters}).
 */
public final class HuntObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "HUNT";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        String target = step.target();
        if ("projectzero:briarhold".equals(target)) {
            boolean alreadySlain = com.projectzero.titles.MilestoneTracker.get(player)
                    .killsOf(com.projectzero.ProjectZero.id("briarhold")) >= step.count()
                    || com.projectzero.towers.TowerSavedData.get(player.serverLevel())
                    .hasPlayerClearedFloor(player.getUUID(), "thornkeep", 5);
            if (alreadySlain) {
                state.setProgress(step.count());
                return Result.COMPLETED;
            }
        }
        return Result.UNCHANGED;
    }

    @Override
    public @org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos findMarker(
            ServerPlayer player, StoryAct act, StoryStep step) {
        if ("projectzero:briarhold".equals(step.target())) {
            return com.projectzero.towers.TowerSavedData.get(player.serverLevel())
                    .findNearestBuiltOrPending(player.serverLevel().dimension().location(),
                            player.blockPosition(), "thornkeep");
        }
        return null;
    }

    @Override
    public Result onKill(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, EntityType<?> killedType) {
        String target = step.target();
        if (target == null || target.isEmpty() || killedType == null) return Result.UNCHANGED;

        boolean matches;
        if (target.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(target.substring(1));
            if (tagId == null) return Result.UNCHANGED;
            TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, tagId);
            matches = killedType.builtInRegistryHolder().is(tag);
        } else {
            ResourceLocation entityId = ResourceLocation.tryParse(target);
            ResourceLocation killedId = ForgeRegistries.ENTITY_TYPES.getKey(killedType);
            matches = entityId != null && entityId.equals(killedId);
        }

        if (!matches) return Result.UNCHANGED;
        state.advanceProgress(1);
        return state.progress() >= step.count() ? Result.COMPLETED : Result.PROGRESSED;
    }
}
