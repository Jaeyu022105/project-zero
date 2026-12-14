package com.projectzero.guide;

import com.projectzero.ProjectZero;
import com.projectzero.economy.WalletService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncGuidePacket;
import com.projectzero.registry.ModItems;
import com.projectzero.story.StoryService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative service for The Hunter's Road guide book (DESIGN-DOCUMENT.md §27):
 * evaluates criteria retroactively and periodically, bumps custom counters, handles rate-limited
 * reward &amp; chapter-seal claiming, reissues lost books, and syncs live snapshots to clients.
 */
public final class GuideService {
    private GuideService() {}

    private static final int MAX_CLAIMS_PER_SECOND = 5;
    private static final Map<UUID, Deque<Long>> CLAIM_TIMESTAMPS = new ConcurrentHashMap<>();

    public static void onLogin(ServerPlayer player) {
        PlayerGuide guide = PlayerGuide.get(player);
        if (!guide.bookGiven()) {
            guide.setBookGiven(true);
            PlayerGuide.saveTo(player, guide);
            giveBookIfMissing(player, false);
        }
        check(player);
        sync(player, false);
    }

    public static void onLogout(UUID playerId) {
        CLAIM_TIMESTAMPS.remove(playerId);
    }

    /** True if {@code player} already carries a copy of The Hunter's Road anywhere in their inventory. */
    public static boolean hasBook(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.HUNTERS_ROAD.get())) return true;
        }
        return false;
    }

    /** Gives a fresh book if the player has none. Returns true if a book was granted. */
    public static boolean giveBookIfMissing(ServerPlayer player, boolean sendReissueNotice) {
        if (hasBook(player)) return false;
        ItemStack book = new ItemStack(ModItems.HUNTERS_ROAD.get());
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
        player.inventoryMenu.broadcastChanges();
        if (sendReissueNotice) {
            SystemNotices.system(player, NoticeType.ITEM,
                    Component.translatable("guide.projectzero.notice.reissued"));
            player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                    SoundSource.PLAYERS, 0.7F, 1.0F);
        }
        return true;
    }

    /** Increments one of the guide's own counters (train_rides, wyverns_tamed, parries), saves, and re-checks. */
    public static void bump(ServerPlayer player, String key, int delta) {
        if (player == null || key == null || key.isEmpty() || delta <= 0) return;
        PlayerGuide guide = PlayerGuide.get(player);
        guide.bumpCounter(key, delta);
        PlayerGuide.saveTo(player, guide);
        if (!check(player)) {
            sync(player, false);
        }
    }

    /**
     * Checks every open, unlocked, not-yet-completed entry for {@code player}.
     * Sticky: once completed an entry stays completed even if the underlying value drops.
     *
     * @return true if at least one new entry was recorded this pass.
     */
    public static boolean check(ServerPlayer player) {
        PlayerGuide guide = PlayerGuide.get(player);
        boolean storyEnabled = StoryService.isEnabled(player);
        List<Component> newlyRecordedTitles = new ArrayList<>();

        for (GuideChapter chapter : GuideRegistry.all()) {
            if (!chapter.isOpenFor(player)) continue;
            for (GuideEntry entry : chapter.countedEntries(storyEnabled)) {
                String key = entry.fullKey(chapter.id());
                if (guide.isCompleted(key)) continue;
                if (entry.criterion().met(player)) {
                    guide.markCompleted(key);
                    newlyRecordedTitles.add(Component.translatable(entry.titleKey(chapter.id())));
                }
            }
        }

        if (newlyRecordedTitles.isEmpty()) return false;

        PlayerGuide.saveTo(player, guide);
        for (Component title : newlyRecordedTitles) {
            Component header = Component.translatable("guide.projectzero.notice.recorded", title);
            Component sub = Component.translatable("guide.projectzero.notice.recorded_sub");
            SystemNotices.system(player, NoticeType.STORY, header, sub, header);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS, 0.55F, 1.15F);
        sync(player, false);
        return true;
    }

    /** Opens the guide screen for {@code player} after running a fresh check and syncing live progress. */
    public static void openBook(ServerPlayer player) {
        check(player);
        sync(player, true);
    }

    /** Server-authoritative reward claim for a single entry or (when {@code entryId} is empty) a chapter seal. */
    public static void claim(ServerPlayer player, String chapterId, String entryId) {
        if (!allowClaimRate(player.getUUID())) {
            ProjectZero.LOGGER.debug("Rate-limited guide claim from {}", player.getGameProfile().getName());
            return;
        }
        GuideChapter chapter = GuideRegistry.byId(chapterId);
        if (chapter == null || !chapter.isOpenFor(player)) {
            ProjectZero.LOGGER.debug("Rejected guide claim for closed/unknown chapter {} by {}",
                    chapterId, player.getGameProfile().getName());
            return;
        }

        PlayerGuide guide = PlayerGuide.get(player);
        boolean storyEnabled = StoryService.isEnabled(player);

        if (entryId == null || entryId.isEmpty()) {
            // Chapter seal claim.
            if (guide.isSealClaimed(chapter.id())) {
                ProjectZero.LOGGER.debug("Rejected duplicate chapter seal claim {} by {}",
                        chapterId, player.getGameProfile().getName());
                return;
            }
            List<GuideEntry> counted = chapter.sealEntries(storyEnabled);
            if (counted.isEmpty()) return;
            for (GuideEntry e : counted) {
                if (!guide.isClaimed(e.fullKey(chapter.id()))) {
                    ProjectZero.LOGGER.debug("Rejected premature seal claim {} by {}",
                            chapterId, player.getGameProfile().getName());
                    return;
                }
            }
            grantReward(player, chapter.sealReward());
            guide.markSealClaimed(chapter.id());
            PlayerGuide.saveTo(player, guide);

            Component chapName = Component.translatable(chapter.titleKey());
            SystemNotices.system(player, NoticeType.STORY,
                    Component.translatable("guide.projectzero.notice.chapter_sealed", chapName));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.65F, 1.25F);
            sync(player, false);
            return;
        }

        // Single entry claim.
        GuideEntry entry = chapter.entry(entryId);
        if (entry == null || entry.planned() || (!storyEnabled && entry.criterion().storyOnly())) {
            ProjectZero.LOGGER.debug("Rejected guide claim for hidden/planned entry {}/{} by {}",
                    chapterId, entryId, player.getGameProfile().getName());
            return;
        }
        String key = entry.fullKey(chapter.id());
        if (!guide.isCompleted(key) || guide.isClaimed(key)) {
            ProjectZero.LOGGER.debug("Rejected guide claim for incomplete/already-claimed entry {} by {}",
                    key, player.getGameProfile().getName());
            return;
        }

        grantReward(player, entry.reward());
        guide.markClaimed(key);
        PlayerGuide.saveTo(player, guide);

        Component entryTitle = Component.translatable(entry.titleKey(chapter.id()));
        SystemNotices.system(player, NoticeType.ITEM,
                Component.translatable("guide.projectzero.notice.claimed", entryTitle));
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.65F, 1.2F);
        sync(player, false);
    }

    private static void grantReward(ServerPlayer player, GuideReward reward) {
        if (reward == null || reward.isEmpty()) return;
        if (reward.marks() > 0) {
            WalletService.pay(player, reward.marks());
        }
        boolean droppedAny = false;
        for (ItemStack stack : reward.createItemStacks()) {
            if (stack.isEmpty()) continue;
            if (!player.getInventory().add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
                droppedAny = true;
            }
        }
        if (!reward.items().isEmpty()) {
            player.inventoryMenu.broadcastChanges();
        }
        if (droppedAny) {
            SystemNotices.system(player, NoticeType.ITEM,
                    Component.translatable("guide.projectzero.ui.inventory_full"));
        }
        if (reward.statPoints() > 0) {
            LevelingService.grantStatPoints(player, reward.statPoints());
        }
    }

    private static boolean allowClaimRate(UUID playerId) {
        long now = System.currentTimeMillis();
        Deque<Long> q = CLAIM_TIMESTAMPS.computeIfAbsent(playerId, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() >= 1000L) {
                q.pollFirst();
            }
            if (q.size() >= MAX_CLAIMS_PER_SECOND) return false;
            q.addLast(now);
            return true;
        }
    }

    /** Op helper: force-completes a single entry for testing (does not auto-claim). */
    public static boolean forceComplete(ServerPlayer target, String chapterId, String entryId) {
        GuideChapter chapter = GuideRegistry.byId(chapterId);
        if (chapter == null) return false;
        GuideEntry entry = chapter.entry(entryId);
        if (entry == null) return false;
        PlayerGuide guide = PlayerGuide.get(target);
        String key = entry.fullKey(chapter.id());
        guide.markCompleted(key);
        PlayerGuide.saveTo(target, guide);
        Component title = Component.translatable(entry.titleKey(chapter.id()));
        Component header = Component.translatable("guide.projectzero.notice.recorded", title);
        Component sub = Component.translatable("guide.projectzero.notice.recorded_sub");
        SystemNotices.system(target, NoticeType.STORY, header, sub, header);
        target.level().playSound(null, target.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS, 0.55F, 1.15F);
        sync(target, false);
        return true;
    }

    /** Op helper: resets all guide progress, claims, seals, and counters for {@code target}. */
    public static void reset(ServerPlayer target) {
        PlayerGuide guide = PlayerGuide.get(target);
        guide.resetProgress();
        PlayerGuide.saveTo(target, guide);
        sync(target, false);
    }

    /** Builds a full server-evaluated snapshot and sends {@link SyncGuidePacket} to {@code player}. */
    public static void sync(ServerPlayer player, boolean openScreen) {
        PlayerGuide guide = PlayerGuide.get(player);
        boolean storyEnabled = StoryService.isEnabled(player);
        List<SyncGuidePacket.ChapterView> chapterViews = new ArrayList<>();
        boolean anyUnclaimed = false;

        for (GuideChapter ch : GuideRegistry.all()) {
            boolean open = ch.isOpenFor(player);
            boolean sealClaimed = guide.isSealClaimed(ch.id());
            List<SyncGuidePacket.EntryView> entryViews = new ArrayList<>();

            int doneCount = 0;
            int totalCount = 0;
            boolean allClaimed = true;

            if (!ch.planned()) {
                for (GuideEntry e : ch.visibleEntries(storyEnabled)) {
                    String key = e.fullKey(ch.id());
                    boolean completed = guide.isCompleted(key);
                    boolean claimed = guide.isClaimed(key);
                    int goal = Math.max(1, e.criterion().goal());
                    int prog = e.planned() ? 0 : (completed ? goal : Math.min(goal, Math.max(0, e.criterion().progress(player))));

                    if (!e.planned() && !e.secret()) {
                        totalCount++;
                        if (completed) doneCount++;
                        if (!claimed) allClaimed = false;
                    }
                    if (!e.planned() && open && completed && !claimed) anyUnclaimed = true;

                    entryViews.add(new SyncGuidePacket.EntryView(
                            e.id(),
                            e.secret(),
                            e.planned(),
                            completed,
                            claimed,
                            prog,
                            goal,
                            e.reward()
                    ));
                }
            }

            boolean sealReady = open && !ch.planned() && totalCount > 0 && allClaimed && !sealClaimed;
            if (sealReady) anyUnclaimed = true;

            chapterViews.add(new SyncGuidePacket.ChapterView(
                    ch.id(),
                    ch.numeral(),
                    ch.icon(),
                    ch.planned(),
                    open,
                    ch.titleKey(),
                    ch.bandKey(),
                    ch.introKey(),
                    doneCount,
                    totalCount,
                    sealClaimed,
                    sealReady,
                    ch.sealReward(),
                    entryViews
            ));
        }

        ModNetwork.sendToPlayer(player, new SyncGuidePacket(chapterViews, anyUnclaimed, openScreen));
    }
}
