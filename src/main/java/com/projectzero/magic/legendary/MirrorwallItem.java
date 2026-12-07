package com.projectzero.magic.legendary;

import com.projectzero.magic.DreadSounds;

import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Mirrorwall (our own legendary design): a polished shield. Every block throws a shockwave that knocks
 * nearby foes away, and a blocked projectile flies back at whoever shot it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class MirrorwallItem extends ShieldItem {
    public MirrorwallItem() {
        super(new Properties().durability(2400).fireResistant().rarity(Rarity.EPIC));
    }

    @SubscribeEvent
    public static void onBlock(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(p.getUseItem().getItem() instanceof MirrorwallItem)) return;
        Entity direct = event.getDamageSource().getDirectEntity();
        if (direct instanceof Projectile proj) {
            Entity shooter = proj.getOwner();
            Vec3 back = shooter != null ? shooter.position().add(0, shooter.getBbHeight() * 0.5, 0).subtract(proj.position()).normalize()
                    : proj.getDeltaMovement().scale(-1).normalize();
            double speed = Math.max(1.6, proj.getDeltaMovement().length());
            // Vanilla deflects a blocked projectile after this event; send it back on the next tick.
            com.projectzero.magic.MagicScheduler.later(1, () -> {
                if (!proj.isAlive()) return;
                proj.setOwner(p);
                proj.setDeltaMovement(back.scale(speed));
                proj.hurtMarked = true;
            });
        }
        if (p.getCooldowns().isOnCooldown(p.getUseItem().getItem())) return;
        p.getCooldowns().addCooldown(p.getUseItem().getItem(), 30);
        Vec3 c = p.position();
        for (LivingEntity e : Legendary.around(p, c, 5.5)) {
            Vec3 d = e.position().subtract(c).multiply(1, 0, 1);
            d = d.lengthSqr() < 1.0E-3 ? p.getLookAngle() : d.normalize();
            e.push(d.x * 1.6, 0.45, d.z * 1.6);
            e.hurtMarked = true;
            MagicDamage.hit(p, e, 4.0, 10, MagicElement.ARCANE, null, HitJuice.Weight.HEAVY);
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, c.x, c.y + 0.6, c.z, 0, 0, 0,
                6.0F, 0xDDEEFF, 12, 60));
        DreadSounds.spell(p.serverLevel(), c.x, c.y + 1, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5F, 1.4F);
        DreadSounds.spell(p.serverLevel(), c.x, c.y + 1, c.z, SoundEvents.SHIELD_BLOCK, 1.0F, 0.7F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.mirrorwall.tip").withStyle(ChatFormatting.AQUA));
    }
}
