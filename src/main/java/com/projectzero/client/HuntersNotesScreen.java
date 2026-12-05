package com.projectzero.client;

import com.projectzero.network.SyncNotesPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Plain System-style Hunter's Notes bestiary screen opened via {@code /pz notes}.
 * Lists every mob the player has studied (5 kills) with its kind, weaknesses, resistances, and immunities.
 *
 * <p>TODO(claude-art): polish layout, icons, and tab/scroll styling.
 */
public class HuntersNotesScreen extends Screen {
    private static final int W = 320;
    private static final int H = 210;
    private int scrollOffset = 0;

    protected HuntersNotesScreen() {
        super(Component.translatable("screen.projectzero.hunters_notes"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new HuntersNotesScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, ClientNotesCache.entries().size() - 6);
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int left = (this.width - W) / 2;
        int top = (this.height - H) / 2;

        g.fill(left, top, left + W, top + H, 0xE608121E);
        g.renderOutline(left, top, W, H, 0xFF3FD0FF);
        g.drawCenteredString(this.font, this.title, left + W / 2, top + 10, 0xFF7BE4FF);
        g.fill(left + 10, top + 24, left + W - 10, top + 25, 0x663FD0FF);

        List<SyncNotesPacket.Entry> entries = ClientNotesCache.entries();
        if (entries.isEmpty()) {
            g.drawCenteredString(this.font,
                    Component.translatable("screen.projectzero.hunters_notes.empty"),
                    left + W / 2, top + H / 2 - 4, 0xFF8EA8BC);
            return;
        }

        int y = top + 32;
        int end = Math.min(entries.size(), scrollOffset + 6);
        for (int i = scrollOffset; i < end; i++) {
            SyncNotesPacket.Entry e = entries.get(i);
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(e.entityId());
            String mobName = type != null ? type.getDescription().getString() : e.entityId().getPath();
            g.drawString(this.font, mobName + "  [" + e.kind() + "]", left + 14, y, 0xFFEAF6FF, false);
            String weak = e.weak().isEmpty() ? "-" : String.join(", ", e.weak());
            String res = e.resist().isEmpty() ? "-" : String.join(", ", e.resist());
            String imm = e.immune().isEmpty() ? "" : " | Immune: " + String.join(", ", e.immune());
            g.drawString(this.font,
                    this.font.plainSubstrByWidth("Weak: " + weak + " | Resist: " + res + imm, W - 28),
                    left + 18, y + 11, 0xFF9AC2D8, false);
            y += 28;
        }
    }
}
