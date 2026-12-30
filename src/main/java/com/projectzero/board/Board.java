package com.projectzero.board;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What a town desk shows: tabs over a list of rows, each with an icon, two lines and up to three buttons
 * (DESIGN-DOCUMENT §16d, §16e). The realtor, builder, auctioneer, arena master and the rest all use this one window;
 * the server writes it and answers its buttons ({@link BoardService}), the client only draws it.
 */
public record Board(Component title, Component subtitle, List<Tab> tabs, String tab, List<Row> rows, Component footer) {
    public static final int MAX_ROWS = 96, MAX_BUTTONS = 3;

    public record Tab(String id, Component label) {}

    public record Button(String id, Component label, boolean enabled) {}

    /** {@code amount} asks the player for a number, starting at {@code suggested}; -1 for a row that needs none. */
    public record Row(String id, ItemStack icon, Component title, Component detail, long suggested, List<Button> buttons) {}

    public static final class Builder {
        private final Component title;
        private Component subtitle = Component.empty(), footer = Component.empty();
        private final List<Tab> tabs = new ArrayList<>();
        private String tab = "";
        private final List<Row> rows = new ArrayList<>();

        public Builder(Component title) { this.title = title; }
        public Builder subtitle(Component c) { subtitle = c; return this; }
        public Builder footer(Component c) { footer = c; return this; }
        public Builder tab(String id, Component label) { tabs.add(new Tab(id, label)); return this; }
        /** The open tab: the one asked for if there is such a tab, else the first. */
        public String open(String wanted) {
            tab = tabs.stream().anyMatch(t -> t.id().equals(wanted)) ? wanted : tabs.isEmpty() ? "" : tabs.get(0).id();
            return tab;
        }
        public Builder row(String id, ItemStack icon, Component title, Component detail, Button... buttons) {
            return row(id, icon, title, detail, -1, buttons);
        }
        public Builder row(String id, ItemStack icon, Component title, Component detail, long suggested, Button... buttons) {
            if (rows.size() < MAX_ROWS) rows.add(new Row(id, icon.copy(), title, detail, suggested, List.of(buttons)));
            return this;
        }
        public Board build() { return new Board(title, subtitle, List.copyOf(tabs), tab, List.copyOf(rows), footer); }
    }

    public static Button button(String id, String key, boolean enabled) {
        return new Button(id, Component.translatable(key), enabled);
    }

    private static void text(RegistryFriendlyByteBuf buf, Component c) { ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, c); }
    private static Component text(RegistryFriendlyByteBuf buf) { return ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf); }

    public void encode(RegistryFriendlyByteBuf buf) {
        text(buf, title);
        text(buf, subtitle);
        text(buf, footer);
        buf.writeVarInt(tabs.size());
        for (Tab t : tabs) { buf.writeUtf(t.id, 32); text(buf, t.label); }
        buf.writeUtf(tab, 32);
        buf.writeVarInt(rows.size());
        for (Row r : rows) {
            buf.writeUtf(r.id, 64);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.icon);
            text(buf, r.title);
            text(buf, r.detail);
            buf.writeLong(r.suggested);
            buf.writeVarInt(r.buttons.size());
            for (Button b : r.buttons) { buf.writeUtf(b.id, 32); text(buf, b.label); buf.writeBoolean(b.enabled); }
        }
    }

    public static Board decode(RegistryFriendlyByteBuf buf) {
        Component title = text(buf), subtitle = text(buf), footer = text(buf);
        List<Tab> tabs = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) tabs.add(new Tab(buf.readUtf(32), text(buf)));
        String tab = buf.readUtf(32);
        List<Row> rows = new ArrayList<>();
        for (int i = Math.min(MAX_ROWS, buf.readVarInt()); i > 0; i--) {
            String id = buf.readUtf(64);
            ItemStack icon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            Component t = text(buf), d = text(buf);
            long amount = buf.readLong();
            List<Button> buttons = new ArrayList<>();
            for (int b = buf.readVarInt(); b > 0; b--) buttons.add(new Button(buf.readUtf(32), text(buf), buf.readBoolean()));
            rows.add(new Row(id, icon, t, d, amount, buttons));
        }
        return new Board(title, subtitle, tabs, tab, rows, footer);
    }
}
