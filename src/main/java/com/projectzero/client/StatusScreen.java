package com.projectzero.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobRarity;
import com.projectzero.jobs.PlayerJob;
import com.projectzero.leveling.PlayerStats;
import com.projectzero.leveling.Stat;
import com.projectzero.network.AllocateStatPacket;
import com.projectzero.network.CycleTitlePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenAccessoriesPacket;
import com.projectzero.network.SyncSkillsPacket;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.Skill;
import com.projectzero.titles.PlayerTitles;
import com.projectzero.titles.Title;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The "System" status window. Opens with K by default.
 *
 * Landscape layout: a hologram of the player on the left, identity, stats and the skill
 * loadout on the right. Everything is drawn in a fixed 372x224 logical space and scaled down
 * to fit small windows or big GUI scales, so nothing spills off screen. Because of that
 * scaling it uses no vanilla widgets: buttons are drawn and hit-tested here.
 */
public class StatusScreen extends Screen {
    static final int W = 372;
    static final int H = 224;

    private static final int PANEL = 0xE00A1220;
    private static final int PANEL_DEEP = 0xF0060C16;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int BORDER_DIM = 0xFF1F5A78;
    private static final int GLOW = 0x553FD0FF;
    private static final int DIVIDER = 0x803FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int HIGHLIGHT = 0xFFFFD34D;
    private static final int BAR_BG = 0xFF1A2A3A;
    private static final int XP_FILL = 0xFF3FD0FF;
    private static final int HP_FILL = 0xFFE04848;
    private static final int MP_FILL = 0xFF4F7CFF;

    // Hologram bay (left column).
    private static final int HX = 10, HY = 30, HW = 112, HH = 184;
    // Info column (right).
    private static final int RX = 134, RW = W - RX - 10;
    private static final int STAT_TOP = 104, STAT_ROW = 14;
    private static final int SKILL_Y = 180, SKILL_SLOT = 22;
    private static final int GEAR_X = W - 58, GEAR_Y = 6, GEAR_W = 48, GEAR_H = 14;
    private static final int SUMMONS_X = W - 117, SUMMONS_Y = 6, SUMMONS_W = 56, SUMMONS_H = 14;
    private static final int GUILD_X = W - 154, GUILD_Y = 6, GUILD_W = 34, GUILD_H = 14;
    private static final int STORY_X = 58, STORY_Y = 6, STORY_W = 34, STORY_H = 14;
    private static final int STANDING_X = 95, STANDING_Y = 6, STANDING_W = 52, STANDING_H = 14;
    private static final int MASTERY_X = HX + 6, MASTERY_Y = HY + HH - 19, MASTERY_W = 52, MASTERY_H = 14;
    private static final int STORE_X = MASTERY_X + MASTERY_W + 4, STORE_W = HW - 16 - MASTERY_W;
    /** Only for one of the nine: right above the mastery button. */
    private static final int CROWN_Y = MASTERY_Y - 17;
    private static final int STANDING_VISIBLE_ROWS = 4;

    private enum Page { STATUS, STANDING, GUILD, MASTERY }

    private float scale = 1F;
    private int left;
    private int top;
    private float spin;
    private Page page = Page.STATUS;
    private int standingScroll = 0;
    private int guildSubTab = 0; // 0=MEMBERS, 1=RANKS, 2=PERKS, 3=CLAIMS, 4=APPS
    private int guildScroll = 0;

    public StatusScreen() {
        super(Component.translatable("screen.projectzero.status"));
    }

    /** Hangs the window in the air, or fills the screen when floating windows are off. */
    public static void open() {
        com.projectzero.client.menu.FloatingPanel.show(new StatusScreen(), W, H);
    }

    @Override
    protected void init() {
        scale = Math.min(1F, Math.min((width - 8F) / W, (height - 8F) / H));
        left = Math.round((width - W * scale) / 2F);
        top = Math.round((height - H * scale) / 2F);
    }

    /** The five Monarch classes all carry the name. */
    private static boolean monarch() {
        PlayerJob job = ClientJobCache.get();
        return job.hasAdvancedForm() && job.advancedJobId().getPath().endsWith("_monarch");
    }

    private double lx(double mouseX) { return (mouseX - left) / scale; }
    private double ly(double mouseY) { return (mouseY - top) / scale; }

    private static boolean in(double x, double y, int rx, int ry, int rw, int rh) {
        return x >= rx && x < rx + rw && y >= ry && y < ry + rh;
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        spin = (System.currentTimeMillis() % 3_600_000L) * 0.03F; // degrees, ~30 per second
        double mx = lx(mouseX), my = ly(mouseY);

        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1F);
        renderPanel(g);
        if (page == Page.STATUS) {
            renderHologramBay(g);
        }
        g.pose().popPose();

        // The player model is drawn in real screen space (it sets its own scissor and depth).
        if (page == Page.STATUS) {
            renderHologramEntity(g);
        }

        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1F);
        List<FormattedCharSequence> tooltip;
        if (page == Page.STANDING) {
            tooltip = renderStandingPage(g, mx, my);
        } else if (page == Page.MASTERY) {
            renderHeaderButtons(g, mx, my);
            tooltip = MasteryPage.render(g, font, mx, my);
        } else if (page == Page.GUILD) {
            tooltip = renderGuildPage(g, mx, my);
        } else {
            renderHologramOverlay(g);
            tooltip = renderInfo(g, mx, my);
        }
        g.pose().popPose();

        if (tooltip != null) g.renderTooltip(font, tooltip, mouseX, mouseY);
    }

    /** A little more room than the button shows, since the crosshair is harder to place than a cursor. */
    private static boolean onPlus(double mx, double my, int y) {
        return in(mx, my, RX + RW - 20, y, 24, 12);
    }

    /** Floating in the world, the window needs no dimmed and blurred background. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!com.projectzero.client.menu.FloatingPanel.painting()) super.renderBackground(g, mouseX, mouseY, partialTick);
    }

    private void renderPanel(GuiGraphics g) {
        com.projectzero.client.menu.PanelTransitions.note(g, -3, -3, W + 6, H + 6);
        g.fill(-2, -2, W + 2, H + 2, GLOW);
        g.fill(0, 0, W, H, PANEL);
        g.renderOutline(0, 0, W, H, BORDER);
        // Corner ticks.
        int t = 7;
        g.fill(0, 0, t, 1, VALUE);         g.fill(0, 0, 1, t, VALUE);
        g.fill(W - t, 0, W, 1, VALUE);     g.fill(W - 1, 0, W, t, VALUE);
        g.fill(0, H - 1, t, H, VALUE);     g.fill(0, H - t, 1, H, VALUE);
        g.fill(W - t, H - 1, W, H, VALUE); g.fill(W - 1, H - t, W, H, VALUE);
        String header = switch (page) {
            case STATUS -> "STATUS";
            case STANDING -> "STANDING";
            case GUILD -> "GUILD";
            case MASTERY -> "MASTERY";
        };
        g.drawCenteredString(font, Component.literal(header), W / 2, 10, LABEL);
        g.fill(10, 24, W - 10, 25, DIVIDER);
    }

    private void renderHeaderButtons(GuiGraphics g, double mx, double my) {
        String marks = com.projectzero.client.ClientWalletCache.balance() + " "
                + Component.translatable("currency.projectzero.name").getString().toUpperCase();
        g.drawString(font, font.plainSubstrByWidth(marks, STORY_X - HX - 4), HX, 10, HIGHLIGHT, false);

        if (com.projectzero.client.story.ClientStoryCache.isEnabled()) {
            boolean storyHover = in(mx, my, STORY_X, STORY_Y, STORY_W, STORY_H);
            button(g, STORY_X, STORY_Y, STORY_W, STORY_H,
                    Component.translatable("screen.projectzero.story.button").getString(), true, storyHover);
        }
        boolean standHover = in(mx, my, STANDING_X, STANDING_Y, STANDING_W, STANDING_H);
        button(g, STANDING_X, STANDING_Y, STANDING_W, STANDING_H,
                page == Page.STANDING || page == Page.MASTERY ? "STATUS" : "STANDING", true, standHover);

        boolean guildHover = in(mx, my, GUILD_X, GUILD_Y, GUILD_W, GUILD_H);
        button(g, GUILD_X, GUILD_Y, GUILD_W, GUILD_H,
                page == Page.GUILD ? "BACK" : "GUILD", true, guildHover);

        boolean gearHover = in(mx, my, GEAR_X, GEAR_Y, GEAR_W, GEAR_H);
        button(g, GEAR_X, GEAR_Y, GEAR_W, GEAR_H, "GEAR", true, gearHover);
        if (ClientJobCache.hasCompanions()) {
            boolean summonsHover = in(mx, my, SUMMONS_X, SUMMONS_Y, SUMMONS_W, SUMMONS_H);
            button(g, SUMMONS_X, SUMMONS_Y, SUMMONS_W, SUMMONS_H,
                    Component.translatable("screen.projectzero.companions.button").getString(), true, summonsHover);
        }
    }

    /** Draws the System-styled Faction Standing page inside the Status window (§22i). */
    private List<FormattedCharSequence> renderStandingPage(GuiGraphics g, double mx, double my) {
        renderHeaderButtons(g, mx, my);
        List<FormattedCharSequence> tip = null;

        var factions = ClientStandingCache.metFactions();
        if (factions.isEmpty()) {
            g.drawCenteredString(font,
                    Component.translatable("screen.projectzero.standing.empty"),
                    W / 2, H / 2 - 4, MUTED);
            return null;
        }

        int maxScroll = Math.max(0, factions.size() - STANDING_VISIBLE_ROWS);
        standingScroll = Math.max(0, Math.min(standingScroll, maxScroll));

        int listX = 12, listY = 32, rowW = W - 24, rowH = 42, gap = 4;
        for (int i = 0; i < STANDING_VISIBLE_ROWS && (i + standingScroll) < factions.size(); i++) {
            var entry = factions.get(i + standingScroll);
            int ry = listY + i * (rowH + gap);
            boolean hover = in(mx, my, listX, ry, rowW, rowH);

            var band = com.projectzero.standing.StandingBand.forValue(entry.standing());
            var nextBand = band.next();

            g.fill(listX, ry, listX + rowW, ry + rowH, hover ? 0xFF102236 : PANEL_DEEP);
            g.renderOutline(listX, ry, rowW, rowH, hover ? BORDER : BORDER_DIM);

            // TODO(claude-art): replace placeholder monogram box with custom faction emblem icons.
            int iconX = listX + 6, iconY = ry + 8, iconS = 26;
            g.fill(iconX, iconY, iconX + iconS, iconY + iconS, PANEL);
            g.renderOutline(iconX, iconY, iconS, iconS, band.argb);
            String nameStr = Component.translatable(entry.displayNameKey()).getString();
            String mono = nameStr.isEmpty() ? "?" : nameStr.substring(0, 1).toUpperCase();
            g.drawCenteredString(font, mono, iconX + iconS / 2, iconY + 9, band.argb);

            int textX = iconX + iconS + 8;
            int textRight = listX + rowW - 8;
            g.drawString(font, font.plainSubstrByWidth(nameStr, 175), textX, ry + 5, VALUE, false);

            String bandStr = band.displayName().getString().toUpperCase() + " (" + entry.standing() + ")";
            g.drawString(font, bandStr, textRight - font.width(bandStr), ry + 5, band.argb, false);

            // Progress bar to next band.
            int barY = ry + 18, barH = 5, barW = textRight - textX;
            g.fill(textX, barY, textX + barW, barY + barH, BAR_BG);
            float fillFrac;
            if (nextBand == null) {
                fillFrac = 1.0F;
            } else {
                int lo = band == com.projectzero.standing.StandingBand.HOSTILE
                        ? com.projectzero.standing.StandingRules.MIN_STANDING : band.minInclusive;
                int hi = nextBand.minInclusive;
                fillFrac = Math.max(0.0F, Math.min(1.0F, (entry.standing() - lo) / (float) Math.max(1, hi - lo)));
            }
            g.fill(textX, barY, textX + Math.round(barW * fillFrac), barY + barH, band.argb);

            // One line showing what the next band unlocks.
            String unlockStr = Component.translatable(entry.nextUnlockKey()).getString();
            g.drawString(font, font.plainSubstrByWidth(unlockStr, barW), textX, ry + 28, LABEL, false);

            if (hover) {
                int buyPct = (int) Math.round((com.projectzero.standing.StandingRules.buyMultiplier(band) - 1.0) * 100.0);
                int sellPct = (int) Math.round((com.projectzero.standing.StandingRules.sellMultiplier(band) - 1.0) * 100.0);
                String priceSummary = "Shop buy: " + (buyPct > 0 ? "+" : "") + buyPct + "% · Sell: "
                        + (sellPct > 0 ? "+" : "") + sellPct + "%";
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal(nameStr).withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal(band.displayName().getString() + " (" + entry.standing()
                        + (nextBand != null ? " / " + nextBand.minInclusive : " MAX") + ")")
                        .withStyle(band.chatColor));
                lines.add(Component.literal(priceSummary).withStyle(ChatFormatting.WHITE));
                lines.add(Component.literal(unlockStr).withStyle(ChatFormatting.GRAY));
                if (band == com.projectzero.standing.StandingRules.GRANDMASTER_BAND) {
                    lines.add(Component.translatable("standing.projectzero.grandmaster_ready")
                            .withStyle(ChatFormatting.GOLD));
                }
                tip = wrap(lines.toArray(Component[]::new));
            }
        }
        return tip;
    }

    /** Draws the System-styled GUILD page inside the Status window (§23d). */
    private List<FormattedCharSequence> renderGuildPage(GuiGraphics g, double mx, double my) {
        renderHeaderButtons(g, mx, my);
        List<FormattedCharSequence> tip = null;

        var snap = ClientGuildCache.guild();
        if (!ClientGuildCache.inGuild() || snap == null) {
            int dx = 12, dy = 30, dw = W - 24, dh = 184;
            g.fill(dx, dy, dx + dw, dy + dh, PANEL_DEEP);
            g.renderOutline(dx, dy, dw, dh, BORDER_DIM);
            g.drawString(font, "GUILD DIRECTORY", dx + 6, dy + 5, LABEL, false);
            button(g, dx + dw - 86, dy + 3, 80, 12, "FULL DIRECTORY", true,
                    in(mx, my, dx + dw - 86, dy + 3, 80, 12));
            g.fill(dx + 4, dy + 17, dx + dw - 4, dy + 18, DIVIDER);

            String pendingTag = ClientGuildCache.pendingAppliedTag();
            long cdTicks = ClientGuildCache.leaveCooldownTicks();
            String statusLine;
            int statusCol = MUTED;
            if (cdTicks > 0L) {
                long hrs = Math.max(1L, (cdTicks + 999L) / 1000L);
                statusLine = "Leave cooldown: " + hrs + " in-game hour" + (hrs == 1L ? "" : "s") + " left.";
                statusCol = HIGHLIGHT;
            } else if (!pendingTag.isEmpty()) {
                statusLine = "Pending application to [" + pendingTag + "]. Speak to Receptionist to found a guild.";
                statusCol = HIGHLIGHT;
            } else {
                statusLine = "Join an open guild, apply below, or found one at the Receptionist (C+, "
                        + com.projectzero.guilds.GuildRules.FOUNDING_FEE + " M).";
            }
            g.drawString(font, font.plainSubstrByWidth(statusLine, dw - 12), dx + 6, dy + 21, statusCol, false);

            var dir = ClientGuildCache.directory();
            int maxShow = 5;
            int rowH = 29;
            int listTop = dy + 33;
            if (dir.isEmpty()) {
                g.drawCenteredString(font, "No guilds listed yet.", W / 2, listTop + 56, MUTED);
            } else {
                int maxScroll = Math.max(0, dir.size() - maxShow);
                guildScroll = Math.max(0, Math.min(guildScroll, maxScroll));
                int shown = Math.min(maxShow, dir.size() - guildScroll);
                for (int i = 0; i < shown; i++) {
                    var e = dir.get(guildScroll + i);
                    int ry = listTop + i * rowH;
                    g.fill(dx + 4, ry, dx + dw - 4, ry + rowH - 2, 0x200E2234);
                    g.renderOutline(dx + 4, ry, dw - 8, rowH - 2, 0x443FD0FF);

                    String tagStr = "[" + e.tag() + "] ";
                    g.drawString(font, tagStr, dx + 8, ry + 3, e.npcGuild() ? HIGHLIGHT : LABEL, false);
                    int nx = dx + 8 + font.width(tagStr);
                    String nameTxt = e.name() + (e.npcGuild() ? " (NPC)" : "");
                    g.drawString(font, font.plainSubstrByWidth(nameTxt, 118), nx, ry + 3, VALUE, false);

                    String meta = "Lv" + e.level() + " " + e.members() + "m Best:" + e.highestGateRank()
                            + " Min:" + e.minRank() + " " + e.recruiting().displayName();
                    String trimmedMeta = font.plainSubstrByWidth(meta, 140);
                    g.drawString(font, trimmedMeta, dx + dw - 58 - font.width(trimmedMeta), ry + 3, LABEL, false);

                    String sub = "Master: " + e.master() + (e.motto().isEmpty() ? "" : " — " + e.motto());
                    g.drawString(font, font.plainSubstrByWidth(sub, dw - 72), dx + 8, ry + 15, MUTED, false);

                    int bx = dx + dw - 52;
                    int byBtn = ry + 7;
                    boolean closed = e.recruiting() == com.projectzero.guilds.GuildData.RecruitingStatus.CLOSED;
                    boolean applied = !pendingTag.isEmpty() && pendingTag.equalsIgnoreCase(e.tag());
                    boolean canAct = cdTicks <= 0L && !closed && pendingTag.isEmpty();
                    String btnTxt = applied ? "SENT"
                            : (closed ? "CLOSED" : (e.recruiting() == com.projectzero.guilds.GuildData.RecruitingStatus.OPEN && !e.npcGuild() ? "JOIN" : "APPLY"));
                    button(g, bx, byBtn, 44, 13, btnTxt, canAct, canAct && in(mx, my, bx, byBtn, 44, 13));
                }
            }
            return null;
        }

        // Left summary card (emblem, identity, level, bank, quick actions)
        int lx = 10, ly = 30, lw = 114, lh = 184;
        g.fill(lx, ly, lx + lw, ly + lh, PANEL_DEEP);
        g.renderOutline(lx, ly, lw, lh, BORDER_DIM);

        // Emblem frame — TODO(claude-art): ornate guild emblem frame & banner display.
        int ex = lx + 6, ey = ly + 6, es = 26;
        g.fill(ex, ey, ex + es, ey + es, 0xFF0E2234);
        g.renderOutline(ex, ey, es, es, HIGHLIGHT);
        net.minecraft.world.item.ItemStack emblemItem = net.minecraft.world.item.ItemStack.EMPTY;
        if (snap.emblemBanner().contains("BannerStack") && minecraft != null && minecraft.level != null) {
            emblemItem = net.minecraft.world.item.ItemStack.parseOptional(
                    minecraft.level.registryAccess(), snap.emblemBanner().getCompound("BannerStack"));
        }
        if (!emblemItem.isEmpty()) {
            g.renderItem(emblemItem, ex + 5, ey + 5);
        } else {
            g.drawCenteredString(font, snap.tag(), ex + es / 2, ey + 9, HIGHLIGHT);
        }

        g.drawString(font, "[" + snap.tag() + "]", ex + es + 5, ey + 2, HIGHLIGHT, false);
        g.drawString(font, font.plainSubstrByWidth(snap.name(), lw - es - 15), ex + es + 5, ey + 13, VALUE, false);

        // Level & XP bar
        int yCur = ly + 38;
        g.drawString(font, "LV " + snap.level(), lx + 6, yCur, LABEL, false);
        String xpTxt = snap.xp() + "/" + Math.max(snap.nextLevelXp(), 1L);
        g.drawString(font, xpTxt, lx + lw - 6 - font.width(xpTxt), yCur, MUTED, false);
        g.fill(lx + 6, yCur + 10, lx + lw - 6, yCur + 13, BAR_BG);
        float xpFill = snap.nextLevelXp() <= 0 ? 1F : Math.min(1F, snap.xp() / (float) snap.nextLevelXp());
        g.fill(lx + 6, yCur + 10, lx + 6 + Math.round((lw - 12) * xpFill), yCur + 13, XP_FILL);

        yCur += 18;
        g.drawString(font, "Rank: " + snap.myRank().displayName(), lx + 6, yCur, VALUE, false);
        yCur += 11;
        g.drawString(font, "Clears: " + snap.gatesCleared() + "  Best: " + snap.highestGateRank(), lx + 6, yCur, MUTED, false);
        yCur += 11;
        g.drawString(font, snap.hasHall() && snap.hallPos() != null
                ? "Hall: " + snap.hallPos().getX() + "," + snap.hallPos().getZ()
                : "Hall: Unchartered", lx + 6, yCur, MUTED, false);

        // Guild bank & quick +/-100 Marks
        yCur += 14;
        g.fill(lx + 6, yCur - 2, lx + lw - 6, yCur - 1, DIVIDER);
        g.drawString(font, "Bank: " + snap.bankMarks() + " M", lx + 6, yCur + 2, HIGHLIGHT, false);
        int by = yCur + 14;
        boolean canBank = snap.permissions().getOrDefault(snap.myRank(), java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class))
                .contains(com.projectzero.guilds.GuildPermission.USE_BANK);
        boolean canWithdraw = !snap.npcGuild() && snap.permissions().getOrDefault(snap.myRank(), java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class))
                .contains(com.projectzero.guilds.GuildPermission.WITHDRAW_BANK);
        button(g, lx + 6, by, 48, 13, "+100 M", canBank, canBank && in(mx, my, lx + 6, by, 48, 13));
        button(g, lx + 60, by, 48, 13, "-100 M", canWithdraw, canWithdraw && in(mx, my, lx + 60, by, 48, 13));

        // Quick action buttons: Guild Chat toggle, Claim Gate, Leave
        int ay = by + 18;
        String chatLbl = ClientGuildCache.guildChatMode() ? "CHAT: GUILD" : "CHAT: ALL";
        button(g, lx + 6, ay, lw - 12, 13, chatLbl, true, in(mx, my, lx + 6, ay, lw - 12, 13));
        ay += 16;
        boolean canClaim = snap.permissions().getOrDefault(snap.myRank(), java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class))
                .contains(com.projectzero.guilds.GuildPermission.CLAIM_GATES);
        button(g, lx + 6, ay, lw - 12, 13, "CLAIM GATE", canClaim, canClaim && in(mx, my, lx + 6, ay, lw - 12, 13));
        ay += 16;
        button(g, lx + 6, ay, lw - 12, 13, "LEAVE GUILD", true, in(mx, my, lx + 6, ay, lw - 12, 13));

        // Right column: sub-tabs (MEMBERS | RANKS | PERKS | CLAIMS | APPS)
        int rx = 130, ry = 30, rw = W - rx - 10, rh = 184;
        String appsTab = snap.applications().isEmpty() ? "APPS" : "APPS(" + snap.applications().size() + ")";
        String[] tabNames = {"MEMBERS", "RANKS", "PERKS", "CLAIMS", appsTab};
        int tw = (rw - 12) / 5;
        for (int i = 0; i < 5; i++) {
            int tx = rx + i * (tw + 3);
            boolean active = guildSubTab == i;
            boolean hov = in(mx, my, tx, ry, tw, 13);
            g.fill(tx, ry, tx + tw, ry + 13, active ? 0x553FD0FF : (hov ? 0x303FD0FF : PANEL_DEEP));
            g.renderOutline(tx, ry, tw, 13, active ? BORDER : BORDER_DIM);
            g.drawCenteredString(font, tabNames[i], tx + tw / 2, ry + 3, active ? VALUE : LABEL);
        }

        int bx = rx, by0 = ry + 16, bh = rh - 16;
        g.fill(bx, by0, bx + rw, by0 + bh, PANEL_DEEP);
        g.renderOutline(bx, by0, rw, bh, BORDER_DIM);

        if (guildSubTab == 0) {
            // MEMBERS
            var members = snap.members();
            int maxShow = 10;
            int start = Math.max(0, Math.min(guildScroll, Math.max(0, members.size() - maxShow)));
            for (int i = 0; i < Math.min(maxShow, members.size() - start); i++) {
                var m = members.get(start + i);
                int rowY = by0 + 6 + i * 15;
                g.drawString(font, font.plainSubstrByWidth(m.name(), 110), bx + 8, rowY, VALUE, false);
                String rName = m.rank().displayName();
                g.drawString(font, rName, bx + rw - 8 - font.width(rName), rowY,
                        m.rank() == com.projectzero.guilds.GuildRank.GUILD_MASTER ? HIGHLIGHT : LABEL, false);
            }
        } else if (guildSubTab == 1) {
            // RANKS & EDITABLE PERMISSIONS
            boolean isMaster = !snap.npcGuild() && snap.myRank() == com.projectzero.guilds.GuildRank.GUILD_MASTER;
            g.drawString(font, snap.npcGuild() ? "NPC Guild Ranks (Earned by XP):"
                    : (isMaster ? "Click cells to edit permissions:" : "Rank Permissions (Master edits):"),
                    bx + 6, by0 + 5, MUTED, false);
            var perms = com.projectzero.guilds.GuildPermission.values();
            String[] shortCols = {"INV", "KCK", "PRM", "BNK", "WDR", "CLM", "REC"};
            int colX0 = bx + 62, colStep = 24;
            for (int c = 0; c < perms.length && c < shortCols.length; c++) {
                g.drawCenteredString(font, shortCols[c], colX0 + c * colStep + 10, by0 + 18, LABEL);
            }
            var ranks = com.projectzero.guilds.GuildRank.values();
            for (int r = 0; r < ranks.length; r++) {
                var rk = ranks[r];
                int rowY = by0 + 32 + r * 22;
                g.drawString(font, font.plainSubstrByWidth(rk.displayName(), 54), bx + 5, rowY + 3,
                        rk == com.projectzero.guilds.GuildRank.GUILD_MASTER ? HIGHLIGHT : VALUE, false);
                var set = snap.permissions().getOrDefault(rk, java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class));
                for (int c = 0; c < perms.length && c < shortCols.length; c++) {
                    int cx = colX0 + c * colStep;
                    boolean on = set.contains(perms[c]);
                    boolean editable = isMaster && rk != com.projectzero.guilds.GuildRank.GUILD_MASTER;
                    boolean hov = editable && in(mx, my, cx, rowY, 20, 14);
                    g.fill(cx, rowY, cx + 20, rowY + 14, on ? 0x553FD0FF : 0xFF0A1624);
                    g.renderOutline(cx, rowY, 20, 14, hov ? VALUE : (on ? BORDER : BORDER_DIM));
                    g.drawCenteredString(font, on ? "Y" : "-", cx + 10, rowY + 3, on ? 0xFF7BFFB0 : MUTED);
                    if (in(mx, my, cx, rowY, 20, 14)) {
                        tip = wrap(Component.literal(rk.displayName() + " — " + perms[c].displayName() + ": " + (on ? "Allowed" : "Denied")));
                    }
                }
            }
        } else if (guildSubTab == 2) {
            // PERKS
            var perks = snap.perks();
            int maxShow = 5;
            int start = Math.max(0, Math.min(guildScroll, Math.max(0, perks.size() - maxShow)));
            for (int i = 0; i < Math.min(maxShow, perks.size() - start); i++) {
                var p = perks.get(start + i);
                int rowY = by0 + 6 + i * 31;
                g.fill(bx + 5, rowY, bx + rw - 5, rowY + 27, p.unlocked() ? 0x3014384E : 0x40060C16);
                g.renderOutline(bx + 5, rowY, rw - 10, 27, p.unlocked() ? BORDER : BORDER_DIM);
                String hdr = "LV " + p.level() + " · " + p.name();
                g.drawString(font, font.plainSubstrByWidth(hdr, rw - 56), bx + 10, rowY + 4, p.unlocked() ? HIGHLIGHT : MUTED, false);
                String st = p.unlocked() ? "ACTIVE" : "LOCKED";
                g.drawString(font, st, bx + rw - 10 - font.width(st), rowY + 4, p.unlocked() ? 0xFF7BFFB0 : MUTED, false);
                g.drawString(font, font.plainSubstrByWidth(p.description(), rw - 20), bx + 10, rowY + 15, p.unlocked() ? VALUE : MUTED, false);
            }
        } else if (guildSubTab == 3) {
            // CLAIMS
            var claims = ClientGuildCache.publicClaims().stream().filter(c -> c.ownGuild()).toList();
            if (claims.isEmpty()) {
                g.drawCenteredString(font, "No active gate claims.", bx + rw / 2, by0 + 54, MUTED);
                g.drawCenteredString(font, "Officers+ can claim gates via /pz guild claim", bx + rw / 2, by0 + 70, MUTED);
                g.drawCenteredString(font, "or Shift + Right-Click on an open gate.", bx + rw / 2, by0 + 82, MUTED);
            } else {
                for (int i = 0; i < Math.min(8, claims.size()); i++) {
                    var c = claims.get(i);
                    int rowY = by0 + 8 + i * 19;
                    long mins = c.ticksRemaining() / 1200L;
                    String line = c.rank().name() + "-Rank Gate at " + c.gatePos().getX() + ", " + c.gatePos().getZ();
                    g.drawString(font, font.plainSubstrByWidth(line, rw - 54), bx + 8, rowY, VALUE, false);
                    String rem = mins + "m left";
                    g.drawString(font, rem, bx + rw - 8 - font.width(rem), rowY, HIGHLIGHT, false);
                }
            }
        } else {
            // APPS & RECRUITING (§26b)
            boolean canRec = !snap.npcGuild() && snap.permissions().getOrDefault(snap.myRank(),
                    java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class))
                    .contains(com.projectzero.guilds.GuildPermission.MANAGE_RECRUITING);
            boolean canInvite = !snap.npcGuild() && snap.permissions().getOrDefault(snap.myRank(),
                    java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class))
                    .contains(com.projectzero.guilds.GuildPermission.INVITE);
            g.drawString(font, "Recruiting: " + snap.recruiting().displayName() + " (Min " + snap.minRank() + ")",
                    bx + 6, by0 + 6, LABEL, false);
            if (canRec) {
                button(g, bx + rw - 92, by0 + 3, 44, 13, "MODE", true, in(mx, my, bx + rw - 92, by0 + 3, 44, 13));
                button(g, bx + rw - 44, by0 + 3, 38, 13, "RANK", true, in(mx, my, bx + rw - 44, by0 + 3, 38, 13));
            }
            if (!snap.motto().isEmpty()) {
                g.drawString(font, font.plainSubstrByWidth("\"" + snap.motto() + "\"", rw - 12), bx + 6, by0 + 19, MUTED, false);
            } else if (canRec) {
                g.drawString(font, "Set motto: /pz guild motto <text>", bx + 6, by0 + 19, MUTED, false);
            }
            g.fill(bx + 4, by0 + 30, bx + rw - 4, by0 + 31, DIVIDER);

            if (snap.npcGuild()) {
                g.drawCenteredString(font, "NPC guild applications are handled by " + snap.name() + ".", bx + rw / 2, by0 + 70, MUTED);
            } else if (!canInvite) {
                g.drawCenteredString(font, "Requires Invite permission to review applications.", bx + rw / 2, by0 + 70, MUTED);
            } else if (snap.applications().isEmpty()) {
                g.drawCenteredString(font, "No pending applications.", bx + rw / 2, by0 + 70, MUTED);
            } else {
                var apps = snap.applications();
                int maxShow = 6;
                int start = Math.max(0, Math.min(guildScroll, Math.max(0, apps.size() - maxShow)));
                for (int i = 0; i < Math.min(maxShow, apps.size() - start); i++) {
                    var a = apps.get(start + i);
                    int rowY = by0 + 36 + i * 21;
                    g.drawString(font, font.plainSubstrByWidth(a.playerName() + " [" + a.hunterRank() + "]", rw - 102),
                            bx + 6, rowY + 3, VALUE, false);
                    int ax = bx + rw - 90;
                    int rfx = bx + rw - 46;
                    button(g, ax, rowY, 42, 14, "ACCEPT", true, in(mx, my, ax, rowY, 42, 14));
                    button(g, rfx, rowY, 40, 14, "REFUSE", true, in(mx, my, rfx, rowY, 40, 14));
                }
            }
        }
        return tip;
    }

    private void renderHologramBay(GuiGraphics g) {
        g.fill(HX, HY, HX + HW, HY + HH, PANEL_DEEP);
        g.renderOutline(HX, HY, HW, HH, BORDER_DIM);
        // Faint grid.
        for (int x = HX + 8; x < HX + HW; x += 8) g.fill(x, HY + 1, x + 1, HY + HH - 1, 0x103FD0FF);
        for (int y = HY + 8; y < HY + HH; y += 8) g.fill(HX + 1, y, HX + HW - 1, y + 1, 0x103FD0FF);
        // Projector beam: a soft cone rising from the emitter.
        int cx = HX + HW / 2, base = HY + HH - 20;
        for (int i = 0; i < 120; i++) {
            int half = 10 + i * 30 / 120;
            int alpha = Math.max(0, 0x30 - i / 4);
            g.fill(cx - half, base - i, cx + half, base - i + 1, (alpha << 24) | 0x3FD0FF);
        }
        // Emitter disc (stacked ellipse rows), pulsing.
        float pulse = 0.6F + 0.4F * (float) Math.sin(spin * 0.08F);
        for (int r = 0; r < 6; r++) {
            int half = 34 - r * 4;
            int a = (int) ((0x40 + r * 0x20) * pulse);
            g.fill(cx - half, base + r, cx + half, base + r + 1, (Math.min(255, a) << 24) | 0x3FD0FF);
        }
        g.fill(cx - 36, base + 6, cx + 36, base + 7, BORDER);
        // TODO(claude-art): style armor weight indicator on the Status window.
        Player p = Minecraft.getInstance().player;
        if (p != null) {
            var weight = com.projectzero.combat.ArmorWeightRules.overall(p);
            g.drawCenteredString(font, Component.literal("ARMOR: " + weight.displayName), cx, HY + 5, LABEL);
        }
    }

    private void renderHologramEntity(GuiGraphics g) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        float cx = left + (HX + HW / 2F) * scale;
        float cy = top + (HY + HH / 2F - 6) * scale;
        float size = 62F * scale;

        float bodyRot = player.yBodyRot, yRot = player.getYRot(), xRot = player.getXRot();
        float headO = player.yHeadRotO, head = player.yHeadRot;
        player.yBodyRot = 180F;
        player.setYRot(180F);
        player.setXRot(0F);
        player.yHeadRot = 180F;
        player.yHeadRotO = 180F;

        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).rotateY((float) Math.toRadians(spin));
        // Cyan wash with a faint flicker: hologram, not a mirror.
        float flicker = 0.92F + 0.08F * (float) Math.sin(spin * 0.9F) * (float) Math.sin(spin * 0.37F);
        RenderSystem.setShaderColor(0.42F * flicker, 0.9F * flicker, 1F * flicker, 1F);
        InventoryScreen.renderEntityInInventory(g, cx, cy, size,
                new Vector3f(0F, player.getBbHeight() / 2F, 0F), pose, null, player);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

        player.yBodyRot = bodyRot;
        player.setYRot(yRot);
        player.setXRot(xRot);
        player.yHeadRotO = headO;
        player.yHeadRot = head;
    }

    private void renderHologramOverlay(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        // Scanlines over the model, and one bright band sweeping upward.
        for (int y = HY + 2; y < HY + HH - 24; y += 3) g.fill(HX + 1, y, HX + HW - 1, y + 1, 0x1A0A1220);
        int band = HY + HH - 24 - (int) ((spin * 0.9F) % (HH - 26));
        g.fill(HX + 1, band, HX + HW - 1, band + 2, 0x303FD0FF);
        g.pose().popPose();
    }

    /** Draws the right column. Returns the tooltip to show, if any. */
    private List<FormattedCharSequence> renderInfo(GuiGraphics g, double mx, double my) {
        Minecraft mc = Minecraft.getInstance();
        PlayerStats s = ClientStatsCache.get();
        Player player = mc.player;
        List<FormattedCharSequence> tip = null;

        // Header buttons (MARKS, STORY, STANDING, SUMMONS, GEAR).
        renderHeaderButtons(g, mx, my);
        button(g, MASTERY_X, MASTERY_Y, MASTERY_W, MASTERY_H, Component.translatable("screen.projectzero.mastery.button").getString(),
                true, in(mx, my, MASTERY_X, MASTERY_Y, MASTERY_W, MASTERY_H));
        boolean store = com.projectzero.store.StoreRules.open(s.level());
        button(g, STORE_X, MASTERY_Y, STORE_W, MASTERY_H, store ? Component.translatable("screen.projectzero.store.button").getString() : "LV " + com.projectzero.store.StoreRules.LEVEL,
                store, store && in(mx, my, STORE_X, MASTERY_Y, STORE_W, MASTERY_H));
        if (monarch()) button(g, MASTERY_X, CROWN_Y, MASTERY_W, MASTERY_H, Component.translatable("screen.projectzero.crown.button").getString(),
                true, in(mx, my, MASTERY_X, CROWN_Y, MASTERY_W, MASTERY_H));

        int col1 = RX, col2 = RX + RW / 2 + 4;
        String name = player != null ? player.getGameProfile().getName() : "?";
        field(g, "NAME", font.plainSubstrByWidth(name, RW / 2 - 40), col1, 32);
        field(g, "LEVEL", String.valueOf(s.level()), col2, 32);

        // JOB
        PlayerJob job = ClientJobCache.get();
        g.drawString(font, "JOB: ", col1, 46, LABEL, false);
        int jobX = col1 + font.width("JOB: ");
        if (!job.hasJob()) {
            g.drawString(font, Component.translatable("projectzero.job.none"), jobX, 46, VALUE, false);
        } else {
            JobRarity rarity = ClientJobCache.rarity();
            // TODO(claude-art): restyle Base -> Advanced badge and crest treatment in StatusScreen.
            Component jobName = job.hasAdvancedForm()
                    ? Job.displayName(job.jobId()).copy()
                            .append(Component.literal(" \u2192 ").withStyle(net.minecraft.ChatFormatting.GRAY))
                            .append(Job.displayName(job.advancedJobId()))
                    : Job.displayName(job.jobId());
            Component whole = jobName;
            // Both names rarely fit beside the title: then the current one alone, and both in the tooltip.
            if (jobX + font.width(jobName) > col2 - 4) {
                jobName = Job.displayName(job.hasAdvancedForm() ? job.advancedJobId() : job.jobId());
            }
            g.drawString(font, jobName, jobX, 46, rarity != null ? rarity.argb() : MUTED, false);
            if (in(mx, my, jobX, 45, font.width(jobName), 10)) {
                tip = wrap(whole, Component.translatable("projectzero.job.tooltip",
                        rarity != null ? rarity.displayName() : Component.literal("?"), job.jobLevel()));
            }
        }

        // TITLE (click to cycle)
        PlayerTitles titles = ClientTitlesCache.get();
        g.drawString(font, "TITLE: ", col2, 46, LABEL, false);
        int titleX = col2 + font.width("TITLE: ");
        ResourceLocation eq = titles.equipped();
        String titleValue = eq != null ? Title.displayName(eq).getString() : "None";
        if (ClientAssociationCache.registered()) titleValue += " · Rank " + ClientAssociationCache.rank();
        String titleText = font.plainSubstrByWidth(titleValue,
                RX + RW - titleX);
        g.drawString(font, titleText, titleX, 46, eq != null ? HIGHLIGHT : (titles.unlocked().isEmpty() ? MUTED : VALUE), false);
        if (in(mx, my, col2, 44, RX + RW - col2, 12)) {
            List<Component> lines = new ArrayList<>();
            if (eq != null) {
                lines.add(Title.displayName(eq).copy().withStyle(ChatFormatting.GOLD));
                lines.add(Title.description(eq).copy().withStyle(ChatFormatting.WHITE));
            }
            lines.add(Component.translatable("projectzero.title.cycle_hint", titles.unlocked().size())
                    .withStyle(ChatFormatting.GRAY));
            tip = wrap(lines.toArray(Component[]::new));
        }

        // HP / MP / XP bars.
        if (player != null) {
            bar(g, col1, 60, RW / 2 - 6, "HP", Math.round(player.getHealth()), Math.round(player.getMaxHealth()), HP_FILL);
        }
        bar(g, col2, 60, RW / 2 - 4, "MP", ClientSkillsCache.currentMana(), ClientSkillsCache.maxMana(), MP_FILL);
        boolean atCeiling = s.isAtCeiling(ClientJobCache.noCeiling());
        float progress = (s.isMaxLevel() || atCeiling) ? 1F : (float) s.xp() / s.xpToNext();
        g.fill(col1, 80, RX + RW, 84, BAR_BG);
        g.fill(col1, 80, col1 + Math.round(RW * Math.min(1F, progress)), 84, atCeiling ? HIGHLIGHT : XP_FILL);
        String xpText = xpBarLabel(s);
        g.drawCenteredString(font, xpText, RX + RW / 2, 87, atCeiling ? HIGHLIGHT : MUTED);

        com.projectzero.sect.SectRank sectRank = ClientSectCache.rank();
        if (sectRank != com.projectzero.sect.SectRank.OUTSIDER) {
            String sectLine = Component.translatable("screen.projectzero.status.sect_line",
                    Component.translatable(sectRank.displayKey()).getString()).getString();
            g.drawString(font, font.plainSubstrByWidth(sectLine, RW), col1, 90, HIGHLIGHT, false);
        }

        g.fill(RX, 98, RX + RW, 99, DIVIDER);

        // Stats.
        boolean hasSixth = ClientGrandmasterCache.hasSpecialStat();
        int statTop = hasSixth ? 102 : STAT_TOP;
        int statRow = hasSixth ? 12 : STAT_ROW;
        boolean hasPoints = s.unspentPoints() > 0;
        for (Stat stat : Stat.values()) {
            int y = statTop + stat.ordinal() * statRow;
            g.drawString(font, stat.displayName().getString().toUpperCase(), col1, y, LABEL, false);
            String baseStr = String.valueOf(s.get(stat));
            int valX = RX + RW - 92;
            g.drawString(font, baseStr, valX, y, VALUE, false);
            int bonus = ClientBonusCache.get(stat);
            if (bonus != 0) {
                g.drawString(font, " (" + (bonus > 0 ? "+" : "") + bonus + ")", valX + font.width(baseStr), y,
                        bonus > 0 ? 0xFF55E075 : 0xFFFF6666, false);
            }
            int bx = RX + RW - 13, by = y - 2;
            button(g, bx, by, 12, 12, "+", hasPoints, onPlus(mx, my, by));
            if (in(mx, my, col1, y - 2, RW - 16, statRow)) tip = wrap(stat.description());
        }
        // Sixth Grandmaster stat (Martial Sum) — shown ONLY to players who hold it (§22i).
        if (hasSixth) {
            int y = statTop + Stat.values().length * statRow;
            int val = ClientGrandmasterCache.specialStatValue();
            // TODO(claude-art): replace placeholder 8x8 gold monogram badge with custom Martial Sum stat icon.
            g.fill(col1, y, col1 + 8, y + 8, PANEL_DEEP);
            g.renderOutline(col1, y, 8, 8, HIGHLIGHT);
            g.drawString(font, Component.translatable("grandmaster.projectzero.stat.martial_sum").getString().toUpperCase(),
                    col1 + 11, y, HIGHLIGHT, false);
            g.drawString(font, String.valueOf(val), RX + RW - 92, y, HIGHLIGHT, false);
            if (in(mx, my, col1, y - 1, RW - 4, statRow)) {
                int dmgPct = (int) Math.round(val * com.projectzero.grandmaster.GrandmasterRules.UNARMED_STAFF_DAMAGE_PER_POINT * 100.0);
                int poisePct = (int) Math.round(val * com.projectzero.grandmaster.GrandmasterRules.POISE_DAMAGE_PER_POINT * 100.0);
                int techPct = (int) Math.round(val * com.projectzero.grandmaster.GrandmasterRules.SECT_TECHNIQUE_STRENGTH_PER_POINT * 100.0);
                tip = wrap(
                        Component.translatable("grandmaster.projectzero.stat.martial_sum").withStyle(ChatFormatting.GOLD),
                        Component.translatable("grandmaster.projectzero.stat.martial_sum.desc", dmgPct, poisePct, techPct)
                                .withStyle(ChatFormatting.WHITE));
            }
        }
        String pts = String.valueOf(s.unspentPoints());
        int levelEnd = col2 + font.width("LEVEL: " + s.level());
        String ptsLabel = levelEnd + 8 + font.width("POINTS: " + pts) > RX + RW ? "PTS: " : "POINTS: ";
        int ptsW = font.width(ptsLabel + pts);
        g.drawString(font, ptsLabel, RX + RW - ptsW, 32, LABEL, false);
        g.drawString(font, pts, RX + RW - font.width(pts), 32, hasPoints ? HIGHLIGHT : MUTED, false);

        g.fill(RX, SKILL_Y - 8, RX + RW, SKILL_Y - 7, DIVIDER);

        // Skill loadout: the live preset's 4 slots. Click opens the Skills window.
        PlayerSkills skills = ClientSkillsCache.get();
        int slotStride = RW / 4;
        for (int i = 0; i < ModKeyBindings.SKILL_KEYS.length && i < 4; i++) {
            int sx = RX + i * slotStride, sy = SKILL_Y;
            ResourceLocation id = skills.slot(i);
            boolean hover = in(mx, my, sx, sy, slotStride - 4, SKILL_SLOT);
            g.fill(sx, sy, sx + SKILL_SLOT, sy + SKILL_SLOT, PANEL_DEEP);
            g.renderOutline(sx, sy, SKILL_SLOT, SKILL_SLOT, hover ? VALUE : (id != null ? BORDER : BORDER_DIM));
            if (id != null) {
                if (SkillHudOverlay.hasIcon(mc, id)) {
                    g.blit(SkillHudOverlay.iconOf(id), sx + 3, sy + 3, 0, 0, 16, 16, 16, 16);
                } else {
                    String ini = SkillHudOverlay.initials(Skill.displayName(id).getString());
                    g.drawString(font, ini, sx + (SKILL_SLOT - font.width(ini)) / 2, sy + 7, LABEL, false);
                }
            }
            String key = ModKeyBindings.SKILL_KEYS[i].getTranslatedKeyMessage().getString().toUpperCase();
            g.drawString(font, font.plainSubstrByWidth(key, slotStride - SKILL_SLOT - 6), sx + SKILL_SLOT + 4, sy + 1, LABEL, false);
            String skillName = id != null ? Skill.displayName(id).getString() : "Empty";
            g.pose().pushPose();
            g.pose().translate(sx + SKILL_SLOT + 4, sy + 12, 0);
            g.pose().scale(0.75F, 0.75F, 1F);
            g.drawString(font, font.plainSubstrByWidth(skillName, (int) ((slotStride - SKILL_SLOT - 8) / 0.75F)),
                    0, 0, id != null ? VALUE : MUTED, false);
            g.pose().popPose();
            if (hover) {
                List<Component> lines = new ArrayList<>();
                if (id != null) {
                    lines.add(Skill.displayName(id).copy().withStyle(ChatFormatting.AQUA));
                    SyncSkillsPacket.SkillMeta meta = ClientSkillsCache.meta(id);
                    if (meta != null) lines.add(Component.literal(meta.manaCost() + " MP").withStyle(ChatFormatting.BLUE));
                }
                lines.add(Component.literal("Click to open the Skills window ("
                        + ModKeyBindings.OPEN_SKILLS.getTranslatedKeyMessage().getString().toUpperCase() + ").")
                        .withStyle(ChatFormatting.GRAY));
                lines.add(Component.literal(activeLearned(skills).size() + " active skills learned.")
                        .withStyle(ChatFormatting.DARK_GRAY));
                tip = wrap(lines.toArray(Component[]::new));
            }
        }
        return tip;
    }

    private List<FormattedCharSequence> wrap(Component... lines) {
        List<FormattedCharSequence> out = new ArrayList<>();
        int max = Math.max(120, Math.min(220, width / 2 - 10));
        for (Component c : lines) out.addAll(font.split(c, max));
        return out;
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, boolean active, boolean hover) {
        int border = !active ? BORDER_DIM : hover ? VALUE : BORDER;
        g.fill(x, y, x + w, y + h, hover && active ? 0x603FD0FF : PANEL_DEEP);
        g.renderOutline(x, y, w, h, border);
        g.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, active ? (hover ? VALUE : LABEL) : MUTED);
    }

    private void bar(GuiGraphics g, int x, int y, int w, String label, int value, int max, int fill) {
        g.drawString(font, label, x, y, LABEL, false);
        String num = value + " / " + max;
        g.drawString(font, num, x + w - font.width(num), y, VALUE, false);
        g.fill(x, y + 10, x + w, y + 13, BAR_BG);
        float f = max <= 0 ? 0F : Math.min(1F, value / (float) max);
        g.fill(x, y + 10, x + Math.round(w * f), y + 13, fill);
    }

    private void field(GuiGraphics g, String label, String value, int x, int y) {
        g.drawString(font, label + ": ", x, y, LABEL, false);
        g.drawString(font, value, x + font.width(label + ": "), y, VALUE, false);
    }

    // ------------------------------------------------------------------ input

    private static List<ResourceLocation> activeLearned(PlayerSkills skills) {
        List<ResourceLocation> out = new ArrayList<>();
        for (ResourceLocation id : skills.learned()) {
            SyncSkillsPacket.SkillMeta meta = ClientSkillsCache.meta(id);
            if (meta != null && meta.active()) out.add(id);
        }
        out.sort(null);
        return out;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (page == Page.STANDING) {
            int maxScroll = Math.max(0, ClientStandingCache.metFactions().size() - STANDING_VISIBLE_ROWS);
            if (maxScroll > 0) {
                standingScroll = Math.max(0, Math.min(maxScroll, standingScroll - (int) Math.signum(scrollY)));
                return true;
            }
        } else if (page == Page.GUILD) {
            guildScroll = Math.max(0, guildScroll - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = lx(mouseX), my = ly(mouseY);

        if (button == 0 && in(mx, my, STANDING_X, STANDING_Y, STANDING_W, STANDING_H)) {
            click();
            page = page == Page.STANDING || page == Page.MASTERY ? Page.STATUS : Page.STANDING;
            return true;
        }
        if (button == 0 && in(mx, my, GUILD_X, GUILD_Y, GUILD_W, GUILD_H)) {
            click();
            page = (page == Page.GUILD) ? Page.STATUS : Page.GUILD;
            return true;
        }
        if (button == 0 && in(mx, my, GEAR_X, GEAR_Y, GEAR_W, GEAR_H)) {
            click();
            ModNetwork.sendToServer(new OpenAccessoriesPacket());
            return true;
        }
        if (button == 0 && com.projectzero.client.story.ClientStoryCache.isEnabled()
                && in(mx, my, STORY_X, STORY_Y, STORY_W, STORY_H)) {
            click();
            com.projectzero.client.story.StoryScreen.open();
            return true;
        }
        if (button == 0 && ClientJobCache.hasCompanions()
                && in(mx, my, SUMMONS_X, SUMMONS_Y, SUMMONS_W, SUMMONS_H)) {
            click();
            CompanionsScreen.open();
            return true;
        }
        if (page == Page.STANDING || page == Page.MASTERY) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (page == Page.GUILD) {
            if (button == 0 && handleGuildClick(mx, my)) return true;
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0 && in(mx, my, STORE_X, MASTERY_Y, STORE_W, MASTERY_H)) {
            if (com.projectzero.store.StoreRules.open(ClientStatsCache.get().level())) {
                click();
                ModNetwork.sendToServer(new com.projectzero.network.StoreActionPacket(com.projectzero.network.StoreActionPacket.OPEN, 0, 0));
            }
            return true;
        }
        if (button == 0 && monarch() && in(mx, my, MASTERY_X, CROWN_Y, MASTERY_W, MASTERY_H)) {
            click();
            ModNetwork.sendToServer(com.projectzero.network.CrownActionPacket.of(com.projectzero.network.CrownActionPacket.Action.OPEN));
            return true;
        }
        if (button == 0 && in(mx, my, MASTERY_X, MASTERY_Y, MASTERY_W, MASTERY_H)) {
            click();
            page = Page.MASTERY;
            return true;
        }
        if (button == 0 && in(mx, my, RX + RW / 2 + 4, 44, RW / 2 - 4, 12)) {
            if (!ClientTitlesCache.get().unlocked().isEmpty()) {
                click();
                ModNetwork.sendToServer(new CycleTitlePacket());
            }
            return true;
        }
        if (button == 0 && ClientStatsCache.get().unspentPoints() > 0) {
            boolean hasSixth = ClientGrandmasterCache.hasSpecialStat();
            int statTop = hasSixth ? 102 : STAT_TOP;
            int statRow = hasSixth ? 12 : STAT_ROW;
            for (Stat stat : Stat.values()) {
                int y = statTop + stat.ordinal() * statRow - 2;
                if (onPlus(mx, my, y)) {
                    click();
                    ModNetwork.sendToServer(new AllocateStatPacket(stat));
                    return true;
                }
            }
        }
        // Skill slots: the loadout lives in its own window now.
        if (in(mx, my, RX, SKILL_Y, RW, SKILL_SLOT)) {
            click();
            SkillLoadoutScreen.open();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleGuildClick(double mx, double my) {
        var snap = ClientGuildCache.guild();
        if (!ClientGuildCache.inGuild() || snap == null) {
            int dx = 12, dy = 30, dw = W - 24;
            if (in(mx, my, dx + dw - 86, dy + 3, 80, 12)) {
                click();
                ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.openDirectory());
                return true;
            }
            var dir = ClientGuildCache.directory();
            int maxShow = 5, rowH = 29, listTop = dy + 33;
            String pendingTag = ClientGuildCache.pendingAppliedTag();
            long cdTicks = ClientGuildCache.leaveCooldownTicks();
            int shown = Math.min(maxShow, Math.max(0, dir.size() - guildScroll));
            for (int i = 0; i < shown; i++) {
                var e = dir.get(guildScroll + i);
                int ry = listTop + i * rowH;
                int bx = dx + dw - 52;
                int byBtn = ry + 7;
                boolean closed = e.recruiting() == com.projectzero.guilds.GuildData.RecruitingStatus.CLOSED;
                boolean canAct = cdTicks <= 0L && !closed && pendingTag.isEmpty();
                if (canAct && in(mx, my, bx, byBtn, 44, 13)) {
                    click();
                    ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.applyOrJoin(e.tag()));
                    return true;
                }
            }
            return false;
        }

        int lx = 10, ly = 30, lw = 114;
        int by = ly + 38 + 18 + 11 + 11 + 14 + 14;
        if (in(mx, my, lx + 6, by, 48, 13)) {
            click();
            ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.deposit(100L));
            return true;
        }
        if (in(mx, my, lx + 60, by, 48, 13)) {
            click();
            ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.withdraw(100L));
            return true;
        }
        int ay = by + 18;
        if (in(mx, my, lx + 6, ay, lw - 12, 13)) {
            click();
            ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.toggleChat());
            return true;
        }
        ay += 16;
        if (in(mx, my, lx + 6, ay, lw - 12, 13)) {
            click();
            ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.claimGate());
            return true;
        }
        ay += 16;
        if (in(mx, my, lx + 6, ay, lw - 12, 13)) {
            click();
            ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.leave());
            return true;
        }

        int rx = 130, ry = 30, rw = W - rx - 10;
        int tw = (rw - 12) / 5;
        for (int i = 0; i < 5; i++) {
            int tx = rx + i * (tw + 3);
            if (in(mx, my, tx, ry, tw, 13)) {
                click();
                guildSubTab = i;
                guildScroll = 0;
                return true;
            }
        }

        // Master permission toggle matrix
        if (guildSubTab == 1 && !snap.npcGuild() && snap.myRank() == com.projectzero.guilds.GuildRank.GUILD_MASTER) {
            int by0 = ry + 16;
            int colX0 = rx + 62, colStep = 24;
            var perms = com.projectzero.guilds.GuildPermission.values();
            var ranks = com.projectzero.guilds.GuildRank.values();
            for (int r = 0; r < ranks.length; r++) {
                var rk = ranks[r];
                if (rk == com.projectzero.guilds.GuildRank.GUILD_MASTER) continue;
                int rowY = by0 + 32 + r * 22;
                var set = snap.permissions().getOrDefault(rk, java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class));
                for (int c = 0; c < perms.length; c++) {
                    int cx = colX0 + c * colStep;
                    if (in(mx, my, cx, rowY, 20, 14)) {
                        click();
                        ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.togglePerm(rk, perms[c], !set.contains(perms[c])));
                        return true;
                    }
                }
            }
        }

        // Applications & recruiting controls (§26b)
        if (guildSubTab == 4 && !snap.npcGuild()) {
            int by0 = ry + 16;
            var myPerms = snap.permissions().getOrDefault(snap.myRank(),
                    java.util.EnumSet.noneOf(com.projectzero.guilds.GuildPermission.class));
            if (myPerms.contains(com.projectzero.guilds.GuildPermission.MANAGE_RECRUITING)) {
                if (in(mx, my, rx + rw - 92, by0 + 3, 44, 13)) {
                    click();
                    var statuses = com.projectzero.guilds.GuildData.RecruitingStatus.values();
                    var next = statuses[(snap.recruiting().ordinal() + 1) % statuses.length];
                    ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.setRecruiting(next, null));
                    return true;
                }
                if (in(mx, my, rx + rw - 44, by0 + 3, 38, 13)) {
                    click();
                    var hrs = com.projectzero.association.HunterRank.values();
                    int curIdx = 0;
                    for (int i = 0; i < hrs.length; i++) {
                        if (hrs[i].name().equals(snap.minRank())) { curIdx = i; break; }
                    }
                    var nextRank = hrs[(curIdx + 1) % hrs.length];
                    ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.setRecruiting(snap.recruiting(), nextRank));
                    return true;
                }
            }
            if (myPerms.contains(com.projectzero.guilds.GuildPermission.INVITE)) {
                var apps = snap.applications();
                int maxShow = 6;
                int start = Math.max(0, Math.min(guildScroll, Math.max(0, apps.size() - maxShow)));
                for (int i = 0; i < Math.min(maxShow, apps.size() - start); i++) {
                    var a = apps.get(start + i);
                    int rowY = by0 + 36 + i * 21;
                    int ax = rx + rw - 90;
                    int rfx = rx + rw - 46;
                    if (in(mx, my, ax, rowY, 42, 14)) {
                        click();
                        ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.acceptApp(a.playerId()));
                        return true;
                    }
                    if (in(mx, my, rfx, rowY, 40, 14)) {
                        click();
                        ModNetwork.sendToServer(com.projectzero.network.GuildActionPacket.refuseApp(a.playerId()));
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeyBindings.OPEN_STATUS.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public static String xpBarLabel(PlayerStats s) {
        if (s.isMaxLevel()) return "MAX LEVEL";
        if (s.isAtCeiling(ClientJobCache.noCeiling())) return "LEVEL CEILING";
        return "XP " + s.xp() + " / " + s.xpToNext();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
