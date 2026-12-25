package com.projectzero.transport.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * One piece of what a train's crew works with (DESIGN-DOCUMENT §16f). FACING is the way the driver looks, COL counts
 * from the driver's left. City train: ROW 0 the desk, 1 the door switch on the side wall, 2 the switches over the
 * windscreen. Steam engine: ROW 0..2 the boiler's end from the floor up. ON is the second position of the levers.
 *
 * <p>The use key works them: the horn sounds and things click, move and light up, but nothing here drives the train.
 * Models: tools/textures/train_cabs.py.
 */
public class TrainControlsBlock extends HorizontalDirectionalBlock {
    public enum Control {
        HORN, WHISTLE, LEVER, STOP, BUTTONS, RADIO, SWITCHES, DOORS, FIRE_DOOR, REVERSER, VALVE, GAUGE;

        /** What the action bar says while someone looks at it, and after they used it. */
        public Component line() {
            return Component.translatable("notice.projectzero.train.cab." + name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.AQUA);
        }
    }

    public static final MapCodec<TrainControlsBlock> CODEC = simpleCodec(p -> new TrainControlsBlock(p, false));
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, 2), ROW = IntegerProperty.create("row", 0, 2);
    public static final BooleanProperty ON = BooleanProperty.create("on");

    /** Ticks before the same player can sound a horn or whistle again. */
    private static final int HORN_REST = 30;
    private static final Map<Level, Map<UUID, Long>> HORNS = new WeakHashMap<>();

    private static final Map<Direction, VoxelShape> DESK = shapes(new double[][]{{0, 0, 0, 16, 13, 6}, {0, 11, 0, 16, 14, 12.6}, {0, 13, 0, 16, 22, 4.5}}),
            SWITCH = shapes(new double[][]{{9, 0, 0, 15, 13, 4}}),
            OVERHEAD = shapes(new double[][]{{0, 8.5, 0, 16, 16, 6}}),
            BACKHEAD = shapes(new double[][]{{0, 0, 0, 16, 16, 22}}),
            LOOKOUT = shapes(new double[][]{{0, 0, 0, 16, 16, 16}, {11, 0, 16, 14, 7, 23}});

    private static Map<Direction, VoxelShape> shapes(double[][] boxes) {
        Map<Direction, VoxelShape> out = new EnumMap<>(Direction.class);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape s = Shapes.empty();
            for (double[] b : boxes) s = Shapes.or(s, TrainPartBlock.rotated(b, d));
            out.put(d, s.optimize());
        }
        return out;
    }

    private final boolean steam;

    public TrainControlsBlock(Properties properties, boolean steam) {
        super(properties);
        this.steam = steam;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COL, 0).setValue(ROW, 0).setValue(ON, false));
    }

    @Override
    public MapCodec<TrainControlsBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COL, ROW, ON);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction look = ctx.getHorizontalDirection();
        return TrainGrid.join(ctx.getLevel(), ctx.getClickedPos(), defaultBlockState().setValue(FACING, look), look.getCounterClockWise(), COL, ROW);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction f = state.getValue(FACING);
        int row = state.getValue(ROW);
        if (steam) return (row == 2 && state.getValue(COL) == 0 ? LOOKOUT : BACKHEAD).get(f);
        return (row == 0 ? DESK : row == 1 ? SWITCH : OVERHEAD).get(f);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (steam) return Shapes.block();       // what stands out from the boiler does not push anyone about
        return state.getValue(ROW) == 0 ? DESK.get(state.getValue(FACING)) : Shapes.empty();
    }

    // ------------------------------------------------------------------ working them

    /** What is at a point of this piece: {@code hit} is where the piece was hit, from its lower north-west corner. */
    public Control control(BlockState state, Vec3 hit) {
        Direction f = state.getValue(FACING);
        // turned back to a driver who looks north: x from the left, z toward the driver
        double x = switch (f) {
            case EAST -> hit.z;
            case SOUTH -> 1 - hit.x;
            case WEST -> 1 - hit.z;
            default -> hit.x;
        };
        double z = switch (f) {
            case EAST -> 1 - hit.x;
            case SOUTH -> 1 - hit.z;
            case WEST -> hit.x;
            default -> hit.z;
        };
        int col = state.getValue(COL), row = state.getValue(ROW);
        if (steam) {
            if (row == 2) return col == 0 ? Control.WHISTLE : col == 1 && hit.y < 0.2 ? Control.VALVE : Control.GAUGE;
            if (row == 1) return col == 1 ? hit.y > 0.62 ? Control.LEVER : Control.GAUGE : col == 0 && hit.y < 0.45 ? Control.LEVER
                    : hit.y < 0.4 ? Control.VALVE : Control.GAUGE;
            return col == 0 ? Control.REVERSER : col == 1 ? Control.FIRE_DOOR : Control.VALVE;
        }
        if (row == 1) return Control.DOORS;
        if (row == 2) return Control.SWITCHES;
        if (col == 0) {
            if (hit.y < 0.65) return Control.HORN;                          // the pedal
            if (x > 0.7 && hit.y < 0.95) return z > 0.53 ? Control.STOP : Control.HORN;
            return Control.LEVER;
        }
        return col == 1 ? x > 0.62 ? Control.RADIO : Control.BUTTONS : Control.SWITCHES;
    }

    /** Sounds and steam of one use, at a point in the world (the train may be standing or running). */
    public static void work(ServerLevel level, Vec3 at, Control c, boolean on, ServerPlayer by) {
        switch (c) {
            case HORN, WHISTLE -> {
                Map<UUID, Long> last = HORNS.computeIfAbsent(level, k -> new java.util.HashMap<>());
                long now = level.getGameTime();
                if (now - last.getOrDefault(by.getUUID(), -1000L) < HORN_REST) return;
                last.put(by.getUUID(), now);
                soundHorn(level, at, c == Control.WHISTLE);
            }
            case LEVER -> play(level, at, SoundEvents.LEVER_CLICK, 0.6F, on ? 0.75F : 0.6F);
            case REVERSER -> play(level, at, SoundEvents.CHAIN_PLACE, 0.6F, 0.7F);
            case STOP -> {
                play(level, at, SoundEvents.STONE_BUTTON_CLICK_ON, 0.7F, 0.7F);
                play(level, at, SoundEvents.FIRE_EXTINGUISH, 0.35F, 1.5F);
            }
            case BUTTONS -> play(level, at, SoundEvents.NOTE_BLOCK_BIT.value(), 0.35F, on ? 1.8F : 1.5F);
            case RADIO -> play(level, at, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.6F, on ? 1.4F : 1.0F);
            case SWITCHES -> play(level, at, SoundEvents.STONE_BUTTON_CLICK_ON, 0.5F, on ? 1.5F : 1.3F);
            case DOORS -> {
                play(level, at, SoundEvents.NOTE_BLOCK_BELL.value(), 0.6F, 1.6F);
                play(level, at, SoundEvents.STONE_BUTTON_CLICK_ON, 0.6F, 1.0F);
            }
            case FIRE_DOOR -> {
                play(level, at, on ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, 0.7F, 0.7F);
                if (on) play(level, at, SoundEvents.FIRE_AMBIENT, 1.0F, 0.8F);
            }
            case VALVE -> {
                play(level, at, SoundEvents.FIRE_EXTINGUISH, 0.4F, 1.3F);
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.3, at.z, 5, 0.12, 0.1, 0.12, 0.01);
            }
            case GAUGE -> play(level, at, SoundEvents.GLASS_HIT, 0.5F, 1.6F);
        }
    }

    /** A train's own voice, heard well beyond the platform: a two-tone horn, or a steam whistle. */
    public static void soundHorn(ServerLevel level, Vec3 at, boolean steam) {
        level.playSound(null, at.x, at.y, at.z, (steam ? ModSounds.TRAIN_WHISTLE : ModSounds.TRAIN_HORN).get(), SoundSource.BLOCKS,
                3.0F, 0.98F + level.random.nextFloat() * 0.04F);
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            Control c = control(state, hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ()));
            boolean on = !state.getValue(ON);
            // the horn springs back by itself, the rest stays as it is put
            if (c != Control.HORN && c != Control.GAUGE) level.setBlock(pos, state.setValue(ON, on), 3);
            if (c == Control.WHISTLE) level.scheduleTick(pos, this, HORN_REST);
            work(sl, hit.getLocation(), c, on, sp);
            sp.displayClientMessage(c.line(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The cord goes back up. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (state.getValue(ON)) level.setBlock(pos, state.setValue(ON, false), 3);
    }
}
