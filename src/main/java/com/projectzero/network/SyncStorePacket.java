package com.projectzero.network;

import com.projectzero.client.StoreScreen;
import com.projectzero.store.StoreRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Server to client: today's shelves of the System store and what is left of each line. */
public record SyncStorePacket(boolean show, List<StoreRules.Offer> offers, int[] left) {
    public static void encode(SyncStorePacket m, RegistryFriendlyByteBuf b) {
        b.writeBoolean(m.show);
        b.writeVarInt(m.offers.size());
        for (int i = 0; i < m.offers.size(); i++) {
            var o = m.offers.get(i);
            ItemStack.STREAM_CODEC.encode(b, o.stack());
            b.writeVarLong(o.price());
            b.writeVarInt(o.daily());
            b.writeVarInt(m.left[i]);
        }
    }

    public static SyncStorePacket decode(RegistryFriendlyByteBuf b) {
        boolean show = b.readBoolean();
        int n = Math.min(64, b.readVarInt());
        List<StoreRules.Offer> offers = new ArrayList<>();
        int[] left = new int[n];
        for (int i = 0; i < n; i++) {
            offers.add(new StoreRules.Offer(ItemStack.STREAM_CODEC.decode(b), b.readVarLong(), b.readVarInt()));
            left[i] = b.readVarInt();
        }
        return new SyncStorePacket(show, offers, left);
    }

    public static void handle(SyncStorePacket m, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StoreScreen.receive(m));
        ctx.setPacketHandled(true);
    }
}
