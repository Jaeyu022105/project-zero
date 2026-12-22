package com.projectzero.combat.forged;

import com.projectzero.registry.ModMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Weapons forged from the parts of monsters that fight with that kind of weapon (DESIGN-DOCUMENT.md §18a).
 * {@code tierDamage} is the part a rank adds (iron is 2, wyvern bone and diamond 3); {@code baseDamage} and
 * {@code speed} are those of the plain iron weapon of the class, so only rank and trait set them apart.
 */
public enum ForgedWeapon {
    GNAWTOOTH(2.5F, 420, 1, -1.0F, Rarity.UNCOMMON, () -> ModMaterials.GNAWER_TOOTH.get()),
    TUSKBREAKER(2.5F, 520, 7, -3.4F, Rarity.UNCOMMON, () -> ModMaterials.RAMPAGER_TUSK.get()),
    LINEHOLDER(3.0F, 760, 3, -2.6F, Rarity.UNCOMMON, () -> ModMaterials.HOBGOBLIN_SPEARHEAD.get()),
    OATHKEEPER(3.0F, 820, 3, -2.4F, Rarity.UNCOMMON, () -> ModMaterials.SWORN_BLADE_SHARD.get()),
    RIMEFANG(3.0F, 780, 2, -1.6F, Rarity.UNCOMMON, () -> ModMaterials.RIME_SHARD.get()),
    RAVAGERS_CLEAVER(3.5F, 1180, 7, -3.3F, Rarity.RARE, () -> ModMaterials.ORC_TUSK.get()),
    MIREREAP(3.5F, 1180, 5, -2.9F, Rarity.RARE, () -> ModMaterials.HYDRA_FANG.get()),
    DUSKVEIL(4.0F, 1560, 3, -2.2F, Rarity.EPIC, () -> ModMaterials.DUSK_EDGE.get());

    public final String id = name().toLowerCase(Locale.ROOT);
    public final float tierDamage;
    public final int durability;
    public final int baseDamage;
    public final float speed;
    public final Rarity rarity;
    private final Supplier<Item> signaturePart;

    ForgedWeapon(float tierDamage, int durability, int baseDamage, float speed, Rarity rarity, Supplier<Item> signaturePart) {
        this.tierDamage = tierDamage;
        this.durability = durability;
        this.baseDamage = baseDamage;
        this.speed = speed;
        this.rarity = rarity;
        this.signaturePart = signaturePart;
    }

    /** The monster part this weapon is made of, which also repairs it. */
    public Item signaturePart() {
        return signaturePart.get();
    }

    public String nameKey() {
        return "item.projectzero." + id;
    }

    public String traitKey() {
        return "tooltip.projectzero.forged." + id;
    }

    /** The weapon a monster part is for, or null when it has none. */
    public static @Nullable ForgedWeapon forPart(Item part) {
        for (ForgedWeapon w : values()) {
            if (w.signaturePart() == part) return w;
        }
        return null;
    }
}
