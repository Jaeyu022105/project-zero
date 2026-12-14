package com.projectzero.equipment;

import com.projectzero.ProjectZero;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import com.projectzero.leveling.StatEffects;
import com.projectzero.skills.SkillService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncWornGearPacket;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side API for player accessories (DESIGN-DOCUMENT.md §12).
 */
public final class EquipmentService {
    private EquipmentService() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":accessories";

    public static PlayerAccessories get(Player player) {
        return PlayerAccessories.load(
                player.getPersistentData().getCompound(DATA_KEY),
                player.registryAccess());
    }

    public static void set(ServerPlayer player, PlayerAccessories accessories) {
        player.getPersistentData().put(DATA_KEY, accessories.save(player.registryAccess()));
        refreshEffects(player);
    }

    public static void refreshEffects(ServerPlayer player) {
        StatEffects.apply(player, LevelingService.get(player));
        SkillService.sync(player);
        ModNetwork.sendToTrackingAndSelf(player, wornGearPacket(player));
    }

    /** True if {@code player} has anything in a gauntlets gear slot. */
    public static boolean wearsGauntlets(Player player) {
        PlayerAccessories acc = get(player);
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            if (PlayerAccessories.SLOT_LAYOUT[i] == AccessorySlotType.GAUNTLETS && !acc.get(i).isEmpty()) return true;
        }
        return false;
    }

    /** What {@code player} visibly wears, for the client render layers. */
    public static SyncWornGearPacket wornGearPacket(Player player) {
        PlayerAccessories acc = get(player);
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            if (PlayerAccessories.SLOT_LAYOUT[i] != AccessorySlotType.GAUNTLETS) continue;
            ItemStack s = acc.get(i);
            if (s.isEmpty()) continue;
            AccessoryData data = AccessoryData.get(s);
            return new SyncWornGearPacket(player.getId(),
                    BuiltInRegistries.ITEM.getKey(s.getItem()),
                    data == null ? -1 : data.rarity().ordinal(), backpackId(player), garb(player));
        }
        return new SyncWornGearPacket(player.getId(), null, -1, backpackId(player), garb(player));
    }

    /** The mage mantle and cape the player wears, for the garb render layer (MAGIC-COMBAT-PLAN §10h). */
    private static com.projectzero.client.ClientWornGear.Garb garb(Player player) {
        PlayerAccessories acc = get(player);
        ItemStack mantle = acc.get(com.projectzero.magic.armor.MageArmor.MANTLE_INDEX);
        ItemStack cloak = acc.get(com.projectzero.magic.armor.MageArmor.CLOAK_INDEX);
        return new com.projectzero.client.ClientWornGear.Garb(
                mantle.isEmpty() ? -1 : com.projectzero.magic.armor.MageArmor.set(mantle).ordinal(), dye(mantle),
                cloak.isEmpty() ? -1 : com.projectzero.magic.armor.MageArmor.set(cloak).ordinal(), dye(cloak),
                com.projectzero.magic.CircleRank.of(player));
    }

    private static int dye(ItemStack s) {
        net.minecraft.world.item.component.DyedItemColor c = s.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        return c == null ? com.projectzero.magic.armor.MageArmor.set(s).cloth : c.rgb();
    }

    private static @Nullable net.minecraft.resources.ResourceLocation backpackId(Player player) {
        ItemStack backpack = BackpackService.get(player).item();
        return backpack.getItem() instanceof BackpackItem ? BuiltInRegistries.ITEM.getKey(backpack.getItem()) : null;
    }

    public static void clearAll(ServerPlayer player) {
        set(player, new PlayerAccessories());
    }

    public static void openMenu(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInv, p) -> AccessoryMenu.server(containerId, playerInv, player),
                Component.translatable("screen.projectzero.accessories")));
    }

    /** Equips {@code stack} into the first matching empty active slot (or swaps slot 0 of that type). Returns old stack, or null if incompatible. */
    public static @Nullable ItemStack quickEquip(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof AccessoryItem accItem)) return null;
        AccessorySlotType type = accItem.slotType();
        if (type == AccessorySlotType.RELIC) return null;

        PlayerAccessories acc = get(player);
        int firstMatch = -1;
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            if (PlayerAccessories.SLOT_LAYOUT[i] == type) {
                if (firstMatch < 0) firstMatch = i;
                if (acc.get(i).isEmpty()) {
                    acc.set(i, stack.copyWithCount(1));
                    set(player, acc);
                    return ItemStack.EMPTY;
                }
            }
        }
        if (firstMatch >= 0) {
            ItemStack prev = acc.get(firstMatch);
            acc.set(firstMatch, stack.copyWithCount(1));
            set(player, acc);
            return prev;
        }
        return null;
    }

    /** Sum of flat stat points across all equipped active accessories. */
    public static int statBonus(Player player, Stat stat) {
        PlayerAccessories acc = get(player);
        int total = 0;
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            ItemStack s = acc.get(i);
            if (s.isEmpty()) continue;
            AccessoryData data = AccessoryData.get(s);
            if (data != null) {
                total += data.stats().getOrDefault(stat, 0);
            }
        }
        return total;
    }

    /** Sum of a special affix value across all equipped active accessories. */
    public static double affixTotal(Player player, AccessoryData.AffixType type) {
        PlayerAccessories acc = get(player);
        double sum = 0.0;
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            ItemStack s = acc.get(i);
            if (s.isEmpty()) continue;
            AccessoryData data = AccessoryData.get(s);
            if (data != null && data.special().isPresent() && data.special().get().type() == type) {
                sum += data.special().get().value();
            }
        }
        return sum;
    }

    public static double xpBonusMultiplier(ServerPlayer player) {
        return affixTotal(player, AccessoryData.AffixType.XP_BONUS);
    }

    public static double manaRegenBonus(ServerPlayer player) {
        return affixTotal(player, AccessoryData.AffixType.MANA_REGEN);
    }

    public static void copy(Player from, Player to) {
        CompoundTag data = from.getPersistentData().getCompound(DATA_KEY);
        to.getPersistentData().put(DATA_KEY, data.copy());
    }
}
