package com.projectzero.client;

import com.projectzero.guilds.GuildRules;
import com.projectzero.network.GuildActionPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;

/**
 * System-styled Guild Founding window opened from the Association Receptionist (§23d).
 * Founder enters a unique guild name (3-24 chars) and 2-4 letter tag while holding a banner emblem.
 * TODO(claude-art): decorative guild charter emblem frame & wax seal graphic.
 */
public class FoundGuildScreen extends Screen {
    private static final int W = 256;
    private static final int H = 162;

    private static final int PANEL = 0xE80A1220;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int GLOW = 0x553FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int MUTED = 0xFF8090A0;
    private static final int HIGHLIGHT = 0xFFFFD34D;

    private final long foundingFee;
    private EditBox nameBox;
    private EditBox tagBox;

    public FoundGuildScreen(long foundingFee) {
        super(Component.literal("Found a Guild"));
        this.foundingFee = foundingFee;
    }

    @Override
    protected void init() {
        int x = (width - W) / 2;
        int y = (height - H) / 2;

        nameBox = new EditBox(font, x + 16, y + 48, W - 32, 18, Component.literal("Guild Name"));
        nameBox.setMaxLength(GuildRules.NAME_MAX_LEN);
        nameBox.setHint(Component.literal("Guild Name (3-24 chars)"));
        addRenderableWidget(nameBox);

        tagBox = new EditBox(font, x + 16, y + 84, 90, 18, Component.literal("Tag"));
        tagBox.setMaxLength(GuildRules.TAG_MAX_LEN);
        tagBox.setHint(Component.literal("TAG (2-4)"));
        addRenderableWidget(tagBox);

        addRenderableWidget(Button.builder(Component.literal("FOUND (" + foundingFee + " Marks)"), btn -> {
            String name = nameBox.getValue().trim();
            String tag = tagBox.getValue().trim().toUpperCase();
            ModNetwork.sendToServer(GuildActionPacket.foundGuild(name, tag));
            onClose();
        }).bounds(x + 16, y + H - 30, 150, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Cancel"), btn -> onClose())
                .bounds(x + 174, y + H - 30, 66, 20).build());

        setInitialFocus(nameBox);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = (width - W) / 2;
        int y = (height - H) / 2;
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, W + 6, H + 6);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, BORDER);
        g.fill(x, y, x + W, y + H, PANEL);
        g.drawCenteredString(font, "GUILD REGISTRY", width / 2, y + 10, LABEL);
        g.fill(x + 12, y + 24, x + W - 12, y + 25, 0x803FD0FF);

        g.drawString(font, "Guild Name", x + 16, y + 36, LABEL, false);
        g.drawString(font, "Tag (2-4 letters)", x + 16, y + 72, LABEL, false);

        // Emblem banner preview slot (TODO(claude-art): ornate emblem frame)
        int ex = x + 132, ey = y + 76;
        g.fill(ex, ey, ex + 108, ey + 34, 0xFF0E1B2B);
        g.renderOutline(ex, ey, 108, 34, 0xFF1F5A78);
        ItemStack banner = ItemStack.EMPTY;
        if (minecraft != null && minecraft.player != null) {
            if (minecraft.player.getMainHandItem().getItem() instanceof BannerItem) {
                banner = minecraft.player.getMainHandItem();
            } else if (minecraft.player.getOffhandItem().getItem() instanceof BannerItem) {
                banner = minecraft.player.getOffhandItem();
            }
        }
        if (!banner.isEmpty()) {
            g.renderItem(banner, ex + 6, ey + 9);
            g.drawString(font, "Emblem ready", ex + 26, ey + 13, 0xFF7BFFB0, false);
        } else {
            g.drawString(font, "Hold a banner", ex + 8, ey + 8, HIGHLIGHT, false);
            g.drawString(font, "for emblem", ex + 8, ey + 19, MUTED, false);
        }

        g.drawString(font, "Req: C Rank+, Friendly Standing, Banner", x + 16, y + 114, MUTED, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
