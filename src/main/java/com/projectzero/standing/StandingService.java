package com.projectzero.standing;

import com.projectzero.ProjectZero;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncStandingPacket;
import com.projectzero.sect.SectRules;
import com.projectzero.sect.SectService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Server-authoritative faction standing service (DESIGN-DOCUMENT.md §22i, ROADMAP item 43).
 *
 * <p>Reads and writes the existing {@code projectzero:npc_affinity} NBT compound so all existing
 * Hanging Mist Sect saves load seamlessly without migration loss.
 */
public final class StandingService {
    private StandingService() {}

    /** Shared NBT key with {@link com.projectzero.npc.NpcAffinity} for backward-compatible saves. */
    public static final String DATA_KEY = ProjectZero.MOD_ID + ":npc_affinity";

    public static final String FACTION_HANGING_MIST = "hanging_mist";
    public static final String FACTION_ASSOCIATION = "association";
    public static final String FACTION_FRONTIER_TOWNS = "frontier_towns";
    public static final String FACTION_ELVES = "elves";
    public static final String FACTION_DWARVES = "dwarves";

    private static CompoundTag factionTag(Player player, String factionId) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        return root.getCompound(factionId);
    }

    private static void saveFactionTag(Player player, String factionId, CompoundTag tag) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        root.put(factionId, tag);
        player.getPersistentData().put(DATA_KEY, root);
    }

    public static int standing(Player player, String factionId) {
        if (factionId == null || factionId.isEmpty()) return StandingRules.STARTING_STANDING;
        return factionTag(player, factionId).getInt("Standing");
    }

    public static StandingBand band(Player player, String factionId) {
        return StandingBand.forValue(standing(player, factionId));
    }

    public static boolean hasMet(Player player, String factionId) {
        CompoundTag tag = factionTag(player, factionId);
        return tag.getBoolean("Met") || tag.getInt("Standing") != 0 || tag.getInt("Warnings") > 0;
    }

    /** Marks a faction as encountered (so it appears on the player's STANDING page) and syncs if newly met. */
    public static boolean markMet(ServerPlayer player, String factionId) {
        if (factionId == null || factionId.isEmpty()) return false;
        CompoundTag tag = factionTag(player, factionId);
        if (tag.getBoolean("Met")) return false;
        tag.putBoolean("Met", true);
        saveFactionTag(player, factionId, tag);
        sync(player);
        return true;
    }

    /** Adds {@code delta} to the player's standing with {@code factionId}, firing a System notice on band crossing. */
    public static void addStanding(ServerPlayer player, String factionId, int delta) {
        if (factionId == null || factionId.isEmpty()) return;
        CompoundTag tag = factionTag(player, factionId);
        int oldVal = tag.getInt("Standing");
        int newVal = Mth.clamp(oldVal + delta, StandingRules.MIN_STANDING, StandingRules.MAX_STANDING);
        applyNewValue(player, factionId, tag, oldVal, newVal);
        tellRivals(player, factionId, newVal - oldVal);
    }

    /** What a people's rivals make of it (§16h): they mind the share of a gain that their entry names, and like a small part of a loss. */
    private static void tellRivals(ServerPlayer player, String factionId, int change) {
        FactionDefinition def = FactionRegistry.get(factionId);
        if (def == null || change == 0) return;
        for (Map.Entry<String, Double> r : def.rivals().entrySet()) {
            int delta = change > 0 ? -(int) Math.round(change * r.getValue()) : (int) Math.round(-change * r.getValue() * 0.3);
            if (delta == 0) continue;
            CompoundTag tag = factionTag(player, r.getKey());
            int old = tag.getInt("Standing");
            applyNewValue(player, r.getKey(), tag, old, Mth.clamp(old + delta, StandingRules.MIN_STANDING, StandingRules.MAX_STANDING));
        }
    }

    /** Sets standing directly (used by {@code /pz standing <faction> set <value>}). */
    public static void setStanding(ServerPlayer player, String factionId, int value) {
        if (factionId == null || factionId.isEmpty()) return;
        CompoundTag tag = factionTag(player, factionId);
        int oldVal = tag.getInt("Standing");
        int newVal = Mth.clamp(value, StandingRules.MIN_STANDING, StandingRules.MAX_STANDING);
        applyNewValue(player, factionId, tag, oldVal, newVal);
    }

    private static void applyNewValue(ServerPlayer player, String factionId, CompoundTag tag, int oldVal, int newVal) {
        StandingBand oldBand = StandingBand.forValue(oldVal);
        StandingBand newBand = StandingBand.forValue(newVal);
        tag.putInt("Standing", newVal);
        tag.putBoolean("Met", true);
        saveFactionTag(player, factionId, tag);

        if (oldBand != newBand) {
            FactionDefinition def = FactionRegistry.get(factionId);
            Component factionName = def != null ? def.displayName() : Component.literal(factionId);
            Component msg = Component.translatable("message.projectzero.standing.band_changed",
                    factionName, newBand.displayName());
            SystemNotices.system(player, NoticeType.QUEST, msg);
            player.level().playSound(null, player.blockPosition(),
                    newBand.ordinal() > oldBand.ordinal() ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.VILLAGER_NO,
                    SoundSource.PLAYERS, 0.85F, newBand.ordinal() > oldBand.ordinal() ? 1.2F : 0.75F);
        }

        if (FACTION_HANGING_MIST.equals(factionId)) {
            SectService.sync(player);
        }
        sync(player);
    }

    public static boolean isColdShouldered(Player player, String factionId) {
        long until = factionTag(player, factionId).getLong("ColdUntil");
        return until > 0L && player.level().getGameTime() < until;
    }

    /**
     * Records a hostile attack attempt on a faction NPC.
     * Deducts standing, keeps the Hanging Mist Sect's exact warning + 1-day cold-shoulder lockout,
     * and notifies the player for other factions too.
     */
    public static void onHostileAttempt(ServerPlayer player, String factionId) {
        if (factionId == null || factionId.isEmpty()) return;
        long now = player.serverLevel().getGameTime();
        CompoundTag tag = factionTag(player, factionId);
        long lastHit = tag.getLong("LastHitTick");
        if (now - lastHit < 15L) return;

        tag.putLong("LastHitTick", now);
        tag.putBoolean("Met", true);
        int warnings = tag.getInt("Warnings") + 1;
        tag.putInt("Warnings", warnings);

        if (FACTION_HANGING_MIST.equals(factionId)) {
            if (warnings <= SectRules.WARNINGS_BEFORE_COLD_SHOULDER) {
                player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                        .append(Component.translatable("message.projectzero.sect.attack_warning")
                                .withStyle(ChatFormatting.RED)));
            } else {
                tag.putLong("ColdUntil", now + SectRules.COLD_SHOULDER_TICKS);
                player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                        .append(Component.translatable("message.projectzero.sect.cold_shoulder")
                                .withStyle(ChatFormatting.RED)));
            }
        } else {
            FactionDefinition def = FactionRegistry.get(factionId);
            Component fname = def != null ? def.displayName() : Component.literal(factionId);
            player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("message.projectzero.standing.attack_penalty",
                            fname, StandingRules.ATTACK_PENALTY).withStyle(ChatFormatting.RED)));
        }

        int oldVal = tag.getInt("Standing");
        int penalty = FACTION_HANGING_MIST.equals(factionId)
                ? SectRules.STANDING_ATTACK_PENALTY
                : StandingRules.ATTACK_PENALTY;
        // Preserve sect's floor-at-0? No, §22i explicitly adds Hostile/Wary bands below 0 when attacking/stealing!
        int newVal = Mth.clamp(oldVal - penalty, StandingRules.MIN_STANDING, StandingRules.MAX_STANDING);
        applyNewValue(player, factionId, tag, oldVal, newVal);
        tellRivals(player, factionId, newVal - oldVal);
    }

    /** Records stealing from a container near faction NPCs (debounced). */
    public static void onContainerSteal(ServerPlayer player, String factionId) {
        if (factionId == null || factionId.isEmpty()) return;
        long now = player.serverLevel().getGameTime();
        CompoundTag tag = factionTag(player, factionId);
        if (now - tag.getLong("LastStealTick") < StandingRules.STEAL_DEBOUNCE_TICKS) return;
        tag.putLong("LastStealTick", now);
        saveFactionTag(player, factionId, tag);

        FactionDefinition def = FactionRegistry.get(factionId);
        Component fname = def != null ? def.displayName() : Component.literal(factionId);
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("message.projectzero.standing.steal_penalty",
                        fname, StandingRules.STEAL_PENALTY).withStyle(ChatFormatting.RED)));
        addStanding(player, factionId, -StandingRules.STEAL_PENALTY);
    }

    /** Records a modest standing gain from buying/selling at a faction shop (daily-capped). */
    public static void onTrade(ServerPlayer player, String factionId, int gain) {
        if (factionId == null || factionId.isEmpty() || gain <= 0) return;
        long today = player.serverLevel().getDayTime() / 24000L;
        CompoundTag tag = factionTag(player, factionId);
        int used = tag.getLong("LastTradeDay") == today ? tag.getInt("TradeGainToday") : 0;
        int actual = Math.min(gain, StandingRules.MAX_TRADE_GAIN_PER_DAY - used);
        if (actual <= 0) {
            markMet(player, factionId);
            return;
        }
        tag.putLong("LastTradeDay", today);
        tag.putInt("TradeGainToday", used + actual);
        saveFactionTag(player, factionId, tag);
        addStanding(player, factionId, actual);
    }

    /** Attempts to give 1 item from {@code stack} as a faction gift (respects daily gift cap). */
    public static boolean tryGiveGift(ServerPlayer player, String factionId, ItemStack stack) {
        FactionDefinition def = FactionRegistry.get(factionId);
        if (def == null || stack.isEmpty()) return false;
        int gain = def.giftStanding(stack.getItem());
        if (gain <= 0) return false;

        long today = player.serverLevel().getDayTime() / 24000L;
        CompoundTag tag = factionTag(player, factionId);
        int used = tag.getLong("LastGiftDay") == today ? tag.getInt("GiftsToday") : 0;
        if (used >= StandingRules.MAX_GIFTS_PER_DAY) {
            player.displayClientMessage(Component.translatable("message.projectzero.standing.gift_limit",
                    def.displayName()).withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        stack.shrink(1);
        player.inventoryMenu.broadcastChanges();
        tag.putLong("LastGiftDay", today);
        tag.putInt("GiftsToday", used + 1);
        saveFactionTag(player, factionId, tag);

        addStanding(player, factionId, gain);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.7F, 1.3F);
        player.displayClientMessage(Component.translatable("message.projectzero.standing.gift_given",
                def.displayName(), gain).withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    /** Returns a copy of {@code rawOffers} with prices adjusted for {@code player}'s standing band with {@code factionId}. */
    public static List<ShopOffer> adjustShopOffers(ServerPlayer player, String factionId, List<ShopOffer> rawOffers) {
        StandingBand band = band(player, factionId);
        List<ShopOffer> adjusted = new ArrayList<>(rawOffers.size());
        for (ShopOffer o : rawOffers) {
            long adjPrice = StandingRules.buyPrice(o.price(), band);
            adjusted.add(new ShopOffer(o.itemId(), o.potionId(), o.count(), adjPrice, o.stockPerDay(),
                    o.minimumRank(), o.minStanding()));
        }
        return List.copyOf(adjusted);
    }

    public static void reset(ServerPlayer player, String factionId) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        root.remove(factionId);
        player.getPersistentData().put(DATA_KEY, root);
        sync(player);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    /** Syncs every known faction's standing and met state to {@code player}'s client cache. */
    public static void sync(ServerPlayer player) {
        List<SyncStandingPacket.Entry> entries = new ArrayList<>();
        for (FactionDefinition def : FactionRegistry.all()) {
            int val = standing(player, def.id());
            boolean met = hasMet(player, def.id());
            StandingBand b = StandingBand.forValue(val);
            String nextUnlockKey = def.unlockKeyFor(b.next());
            entries.add(new SyncStandingPacket.Entry(def.id(), def.displayNameKey(), val, met, nextUnlockKey));
        }
        ModNetwork.sendToPlayer(player, new SyncStandingPacket(entries));
    }
}
