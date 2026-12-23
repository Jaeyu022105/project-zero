package com.projectzero.den.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.List;

/** The smith's water. It puts out anyone who jumps in or reaches for it, and it is the one thing Brondt cannot stand near while he glows. */
public class QuenchTroughBlock extends ShapedBlock {
    public QuenchTroughBlock(Properties properties) {
        super(properties, Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(0, 3, 0, 16, 11, 2), Block.box(0, 3, 14, 16, 11, 16), Block.box(0, 3, 2, 2, 11, 14), Block.box(14, 3, 2, 16, 11, 14)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isOnFire()) return InteractionResult.PASS;
        douse(level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.isOnFire()) douse(level, pos, entity);
    }

    private static void douse(Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel sl)) return;
        entity.clearFire();
        steam(sl, pos);
    }

    public static void steam(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 16, 0.3, 0.2, 0.3, 0.04);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.quench_trough").withStyle(ChatFormatting.GRAY));
    }
}
