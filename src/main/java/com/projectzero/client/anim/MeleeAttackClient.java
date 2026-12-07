package com.projectzero.client.anim;

import com.projectzero.ProjectZero;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.network.MeleeAttackPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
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
    private static ItemStack observedWeapon = ItemStack.EMPTY;
    private static int drawUntilTick;
    private static boolean hasObservedWeapon;

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (com.projectzero.client.mount.ClientWyvernInput.isRidingWyvern()) return;
        observeWeapon(player);
        if (isDrawing(player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        if (mc.screen != null || player.isUsingItem()
                || !(findAttackTarget(mc, player) instanceof LivingEntity target)
                || !WeaponFeelRules.isMelee(player.getMainHandItem())
                || player.getMainHandItem().getItem() instanceof com.projectzero.magic.CatalystItem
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

    /**
     * Keep vanilla's exact entity pick first, then allow a small crosshair tolerance
     * for animated swings whose pose makes a narrow mob box easy to miss visually.
     * The server still validates range, life state, dimension and line of sight.
     */
    private static Entity findAttackTarget(Minecraft mc, LocalPlayer player) {
        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) return living;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1F);
        double reach = 3.75D;
        Vec3 end = eye.add(look.scale(reach));
        AABB search = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(0.9D);
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity candidate : mc.level.getEntities(player, search,
                entity -> entity instanceof LivingEntity && entity.isAlive())) {
            if (!player.hasLineOfSight(candidate)) continue;
            var intersection = candidate.getBoundingBox().inflate(0.3D).clip(eye, end);
            if (intersection.isEmpty()) continue;
            double distance = eye.distanceToSqr(intersection.get());
            if (distance < bestDistance) { bestDistance = distance; best = candidate; }
        }
        return best;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (!mc.isPaused()) observeWeapon(player);
        if (!active || mc.isPaused()) return;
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

    private static void observeWeapon(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!hasObservedWeapon) {
            observedWeapon = held.copy();
            hasObservedWeapon = true;
            return;
        }
        if (ItemStack.isSameItemSameComponents(observedWeapon, held)) return;
        WeaponClass from = WeaponClassRules.classifyByItemType(observedWeapon);
        WeaponClass to = WeaponClassRules.classify(held, WeaponFeelRules.attackSpeed(player));
        observedWeapon = held.copy();
        if (to != null && to != WeaponClass.FIST && to != from) {
            drawUntilTick = player.tickCount + WeaponClassRules.drawTicks(to);
        }
    }

    private static boolean isDrawing(LocalPlayer player) {
        return player.tickCount < drawUntilTick;
    }

    public static void resetDrawState() {
        observedWeapon = ItemStack.EMPTY;
        drawUntilTick = 0;
        hasObservedWeapon = false;
    }
}
