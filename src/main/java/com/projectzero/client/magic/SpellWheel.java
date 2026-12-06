package com.projectzero.client.magic;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import com.projectzero.magic.CastType;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.SpellSpec;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellWheelDataPacket;
import com.projectzero.network.SpellWheelPacket;
import com.projectzero.skills.Skill;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The GTA-style spell wheel (MAGIC-COMBAT-PLAN §3e). Opens while {@code R} is held with a catalyst;
 * it is a HUD layer, not a screen, so the world and the player keep running (no slowdown for
 * anyone): you move at half speed, and mouse movement steers the selector instead of the view.
 * 8 role segments, scroll cycles spells inside the hovered one, releasing {@code R} loads the pick.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SpellWheel {
    private SpellWheel() {}

    private static final int SEGMENTS = SpellSpec.Role.values().length;
    /** Selector travel (degrees of mouse look) before a segment is picked, and its cap. */
    private static final float DEADZONE = 3.5F, MAX_TRAVEL = 14F;
    private static final int OPEN_TICKS = 4;

    private static boolean open;
    private static int age;
    private static float lockedYaw, lockedPitch;
    private static float cx, cy;
    private static int hovered = -1, lastHovered = -1;
    private static final Map<SpellSpec.Role, Integer> pick = new EnumMap<>(SpellSpec.Role.class);
    private static boolean installed;

    public static boolean isOpen() {
        return open;
    }

    static void openWheel(LocalPlayer player) {
        if (open) return;
        open = true;
        age = 0;
        cx = cy = 0;
        hovered = lastHovered = -1;
        lockedYaw = player.getYRot();
        lockedPitch = player.getXRot();
        ModNetwork.sendToServer(new SpellWheelPacket(SpellWheelPacket.REQUEST, ""));
    }

    /** Releasing R: loads the hovered segment's current spell; the centre (no pick) changes nothing. */
    static void closeWheel(boolean select) {
        if (!open) return;
        open = false;
        if (!select || hovered < 0) return;
        SpellWheelDataPacket.Entry e = current(SpellSpec.Role.values()[hovered]);
        if (e == null) return;
        ModNetwork.sendToServer(new SpellWheelPacket(SpellWheelPacket.LOAD, e.id().toString()));
    }

    /** Scroll inside the hovered segment (GTA's several guns per slot). Returns true if used. */
    static boolean scroll(int dir) {
        if (!open || hovered < 0) return open;
        SpellSpec.Role role = SpellSpec.Role.values()[hovered];
        List<SpellWheelDataPacket.Entry> list = inRole(role);
        if (list.size() > 1) {
            pick.put(role, Math.floorMod(pick.getOrDefault(role, 0) + dir, list.size()));
            tick(1.4F);
        }
        return true;
    }

    private static List<SpellWheelDataPacket.Entry> inRole(SpellSpec.Role role) {
        List<SpellWheelDataPacket.Entry> out = new ArrayList<>();
        for (SpellWheelDataPacket.Entry e : ClientWheelCache.entries()) if (e.role() == role.ordinal()) out.add(e);
        return out;
    }

    private static SpellWheelDataPacket.Entry current(SpellSpec.Role role) {
        List<SpellWheelDataPacket.Entry> list = inRole(role);
        if (list.isEmpty()) return null;
        int i = pick.getOrDefault(role, -1);
        if (i < 0 || i >= list.size()) {
            // Start on the loaded spell if it lives in this segment.
            i = 0;
            ResourceLocation loaded = ClientWheelCache.loaded();
            for (int k = 0; k < list.size(); k++) if (list.get(k).id().equals(loaded)) i = k;
            pick.put(role, i);
        }
        return list.get(i);
    }

    private static void tick(float pitch) {
        // TODO(sound): our own soft System tick.
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.12F));
    }

    // ---- input steering ----

    /** Mouse look while open moves the selector instead; the view stays where it was. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!open) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        float dYaw = Mth.wrapDegrees(player.getYRot() - lockedYaw), dPitch = player.getXRot() - lockedPitch;
        if (dYaw != 0 || dPitch != 0) {
            cx += dYaw;
            cy += dPitch;
            float len = Mth.sqrt(cx * cx + cy * cy);
            if (len > MAX_TRAVEL) {
                cx *= MAX_TRAVEL / len;
                cy *= MAX_TRAVEL / len;
            }
            player.setYRot(lockedYaw);
            player.setXRot(lockedPitch);
            player.yRotO = lockedYaw;
            player.xRotO = lockedPitch;
            player.setYHeadRot(lockedYaw);
            event.setYaw(lockedYaw);
            event.setPitch(lockedPitch);
        }
        float len = Mth.sqrt(cx * cx + cy * cy);
        if (len < DEADZONE) {
            hovered = -1;
        } else {
            // Segment 0 (Attack) at the top, then clockwise.
            double ang = Math.toDegrees(Math.atan2(cx, -cy));
            hovered = Math.floorMod((int) Math.floor((ang + 180.0 / SEGMENTS) / (360.0 / SEGMENTS)), SEGMENTS);
        }
        if (hovered != lastHovered) {
            if (hovered >= 0) tick(1.8F);
            lastHovered = hovered;
        }
    }

    /** Half speed while the wheel is open (§3e.5). */
    @SubscribeEvent
    public static void onMovement(MovementInputUpdateEvent event) {
        if (!open) return;
        event.getInput().forwardImpulse *= 0.5F;
        event.getInput().leftImpulse *= 0.5F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (open) {
            age++;
            if (mc.player == null || mc.screen != null || !ClientMagicInput.active()) closeWheel(false);
        }
        if (installed || mc.gui == null) return;
        installed = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    ((LayeredDraw) f.get(mc.gui)).add(SpellWheel::render);
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Spell wheel: could not attach to Gui LayeredDraw", e);
        }
    }

    // ---- drawing (system-ui-style) ----

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (!open) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        Font font = mc.font;
        float t = Mth.clamp((age + delta.getGameTimeDeltaPartialTick(false)) / OPEN_TICKS, 0F, 1F);
        float ease = 1F - (1F - t) * (1F - t) * (1F - t);
        int w = g.guiWidth(), h = g.guiHeight();
        float x0 = w / 2F, y0 = h / 2F;
        float rIn = 30F * ease + 6F, rOut = 86F * ease + 10F;

        // Dim the rest of the screen by 20% (client only, nothing slows down).
        g.fill(0, 0, w, h, SystemUi.alpha(0xFF000000, (int) (0x33 * t)));

        Matrix4f m = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        float step = 360F / SEGMENTS;
        for (int i = 0; i < SEGMENTS; i++) {
            SpellSpec.Role role = SpellSpec.Role.values()[i];
            SpellWheelDataPacket.Entry e = current(role);
            boolean hov = i == hovered;
            float push = hov ? 3F : 0F;
            float a0 = i * step - step / 2F + 1.2F, a1 = i * step + step / 2F - 1.2F;
            int fill = e == null ? 0x70101820 : hov ? 0xD0163A58 : 0xB00A1220;
            arc(vc, m, x0, y0, rIn + push, rOut + push, a0, a1, fill);
            // Element rim on the outer edge; cyan dividers come from the gaps.
            int rim = e == null ? 0x401F5A78 : 0xFF000000 | MagicElement.byId(e.element()).edge;
            arc(vc, m, x0, y0, rOut + push - 2.5F, rOut + push, a0, a1, hov ? rim : SystemUi.alpha(rim, 0xB0));
            arc(vc, m, x0, y0, rIn + push, rIn + push + 1F, a0, a1, hov ? SystemUi.BORDER : SystemUi.BORDER_DIM);
            if (e != null && e.cooldownLeft() > 0 && e.cooldownTotal() > 0) {
                // Cooldown sweep: a dark wedge shrinking clockwise.
                float frac = Mth.clamp(e.cooldownLeft() / (float) e.cooldownTotal(), 0F, 1F);
                arc(vc, m, x0, y0, rIn + push + 1F, rOut + push - 2.5F, a0, a0 + (a1 - a0) * frac, 0x90000000);
            }
        }
        g.flush();

        if (t < 0.6F) return;
        for (int i = 0; i < SEGMENTS; i++) {
            SpellSpec.Role role = SpellSpec.Role.values()[i];
            SpellWheelDataPacket.Entry e = current(role);
            boolean hov = i == hovered;
            double mid = Math.toRadians(i * step);
            float lr = (rIn + rOut) / 2F + (hov ? 3F : 0F);
            int lx = Math.round(x0 + (float) Math.sin(mid) * lr), ly = Math.round(y0 - (float) Math.cos(mid) * lr);
            String roleName = Component.translatable("magic.projectzero.role." + role.name().toLowerCase(java.util.Locale.ROOT)).getString();
            int roleColor = e == null ? SystemUi.LOCKED : hov ? SystemUi.LABEL : SystemUi.MUTED;
            g.pose().pushPose();
            g.pose().translate(lx, ly, 0);
            g.pose().scale(0.6F, 0.6F, 1F);
            g.drawString(font, roleName, -font.width(roleName) / 2, -11, roleColor, false);
            g.pose().popPose();
            if (e != null) {
                String name = shortName(font, Skill.displayName(e.id()).getString(), 52);
                boolean loaded = e.id().equals(ClientWheelCache.loaded()) || (ClientWheelCache.loaded() == null
                        && e.id().equals(com.projectzero.magic.MagicSpells.MANA_BOLT));
                g.pose().pushPose();
                g.pose().translate(lx, ly, 0);
                g.pose().scale(0.75F, 0.75F, 1F);
                g.drawString(font, name, -font.width(name) / 2, 0, loaded ? SystemUi.HIGHLIGHT : SystemUi.VALUE, false);
                int count = inRole(role).size();
                if (count > 1) {
                    String c = (pick.getOrDefault(role, 0) + 1) + "/" + count;
                    g.drawString(font, c, -font.width(c) / 2, 10, SystemUi.MUTED, false);
                }
                g.pose().popPose();
            }
        }

        // Centre card: the hovered spell's name, element, cast type, tiers and cost.
        SpellWheelDataPacket.Entry e = hovered >= 0 ? current(SpellSpec.Role.values()[hovered]) : null;
        int cxp = Math.round(x0), cyp = Math.round(y0);
        if (e == null) {
            String hint = Component.translatable(ClientWheelCache.entries().isEmpty()
                    ? "magic.projectzero.wheel.empty" : "magic.projectzero.wheel.hint").getString();
            g.pose().pushPose();
            g.pose().translate(cxp, cyp, 0);
            g.pose().scale(0.6F, 0.6F, 1F);
            g.drawString(font, hint, -font.width(hint) / 2, -4, SystemUi.MUTED, false);
            g.pose().popPose();
            return;
        }
        MagicElement el = MagicElement.byId(e.element());
        String name = shortName(font, Skill.displayName(e.id()).getString(), 56);
        String type = CastType.byId(e.castType()).name().charAt(0) + CastType.byId(e.castType()).name().substring(1).toLowerCase(java.util.Locale.ROOT)
                + (e.maxTier() > 0 ? " " + e.maxTier() + "T" : "");
        String cost = e.manaCost() + " MP" + (e.cooldownLeft() > 0 ? String.format("  %.1fs", e.cooldownLeft() / 20F) : "");
        g.pose().pushPose();
        g.pose().translate(cxp, cyp, 0);
        g.pose().scale(0.62F, 0.62F, 1F);
        g.drawString(font, name, -font.width(name) / 2, -15, 0xFF000000 | el.core, false);
        String elName = el.name().charAt(0) + el.name().substring(1).toLowerCase(java.util.Locale.ROOT);
        g.drawString(font, elName, -font.width(elName) / 2, -5, 0xFF000000 | el.edge, false);
        g.drawString(font, type, -font.width(type) / 2, 4, SystemUi.LABEL, false);
        g.drawString(font, cost, -font.width(cost) / 2, 13, e.cooldownLeft() > 0 ? SystemUi.DANGER : SystemUi.MUTED, false);
        g.pose().popPose();
    }

    private static String shortName(Font font, String s, int max) {
        if (font.width(s) <= max) return s;
        while (s.length() > 1 && font.width(s + "..") > max) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    /** An annular sector from angle a0 to a1 (degrees, 0 = up, clockwise) as GUI quads. */
    private static void arc(VertexConsumer vc, Matrix4f m, float x, float y, float rIn, float rOut, float a0, float a1, int argb) {
        int steps = Math.max(2, (int) Math.ceil(Math.abs(a1 - a0) / 4F));
        for (int s = 0; s < steps; s++) {
            double b0 = Math.toRadians(a0 + (a1 - a0) * s / steps), b1 = Math.toRadians(a0 + (a1 - a0) * (s + 1) / steps);
            float s0 = (float) Math.sin(b0), c0 = (float) Math.cos(b0), s1 = (float) Math.sin(b1), c1 = (float) Math.cos(b1);
            vc.addVertex(m, x + s0 * rOut, y - c0 * rOut, 0).setColor(argb);
            vc.addVertex(m, x + s0 * rIn, y - c0 * rIn, 0).setColor(argb);
            vc.addVertex(m, x + s1 * rIn, y - c1 * rIn, 0).setColor(argb);
            vc.addVertex(m, x + s1 * rOut, y - c1 * rOut, 0).setColor(argb);
        }
    }
}
