package com.projectzero.client.anim;

import com.projectzero.ProjectZero;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.network.MeleeAttackPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.concurrent.atomic.AtomicInteger;

/** Local anticipation clock; only its strike-frame packet can produce the server hit. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MeleeAttackClient {
    private MeleeAttackClient() {}
    private static final AtomicInteger SEQUENCES = new AtomicInteger();
    private static ItemStack weapon = ItemStack.EMPTY;
    private static int targetId = -1, sequence, age, windup, hurtAtStart, combo, selectedSlot;
    private static boolean active;

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || player.isUsingItem()
                || !(mc.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !WeaponFeelRules.isMelee(player.getMainHandItem())
                || player.getAttackStrengthScale(0F) < 0.9F || active) return;

        weapon = player.getMainHandItem().copy();
        targetId = target.getId();
        windup = WeaponFeelRules.strikeTicks(weapon, WeaponFeelRules.attackSpeed(player));
        sequence = SEQUENCES.incrementAndGet();
        combo = MoveState.of(player).nextSwing(player.tickCount, weapon.isEmpty());
        selectedSlot = player.getInventory().selected;
        age = 0;
        hurtAtStart = player.hurtTime;
        active = true;
        int animation = WeaponFeelRules.animation(weapon, combo, WeaponFeelRules.attackSpeed(player)).ordinal();
        int duration = Math.max(windup + 3, Math.round(windup / 0.42F));
        ClientSkillVisuals.add(player.getId(), ClientSkillVisuals.Kind.ANIM.ordinal(), animation, duration);
        ModNetwork.sendToServer(new MeleeAttackPacket(false, false, targetId, sequence, combo));
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!active || player == null || mc.isPaused()) return;
        if (selectedSlot != player.getInventory().selected
                || !ItemStack.isSameItemSameComponents(weapon, player.getMainHandItem())
                || player.hurtTime > hurtAtStart || player.isDeadOrDying() || mc.level == null) {
            ModNetwork.sendToServer(new MeleeAttackPacket(false, true, targetId, sequence, combo));
            ClientSkillVisuals.remove(player.getId(), ClientSkillVisuals.Kind.ANIM);
            clear();
            return;
        }
        if (++age >= windup) {
            ModNetwork.sendToServer(new MeleeAttackPacket(true, false, targetId, sequence, combo));
            clear();
        }
    }

    public static boolean isWeaponAnimation(ClientSkillVisuals.Visual visual) {
        if (visual == null || visual.kind != ClientSkillVisuals.Kind.ANIM) return false;
        PlayerAnim anim = PlayerAnim.byId(visual.rgb);
        return anim.ordinal() >= PlayerAnim.WEAPON_FIST.ordinal()
                && anim.ordinal() <= PlayerAnim.WEAPON_HEAVY.ordinal();
    }

    private static void clear() {
        active = false;
        weapon = ItemStack.EMPTY;
        targetId = -1;
    }
}
