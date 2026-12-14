package com.projectzero.client.guide;

import com.mojang.blaze3d.systems.RenderSystem;
import com.projectzero.guide.GuideReward;
import com.projectzero.network.ClaimGuideRewardPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncGuidePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Two-page interactive playthrough guide book screen for The Hunter's Road (DESIGN-DOCUMENT.md §27).
 *
 * <p>Uses Claude's art sheet ({@link GuideBookArt}) directly, does not pause the game, closes on
 * {@code Esc} or the inventory key ({@code E}), and scales cleanly on small GUI resolutions without
 * cropping.
 */
public class GuideBookScreen extends Screen {
    private static final int SPREAD_W = 300;
    private static final int SPREAD_H = 190;
    private static final int ROWS_PER_PAGE = 6;

    // Paper & System ink palette (drawn WITHOUT shadow on paper).
    private static final int INK = 0xFF22324A;
    private static final int MUTED_INK = 0xFF5C6878;
    private static final int CYAN_INK = 0xFF165C80;
    private static final int GOLD = 0xFF966828;
    private static final int BUTTON_TEXT = 0xFFDCFAFF;
    private static final int TAB_WHITE = 0xFFFFFFFF;
    private static final int TAB_GRAY = 0xFF9AA4B2;

    // Coordinates relative to spread top-left.
    private static final int TAB_X = 296;
    private static final int TAB_Y0 = 14;
    private static final int TAB_STEP = 23;

    private static final int LEFT_X = 18;
    private static final int LEFT_W = 128;
    private static final int ROW_Y0 = 62;
    private static final int ROW_H = 14;

    private static final int RIGHT_X = 164;
    private static final int RIGHT_W = 118;

    private static final int CLAIM_X = 196;
    private static final int CLAIM_Y = 160;

    private static final int SEAL_CLAIM_X = 55;
    private static final int SEAL_CLAIM_Y = 158;

    private static final int PREV_X = 18;
    private static final int NEXT_X = 132;
    private static final int ARROW_Y = 170;
    /** Small text (labels, band, seal line, progress numbers): 3/4 of the game font. */
    private static final float SMALL = 0.75F;
    private static final int SEAL_Y = 149;

    private int selectedChapter = 0;
    private int selectedEntry = 0;
    private int page = 0;
    private int animTicks = 0;

    public GuideBookScreen() {
        super(Component.translatable("item.projectzero.hunters_road"));
    }

    @Override
    protected void init() {
        super.init();
        playPageTurn();
        clampSelections();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        animTicks++;
        clampSelections();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private float computeScale() {
        if (this.width >= 320 && this.height >= 200) return 1.0F;
        float sx = (this.width - 12.0F) / 326.0F;
        float sy = (this.height - 12.0F) / 200.0F;
        return Math.max(0.45F, Math.min(1.0F, Math.min(sx, sy)));
    }

    private double toBookX(double mouseX, float scale) {
        double cx = this.width * 0.5;
        return (mouseX - cx) / scale + SPREAD_W * 0.5;
    }

    private double toBookY(double mouseY, float scale) {
        double cy = this.height * 0.5;
        return (mouseY - cy) / scale + SPREAD_H * 0.5;
    }

    private void clampSelections() {
        List<SyncGuidePacket.ChapterView> chapters = ClientGuideCache.chapters();
        if (chapters.isEmpty()) {
            selectedChapter = 0;
            selectedEntry = 0;
            page = 0;
            return;
        }
        if (selectedChapter < 0 || selectedChapter >= chapters.size()) {
            selectedChapter = 0;
        }
        SyncGuidePacket.ChapterView ch = chapters.get(selectedChapter);
        int count = ch.entries().size();
        if (count == 0) {
            selectedEntry = 0;
            page = 0;
        } else {
            selectedEntry = Math.max(0, Math.min(selectedEntry, count - 1));
            int maxPage = Math.max(0, (count - 1) / ROWS_PER_PAGE);
            page = Math.max(0, Math.min(page, maxPage));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        clampSelections();

        List<SyncGuidePacket.ChapterView> chapters = ClientGuideCache.chapters();
        float scale = computeScale();
        int bx = (int) Math.floor(toBookX(mouseX, scale));
        int by = (int) Math.floor(toBookY(mouseY, scale));

        List<Component> hoverTooltip = null;
        ItemStack hoverItem = ItemStack.EMPTY;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.pose().pushPose();
        g.pose().translate(this.width * 0.5F, this.height * 0.5F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(-SPREAD_W * 0.5F, -SPREAD_H * 0.5F, 0.0F);

        // 1. Draw chapter ribbon tabs BEHIND the spread.
        for (int i = 0; i < chapters.size(); i++) {
            SyncGuidePacket.ChapterView ch = chapters.get(i);
            int ty = TAB_Y0 + i * TAB_STEP;
            boolean sel = i == selectedChapter;
            GuideBookArt.Sprite tabSprite = ch.planned() ? GuideBookArt.TAB_SEALED
                    : (sel ? GuideBookArt.TAB_SELECTED : GuideBookArt.TAB);
            tabSprite.blit(g, TAB_X, ty);

            int numColor = (ch.open() || sel) && !ch.planned() ? TAB_WHITE : TAB_GRAY;
            int textX = TAB_X + (tabSprite.w() - font.width(ch.numeral())) / 2 + 1;
            g.drawString(font, ch.numeral(), textX, ty + 6, numColor, false);

            if (over(bx, by, TAB_X, ty, tabSprite.w(), tabSprite.h())) {
                List<Component> tip = new ArrayList<>();
                tip.add(Component.translatable(ch.titleKey()).withStyle(ChatFormatting.WHITE));
                if (ch.planned()) {
                    tip.add(Component.translatable("guide.projectzero.ui.sealed").withStyle(ChatFormatting.GRAY));
                } else if (!ch.open()) {
                    tip.add(Component.translatable("guide.projectzero.ui.locked_chapter").withStyle(ChatFormatting.GRAY));
                }
                hoverTooltip = tip;
            }
        }

        // 2. Draw the open book spread.
        GuideBookArt.SPREAD.blit(g, 0, 0);

        if (!chapters.isEmpty()) {
            SyncGuidePacket.ChapterView ch = chapters.get(selectedChapter);
            // ---- Left page header ----
            GuideBookArt.blitChapterIcon(g, ch.icon(), LEFT_X, 16);
            String label = "R".equals(ch.numeral())
                    ? I18n.get("guide.projectzero.ui.records")
                    : I18n.get("guide.projectzero.ui.chapter", ch.numeral());
            drawSmall(g, label, LEFT_X + 28, 18, CYAN_INK);
            String titleStr = I18n.get(ch.titleKey());
            drawFitted(g, Component.literal(titleStr).withStyle(ChatFormatting.BOLD), LEFT_X + 28, 27, LEFT_W - 30, INK, 0.6F);
            GuideBookArt.DIVIDER.blit(g, LEFT_X, 43);

            String bandStr = I18n.get(ch.bandKey());
            if (!ch.planned() && ch.open()) {
                String prog = I18n.get("guide.projectzero.ui.progress", ch.doneCount(), ch.totalCount());
                int pw = Math.round(font.width(prog) * SMALL);
                drawSmallClipped(g, bandStr, LEFT_X, 51, LEFT_W - pw - 6, MUTED_INK);
                drawSmall(g, prog, LEFT_X + LEFT_W - 4 - pw, 51, CYAN_INK);
            } else {
                drawSmallClipped(g, bandStr, LEFT_X, 51, LEFT_W - 4, MUTED_INK);
            }

            if (ch.planned()) {
                // ---- Planned chapter: intro on left, wax seal on right ----
                drawWrapped(g, Component.translatable(ch.introKey()), LEFT_X, 66, LEFT_W, INK);

                int wx = RIGHT_X + (RIGHT_W - GuideBookArt.SEAL_WAX.w()) / 2;
                GuideBookArt.SEAL_WAX.blit(g, wx, 48);
                Component sealedTitle = Component.translatable("guide.projectzero.ui.sealed").withStyle(ChatFormatting.BOLD);
                drawCenteredNoShadow(g, sealedTitle, RIGHT_X + RIGHT_W / 2, 102, INK);
                drawWrappedCentered(g, Component.translatable("guide.projectzero.ui.sealed_sub"),
                        RIGHT_X + RIGHT_W / 2, 118, RIGHT_W - 8, MUTED_INK);
            } else if (!ch.open()) {
                // ---- Locked chapter ----
                drawWrapped(g, Component.translatable("guide.projectzero.ui.locked_chapter"), LEFT_X, 68, LEFT_W, MUTED_INK);
                drawWrapped(g, Component.translatable(ch.introKey()), RIGHT_X, 34, RIGHT_W, MUTED_INK);
            } else {
                // ---- Open chapter: entry list on left, selected entry details on right ----
                List<SyncGuidePacket.EntryView> entries = ch.entries();
                int start = page * ROWS_PER_PAGE;
                int end = Math.min(entries.size(), start + ROWS_PER_PAGE);

                for (int idx = start; idx < end; idx++) {
                    SyncGuidePacket.EntryView e = entries.get(idx);
                    int ry = ROW_Y0 + (idx - start) * ROW_H;
                    boolean isSel = idx == selectedEntry;
                    boolean isHov = over(bx, by, LEFT_X, ry, LEFT_W, ROW_H - 1);

                    if (isSel) {
                        GuideBookArt.ROW_SELECTED.blit(g, LEFT_X, ry);
                    } else if (isHov) {
                        GuideBookArt.ROW_HOVER.blit(g, LEFT_X, ry);
                    }

                    // State icon + sparkle glint when ready.
                    GuideBookArt.Sprite stateIcon = iconFor(e);
                    int iconX = LEFT_X + 3;
                    int iconY = ry + 2;
                    stateIcon.blit(g, iconX, iconY);
                    if (e.isReady()) {
                        GuideBookArt.blitGlint(g, iconX - 4, iconY - 4, animTicks);
                    }
                    if (over(bx, by, iconX - 1, iconY - 1, 11, 11)) {
                        hoverTooltip = List.of(Component.literal(stateNameFor(e)).withStyle(ChatFormatting.AQUA));
                    }

                    // Entry title text.
                    boolean hideSecret = e.secret() && !e.completed();
                    String rowText = hideSecret
                            ? I18n.get("guide.projectzero.ui.secret")
                            : I18n.get("guide.projectzero.entry." + ch.id() + "." + e.id() + ".title");
                    int rowColor = hideSecret || e.planned() ? MUTED_INK
                            : (e.isReady() ? CYAN_INK : (e.claimed() ? MUTED_INK : INK));
                    drawFitted(g, Component.literal(rowText), LEFT_X + 15, ry + 2, LEFT_W - 20, rowColor, 0.75F);
                }

                // Page arrows if > 7 entries.
                int totalPages = (entries.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
                if (totalPages > 1) {
                    if (page > 0) {
                        boolean hov = over(bx, by, PREV_X, ARROW_Y, 14, 10);
                        (hov ? GuideBookArt.ARROW_PREV_HOV : GuideBookArt.ARROW_PREV).blit(g, PREV_X, ARROW_Y);
                    }
                    if (page + 1 < totalPages) {
                        boolean hov = over(bx, by, NEXT_X, ARROW_Y, 14, 10);
                        (hov ? GuideBookArt.ARROW_NEXT_HOV : GuideBookArt.ARROW_NEXT).blit(g, NEXT_X, ARROW_Y);
                    }
                }

                // Chapter seal under the list (left page bottom), small text, clear of the arrows.
                if (!ch.sealReward().isEmpty()) {
                    drawSmall(g, I18n.get("guide.projectzero.ui.chapter_seal"), LEFT_X, SEAL_Y, GOLD);
                    String sealSummary = formatSealSummary(ch.sealReward());
                    if (ch.sealReady()) {
                        boolean hov = over(bx, by, SEAL_CLAIM_X, SEAL_CLAIM_Y, 54, 18);
                        (hov ? GuideBookArt.CLAIM_HOVER : GuideBookArt.CLAIM).blit(g, SEAL_CLAIM_X, SEAL_CLAIM_Y);
                        drawCenteredNoShadow(g, Component.translatable("guide.projectzero.ui.claim"),
                                SEAL_CLAIM_X + 27, SEAL_CLAIM_Y + 5, BUTTON_TEXT);
                        if (hov) {
                            hoverTooltip = List.of(Component.literal(sealSummary).withStyle(ChatFormatting.GOLD));
                        }
                    } else if (ch.sealClaimed()) {
                        drawSmall(g, I18n.get("guide.projectzero.ui.claimed"), LEFT_X, SEAL_Y + 8, CYAN_INK);
                    } else {
                        drawSmallWrapped(g, sealSummary, LEFT_X, SEAL_Y + 8, LEFT_W - 6, GOLD, 2);
                    }
                }

                // ---- Right page: selected entry ----
                if (!entries.isEmpty()) {
                    SyncGuidePacket.EntryView sel = entries.get(selectedEntry);
                    ItemStack hovered = renderRightPage(g, ch, sel, bx, by);
                    if (!hovered.isEmpty()) hoverItem = hovered;
                }
            }
        }

        g.pose().popPose();

        // Tooltips render in unscaled screen space so vanilla tooltip layout stays crisp.
        if (!hoverItem.isEmpty()) {
            g.renderTooltip(font, hoverItem, mouseX, mouseY);
        } else if (hoverTooltip != null && !hoverTooltip.isEmpty()) {
            g.renderComponentTooltip(font, hoverTooltip, mouseX, mouseY);
        }
    }

    private ItemStack renderRightPage(GuiGraphics g, SyncGuidePacket.ChapterView ch,
                                      SyncGuidePacket.EntryView e, int bx, int by) {
        ItemStack hoveredStack = ItemStack.EMPTY;
        int y = 16;

        if (e.secret() && !e.completed()) {
            g.drawString(font, Component.translatable("guide.projectzero.ui.secret").withStyle(ChatFormatting.BOLD),
                    RIGHT_X, y, INK, false);
            y += 12;
            GuideBookArt.DIVIDER.blit(g, RIGHT_X, y);
            y += 12;
            drawWrapped(g, Component.translatable("guide.projectzero.ui.secret_how"), RIGHT_X, y, RIGHT_W, MUTED_INK);
            return ItemStack.EMPTY;
        }

        String titleKey = "guide.projectzero.entry." + ch.id() + "." + e.id() + ".title";
        String capsTitle = I18n.get(titleKey).toUpperCase(Locale.ROOT);
        y += drawWrappedBold(g, capsTitle, RIGHT_X, y, RIGHT_W, INK);
        y += 2;
        GuideBookArt.DIVIDER.blit(g, RIGHT_X, y);
        y += 8;

        if (e.planned()) {
            int wx = RIGHT_X + (RIGHT_W - GuideBookArt.SEAL_WAX.w()) / 2;
            GuideBookArt.SEAL_WAX.blit(g, wx, y + 6);
            drawCenteredNoShadow(g, Component.translatable("guide.projectzero.ui.sealed").withStyle(ChatFormatting.BOLD),
                    RIGHT_X + RIGHT_W / 2, y + 56, INK);
            drawWrappedCentered(g, Component.translatable("guide.projectzero.ui.sealed_sub"),
                    RIGHT_X + RIGHT_W / 2, y + 68, RIGHT_W - 6, MUTED_INK);
            return ItemStack.EMPTY;
        }

        // Flavour text (optional for some entries).
        String textKey = "guide.projectzero.entry." + ch.id() + "." + e.id() + ".text";
        if (I18n.exists(textKey)) {
            y += drawWrapped(g, Component.translatable(textKey), RIGHT_X, y, RIGHT_W, INK);
            y += 5;
        }

        // HOW label & description.
        drawSmall(g, I18n.get("guide.projectzero.ui.how"), RIGHT_X, y + 1, CYAN_INK);
        {
            int goalN = Math.max(1, e.goal());
            String pStr = Math.min(goalN, Math.max(0, e.progress())) + "/" + goalN;
            drawSmall(g, pStr, RIGHT_X + RIGHT_W - Math.round(font.width(pStr) * SMALL), y + 1, CYAN_INK);
        }
        y += 9;
        String howKey = "guide.projectzero.entry." + ch.id() + "." + e.id() + ".how";
        y += drawWrapped(g, Component.translatable(howKey), RIGHT_X, y, RIGHT_W, MUTED_INK);
        y += 5;

        // Progress bar + progress/goal numbers.
        GuideBookArt.BAR_FRAME.blit(g, RIGHT_X, y);
        int goal = Math.max(1, e.goal());
        int prog = Math.min(goal, Math.max(0, e.progress()));
        int fillW = (int) Math.round(100.0 * prog / goal);
        GuideBookArt.BAR_FILL.blitClipped(g, RIGHT_X + 2, y + 2, fillW, 3);
        y += 11;

        // REWARD section.
        if (!e.reward().isEmpty()) {
            drawSmall(g, I18n.get("guide.projectzero.ui.reward"), RIGHT_X, y, CYAN_INK);
            y += 8;

            int sx = RIGHT_X;
            int itemRowH = 0;
            for (GuideReward.ItemGrant grant : e.reward().items()) {
                ItemStack stack = grant.createStack();
                if (stack.isEmpty()) continue;
                GuideBookArt.REWARD_SLOT.blit(g, sx, y);
                g.renderItem(stack, sx + 2, y + 2);
                g.renderItemDecorations(font, stack, sx + 2, y + 2);
                if (over(bx, by, sx, y, 20, 20)) {
                    hoveredStack = stack;
                }
                sx += 23;
                itemRowH = 22;
            }
            int textX = itemRowH > 0 ? sx + 2 : RIGHT_X;
            int ty = y + (itemRowH > 0 ? 2 : 0);
            if (e.reward().marks() > 0) {
                g.drawString(font, I18n.get("guide.projectzero.ui.marks", e.reward().marks()), textX, ty, GOLD, false);
                ty += 10;
            }
            if (e.reward().statPoints() > 0) {
                g.drawString(font, I18n.get("guide.projectzero.ui.stat_points", e.reward().statPoints()), textX, ty, GOLD, false);
            }
        }

        // Bottom: RECORDED stamp + label, or CLAIM button.
        if (e.claimed()) {
            GuideBookArt.STAMP_RECORDED.blit(g, RIGHT_X + RIGHT_W - 48, 124);
            drawCenteredNoShadow(g, Component.translatable("guide.projectzero.ui.claimed").withStyle(ChatFormatting.BOLD),
                    CLAIM_X + 27, CLAIM_Y + 5, CYAN_INK);
        } else {
            boolean ready = e.isReady();
            boolean hov = ready && over(bx, by, CLAIM_X, CLAIM_Y, 54, 18);
            GuideBookArt.Sprite btn = !ready ? GuideBookArt.CLAIM_DISABLED
                    : (hov ? GuideBookArt.CLAIM_HOVER : GuideBookArt.CLAIM);
            btn.blit(g, CLAIM_X, CLAIM_Y);
            drawCenteredNoShadow(g, Component.translatable("guide.projectzero.ui.claim"),
                    CLAIM_X + 27, CLAIM_Y + 5, ready ? BUTTON_TEXT : MUTED_INK);
        }

        return hoveredStack;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        List<SyncGuidePacket.ChapterView> chapters = ClientGuideCache.chapters();
        if (chapters.isEmpty()) return super.mouseClicked(mouseX, mouseY, button);

        float scale = computeScale();
        int bx = (int) Math.floor(toBookX(mouseX, scale));
        int by = (int) Math.floor(toBookY(mouseY, scale));

        // 1. Chapter tabs.
        for (int i = 0; i < chapters.size(); i++) {
            int ty = TAB_Y0 + i * TAB_STEP;
            int tw = (i == selectedChapter && !chapters.get(i).planned()) ? 26 : 22;
            if (over(bx, by, TAB_X, ty, tw, 20)) {
                if (selectedChapter != i) {
                    selectedChapter = i;
                    selectedEntry = 0;
                    page = 0;
                    playPageTurn();
                }
                return true;
            }
        }

        SyncGuidePacket.ChapterView ch = chapters.get(selectedChapter);
        if (ch.planned() || !ch.open()) return super.mouseClicked(mouseX, mouseY, button);

        List<SyncGuidePacket.EntryView> entries = ch.entries();
        int start = page * ROWS_PER_PAGE;
        int end = Math.min(entries.size(), start + ROWS_PER_PAGE);

        // 2. Entry rows.
        for (int idx = start; idx < end; idx++) {
            int ry = ROW_Y0 + (idx - start) * ROW_H;
            if (over(bx, by, LEFT_X, ry, LEFT_W, ROW_H - 1)) {
                selectedEntry = idx;
                playPageTurn();
                return true;
            }
        }

        // 3. Page arrows.
        int totalPages = (entries.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
        if (totalPages > 1) {
            if (page > 0 && over(bx, by, PREV_X, ARROW_Y, 14, 10)) {
                page--;
                playPageTurn();
                return true;
            }
            if (page + 1 < totalPages && over(bx, by, NEXT_X, ARROW_Y, 14, 10)) {
                page++;
                playPageTurn();
                return true;
            }
        }

        // 4. Chapter seal CLAIM button.
        if (ch.sealReady() && over(bx, by, SEAL_CLAIM_X, SEAL_CLAIM_Y, 54, 18)) {
            ModNetwork.sendToServer(ClaimGuideRewardPacket.forSeal(ch.id()));
            return true;
        }

        // 5. Right page entry CLAIM button.
        if (!entries.isEmpty()) {
            SyncGuidePacket.EntryView sel = entries.get(selectedEntry);
            if (sel.isReady() && over(bx, by, CLAIM_X, CLAIM_Y, 54, 18)) {
                ModNetwork.sendToServer(ClaimGuideRewardPacket.forEntry(ch.id(), sel.id()));
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        List<SyncGuidePacket.ChapterView> chapters = ClientGuideCache.chapters();
        if (chapters.isEmpty()) return false;
        SyncGuidePacket.ChapterView ch = chapters.get(selectedChapter);
        if (ch.planned() || !ch.open()) return false;
        int totalPages = (ch.entries().size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
        if (totalPages <= 1) return false;

        int next = page + (scrollY < 0 ? 1 : -1);
        next = Math.max(0, Math.min(totalPages - 1, next));
        if (next != page) {
            page = next;
            playPageTurn();
            return true;
        }
        return false;
    }

    private static GuideBookArt.Sprite iconFor(SyncGuidePacket.EntryView e) {
        if (e.planned()) return GuideBookArt.STATE_LOCKED;
        if (e.claimed()) return GuideBookArt.STATE_CLAIMED;
        if (e.completed()) return GuideBookArt.STATE_READY;
        if (e.secret()) return GuideBookArt.STATE_LOCKED;
        return GuideBookArt.STATE_OPEN;
    }

    private static String stateNameFor(SyncGuidePacket.EntryView e) {
        if (e.planned()) return "Planned";
        if (e.claimed()) return "Recorded";
        if (e.completed()) return "Ready to claim";
        if (e.secret()) return "Secret";
        return "Open";
    }

    private static String formatSealSummary(GuideReward r) {
        List<String> parts = new ArrayList<>();
        if (r.statPoints() > 0) parts.add(I18n.get("guide.projectzero.ui.stat_points", r.statPoints()));
        if (r.marks() > 0) parts.add(I18n.get("guide.projectzero.ui.marks", r.marks()));
        if (!r.items().isEmpty()) {
            ItemStack st = r.items().get(0).createStack();
            if (!st.isEmpty()) parts.add(st.getHoverName().getString());
        }
        return String.join(", ", parts);
    }

    /** Draws {@code text} at {@link #SMALL} scale. */
    private void drawSmall(GuiGraphics g, String text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(SMALL, SMALL, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Small text cut to {@code maxW} book pixels. */
    private void drawSmallClipped(GuiGraphics g, String text, int x, int y, int maxW, int color) {
        drawSmall(g, font.plainSubstrByWidth(text, Math.max(8, Math.round(maxW / SMALL))), x, y, color);
    }

    /** Small text wrapped to {@code maxW} book pixels, at most {@code maxLines} lines (8 px apart). */
    private void drawSmallWrapped(GuiGraphics g, String text, int x, int y, int maxW, int color, int maxLines) {
        List<FormattedCharSequence> lines = font.split(Component.literal(text), Math.round(maxW / SMALL));
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(SMALL, SMALL, 1.0F);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            g.drawString(font, lines.get(i), 0, Math.round(i * 8 / SMALL), color, false);
        }
        g.pose().popPose();
    }

    /**
     * Draws one line that fits {@code maxW} book pixels: shrinks it down to {@code minScale}
     * (measured with its real style, so bold is counted), then cuts what still doesn't fit.
     */
    private void drawFitted(GuiGraphics g, Component text, int x, int y, int maxW, int color, float minScale) {
        int w = font.width(text);
        float scale = w <= maxW ? 1.0F : Math.max(minScale, maxW / (float) w);
        int room = Math.round(maxW / scale);
        FormattedCharSequence line = w * scale <= maxW ? text.getVisualOrderText()
                : net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(text, room));
        int lineH = font.lineHeight;
        g.pose().pushPose();
        g.pose().translate(x, y + (lineH - lineH * scale) * 0.5F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    private int drawWrapped(GuiGraphics g, Component text, int x, int y, int width, int color) {
        List<FormattedCharSequence> lines = font.split(text, width);
        int dy = 0;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, x, y + dy, color, false);
            dy += 9;
        }
        return dy;
    }

    private int drawWrappedBold(GuiGraphics g, String text, int x, int y, int width, int color) {
        List<FormattedCharSequence> lines = font.split(Component.literal(text).withStyle(ChatFormatting.BOLD), width);
        int dy = 0;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, x, y + dy, color, false);
            dy += 10;
        }
        return dy;
    }

    private void drawWrappedCentered(GuiGraphics g, Component text, int centerX, int y, int width, int color) {
        List<FormattedCharSequence> lines = font.split(text, width);
        int dy = 0;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, centerX - font.width(line) / 2, y + dy, color, false);
            dy += 9;
        }
    }

    private void drawCenteredNoShadow(GuiGraphics g, Component text, int centerX, int y, int color) {
        g.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void playPageTurn() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }
}
