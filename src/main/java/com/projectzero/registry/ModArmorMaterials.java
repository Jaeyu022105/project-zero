package com.projectzero.registry;

import com.projectzero.ProjectZero;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.List;

/** Armor materials. Mage cloth: Light weight, little armor, dyeable cloth with a school-trim overlay. */
public final class ModArmorMaterials {
    private ModArmorMaterials() {}

    public static final DeferredRegister<ArmorMaterial> MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, ProjectZero.MOD_ID);

    public static final RegistryObject<ArmorMaterial> MAGE_CLOTH = MATERIALS.register("mage_cloth",
            () -> new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.BOOTS, 1);
                m.put(ArmorItem.Type.LEGGINGS, 2);
                m.put(ArmorItem.Type.CHESTPLATE, 3);
                m.put(ArmorItem.Type.HELMET, 1);
                m.put(ArmorItem.Type.BODY, 3);
            }), 18, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.WHITE_WOOL),
                    List.of(new ArmorMaterial.Layer(ProjectZero.id("mage_cloth"), "", true),
                            new ArmorMaterial.Layer(ProjectZero.id("mage_cloth"), "_overlay", false)),
                    0.0F, 0.0F));

    /** Wyvernhide armor material: light-to-medium protection crafted from wyvern hide & scales (§23f). TODO(claude-art). */
    public static final RegistryObject<ArmorMaterial> WYVERNHIDE = MATERIALS.register("wyvernhide",
            () -> new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.BOOTS, 2);
                m.put(ArmorItem.Type.LEGGINGS, 5);
                m.put(ArmorItem.Type.CHESTPLATE, 6);
                m.put(ArmorItem.Type.HELMET, 2);
                m.put(ArmorItem.Type.BODY, 6);
            }), 14, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(ModMaterials.WYVERN_HIDE.get()),
                    List.of(new ArmorMaterial.Layer(ProjectZero.id("wyvernhide"))),
                    1.0F, 0.05F));
}
