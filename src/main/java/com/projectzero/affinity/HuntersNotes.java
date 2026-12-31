package com.projectzero.affinity;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncNotesPacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Server-saved Hunter's Notes bestiary per player (DESIGN-DOCUMENT.md §22b):
 * tracks kills per entity type and unlocks a mob's affinity page after
 * {@link AffinityRules#KILLS_TO_UNLOCK_NOTES} kills (or direct study).
 */
public final class HuntersNotes {
    private HuntersNotes() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":hunters_notes";

    public static void recordKill(ServerPlayer player, EntityType<?> type) {
        ResourceLocation id = EntityType.getKey(type);
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        CompoundTag kills = root.getCompound("Kills");
        int count = kills.getInt(id.toString()) + 1;
        kills.putInt(id.toString(), count);
        root.put("Kills", kills);

        Set<String> unlocked = readUnlocked(root);
        boolean newlyUnlocked = false;
        if (count >= AffinityRules.KILLS_TO_UNLOCK_NOTES && unlocked.add(id.toString())) {
            writeUnlocked(root, unlocked);
            newlyUnlocked = true;
        }
        player.getPersistentData().put(DATA_KEY, root);

        if (newlyUnlocked) {
            Component mobName = type.getDescription();
            SystemNotices.system(player, NoticeType.TITLE,
                    Component.translatable("screen.projectzero.hunters_notes"),
                    mobName.copy().withStyle(ChatFormatting.AQUA),
                    Component.translatable("message.projectzero.notes.unlocked", mobName).withStyle(ChatFormatting.AQUA));
            sync(player, false);
        }
    }

    /** How many of this kind the player has killed so far. */
    public static int kills(Player player, EntityType<?> type) {
        return player.getPersistentData().getCompound(DATA_KEY).getCompound("Kills").getInt(EntityType.getKey(type).toString());
    }

    public static boolean unlockDirect(ServerPlayer player, ResourceLocation entityId) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        Set<String> unlocked = readUnlocked(root);
        if (!unlocked.add(entityId.toString())) return false;
        writeUnlocked(root, unlocked);
        player.getPersistentData().put(DATA_KEY, root);
        sync(player, false);
        return true;
    }

    public static void sync(ServerPlayer player, boolean openScreen) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        Set<String> unlocked = readUnlocked(root);
        List<SyncNotesPacket.Entry> entries = new ArrayList<>();
        for (String raw : unlocked) {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id == null) continue;
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
            if (type == null) continue;
            AffinityProfile profile = AffinityService.profileOfType(type);
            entries.add(new SyncNotesPacket.Entry(
                    id,
                    profile.kind().name(),
                    profile.weak().stream().map(DamageTag::key).sorted().toList(),
                    profile.resist().stream().map(DamageTag::key).sorted().toList(),
                    profile.immune().stream().map(DamageTag::key).sorted().toList()));
        }
        ModNetwork.sendToPlayer(player, new SyncNotesPacket(entries, openScreen));
    }

    public static int unlockedCount(Player player) {
        return readUnlocked(player.getPersistentData().getCompound(DATA_KEY)).size();
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    private static Set<String> readUnlocked(CompoundTag root) {
        Set<String> out = new LinkedHashSet<>();
        ListTag list = root.getList("Unlocked", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
        return out;
    }

    private static void writeUnlocked(CompoundTag root, Set<String> unlocked) {
        ListTag list = new ListTag();
        for (String s : unlocked) {
            list.add(StringTag.valueOf(s));
        }
        root.put("Unlocked", list);
    }
}
