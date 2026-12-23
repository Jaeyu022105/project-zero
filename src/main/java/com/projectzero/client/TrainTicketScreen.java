package com.projectzero.client;

import com.projectzero.network.BuyTrainTicketPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTrainTicketPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * System-styled train ticket window opened from a station Ticket Master (DESIGN-DOCUMENT.md §16f).
 * Lists departures one tier up and one tier down with destination, distance, price, required license
 * rank, and next departure time.
 *
 * <p>TODO(claude-art): decorative rail crest header and ticket stub styling.
 * <p>TODO(claude-text): polish ticket window labels and refusal copy.
 */
public class TrainTicketScreen extends Screen {
    private static final int W = 320;
    private static final int H = 236;
    private static final int CARD_H = 56;
    private static final int CARD_GAP = 8;
    private static final int STUB_W = 86;

    private static final int PANEL = 0xF00A1220;
    private static final int CARD_BG = 0xE00F1C2E;
    private static final int STUB_BG = 0xE0132538;
    private static final int CARD_BORDER = 0xAA2B7EA1;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int GLOW = 0x553FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int TEXT = 0xFFEAF7FF;
    private static final int MUTED = 0xFF8090A0;
    private static final int GOLD = 0xFFFFD34D;
    private static final int WARN = 0xFFFF6B6B;

    private final OpenTrainTicketPacket data;

    public TrainTicketScreen(OpenTrainTicketPacket data) {
        super(Component.literal("Rail Ticket Window"));
        this.data = data;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private int cardsTop() {
        return top() + 46;
    }

    @Override
    protected void init() {
        int x = left();
        if (data.hasStation()) {
            int rowY = cardsTop();
            for (OpenTrainTicketPacket.DepartureOption opt : data.options()) {
                boolean allowed = opt.blockReason().isEmpty() && data.playerMarks() >= opt.fareMarks();
                Button buyBtn = Button.builder(
                        Component.literal(allowed ? "Buy" : "Locked"),
                        btn -> {
                            ModNetwork.sendToServer(new BuyTrainTicketPacket(data.stationTownId(), opt.direction()));
                            onClose();
                        }
                ).bounds(x + W - 12 - STUB_W + 11, rowY + CARD_H - 26, STUB_W - 22, 18).build();
                buyBtn.active = allowed;
                addRenderableWidget(buyBtn);
                rowY += CARD_H + CARD_GAP;
            }
        }
        addRenderableWidget(Button.builder(Component.literal("Close"), btn -> onClose())
                .bounds(x + W - 74, top() + H - 26, 62, 18).build());
    }

    /** The panel and cards go under the widgets: drawn here, after the game's blurred menu background. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, W + 6, H + 6);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, BORDER);
        g.fill(x, y, x + W, y + H, PANEL);
        g.fill(x + 12, y + 23, x + W - 12, y + 24, 0x803FD0FF);
        g.fill(x + 12, y + H - 32, x + W - 12, y + H - 31, 0x403FD0FF);
        if (data.hasStation()) {
            int rowY = cardsTop();
            for (int i = 0; i < data.options().size(); i++) {
                int cx0 = x + 12, cx1 = x + W - 12;
                int stub = cx1 - STUB_W;
                g.fill(cx0, rowY, cx1, rowY + CARD_H, CARD_BG);
                g.fill(stub, rowY, cx1, rowY + CARD_H, STUB_BG);
                g.renderOutline(cx0, rowY, cx1 - cx0, CARD_H, CARD_BORDER);
                for (int py = rowY + 3; py < rowY + CARD_H - 3; py += 4) {       // perforation
                    g.fill(stub, py, stub + 1, py + 2, CARD_BORDER);
                }
                g.fill(stub - 2, rowY - 1, stub + 3, rowY + 2, PANEL);             // ticket notches
                g.fill(stub - 2, rowY + CARD_H - 2, stub + 3, rowY + CARD_H + 1, PANEL);
                rowY += CARD_H + CARD_GAP;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();

        String title = (data.townTier() <= 1 ? "RAIL HALT" : "RAIL STATION") + " - " + data.townName().toUpperCase();
        g.drawCenteredString(font, title, width / 2, y + 10, LABEL);

        String licenseStr = data.registered() && data.hasLicense()
                ? "License: " + data.playerRank() + "-Rank"
                : "License: none";
        int licCol = data.registered() && data.hasLicense() ? 0xFF7BFFB0 : WARN;
        g.drawString(font, "Marks: " + data.playerMarks(), x + 14, y + 30, GOLD, false);
        g.drawCenteredString(font, licenseStr, width / 2, y + 30, licCol);
        String next = "Next: " + data.nextDepartureClock();
        g.drawString(font, next, x + W - 14 - font.width(next), y + 30, LABEL, false);

        if (!data.hasStation()) {
            g.drawCenteredString(font, "This settlement has no rail halt.", width / 2, y + 96, WARN);
            g.drawCenteredString(font, "No tickets are sold here.", width / 2, y + 110, MUTED);
        } else if (data.options().isEmpty()) {
            g.drawCenteredString(font, "No connecting line has been surveyed yet.", width / 2, y + 96, MUTED);
            g.drawCenteredString(font, "Ask again after exploring further.", width / 2, y + 110, MUTED);
        } else {
            int rowY = cardsTop();
            int textW = W - 24 - STUB_W - 12;
            for (OpenTrainTicketPacket.DepartureOption opt : data.options()) {
                int tx = x + 18;
                String arrow = "up".equals(opt.direction()) ? "\u25B2 " : "\u25BC ";
                g.drawString(font, fit(arrow + opt.destName() + "  (Tier " + opt.destTier() + ")", textW), tx, rowY + 6, TEXT, false);
                g.drawString(font, fit(opt.distanceBlocks() + " blocks, " + opt.rideTimeLabel(), textW), tx, rowY + 18, MUTED, false);
                g.drawString(font, fit("Rank " + opt.requiredRank() + "+ license", textW), tx, rowY + 29, MUTED, false);
                if (!opt.blockReason().isEmpty()) {
                    g.drawString(font, fit(opt.blockReason(), textW), tx, rowY + 41, WARN, false);
                } else if (data.playerMarks() < opt.fareMarks()) {
                    g.drawString(font, fit("Not enough Marks", textW), tx, rowY + 41, WARN, false);
                }
                // stub: fare and departure
                int sx = x + W - 12 - STUB_W;
                g.drawCenteredString(font, opt.fareMarks() + " Marks", sx + STUB_W / 2, rowY + 6, GOLD);
                g.drawCenteredString(font, "dep " + opt.nextDepartureClock(), sx + STUB_W / 2, rowY + 17, LABEL);
                rowY += CARD_H + CARD_GAP;
            }
        }
        g.drawString(font, fit("Trains leave every 2h (06:00-22:00) or once all aboard.", W - 100),
                x + 14, y + H - 21, MUTED, false);
    }

    private String fit(String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        return font.plainSubstrByWidth(s, maxW - font.width("...")) + "...";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
