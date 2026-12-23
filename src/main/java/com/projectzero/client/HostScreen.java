package com.projectzero.client;

import com.projectzero.client.menu.FloatingPanel;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.den.shade.ShadeRules;
import com.projectzero.den.shade.Shades;
import com.projectzero.gates.GateRank;
import com.projectzero.network.HostActionPacket;
import com.projectzero.network.HostActionPacket.Action;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncHostPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/** The Umbral Monarch's host: who serves, how strong they are, and the buttons that call them out and send them back. */
public final class HostScreen extends Screen {
    private static final int W = 430, H = 248;
    private static final int PANEL = 0xE00C0A1C, PANEL_DEEP = 0xF0070512;
    private static final int BORDER = 0xFF8A6CFF, BORDER_DIM = 0xFF43357E, GLOW = 0x557A5CFF, DIVIDER = 0x808A6CFF;
    private static final int LABEL = 0xFFB9A8FF, VALUE = 0xFFFFFFFF, MUTED = 0xFF8D88A6, OUT = 0xFF7FE8FF, REST = 0xFFFF7A6B, READY = 0xFF8CF29A;
    private static final int LIST_X = 10, LIST_Y = 32, LIST_W = 205, LIST_H = 184, ROWS = 8, ROW_H = 20;
    private static final int INFO_X = 223, INFO_Y = 32, INFO_W = 197, INFO_H = 184, FOOT_Y = 222;

    private static SyncHostPacket data;

    private float scale = 1F;
    private int left, top, scroll, ticks, sure;
    private UUID selected;
    private Mob doll;
    private String dollKey = "";

    private HostScreen() { super(Component.translatable("screen.projectzero.host.title")); }

    public static void receive(SyncHostPacket packet) {
        data = packet;
        if (packet.open()) FloatingPanel.show(new HostScreen(), W, H);
    }

    @Override
    protected void init() {
        scale = Math.min(1F, Math.min((width - 8F) / W, (height - 8F) / H));
        left = Math.round((width - W * scale) / 2F);
        top = Math.round((height - H * scale) / 2F);
    }

    @Override
    public void tick() {
        if (sure > 0) sure--;
        if (++ticks % 20 == 0) send(Action.REFRESH, HostActionPacket.EVERYONE);
    }

    private static void send(Action action, UUID id) { ModNetwork.sendToServer(new HostActionPacket(action, id)); }

    private SyncHostPacket.Row chosen() {
        List<SyncHostPacket.Row> rows = data.rows();
        for (SyncHostPacket.Row r : rows) if (r.id().equals(selected)) return r;
        if (rows.isEmpty()) return null;
        selected = rows.get(0).id();
        return rows.get(0);
    }

    /** Floating in the world, the window needs no dimmed and blurred background. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (!FloatingPanel.painting()) super.renderBackground(g, mouseX, mouseY, partial);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        double mx = (mouseX - left) / scale, my = (mouseY - top) / scale;
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1F);
        g.fill(-2, -2, W + 2, H + 2, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, -3, -3, W + 6, H + 6);
        g.fill(0, 0, W, H, PANEL);
        g.renderOutline(0, 0, W, H, BORDER);
        g.drawCenteredString(font, title, W / 2, 9, LABEL);
        g.fill(10, 25, W - 10, 26, DIVIDER);
        list(g, mx, my);
        SyncHostPacket.Row r = chosen();
        info(g, r, mx, my);
        g.drawString(font, Component.translatable("screen.projectzero.host.out", data.bossesOut(), data.bossesMost(), data.soldiersOut(), data.soldiersMost()), 12, FOOT_Y + 5, LABEL, false);
        button(g, W - 212, FOOT_Y, 98, 17, Component.translatable("screen.projectzero.host.call_all"), !data.rows().isEmpty(), mx, my);
        button(g, W - 108, FOOT_Y, 98, 17, Component.translatable("screen.projectzero.host.return_all"), data.bossesOut() + data.soldiersOut() > 0, mx, my);
        g.pose().popPose();
        if (r != null) figure(g, r);
    }

    private void list(GuiGraphics g, double mx, double my) {
        g.fill(LIST_X, LIST_Y, LIST_X + LIST_W, LIST_Y + LIST_H, PANEL_DEEP);
        g.renderOutline(LIST_X, LIST_Y, LIST_W, LIST_H, BORDER_DIM);
        List<SyncHostPacket.Row> rows = data.rows();
        long bosses = rows.stream().filter(SyncHostPacket.Row::boss).count();
        g.drawString(font, Component.translatable("screen.projectzero.host.count", bosses, data.bossCap(), rows.size() - bosses, data.soldierCap()), LIST_X + 6, LIST_Y + 6, LABEL, false);
        if (rows.isEmpty()) g.drawWordWrap(font, Component.translatable("message.projectzero.shade.empty"), LIST_X + 16, LIST_Y + 76, LIST_W - 32, MUTED);
        scroll = Math.max(0, Math.min(scroll, rows.size() - ROWS));
        for (int i = 0; i < ROWS && i + scroll < rows.size(); i++) {
            SyncHostPacket.Row r = rows.get(i + scroll);
            int y = LIST_Y + 21 + i * ROW_H;
            if (r.id().equals(selected)) g.fill(LIST_X + 3, y, LIST_X + LIST_W - 6, y + ROW_H - 1, 0x508A6CFF);
            else if (inside(mx, my, LIST_X + 3, y, LIST_W - 9, ROW_H - 1)) g.fill(LIST_X + 3, y, LIST_X + LIST_W - 6, y + ROW_H - 1, 0x308A6CFF);
            if (r.boss()) g.fill(LIST_X + 3, y, LIST_X + 5, y + ROW_H - 1, 0xFFFFC94D);
            g.drawString(font, font.plainSubstrByWidth(name(r).getString(), LIST_W - 34), LIST_X + 9, y + 2, r.boss() ? VALUE : LABEL, false);
            g.drawString(font, grade(r).title().copy().append(Component.literal("  ")).append(state(r)), LIST_X + 9, y + 11, MUTED, false);
            g.drawString(font, r.marked() ? "\u25C6" : "\u25C7", LIST_X + LIST_W - 18, y + 6, r.marked() ? LABEL : MUTED, false);
        }
        if (rows.size() > ROWS) {
            int room = ROWS * ROW_H, bar = Math.max(12, room * ROWS / rows.size()), at = (room - bar) * scroll / (rows.size() - ROWS);
            g.fill(LIST_X + LIST_W - 4, LIST_Y + 21 + at, LIST_X + LIST_W - 2, LIST_Y + 21 + at + bar, BORDER);
        }
    }

    private void info(GuiGraphics g, SyncHostPacket.Row r, double mx, double my) {
        g.fill(INFO_X, INFO_Y, INFO_X + INFO_W, INFO_Y + INFO_H, PANEL_DEEP);
        g.renderOutline(INFO_X, INFO_Y, INFO_W, INFO_H, BORDER_DIM);
        if (r == null) return;
        // A pale violet light behind the figure, or its dark skin would drown in the dark panel.
        for (int i = 0; i < 10; i++) g.fill(INFO_X + 6 + i * 3, INFO_Y + 20 + i * 2, INFO_X + 98 - i * 3, INFO_Y + 116 - i, 0x127C66D8);
        g.drawCenteredString(font, font.plainSubstrByWidth(name(r).getString(), INFO_W - 10), INFO_X + INFO_W / 2, INFO_Y + 6, VALUE);
        int x = INFO_X + 102, y = INFO_Y + 24;
        ShadeRules.Grade grade = grade(r);
        line(g, x, y, "screen.projectzero.host.rank", GateRank.values()[Math.min(r.rank(), GateRank.values().length - 1)].name());
        g.drawString(font, grade.title(), x, y + 12, VALUE, false);
        line(g, x, y + 28, "screen.projectzero.host.health", Integer.toString(r.health()));
        line(g, x, y + 40, "screen.projectzero.host.attack", Integer.toString(r.attack()));
        line(g, x, y + 52, "screen.projectzero.host.kills", grade.next() == grade ? Integer.toString(r.kills()) : r.kills() + "/" + grade.next().kills);
        float f = grade.next() == grade ? 1F : Math.min(1F, (r.kills() - grade.kills) / (float) (grade.next().kills - grade.kills));
        g.fill(x, y + 64, x + 84, y + 67, 0xFF231C40);
        g.fill(x, y + 64, x + Math.round(84 * Math.max(0, f)), y + 67, BORDER);
        g.drawString(font, state(r), x, y + 73, VALUE, false);
        button(g, INFO_X + 8, INFO_Y + 122, INFO_W - 16, 17, Component.translatable(r.state() == 0 ? "screen.projectzero.host.return" : "screen.projectzero.host.call"), r.state() != 1, mx, my);
        button(g, INFO_X + 8, INFO_Y + 142, INFO_W - 16, 17, Component.translatable(r.marked() ? "screen.projectzero.host.unmark" : "screen.projectzero.host.mark"), true, mx, my);
        button(g, INFO_X + 8, INFO_Y + 162, INFO_W - 16, 17, Component.translatable(sure > 0 ? "screen.projectzero.host.release_sure" : "screen.projectzero.host.release"), true, mx, my);
    }

    /** The chosen shade itself, in its dark skin, turned a little towards the reader. */
    private void figure(GuiGraphics g, SyncHostPacket.Row r) {
        if (minecraft == null || minecraft.level == null) return;
        String key = r.type() + "/" + r.grade();
        if (!key.equals(dollKey)) {
            drop();
            dollKey = key;
            doll = BuiltInRegistries.ENTITY_TYPE.get(r.type()).create(minecraft.level) instanceof Mob m ? m : null;
            if (doll instanceof DenBossEntity b) {
                b.setGrade(grade(r), Component.empty(), 20, 1);
                b.setCustomNameVisible(false);
                b.setCustomName(null);
            } else if (doll != null) Shades.seen(doll.getId(), r.grade() + 1);
        }
        if (doll == null) return;
        doll.refreshDimensions();
        doll.tickCount = ticks;
        doll.yBodyRot = doll.yBodyRotO = doll.yHeadRot = doll.yHeadRotO = 205;
        doll.setYRot(205);
        doll.yRotO = 205;
        int x0 = at(left, INFO_X + 5), y0 = at(top, INFO_Y + 19), x1 = at(left, INFO_X + 100), y1 = at(top, INFO_Y + 117);
        float size = Math.min((y1 - y0) * 0.8F / Math.max(0.6F, doll.getBbHeight()), (x1 - x0) * 0.8F / Math.max(0.6F, doll.getBbWidth()));
        InventoryScreen.renderEntityInInventory(g, (x0 + x1) / 2F, y1 - 8 * scale, size, new Vector3f(), new Quaternionf().rotationZ((float) Math.PI).rotateX(-0.12F), null, doll);
    }

    private int at(int edge, int v) { return Math.round(edge + v * scale); }

    private void drop() {
        if (doll != null) Shades.unseen(doll.getId());
        doll = null;
        dollKey = "";
    }

    @Override public void removed() { drop(); }

    private static Component name(SyncHostPacket.Row r) { return BuiltInRegistries.ENTITY_TYPE.get(r.type()).getDescription(); }
    private static ShadeRules.Grade grade(SyncHostPacket.Row r) { return ShadeRules.Grade.of(r.grade()); }

    private static Component state(SyncHostPacket.Row r) {
        return switch (r.state()) {
            case 0 -> Component.translatable("shade.projectzero.state.out").withColor(OUT);
            case 1 -> Component.translatable("shade.projectzero.state.resting", r.number()).withColor(REST);
            default -> Component.translatable("shade.projectzero.state.ready", r.number()).withColor(READY);
        };
    }

    private void line(GuiGraphics g, int x, int y, String label, String value) {
        g.drawString(font, Component.translatable(label), x, y, LABEL, false);
        g.drawString(font, value, x + 84 - font.width(value), y, VALUE, false);
    }

    private static boolean inside(double x, double y, int rx, int ry, int rw, int rh) { return x >= rx && x < rx + rw && y >= ry && y < ry + rh; }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component text, boolean active, double mx, double my) {
        boolean hover = active && inside(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, hover ? 0x608A6CFF : PANEL);
        g.renderOutline(x, y, w, h, !active ? BORDER_DIM : hover ? VALUE : BORDER);
        g.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, active ? hover ? VALUE : LABEL : MUTED);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = (mouseX - left) / scale, my = (mouseY - top) / scale;
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        for (int i = 0; i < ROWS && i + scroll < data.rows().size(); i++) {
            if (!inside(mx, my, LIST_X + 3, LIST_Y + 21 + i * ROW_H, LIST_W - 9, ROW_H - 1)) continue;
            SyncHostPacket.Row r = data.rows().get(i + scroll);
            sure = 0;
            selected = r.id();
            if (mx > LIST_X + LIST_W - 24) send(Action.MARK, r.id());
            return click();
        }
        if (inside(mx, my, W - 212, FOOT_Y, 98, 17)) {
            send(Action.CALL_ALL, HostActionPacket.EVERYONE);
            return click();
        }
        if (inside(mx, my, W - 108, FOOT_Y, 98, 17)) {
            send(Action.RETURN_ALL, HostActionPacket.EVERYONE);
            return click();
        }
        SyncHostPacket.Row r = chosen();
        if (r == null) return super.mouseClicked(mouseX, mouseY, button);
        if (inside(mx, my, INFO_X + 8, INFO_Y + 122, INFO_W - 16, 17) && r.state() != 1) {
            send(Action.CALL_OR_RETURN, r.id());
            return click();
        }
        if (inside(mx, my, INFO_X + 8, INFO_Y + 142, INFO_W - 16, 17)) {
            send(Action.MARK, r.id());
            return click();
        }
        if (inside(mx, my, INFO_X + 8, INFO_Y + 162, INFO_W - 16, 17)) {
            if (sure > 0) send(Action.RELEASE, r.id());
            sure = sure > 0 ? 0 : 60;
            return click();
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll += scrollY < 0 ? 1 : -1;
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
}
