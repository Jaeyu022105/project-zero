package com.projectzero.story.objective;

import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryRules;
import com.projectzero.story.StoryStep;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * {@code TALK_TO} objective handler: advances via {@link com.projectzero.story.StoryDialogueHook}
 * when the player plays the story dialogue branch on any {@link DialogueSpeaker} whose
 * {@link DialogueSpeaker#storyId()} matches {@link StoryStep#target()}.
 */
public final class TalkToObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "TALK_TO";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public @Nullable BlockPos findMarker(ServerPlayer player, StoryAct act, StoryStep step) {
        String target = step.target();
        if (target == null || target.isEmpty()) return null;
        double r = StoryRules.TALK_MARKER_SEARCH_RADIUS;
        AABB box = player.getBoundingBox().inflate(r);
        List<Entity> matches = player.serverLevel().getEntities((Entity) null, box,
                e -> e.isAlive() && e instanceof DialogueSpeaker sp && target.equals(sp.storyId()));
        BlockPos found = matches.stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .map(e -> e.blockPosition().immutable())
                .orElse(null);
        if (found != null) return found;
        if (com.projectzero.story.npc.MentorEntity.STORY_ID.equals(target)) {
            var town = com.projectzero.worldgen.town.TownSavedData.get(player.serverLevel()).findNearest(player.blockPosition());
            if (town != null) return town.mentorCottagePos();
        }
        return null;
    }
}
