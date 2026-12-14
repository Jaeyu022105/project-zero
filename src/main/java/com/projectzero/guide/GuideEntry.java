package com.projectzero.guide;

/**
 * Single advancement entry inside a {@link GuideChapter} (DESIGN-DOCUMENT.md §27).
 *
 * <p>Lang keys are derived rather than stored:
 * {@code guide.projectzero.entry.<chapter>.<entry>.title}, {@code .text}, and {@code .how}.
 */
public record GuideEntry(
        String id,
        GuideCriterion criterion,
        GuideReward reward,
        boolean secret,
        boolean planned
) {
    public GuideEntry {
        criterion = criterion == null ? GuideCriterion.PLANNED : criterion;
        reward = reward == null ? GuideReward.EMPTY : reward;
        planned = planned || criterion.isPlanned();
    }

    public String fullKey(String chapterId) {
        return chapterId + "/" + id;
    }

    public String titleKey(String chapterId) {
        return "guide.projectzero.entry." + chapterId + "." + id + ".title";
    }

    public String textKey(String chapterId) {
        return "guide.projectzero.entry." + chapterId + "." + id + ".text";
    }

    public String howKey(String chapterId) {
        return "guide.projectzero.entry." + chapterId + "." + id + ".how";
    }
}
