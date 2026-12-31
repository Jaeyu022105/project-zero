package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.transport.block.TrainPartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The empty world a flight between two continents plays in ({@link FlightRide}), and the drawn blocks that glide past
 * in it. Trains rode here too until every ride ran along the real line (2026-12-24); its id keeps their name.
 */
final class JourneyWorld {
    private JourneyWorld() {}

    static final ResourceKey<Level> JOURNEY = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(ProjectZero.MOD_ID, "rail_journey"));

    static boolean isJourney(Level level) {
        return level.dimension() == JOURNEY;
    }

    /** Right-clicking a seat aboard the plane sits you back down. */
    static boolean trySit(ServerPlayer player, BlockPos pos) {
        if (player.level().dimension() != JOURNEY || player.getVehicle() != null) return false;
        BlockState st = player.level().getBlockState(pos);
        boolean seatBlock = st.getBlock() instanceof StairBlock
                || (st.getBlock() instanceof TrainPartBlock tp && tp.kind() == TrainPartBlock.Kind.SEAT);
        if (!seatBlock || !player.level().getBlockState(pos.above()).isAir()) return false;
        if (TrainPersonEntity.seatTaken(player.level(), pos) || Takeover.seatTaken(player.serverLevel(), pos)) return false;
        float yaw = st.hasProperty(TrainPartBlock.FACING) ? st.getValue(TrainPartBlock.FACING).toYRot() : player.getYRot();
        if (st.getBlock() instanceof StairBlock) yaw = st.getValue(StairBlock.FACING).getOpposite().toYRot();
        TrainSeatEntity e = TrainSeatEntity.createAt(player.level(), pos, yaw, "", 1);
        player.level().addFreshEntity(e);
        player.startRiding(e, true);
        return true;
    }

    /** Someone who comes back in the journey world with no flight to go on with is brought home. */
    static void onLogin(ServerPlayer player) {
        if (!isJourney(player.level()) || FlightRide.onLogin(player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel to = server.overworld();
        BlockPos p = to.getSharedSpawnPos();
        player.teleportTo(to, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, player.getYRot(), player.getXRot());
    }

    /** A block display standing at (ax, ay, az) and drawn {@code tx, ty, tz} away from there; not added to the level yet. */
    static Display.BlockDisplay display(ServerLevel level, double ax, double ay, double az, BlockState st,
                                        float tx, float ty, float tz, float sx, float sy, float sz) {
        Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(level);
        d.moveTo(ax, ay, az, 0.0F, 0.0F);
        CompoundTag tag = d.saveWithoutId(new CompoundTag());
        tag.put("block_state", NbtUtils.writeBlockState(st));
        tag.put("transformation", transformation(tx, ty, tz, sx, sy, sz));
        tag.putInt("interpolation_duration", 0);
        tag.putFloat("view_range", 4.0F);
        d.load(tag);
        return d;
    }

    private static CompoundTag transformation(float tx, float ty, float tz, float sx, float sy, float sz) {
        CompoundTag t = new CompoundTag();
        t.put("left_rotation", floats(0, 0, 0, 1));
        t.put("right_rotation", floats(0, 0, 0, 1));
        t.put("translation", floats(tx, ty, tz));
        t.put("scale", floats(sx, sy, sz));
        return t;
    }

    private static ListTag floats(float... v) {
        ListTag l = new ListTag();
        for (float f : v) l.add(FloatTag.valueOf(f));
        return l;
    }

    /** Sends a display to a new place relative to its anchor, moved smoothly by the client over {@code dur} ticks. */
    static void glide(Display.BlockDisplay d, float tx, float ty, float tz, float sx, float sy, float sz, int dur) {
        CompoundTag tag = d.saveWithoutId(new CompoundTag());
        tag.put("transformation", transformation(tx, ty, tz, sx, sy, sz));
        tag.putInt("interpolation_duration", dur);
        tag.putInt("start_interpolation", 0);
        d.load(tag);
    }
}
