package com.projectzero.store;

import com.projectzero.equipment.EquipmentRules;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.keyed.KeyGateService;
import com.projectzero.jobs.JobRarity;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModSystemContent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What the System sells and pays (DESIGN-DOCUMENT.md §17g). Handy everywhere, and dearer than any town for it. */
public final class StoreRules {
    private StoreRules() {}

    /** The store opens for a hunter at the level of their first job. */
    public static final int LEVEL = 10;
    /** The System pays this share of what an Appraiser gives at the counter for an E-rank hunter. */
    public static final double SELL_SHARE = 0.4;
    /** Keys by rank, E to S. A gate of that rank earns about half of it back. */
    private static final long[] KEY = {250, 600, 1500, 3800, 9000, 22000};
    /** The day's special: one piece of gear, by rank. */
    private static final long[] SPECIAL = {300, 700, 1700, 4200, 10000, 24000};
    public static final long KIND = 700, GRIM = 2600;

    /** One line of the store: what, for how much, how many a day. */
    public record Offer(ItemStack stack, long price, int daily) {}

    public static boolean open(int level) { return level >= LEVEL; }

    public static long sell(int value) { return value <= 0 ? 0 : Math.max(1, Math.round(value * SELL_SHARE)); }

    /** The same all day for the same hunter, so the special can be saved up for. */
    static List<Offer> offers(UUID who, long day, GateRank rank) {
        int r = rank.ordinal();
        List<Offer> out = new ArrayList<>();
        out.add(new Offer(new ItemStack(ModSystemContent.KIND_CASKET.get()), KIND, 2));
        out.add(new Offer(new ItemStack(ModSystemContent.GRIM_CASKET.get()), GRIM, 1));
        out.add(new Offer(KeyGateService.key(rank), KEY[r], 1));
        RandomSource dice = RandomSource.create(who.getLeastSignificantBits() ^ day * 0x9E3779B97F4A7C15L);
        dice.nextInt();
        JobRarity rarity = dice.nextInt(4) == 0 ? JobRarity.EPIC : JobRarity.RARE;
        out.add(new Offer(EquipmentRules.rollItem(dice, EquipmentRules.randomDroppableSlot(dice), rarity, rank), SPECIAL[r] * (rarity == JobRarity.EPIC ? 2 : 1), 1));
        out.add(new Offer(potion(Potions.STRONG_HEALING), 110, 6));
        out.add(new Offer(potion(Potions.REGENERATION), 140, 3));
        out.add(new Offer(new ItemStack(Items.COOKED_BEEF, 8), 90, 6));
        out.add(new Offer(new ItemStack(ModItems.STILLWATER_DRAUGHT.get()), 260, 1));
        return out;
    }

    public static ItemStack potion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> what) {
        ItemStack s = new ItemStack(Items.POTION);
        s.set(DataComponents.POTION_CONTENTS, new PotionContents(what));
        return s;
    }
}
