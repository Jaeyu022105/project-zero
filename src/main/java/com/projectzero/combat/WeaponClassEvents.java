package com.projectzero.combat;

import com.projectzero.ProjectZero;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Applies transient {@link Attributes#ENTITY_INTERACTION_RANGE} reach bonuses for long-reach
 * weapon classes and tracks short server-side draw windows when switching melee classes.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaponClassEvents {
    private WeaponClassEvents() {}

    public static final ResourceLocation REACH_MODIFIER_ID = ProjectZero.id("weapon_class_reach");
    private static final Map<UUID, Long> DRAW_UNTIL = new ConcurrentHashMap<>();

    public static boolean isDrawing(ServerPlayer player) {
        Long until = DRAW_UNTIL.get(player.getUUID());
        if (until == null) return false;
        long now = player.serverLevel().getGameTime();
        if (now >= until) {
            DRAW_UNTIL.remove(player.getUUID(), until);
            return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.MAINHAND) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            applyReachModifier(player);
            double atkSpeed = WeaponFeelRules.attackSpeed(player);
            WeaponClass from = WeaponClassRules.classify(event.getFrom(), atkSpeed);
            WeaponClass to = WeaponClassRules.classify(event.getTo(), atkSpeed);
            if (to != null && to != WeaponClass.FIST && to != from) {
                int drawTicks = WeaponClassRules.drawTicks(to);
                DRAW_UNTIL.put(player.getUUID(), player.serverLevel().getGameTime() + drawTicks);
                PlayerAnim anim = drawTicks <= 4 ? PlayerAnim.DRAW_LIGHT
                        : drawTicks <= 6 ? PlayerAnim.DRAW_MEDIUM : PlayerAnim.DRAW_HEAVY;
                ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                        ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), drawTicks));
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyReachModifier(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DRAW_UNTIL.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyReachModifier(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DRAW_UNTIL.clear();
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
