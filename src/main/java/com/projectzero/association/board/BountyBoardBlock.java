package com.projectzero.association.board;

import com.mojang.serialization.MapCodec;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Wall-mounted Hunter Association bounty board with four paper notice slots (DESIGN-DOCUMENT.md §16c).
 * Right-click pulls a notice off as an unstamped {@link BountySlipItem}; sneak + right-click reads it.
 * Art and models: tools/textures/association_board.py (frame, cork, four notice multiparts with pins).
 */
public class BountyBoardBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<BountyBoardBlock> CODEC = simpleCodec(BountyBoardBlock::new);

    public static final BooleanProperty NOTICE_0 = BooleanProperty.create("notice_0");
    public static final BooleanProperty NOTICE_1 = BooleanProperty.create("notice_1");
    public static final BooleanProperty NOTICE_2 = BooleanProperty.create("notice_2");
    public static final BooleanProperty NOTICE_3 = BooleanProperty.create("notice_3");

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // Thin 2-pixel board mounted against the opposite wall (facing = front outward direction).
        SHAPES.put(Direction.NORTH, Block.box(0, 0, 14, 16, 16, 16));
        SHAPES.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 2));
        SHAPES.put(Direction.WEST, Block.box(14, 0, 0, 16, 16, 16));
        SHAPES.put(Direction.EAST, Block.box(0, 0, 0, 2, 16, 16));
    }

    public BountyBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(NOTICE_0, true)
                .setValue(NOTICE_1, true)
                .setValue(NOTICE_2, true)
                .setValue(NOTICE_3, true));
    }

    @Override
    public MapCodec<BountyBoardBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, NOTICE_0, NOTICE_1, NOTICE_2, NOTICE_3);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clicked = ctx.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.getOrDefault(state.getValue(FACING), SHAPES.get(Direction.NORTH));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BountyBoardBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return type == ModBlockEntities.BOUNTY_BOARD.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<BountyBoardBlockEntity>) BountyBoardBlockEntity::serverTick
                : null;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof BountyBoardBlockEntity be)) {
            return InteractionResult.PASS;
        }
        be.tryRefill(sl);

        int slot = slotFromHit(state.getValue(FACING), pos, hit.getLocation());
        String questId = be.slotQuestId(slot);
        if (questId.isEmpty()) {
            sp.sendSystemMessage(Component.translatable("message.projectzero.bounty_board.taken")
                    .withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        QuestTemplate q = QuestService.byId(questId);
        if (q == null) return InteractionResult.PASS;

        if (sp.isShiftKeyDown()) {
            sp.sendSystemMessage(Component.literal("[Bounty Notice] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(BountyRules.formatSummary(q)).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" · Min Rank: " + q.minimumRank().name()
                            + " · Reward: " + q.rewardMarks() + " Marks, " + q.rewardXp() + " XP")
                            .withStyle(ChatFormatting.GRAY)));
            return InteractionResult.SUCCESS;
        }

        String taken = be.takeSlot(sl, slot);
        if (taken == null) return InteractionResult.PASS;
        ItemStack slip = BountySlipItem.create(taken);
        if (!sp.getInventory().add(slip)) {
            sp.drop(slip, false);
        }
        sl.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.85F, 1.05F);
        sp.sendSystemMessage(Component.translatable("message.projectzero.bounty_board.took",
                BountyRules.formatSummary(q)).withStyle(ChatFormatting.AQUA));
        return InteractionResult.CONSUME;
    }

    /** Maps a click on the board's front face to slot 0 (TL), 1 (TR), 2 (BL), or 3 (BR). */
    public static int slotFromHit(Direction facing, BlockPos pos, Vec3 hitLoc) {
        double rx = hitLoc.x - pos.getX();
        double ry = hitLoc.y - pos.getY();
        double rz = hitLoc.z - pos.getZ();
        double u = switch (facing) {
            case NORTH -> 1.0 - rx;
            case SOUTH -> rx;
            case EAST -> 1.0 - rz;
            case WEST -> rz;
            default -> rx;
        };
        int col = u < 0.5 ? 0 : 1;
        int row = ry >= 0.5 ? 0 : 1;
        return row * 2 + col;
    }
}
