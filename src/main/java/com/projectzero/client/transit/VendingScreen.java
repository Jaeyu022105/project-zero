package com.projectzero.client.transit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.city.transit.DrinkItem;
import com.projectzero.city.VendingMachineBlock;
import com.projectzero.city.VendingOffer;
import com.projectzero.client.ClientWalletCache;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.VendingBuyPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Front of a vending machine seen close up: goods behind lit glass, a price strip under each (red for hot, blue for
 * cold), and a button that lights when you can pay for it.
 */
public class VendingScreen extends Screen {
    private static final int CELL_W = 58, CELL_H = 66, COLUMNS = 3, SIDE = 12, HEAD = 24, FOOT = 34;
    private static final int GLASS = 0xFFEAF3F6, SHELF = 0xFFC3CBCE, COLD = 0xFF2F6FD0, HOT = 0xFFD8392F, INK = 0xFF23272B;

    private final BlockPos pos;
    private final List<VendingOffer> offers;
    private final int body, bodyDark, bodyLight;
    private int pressed = -1, pressedFor;

    public VendingScreen(BlockPos pos, List<VendingOffer> offers) {
        super(Component.translatable("screen.projectzero.vending." + menuAt(pos)));
        this.pos = pos;
        this.offers = offers;
        String menu = menuAt(pos);
        this.body = switch (menu) {
            case "tea" -> 0xFFE8ECEA;
            case "snacks" -> 0xFF2C5C9C;
            default -> 0xFFC0302F;
        };
        this.bodyDark = mix(body, 0xFF000000, 0.35F);
        this.bodyLight = mix(body, 0xFFFFFFFF, 0.35F);
    }

    private static String menuAt(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getBlockState(pos).getBlock() instanceof VendingMachineBlock m ? m.menu() : "drinks";
    }

    private static int mix(int a, int b, float t) {
        int out = 0xFF;
        for (int s = 16; s >= 0; s -= 8) out = out << 8 | Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t);
        return out;
    }

    private int rows() { return (offers.size() + COLUMNS - 1) / COLUMNS; }
    private int w() { return COLUMNS * CELL_W + SIDE * 2; }
    private int h() { return HEAD + rows() * CELL_H + FOOT; }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }

    private int offerAt(double mx, double my) {
        int cx = (int) Math.floor((mx - left() - SIDE) / CELL_W), cy = (int) Math.floor((my - top() - HEAD) / CELL_H);
        int i = cy * COLUMNS + cx;
        return cx >= 0 && cx < COLUMNS && cy >= 0 && i < offers.size() ? i : -1;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = left(), y = top(), w = w(), h = h();
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x80000000);
        g.fill(x, y, x + w, y + h, body);
        g.fill(x, y, x + w, y + 2, bodyLight);
        g.fill(x, y, x + 2, y + h, bodyLight);
        g.fill(x + w - 2, y, x + w, y + h, bodyDark);
        g.fill(x, y + h - 2, x + w, y + h, bodyDark);
        boolean pale = (body >> 8 & 255) > 180;
        g.drawCenteredString(font, title, x + w / 2, y + 8, pale ? 0xFF2F7A4C : 0xFFFFFFFF);

        int gx = x + SIDE - 3, gy = y + HEAD - 3, gw = COLUMNS * CELL_W + 6, gh = rows() * CELL_H + 6;
        g.fill(gx, gy, gx + gw, gy + gh, bodyDark);
        g.fillGradient(gx + 2, gy + 2, gx + gw - 2, gy + gh - 2, 0xFFFFFFFF, GLASS);

        // Coin plate and delivery flap.
        int fy = y + h - FOOT + 8;
        g.fill(x + SIDE, fy, x + SIDE + 92, fy + 18, 0xFF1B1E21);
        g.fill(x + SIDE + 2, fy + 2, x + SIDE + 90, fy + 9, 0xFF383D42);
        g.fill(x + w - SIDE - 72, fy, x + w - SIDE, fy + 18, 0xFFC9CED1);
        g.fill(x + w - SIDE - 9, fy + 3, x + w - SIDE - 7, fy + 15, 0xFF23272B);
        String marks = ClientWalletCache.balance() + " ◆";
        g.drawString(font, marks, x + w - SIDE - 14 - font.width(marks), fy + 5, INK, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int over = offerAt(mx, my);
        for (int i = 0; i < offers.size(); i++) {
            VendingOffer o = offers.get(i);
            int x = left() + SIDE + i % COLUMNS * CELL_W, y = top() + HEAD + i / COLUMNS * CELL_H;
            boolean canPay = ClientWalletCache.balance() >= o.price();
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x + CELL_W / 2F - 16, y + 3 - (over == i ? 1 : 0), 0);
            pose.scale(2, 2, 1);
            g.renderItem(o.stack(), 0, 0);
            pose.popPose();
            g.fill(x, y + 38, x + CELL_W, y + 40, SHELF);
            if (o.stack().getItem() instanceof DrinkItem) {
                g.fill(x + 3, y + 41, x + CELL_W - 3, y + 51, o.hot() ? HOT : COLD);
                g.drawCenteredString(font, Component.translatable(o.hot() ? "screen.projectzero.vending.hot" : "screen.projectzero.vending.cold"),
                        x + CELL_W / 2, y + 42, 0xFFFFFFFF);
            }
            boolean down = pressed == i && pressedFor > 0;
            g.fill(x + 6, y + 53, x + CELL_W - 6, y + 64, 0xFF6C7478);
            g.fill(x + 7, y + (down ? 55 : 54), x + CELL_W - 7, y + 63, !canPay ? 0xFFB7BDC0 : over == i ? 0xFFB8F5C8 : 0xFF8BE3A4);
            String price = o.price() + " ◆";
            g.drawString(font, price, x + (CELL_W - font.width(price)) / 2, y + 55, canPay ? 0xFF14502A : 0xFF7A8286, false);
        }
        if (over >= 0) {
            ItemStack stack = offers.get(over).stack();
            g.renderTooltip(font, stack, mx, my);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = offerAt(mx, my);
        if (i < 0) return super.mouseClicked(mx, my, button);
        ModNetwork.sendToServer(new VendingBuyPacket(pos, i));
        pressed = i;
        pressedFor = 4;
        return true;
    }

    @Override
    public void tick() {
        if (pressedFor > 0) pressedFor--;
        if (minecraft.level == null || minecraft.player == null || !(minecraft.level.getBlockState(pos).getBlock() instanceof VendingMachineBlock)
                || minecraft.player.distanceToSqr(pos.getCenter()) > 36) onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
