package com.projectzero.den.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.den.DenRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * An anvil the last heat has not left yet. Held against it, a weapon hits harder for a while; the ringing brings every
 * monster within earshot. It works once, then it is only an anvil. One set down by a player is cold.
 */
public class TemperAnvilBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<TemperAnvilBlock> CODEC = simpleCodec(TemperAnvilBlock::new);
    public static final BooleanProperty HOT = BooleanProperty.create("hot");
    private static final VoxelShape SHAPE = Block.box(2, 0, 1, 14, 15, 15);

    public TemperAnvilBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HOT, false));
    }

    @Override protected MapCodec<TemperAnvilBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HOT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getClockWise()); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        boolean weapon = isWeapon(stack), hot = state.getValue(HOT);
        if (!weapon || !hot) {
            if (!weapon && !stack.isEmpty() && !hot) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            player.displayClientMessage(Component.translatable("message.projectzero.temper." + (hot ? "empty" : "cold")).withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level instanceof ServerLevel sl) temper(sl, pos, state, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean isWeapon(ItemStack stack) {
        double[] sum = {0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> { if (attribute.is(Attributes.ATTACK_DAMAGE)) sum[0] += modifier.amount(); });
        return sum[0] > 0;
    }

    private static void temper(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        level.setBlock(pos, state.setValue(HOT, false), Block.UPDATE_ALL);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, DenRules.TEMPER_TICKS, DenRules.TEMPER_LEVEL));
        player.displayClientMessage(Component.translatable("message.projectzero.temper.done").withStyle(ChatFormatting.GOLD), true);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.4F, 0.8F);
        level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 14, 0.2, 0.1, 0.2, 0);
        if (player.getAbilities().instabuild) return;
        for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(DenRules.TEMPER_NOISE_RANGE, 6, DenRules.TEMPER_NOISE_RANGE), m -> m instanceof Enemy && m.getTarget() == null)) m.setTarget(player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.temper_anvil").withStyle(ChatFormatting.GRAY));
    }
}
