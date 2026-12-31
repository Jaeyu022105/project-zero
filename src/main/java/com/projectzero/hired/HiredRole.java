package com.projectzero.hired;

import com.projectzero.registry.ModItems;
import net.minecraft.world.item.ItemStack;

/** What a hired hunter does in a fight. */
public enum HiredRole {
    TANK("tank", 90, 2.2, 0.27),
    STRIKER("striker", 55, 3.6, 0.33),
    HEALER("healer", 45, 1.6, 0.29),
    MAGE("mage", 40, 4.4, 0.28);

    public final String id;
    /** At E rank; both grow with the rank as a gate monster's do. */
    public final double health, damage;
    public final double speed;

    HiredRole(String id, double health, double damage, double speed) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
    }

    ItemStack weapon() {
        return new ItemStack(switch (this) {
            case TANK -> net.minecraft.world.item.Items.IRON_SWORD;
            case STRIKER -> ModItems.IRON_DAGGER.get();
            case HEALER -> ModItems.TRAINING_STAFF.get();
            case MAGE -> ModItems.APPRENTICE_STAFF.get();
        });
    }

    ItemStack other() {
        return switch (this) {
            case TANK -> new ItemStack(ModItems.KITE_SHIELD.get());
            case STRIKER -> new ItemStack(ModItems.IRON_DAGGER.get());
            default -> ItemStack.EMPTY;
        };
    }

    public static HiredRole byOrdinal(int i) { return values()[Math.floorMod(i, values().length)]; }
}
