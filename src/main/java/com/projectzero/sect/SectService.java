package com.projectzero.sect;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncSectPacket;
import com.projectzero.npc.NpcAffinity;
import com.projectzero.titles.TitleService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Set;

/**
 * Server-authoritative API for Hanging Mist Sect ranks, standing, daily chores, and client sync.
 */
public final class SectService {
    private SectService() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":sect";

    private static final Set<Item> PILLAR_STONE_ITEMS = Set.of(
            Items.STONE, Items.CALCITE, Items.TUFF, Items.STONE_BRICKS, Items.COBBLESTONE);
    private static final Set<Item> MIST_PLUM_SUBSTITUTES = Set.of(
            Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES);

    public static SectData get(Player player) {
        return SectData.load(player.getPersistentData().getCompound(DATA_KEY));
    }

    public static void set(ServerPlayer player, SectData data) {
        player.getPersistentData().put(DATA_KEY, data.save());
        sync(player, data);
    }

    public static void sync(ServerPlayer player) {
        sync(player, get(player));
    }

    private static void sync(ServerPlayer player, SectData data) {
        int standing = NpcAffinity.standing(player, NpcAffinity.FACTION_HANGING_MIST);
        boolean cold = NpcAffinity.isColdShouldered(player, NpcAffinity.FACTION_HANGING_MIST);
        ModNetwork.sendToPlayer(player, new SyncSectPacket(data.rank().ordinal(), standing, cold));
    }

    public static int standing(Player player) {
        return NpcAffinity.standing(player, NpcAffinity.FACTION_HANGING_MIST);
    }

    public static void addStanding(ServerPlayer player, int delta) {
        NpcAffinity.addStanding(player, NpcAffinity.FACTION_HANGING_MIST, delta);
        sync(player);
    }

    public static boolean isColdShouldered(Player player) {
        return NpcAffinity.isColdShouldered(player, NpcAffinity.FACTION_HANGING_MIST);
    }

    /** Speaking to the Gatekeeper once makes an outsider a Visitor. */
    public static boolean ensureVisitor(ServerPlayer player) {
        SectData data = get(player);
        if (data.rank() != SectRank.OUTSIDER) return false;
        data.setRank(SectRank.VISITOR);
        set(player, data);
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("message.projectzero.sect.visitor").withStyle(ChatFormatting.WHITE)));
        return true;
    }

    /** Promotes {@code player} to {@code targetRank} (if higher), awarding the rank title and [System] notice. */
    public static void promoteTo(ServerPlayer player, SectRank targetRank) {
        SectData data = get(player);
        if (targetRank.ordinal() <= data.rank().ordinal()) return;
        data.setRank(targetRank);
        set(player, data);

        Component rankName = Component.translatable(targetRank.displayKey());
        Component chat = Component.translatable("message.projectzero.sect.rank_up", rankName)
                .withStyle(ChatFormatting.AQUA);
        SystemNotices.system(player, NoticeType.TITLE,
                Component.translatable("sect.projectzero.name"),
                rankName.copy().withStyle(ChatFormatting.GOLD), chat);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85F, 1.15F);

        ResourceLocation titleId = targetRank.titleId();
        if (titleId != null) {
            TitleService.unlockDirect(player, titleId);
        }
    }

    /** Admin / command setter that can set any rank directly (including downgrades). */
    public static void setRankDirect(ServerPlayer player, SectRank rank) {
        SectData data = get(player);
        data.setRank(rank);
        set(player, data);
        if (rank.titleId() != null) {
            TitleService.unlockDirect(player, rank.titleId());
        }
    }

    public static boolean canDoChoreToday(ServerPlayer player) {
        long day = player.serverLevel().getDayTime() / 24000L;
        return get(player).lastChoreDay() != day;
    }

    /**
     * Attempts to turn in a daily sect chore (16 pillar stone or 8 mist-plum substitute food)
     * for {@link SectRules#STANDING_CHORE_REWARD} standing.
     */
    public static boolean tryCompleteChore(ServerPlayer player, boolean foodChore) {
        if (isColdShouldered(player) || !canDoChoreToday(player)) return false;
        Set<Item> valid = foodChore ? MIST_PLUM_SUBSTITUTES : PILLAR_STONE_ITEMS;
        int needed = foodChore ? SectRules.CHORE_FOOD_COUNT : SectRules.CHORE_STONE_COUNT;

        int found = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!st.isEmpty() && valid.contains(st.getItem())) found += st.getCount();
        }
        if (found < needed) return false;

        int remaining = needed;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!st.isEmpty() && valid.contains(st.getItem())) {
                int take = Math.min(remaining, st.getCount());
                st.shrink(take);
                remaining -= take;
            }
        }
        player.inventoryMenu.broadcastChanges();

        SectData data = get(player);
        data.setLastChoreDay(player.serverLevel().getDayTime() / 24000L);
        NpcAffinity.addStanding(player, NpcAffinity.FACTION_HANGING_MIST, SectRules.STANDING_CHORE_REWARD);
        set(player, data);

        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("message.projectzero.sect.chore_done",
                        SectRules.STANDING_CHORE_REWARD).withStyle(ChatFormatting.GREEN)));
        return true;
    }

    public static void reset(ServerPlayer player) {
        NpcAffinity.reset(player, NpcAffinity.FACTION_HANGING_MIST);
        set(player, new SectData());
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
        NpcAffinity.copy(from, to);
    }
}
