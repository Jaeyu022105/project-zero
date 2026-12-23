package com.projectzero.den.block;

import com.projectzero.den.DenEntities;
import com.projectzero.den.DenGates;
import com.projectzero.den.DenRules;
import com.projectzero.den.mob.GiltWardenEntity;
import com.projectzero.den.mob.UrnlingEntity;
import com.projectzero.equipment.EquipmentRules;
import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tomb's treasure on its stand. Taking it is a choice: a piece of equipment and shards of the gate's rank, and
 * every guard in the room gets up. One set down by a player is only a stand.
 */
public class RelicPedestalBlock extends ShapedBlock {
    public static final BooleanProperty TAKEN = BooleanProperty.create("taken");
    private static final VoxelShape WITH_RELIC = Block.box(1.5, 0, 1.5, 14.5, 16, 14.5);

    public RelicPedestalBlock(Properties properties) {
        super(properties, Block.box(1.5, 0, 1.5, 14.5, 8, 14.5));
        registerDefaultState(stateDefinition.any().setValue(TAKEN, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TAKEN); }

    /** With the relic on it the whole cell can be clicked, so that aiming at the relic itself works. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TAKEN) ? super.getShape(state, level, pos, context) : WITH_RELIC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(TAKEN, true); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(TAKEN) || player.isSpectator()) return InteractionResult.PASS;
        if (level instanceof ServerLevel sl) take(sl, pos, state, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void take(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        level.setBlock(pos, state.setValue(TAKEN, true), Block.UPDATE_ALL);
        GateRank rank = DenGates.rankAt(level, pos, GateRank.D);
        var random = level.random;
        give(player, EquipmentRules.rollItem(random, EquipmentRules.randomDroppableSlot(random), EquipmentRules.rollStandardRarity(random, false), rank));
        give(player, new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), 2 + rank.ordinal() + random.nextInt(3)));
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GOLD.value(), SoundSource.BLOCKS, 1.2F, 0.7F);
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 24, 0.3, 0.4, 0.3, 0.03);
        player.displayClientMessage(Component.translatable("message.projectzero.relic.taken").withStyle(ChatFormatting.GOLD), true);
        if (player.getAbilities().instabuild) return;
        AABB room = new AABB(pos).inflate(DenRules.RELIC_WAKE_RANGE, 8, DenRules.RELIC_WAKE_RANGE);
        int woken = 0;
        for (GiltWardenEntity w : level.getEntitiesOfClass(GiltWardenEntity.class, room)) { w.wake(player); woken++; }
        for (UrnlingEntity u : level.getEntitiesOfClass(UrnlingEntity.class, room)) u.wake(player);
        for (; woken < DenRules.RELIC_GUARDS; woken++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 at = Vec3.atBottomCenterOf(pos).add(Math.cos(a) * 4, 0, Math.sin(a) * 4);
            if (!level.noCollision(DenEntities.GILT_WARDEN.get().getSpawnAABB(at.x, at.y, at.z))) at = player.position();
            if (DenGates.release(level, pos, DenEntities.GILT_WARDEN.get(), at, player) instanceof GiltWardenEntity w) w.wake(player);
        }
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
