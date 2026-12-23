package com.projectzero.client;

import com.projectzero.network.SyncNotesPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hunter's Notes bestiary, opened via {@code /pz notes}. Lists every creature the player has studied
 * (5 kills) as a card: a kind badge, the name, and WEAK / RESIST / IMMUNE chips. Hovering a card
 * shows the full lists in plain words.
 */
public class HuntersNotesScreen extends Screen {
    private static final int W = 340;
    private static final int H = 222;
    private static final int LIST_Y = 44;
    private static final int CARD_H = 30;
    private static final int CARD_GAP = 3;
    private static final int VISIBLE = 5;

    private static final int WEAK_COLOR = SystemUi.GOOD;
    private static final int RESIST_COLOR = 0xFFFF9A5A;
    private static final int IMMUNE_COLOR = 0xFFA0AAB8;

    private int scrollOffset = 0;

    protected HuntersNotesScreen() {
        super(Component.translatable("screen.projectzero.hunters_notes"));
    }

    public static void open() {
        com.projectzero.client.menu.FloatingPanel.show(new HuntersNotesScreen(), W, H);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, ClientNotesCache.entries().size() - VISIBLE);
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(scrollY)));
        return true;
    }

    /** Floating in the world, the window needs no dimmed and blurred background. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!com.projectzero.client.menu.FloatingPanel.painting()) super.renderBackground(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int left = (this.width - W) / 2;
        int top = (this.height - H) / 2;

        SystemUi.window(g, font, left, top, W, H, this.title.getString());

        List<SyncNotesPacket.Entry> entries = ClientNotesCache.entries();
        g.drawString(font, "STUDIED", left + 14, top + 31, SystemUi.LABEL, false);
        g.drawString(font, String.valueOf(entries.size()), left + 14 + font.width("STUDIED") + 5, top + 31,
                SystemUi.VALUE, false);
        String legend = "WEAK  RESIST  IMMUNE";
        int lx = left + W - 14 - font.width(legend);
        g.drawString(font, "WEAK", lx, top + 31, WEAK_COLOR, false);
        g.drawString(font, "RESIST", lx + font.width("WEAK  "), top + 31, RESIST_COLOR, false);
        g.drawString(font, "IMMUNE", lx + font.width("WEAK  RESIST  "), top + 31, IMMUNE_COLOR, false);

        if (entries.isEmpty()) {
            int cy = top + H / 2;
            SystemUi.inset(g, left + 40, cy - 20, W - 80, 40);
            List<FormattedCharSequence> lines = font.split(
                    Component.translatable("screen.projectzero.hunters_notes.empty"), W - 100);
            int y = cy - lines.size() * 5;
            for (FormattedCharSequence line : lines) {
                g.drawCenteredString(font, line, left + W / 2, y, SystemUi.MUTED);
                y += 10;
            }
            return;
        }

        int maxScroll = Math.max(0, entries.size() - VISIBLE);
        scrollOffset = Math.min(scrollOffset, maxScroll);
        int cardX = left + 12;
        int cardW = W - 30;
        List<Component> tooltip = null;

        int end = Math.min(entries.size(), scrollOffset + VISIBLE);
        for (int i = scrollOffset; i < end; i++) {
            SyncNotesPacket.Entry e = entries.get(i);
            int y = top + LIST_Y + (i - scrollOffset) * (CARD_H + CARD_GAP);
            boolean hover = SystemUi.over(mouseX, mouseY, cardX, y, cardW, CARD_H);
            SystemUi.row(g, cardX, y, cardW, CARD_H, hover, false);

            // Kind badge.
            int kindColor = kindColor(e.kind());
            int bx = cardX + 6, by = y + 4;
            g.fill(bx, by, bx + 22, by + 22, SystemUi.PANEL_DEEP);
            g.renderOutline(bx, by, 22, 22, kindColor);
            g.fill(bx + 1, by + 1, bx + 21, by + 3, (0x60 << 24) | (kindColor & 0xFFFFFF));
            String abbr = e.kind().length() >= 2 ? e.kind().substring(0, 2).toUpperCase(Locale.ROOT) : e.kind();
            g.drawCenteredString(font, abbr, bx + 11, by + 8, kindColor);

            // Name and kind.
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(e.entityId());
            String mobName = type != null ? type.getDescription().getString() : e.entityId().getPath();
            int tx = bx + 28;
            g.drawString(font, mobName, tx, y + 5, SystemUi.VALUE, false);
            String kindCaps = e.kind().toUpperCase(Locale.ROOT);
            g.drawString(font, kindCaps, cardX + cardW - 6 - font.width(kindCaps), y + 5, kindColor, false);

            // Affinity chips, flowed in one line and clipped at the card edge.
            int cx = tx;
            int cy = y + 17;
            int limit = cardX + cardW - 6;
            boolean clipped = false;
            for (String s : e.weak()) { int[] r = flow(g, cx, cy, s, WEAK_COLOR, limit); cx = r[0]; clipped |= r[1] == 1; }
            for (String s : e.resist()) { int[] r = flow(g, cx, cy, s, RESIST_COLOR, limit); cx = r[0]; clipped |= r[1] == 1; }
            for (String s : e.immune()) { int[] r = flow(g, cx, cy, s, IMMUNE_COLOR, limit); cx = r[0]; clipped |= r[1] == 1; }
            if (e.weak().isEmpty() && e.resist().isEmpty() && e.immune().isEmpty()) {
                g.drawString(font, "No known affinities", cx, cy + 1, SystemUi.MUTED, false);
            } else if (clipped) {
                g.drawString(font, "...", limit - font.width("..."), cy + 1, SystemUi.MUTED, false);
            }

            if (hover) tooltip = tooltipFor(mobName, e);
        }

        SystemUi.scrollbar(g, left + W - 13, top + LIST_Y, VISIBLE * (CARD_H + CARD_GAP) - CARD_GAP,
                scrollOffset, VISIBLE, entries.size());

        if (tooltip != null) {
            g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    /** Draws one chip if it fits. Returns {next x, 1 if it did not fit}. */
    private int[] flow(GuiGraphics g, int x, int y, String tag, int color, int limit) {
        String text = tag.toUpperCase(Locale.ROOT);
        int w = font.width(text) + 6;
        if (x + w > limit - font.width("...") - 2) return new int[]{x, 1};
        SystemUi.chip(g, font, x, y, text, color);
        return new int[]{x + w + 3, 0};
    }

    private static List<Component> tooltipFor(String name, SyncNotesPacket.Entry e) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(name).withColor(SystemUi.VALUE));
        lines.add(Component.literal("Kind: " + e.kind()).withColor(kindColor(e.kind())));
        lines.add(Component.literal("Takes extra damage from: " + listOrNone(e.weak())).withColor(WEAK_COLOR));
        lines.add(Component.literal("Takes less damage from: " + listOrNone(e.resist())).withColor(RESIST_COLOR));
        if (!e.immune().isEmpty()) {
            lines.add(Component.literal("Unaffected by: " + String.join(", ", e.immune())).withColor(IMMUNE_COLOR));
        }
        String keyBase = "notes." + e.entityId().getNamespace() + "." + e.entityId().getPath();
        if (net.minecraft.client.resources.language.I18n.exists(keyBase + ".rank")) {
            lines.add(Component.literal("Rank: " + net.minecraft.client.resources.language.I18n.get(keyBase + ".rank"))
                    .withColor(SystemUi.LABEL));
        }
        if (net.minecraft.client.resources.language.I18n.exists(keyBase + ".biome")) {
            lines.add(Component.literal("Habitat: " + net.minecraft.client.resources.language.I18n.get(keyBase + ".biome"))
                    .withColor(SystemUi.LABEL));
        }
        if (net.minecraft.client.resources.language.I18n.exists(keyBase + ".desc")) {
            lines.add(Component.literal(net.minecraft.client.resources.language.I18n.get(keyBase + ".desc"))
                    .withColor(SystemUi.MUTED));
        }
        return lines;
    }

    private static String listOrNone(List<String> list) {
        return list.isEmpty() ? "nothing known" : String.join(", ", list);
    }

    private static int kindColor(String kind) {
        return switch (kind.toUpperCase(Locale.ROOT)) {
            case "UNDEAD" -> 0xFFB8C8A0;
            case "BEAST" -> 0xFFE0A060;
            case "CONSTRUCT" -> 0xFFB0B8C8;
            case "ABYSSAL" -> 0xFFA070FF;
            case "AQUATIC" -> 0xFF50B8FF;
            case "INFERNAL" -> 0xFFFF6A40;
            case "PLANT" -> 0xFF7AD060;
            case "OOZE" -> 0xFF60E0C0;
            case "DRACONIC" -> 0xFFFF5070;
            case "SPIRIT" -> 0xFFD0E8FF;
            case "HUMANOID" -> 0xFFE8D0B0;
            default -> SystemUi.LABEL;
        };
    }
}
