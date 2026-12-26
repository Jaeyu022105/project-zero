package com.projectzero.combat.sound;

import com.projectzero.ProjectZero;
import com.projectzero.combat.ShieldKind;
import com.projectzero.combat.ShieldRules;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a blow met, as far as the ear can tell. Creatures are sorted by the entity type tags
 * {@code #projectzero:sounds_like/<surface>}; anything in none of them is plain flesh.
 */
public enum Surface {
    FLESH, HIDE, SCALE, CHITIN, BONE, PLATE, MAIL, STONE, WOOD, SLIME, CRYSTAL, SPIRIT, SOFT, SHIELD, IRON_SHIELD, WEAPON;

    public final String id = name().toLowerCase(java.util.Locale.ROOT);
    private final TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id("sounds_like/" + id));

    /** Where blows land on an armoured body, out of 100. A bare spot sounds like the body under it. */
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
    private static final int[] SLOT_CHANCE = {55, 22, 15, 8};

    /** The body or the piece of armour a blow finds on {@code target}. */
    public static Surface of(LivingEntity target, RandomSource random) {
        ItemStack worn = target.getItemBySlot(EquipmentSlot.BODY);
        if (worn.isEmpty()) {
            int roll = random.nextInt(100), i = 0;
            while (roll >= SLOT_CHANCE[i]) roll -= SLOT_CHANCE[i++];
            worn = target.getItemBySlot(SLOTS[i]);
        }
        Surface armour = ofArmour(worn);
        return armour != null ? armour : ofBody(target);
    }

    public static Surface ofBody(LivingEntity target) {
        EntityType<?> type = target.getType();
        for (Surface s : values()) if (type.is(s.tag)) return s;
        if (type.is(EntityTypeTags.SKELETONS)) return BONE;
        if (type.is(EntityTypeTags.ARTHROPOD)) return CHITIN;
        return FLESH;
    }

    private static Surface ofArmour(ItemStack worn) {
        if (!(worn.getItem() instanceof ArmorItem armour)) return null;
        String material = armour.getMaterial().unwrapKey().map(k -> k.location().getPath()).orElse("");
        if (material.contains("leather") || material.contains("cloth")) return HIDE;
        if (material.contains("chain")) return MAIL;
        if (material.contains("hide") || material.contains("turtle") || material.contains("armadillo")) return SCALE;
        return PLATE;
    }

    /** What {@code guard} holds between itself and the blow: its shield, or the weapon it guards with. */
    public static Surface ofGuard(LivingEntity guard) {
        ItemStack off = guard.getOffhandItem(), main = guard.getMainHandItem();
        ItemStack held = guard.isUsingItem() && guard.getUseItem().getItem() instanceof ShieldItem ? guard.getUseItem()
                : off.getItem() instanceof ShieldItem ? off : main;
        ShieldKind kind = ShieldRules.kindOf(held);
        if (kind != null) return kind == ShieldKind.ROUND ? SHIELD : IRON_SHIELD;
        WeaponClass wc = WeaponClassRules.classifyByItemType(held);
        return wc == WeaponClass.STAFF || wc == WeaponClass.WAND || Strike.isWooden(held) ? WOOD : WEAPON;
    }

    public static Surface ofBlock(BlockState state, SoundType sound) {
        if (sound == SoundType.METAL || sound == SoundType.COPPER || sound == SoundType.ANVIL || sound == SoundType.CHAIN
                || sound == SoundType.NETHERITE_BLOCK || sound == SoundType.LANTERN || sound == SoundType.HEAVY_CORE) return PLATE;
        if (sound == SoundType.GLASS || sound == SoundType.AMETHYST || sound == SoundType.AMETHYST_CLUSTER) return CRYSTAL;
        if (sound == SoundType.SLIME_BLOCK || sound == SoundType.HONEY_BLOCK) return SLIME;
        if (sound == SoundType.BONE_BLOCK) return BONE;
        if (sound == SoundType.WOOL || state.is(BlockTags.LEAVES)) return SOFT;
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) return WOOD;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || sound == SoundType.STONE || sound == SoundType.DEEPSLATE) return STONE;
        return SOFT;
    }
}
