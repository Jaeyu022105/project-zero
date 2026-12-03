package com.projectzero.association.board;

import com.mojang.serialization.MapCodec;
import com.projectzero.association.PlayerQuests;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wall-mounted Hunter Association bounty board panel (DESIGN-DOCUMENT.md §16c).
 * Panels on one wall join into a single framed cork board via {@code edge_*} properties.
 * Notices are free-pinned in {@link BountyBoardBlockEntity} and rendered by {@code BountyBoardRenderer}.
 */
public class BountyBoardBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<BountyBoardBlock> CODEC = simpleCodec(BountyBoardBlock::new);

    /** Frame rails: true where this panel is the outer edge of a board wall (no board beside it). */
    public static final BooleanProperty EDGE_UP = BooleanProperty.create("edge_up");
    public static final BooleanProperty EDGE_DOWN = BooleanProperty.create("edge_down");
    public static final BooleanProperty EDGE_LEFT = BooleanProperty.create("edge_left");
    public static final BooleanProperty EDGE_RIGHT = BooleanProperty.create("edge_right");

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);
    private record PendingAbandonPin(BlockPos pos, String questId, long expiresTick) {}
    private static final Map<UUID, PendingAbandonPin> PENDING_ABANDON = new ConcurrentHashMap<>();

    public static void clearPendingAbandon(UUID playerId) {
        PENDING_ABANDON.remove(playerId);
    }

    public static void clearAllPendingAbandon() {
        PENDING_ABANDON.clear();
    }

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
                .setValue(EDGE_UP, true)
                .setValue(EDGE_DOWN, true)
                .setValue(EDGE_LEFT, true)
                .setValue(EDGE_RIGHT, true));
    }

    @Override
    public MapCodec<BountyBoardBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EDGE_UP, EDGE_DOWN, EDGE_LEFT, EDGE_RIGHT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clicked = ctx.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : ctx.getHorizontalDirection().getOpposite();
        return withEdges(defaultBlockState().setValue(FACING, facing), ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                  net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return withEdges(state, level, pos);
    }

    /**
     * Boards placed side by side or stacked on the same wall join into one board: the frame is only
     * drawn on the outer edges. Left and right are as seen by someone reading the board.
     */
    public static BlockState withEdges(BlockState state, BlockGetter level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        Direction left = facing.getClockWise();
        return state
                .setValue(EDGE_UP, !joins(state, level.getBlockState(pos.above())))
                .setValue(EDGE_DOWN, !joins(state, level.getBlockState(pos.below())))
                .setValue(EDGE_LEFT, !joins(state, level.getBlockState(pos.relative(left))))
                .setValue(EDGE_RIGHT, !joins(state, level.getBlockState(pos.relative(left.getOpposite()))));
    }

    private static boolean joins(BlockState self, BlockState other) {
        return other.getBlock() == self.getBlock() && other.getValue(FACING) == self.getValue(FACING);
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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.BOUNTY_SLIP.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof BountyBoardBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        be.tryRefill(sl);

        String questId = BountySlipItem.questId(stack);
        if (questId == null || QuestService.byId(questId) == null) {
            return ItemInteractionResult.CONSUME;
        }

        float[] uv = BountyRules.hitToFaceUV(state.getValue(FACING), pos, hit.getLocation());
        if (be.notices().size() >= BountyRules.MAX_NOTICES_PER_PANEL
                || !BountyRules.canPlace(state, be.notices(), uv[0], uv[1])) {
            sp.displayClientMessage(Component.translatable("message.projectzero.bounty_board.no_room")
                    .withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.CONSUME;
        }

        boolean isActiveOwnStamped = BountySlipItem.isStamped(stack)
                && sp.getUUID().toString().equals(BountySlipItem.ownerUuid(stack))
                && questId.equals(PlayerQuests.active(sp));

        if (isActiveOwnStamped) {
            long now = sl.getGameTime();
            PendingAbandonPin prev = PENDING_ABANDON.get(sp.getUUID());
            if (prev == null || now > prev.expiresTick() || !pos.equals(prev.pos()) || !questId.equals(prev.questId())) {
                PENDING_ABANDON.put(sp.getUUID(), new PendingAbandonPin(pos.immutable(), questId, now + BountyRules.ABANDON_CONFIRM_TICKS));
                sp.displayClientMessage(Component.translatable("message.projectzero.bounty_board.pin_abandon_warn")
                        .withStyle(ChatFormatting.YELLOW), true);
                return ItemInteractionResult.CONSUME;
            }
            PENDING_ABANDON.remove(sp.getUUID());
            RandomSource random = sl.getRandom();
            float tilt = (random.nextFloat() * 2.0F - 1.0F) * BountyRules.MAX_TILT_DEG;
            int pin = random.nextInt(BountyRules.PIN_COLOR_COUNT);
            PinnedNotice pinned = new PinnedNotice(questId, uv[0], uv[1], tilt, pin, sp.getGameProfile().getName());
            if (be.pinNotice(sl, state, pinned)) {
                BountyEvents.abandonBounty(sp, Component.translatable("message.projectzero.bounty.abandoned"));
                sl.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.85F, 1.15F);
            }
            return ItemInteractionResult.CONSUME;
        }

        // Unstamped slip, closed/expired stamped slip, or someone else's stamped slip: pin back unstamped.
        RandomSource random = sl.getRandom();
        float tilt = (random.nextFloat() * 2.0F - 1.0F) * BountyRules.MAX_TILT_DEG;
        int pin = random.nextInt(BountyRules.PIN_COLOR_COUNT);
        PinnedNotice pinned = new PinnedNotice(questId, uv[0], uv[1], tilt, pin, sp.getGameProfile().getName());
        if (be.pinNotice(sl, state, pinned)) {
            stack.shrink(1);
            sp.inventoryMenu.broadcastChanges();
            sl.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.85F, 1.15F);
        }
        return ItemInteractionResult.CONSUME;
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

        float[] uv = BountyRules.hitToFaceUV(state.getValue(FACING), pos, hit.getLocation());
        int idx = be.noticeIndexAt(uv[0], uv[1]);
        if (idx < 0) {
            sp.sendSystemMessage(Component.translatable("message.projectzero.bounty_board.empty")
                    .withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        PinnedNotice notice = be.noticeAt(idx);
        QuestTemplate q = notice == null ? null : QuestService.byId(notice.questId());
        if (q == null) return InteractionResult.PASS;

        if (sp.isShiftKeyDown()) {
            sp.sendSystemMessage(Component.literal("[Bounty Notice] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(BountyRules.formatSummary(q)).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" · Min Rank: " + q.minimumRank().name()
                            + " · Reward: " + q.rewardMarks() + " Marks, " + q.rewardXp() + " XP")
                            .withStyle(ChatFormatting.GRAY)));
            return InteractionResult.SUCCESS;
        }

        PinnedNotice taken = be.takeNotice(sl, idx);
        if (taken == null) return InteractionResult.PASS;
        ItemStack slip = BountySlipItem.create(taken.questId());
        if (!sp.getInventory().add(slip)) {
            sp.drop(slip, false);
        }
        sl.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.85F, 1.05F);
        sp.sendSystemMessage(Component.translatable("message.projectzero.bounty_board.took",
                BountyRules.formatSummary(q)).withStyle(ChatFormatting.AQUA));
        return InteractionResult.CONSUME;
    }
}
