package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.association.HunterRank;
import com.projectzero.association.QuestTemplate;
import net.minecraft.resources.ResourceLocation;

/**
 * Single art/UV registry for pinned notices on {@link BountyBoardRenderer} and held slips in
 * {@link BountySlipView}.
 * TODO(claude-art): notice sprites per quest type, pin textures, slip paper face, header/rank badge,
 * stamp mark, and target sketches under {@code textures/gui/bounty/<target_path>.png}.
 */
public final class BountyBoardArt {
    private BountyBoardArt() {}

    /** 16x16 atlas containing 6x6 notice sprites at (1,1), (9,1), (1,9), (9,9). */
    public static final ResourceLocation NOTICE_ATLAS =
            ProjectZero.id("textures/block/bounty_notice_paper.png");

    /** Solid tintable texture for placeholder pins, rank pips, and paper backing. */
    public static final ResourceLocation SOLID_WHITE =
            ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");

    /** Optional per-target sketch folder: {@code textures/gui/bounty/<target_path>.png}. */
    public static ResourceLocation targetSketch(String targetPath) {
        return ProjectZero.id("textures/gui/bounty/" + targetPath + ".png");
    }

    /** Returns {@code [u0, v0, u1, v1]} in normalized 0..1 UVs inside {@link #NOTICE_ATLAS}. */
    public static float[] noticeUv(QuestTemplate.Type type) {
        int px, py;
        if (type == null) {
            px = 9; py = 9;
        } else {
            switch (type) {
                case HUNT -> { px = 1; py = 1; }
                case GATE_CLEAR -> { px = 9; py = 1; }
                case DELIVER -> { px = 1; py = 9; }
                default -> { px = 9; py = 9; }
            }
        }
        return new float[]{px / 16.0F, py / 16.0F, (px + 6) / 16.0F, (py + 6) / 16.0F};
    }

    /** ARGB pin colors cycled by {@code PinnedNotice#pinColor()}. */
    public static final int[] PIN_COLORS = {
            0xFFD9483F, // crimson
            0xFF3FD0FF, // system cyan
            0xFFFFD34D, // gold
            0xFF4F9A52  // hunter green
    };

    public static int pinColor(int index) {
        return PIN_COLORS[Math.floorMod(index, PIN_COLORS.length)];
    }

    public static int rankColor(HunterRank rank) {
        if (rank == null) return 0xFF9AA4AE;
        return switch (rank) {
            case E -> 0xFF9AA4AE;
            case D -> 0xFF4FB862;
            case C -> 0xFF3F8FE0;
            case B -> 0xFFA35EE0;
            case A -> 0xFFD9483F;
            case S -> 0xFFFFD34D;
        };
    }
}
