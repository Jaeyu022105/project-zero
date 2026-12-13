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
    private static final int W = 310;
    private static final int H = 206;

    private static final int PANEL = 0xE60A1220;
    private static final int CARD_BG = 0xCC0F1C2E;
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

    @Override
    protected void init() {
        int x = (width - W) / 2;
        int y = (height - H) / 2;

        if (data.hasStation()) {
            int rowY = y + 54;
            for (OpenTrainTicketPacket.DepartureOption opt : data.options()) {
                boolean allowed = opt.blockReason().isEmpty() && data.playerMarks() >= opt.fareMarks();
                Button buyBtn = Button.builder(
                        Component.literal(allowed ? "Buy Ticket" : "Locked"),
                        btn -> {
                            ModNetwork.sendToServer(new BuyTrainTicketPacket(data.stationTownId(), opt.direction()));
                            onClose();
                        }
                ).bounds(x + W - 88, rowY + 14, 72, 20).build();
                buyBtn.active = allowed;
                addRenderableWidget(buyBtn);
                rowY += 58;
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Close"), btn -> onClose())
                .bounds(x + W - 76, y + H - 28, 60, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = (width - W) / 2;
        int y = (height - H) / 2;

        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, GLOW);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, BORDER);
        g.fill(x, y, x + W, y + H, PANEL);

        String title = (data.townTier() <= 1 ? "RAIL HALT" : "RAIL STATION") + " — " + data.townName().toUpperCase();
        g.drawCenteredString(font, title, width / 2, y + 10, LABEL);
        g.fill(x + 12, y + 23, x + W - 12, y + 24, 0x803FD0FF);

        // Status strip: Marks balance, License rank, Next departure
        String licenseStr = data.registered() && data.hasLicense()
                ? "License: " + data.playerRank() + "-Rank"
                : "License: NONE";
        int licCol = data.registered() && data.hasLicense() ? 0xFF7BFFB0 : WARN;
        g.drawString(font, "Marks: " + data.playerMarks(), x + 14, y + 30, GOLD, false);
        g.drawString(font, licenseStr, x + 112, y + 30, licCol, false);
        g.drawString(font, "Next: " + data.nextDepartureClock(), x + W - 82, y + 30, LABEL, false);

        if (!data.hasStation()) {
            g.drawCenteredString(font, "This settlement has no rail halt.", width / 2, y + 92, WARN);
            g.drawCenteredString(font, "No tickets are sold here.", width / 2, y + 106, MUTED);
        } else if (data.options().isEmpty()) {
            g.drawCenteredString(font, "No rail lines found within range.", width / 2, y + 96, MUTED);
        } else {
            int rowY = y + 50;
            for (OpenTrainTicketPacket.DepartureOption opt : data.options()) {
                int cardH = 50;
                g.fill(x + 12, rowY, x + W - 12, rowY + cardH, CARD_BG);
                g.renderOutline(x + 12, rowY, W - 24, cardH, CARD_BORDER);

                String arrow = "up".equals(opt.direction()) ? "▲ UP-LINE" : "▼ DOWN-LINE";
                g.drawString(font, arrow + " · " + opt.destName() + " (Tier " + opt.destTier() + ")",
                        x + 18, rowY + 6, TEXT, false);
                g.drawString(font,
                        opt.distanceBlocks() + " blk (" + opt.rideTimeLabel() + ") · Rank " + opt.requiredRank() + "+ · Departs " + opt.nextDepartureClock(),
                        x + 18, rowY + 19, MUTED, false);

                if (!opt.blockReason().isEmpty()) {
                    g.drawString(font, opt.blockReason(), x + 18, rowY + 33, WARN, false);
                } else if (data.playerMarks() < opt.fareMarks()) {
                    g.drawString(font, "Fare: " + opt.fareMarks() + " Marks (insufficient Marks)", x + 18, rowY + 33, WARN, false);
                } else {
                    g.drawString(font, "Fare: " + opt.fareMarks() + " Marks", x + 18, rowY + 33, GOLD, false);
                }
                rowY += 58;
            }
        }

        g.drawString(font, "Trains depart every 2h (06:00–22:00) or once all aboard.", x + 14, y + H - 22, MUTED, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
