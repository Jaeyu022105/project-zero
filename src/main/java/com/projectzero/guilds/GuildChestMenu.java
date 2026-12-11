package com.projectzero.guilds;

import com.projectzero.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Dynamic 3-to-6 row container menu for the shared Guild Chest (§23d).
 */
public class GuildChestMenu extends AbstractContainerMenu {
    private final Container container;
    private final int rows;

    public GuildChestMenu(int containerId, Inventory playerInv, FriendlyByteBuf extra) {
        this(containerId, playerInv, new SimpleContainer(clampRows(extra.readVarInt()) * 9), -1);
    }

    public GuildChestMenu(int containerId, Inventory playerInv, Container container, int rows) {
        super(ModMenus.GUILD_CHEST.get(), containerId);
        this.container = container;
        this.rows = rows > 0 ? clampRows(rows) : clampRows(container.getContainerSize() / 9);
        int slotCount = this.rows * 9;

        for (int row = 0; row < this.rows; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(container, col + row * 9, 8 + col * 18, 18 + row * 18));
            }
        }
        int invTop = 18 + this.rows * 18 + 14;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, invTop + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, invTop + 58));
        }
        container.startOpen(playerInv.player);
    }

    private static int clampRows(int rows) {
        return Math.max(GuildRules.BASE_CHEST_ROWS, Math.min(GuildRules.MAX_CHEST_ROWS, rows));
    }

    public int rows() {
        return rows;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            int vaultSlots = rows * 9;
            if (index < vaultSlots) {
                if (!this.moveItemStackTo(stack, vaultSlots, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, vaultSlots, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }

    /** Server-side live view over {@link GuildData#vault()} capped to the guild's unlocked rows. */
    public static final class GuildVaultContainer implements Container {
        private final GuildData guild;
        private final GuildSavedData saved;
        private final int slotCount;

        public GuildVaultContainer(GuildData guild, GuildSavedData saved, int rows) {
            this.guild = guild;
            this.saved = saved;
            this.slotCount = clampRows(rows) * 9;
        }

        @Override public int getContainerSize() { return slotCount; }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < slotCount; i++) {
                if (!guild.vault().get(i).isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot >= 0 && slot < slotCount ? guild.vault().get(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (slot < 0 || slot >= slotCount) return ItemStack.EMPTY;
            ItemStack cur = guild.vault().get(slot);
            if (cur.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            ItemStack split = cur.split(amount);
            if (!split.isEmpty()) setChanged();
            return split;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (slot < 0 || slot >= slotCount) return ItemStack.EMPTY;
            ItemStack prev = guild.vault().get(slot);
            guild.vault().set(slot, ItemStack.EMPTY);
            return prev;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot < 0 || slot >= slotCount) return;
            guild.vault().set(slot, stack);
            if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
            setChanged();
        }

        @Override public void setChanged() { saved.setDirty(); }

        @Override
        public boolean stillValid(Player player) {
            return guild.hasPermission(player.getUUID(), GuildPermission.USE_BANK);
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < slotCount; i++) guild.vault().set(i, ItemStack.EMPTY);
            setChanged();
        }
    }
}
