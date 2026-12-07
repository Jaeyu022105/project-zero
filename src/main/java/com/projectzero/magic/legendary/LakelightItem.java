package com.projectzero.magic.legendary;

import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.skills.HitJuice;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Lakelight, the holy sword of the mana lake (our own legendary design). Every hit sends a sweeping
 * crescent of light through the foes in front of you; undead take double. Right-click: Lakelight
 * Surge, a wide beam of light that cuts a trench and burns through everything on its line.
 */
public class LakelightItem extends SwordItem {
    public LakelightItem() {
        super(Tiers.NETHERITE, new Properties().fireResistant().rarity(Rarity.EPIC)
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.4F)));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer p) {
            ServerLevel level = p.serverLevel();
            if (target.getType().is(EntityTypeTags.UNDEAD)) {
                MagicDamage.hit(p, target, 6.0, 4, MagicElement.SUN, null, HitJuice.Weight.HEAVY);
            }
            // The crescent: everything else in a wide arc ahead.
            Vec3 fwd = p.getLookAngle().multiply(1, 0, 1).normalize();
            for (LivingEntity e : Legendary.around(p, p.position(), 5.0)) {
                if (e == target) continue;
                Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1);
                if (to.lengthSqr() < 1.0E-3 || fwd.dot(to.normalize()) < 0.35) continue;
                double d = e.getType().is(EntityTypeTags.UNDEAD) ? 10.0 : 5.0;
                MagicDamage.hit(p, e, d, 3, MagicElement.SUN, null, HitJuice.Weight.LIGHT);
            }
            Vec3 c = p.getEyePosition().add(fwd.scale(2.2)).add(0, -0.5, 0);
            Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
            for (int i = -6; i <= 6; i++) {
                Vec3 at = c.add(side.scale(i * 0.4)).add(fwd.scale(-Math.abs(i) * 0.12));
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.01);
            }
            level.playSound(null, p.getX(), p.getY() + 1, p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.4F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer p) {
            Vec3 from = p.getEyePosition().add(0, -0.3, 0);
            Vec3 to = Legendary.aim(p, com.projectzero.magic.MagicRules.LEGENDARY_BEAM_REACH);
            Vec3 dir = to.subtract(from).normalize();
            to = from.add(dir.scale(com.projectzero.magic.MagicRules.LEGENDARY_BEAM_REACH));
            Legendary.beam(p, from, to, 1.4, 22, MagicElement.SUN, 0xFFF2B0, true, 1.6);
            p.serverLevel().playSound(null, p.getX(), p.getY() + 1, p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.6F);
            p.serverLevel().playSound(null, p.getX(), p.getY() + 1, p.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0F, 1.8F);
            p.push(-dir.x * 0.4, 0.05, -dir.z * 0.4);
            p.hurtMarked = true;
        }
        // Keep holding: the surge stays and swells (cooldown when you let go).
        player.startUsingItem(hand);
        player.swing(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
        return net.minecraft.world.item.UseAnim.BOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (entity instanceof ServerPlayer p) {
            Legendary.holdBeam(p, getUseDuration(stack, entity) - remaining, 1.4, 22 * 0.25, MagicElement.SUN, 0xFFF2B0);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (entity instanceof Player pl) pl.getCooldowns().addCooldown(this, 160 + (getUseDuration(stack, entity) - remaining) / 2);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.lakelight.tip").withStyle(ChatFormatting.GOLD));
    }
}
