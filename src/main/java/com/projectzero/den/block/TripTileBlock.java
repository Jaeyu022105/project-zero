package com.projectzero.den.block;

import com.projectzero.den.DenRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** A loose slab. A player's step on it fires every dart wall nearby; it settles again after a moment. */
public class TripTileBlock extends Block {
    public TripTileBlock(Properties properties) { super(properties); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel sl && entity instanceof Player p && !p.isSpectator() && !p.isSteppingCarefully()) trip(sl, pos);
    }

    /** Fires the dart walls around the slab, unless it is still settling. */
    public void trip(ServerLevel level, BlockPos pos) {
        if (level.getBlockTicks().hasScheduledTick(pos, this)) return;
        level.scheduleTick(pos, this, DenRules.TRIP_RESET_TICKS);
        level.playSound(null, pos, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, SoundSource.BLOCKS, 1.2F, 0.6F);
        int r = DenRules.TRIP_RANGE;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-r, 0, -r), pos.offset(r, 4, r))) {
            BlockState s = level.getBlockState(at);
            if (s.getBlock() instanceof DartWallBlock wall) wall.fire(level, at.immutable(), s);
        }
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}   // only marks the end of the pause

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.trip_tile").withStyle(ChatFormatting.GRAY));
    }
}
