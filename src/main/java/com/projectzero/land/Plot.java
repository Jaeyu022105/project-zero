package com.projectzero.land;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** A piece of a town that can be bought: open land (the box is as tall as the world) or the top flat of a house. */
public final class Plot {
    public enum Kind { LAND, APARTMENT }

    public final int id;
    public final String townId, townName;
    public final int tier;
    public final Kind kind;
    public final BoundingBox box;
    /** Height of the ground, or of the flat's floor. */
    public final int groundY;
    public final long price;
    public @Nullable UUID owner;
    public String ownerName = "";
    /** Stakes and the sale sign stand. */
    public boolean marked;

    public Plot(int id, String townId, String townName, int tier, Kind kind, BoundingBox box, int groundY, long price) {
        this.id = id;
        this.townId = townId;
        this.townName = townName;
        this.tier = tier;
        this.kind = kind;
        this.box = box;
        this.groundY = groundY;
        this.price = price;
    }

    public boolean contains(BlockPos p) {
        return p.getX() >= box.minX() && p.getX() <= box.maxX() && p.getZ() >= box.minZ() && p.getZ() <= box.maxZ()
                && (kind == Kind.LAND || p.getY() >= box.minY() && p.getY() <= box.maxY());
    }

    public int width() { return box.getXSpan(); }
    public int depth() { return box.getZSpan(); }
    public BlockPos center() { return new BlockPos((box.minX() + box.maxX()) / 2, groundY + 1, (box.minZ() + box.maxZ()) / 2); }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("id", id);
        t.putString("town", townId);
        t.putString("townName", townName);
        t.putInt("tier", tier);
        t.putInt("kind", kind.ordinal());
        t.putIntArray("box", new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
        t.putInt("ground", groundY);
        t.putLong("price", price);
        if (owner != null) t.putUUID("owner", owner);
        t.putString("ownerName", ownerName);
        t.putBoolean("marked", marked);
        return t;
    }

    public static Plot load(CompoundTag t) {
        int[] b = t.getIntArray("box");
        Plot p = new Plot(t.getInt("id"), t.getString("town"), t.getString("townName"), t.getInt("tier"),
                Kind.values()[Math.floorMod(t.getInt("kind"), 2)], new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]),
                t.getInt("ground"), t.getLong("price"));
        if (t.hasUUID("owner")) p.owner = t.getUUID("owner");
        p.ownerName = t.getString("ownerName");
        p.marked = t.getBoolean("marked");
        return p;
    }
}
