package com.projectzero.economy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Persistent Marks balance stored with a player. */
public final class PlayerWallet {
    private long balance;

    public PlayerWallet(long balance) { this.balance = Math.max(0L, balance); }
    public long balance() { return balance; }
    public void set(long amount) { balance = Math.max(0L, amount); }
    public void add(long amount) { balance = amount > 0 && Long.MAX_VALUE - balance < amount ? Long.MAX_VALUE : Math.max(0L, balance + amount); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("balance", balance);
        return tag;
    }

    public static PlayerWallet load(CompoundTag tag) { return new PlayerWallet(tag.getLong("balance")); }
    public void write(FriendlyByteBuf buf) { buf.writeVarLong(balance); }
    public static PlayerWallet read(FriendlyByteBuf buf) { return new PlayerWallet(Math.max(0L, buf.readVarLong())); }
}
