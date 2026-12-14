package com.projectzero.guide;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One chapter of The Hunter's Road guide book (DESIGN-DOCUMENT.md §27).
 */
public record GuideChapter(
        String id,
        int order,
        String numeral,
        int icon,
        boolean planned,
        String titleKey,
        String bandKey,
        String introKey,
        List<GuideCriterion> unlockAny,
        GuideReward sealReward,
        List<GuideEntry> entries
) {
    public GuideChapter {
        unlockAny = unlockAny == null ? List.of() : List.copyOf(unlockAny);
        sealReward = sealReward == null ? GuideReward.EMPTY : sealReward;
        entries = entries == null ? List.of() : List.copyOf(entries);
    }

    /** True when the chapter is playable and unlocked for {@code player}. Planned chapters are never open. */
    public boolean isOpenFor(ServerPlayer player) {
        if (planned) return false;
        if (unlockAny.isEmpty()) return true;
        for (GuideCriterion c : unlockAny) {
            if (c.met(player)) return true;
        }
        return false;
    }

    /** Entries visible and counted toward the chapter seal given whether {@code projectzero:mainStory} is on. */
    public List<GuideEntry> visibleEntries(boolean storyEnabled) {
        List<GuideEntry> out = new ArrayList<>(entries.size());
        for (GuideEntry e : entries) {
            if (!storyEnabled && e.criterion().storyOnly()) continue;
            out.add(e);
        }
        return out;
    }

    /**
     * Entries that can complete for this player (visible and non-planned). Secret entries are
     * included here so they still get recorded, but they are bonus entries: see {@link #sealEntries}.
     */
    public List<GuideEntry> countedEntries(boolean storyEnabled) {
        List<GuideEntry> out = new ArrayList<>(entries.size());
        for (GuideEntry e : entries) {
            if (e.planned()) continue;
            if (!storyEnabled && e.criterion().storyOnly()) continue;
            out.add(e);
        }
        return out;
    }

    /**
     * Entries the chapter seal waits on: counted entries minus secret ones. Secret entries are
     * optional story outcomes (saving both party members, being judged in the Court) that a player
     * can miss for good, so they must never lock the seal (Claude review 2026-12-14).
     */
    public List<GuideEntry> sealEntries(boolean storyEnabled) {
        List<GuideEntry> out = new ArrayList<>(entries.size());
        for (GuideEntry e : countedEntries(storyEnabled)) {
            if (!e.secret()) out.add(e);
        }
        return out;
    }

    public @Nullable GuideEntry entry(String entryId) {
        for (GuideEntry e : entries) {
            if (e.id().equals(entryId)) return e;
        }
        return null;
    }
}
