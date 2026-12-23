package com.projectzero.network;

import com.projectzero.client.ClientWeaponMasteryCache;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Server -> Client: the player's own practice with each weapon family (§26a "mastery"). */
public record SyncWeaponMasteryPacket(CompoundTag practice) {
    public static void encode(SyncWeaponMasteryPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.practice);
    }

    public static SyncWeaponMasteryPacket decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return new SyncWeaponMasteryPacket(tag == null ? new CompoundTag() : tag);
    }

    public static void handle(SyncWeaponMasteryPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWeaponMasteryCache.update(msg.practice));
        ctx.setPacketHandled(true);
    }
}
