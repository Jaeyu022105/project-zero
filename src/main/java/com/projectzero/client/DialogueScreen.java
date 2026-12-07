package com.projectzero.client;

import com.projectzero.config.ClientConfig;
import com.projectzero.network.DialogueChoicePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueRules;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * System-styled NPC dialogue overlay (DESIGN-DOCUMENT.md §16): framed box, name plate with a
 * caps title, side-stacked choice rows, and a waiting caret.
 * TODO(claude-art): custom kind icon textures and a dedicated typing sound.
 */
public class DialogueScreen extends Screen {
    // System palette (ARGB)
    private static final int PANEL = 0xE00A1220;
    private static final int PANEL_DEEP = 0xF0060C16;
    private static final int GLOW = 0x553FD0FF;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int BORDER_DIM = 0xFF1F5A78;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int HIGHLIGHT = 0xFFFFD34D;
    private static final int CHOICE_BG = 0xD80A1424;
    private static final int CHOICE_HOVER = 0xEB153048;

    private static final int CHOICE_H = 18;
    private static final int CHOICE_GAP = 3;
    private static final int CHOICE_MIN_W = 150;
    private static final int CHOICE_MAX_W = 240;

    private DialogueView view;
    private String fullLine = "";
    private long lineStartMs;
    private long finishedMs = -1L;
    private int lastSoundChar = 0;
    private boolean lineFinished = false;
    private int selectedIndex = 0;

    private boolean savedHideGui = false;
    private boolean previousHideGui = false;

    public DialogueScreen(DialogueView view) {
        super(view.speakerName());
        applyView(view);
    }

    public void updateView(DialogueView next) {
        applyView(next);
    }

    private void applyView(DialogueView next) {
        this.view = next;
        this.fullLine = next.line().getString();
        this.lineStartMs = Util.getMillis();
        this.finishedMs = -1L;
        this.lastSoundChar = 0;
        this.lineFinished = fullLine.isEmpty();
        if (this.lineFinished) {
            this.finishedMs = this.lineStartMs;
        }
        this.selectedIndex = 0;
    }

    @Override
    protected void init() {
        super.init();
        if (minecraft != null && !savedHideGui) {
            previousHideGui = minecraft.options.hideGui;
            minecraft.options.hideGui = true;
            savedHideGui = true;
        }
    }

    @Override
    public void removed() {
        if (minecraft != null && savedHideGui) {
            minecraft.options.hideGui = previousHideGui;
            savedHideGui = false;
        }
        super.removed();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // Keep the world crisp (no blur); draw only a soft dark gradient across the lower half.
        g.fillGradient(0, height * 2 / 3, width, height, 0x00040810, 0xCC040810);
    }

    @Override
    public void render(GuiGraphics g, int rawMx, int rawMy, float pt) {
        renderBackground(g, rawMx, rawMy, pt);
        float k = uiScale();
        g.pose().pushPose();
        g.pose().scale(k, k, 1F);
        try {
            renderScaled(g, Math.round(rawMx / k), Math.round(rawMy / k), Math.round(width / k), Math.round(height / k));
        } finally {
            g.pose().popPose();
        }
    }

    /**
     * Draws the dialogue at a size that does not grow with the GUI scale: one font pixel is at most
     * 2 screen pixels up to GUI scale 4 (so it stays crisp, integer-scaled), and never bigger than the GUI scale.
     * At large GUI scales the old box covered most of the screen.
     */
    private float uiScale() {
        if (minecraft == null) return 1F;
        double gui = minecraft.getWindow().getGuiScale();
        double target = Math.max(2, Math.min(gui, Math.round(gui * 0.5)));
        return (float) Math.min(1.0, target / gui);
    }

    private static final int BOX_MAX_W = 380;

    private int boxW(int vw) { return Math.min(vw - 48, BOX_MAX_W); }
    private int boxH(int vh) { return Math.max(66, Math.min(80, vh / 5)); }

    private void renderScaled(GuiGraphics g, int mx, int my, int width, int height) {

        long now = Util.getMillis();
        int revealed = revealedLength(now);
        if (!lineFinished && revealed >= fullLine.length()) {
            lineFinished = true;
            finishedMs = now;
        } else if (!lineFinished && revealed - lastSoundChar >= DialogueRules.TYPE_SOUND_CHAR_STEP) {
            lastSoundChar = revealed;
            playTypeTick(revealed);
        }

        int boxW = boxW(width);
        int boxH = boxH(height);
        int boxX = (width - boxW) / 2;
        int boxY = height - boxH - 14;

        // Dialogue box: System window with corner ticks and a faint top accent band.
        SystemUi.window(g, boxX, boxY, boxW, boxH);
        g.fillGradient(boxX + 1, boxY + 1, boxX + boxW - 1, boxY + 14, 0x203FD0FF, 0x003FD0FF);

        // Name plate on the top-left edge: deep panel, cyan accent bar, name over a caps title.
        String nameStr = view.speakerName().getString();
        String titleStr = view.speakerTitle().getString();
        int nameW = font.width(nameStr);
        int titleW = titleStr.isEmpty() ? 0 : font.width(titleStr.toUpperCase());
        int plateW = Math.max(110, Math.max(nameW, titleW) + 26);
        int plateH = titleStr.isEmpty() ? 18 : 27;
        int plateX = boxX + 12;
        int plateY = boxY - plateH + 3;

        g.fill(plateX - 2, plateY - 2, plateX + plateW + 2, plateY + plateH + 2, SystemUi.GLOW);
        g.fill(plateX, plateY, plateX + plateW, plateY + plateH, PANEL_DEEP);
        g.renderOutline(plateX, plateY, plateW, plateH, BORDER);
        g.fill(plateX + 1, plateY + 1, plateX + 4, plateY + plateH - 1, BORDER);
        SystemUi.cornerTicks(g, plateX, plateY, plateW, plateH, 4, VALUE);
        g.drawString(font, nameStr, plateX + 11, plateY + 5, VALUE, true);
        if (!titleStr.isEmpty()) {
            g.drawString(font, titleStr.toUpperCase(), plateX + 11, plateY + 16, LABEL, false);
        }

        // Typed dialogue text wrapped cleanly inside the box
        String shownText = revealed >= fullLine.length() ? fullLine : fullLine.substring(0, revealed);
        List<FormattedCharSequence> lines = font.split(Component.literal(shownText), boxW - 32);
        int textY = boxY + 14;
        for (int i = 0; i < lines.size() && textY + 10 < boxY + boxH - 12; i++) {
            g.drawString(font, lines.get(i), boxX + 16, textY, VALUE, false);
            textY += 12;
        }

        if (!lineFinished) {
            String hint = "Click / Space";
            g.drawString(font, hint, boxX + boxW - font.width(hint) - 12, boxY + boxH - 13, MUTED, false);
            return;
        }

        // Choices stacked on the right side above the box, fading in once the line finishes.
        List<DialogueOption> options = view.options();
        if (options.isEmpty()) {
            // Line done and nothing to pick: a slow-blinking caret says the box is waiting.
            if ((now / 450L) % 2L == 0L) {
                int cx = boxX + boxW - 16, cy = boxY + boxH - 12;
                g.fill(cx, cy, cx + 5, cy + 1, LABEL);
                g.fill(cx + 1, cy + 1, cx + 4, cy + 2, LABEL);
                g.fill(cx + 2, cy + 2, cx + 3, cy + 3, LABEL);
            }
            return;
        }

        float fade = Math.min(1.0F, (now - finishedMs) / (float) DialogueRules.CHOICE_FADE_MS);
        int alpha = Math.max(12, Math.min(255, (int) (fade * 255.0F)));

        int choiceW = computeChoiceWidth(options);
        int choiceX = boxX + boxW - choiceW;
        int totalH = options.size() * CHOICE_H + Math.max(0, options.size() - 1) * CHOICE_GAP;
        int startY = boxY - totalH - 10;

        for (int i = 0; i < options.size(); i++) {
            int ry = startY + i * (CHOICE_H + CHOICE_GAP);
            boolean hovered = mx >= choiceX && mx < choiceX + choiceW && my >= ry && my < ry + CHOICE_H;
            if (hovered) {
                selectedIndex = i;
            }
            boolean active = (i == selectedIndex);
            DialogueOption opt = options.get(i);

            int bg = applyAlpha(active ? CHOICE_HOVER : CHOICE_BG, alpha);
            int outline = applyAlpha(active ? BORDER : BORDER_DIM, alpha);
            g.fill(choiceX, ry, choiceX + choiceW, ry + CHOICE_H, bg);
            g.renderOutline(choiceX, ry, choiceW, CHOICE_H, outline);
            if (active) {
                // Selected row: cyan bar on the left and corner ticks, matching System buttons.
                g.fill(choiceX + 1, ry + 1, choiceX + 3, ry + CHOICE_H - 1, applyAlpha(BORDER, alpha));
                SystemUi.cornerTicks(g, choiceX, ry, choiceW, CHOICE_H, 3, applyAlpha(VALUE, alpha));
            }

            // Key number [1]..[6]
            String num = (i + 1) + ".";
            g.drawString(font, num, choiceX + 7, ry + 5, applyAlpha(MUTED, alpha), false);

            // Small kind icon (glyph for now; see class TODO).
            String icon = kindIcon(opt.kind());
            int iconColor = applyAlpha(kindColor(opt.kind()), alpha);
            g.drawString(font, icon, choiceX + 22, ry + 5, iconColor, false);

            int labelColor = applyAlpha(active ? HIGHLIGHT : VALUE, alpha);
            g.drawString(font, opt.label(), choiceX + 36, ry + 5, labelColor, false);
        }
    }

    private int revealedLength(long now) {
        if (lineFinished) return fullLine.length();
        int cps = Math.max(1, ClientConfig.DIALOGUE_TEXT_SPEED.get());
        long elapsed = Math.max(0L, now - lineStartMs);
        int chars = (int) ((elapsed * cps) / 1000L);
        return Math.min(fullLine.length(), chars);
    }

    private void playTypeTick(int charIndex) {
        if (minecraft == null || !ClientConfig.DIALOGUE_TYPE_SOUND.get()) return;
        // TODO(claude-art): dedicated subtle voice/typing tick sound.
        float pitch = 1.42F + ((charIndex % 3) * 0.05F);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.14F));
    }

    private void finishLineNow() {
        lineFinished = true;
        finishedMs = Util.getMillis();
    }

    private int computeChoiceWidth(List<DialogueOption> options) {
        int max = CHOICE_MIN_W;
        for (DialogueOption opt : options) {
            int w = 46 + font.width(opt.label());
            if (w > max) max = w;
        }
        return Math.min(CHOICE_MAX_W, max);
    }

    private void pickOption(int index) {
        List<DialogueOption> options = view.options();
        if (index < 0 || index >= options.size()) return;
        DialogueOption opt = options.get(index);
        ModNetwork.sendToServer(new DialogueChoicePacket(view.entityId(), opt.id()));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        if (!lineFinished) {
            finishLineNow();
            return true;
        }
        List<DialogueOption> options = view.options();
        if (!options.isEmpty()) {
            float k = uiScale();
            mx /= k;
            my /= k;
            int width = Math.round(this.width / k), height = Math.round(this.height / k);
            int boxW = boxW(width);
            int boxH = boxH(height);
            int boxX = (width - boxW) / 2;
            int boxY = height - boxH - 14;
            int choiceW = computeChoiceWidth(options);
            int choiceX = boxX + boxW - choiceW;
            int totalH = options.size() * CHOICE_H + Math.max(0, options.size() - 1) * CHOICE_GAP;
            int startY = boxY - totalH - 10;

            for (int i = 0; i < options.size(); i++) {
                int ry = startY + i * (CHOICE_H + CHOICE_GAP);
                if (mx >= choiceX && mx < choiceX + choiceW && my >= ry && my < ry + CHOICE_H) {
                    pickOption(i);
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (!lineFinished) {
            if (keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                finishLineNow();
                return true;
            }
            return true;
        }
        List<DialogueOption> options = view.options();
        if (options.isEmpty()) return super.keyPressed(keyCode, scanCode, modifiers);

        if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_W) {
            selectedIndex = Math.floorMod(selectedIndex - 1, options.size());
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_S) {
            selectedIndex = Math.floorMod(selectedIndex + 1, options.size());
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
            pickOption(selectedIndex);
            return true;
        }
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_6) {
            int idx = keyCode - GLFW.GLFW_KEY_1;
            if (idx < options.size()) {
                pickOption(idx);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String kindIcon(DialogueOption.OptionKind kind) {
        return switch (kind) {
            case TALK -> "»";
            case ACTION -> "!";
            case TRADE -> "◆";
            case LEAVE -> "×";
        };
    }

    private static int kindColor(DialogueOption.OptionKind kind) {
        return switch (kind) {
            case TALK -> LABEL;
            case ACTION -> HIGHLIGHT;
            case TRADE -> 0xFF66E0A0;
            case LEAVE -> MUTED;
        };
    }

    private static int applyAlpha(int argb, int scaleAlpha) {
        int a = (argb >>> 24) & 0xFF;
        int outA = (a * scaleAlpha) / 255;
        return (outA << 24) | (argb & 0x00FFFFFF);
    }
}
