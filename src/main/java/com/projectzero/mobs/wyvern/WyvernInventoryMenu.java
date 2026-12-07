package com.projectzero.mobs.wyvern;

import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Tiny wyvern inventory menu: one active saddle slot plus a reserved wyvern armor slot (TODO)
 * above the player's inventory (DESIGN-DOCUMENT.md §23f).
 */
public final class WyvernInventoryMenu extends AbstractContainerMenu {
    public static final int SADDLE_SLOT = 0;
    public static final int ARMOR_SLOT_TODO = 1;
    private static final int WYVERN_SLOT_COUNT = 2;

    private final @Nullable YoungWyvernEntity wyvern;
    private final Container container;

    /** Client constructor; reads the wyvern's entity id from the server buffer. */
    public WyvernInventoryMenu(int containerId, Inventory playerInv, FriendlyByteBuf data) {
        this(containerId, playerInv, resolveClientWyvern(playerInv, data.readVarInt()));
    }

    public WyvernInventoryMenu(int containerId, Inventory playerInv, @Nullable YoungWyvernEntity wyvern) {
        super(ModMenus.WYVERN_INVENTORY.get(), containerId);
        this.wyvern = wyvern;
        this.container = wyvern != null ? wyvern.mountInventory() : new SimpleContainer(WYVERN_SLOT_COUNT);

        // Slot 0: Saddle slot (accepts only Wyvern Saddle).
        this.addSlot(new Slot(this.container, SADDLE_SLOT, 44, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.WYVERN_SADDLE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 1: Reserved future Wyvern Armor slot (TODO: unlock when wyvern armor ships).
        this.addSlot(new Slot(this.container, ARMOR_SLOT_TODO, 116, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player main inventory (27 slots).
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 72 + row * 18));
            }
        }
        // Player hotbar (9 slots).
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 130));
        }
    }

    private static @Nullable YoungWyvernEntity resolveClientWyvern(Inventory playerInv, int entityId) {
        Entity e = playerInv.player.level().getEntity(entityId);
        return e instanceof YoungWyvernEntity w ? w : null;
    }

    public @Nullable YoungWyvernEntity wyvern() {
        return wyvern;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < WYVERN_SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, WYVERN_SLOT_COUNT, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (stack.is(ModItems.WYVERN_SADDLE.get())) {
                if (!this.moveItemStackTo(stack, SADDLE_SLOT, SADDLE_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        if (wyvern == null || !wyvern.isAlive() || !wyvern.isOwnedBy(player)) return false;
        return player.distanceToSqr(wyvern) < 64.0 || player.getVehicle() == wyvern;
    }
}
