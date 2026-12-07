package com.projectzero.magic.legendary;

import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Stormspire (our own legendary design): a staff of caged lightning. Right-click throws chain lightning
 * that leaps between up to six foes. Sneak + right-click calls the spire's bolt: a beam of lightning that
 * gouges the ground along its line.
 */
public class StormspireItem extends Item {
    public StormspireItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer p) {
            if (p.isShiftKeyDown()) {
                Vec3 from = p.getEyePosition().add(0, -0.2, 0);
                double reach = com.projectzero.magic.MagicRules.LEGENDARY_BEAM_REACH;
                Vec3 to = from.add(Legendary.aim(p, reach).subtract(from).normalize().scale(reach));
                Legendary.beam(p, from, to, 1.0, 18, MagicElement.STORM, 0xBFD4FF, false, 1.2);
                p.serverLevel().playSound(null, to.x, to.y, to.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.0F, 1.2F);
            }
            if (!p.isShiftKeyDown()) {
                chain(p);
                p.getCooldowns().addCooldown(this, 24);
            }
        }
        if (player.isShiftKeyDown()) {
            // Keep holding: the bolt stays as a beam and swells (cooldown when you let go).
            player.startUsingItem(hand);
            player.swing(hand);
            return InteractionResultHolder.consume(stack);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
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
            int held = getUseDuration(stack, entity) - remaining;
            Legendary.holdBeam(p, held, 1.0, 18 * 0.25, MagicElement.STORM, 0xBFD4FF);
            if (held % 25 == 0 && held > 0) {
                Vec3 at = com.projectzero.magic.ElementBlast.farAim(p, com.projectzero.magic.MagicRules.aimRange());
                p.serverLevel().playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.0F, 0.6F);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (entity instanceof Player pl) pl.getCooldowns().addCooldown(this, 120 + (getUseDuration(stack, entity) - remaining) / 2);
    }

    private static void chain(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(0.8)).add(0, -0.3, 0);
        Set<Integer> hit = new HashSet<>();
        LivingEntity cur = null;
        double reach = 18;
        for (int jump = 0; jump < 6; jump++) {
            LivingEntity next = nearest(p, from, reach, hit, jump == 0 ? p.getLookAngle() : null);
            if (next == null) break;
            Vec3 to = next.position().add(0, next.getBbHeight() * 0.6, 0);
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_ARC, from.x, from.y, from.z, to.x, to.y, to.z,
                    0.12F, MagicElement.STORM.edge, 8, 0));
            MagicDamage.hit(p, next, 10.0 - jump, 4, MagicElement.STORM, null, jump == 0 ? HitJuice.Weight.HEAVY : HitJuice.Weight.LIGHT);
            hit.add(next.getId());
            from = to;
            cur = next;
            reach = 9;
        }
        level.playSound(null, p.getX(), p.getY() + 1, p.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.0F,
                cur == null ? 1.8F : 1.3F);
    }

    private static LivingEntity nearest(ServerPlayer p, Vec3 from, double reach, Set<Integer> skip, Vec3 cone) {
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        List<LivingEntity> all = Legendary.around(p, from, reach);
        for (LivingEntity e : all) {
            if (skip.contains(e.getId()) || !(e instanceof Enemy || e instanceof Player)) continue;
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(from);
            if (cone != null && to.normalize().dot(cone) < 0.8) continue;
            double d = to.lengthSqr();
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.stormspire.tip").withStyle(ChatFormatting.BLUE));
    }
}
