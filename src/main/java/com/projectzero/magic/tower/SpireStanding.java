package com.projectzero.magic.tower;

import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicRules;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The player's standing with the Azure Spire (MAGIC-COMBAT-PLAN §10c): Visitor, Initiate, Adept,
 * Magister, Archmage. Raised by Circle Trials and daily commissions, lowered by hostility. Saved in
 * persistent data under {@link #KEY} with the trial wait and the grandmaster flag; copied on respawn.
 */
public final class SpireStanding {
    private SpireStanding() {}

    public static final String KEY = ProjectZero.MOD_ID + ":spire";
    public static final String[] RANKS = {"visitor", "initiate", "adept", "magister", "archmage"};

    public static CompoundTag data(Player p) {
        return p.getPersistentData().getCompound(KEY);
    }

    public static void save(Player p, CompoundTag tag) {
        p.getPersistentData().put(KEY, tag);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, data(from).copy());
    }

    public static int standing(Player p) {
        return data(p).getInt("standing");
    }

    /** 0 Visitor .. 4 Archmage. */
    public static int rank(Player p) {
        int s = standing(p);
        int r = 0;
        for (int i = 0; i < MagicRules.STANDING_RANKS.length; i++) if (s >= MagicRules.STANDING_RANKS[i]) r = i;
        return r;
    }

    public static Component rankName(int rank) {
        return Component.translatable("magic.projectzero.spire.rank." + RANKS[Math.max(0, Math.min(RANKS.length - 1, rank))]);
    }

    public static void add(ServerPlayer p, int amount) {
        int before = rank(p);
        CompoundTag t = data(p);
        t.putInt("standing", Math.max(0, t.getInt("standing") + amount));
        save(p, t);
        int after = rank(p);
        if (after > before) {
            p.sendSystemMessage(Component.translatable("magic.projectzero.spire.rank_up", rankName(after))
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    public static void set(ServerPlayer p, int value) {
        CompoundTag t = data(p);
        t.putInt("standing", Math.max(0, value));
        save(p, t);
    }

    /** Mana Purity (the Circle VII grandmaster stat): lower mana costs and stronger Arcane. */
    public static boolean purity(Player p) {
        return data(p).getBoolean("purity");
    }

    static void setPurity(ServerPlayer p) {
        CompoundTag t = data(p);
        t.putBoolean("purity", true);
        save(p, t);
    }
}
