package com.projectzero.magic.legendary;

import com.projectzero.magic.DreadSounds;

import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicScheduler;
import com.projectzero.magic.SpellProjectileEntity;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Volley Crown (our own legendary design): a circlet that conjures a firing line of crossbows floating
 * in a fan behind you. They aim where you look and loose three volleys, then fade.
 */
public class VolleyCrownItem extends Item {
    /** Index of the crossbow in the weapon projectile renderer's list. */
    public static final int CROSSBOW_MODEL = 1000;

    public VolleyCrownItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer p) {
            ServerLevel sl = p.serverLevel();
            double yaw = Math.toRadians(p.getYRot());
            Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
            List<SpellProjectileEntity> guns = new ArrayList<>();
            int n = 8;
            for (int k = 0; k < n; k++) {
                double side = (k - (n - 1) / 2.0) / ((n - 1) / 2.0);
                Vec3 at = p.getEyePosition().add(fwd.scale(-0.8 - 0.5 * Math.abs(side))).add(right.scale(side * 2.6))
                        .add(0, 0.4 + 0.9 * (1 - side * side), 0);
                SpellProjectileEntity gun = SpellProjectileEntity.create(sl, p, MagicElement.ARCANE, 0.9F, 0F, 0F, 0, 80)
                        .kind(SpellProjectileEntity.KIND_WEAPON).model(CROSSBOW_MODEL).hold(true);
                gun.setPos(at);
                gun.setYRot((float) Math.toDegrees(Math.atan2(fwd.x, fwd.z)));
                sl.addFreshEntity(gun);
                guns.add(gun);
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_CONJURE, at.x, at.y, at.z,
                        fwd.x, 0, fwd.z, 0.5F, MagicElement.ARCANE.edge, 14, MagicElement.ARCANE.ordinal() | (3 << 4) | (p.getId() << 8)));
            }
            for (int v = 0; v < 3; v++) {
                MagicScheduler.later(8 + v * 12, () -> volley(p, guns));
            }
            MagicScheduler.later(8 + 3 * 12 + 4, () -> guns.forEach(net.minecraft.world.entity.Entity::discard));
            DreadSounds.spell(sl, p.getX(), p.getY() + 1, p.getZ(), SoundEvents.CROSSBOW_LOADING_END.value(), 1.2F, 0.8F);
            p.getCooldowns().addCooldown(this, 140);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void volley(ServerPlayer p, List<SpellProjectileEntity> guns) {
        if (!p.isAlive()) return;
        ServerLevel sl = p.serverLevel();
        Vec3 target = Legendary.aim(p, 64);
        for (SpellProjectileEntity gun : guns) {
            if (!gun.isAlive() || gun.level() != sl) continue;
            Vec3 dir = target.subtract(gun.position()).normalize();
            float yRot = (float) Math.toDegrees(Math.atan2(dir.x, dir.z)), xRot = (float) Math.toDegrees(Math.asin(dir.y));
            gun.setYRot(yRot);
            gun.yRotO = yRot;
            gun.setXRot(xRot);
            gun.xRotO = xRot;
            Arrow arrow = new Arrow(sl, gun.getX(), gun.getY(), gun.getZ(), new ItemStack(net.minecraft.world.item.Items.ARROW), null);
            arrow.setOwner(p);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(5.0);
            arrow.shoot(dir.x, dir.y, dir.z, 3.6F, 0.6F);
            arrow.setCritArrow(true);
            sl.addFreshEntity(arrow);
        }
        DreadSounds.spell(sl, p.getX(), p.getY() + 1, p.getZ(), SoundEvents.CROSSBOW_SHOOT, 1.4F, 0.9F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.volley_crown.tip").withStyle(ChatFormatting.AQUA));
    }
}
