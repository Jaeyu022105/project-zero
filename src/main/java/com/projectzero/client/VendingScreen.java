package com.projectzero.client;

import com.projectzero.city.VendingOffer;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.VendingBuyPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Plain first-pass vending menu. TODO(claude-art): replace the plain rows with the vending screen art. */
public final class VendingScreen extends Screen {
    private final BlockPos pos;
    private final List<VendingOffer> offers;

    public VendingScreen(BlockPos pos, List<VendingOffer> offers) {
        super(Component.translatable("screen.projectzero.vending.title"));
        this.pos = pos.immutable();
        this.offers = List.copyOf(offers);
    }

    @Override
    protected void init() {
        int width = 220, left = (this.width - width) / 2, top = Math.max(25, (this.height - 230) / 2);
        for (int i = 0; i < offers.size(); i++) {
            int index = i, y = top + 30 + i * 31;
            VendingOffer offer = offers.get(i);
            Component label = offer.stack().isEmpty() ? Component.literal(offer.itemId().toString())
                    : offer.stack().getHoverName().copy();
            Component buttonText = label.copy().append(" ×").append(String.valueOf(offer.count()))
                    .append("  ·  ").append(String.valueOf(offer.price())).append(" ")
                    .append(Component.translatable("currency.projectzero.name"));
            addRenderableWidget(Button.builder(buttonText, b -> ModNetwork.sendToServer(new VendingBuyPacket(pos, index)))
                    .bounds(left, y, width, 26).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        int width = 244, left = (this.width - width) / 2, top = Math.max(18, (this.height - 246) / 2);
        g.fill(left, top, left + width, top + 246, 0xEE18202A);
        g.fill(left + 2, top + 2, left + width - 2, top + 24, 0xFF344150);
        g.drawCenteredString(font, title, this.width / 2, top + 8, 0xFFFFFFFF);
        for (int i = 0; i < offers.size(); i++) {
            VendingOffer offer = offers.get(i);
            var stack = offer.stack();
            if (!stack.isEmpty()) {
                int y = top + 31 + i * 31;
                g.renderItem(stack, left + 6, y + 2);
                g.renderItemDecorations(font, stack, left + 6, y + 2);
                g.drawString(font, Component.translatable("screen.projectzero.vending.stock", offer.stock()), left + 184, y + 10, 0xFFB9C7D5);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
