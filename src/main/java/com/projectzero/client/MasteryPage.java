package com.projectzero.client;

import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.mastery.WeaponMasteryRank;
import com.projectzero.combat.mastery.WeaponMasteryService;
import com.projectzero.combat.moves.MoveDef;
import com.projectzero.combat.moves.MoveSet;
import com.projectzero.combat.moves.MoveSetLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The status window's mastery page: every kind of weapon, how well you know it, and what each rank unlocks (§26a). */
final class MasteryPage {
    private MasteryPage() {}

    private static final int X = 12, TOP = 30, COL_W = 171, COL_GAP = 6, ROW_H = 20, ROW_GAP = 2, BOTTOM = 218;
    private static final int[] RANK_COLOR = {0xFF8090A0, 0xFF7FE8FF, 0xFFFFD34D};

    private static final List<WeaponClass> FAMILIES = Arrays.stream(WeaponClass.values())
            .filter(wc -> wc.family() == wc && WeaponMasteryService.hasMastery(wc)).toList();

    static List<FormattedCharSequence> render(GuiGraphics g, Font font, double mx, double my) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return null;
        WeaponClass held = heldFamily(player);
        List<FormattedCharSequence> tip = null;
        int rows = (FAMILIES.size() + 1) / 2;
        for (int i = 0; i < FAMILIES.size(); i++) {
            WeaponClass wc = FAMILIES.get(i);
            int x = X + i / rows * (COL_W + COL_GAP), y = TOP + i % rows * (ROW_H + ROW_GAP);
            boolean hover = mx >= x && mx < x + COL_W && my >= y && my < y + ROW_H;
            int practice = WeaponMasteryService.practice(player, wc);
            WeaponMasteryRank rank = WeaponMasteryRank.of(practice);
            int color = RANK_COLOR[rank.ordinal()];

            g.fill(x, y, x + COL_W, y + ROW_H, hover ? 0xFF102236 : 0xF0060C16);
            g.renderOutline(x, y, COL_W, ROW_H, held == wc ? 0xFFFFFFFF : hover ? 0xFF3FD0FF : 0xFF1F5A78);
            g.drawString(font, WeaponMasteryService.familyName(wc), x + 5, y + 3, 0xFFFFFFFF, false);
            String name = rank.displayName;
            g.drawString(font, name, x + COL_W - 5 - font.width(name), y + 3, color, false);
            // Practice to the next rank; a Master's bar is the art gauge instead.
            float frac = rank == WeaponMasteryRank.MASTER ? WeaponMasteryService.art(player, wc) / (float) WeaponMasteryService.ART_FULL
                    : WeaponMasteryRank.percent(practice) / 100F;
            g.fill(x + 5, y + 14, x + COL_W - 5, y + 16, 0xFF1A2A3A);
            g.fill(x + 5, y + 14, x + 5 + Math.round((COL_W - 10) * frac), y + 16, color);
            if (hover) tip = unlocks(font, wc, practice, rank);
        }
        Component hint = Component.translatable("screen.projectzero.mastery.hint");
        g.drawCenteredString(font, hint, StatusScreen.W / 2, BOTTOM - 9, 0xFF8090A0);
        return tip;
    }

    private static WeaponClass heldFamily(Player player) {
        WeaponClass wc = com.projectzero.combat.WeaponClassRules.forPlayer(player);
        return wc == null ? null : wc.family();
    }

    private static List<FormattedCharSequence> unlocks(Font font, WeaponClass wc, int practice, WeaponMasteryRank rank) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(WeaponMasteryService.familyName(wc)).withStyle(ChatFormatting.AQUA));
        if (rank != WeaponMasteryRank.MASTER) {
            lines.add(Component.translatable("screen.projectzero.mastery.progress", WeaponMasteryRank.percent(practice),
                    WeaponMasteryRank.values()[rank.ordinal() + 1].displayName).withStyle(ChatFormatting.GRAY));
        }
        boolean adept = rank != WeaponMasteryRank.NOVICE, master = rank == WeaponMasteryRank.MASTER;
        lines.add(Component.literal(WeaponMasteryRank.ADEPT.displayName).withStyle(adept ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        for (String what : new String[] {"finisher", "feint", "slip"}) lines.add(unlock(what, adept));
        lines.add(Component.literal(WeaponMasteryRank.MASTER.displayName).withStyle(master ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        lines.add(unlock("last_finisher", master));
        MoveSet set = MoveSetLoader.clientSet(wc);
        MoveDef art = set.get(set.artMove());
        if (art != null) lines.add(unlock("art", master, WeaponMasteryService.artName(art.pose())));
        List<FormattedCharSequence> out = new ArrayList<>();
        for (Component line : lines) out.addAll(font.split(line, 210));
        return out;
    }

    private static Component unlock(String what, boolean have, Object... args) {
        return Component.literal(have ? " \u2714 " : " \u2022 ").append(Component.translatable("screen.projectzero.mastery." + what, args))
                .withStyle(have ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY);
    }
}
