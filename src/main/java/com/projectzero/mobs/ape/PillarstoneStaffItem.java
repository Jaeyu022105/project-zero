package com.projectzero.mobs.ape;

import com.projectzero.combat.PoiseService;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Pillarstone Staff (Houzhan's trophy polearm, tagged {@code #projectzero:weapon_class/spear}).
 * Right-click performs a lengthened heavy thrust reaching 6.5 blocks (§22c).
 *
 * <p>TODO(claude-art): replace placeholder 16x16 segmented stone staff texture.
 */
public class PillarstoneStaffItem extends SwordItem {
    public PillarstoneStaffItem() {
        super(Tiers.DIAMOND, new Properties().attributes(
                SwordItem.createAttributes(Tiers.DIAMOND, 4, -2.6F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ServerLevel sLevel = sp.serverLevel();
            Vec3 look = sp.getLookAngle();
            Vec3 fwd = new Vec3(look.x, 0.0, look.z);
            fwd = fwd.lengthSqr() > 1.0E-4 ? fwd.normalize() : new Vec3(0.0, 0.0, 1.0);

            double reach = ApeRules.PILLARSTONE_HEAVY_REACH;
            float dmg = (float) Math.max(7.0, sp.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.25);
            AABB box = sp.getBoundingBox().inflate(reach + 0.5, 1.5, reach + 0.5);
            List<LivingEntity> targets = sLevel.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != sp && e.isAlive() && !e.isSpectator());

            for (LivingEntity t : targets) {
                Vec3 to = t.position().subtract(sp.position()).multiply(1.0, 0.0, 1.0);
                double d = to.length();
                if (d > reach + t.getBbWidth() * 0.5) continue;
                if (d > 0.25 && fwd.dot(to.normalize()) < 0.72) continue;
                if (t.hurt(sLevel.damageSources().playerAttack(sp), dmg)) {
                    PoiseService.damagePoise(t, 14.0, sp);
                    t.knockback(0.55, sp.getX() - t.getX(), sp.getZ() - t.getZ());
                }
            }

            sLevel.playSound(null, sp.getX(), sp.getY() + 1.0, sp.getZ(),
                    SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.9F, 0.75F);
            for (double step = 1.5; step <= reach; step += 1.0) {
                sLevel.sendParticles(ParticleTypes.CLOUD,
                        sp.getX() + fwd.x * step, sp.getY() + 1.0, sp.getZ() + fwd.z * step,
                        2, 0.12, 0.12, 0.12, 0.02);
            }
            sp.getCooldowns().addCooldown(this, ApeRules.PILLARSTONE_HEAVY_COOLDOWN);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable("tooltip.projectzero.pillarstone_staff").withStyle(ChatFormatting.AQUA));
    }
}
