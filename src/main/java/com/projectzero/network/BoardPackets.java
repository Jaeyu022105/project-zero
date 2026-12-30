package com.projectzero.network;

import com.projectzero.board.Board;
import com.projectzero.board.BoardService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** The window of a town desk ({@link Board}): opened and refreshed by the server, its buttons sent back. */
public final class BoardPackets {
    private BoardPackets() {}

    public record Open(Board board, Component said) {
        public static void encode(Open m, RegistryFriendlyByteBuf buf) {
            m.board.encode(buf);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, m.said);
        }

        public static Open decode(RegistryFriendlyByteBuf buf) {
            return new Open(Board.decode(buf), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
        }

        public static void handle(Open m, CustomPayloadEvent.Context ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.land.BoardScreen.show(m.board, m.said));
            ctx.setPacketHandled(true);
        }
    }

    public record Close() {
        public static void encode(Close m, FriendlyByteBuf buf) {}
        public static Close decode(FriendlyByteBuf buf) { return new Close(); }
        public static void handle(Close m, CustomPayloadEvent.Context ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.land.BoardScreen.shut());
            ctx.setPacketHandled(true);
        }
    }

    /** Client to server: a tab opened (no button) or a button pressed. Checked by {@link BoardService}. */
    public record Action(String tab, String row, String button, long amount) {
        public static void encode(Action m, FriendlyByteBuf buf) {
            buf.writeUtf(m.tab, 32);
            buf.writeUtf(m.row, 64);
            buf.writeUtf(m.button, 32);
            buf.writeLong(m.amount);
        }

        public static Action decode(FriendlyByteBuf buf) {
            return new Action(buf.readUtf(32), buf.readUtf(64), buf.readUtf(32), buf.readLong());
        }

        public static void handle(Action m, CustomPayloadEvent.Context ctx) {
            ServerPlayer player = ctx.getSender();
            if (player != null) BoardService.onAction(player, m.tab, m.row, m.button, m.amount);
            ctx.setPacketHandled(true);
        }
    }
}
