package com.projectzero.client.magic;

import com.mojang.blaze3d.platform.InputConstants;
import com.projectzero.ProjectZero;
import com.projectzero.client.ModKeyBindings;
import com.projectzero.magic.CatalystItem;
import com.projectzero.magic.TestWandItem;
import com.projectzero.network.CastInputPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SwitchPresetPacket;
import com.projectzero.network.TestWandPacket;
import com.projectzero.network.WardPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Catalyst input (MAGIC-COMBAT-PLAN §3a, §3b, §5a). Holding a wand or staff:
 * left-click press/release drives the strike (tap = Mana Bolt chain, hold = Piercing Ray charge,
 * or the spell loaded from the wheel); right-click holds the Lattice Ward; Z/X/C/V releases are
 * sent so slotted charge spells can be held. The server decides everything; this only reports keys.
 * Creative test wand: shift + right-click cycles its mode, shift + scroll the test level
 * (ctrl for steps of 10), shift + middle-click toggles wand/staff scale.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientMagicInput {
    private ClientMagicInput() {}

    private static boolean strikeDown;
    private static boolean warding;
    private static final boolean[] slotDown = new boolean[4];
    private static int rHeld;
    /** The tome page source held down (0 = none). */
    private static int tomeSource;
    /** Hold R this long with a catalyst to open the spell wheel; shorter is a preset tap (§3e). */
    private static final int WHEEL_HOLD_TICKS = 5;

    private static boolean holdingCatalyst(LocalPlayer player) {
        return player != null && CatalystItem.isCatalyst(player.getMainHandItem());
    }

    private static boolean shift() {
        long win = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(win, GLFW.GLFW_KEY_LEFT_SHIFT) || InputConstants.isKeyDown(win, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private static boolean ctrl() {
        long win = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(win, GLFW.GLFW_KEY_LEFT_CONTROL) || InputConstants.isKeyDown(win, GLFW.GLFW_KEY_RIGHT_CONTROL);
    }

    private static boolean testWand(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof TestWandItem;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!holdingCatalyst(player) || mc.screen != null) return;
        if (SpellWheel.isOpen() && (event.isAttack() || event.isUseItem())) {
            // The wheel is open: no attacks or wards (§3e.5).
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        if (event.isAttack()) {
            // A catalyst never swings or mines: left-click is the strike (§3a).
            event.setCanceled(true);
            event.setSwingHand(false);
            if (!strikeDown) {
                strikeDown = true;
                ModNetwork.sendToServer(new CastInputPacket(CastInputPacket.SOURCE_STRIKE, true));
            }
        } else if (event.isUseItem()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (testWand(player) && shift() && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
                ModNetwork.sendToServer(new TestWandPacket(TestWandPacket.CYCLE_MODE, 0));
            }
        } else if (event.isPickBlock() && testWand(player) && shift()) {
            event.setCanceled(true);
            ModNetwork.sendToServer(new TestWandPacket(TestWandPacket.TOGGLE_SCALE, 0));
        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;
        double d = event.getDeltaY();
        if (d == 0) return;
        if (SpellWheel.isOpen()) {
            // Scroll cycles spells inside the hovered segment instead of the hotbar.
            event.setCanceled(true);
            SpellWheel.scroll(d > 0 ? -1 : 1);
            return;
        }
        if (!testWand(player) || !shift()) return;
        event.setCanceled(true);
        int step = (d > 0 ? 1 : -1) * (ctrl() ? 10 : 1);
        ModNetwork.sendToServer(new TestWandPacket(TestWandPacket.LEVEL, step));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.getConnection() == null) {
            strikeDown = false;
            warding = false;
            return;
        }
        boolean blocked = mc.screen != null || mc.isPaused() || !player.isAlive();

        // Strike release: the server needs it to tell a tap from a hold.
        if (strikeDown && (blocked || SpellWheel.isOpen() || !mc.options.keyAttack.isDown() || !holdingCatalyst(player))) {
            strikeDown = false;
            ModNetwork.sendToServer(new CastInputPacket(CastInputPacket.SOURCE_STRIKE, false));
        }

        // Ward: held right-click with a catalyst (shift + right-click is the test wand's mode switch).
        // Spell wheel: hold R (0.25 s) with a catalyst; a tap still cycles presets (§3e).
        boolean rDown = !blocked && holdingCatalyst(player) && ModKeyBindings.CYCLE_PRESET.isDown();
        if (rDown) {
            rHeld++;
            if (rHeld >= WHEEL_HOLD_TICKS && !SpellWheel.isOpen()) SpellWheel.openWheel(player);
        } else if (rHeld > 0) {
            if (SpellWheel.isOpen()) SpellWheel.closeWheel(!blocked);
            else if (!blocked && holdingCatalyst(player)) ModNetwork.sendToServer(new SwitchPresetPacket(-1));
            rHeld = 0;
        }

        boolean wantWard = !blocked && !SpellWheel.isOpen() && holdingCatalyst(player) && mc.options.keyUse.isDown()
                && !(testWand(player) && shift());
        if (wantWard != warding) {
            warding = wantWard;
            ModNetwork.sendToServer(new WardPacket(wantWard));
        }

        // Tome key: press picks the page (Shift = page 2), release lets charged tome spells fire.
        boolean tomeDown = !blocked && !SpellWheel.isOpen() && holdingCatalyst(player) && ModKeyBindings.TOME.isDown();
        if (tomeDown && tomeSource == 0) {
            tomeSource = shift() ? CastInputPacket.SOURCE_TOME_2 : CastInputPacket.SOURCE_TOME_1;
            ModNetwork.sendToServer(new CastInputPacket(tomeSource, true));
        } else if (!tomeDown && tomeSource != 0) {
            ModNetwork.sendToServer(new CastInputPacket(tomeSource, false));
            tomeSource = 0;
        }

        // Slot releases (presses go through the normal skill packet).
        for (int i = 0; i < slotDown.length && i < ModKeyBindings.SKILL_KEYS.length; i++) {
            boolean down = !blocked && ModKeyBindings.SKILL_KEYS[i].isDown();
            if (slotDown[i] && !down) ModNetwork.sendToServer(new CastInputPacket(i + 1, false));
            slotDown[i] = down;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        strikeDown = false;
        warding = false;
        rHeld = 0;
        tomeSource = 0;
        java.util.Arrays.fill(slotDown, false);
        SpellWheel.closeWheel(false);
        ClientWheelCache.clear();
    }

    /** True while the local player holds a catalyst (other input code steps aside). */
    public static boolean active() {
        LocalPlayer player = Minecraft.getInstance().player;
        return holdingCatalyst(player);
    }
}
