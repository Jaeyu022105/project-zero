package com.projectzero.shrine.item;

import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.shrine.ShrineRules;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillFx;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A relic of a fallen Veilkeeper. Its use throws six wings of light out in front of the one who holds it (DESIGN-DOCUMENT §28b). */
public class UnclaimedBladeItem extends SwordItem {
    public UnclaimedBladeItem() {
        super(Tiers.NETHERITE, new Properties().fireResistant().rarity(Rarity.EPIC).attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8, -3.0F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer p && level instanceof ServerLevel sl) {
            double mana = SkillService.get(p).rawMana();
            if (!p.isCreative() && mana < ShrineRules.WINGS_MANA) {
                p.displayClientMessage(Component.translatable("message.projectzero.unclaimed_blade.no_mana", ShrineRules.WINGS_MANA).withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!p.isCreative()) SkillService.setMana(p, mana - ShrineRules.WINGS_MANA);
            wings(sl, p);
            p.getCooldowns().addCooldown(this, ShrineRules.WINGS_COOLDOWN);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void wings(ServerLevel level, ServerPlayer p) {
        Vec3 from = p.position().add(0, 1.1, 0), f = p.getLookAngle().multiply(1, 0, 1).normalize();
        level.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 1.2F, 0.8F);
        level.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.2F, 1.4F);
        Set<Integer> hit = new HashSet<>();
        for (int step = 1; step <= 5; step++) {
            int s = step;
            SkillFx.later(step * 2, () -> {
                if (!p.isAlive() || p.level() != level) return;
                for (int w = 0; w < 6; w++) {
                    Vec3 at = from.add(f.yRot((float) Math.toRadians((w - 2.5) * 17)).scale(s * 1.8));
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0.1, 0, 0);
                    level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 4, 0.3, 0.3, 0.3, 0.05);
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.3))) {
                        if (MagicDamage.canHit(p, e) && hit.add(e.getId())) MagicDamage.hit(p, e, ShrineRules.WINGS_DAMAGE, ShrineRules.WINGS_POISE, MagicElement.SUN, null, HitJuice.Weight.HEAVY);
                    }
                }
            });
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable("tooltip.projectzero.unclaimed_blade").withStyle(ChatFormatting.GOLD));
        out.add(Component.translatable("tooltip.projectzero.unclaimed_blade.use", ShrineRules.WINGS_MANA).withStyle(ChatFormatting.AQUA));
    }
}
