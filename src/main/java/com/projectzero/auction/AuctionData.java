package com.projectzero.auction;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Every lot under the hammer and what waits for its owner. One list for all halls of the world. */
public final class AuctionData extends SavedData {
    /** One thing for sale. Ends by the overworld's game time. */
    public static final class Lot {
        public final int id;
        public final ItemStack stack;
        /** Null for the house. */
        public final @Nullable UUID seller;
        public final String sellerName;
        public final long start;
        /** 0 while nobody has bid. A player's bid is paid at once and comes back when somebody bids more. */
        public long bid;
        public @Nullable UUID bidder;
        public String bidderName = "";
        public long ends;
        /** As far as the townsfolk will go; 0 when they don't care for it. */
        public final long folkLimit;

        public Lot(int id, ItemStack stack, @Nullable UUID seller, String sellerName, long start, long ends, long folkLimit) {
            this.id = id;
            this.stack = stack;
            this.seller = seller;
            this.sellerName = sellerName;
            this.start = start;
            this.ends = ends;
            this.folkLimit = folkLimit;
        }

        public long least() { return bid == 0 ? start : AuctionRules.next(bid); }
    }

    /** Marks or a thing that waits at the desk, and why (a language key). */
    public record Claim(ItemStack stack, long marks, String why) {}

    public final Map<Integer, Lot> lots = new LinkedHashMap<>();
    private final Map<UUID, List<Claim>> claims = new HashMap<>();
    private int nextId = 1;

    public static AuctionData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(AuctionData::new, AuctionData::load, null), "projectzero_auctions");
    }

    public int takeId() {
        setDirty();
        return nextId++;
    }

    public List<Claim> claims(UUID who) { return claims.getOrDefault(who, List.of()); }

    public void claim(UUID who, Claim c) {
        claims.computeIfAbsent(who, k -> new ArrayList<>()).add(c);
        setDirty();
    }

    /** Takes one claim out of the box. */
    public @Nullable Claim take(UUID who, int i) {
        List<Claim> l = claims.get(who);
        if (l == null || i < 0 || i >= l.size()) return null;
        setDirty();
        Claim c = l.remove(i);
        if (l.isEmpty()) claims.remove(who);
        return c;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putInt("next", nextId);
        ListTag l = new ListTag();
        for (Lot x : lots.values()) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", x.id);
            c.put("stack", x.stack.saveOptional(reg));
            if (x.seller != null) c.putUUID("seller", x.seller);
            c.putString("sellerName", x.sellerName);
            c.putLong("start", x.start);
            c.putLong("bid", x.bid);
            if (x.bidder != null) c.putUUID("bidder", x.bidder);
            c.putString("bidderName", x.bidderName);
            c.putLong("ends", x.ends);
            c.putLong("folk", x.folkLimit);
            l.add(c);
        }
        tag.put("lots", l);
        l = new ListTag();
        for (var e : claims.entrySet()) {
            for (Claim x : e.getValue()) {
                CompoundTag c = new CompoundTag();
                c.putUUID("who", e.getKey());
                c.put("stack", x.stack.saveOptional(reg));
                c.putLong("marks", x.marks);
                c.putString("why", x.why);
                l.add(c);
            }
        }
        tag.put("claims", l);
        return tag;
    }

    private static AuctionData load(CompoundTag tag, HolderLookup.Provider reg) {
        AuctionData d = new AuctionData();
        d.nextId = Math.max(1, tag.getInt("next"));
        for (Tag t : tag.getList("lots", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            ItemStack s = ItemStack.parseOptional(reg, c.getCompound("stack"));
            if (s.isEmpty()) continue; // an item that no longer exists
            Lot x = new Lot(c.getInt("id"), s, c.hasUUID("seller") ? c.getUUID("seller") : null, c.getString("sellerName"),
                    c.getLong("start"), c.getLong("ends"), c.getLong("folk"));
            x.bid = c.getLong("bid");
            x.bidder = c.hasUUID("bidder") ? c.getUUID("bidder") : null;
            x.bidderName = c.getString("bidderName");
            d.lots.put(x.id, x);
        }
        for (Tag t : tag.getList("claims", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.claims.computeIfAbsent(c.getUUID("who"), k -> new ArrayList<>())
                    .add(new Claim(ItemStack.parseOptional(reg, c.getCompound("stack")), c.getLong("marks"), c.getString("why")));
        }
        d.setDirty(false);
        return d;
    }
}
