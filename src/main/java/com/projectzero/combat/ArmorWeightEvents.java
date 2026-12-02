package com.projectzero.combat;

import com.projectzero.ProjectZero;
import com.projectzero.network.MeleeAttackPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Applies transient movement-speed and knockback-resistance modifiers from {@link ArmorWeightRules}
 * and cancels pending melee wind-ups when incoming damage exceeds {@link PoiseRules#playerPoise}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArmorWeightEvents {
    private ArmorWeightEvents() {}

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!event.getSlot().isArmor()) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            applyModifiers(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyModifiers(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyModifiers(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        if (event.getAmount() <= 0.0F) return;
        double poiseThreshold = PoiseRules.playerPoise(player);
        if (event.getAmount() > poiseThreshold) {
            MeleeAttackPacket.interruptWindup(player);
        }
    }

    public static void applyModifiers(ServerPlayer player) {
        ArmorWeight weight = ArmorWeightRules.overall(player);
        ArmorWeightRules.Stats st = ArmorWeightRules.stats(weight);

        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ArmorWeightRules.SPEED_MODIFIER_ID);
            if (Math.abs(st.moveSpeedMult()) > 1.0E-5) {
                speed.addTransientModifier(new AttributeModifier(
                        ArmorWeightRules.SPEED_MODIFIER_ID, st.moveSpeedMult(),
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }

        AttributeInstance kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null) {
            kbRes.removeModifier(ArmorWeightRules.KB_RES_MODIFIER_ID);
            if (st.knockbackResistance() > 0.0) {
                kbRes.addTransientModifier(new AttributeModifier(
                        ArmorWeightRules.KB_RES_MODIFIER_ID, st.knockbackResistance(),
                        AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }
}
