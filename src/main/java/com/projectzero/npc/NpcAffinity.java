package com.projectzero.npc;

import com.projectzero.ProjectZero;
import com.projectzero.sect.SectRules;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Reusable per-player, per-faction NPC affinity & standing store (DESIGN-DOCUMENT.md §21b).
 * Tracks standing, hostile-attempt warnings, and 1-day cold-shoulder lockouts so both the
 * Hanging Mist Sect and future factions (such as the Hunter's Association) can share it.
 */
public final class NpcAffinity {
    private NpcAffinity() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":npc_affinity";
    public static final String FACTION_HANGING_MIST = "hanging_mist";

    private static CompoundTag factionTag(Player player, String faction) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        return root.getCompound(faction);
    }

    private static void saveFactionTag(Player player, String faction, CompoundTag tag) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        root.put(faction, tag);
        player.getPersistentData().put(DATA_KEY, root);
    }

    public static int standing(Player player, String faction) {
        return factionTag(player, faction).getInt("Standing");
    }

    public static void addStanding(ServerPlayer player, String faction, int delta) {
        CompoundTag tag = factionTag(player, faction);
        int next = Math.max(0, tag.getInt("Standing") + delta);
        tag.putInt("Standing", next);
        saveFactionTag(player, faction, tag);
    }

    public static boolean isColdShouldered(Player player, String faction) {
        long until = factionTag(player, faction).getLong("ColdUntil");
        return until > 0L && player.level().getGameTime() < until;
    }

    /**
     * Records a hostile attack attempt on an invulnerable faction NPC.
     * Deducts standing; warns on the first offense and applies a 1-day cold shoulder thereafter.
     */
    public static void onHostileAttempt(ServerPlayer player, String faction) {
        long now = player.serverLevel().getGameTime();
        CompoundTag tag = factionTag(player, faction);
        long lastHit = tag.getLong("LastHitTick");
        if (now - lastHit < 15L) return; // debounce multi-tick hits

        tag.putLong("LastHitTick", now);
        int standing = Math.max(0, tag.getInt("Standing") - SectRules.STANDING_ATTACK_PENALTY);
        tag.putInt("Standing", standing);

        int warnings = tag.getInt("Warnings") + 1;
        tag.putInt("Warnings", warnings);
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
        saveFactionTag(player, faction, tag);
    }

    public static void reset(ServerPlayer player, String faction) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        root.remove(faction);
        player.getPersistentData().put(DATA_KEY, root);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }
}
