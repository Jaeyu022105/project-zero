package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Applies transient {@link Attributes#ENTITY_INTERACTION_RANGE} reach bonuses for long-reach
 * weapon classes (spears, scythes, whips, greatswords, staffs) on main-hand changes.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaponClassEvents {
    private WeaponClassEvents() {}

    public static final ResourceLocation REACH_MODIFIER_ID = ProjectZero.id("weapon_class_reach");

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.MAINHAND) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            applyReachModifier(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyReachModifier(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyReachModifier(player);
        }
    }

    public static void applyReachModifier(ServerPlayer player) {
        AttributeInstance inst = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (inst == null) return;
        inst.removeModifier(REACH_MODIFIER_ID);
        WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
        if (wc == null) return;
        double bonus = WeaponClassRules.reachBonus(wc);
        if (bonus > 0.0) {
            inst.addTransientModifier(new AttributeModifier(
                    REACH_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
