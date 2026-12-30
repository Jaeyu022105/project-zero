package com.projectzero.association.hall;

import com.projectzero.association.PlayerQuests;
import com.projectzero.association.QuestService;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * One place marked on a hunter's map by the briefing officer. It shows while no contract is running, because a
 * contract uses the same line of the screen, and goes once the hunter gets there.
 */
public final class HunterMark {
    private HunterMark() {}

    private static final String KEY = "projectzero:hunter_mark";

    public static void set(ServerPlayer player, String line, BlockPos pos) {
        CompoundTag t = new CompoundTag();
        t.putString("line", line);
        t.putLong("pos", pos.asLong());
        t.putString("dim", player.level().dimension().location().toString());
        player.getPersistentData().put(KEY, t);
        QuestService.syncObjective(player);
    }

    public static void clear(ServerPlayer player) {
        if (!player.getPersistentData().contains(KEY)) return;
        player.getPersistentData().remove(KEY);
        QuestService.syncObjective(player);
    }

    public static @Nullable BlockPos pos(ServerPlayer player) {
        CompoundTag t = player.getPersistentData().getCompound(KEY);
        return t.contains("pos") && t.getString("dim").equals(player.level().dimension().location().toString())
                ? BlockPos.of(t.getLong("pos")) : null;
    }

    public static String line(ServerPlayer player) {
        return pos(player) == null ? "" : player.getPersistentData().getCompound(KEY).getString("line");
    }

    /** Called once a second. */
    static void tick(ServerPlayer player) {
        BlockPos p = pos(player);
        if (p == null || !PlayerQuests.active(player).isEmpty()) return;
        double dx = p.getX() + 0.5 - player.getX(), dz = p.getZ() + 0.5 - player.getZ();
        if (dx * dx + dz * dz > HallRules.MARK_REACHED * HallRules.MARK_REACHED) return;
        clear(player);
        player.displayClientMessage(Component.translatable("message.projectzero.hall.mark_reached"), true);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, from.getPersistentData().getCompound(KEY).copy());
    }
}
