package com.projectzero.client.transit;

import com.projectzero.city.transit.ElevatorBlockEntity;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TransitActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/** The button panel inside an elevator: brushed steel, round buttons that light up when pressed, top floor at the top. */
public class ElevatorScreen extends Screen {
    private static final int CELL = 26, R = 10, HEAD = 34;
    private static final int STEEL = 0xFFB9BEC2, STEEL_LIGHT = 0xFFDDE1E4, STEEL_DARK = 0xFF7C8388, BLACK = 0xFF14171A;
    private static final int AMBER = 0xFFFFA63C, INK = 0xFF2A2E32, FACE = 0xFFF2F4F5;

    private final ElevatorBlockEntity car;
    private final List<Integer> stops;
    private final int columns, rows;

    public ElevatorScreen(ElevatorBlockEntity car) {
        super(Component.translatable("screen.projectzero.elevator.title"));
        this.car = car;
        this.stops = car.stops();
        this.columns = stops.size() <= 6 ? 1 : stops.size() <= 16 ? 2 : stops.size() <= 27 ? 3 : (stops.size() + 7) / 8;
        this.rows = (stops.size() + columns - 1) / columns;
    }

    private int w() { return Math.max(64, columns * CELL + 20); }
    private int h() { return HEAD + rows * CELL + 12; }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }

    private int buttonX(int i) { return left() + (w() - columns * CELL) / 2 + (i % columns) * CELL + CELL / 2; }
    private int buttonY(int i) { return top() + HEAD + (rows - 1 - i / columns) * CELL + CELL / 2; }

    private int buttonAt(double mx, double my) {
        for (int i = 0; i < stops.size(); i++) {
            double dx = mx - buttonX(i), dy = my - buttonY(i);
            if (dx * dx + dy * dy <= (R + 1) * (R + 1)) return i;
        }
        return -1;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // Keep the world clear behind the panel: you are watching the doors and the floors go by.
        int x = left(), y = top(), w = w(), h = h();
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x66000000);
        g.fill(x, y, x + w, y + h, STEEL);
        for (int i = 2; i < h; i += 3) g.fill(x, y + i, x + w, y + i + 1, 0x14FFFFFF);
        g.fill(x, y, x + w, y + 1, STEEL_LIGHT);
        g.fill(x, y, x + 1, y + h, STEEL_LIGHT);
        g.fill(x, y + h - 1, x + w, y + h, STEEL_DARK);
        g.fill(x + w - 1, y, x + w, y + h, STEEL_DARK);
        for (int cx : new int[]{x + 4, x + w - 6}) for (int cy : new int[]{y + 4, y + h - 6}) g.fill(cx, cy, cx + 2, cy + 2, STEEL_DARK);
        g.fill(x + 10, y + 8, x + w - 10, y + 28, BLACK);
        g.renderOutline(x + 10, y + 8, w - 20, 20, STEEL_DARK);
        String at = ElevatorRenderer.arrow(car.way()) + car.label(car.nearestStop());
        g.drawCenteredString(font, at, x + w / 2, y + 14, AMBER);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int over = buttonAt(mx, my);
        for (int i = 0; i < stops.size(); i++) {
            int cx = buttonX(i), cy = buttonY(i);
            boolean lit = car.isCalled(stops.get(i));
            disc(g, cx, cy, R, STEEL_DARK);
            disc(g, cx, cy, R - 1, lit ? AMBER : over == i ? STEEL_LIGHT : STEEL);
            disc(g, cx, cy, R - 2, over == i ? 0xFFFFFFFF : FACE);
            String name = car.label(stops.get(i));
            if (!name.startsWith("B")) name = name.replace("F", "");
            g.drawString(font, name, cx - font.width(name) / 2 + (name.length() == 1 ? 1 : 0), cy - 4, lit ? 0xFFD9700C : INK, false);
        }
    }

    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(r * r + r * 0.6 - dy * dy));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = buttonAt(mx, my);
        if (i < 0) return super.mouseClicked(mx, my, button);
        ModNetwork.sendToServer(new TransitActionPacket(car.getBlockPos(), stops.get(i)));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.STONE_BUTTON_CLICK_ON, 1.5F, 0.4F));
        onClose();
        return true;
    }

    @Override
    public void tick() {
        if (car.isRemoved() || minecraft.player == null || !car.car().inflate(1).intersects(minecraft.player.getBoundingBox())) onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
