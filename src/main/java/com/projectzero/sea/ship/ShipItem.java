package com.projectzero.sea.ship;

import com.projectzero.registry.ModEntities;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** Launches a ship onto water; sneak and click the empty ship to take it back. */
public class ShipItem extends Item {
    public final ShipKind kind;

    public ShipItem(ShipKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) return InteractionResultHolder.pass(stack);
        ShipEntity ship = (kind == ShipKind.FAERING ? ModEntities.FAERING : ModEntities.LONGSHIP).get().create(level);
        if (ship == null) return InteractionResultHolder.fail(stack);
        // a long hull is launched away from whoever stands on the shore, side on, so that it doesn't start inside the land
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot()), at = hit.getLocation().add(look.scale(kind.beam * 0.5));
        SeaService.Sea sea = SeaService.of(level);
        double top = sea != null && sea.here(at.x, at.z) ? sea.surface(at.x, at.z) : hit.getBlockPos().getY() + 0.9;
        float yaw = kind == ShipKind.FAERING ? player.getYRot() : player.getYRot() + 90;
        ship.moveTo(at.x, top - kind.draft, at.z, yaw, 0);
        if (!fits(level, ship)) {
            if (level.isClientSide()) player.displayClientMessage(Component.translatable("message.projectzero.ship.no_room"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(ship);
            level.playSound(null, at.x, top, at.z, SoundEvents.PLAYER_SPLASH, SoundSource.NEUTRAL, 0.8F, 0.7F);
            stack.consume(1, player);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private boolean fits(Level level, ShipEntity ship) {
        if (!level.noCollision(ship)) return false;
        for (double z = -kind.length * 0.48; z <= kind.length * 0.48; z += 1) {
            for (int side = -1; side <= 1; side += 2) {
                var p = net.minecraft.core.BlockPos.containing(ship.world(side * ship.halfWidth(z), kind.draft + 0.2, z));
                if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
            }
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.ship.seats", kind.seats.length).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.projectzero.ship.helm").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(com.projectzero.client.sea.ship.ShipItemRenderer.EXTENSIONS);
    }
}
