package com.projectzero.client.story;

import com.projectzero.client.ModKeyBindings;
import com.projectzero.network.SyncStoryPacket;
import com.projectzero.story.StoryRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Main Story System window (DESIGN-DOCUMENT.md §24f).
 *
 * <p>Follows the System palette ({@code system-ui-style}): dark navy panel, cyan border and glow
 * (gold accent when a step uses the rare Weaver voice), showing the current act, its finished steps,
 * and the current objective. Opens from the {@code STORY} button on the Status window or key {@code L}.
 *
 * <p>TODO(claude-art): polish story crest emblem, act header ornaments, and step state icons.
 */
public class StoryScreen extends Screen {
    public static final int W = 316;
    public static final int H = 216;

    private static final int PANEL = 0xE00A1220;
    private static final int PANEL_DEEP = 0xF0060C16;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int BORDER_DIM = 0xFF1F5A78;
    private static final int GLOW = 0x553FD0FF;
    private static final int DIVIDER = 0x803FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int GOLD = StoryRules.STORY_MARKER_ARGB;
    private static final int DONE_GREEN = 0xFF5CE6A0;
    private static final int BAR_BG = 0xFF1A2A3A;

    private float scale = 1F;
    private int left;
    private int top;
    private int scrollOffset = 0;

    public StoryScreen() {
        super(Component.translatable("screen.projectzero.story"));
    }

    @Override
    protected void init() {
        scale = Math.min(1F, Math.min((width - 8F) / W, (height - 8F) / H));
        left = Math.round((width - W * scale) / 2F);
        top = Math.round((height - H * scale) / 2F);
    }

    /** Floating in the world, the window needs no dimmed and blurred background. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!com.projectzero.client.menu.FloatingPanel.painting()) super.renderBackground(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1F);
        renderPanel(g);
        renderContent(g);
        g.pose().popPose();
    }

    private void renderPanel(GuiGraphics g) {
        SyncStoryPacket data = ClientStoryCache.get();
        boolean weaver = data.enabled() && data.weaverVoice();
        int borderCol = weaver ? (0xFF000000 | StoryRules.WEAVER_BORDER_RGB) : BORDER;
        int glowCol = weaver ? (0x55000000 | StoryRules.WEAVER_GLOW_RGB) : GLOW;
        int headerCol = weaver ? (0xFF000000 | StoryRules.WEAVER_LABEL_RGB) : LABEL;

        com.projectzero.client.menu.PanelTransitions.note(g, -3, -3, W + 6, H + 6);
        g.fill(-2, -2, W + 2, H + 2, glowCol);
        g.fill(0, 0, W, H, PANEL);
        g.renderOutline(0, 0, W, H, borderCol);

        int t = 7;
        g.fill(0, 0, t, 1, VALUE);         g.fill(0, 0, 1, t, VALUE);
        g.fill(W - t, 0, W, 1, VALUE);     g.fill(W - 1, 0, W, t, VALUE);
        g.fill(0, H - 1, t, H, VALUE);     g.fill(0, H - t, 1, H, VALUE);
        g.fill(W - t, H - 1, W, H, VALUE); g.fill(W - 1, H - t, W, H, VALUE);

        g.drawCenteredString(font, Component.translatable("screen.projectzero.story").getString().toUpperCase(), W / 2, 10, headerCol);
        g.fill(10, 24, W - 10, 25, DIVIDER);
    }

    private void renderContent(GuiGraphics g) {
        SyncStoryPacket data = ClientStoryCache.get();
        int pad = 14;
        int innerW = W - pad * 2;

        if (!data.enabled()) {
            g.drawCenteredString(font, Component.translatable("screen.projectzero.story.disabled"), W / 2, H / 2 - 8, MUTED);
            drawFooter(g, data);
            return;
        }

        if (data.actId().isEmpty() || data.stepId().isEmpty()) {
            Component msg = data.completedActs().isEmpty()
                    ? Component.translatable("screen.projectzero.story.none")
                    : Component.translatable("screen.projectzero.story.all_complete");
            g.drawCenteredString(font, msg, W / 2, H / 2 - 12, LABEL);
            if (!data.completedActs().isEmpty()) {
                Component sub = Component.translatable("screen.projectzero.story.completed_count", data.completedActs().size());
                g.drawCenteredString(font, sub, W / 2, H / 2 + 4, MUTED);
            }
            drawFooter(g, data);
            return;
        }

        // Act header row
        String actLabel = Component.translatable(data.actTitleKey()).getString();
        g.drawString(font, "◆", pad, 32, GOLD, false);
        g.drawString(font, font.plainSubstrByWidth(actLabel, innerW - 72), pad + 10, 32, VALUE, false);
        if (data.testAct()) {
            String badge = Component.translatable("screen.projectzero.story.test_badge").getString();
            g.drawString(font, badge, W - pad - font.width(badge), 32, GOLD, false);
        }

        // Act progress bar
        int totalSteps = Math.max(1, data.actSteps().size());
        int doneSteps = 0;
        for (SyncStoryPacket.StepEntry s : data.actSteps()) {
            if (s.done()) doneSteps++;
        }
        String stepCountStr = doneSteps + " / " + totalSteps;
        g.drawString(font, Component.translatable("screen.projectzero.story.progress").getString().toUpperCase(), pad, 46, LABEL, false);
        g.drawString(font, stepCountStr, W - pad - font.width(stepCountStr), 46, VALUE, false);
        g.fill(pad, 57, pad + innerW, 60, BAR_BG);
        g.fill(pad, 57, pad + Math.round(innerW * (doneSteps / (float) totalSteps)), 60, GOLD);

        // Active objective box
        int boxY = 66;
        int boxH = 38;
        g.fill(pad, boxY, pad + innerW, boxY + boxH, PANEL_DEEP);
        g.renderOutline(pad, boxY, innerW, boxH, data.weaverVoice() ? GOLD : BORDER);
        g.drawString(font, Component.translatable("screen.projectzero.story.current").getString().toUpperCase(),
                pad + 6, boxY + 5, data.weaverVoice() ? GOLD : LABEL, false);

        if (data.count() > 1) {
            String prog = data.progress() + " / " + data.count();
            g.drawString(font, prog, pad + innerW - 6 - font.width(prog), boxY + 5, GOLD, false);
        } else if (data.marker() != null) {
            String coords = data.marker().getX() + ", " + data.marker().getZ();
            g.drawString(font, coords, pad + innerW - 6 - font.width(coords), boxY + 5, MUTED, false);
        }

        Component obj = data.objectiveLine();
        List<FormattedCharSequence> wrapped = font.split(obj, innerW - 12);
        for (int i = 0; i < Math.min(2, wrapped.size()); i++) {
            g.drawString(font, wrapped.get(i), pad + 6, boxY + 17 + i * 9, VALUE, false);
        }

        // Steps checklist (finished steps + active step)
        int listTop = 112;
        g.drawString(font, Component.translatable("screen.projectzero.story.steps").getString().toUpperCase(), pad, listTop, LABEL, false);
        g.fill(pad, listTop + 10, pad + innerW, listTop + 11, DIVIDER);

        List<SyncStoryPacket.StepEntry> steps = data.actSteps();
        int rowY = listTop + 15;
        int rowH = 14;
        int maxRows = 5;
        int maxScroll = Math.max(0, steps.size() - maxRows);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = scrollOffset; i < Math.min(steps.size(), scrollOffset + maxRows); i++) {
            SyncStoryPacket.StepEntry entry = steps.get(i);
            String mark;
            int markCol;
            int textCol;
            if (entry.done()) {
                mark = "✓";
                markCol = DONE_GREEN;
                textCol = MUTED;
            } else if (entry.current()) {
                mark = "◆";
                markCol = GOLD;
                textCol = VALUE;
            } else {
                mark = "○";
                markCol = BORDER_DIM;
                textCol = MUTED;
            }
            if (entry.current()) {
                g.fill(pad, rowY - 1, pad + innerW, rowY + 11, 0x243FD0FF);
            }
            g.drawString(font, mark, pad + 3, rowY + 1, markCol, false);
            String title = Component.translatable(entry.titleKey()).getString();
            g.drawString(font, font.plainSubstrByWidth(title, innerW - 58), pad + 15, rowY + 1, textCol, false);
            String stateTag = entry.done() ? "DONE" : (entry.current() ? "ACTIVE" : "");
            if (!stateTag.isEmpty()) {
                g.drawString(font, stateTag, pad + innerW - 4 - font.width(stateTag), rowY + 1, entry.done() ? DONE_GREEN : GOLD, false);
            }
            rowY += rowH;
        }

        drawFooter(g, data);
    }

    private void drawFooter(GuiGraphics g, SyncStoryPacket data) {
        int pad = 14;
        g.fill(10, H - 20, W - 10, H - 19, DIVIDER);
        String keyName = ModKeyBindings.OPEN_STORY.getTranslatedKeyMessage().getString().toUpperCase();
        String hint = Component.translatable("screen.projectzero.story.close_hint", keyName).getString();
        g.drawString(font, hint, pad, H - 14, MUTED, false);
        if (!data.completedActs().isEmpty()) {
            String done = Component.translatable("screen.projectzero.story.completed_short", data.completedActs().size()).getString();
            g.drawString(font, done, W - pad - font.width(done), H - 14, LABEL, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY < 0) scrollOffset++;
        else if (scrollY > 0) scrollOffset = Math.max(0, scrollOffset - 1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeyBindings.OPEN_STORY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static void open() {
        com.projectzero.client.menu.FloatingPanel.show(new StoryScreen(), W, H);
    }
}
