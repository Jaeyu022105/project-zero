package com.projectzero.client.armor;

import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client side of the 3D Wyvernhide armour: model layers and the worn-model hook (like the mage robes). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WyvernhideArmorClient {
    private WyvernhideArmorClient() {}

    private static WyvernhideArmorModel outer, inner;

    private static WyvernhideArmorModel model(boolean innerLayer) {
        var models = Minecraft.getInstance().getEntityModels();
        if (innerLayer) {
            if (inner == null) inner = new WyvernhideArmorModel(models.bakeLayer(WyvernhideArmorModel.INNER));
            return inner;
        }
        if (outer == null) outer = new WyvernhideArmorModel(models.bakeLayer(WyvernhideArmorModel.OUTER));
        return outer;
    }

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        @Override
        public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            WyvernhideArmorModel m = model(slot == EquipmentSlot.LEGS);
            ForgeHooksClient.copyModelProperties(original, m);
            copyJoint(original.rightArm, m.rightArm);
            copyJoint(original.leftArm, m.leftArm);
            copyJoint(original.rightLeg, m.rightLeg);
            copyJoint(original.leftLeg, m.leftLeg);
            m.prepare(slot);
            return m;
        }
    };

    /** Elbow and knee bends of the jointed player armour carry over; other wearers stay straight. */
    private static void copyJoint(ModelPart from, ModelPart to) {
        ModelPart lower = to.getChild("lower");
        try {
            lower.xRot = from.getChild("lower").xRot;
        } catch (java.util.NoSuchElementException e) {
            lower.xRot = 0F;
        }
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WyvernhideArmorModel.OUTER, () -> WyvernhideArmorModel.create(false));
        event.registerLayerDefinition(WyvernhideArmorModel.INNER, () -> WyvernhideArmorModel.create(true));
    }
}
