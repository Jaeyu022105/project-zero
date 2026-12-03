package com.projectzero.association.board;

import net.minecraft.nbt.CompoundTag;

/**
 * One paper notice pinned at a free position on a {@link BountyBoardBlock} panel.
 * {@code u} runs 0..16 pixels left-to-right as seen by a reader; {@code v} runs 0..16 bottom-to-top.
 */
public record PinnedNotice(
        String questId,
        float u,
        float v,
        float tiltDeg,
        int pinColor,
        String pinnedBy
) {
    public boolean contains(float clickU, float clickV) {
        return Math.abs(clickU - u) <= BountyRules.NOTICE_HALF
                && Math.abs(clickV - v) <= BountyRules.NOTICE_HALF;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Quest", questId);
        tag.putFloat("U", u);
        tag.putFloat("V", v);
        tag.putFloat("Tilt", tiltDeg);
        tag.putInt("Pin", pinColor);
        if (pinnedBy != null && !pinnedBy.isEmpty()) {
            tag.putString("PinnedBy", pinnedBy);
        }
        return tag;
    }

    public static PinnedNotice load(CompoundTag tag) {
        String quest = tag.getString("Quest");
        float u = tag.getFloat("U");
        float v = tag.getFloat("V");
        float tilt = tag.getFloat("Tilt");
        int pin = Math.floorMod(tag.getInt("Pin"), BountyRules.PIN_COLOR_COUNT);
        String by = tag.getString("PinnedBy");
        return new PinnedNotice(quest, u, v, tilt, pin, by);
    }
}
