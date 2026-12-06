package com.projectzero.magic.armor;

import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicRules;
import com.projectzero.registry.ModArmorMaterials;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/**
 * A core mage robe piece (hat, robe top, skirt, boots; MAGIC-COMBAT-PLAN §10h). One item per slot:
 * the set, tier, stitches and woven spell live on the stack, so converting a piece keeps everything.
 * Drawn with our own 3D model ({@code MageRobeModel}); the cloth dyes like leather and the trim keeps
 * the school colour.
 */
public class MageArmorItem extends ArmorItem {
    public MageArmorItem(Type type) {
        super(ModArmorMaterials.MAGE_CLOTH.getHolder().orElseThrow(), type, new Properties()
                .durability(type.getDurability(14))
                .component(DataComponents.DYED_COLOR, new DyedItemColor(MageSet.APPRENTICE.cloth, false)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        MageArmor.tooltip(stack, lines);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        ItemAttributeModifiers base = getDefaultAttributeModifiers();
        if (!MageArmor.battlemage(stack)) return base;
        // Battlemage: plates over the robe, Medium weight (ArmorWeightRules), more armor and toughness.
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(getEquipmentSlot());
        ResourceLocation id = ProjectZero.id("battlemage." + getType().getName());
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, getDefense() + MagicRules.BATTLEMAGE_ARMOR,
                        AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, MagicRules.BATTLEMAGE_TOUGHNESS,
                        AttributeModifier.Operation.ADD_VALUE), group)
                .build();
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean inner) {
        return texture(stack, layer.dyeable());
    }

    /** Cloth (greyscale, dyed) or the set's trim overlay, both on the 128x64 robe sheet. */
    public static ResourceLocation texture(ItemStack stack, boolean cloth) {
        MageSet set = MageArmor.set(stack);
        return cloth ? ProjectZero.id("textures/models/armor/mage_cloth.png")
                : ProjectZero.id("textures/models/armor/mage_trim_" + set.id() + ".png");
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.projectzero.client.magic.MageRobeClient.EXTENSIONS);
    }
}
