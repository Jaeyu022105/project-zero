package com.projectzero.board;

import com.projectzero.ProjectZero;
import com.projectzero.network.BoardPackets;
import com.projectzero.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps the desk each player has open and passes it their button presses. A press only counts while the player still
 * stands at that desk; everything else about it is for the {@link Desk} to check.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BoardService {
    private BoardService() {}

    private static final double REACH = 8.0;

    /** One kind of counter. It must check prices, stock and ownership itself: the client may send any row and button. */
    public interface Desk {
        Board board(ServerPlayer player, String tab);

        /** Does what a button says. The answer is shown at the foot of the window. */
        @Nullable Component press(ServerPlayer player, String tab, String row, String button, long amount);
    }

    private record Session(Desk desk, @Nullable Entity keeper, Vec3 at, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
        boolean reaches(ServerPlayer p) {
            if (!p.isAlive() || p.level().dimension() != dimension) return false;
            Vec3 where = at;
            if (keeper != null) {
                if (keeper.isRemoved()) return false;
                where = keeper.position();
            }
            return p.position().distanceToSqr(where) <= REACH * REACH;
        }
    }

    private static final Map<UUID, Session> OPEN = new HashMap<>();

    /** Opens a desk kept by an NPC. */
    public static void open(ServerPlayer player, Entity keeper, Desk desk, String tab) {
        open(player, new Session(desk, keeper, keeper.position(), player.level().dimension()), tab);
    }

    /** Opens a desk that stands somewhere, such as a builder's crate. */
    public static void open(ServerPlayer player, Vec3 at, Desk desk, String tab) {
        open(player, new Session(desk, null, at, player.level().dimension()), tab);
    }

    private static void open(ServerPlayer player, Session s, String tab) {
        OPEN.put(player.getUUID(), s);
        send(player, s, tab, null);
    }

    private static void send(ServerPlayer player, Session s, String tab, @Nullable Component said) {
        ModNetwork.sendToPlayer(player, new BoardPackets.Open(s.desk.board(player, tab), said == null ? Component.empty() : said));
    }

    /** The client changed tab ({@code button} empty) or pressed a button. */
    public static void onAction(ServerPlayer player, String tab, String row, String button, long amount) {
        Session s = OPEN.get(player.getUUID());
        if (s == null || !s.reaches(player)) {
            close(player);
            return;
        }
        Component said = button.isEmpty() ? null : s.desk.press(player, tab, row, button, amount);
        // the press may have closed this desk or opened another
        if (OPEN.get(player.getUUID()) == s) send(player, s, tab, said);
    }

    /** Shuts the window on the client too. */
    public static void close(ServerPlayer player) {
        if (OPEN.remove(player.getUUID()) != null) ModNetwork.sendToPlayer(player, new BoardPackets.Close());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        OPEN.remove(event.getEntity().getUUID());
    }
}
