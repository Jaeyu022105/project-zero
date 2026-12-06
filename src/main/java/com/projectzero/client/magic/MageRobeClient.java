package com.projectzero.client.magic;

import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.magic.armor.MageArmorItem;
import com.projectzero.magic.armor.MageSet;
import com.projectzero.magic.armor.RuneItem;
import com.projectzero.network.CastStatePacket;
import com.projectzero.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of the mage robes (MAGIC-COMBAT-PLAN §10h): the 3D robe model for worn pieces, the
 * item tints (cloth = dye, trim = school colour) and the model layer registration.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MageRobeClient {
    private MageRobeClient() {}

    private static MageRobeModel model;

    static MageRobeModel model() {
        if (model == null) model = new MageRobeModel(Minecraft.getInstance().getEntityModels().bakeLayer(MageRobeModel.LAYER));
        return model;
    }

    /** How much the mana updraft lifts robes: 1 while opening or charging a spell, 0 otherwise. */
    static float updraft(LivingEntity e) {
        ClientCastCache.Cast c = ClientCastCache.get(e.getId());
        if (c == null || c.ending()) return 0F;
        return c.phase == CastStatePacket.PHASE_CHARGING || c.phase == CastStatePacket.PHASE_CHANNEL ? 1F
                : c.phase == CastStatePacket.PHASE_OPENING ? 0.5F : 0F;
    }

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        @Override
        public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            MageRobeModel m = model();
            ForgeHooksClient.copyModelProperties(original, m);
            copyJoint(original.rightArm, m.rightArm);
            copyJoint(original.leftArm, m.leftArm);
            copyJoint(original.rightLeg, m.rightLeg);
            copyJoint(original.leftLeg, m.leftLeg);
            m.prepare(slot, stack);
            float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
            m.swingSkirt(entity, updraft(entity), partial);
            return m;
        }
    };

    /** Elbow and knee bends of the jointed player armor carry over to the robe. */
    private static void copyJoint(ModelPart from, ModelPart to) {
        try {
            MageRobeModel.lower(to).xRot = from.getChild("lower").xRot;
        } catch (java.util.NoSuchElementException e) {
            MageRobeModel.lower(to).xRot = 0F;
        }
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(MageRobeModel.LAYER, MageRobeModel::create);
        event.registerLayerDefinition(MageGarbLayer.LAYER, MageGarbLayer::create);
    }

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            if (tint == 0) {
                DyedItemColor dye = stack.get(DataComponents.DYED_COLOR);
                return 0xFF000000 | (dye == null ? MageArmor.set(stack).cloth : dye.rgb());
            }
            if (tint == 1) return 0xFF000000 | MageArmor.set(stack).trim;
            return -1;
        }, MageArmor.allItems());
        event.register((stack, tint) -> {
            if (tint != 1) return -1;
            MagicElement el = MagicElement.byName(RuneItem.element(stack));
            return 0xFF000000 | MageSet.of(el == null ? MagicElement.ARCANE : el).trim;
        }, ModItems.SCHOOL_RUNE.get(), ModItems.SCHOOL_STITCH.get());
    }

    /** Is any robe piece the entity wears a MageArmorItem? */
    static boolean wearsRobes(LivingEntity e) {
        for (EquipmentSlot s : MageArmor.CORE) if (e.getItemBySlot(s).getItem() instanceof MageArmorItem) return true;
        return false;
    }
}
