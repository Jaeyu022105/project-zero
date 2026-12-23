package com.projectzero.client;

import com.projectzero.guilds.GuildData;
import com.projectzero.network.GuildActionPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenGuildDirectoryPacket;
import com.projectzero.network.SyncGuildPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/**
 * System-styled Guild Directory screen listing every player guild and NPC guild (§26b).
 * Opened from the Association Receptionist ("Guilds") or the GUILD page in StatusScreen.
 * TODO(claude-art): polish guild directory frame ornamentation and NPC guild insignia icons.
 */
public final class GuildDirectoryScreen extends Screen {
    static final int W = 380;
    static final int H = 232;

    private static final int PANEL = 0xE00A1220;
    private static final int PANEL_DEEP = 0xCC060C16;
    private static final int GLOW = 0x553FD0FF;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int BORDER_DIM = 0x803FD0FF;
    private static final int DIVIDER = 0x803FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int HIGHLIGHT = 0xFFFFD34D;

    private static final int ROW_H = 32;
    private static final int VISIBLE_ROWS = 5;

    private final boolean inGuild;
    private final String pendingAppliedTag;
    private final long leaveCooldownTicks;
    private final List<SyncGuildPacket.DirectoryEntry> entries;
    private int scroll = 0;

    public GuildDirectoryScreen(OpenGuildDirectoryPacket pkt) {
        super(Component.literal("Guild Directory"));
        this.inGuild = pkt.inGuild();
        this.pendingAppliedTag = pkt.pendingAppliedTag();
        this.leaveCooldownTicks = pkt.leaveCooldownTicks();
        this.entries = pkt.entries();
    }

    @Override
    public void onClose() {
        if (!com.projectzero.client.menu.FloatingPanel.close(this)) super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!com.projectzero.client.menu.FloatingPanel.painting()) super.renderBackground(g, mouseX, mouseY, partialTick);
        int left = (width - W) / 2;
        int top = (height - H) / 2;
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, left - 3, top - 3, W + 6, H + 6);
        g.fill(left, top, left + W, top + H, PANEL);
        g.renderOutline(left, top, W, H, BORDER);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int left = (width - W) / 2;
        int top = (height - H) / 2;
        int mx = mouseX - left;
        int my = mouseY - top;

        g.pose().pushPose();
        g.pose().translate(left, top, 0);

        g.drawCenteredString(font, "GUILD DIRECTORY", W / 2, 9, LABEL);
        g.fill(10, 22, W - 10, 23, DIVIDER);

        // Close button
        drawButton(g, W - 44, 6, 34, 13, "CLOSE", true, in(mx, my, W - 44, 6, 34, 13));

        // Status subtitle line
        String sub;
        int subColor = MUTED;
        if (inGuild) {
            sub = "You already belong to a guild. Leave your current guild to join another.";
        } else if (leaveCooldownTicks > 0L) {
            long hrs = Math.max(1L, (leaveCooldownTicks + 999L) / 1000L);
            sub = "Leave cooldown active: " + hrs + " in-game hour" + (hrs == 1L ? "" : "s") + " remaining.";
            subColor = HIGHLIGHT;
        } else if (!pendingAppliedTag.isEmpty()) {
            sub = "Pending application to [" + pendingAppliedTag + "].";
            subColor = HIGHLIGHT;
        } else {
            sub = "Sorted by Level, then Members. Select JOIN or APPLY to enlist.";
        }
        g.drawString(font, font.plainSubstrByWidth(sub, W - 24), 12, 27, subColor, false);

        int listX = 10;
        int listY = 40;
        int listW = W - 20;
        int listH = VISIBLE_ROWS * ROW_H + 6;
        g.fill(listX, listY, listX + listW, listY + listH, PANEL_DEEP);
        g.renderOutline(listX, listY, listW, listH, BORDER_DIM);

        if (entries.isEmpty()) {
            g.drawCenteredString(font, "No guilds registered yet.", W / 2, listY + listH / 2 - 4, MUTED);
        } else {
            int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
            scroll = Math.max(0, Math.min(scroll, maxScroll));
            int shown = Math.min(VISIBLE_ROWS, entries.size() - scroll);
            for (int i = 0; i < shown; i++) {
                SyncGuildPacket.DirectoryEntry e = entries.get(scroll + i);
                int ry = listY + 3 + i * ROW_H;
                boolean rowHov = in(mx, my, listX + 3, ry, listW - 6, ROW_H - 2);
                g.fill(listX + 3, ry, listX + listW - 3, ry + ROW_H - 2, rowHov ? 0x263FD0FF : 0x160E2234);
                g.renderOutline(listX + 3, ry, listW - 6, ROW_H - 2, rowHov ? BORDER : 0x403FD0FF);

                // Line 1: [TAG] Name (NPC) · Master · Lv · Members · Best
                String tagStr = "[" + e.tag() + "] ";
                int xCur = listX + 8;
                g.drawString(font, tagStr, xCur, ry + 3, e.npcGuild() ? HIGHLIGHT : LABEL, false);
                xCur += font.width(tagStr);
                String meta = "Lv " + e.level() + " | " + e.members() + "m | Best " + e.highestGateRank()
                        + " | Min " + e.minRank() + " | " + e.recruiting().displayName();
                meta = font.plainSubstrByWidth(meta, 152);
                int metaX = listX + listW - 64 - font.width(meta);
                int nameRoom = metaX - 6 - xCur;
                String namePart = e.name() + (e.npcGuild() && font.width(e.name() + " (NPC)") <= nameRoom ? " (NPC)" : "");
                g.drawString(font, font.plainSubstrByWidth(namePart, nameRoom), xCur, ry + 3, VALUE, false);
                g.drawString(font, meta, metaX, ry + 3, LABEL, false);

                // Line 2: Master + Motto
                String line2 = "Master: " + e.master() + (e.motto().isEmpty() ? "" : " — " + e.motto());
                g.drawString(font, font.plainSubstrByWidth(line2, listW - 76), listX + 8, ry + 16, MUTED, false);

                // Action button on right
                int bx = listX + listW - 56;
                int by = ry + 8;
                boolean closed = e.recruiting() == GuildData.RecruitingStatus.CLOSED;
                boolean alreadyApplied = !pendingAppliedTag.isEmpty() && pendingAppliedTag.equalsIgnoreCase(e.tag());
                boolean canAct = !inGuild && leaveCooldownTicks <= 0L && !closed && pendingAppliedTag.isEmpty();
                String btnText = alreadyApplied ? "PENDING"
                        : (closed ? "CLOSED" : (e.recruiting() == GuildData.RecruitingStatus.OPEN && !e.npcGuild() ? "JOIN" : "APPLY"));
                drawButton(g, bx, by, 48, 14, btnText, canAct, canAct && in(mx, my, bx, by, 48, 14));
            }
        }

        // Scroll footer
        int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
        if (maxScroll > 0) {
            String pg = "Showing " + (scroll + 1) + "-" + Math.min(entries.size(), scroll + VISIBLE_ROWS) + " of " + entries.size() + " (scroll)";
            g.drawCenteredString(font, pg, W / 2, H - 15, MUTED);
        } else {
            g.drawCenteredString(font, entries.size() + " guild" + (entries.size() == 1 ? "" : "s") + " listed", W / 2, H - 15, MUTED);
        }

        g.pose().popPose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int left = (width - W) / 2;
        int top = (height - H) / 2;
        double mx = mouseX - left;
        double my = mouseY - top;

        if (in(mx, my, W - 44, 6, 34, 13)) {
            click();
            onClose();
            return true;
        }

        int listX = 10;
        int listY = 40;
        int listW = W - 20;
        int shown = Math.min(VISIBLE_ROWS, entries.size() - scroll);
        for (int i = 0; i < shown; i++) {
            SyncGuildPacket.DirectoryEntry e = entries.get(scroll + i);
            int ry = listY + 3 + i * ROW_H;
            int bx = listX + listW - 56;
            int by = ry + 8;
            boolean closed = e.recruiting() == GuildData.RecruitingStatus.CLOSED;
            boolean canAct = !inGuild && leaveCooldownTicks <= 0L && !closed && pendingAppliedTag.isEmpty();
            if (canAct && in(mx, my, bx, by, 48, 14)) {
                click();
                ModNetwork.sendToServer(GuildActionPacket.applyOrJoin(e.tag()));
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, int h, String text, boolean enabled, boolean hover) {
        int bg = !enabled ? 0xAA07101A : (hover ? 0x663FD0FF : 0xCC0D2234);
        int bd = !enabled ? 0x503FD0FF : (hover ? VALUE : BORDER);
        g.fill(x, y, x + w, y + h, bg);
        g.renderOutline(x, y, w, h, bd);
        g.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, enabled ? (hover ? VALUE : LABEL) : MUTED);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
