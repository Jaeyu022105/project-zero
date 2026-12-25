package com.projectzero.client.hud;

import com.projectzero.ProjectZero;
import com.projectzero.client.ClientSkillsCache;
import com.projectzero.client.ClientStatsCache;
import com.projectzero.client.VisionOverlayState;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import com.projectzero.combat.mastery.WeaponMasteryRank;
import com.projectzero.combat.mastery.WeaponMasteryService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Player frame, top left (DESIGN-DOCUMENT §11, minimap rework): a small slanted level tab and the player's name,
 * a thick slanted HP bar with a thin MP line under it, and party members' bars stacked below in a smaller size.
 * Same clean, slanted shapes as the minimap's area tab; palette from {@code system-ui-style}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PlayerFrameHud {
    private PlayerFrameHud() {}

    private static final int PANEL = 0xE00A1220;
    private static final int EDGE = 0x803FD0FF;
    private static final int CYAN = 0xFF3FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int BAR_BG = 0xD01A2A3A;
    private static final int HP_FILL = 0xFFE0404A;
    private static final int HP_HI = 0xFFFF7A80;
    private static final int HP_LOW = 0xFFFF2A36;
    private static final int MP_FILL = 0xFF3A7CFF;
    private static final int MP_HI = 0xFF8AB8FF;
    // TODO(claude-art): placeholder green stamina bar colours for Souls combat (§26a).
    private static final int STAMINA_FILL = 0xFF3FD068;
    private static final int STAMINA_HI = 0xFF8CFFA8;
    private static final int STAMINA_EXHAUSTED = 0xFF7A6838;
    private static final int LAG = 0xFFFFE0A0;
    private static final int WING_FILL = 0xFFE0A040;
    private static final int WING_FLAP = 0xFFFFD36A;
    private static float staminaShown = 1F;
    private static float artShown;
    private static float wingShown = 1F;
    private static float fireShown = 1F;
    private static final int FIRE_FILL = 0xFFE0482A, FIRE_HOT = 0xFFFF9A4A, FIRE_DRY = 0xFF7A4A3A;

    private static final int BAR_W = 118;
    private static final int BAR_H = 7;
    /** Horizontal lean per pixel of height; every slanted shape uses the same angle. */
    private static final float LEAN = 0.5F;
    private static final int PARTY_W = 76;

    private static boolean installed;
    private static float hpShown = 1F, hpLag = 1F, mpShown = 1F;
    private static long lastFrameMs = -1L;
    /** Per-frame easing factors, rescaled from their 60 fps tuning so bars move the same at any frame rate. */
    private static float ease = 0.35F, lagEase = 0.06F;
    private static final Map<UUID, float[]> PARTY_SHOWN = new HashMap<>();

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        if (installed) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui == null) return;
        installed = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    ((LayeredDraw) f.get(mc.gui)).add(PlayerFrameHud::render);
                    VanillaHeartsHider.install((LayeredDraw) f.get(mc.gui));
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Player frame: could not attach to Gui LayeredDraw", e);
        }
    }

    /** True while the frame (and so the player's HP) is on screen; the vanilla hearts hide only then. */
    public static boolean visible(Minecraft mc) {
        LocalPlayer player = mc.player;
        return player != null && !mc.options.hideGui && !player.isSpectator() && !mc.getDebugOverlay().showDebugScreen()
                && VisionOverlayState.coverage() <= 0.5F;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!visible(mc)) return;

        long now = Util.getMillis();
        float frames = lastFrameMs < 0L ? 1F : Mth.clamp((now - lastFrameMs) / 16.667F, 0F, 12F);
        lastFrameMs = now;
        ease = 1F - (float) Math.pow(1F - 0.35F, frames);
        lagEase = 1F - (float) Math.pow(1F - 0.06F, frames);

        int x = 8, y = 7;

        // Level tab + name.
        String lv = "LV " + ClientStatsCache.get().level();
        int tabW = mc.font.width(lv) + 10;
        HudShapes.slant(g, x - 1, y - 1, tabW + 2, 12, 12 * LEAN, EDGE);
        HudShapes.slant(g, x, y, tabW, 10, 10 * LEAN, PANEL);
        HudShapes.slant(g, x, y, 2, 10, 10 * LEAN, CYAN);
        g.drawString(mc.font, lv, x + 7, y + 1, LABEL, false);
        g.drawString(mc.font, player.getName(), x + tabW + 9, y + 1, VALUE, true);
        y += 14;

        // HP: thick bar, lag trail when hurt, pulses when low.
        float hp = player.getHealth();
        float maxHp = Math.max(1F, player.getMaxHealth());
        float hpFrac = Mth.clamp(hp / maxHp, 0F, 1F);
        hpShown += (hpFrac - hpShown) * ease;
        hpLag = hpFrac > hpLag ? hpFrac : hpLag + (hpFrac - hpLag) * lagEase;
        int hpColor = HP_FILL;
        if (hpFrac <= 0.25F && (now / 350L) % 2L == 0L) hpColor = HP_LOW;
        slantBar(g, x, y, BAR_W, BAR_H, hpShown, hpLag, hpColor, HP_HI);
        small(g, mc, Math.round(hp) + " / " + Math.round(maxHp), x + BAR_W + BAR_H * LEAN + 5, y, VALUE);

        // MP: thin line just under it, continuing the same lean.
        int mp = ClientSkillsCache.currentMana();
        int maxMp = Math.max(0, ClientSkillsCache.maxMana());
        float mpFrac = maxMp <= 0 ? 0F : Mth.clamp(mp / (float) maxMp, 0F, 1F);
        mpShown += (mpFrac - mpShown) * ease;
        int mpY = y + BAR_H + 2;
        float mpX = x - (BAR_H + 2) * LEAN + 1;
        HudShapes.slant(g, mpX - 1, mpY - 1, BAR_W - 14 + 2, 4, 4 * LEAN, 0x90000000);
        HudShapes.slant(g, mpX, mpY, BAR_W - 14, 2, 2 * LEAN, BAR_BG);
        HudShapes.slant(g, mpX, mpY, (BAR_W - 14) * mpShown, 2, 2 * LEAN, MP_FILL);
        if (maxMp > 0) small(g, mc, mp + " MP", mpX + BAR_W - 14 + 4, mpY - 2, MP_HI);
        // Thin lines under MP (stamina, wing, fire) each take their own 8 px row: a label is about 7 px tall,
        // so stacking them closer made WING and FIRE print over the MP label and each other.
        int lineY = mpY + 8;
        y = lineY;

        // Stamina: thin green slanted line under MP, hidden when full for 3 s (§26a, TODO(claude-art)).
        if (com.projectzero.client.ClientStaminaCache.shouldShowBar()) {
            float stFrac = com.projectzero.client.ClientStaminaCache.ratio();
            boolean exh = com.projectzero.client.ClientStaminaCache.exhausted();
            staminaShown += (stFrac - staminaShown) * ease;
            int staY = lineY;
            float staX = mpX - (staY - mpY) * LEAN;
            int staW = BAR_W - 20;
            int staColor = exh ? STAMINA_EXHAUSTED : STAMINA_FILL;
            HudShapes.slant(g, staX - 1, staY - 1, staW + 2, 4, 4 * LEAN, 0x90000000);
            HudShapes.slant(g, staX, staY, staW, 2, 2 * LEAN, BAR_BG);
            HudShapes.slant(g, staX, staY, staW * staminaShown, 2, 2 * LEAN, staColor);
            small(g, mc, Math.round(com.projectzero.client.ClientStaminaCache.current()) + " ST",
                    staX + staW + 4, staY - 2, exh ? STAMINA_EXHAUSTED : STAMINA_HI);
            lineY += 8;
            y = lineY;
        } else {
            staminaShown = 1F;
        }

        // Weapon art: a Master's gauge for the weapon in hand, gold, breathing when it is full (§26a "mastery").
        com.projectzero.combat.WeaponClass wc = com.projectzero.combat.WeaponClassRules.forPlayer(player);
        int art = wc == null ? 0 : WeaponMasteryService.art(player, wc);
        if (art > 0 && WeaponMasteryService.rank(player, wc) == WeaponMasteryRank.MASTER) {
            float full = art / (float) WeaponMasteryService.ART_FULL;
            artShown += (full - artShown) * ease;
            int artY = lineY, artW = BAR_W - 22;
            float artX = mpX - (artY - mpY) * LEAN;
            int glow = full >= 1F ? 0x60 + (int) (0x50 * (0.5F + 0.5F * Mth.sin(now / 180F))) : 0;
            HudShapes.slant(g, artX - 1, artY - 1, artW + 2, 4, 4 * LEAN, glow > 0 ? glow << 24 | 0xFFD36A : 0x90000000);
            HudShapes.slant(g, artX, artY, artW, 2, 2 * LEAN, BAR_BG);
            HudShapes.slant(g, artX, artY, artW * artShown, 2, 2 * LEAN, 0xFFFFC23D);
            small(g, mc, "ART", artX + artW + 4, artY - 2, full >= 1F ? 0xFFFFE9A8 : 0xFFC79A45);
            lineY += 8;
            y = lineY;
        } else {
            artShown = 0F;
        }

        // Wyvern / drake flight stamina: thin amber line under MP/stamina while riding an adult flyer.
        float wingStaminaRatio = -1.0F;
        boolean wingFlapping = false;
        if (player.getVehicle() instanceof com.projectzero.mobs.wyvern.YoungWyvernEntity wyvern
                && wyvern.getControllingPassenger() == player && wyvern.canFly()) {
            wingStaminaRatio = wyvern.flightStaminaRatio();
            wingFlapping = wyvern.isFlapping();
        } else if (player.getVehicle() instanceof com.projectzero.mobs.drake.AbstractWyrmEntity wyrm
                && wyrm.getControllingPassenger() == player && wyrm.canFlyMounted()) {
            wingStaminaRatio = wyrm.flightStaminaRatio();
            wingFlapping = wyrm.isFlapping();
        }
        if (wingStaminaRatio >= 0.0F) {
            wingShown += (wingStaminaRatio - wingShown) * ease;
            int stY = lineY;
            float stX = mpX - (stY - mpY) * LEAN;
            int stW = BAR_W - 24;
            int stColor = wingStaminaRatio <= 0.15F ? HP_LOW : (wingFlapping ? WING_FLAP : WING_FILL);
            HudShapes.slant(g, stX - 1, stY - 1, stW + 2, 4, 4 * LEAN, 0x90000000);
            HudShapes.slant(g, stX, stY, stW, 2, 2 * LEAN, BAR_BG);
            HudShapes.slant(g, stX, stY, stW * wingShown, 2, 2 * LEAN, stColor);
            small(g, mc, Component.translatable("hud.projectzero.wyvern.wing").getString(), stX + stW + 4, stY - 2, WING_FLAP);
            lineY += 8;
            y = lineY;
        }

        // The held breath: it never cuts out, but once this runs low it burns thin (owner, 2026-12-26).
        if (player.getVehicle() instanceof com.projectzero.mobs.flight.BreathStream.Breather breather
                && breather.breathElement() != null
                && player.getVehicle().getControllingPassenger() == player) {
            float fr = breather.breathReserve();
            fireShown += (fr - fireShown) * ease;
            int frY = lineY;
            float frX = mpX - (frY - mpY) * LEAN;
            int frW = BAR_W - 24;
            boolean dry = com.projectzero.mobs.flight.BreathStream.strength(fr) < 0.75F;
            int frColor = dry ? FIRE_DRY : (breather.isBreathing() ? FIRE_HOT : FIRE_FILL);
            HudShapes.slant(g, frX - 1, frY - 1, frW + 2, 4, 4 * LEAN, 0x90000000);
            HudShapes.slant(g, frX, frY, frW, 2, 2 * LEAN, BAR_BG);
            HudShapes.slant(g, frX, frY, frW * fireShown, 2, 2 * LEAN, frColor);
            small(g, mc, Component.translatable("hud.projectzero.wyvern.fire").getString(), frX + frW + 4, frY - 2,
                    dry ? FIRE_DRY : FIRE_HOT);
            lineY += 8;
            y = lineY;
        }

        // Party, stacked smaller under the player.
        List<ClientPartyCache.Member> party = ClientPartyCache.members();
        if (party.isEmpty()) {
            PARTY_SHOWN.clear();
            return;
        }
        small(g, mc, Component.translatable("hud.projectzero.party").getString(), x, y, LABEL);
        y += 8;
        for (ClientPartyCache.Member m : party) {
            if (m.id().equals(player.getUUID())) continue;
            float[] shown = PARTY_SHOWN.computeIfAbsent(m.id(), id -> new float[]{1F, 1F, 1F});
            float mFrac = Mth.clamp(m.health() / Math.max(1F, m.maxHealth()), 0F, 1F);
            float mMp = m.maxMana() <= 0 ? 0F : Mth.clamp(m.mana() / (float) m.maxMana(), 0F, 1F);
            shown[0] += (mFrac - shown[0]) * ease;
            shown[1] = mFrac > shown[1] ? mFrac : shown[1] + (mFrac - shown[1]) * lagEase;
            shown[2] += (mMp - shown[2]) * ease;

            small(g, mc, m.name() + "  LV " + m.level(), x + 2, y, m.health() <= 0F ? MUTED : VALUE);
            y += 7;
            slantBar(g, x, y, PARTY_W, 4, shown[0], shown[1], HP_FILL, HP_HI);
            float lineX = x - 5 * LEAN + 1;
            HudShapes.slant(g, lineX, y + 5, PARTY_W - 8, 1, LEAN, BAR_BG);
            HudShapes.slant(g, lineX, y + 5, (PARTY_W - 8) * shown[2], 1, LEAN, MP_FILL);
            y += 10;
        }
    }

    /** Slanted bar with a dark edge, background, optional lag trail, fill and a 1px highlight on top. */
    private static void slantBar(GuiGraphics g, float x, float y, float w, float h, float shown, float lag,
                                 int fill, int hi) {
        float s = h * LEAN;
        HudShapes.slant(g, x - 1, y - 1, w + 2, h + 2, (h + 2) * LEAN, 0x90000000);
        HudShapes.slant(g, x - 1, y - 1, w + 2, 1, LEAN, EDGE);
        HudShapes.slant(g, x, y, w, h, s, BAR_BG);
        if (lag > shown) HudShapes.slant(g, x, y, w * lag, h, s, LAG);
        HudShapes.slant(g, x, y, w * shown, h, s, fill);
        if (h >= 4) HudShapes.slant(g, x + (h - 1) * LEAN, y, w * shown, 1, LEAN, hi);
    }

    private static void small(GuiGraphics g, Minecraft mc, String text, float x, float y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y + 0.5F, 0);
        g.pose().scale(0.75F, 0.75F, 1F);
        g.drawString(mc.font, text, 0, 0, color, true);
        g.pose().popPose();
    }
}
