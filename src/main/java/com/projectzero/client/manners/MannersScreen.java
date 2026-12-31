package com.projectzero.client.manners;

import com.projectzero.client.ModKeyBindings;
import com.projectzero.client.SystemUi;
import com.projectzero.manners.Gesture;
import com.projectzero.manners.WalkStyle;
import com.projectzero.network.GesturePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.WalkStylePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** The Manners window (§48): pick how you walk, seen on yourself as you point at it, and make a gesture. */
public class MannersScreen extends Screen {
    private static final int W = 344, H = 206, ROW = 18;
    private static final int WALK_X = 12, WALK_W = 92, DOLL_X = 112, DOLL_W = 78, GEST_X = 198, GEST_W = 66;
    private static final int TOP = 42;

    private static final List<WalkStyle> WALKS = new ArrayList<>(List.of(WalkStyle.values()));
    private static final List<Gesture> GESTURES = new ArrayList<>();
    static {
        WALKS.remove(WalkStyle.HURT);
        for (Gesture g : Gesture.values()) if (g.forPlayers) GESTURES.add(g);
    }

    /** The walk being shown on the figure, or null while the world is drawn. Read by {@link PlayerLife}. */
    static WalkStyle previewStyle;
    static float previewStride;

    private WalkStyle shown;
    private final long opened = net.minecraft.Util.getMillis();

    public MannersScreen() { super(Component.translatable("manners.projectzero.title")); }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x50040810); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        int x = left(), y = top();
        SystemUi.window(g, font, x, y, W, H, getTitle().getString());
        WalkStyle own = PlayerManners.walk(player);
        g.drawString(font, Component.translatable("manners.projectzero.walk"), x + WALK_X, y + TOP - 11, SystemUi.LABEL, false);
        g.drawString(font, Component.translatable("manners.projectzero.gestures"), x + GEST_X, y + TOP - 11, SystemUi.LABEL, false);
        WalkStyle pointed = null;
        for (int i = 0; i < WALKS.size(); i++) {
            WalkStyle s = WALKS.get(i);
            int ry = y + TOP + i * ROW;
            boolean over = SystemUi.over(mx, my, x + WALK_X, ry, WALK_W, ROW - 2);
            if (over) pointed = s;
            SystemUi.row(g, x + WALK_X, ry, WALK_W, ROW - 2, over, false);
            g.drawString(font, Component.translatable(s.key()), x + WALK_X + 7, ry + 4, s == own ? SystemUi.HIGHLIGHT : SystemUi.VALUE, false);
        }
        SystemUi.inset(g, x + DOLL_X, y + TOP, DOLL_W, WALKS.size() * ROW - 2);
        shown = pointed != null ? pointed : own;
        doll(g, player, x + DOLL_X + DOLL_W / 2F, y + TOP + WALKS.size() * ROW / 2F);
        for (int i = 0; i < GESTURES.size(); i++) {
            SystemUi.button(g, font, x + GEST_X + i % 2 * (GEST_W + 2), y + TOP + i / 2 * ROW, GEST_W, ROW - 2,
                    Component.translatable(GESTURES.get(i).key()).getString(), mx, my, true);
        }
        g.drawCenteredString(font, Component.translatable("manners.projectzero.hint"), x + W / 2, y + H - 14, SystemUi.MUTED);
    }

    private void doll(GuiGraphics g, LocalPlayer p, float cx, float cy) {
        float bodyRot = p.yBodyRot, bodyRotO = p.yBodyRotO, yRot = p.getYRot(), xRot = p.getXRot(), headO = p.yHeadRotO, head = p.yHeadRot;
        p.yBodyRot = p.yBodyRotO = 180F;
        p.setYRot(180F);
        p.setXRot(0F);
        p.yHeadRot = p.yHeadRotO = 180F;
        float seconds = (net.minecraft.Util.getMillis() - opened) / 1000F;
        previewStyle = shown;
        previewStride = seconds * 9.0F;
        try {
            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).rotateY(Mth.sin(seconds * 0.5F) * 0.7F);
            InventoryScreen.renderEntityInInventory(g, cx, cy, 48F, new Vector3f(0F, p.getBbHeight() / 2F, 0F), pose, null, p);
        } finally {
            previewStyle = null;
            p.yBodyRot = bodyRot;
            p.yBodyRotO = bodyRotO;
            p.setYRot(yRot);
            p.setXRot(xRot);
            p.yHeadRotO = headO;
            p.yHeadRot = head;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), y = top();
        for (int i = 0; button == 0 && i < WALKS.size(); i++) {
            if (!SystemUi.over(mx, my, x + WALK_X, y + TOP + i * ROW, WALK_W, ROW - 2)) continue;
            ModNetwork.sendToServer(new WalkStylePacket(0, WALKS.get(i).ordinal()));
            click();
            return true;
        }
        for (int i = 0; button == 0 && i < GESTURES.size(); i++) {
            if (!SystemUi.over(mx, my, x + GEST_X + i % 2 * (GEST_W + 2), y + TOP + i / 2 * ROW, GEST_W, ROW - 2)) continue;
            ModNetwork.sendToServer(new GesturePacket(0, GESTURES.get(i).ordinal(), 0));
            click();
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.3F));
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ModKeyBindings.OPEN_MANNERS.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
