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
 * Placeholder System-styled NPC dialogue overlay (DESIGN-DOCUMENT.md §16).
 * TODO(claude-art): final dialogue box, name plate, choice rows, kind icons, and typing sound.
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

    private static final int CHOICE_H = 22;
    private static final int CHOICE_GAP = 4;
    private static final int CHOICE_MIN_W = 190;
    private static final int CHOICE_MAX_W = 280;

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
        g.fillGradient(0, height / 2, width, height, 0x00040810, 0xCC040810);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);

        long now = Util.getMillis();
        int revealed = revealedLength(now);
        if (!lineFinished && revealed >= fullLine.length()) {
            lineFinished = true;
            finishedMs = now;
        } else if (!lineFinished && revealed - lastSoundChar >= DialogueRules.TYPE_SOUND_CHAR_STEP) {
            lastSoundChar = revealed;
            playTypeTick(revealed);
        }

        int boxW = Math.min(width - 48, 540);
        int boxH = Math.max(78, Math.min(110, height / 4));
        int boxX = (width - boxW) / 2;
        int boxY = height - boxH - 18;

        // Dialogue box (TODO(claude-art): frame corners, accent lines)
        g.fill(boxX - 2, boxY - 2, boxX + boxW + 2, boxY + boxH + 2, GLOW);
        g.fill(boxX - 1, boxY - 1, boxX + boxW + 1, boxY + boxH + 1, BORDER);
        g.fill(boxX, boxY, boxX + boxW, boxY + boxH, PANEL);

        // Name plate anchored on top-left edge of the box (TODO(claude-art): styled plate)
        String nameStr = view.speakerName().getString();
        String titleStr = view.speakerTitle().getString();
        int nameW = font.width(nameStr);
        int titleW = titleStr.isEmpty() ? 0 : font.width(titleStr);
        int plateW = Math.max(110, Math.max(nameW, titleW) + 24);
        int plateH = titleStr.isEmpty() ? 20 : 28;
        int plateX = boxX + 10;
        int plateY = boxY - plateH + 2;

        g.fill(plateX - 1, plateY - 1, plateX + plateW + 1, plateY + plateH + 1, BORDER);
        g.fill(plateX, plateY, plateX + plateW, plateY + plateH, PANEL_DEEP);
        g.drawString(font, nameStr, plateX + 10, plateY + 5, VALUE, true);
        if (!titleStr.isEmpty()) {
            g.drawString(font, titleStr.toUpperCase(), plateX + 10, plateY + 16, LABEL, false);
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
        if (options.isEmpty()) return;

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
            g.renderOutline(choiceX, ry, choiceX + choiceW, CHOICE_H, outline);

            // Key number [1]..[6]
            String num = (i + 1) + ".";
            g.drawString(font, num, choiceX + 7, ry + 7, applyAlpha(MUTED, alpha), false);

            // Small kind icon (TODO(claude-art): custom icon textures)
            String icon = kindIcon(opt.kind());
            int iconColor = applyAlpha(kindColor(opt.kind()), alpha);
            g.drawString(font, icon, choiceX + 22, ry + 7, iconColor, false);

            int labelColor = applyAlpha(active ? HIGHLIGHT : VALUE, alpha);
            g.drawString(font, opt.label(), choiceX + 36, ry + 7, labelColor, false);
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
            int boxW = Math.min(width - 48, 540);
            int boxH = Math.max(78, Math.min(110, height / 4));
            int boxX = (width - boxW) / 2;
            int boxY = height - boxH - 18;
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
