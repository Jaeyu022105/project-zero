package com.projectzero.city.transit;

import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModTransit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;

/**
 * The elevator itself (DESIGN-DOCUMENT §37b): where the car is, where it is going, and who has called it. A stop is a
 * height above this block at which the shaft has a door. The server decides; the client runs the same motion from the
 * same start, so the ride stays smooth between updates.
 *
 * <p>Riders are held on the car floor instead of colliding with it: the server holds mobs and items here, and each
 * player's own client holds that player ({@code ElevatorClient}).
 */
public class ElevatorBlockEntity extends BlockEntity {
    /** Blocks per tick, and per tick each tick: a soft start, then up to 8 blocks a second in a tall tower. */
    private static final double TOP_SPEED = 0.4, PULL = 0.012;
    private static final int OPEN_TICKS = 100, SHUT_TICKS = 14, MAX_RISE = 400;

    private enum Phase { SHUT, MOVING, OPEN }

    /** Elevators in the client's loaded chunks. */
    private static final Set<ElevatorBlockEntity> CLIENT_LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    private Phase phase = Phase.SHUT;
    private double y, yOld, speed;
    private int target, wait, lastWay = 1;
    private final TreeSet<Integer> calls = new TreeSet<>();
    private List<Integer> stops = List.of();
    private long stopsAt = Long.MIN_VALUE;
    /** Client: how far the car's own doors are open, 0 to 1. */
    private float doors, doorsOld;

    public ElevatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELEVATOR.get(), pos, state);
    }

    // ------------------------------------------------------------------ shape of the shaft

    public Direction front() {
        return getBlockState().getValue(ElevatorBaseBlock.FACING);
    }

    /** The two by two footprint, from the car floor up. */
    public AABB car() {
        double floor = floorY();
        AABB a = new AABB(worldPosition).minmax(new AABB(ElevatorBaseBlock.partPos(worldPosition, front(), 3)));
        return new AABB(a.minX, floor, a.minZ, a.maxX, floor + 2.75, a.maxZ);
    }

    public double floorY() {
        return worldPosition.getY() + 1 + y;
    }

    public double floorY(float partial) {
        return worldPosition.getY() + 1 + yOld + (y - yOld) * partial;
    }

    public double carSpeed() {
        return y - yOld;
    }

    public float doorsOpen(float partial) {
        return doorsOld + (doors - doorsOld) * partial;
    }

    public boolean moving() {
        return phase == Phase.MOVING;
    }

    public int way() {
        return phase == Phase.MOVING ? Integer.signum(Double.compare(target, y)) : 0;
    }

    public boolean isCalled(int stop) {
        return calls.contains(stop);
    }

    /** Heights with a door, lowest first. Looked up again every two seconds, since players can add floors. */
    public List<Integer> stops() {
        if (level != null && (level.getGameTime() - stopsAt > 40 || stops.isEmpty())) {
            stopsAt = level.getGameTime();
            List<Integer> found = new ArrayList<>();
            for (int s = 0; s < MAX_RISE; s++) {
                BlockPos above = worldPosition.above(s + 1);
                if (!level.getBlockState(above).is(ModTransit.ELEVATOR_SHAFT.get())) break;
                if (isDoor(level, above.relative(front()))) found.add(s);
            }
            stops = found;
        }
        return stops;
    }

    private static boolean isDoor(BlockGetter level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof ElevatorDoorBlock && s.getValue(ElevatorDoorBlock.HALF) == DoubleBlockHalf.LOWER;
    }

    /** Floor name in the Japanese way: ground is 1F, below it B1F. */
    public String label(int stop) {
        int i = stops().indexOf(stop), b = getBlockState().getValue(ElevatorBaseBlock.BASEMENTS);
        if (i < 0) return "-";
        return i < b ? "B" + (b - i) + "F" : (i - b + 1) + "F";
    }

    /** The stop the car is at or passing. */
    public int nearestStop() {
        int best = 0;
        double d = Double.MAX_VALUE;
        for (int s : stops()) {
            if (Math.abs(s - y) < d) {
                d = Math.abs(s - y);
                best = s;
            }
        }
        return best;
    }

    /** The elevator whose shaft passes within three blocks of a spot, at that height. */
    public static @Nullable ElevatorBlockEntity near(BlockGetter level, BlockPos pos) {
        BlockPos shaft = null;
        double best = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, 0, -3), pos.offset(3, 0, 3))) {
            if (p.distSqr(pos) < best && level.getBlockState(p).is(ModTransit.ELEVATOR_SHAFT.get())) {
                best = p.distSqr(pos);
                shaft = p.immutable();
            }
        }
        for (int i = 0; shaft != null && i <= MAX_RISE; i++) {
            BlockPos p = shaft.below(i);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof ElevatorBaseBlock) {
                return level.getBlockEntity(ElevatorBaseBlock.originOf(p, s)) instanceof ElevatorBlockEntity e ? e : null;
            }
            if (!s.is(ModTransit.ELEVATOR_SHAFT.get())) return null;
        }
        return null;
    }

    /** Asks for the car at the door nearest a world height. */
    public boolean callAt(int worldY) {
        for (int s : stops()) {
            if (Math.abs(worldPosition.getY() + 1 + s - worldY) <= 1) return call(s);
        }
        return false;
    }

    /** Server: asks for the car at a stop. */
    public boolean call(int stop) {
        if (level == null || level.isClientSide || !stops().contains(stop)) return false;
        if (phase == Phase.OPEN && stop == target) {
            wait = OPEN_TICKS;
            return true;
        }
        if (!calls.add(stop)) return true;
        if (phase == Phase.MOVING) { // stop on the way if there is still room to brake
            int way = way();
            double ahead = (stop - y) * way, room = speed * speed / (2 * PULL) + 0.5;
            if (ahead > room && ahead < (target - y) * way) target = stop;
        }
        changed();
        return true;
    }

    // ------------------------------------------------------------------ running

    static void serverTick(Level level, BlockPos pos, BlockState state, ElevatorBlockEntity e) {
        e.yOld = e.y;
        switch (e.phase) {
            case MOVING -> {
                if (e.advance()) {
                    e.calls.remove(e.target);
                    e.open();
                }
            }
            case OPEN -> {
                if (e.wait > 0) e.wait--;
                if (e.doorwayBusy()) e.wait = Math.max(e.wait, 20);
                if (e.wait == 0) {
                    e.setDoors(false);
                    e.phase = Phase.SHUT;
                    e.wait = SHUT_TICKS;
                    e.changed();
                }
            }
            case SHUT -> {
                if (e.wait > 0) e.wait--;
                else if (!e.calls.isEmpty()) e.leave();
            }
        }
        e.holdRiders();
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, ElevatorBlockEntity e) {
        CLIENT_LOADED.add(e);
        e.yOld = e.y;
        e.advance();
        e.doorsOld = e.doors;
        e.doors = Math.clamp(e.doors + (e.phase == Phase.OPEN ? 0.09F : -0.09F), 0F, 1F);
    }

    public static Collection<ElevatorBlockEntity> clientLoaded() {
        CLIENT_LOADED.removeIf(BlockEntity::isRemoved);
        return CLIENT_LOADED;
    }

    /** One tick towards the target. True once there. */
    private boolean advance() {
        double left = Math.abs(target - y);
        speed = Math.min(Math.min(speed + PULL, TOP_SPEED), Math.sqrt(2 * PULL * left) + 0.004);
        if (left <= speed) {
            y = target;
            speed = 0;
            return true;
        }
        y += Math.signum(target - y) * speed;
        return false;
    }

    /** Next stop: the nearest call further on the way it was going, else the nearest behind. */
    private void leave() {
        calls.retainAll(stops());
        Integer here = calls.floor((int) Math.floor(y + 0.01)), up = calls.higher((int) Math.floor(y + 0.01));
        if (here == null && up == null) return;
        if (here != null && Math.abs(here - y) < 0.05) {
            calls.remove(here);
            target = here;
            open();
            return;
        }
        target = up == null || here != null && lastWay < 0 ? here : up;
        lastWay = target > y ? 1 : -1;
        phase = Phase.MOVING;
        changed();
    }

    private void open() {
        phase = Phase.OPEN;
        wait = OPEN_TICKS;
        setDoors(true);
        BlockPos at = doorPos(0);
        // Two falling notes, like a station lift.
        level.playSound(null, at, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7F, 1.33F);
        level.playSound(null, at, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.35F, 1.06F);
        changed();
    }

    /** Lower door block of the current stop: 0 in front of this block, 1 beside it. */
    private BlockPos doorPos(int side) {
        BlockPos p = worldPosition.above(target + 1).relative(front());
        return side == 0 ? p : p.relative(front().getClockWise());
    }

    private void setDoors(boolean open) {
        for (int side = 0; side < 2; side++) for (int h = 0; h < 2; h++) {
            BlockPos p = doorPos(side).above(h);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof ElevatorDoorBlock) {
                level.setBlock(p, s.setValue(ElevatorDoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        level.playSound(null, doorPos(0), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.25F, 1.7F);
    }

    private boolean doorwayBusy() {
        AABB way = new AABB(doorPos(0)).minmax(new AABB(doorPos(1).above()));
        return !level.getEntitiesOfClass(LivingEntity.class, way, x -> !x.isSpectator()).isEmpty();
    }

    private void holdRiders() {
        double floor = floorY(), step = carSpeed();
        AABB car = car();
        for (Entity x : level.getEntities((Entity) null, car.expandTowards(0, -1, 0), x -> !x.isPassenger() && !x.isSpectator())) {
            x.resetFallDistance();
            if (x instanceof Player || !holds(x, floor, step)) continue;
            x.setPos(x.getX(), floor, x.getZ());
            x.setDeltaMovement(x.getDeltaMovement().multiply(0.6, 0, 0.6));
            x.setOnGround(true);
        }
    }

    /** Whether the car floor is under someone's feet: standing on it, sunk into it, or left behind as it drops. */
    public boolean holds(Entity x, double floor, double step) {
        AABB car = car();
        if (x.getX() < car.minX || x.getX() > car.maxX || x.getZ() < car.minZ || x.getZ() > car.maxZ) return false;
        double d = x.getY() - floor;
        return d < 0 ? d > -1.2 : d < 0.02 + Math.max(0, -step) && x.getDeltaMovement().y <= 0.01;
    }

    // ------------------------------------------------------------------ saving and sending

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putDouble("y", y);
        tag.putDouble("speed", speed);
        tag.putInt("target", target);
        tag.putInt("wait", wait);
        tag.putByte("phase", (byte) phase.ordinal());
        tag.putIntArray("calls", calls.stream().mapToInt(Integer::intValue).toArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        double at = tag.getDouble("y");
        // The client keeps its own smooth position unless it has drifted well away from the server's.
        if (level == null || !level.isClientSide || Math.abs(at - y) > 1.5) {
            y = yOld = at;
            speed = tag.getDouble("speed");
        }
        target = tag.getInt("target");
        wait = tag.getInt("wait");
        phase = Phase.values()[Math.clamp(tag.getByte("phase"), 0, 2)];
        calls.clear();
        for (int c : tag.getIntArray("calls")) calls.add(c);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        return saveWithoutMetadata(reg);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB; // the car can be far above this block
    }
}
