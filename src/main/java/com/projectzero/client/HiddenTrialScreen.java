package com.projectzero.client;

import com.projectzero.network.HiddenTrialChoicePacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * System judgement choice screen shown upon entering a Hidden Dungeon Trial Room (DESIGN-DOCUMENT.md §9, §24b).
 *
 * <p>Uses the shared {@link SystemUi} palette and framing without pausing the game.
 * TODO(claude-art): add a bespoke System judgement crest / animated cyan border pulse.
 */
public class HiddenTrialScreen extends Screen {
    private static final int BOX_W = 286;
    private static final int BOX_H = 148;
    private static final int BTN_W = 122;
    private static final int BTN_H = 24;

    private final int slot;
    private final boolean kneelingCourt;
    private boolean sentChoice = false;

    public HiddenTrialScreen(int slot, boolean kneelingCourt) {
        super(Component.translatable("hidden.projectzero.trial.title"));
        this.slot = slot;
        this.kneelingCourt = kneelingCourt;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0x70040810);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        int x = (width - BOX_W) / 2;
        int y = (height - BOX_H) / 2;

        String header = Component.translatable(
                kneelingCourt ? "hidden.projectzero.trial.header.court" : "hidden.projectzero.trial.title").getString();
        int bodyY = SystemUi.window(g, font, x, y, BOX_W, BOX_H, header);

        // Inset judgement statement box
        int insetX = x + 14;
        int insetY = bodyY + 8;
        int insetW = BOX_W - 28;
        int insetH = 58;
        SystemUi.inset(g, insetX, insetY, insetW, insetH);

        String line1 = Component.translatable("hidden.projectzero.trial.line1").getString();
        String line2 = Component.translatable("hidden.projectzero.trial.line2").getString();
        g.drawCenteredString(font, line1, x + BOX_W / 2, insetY + 14, SystemUi.VALUE);
        g.drawCenteredString(font, line2, x + BOX_W / 2, insetY + 32, SystemUi.LABEL);

        int btnY = y + BOX_H - BTN_H - 16;
        int leftX = x + 16;
        int rightX = x + BOX_W - 16 - BTN_W;

        String leaveText = Component.translatable("hidden.projectzero.trial.btn.leave").getString();
        String judgeText = Component.translatable("hidden.projectzero.trial.btn.judge").getString();
        SystemUi.button(g, font, leftX, btnY, BTN_W, BTN_H, leaveText, mx, my, !sentChoice);
        SystemUi.button(g, font, rightX, btnY, BTN_W, BTN_H, judgeText, mx, my, !sentChoice);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || sentChoice) return super.mouseClicked(mx, my, button);
        int x = (width - BOX_W) / 2;
        int y = (height - BOX_H) / 2;
        int btnY = y + BOX_H - BTN_H - 16;
        int leftX = x + 16;
        int rightX = x + BOX_W - 16 - BTN_W;

        if (SystemUi.over(mx, my, leftX, btnY, BTN_W, BTN_H)) {
            choose(false);
            return true;
        }
        if (SystemUi.over(mx, my, rightX, btnY, BTN_W, BTN_H)) {
            choose(true);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void choose(boolean beJudged) {
        sentChoice = true;
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                    beJudged ? SoundEvents.BEACON_ACTIVATE : SoundEvents.UI_BUTTON_CLICK.value(),
                    beJudged ? 1.15F : 0.9F));
        }
        ModNetwork.sendToServer(new HiddenTrialChoicePacket(slot, beJudged));
        onClose();
    }
}
