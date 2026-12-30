package com.projectzero.association.hall;

import com.projectzero.economy.WalletService;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.materials.MaterialRules;
import com.projectzero.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Whole carcasses and what the hall's butcher gets out of them. In the field a kill gives its parts by chance; with a
 * Carcass Sling in the off hand it is wrapped whole instead, and the butcher opens it with better odds.
 */
public final class Butchery {
    private Butchery() {}

    /** What came off the block and what the player paid. */
    public record Result(int carcasses, int parts, long fee) {}

    /** Wraps a kill if its hunter carries a sling. Null when the kill should drop its parts as usual. */
    public static @Nullable ItemStack wrap(LivingEntity victim, @Nullable GateRank rank, @Nullable ServerPlayer hunter) {
        if (hunter == null) return null;
        ItemStack sling = hunter.getOffhandItem();
        if (!sling.is(ModItems.CARCASS_SLING.get())) return null;
        if (victim.getType().is(Tags.EntityTypes.BOSSES) || victim.getPersistentData().getBoolean(MobScaling.GATE_BOSS_KEY)) return null;
        if (MaterialRules.partDrops(victim.getType()).isEmpty()) return null;
        sling.hurtAndBreak(1, hunter, EquipmentSlot.OFFHAND);
        return WrappedCarcassItem.of(victim.getType(), rank);
    }

    public static int carried(ServerPlayer player) {
        int n = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.WRAPPED_CARCASS.get())) n += inv.getItem(i).getCount();
        }
        return n;
    }

    public static long fee(ServerPlayer player) {
        double fee = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.WRAPPED_CARCASS.get())) fee += s.getCount() * fieldValue(s) * HallRules.BUTCHER_FEE_PART;
        }
        return Math.max(1, Math.round(fee));
    }

    /** What the carcass would have given in the field on average, in Marks. */
    private static double fieldValue(ItemStack carcass) {
        EntityType<?> type = WrappedCarcassItem.type(carcass);
        if (type == null) return 0;
        int steps = WrappedCarcassItem.rankSteps(carcass);
        double v = 0;
        for (MaterialRules.PartDrop d : MaterialRules.partDrops(type)) {
            v += rolls(steps) * Math.min(MaterialRules.MAX_PART_CHANCE, chance(d, steps)) * MaterialRules.sellValue(d.item().get());
        }
        return v;
    }

    private static int rolls(int steps) {
        return MaterialRules.BASE_PART_ROLLS + steps * MaterialRules.EXTRA_PART_ROLLS_PER_RANK;
    }

    private static float chance(MaterialRules.PartDrop d, int steps) {
        return d.chance() + steps * MaterialRules.PART_CHANCE_PER_RANK;
    }

    /** Opens every carcass the player carries, for a fee or for a share of the parts. Null if they can't pay. */
    public static @Nullable Result open(ServerPlayer player, boolean forShare) {
        int count = carried(player);
        if (count == 0) return null;
        long fee = forShare ? 0 : fee(player);
        if (fee > 0 && !WalletService.charge(player, fee)) return null;

        Map<Item, Integer> parts = new LinkedHashMap<>();
        RandomSource rnd = player.getRandom();
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(ModItems.WRAPPED_CARCASS.get())) continue;
            EntityType<?> type = WrappedCarcassItem.type(s);
            List<MaterialRules.PartDrop> drops = type == null ? List.of() : MaterialRules.partDrops(type);
            int steps = WrappedCarcassItem.rankSteps(s);
            for (int roll = rolls(steps) * HallRules.BUTCHER_ROLL_FACTOR * s.getCount(); roll > 0; roll--) {
                for (MaterialRules.PartDrop d : drops) {
                    if (rnd.nextFloat() >= Math.min(HallRules.BUTCHER_MAX_CHANCE, chance(d, steps))) continue;
                    if (forShare && rnd.nextFloat() < HallRules.BUTCHER_SHARE) continue;
                    parts.merge(d.item().get(), 1, Integer::sum);
                }
            }
            inv.setItem(i, ItemStack.EMPTY);
        }
        int total = 0;
        for (var e : parts.entrySet()) {
            total += e.getValue();
            for (int left = e.getValue(); left > 0; ) {
                ItemStack out = new ItemStack(e.getKey());
                out.setCount(Math.min(left, out.getMaxStackSize()));
                left -= out.getCount();
                if (!inv.add(out) && !out.isEmpty()) player.drop(out, false);
            }
        }
        player.inventoryMenu.broadcastChanges();
        return new Result(count, total, fee);
    }
}
