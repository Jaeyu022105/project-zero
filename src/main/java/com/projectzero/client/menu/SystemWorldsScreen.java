package com.projectzero.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelSummary;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.function.Consumer;

/**
 * The world list as a System window. It is still the vanilla screen and list underneath (loading, locks,
 * broken saves, backups, delete, edit, re-create all stay vanilla); only the layout and drawing are ours.
 */
public final class SystemWorldsScreen extends SelectWorldScreen {
    private static final ResourceLocation NO_ICON = ResourceLocation.withDefaultNamespace("textures/misc/unknown_server.png");
    private static final ResourceLocation SUNSET = ProjectZero.id("textures/gui/menu/sunset.png");
    private static final Field SUMMARY = field("summary"), ICON = field("icon");
    private static final int ITEM = 46;

    private Rows list;
    private LevelSummary picked;
    private int x, y, w, h;

    public SystemWorldsScreen(Screen parent) {
        super(parent);
    }

    private static Field field(String name) {
        try {
            Field f = WorldSelectionList.WorldListEntry.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    protected void init() {
        w = Math.min(460, width - 16);
        h = Math.min(316, height - 14);
        x = (width - w) / 2;
        y = (height - h) / 2;
        int in = w - 28, left = x + 14, bottom = y + h - 56;
        searchBox = new EditBox(font, left + 6, y + 38, in - 12, 10, searchBox, Component.translatable("selectWorld.search"));
        searchBox.setBordered(false);
        searchBox.setHint(Component.translatable("screen.projectzero.worlds.search").withColor(SystemUi.MUTED & 0xFFFFFF));
        addWidget(searchBox);
        Rows old = list;
        list = addRenderableWidget(new Rows(this, minecraft, in, bottom - 6 - (y + 54), y + 54, searchBox.getValue(), old));
        list.setX(left);
        searchBox.setResponder(list::updateFilter);
        int half = (in - 6) / 2, small = (in - 12) / 4;
        button(left, bottom, half, null, () -> picked != null && picked.primaryActionActive(), WorldSelectionList.WorldListEntry::joinWorld);
        addRenderableWidget(SysButton.plain(left + half + 6, bottom, half, 20, Component.translatable("selectWorld.create"), () -> CreateWorldScreen.openFresh(minecraft, this)));
        button(left, bottom + 25, small, "selectWorld.edit", () -> picked != null && picked.canEdit(), WorldSelectionList.WorldListEntry::editWorld);
        button(left + small + 4, bottom + 25, small, "selectWorld.delete", () -> picked != null && picked.canDelete(), WorldSelectionList.WorldListEntry::deleteWorld);
        button(left + 2 * (small + 4), bottom + 25, small, "selectWorld.recreate", () -> picked != null && picked.canRecreate(), WorldSelectionList.WorldListEntry::recreateWorld);
        addRenderableWidget(SysButton.plain(left + 3 * (small + 4), bottom + 25, small, 20, Component.translatable("gui.back"), this::onClose));
        updateButtonStatus(null);
    }

    private void button(int bx, int by, int bw, @Nullable String key, java.util.function.BooleanSupplier usable, Consumer<WorldSelectionList.WorldListEntry> action) {
        Component text = key == null ? LevelSummary.PLAY_WORLD : Component.translatable(key);
        addRenderableWidget(new SysButton(bx, by, bw, 20, text, SysButton.Look.PLAIN, () -> false, usable, () -> list.getSelectedOpt().ifPresent(action)));
    }

    @Override
    public void updateButtonStatus(@Nullable LevelSummary summary) {
        picked = summary;
    }

    @Override
    public void removed() {
        if (list != null) list.children().forEach(WorldSelectionList.Entry::close);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        MenuBackdrop.draw(g, width, height);
        SystemUi.systemFrame(g, font, x, y, w, h, title.getString());
        SystemUi.inset(g, x + 14, y + 33, w - 28, 17);
        if (searchBox.isFocused()) g.renderOutline(x + 14, y + 33, w - 28, 17, SystemUi.BORDER);
        SystemUi.divider(g, x + 12, y + h - 60, w - 24);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g, mx, my, partial);
        for (var r : renderables) r.render(g, mx, my, partial);
        searchBox.render(g, mx, my, partial);
    }

    /** The vanilla list with our rows. */
    private static final class Rows extends WorldSelectionList {
        Rows(SelectWorldScreen screen, Minecraft mc, int w, int h, int y, String filter, @Nullable Rows old) {
            super(screen, mc, w, h, y, ITEM, filter, old);
        }

        @Override
        public int getRowWidth() {
            return width - 12;
        }

        @Override
        public int getRowLeft() {
            return getX();
        }

        @Override
        protected int getScrollbarPosition() {
            return getX() + width - 6;
        }

        @Override
        protected void renderListBackground(GuiGraphics g) {}

        @Override
        protected void renderListSeparators(GuiGraphics g) {}

        @Override
        protected void renderItem(GuiGraphics g, int mx, int my, float partial, int index, int left, int top, int w, int h) {
            WorldSelectionList.Entry entry = getEntry(index);
            if (!(entry instanceof WorldSelectionList.WorldListEntry)) {
                entry.render(g, index, top, left, w, h, mx, my, false, partial);
                return;
            }
            LevelSummary world;
            FaviconTexture icon;
            try {
                world = (LevelSummary) SUMMARY.get(entry);
                icon = (FaviconTexture) ICON.get(entry);
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException(ex);
            }
            var font = minecraft.font;
            boolean chosen = isSelectedItem(index), hot = getHovered() == entry;
            top -= 2;
            h = ITEM - 4;
            g.fill(left, top, left + w, top + h, chosen ? SystemUi.ROW_HOVER : hot ? 0xFF12293C : SystemUi.ROW);
            g.renderOutline(left, top, w, h, chosen || hot ? SystemUi.BORDER : SystemUi.BORDER_DIM);
            if (chosen) g.fill(left + 1, top + 1, left + 3, top + h - 1, SystemUi.BORDER);
            // A world without a picture yet shows the gate.
            int ix = left + 7, iy = top + 5, iw = 48, ih = 32;
            boolean none = icon.textureLocation().equals(NO_ICON);
            RenderSystem.enableBlend();
            if (none) g.blit(SUNSET, ix, iy, iw, ih, 118F, 44F, 78, 92, 256, 256);
            else g.blit(icon.textureLocation(), ix, iy, iw, ih, 0F, 10F, 64, 43, 64, 64);
            RenderSystem.disableBlend();
            g.renderOutline(ix, iy, iw, ih, SystemUi.BORDER_DIM);

            int tx = ix + iw + 9, room = left + w - 78 - tx;
            String name = world.getLevelName().isBlank() ? world.getLevelId() : world.getLevelName();
            g.drawString(font, font.plainSubstrByWidth(name, room), tx, top + 6, chosen ? SystemUi.HIGHLIGHT : SystemUi.VALUE, false);
            g.drawString(font, font.plainSubstrByWidth(played(world.getLastPlayed()), room), tx, top + 18, SystemUi.MUTED, false);
            boolean broken = world.isLocked() || !world.isCompatible() || world.requiresManualConversion();
            var info = font.split(world.getInfo(), room + (WorldFacts.of(world).isEmpty() ? 60 : 0));
            if (!info.isEmpty()) g.drawString(font, info.get(0), tx, top + 29, broken ? SystemUi.DANGER : SystemUi.MUTED, false);

            WorldFacts.of(world).ifPresent(hunter -> {
                int c = WorldFacts.color(hunter.rank()), bx = left + getRowWidth() - 32, by = iy + 4;
                String lv = "LV " + hunter.level();
                g.drawString(font, lv, bx - 8 - font.width(lv), by + 8, SystemUi.LABEL, false);
                g.fill(bx, by, bx + 24, by + 24, 0x30000000 | c & 0xFFFFFF);
                g.renderOutline(bx, by, 24, 24, c);
                g.pose().pushPose();
                g.pose().translate(bx + 12.5F, by + 5F, 0F);
                g.pose().scale(2F, 2F, 1F);
                g.drawString(font, hunter.rank().name(), -font.width(hunter.rank().name()) / 2, 0, c, false);
                g.pose().popPose();
            });
        }

        private static String played(long when) {
            if (when <= 0L) return Component.translatable("screen.projectzero.worlds.never").getString();
            var at = Instant.ofEpochMilli(when).atZone(ZoneId.systemDefault());
            String time = at.format(DateTimeFormatter.ofPattern("HH:mm"));
            LocalDate day = at.toLocalDate(), today = LocalDate.now();
            if (day.equals(today)) return Component.translatable("screen.projectzero.worlds.today", time).getString();
            if (day.equals(today.minusDays(1))) return Component.translatable("screen.projectzero.worlds.yesterday", time).getString();
            return Component.translatable("screen.projectzero.worlds.date", day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))).getString();
        }
    }
}
