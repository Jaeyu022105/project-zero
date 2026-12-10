package com.projectzero.story.objective;

import com.projectzero.association.HunterRank;
import com.projectzero.association.building.AssociationSiteData;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * {@code COMPLETE_BOUNTY} objective handler: counts Association bounties claimed at a quest clerk
 * with rank at least {@link StoryStep#target()} (optional, defaults to {@code E}).
 */
public final class CompleteBountyObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "COMPLETE_BOUNTY";
    public static final String PERSISTENT_BOUNTY_TAG = "projectzero:bounties_claimed";

    @Override
    public String id() {
        return ID;
    }

    /** Records a claimed Association bounty on the player's persistent NBT for retroactive checks. */
    public static void recordClaimedBounty(ServerPlayer player, HunterRank bountyRank) {
        var tag = player.getPersistentData().getCompound(PERSISTENT_BOUNTY_TAG);
        for (HunterRank r : HunterRank.values()) {
            if (bountyRank.ordinal() >= r.ordinal()) {
                String key = r.name();
                tag.putInt(key, tag.getInt(key) + 1);
            }
        }
        player.getPersistentData().put(PERSISTENT_BOUNTY_TAG, tag);
    }

    public static int claimedAtLeast(ServerPlayer player, HunterRank minRank) {
        return player.getPersistentData().getCompound(PERSISTENT_BOUNTY_TAG).getInt(minRank.name());
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        HunterRank min = parseMinRank(step.target());
        int prior = claimedAtLeast(player, min);
        if (prior >= step.count()) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        if (prior > state.progress()) {
            state.setProgress(prior);
            return Result.PROGRESSED;
        }
        return Result.UNCHANGED;
    }

    @Override
    public Result onBountyComplete(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, HunterRank bountyRank) {
        HunterRank min = parseMinRank(step.target());
        if (bountyRank.ordinal() < min.ordinal()) return Result.UNCHANGED;
        state.advanceProgress(1);
        return state.progress() >= step.count() ? Result.COMPLETED : Result.PROGRESSED;
    }

    @Override
    public @Nullable BlockPos findMarker(ServerPlayer player, StoryAct act, StoryStep step) {
        return AssociationSiteData.get(player.serverLevel()).nearest(player.blockPosition());
    }

    private static HunterRank parseMinRank(String raw) {
        if (raw == null || raw.isBlank()) return HunterRank.E;
        try {
            return HunterRank.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return HunterRank.E;
        }
    }
}
