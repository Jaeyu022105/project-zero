package com.projectzero.curio;

import com.projectzero.equipment.AccessoryData;
import com.projectzero.equipment.EquipmentRules;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.materials.MaterialRules;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** What magical goods are worth and which of them a town's curio dealer has (DESIGN-DOCUMENT §16d). Starting values. */
public final class CurioRules {
    private CurioRules() {}

    /** Price of a common piece of rank E to S, and what rarity makes of it. */
    private static final long[] RANK_VALUE = {120, 220, 420, 850, 1700, 3600};
    private static final double[] RARITY = {1, 1.6, 2.8, 5, 10};
    private static final double SPECIAL_LINE = 1.25;
    /** Share of a piece's price the dealer pays for yours. */
    public static final double BUYS_AT = 0.3;

    /** Rolled pieces on the shelf of a tier 2, 3 and 4 dealer, and which ranks they come in. */
    private static final int[] PIECES = {5, 7, 9};
    private static final GateRank[][] RANKS = {
            {GateRank.E, GateRank.E, GateRank.D, GateRank.D, GateRank.C},
            {GateRank.D, GateRank.D, GateRank.C, GateRank.C, GateRank.B},
            {GateRank.C, GateRank.B, GateRank.B, GateRank.A, GateRank.A, GateRank.S}};

    public static int pieces(int tier) { return PIECES[shelf(tier)]; }

    private static int shelf(int tier) { return Math.max(0, Math.min(2, tier - 2)); }

    public static ItemStack rollPiece(RandomSource random, int tier) {
        GateRank[] ranks = RANKS[shelf(tier)];
        return EquipmentRules.rollItem(random, EquipmentRules.randomDroppableSlot(random),
                EquipmentRules.rollStandardRarity(random, false), ranks[random.nextInt(ranks.length)]);
    }

    /** Full price of a rolled accessory. */
    public static long value(AccessoryData d) {
        double v = RANK_VALUE[d.rank().ordinal()] * RARITY[d.rarity().ordinal()];
        if (d.special().isPresent()) v *= SPECIAL_LINE;
        return Math.max(10, Math.round(v / 5) * 5);
    }

    /** What a stack is worth to a town's buyers, or 0 when they have no idea. */
    public static long value(ItemStack stack) {
        AccessoryData d = stack.get(ModDataComponents.ACCESSORY_DATA.get());
        if (d != null) return value(d) * stack.getCount();
        for (Ware w : WARES) if (stack.is(w.item.asItem())) return w.price * stack.getCount() / w.count;
        for (Ware w : RARITIES) if (stack.is(w.item.asItem())) return w.price * stack.getCount() / w.count;
        return MaterialRules.sellValue(stack.getItem()) * (long) stack.getCount();
    }

    /** A plain magical good: what, how many, what they cost together and the smallest town that has it. */
    public record Ware(ItemLike item, int count, long price, int tier) {
        public ItemStack stack() { return new ItemStack(item, count); }
    }

    /** On the shelf every day. The wands and tomes of the Azure Spire stay its own. */
    public static final Ware[] WARES = {
            new Ware(ModItems.MANA_CRYSTAL_SHARD.get(), 4, 230, 2),
            new Ware(ModItems.WAYPOINT_STONE.get(), 1, 480, 2),
            new Ware(Items.ENDER_PEARL, 2, 180, 2),
            new Ware(Items.EXPERIENCE_BOTTLE, 8, 260, 3),
            new Ware(Items.GOLDEN_APPLE, 1, 240, 3),
            new Ware(Items.ENDER_CHEST, 1, 900, 4)};

    /** Things that turn up at auctions only. */
    public static final Ware[] RARITIES = {
            new Ware(Items.TOTEM_OF_UNDYING, 1, 1600, 3),
            new Ware(Items.ENCHANTED_GOLDEN_APPLE, 1, 2600, 3),
            new Ware(Items.NETHERITE_INGOT, 1, 2200, 3),
            new Ware(ModItems.SUN_CORE_GEM.get(), 1, 1500, 3),
            new Ware(ModItems.FROST_CORE_GEM.get(), 1, 1500, 3),
            new Ware(ModItems.STORM_CORE_GEM.get(), 1, 1500, 3),
            new Ware(ModItems.GEOMANCY_CORE_GEM.get(), 1, 1500, 3)};

    /** Accessories are kept for the better part of a town's auctions: rare at least. */
    public static ItemStack rollAuctionPiece(RandomSource random) {
        JobRarity rarity = random.nextFloat() < 0.6F ? JobRarity.RARE : random.nextFloat() < 0.85F ? JobRarity.EPIC : JobRarity.LEGENDARY;
        GateRank[] ranks = {GateRank.D, GateRank.C, GateRank.C, GateRank.B, GateRank.B, GateRank.A, GateRank.S};
        return EquipmentRules.rollItem(random, EquipmentRules.randomDroppableSlot(random), rarity, ranks[random.nextInt(ranks.length)]);
    }
}
