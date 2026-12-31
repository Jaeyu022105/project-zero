package com.projectzero.transport;

import com.projectzero.leveling.LevelingService;
import com.projectzero.reach.ReachBlocks;
import com.projectzero.reach.ReachContent;
import com.projectzero.reach.ReachItems;
import com.projectzero.reach.ReachTravel;
import com.projectzero.reach.Realm;
import com.projectzero.reach.folk.ReachFolkEntity;
import com.projectzero.reach.folk.ReachRole;
import com.projectzero.standing.StandingService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What can go wrong on a flight (DESIGN-DOCUMENT §16f, §16h). Somebody gets through the cockpit door, the crew give up their
 * seats, and whoever sits there pulls the plane up and up until it is somewhere no plane goes; or somebody opens the hatch in
 * the cabin wall and steps out. The game never says that either is possible. Everyone aboard goes where the plane goes, so all
 * of them are warned, and whoever takes the second seat can push the nose down again.
 */
public final class Takeover {
    private Takeover() {}

    /** Ticks of steady pulling from the flight's own height to the crossing. */
    private static final int CLIMB = 20 * 55, PULLS = 3, FALL = 70;
    /** From this level on a hunter can throw a crew out of their seats without the right words. */
    private static final int FORCE_LEVEL = 60;
    private static final int COST_ASSOCIATION = 30, COST_TOWNS = 15;
    /** Shares of the climb at which the plane complains. */
    private static final double[] STAGES = {0.2, 0.45, 0.7, 0.88};
    private static final int SEAT_X = 14, SEAT_Y = Airliner.FLOOR + 1;
    private static final BlockPos DOOR = new BlockPos(13, SEAT_Y, 0);

    /** A flight's own part of the story. */
    static final class State {
        boolean doorOpen, crewOut, hatchOpen;
        int pulls, stage;
        long lastPull;
        double height;
        long crossAt = -1;
        final Set<UUID> fallen = new HashSet<>();
        final List<ReachFolkEntity> crew = new ArrayList<>();

        /** The plane is off its course, so it does not land. */
        boolean astray() { return height > 0.03 || crossAt >= 0; }
        /** Lost height of the clouds below, in blocks. */
        double above() { return height * 90; }
    }

    // ------------------------------------------------------------------ the crew

    static void crew(ServerLevel level, BlockPos origin, State s) {
        for (int side = -1; side <= 1; side += 2) {
            ReachFolkEntity e = ReachContent.FOLK.get().create(level);
            if (e == null) continue;
            e.put(side < 0 ? ReachRole.CAPTAIN : ReachRole.FIRST_OFFICER, side < 0 ? 0 : 1, origin.offset(SEAT_X, SEAT_Y, side), -90F, true);
            level.addFreshEntity(e);
            s.crew.add(e);
        }
    }

    static boolean seatTaken(ServerLevel level, BlockPos seat) {
        return !level.getEntitiesOfClass(ReachFolkEntity.class, new net.minecraft.world.phys.AABB(seat).deflate(0.2), ReachFolkEntity::seated).isEmpty();
    }

    public static boolean strongEnough(ServerPlayer p) { return p.isCreative() || LevelingService.get(p).level() >= FORCE_LEVEL; }

    /** Both pilots leave their seats, talked down or thrown out. False if this is not a flight or it has happened already. */
    public static boolean captainYields(ReachFolkEntity who, ServerPlayer p, boolean thrown) {
        FlightRide.Flight f = FlightRide.flightOf(p);
        if (f == null || f.state().crewOut) return false;
        f.state().crewOut = true;
        int i = 0;
        for (ReachFolkEntity e : f.state().crew) e.standAt(f.origin().offset(12, SEAT_Y, i++ == 0 ? -1 : 1), 90F);
        if (thrown) {
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1F, 0.8F);
            StandingService.addStanding(p, StandingService.FACTION_ASSOCIATION, -COST_ASSOCIATION);
            StandingService.addStanding(p, StandingService.FACTION_FRONTIER_TOWNS, -COST_TOWNS);
        }
        return true;
    }

    // ------------------------------------------------------------------ hands on the plane

    public static void onDoor(ServerPlayer p, BlockPos pos) {
        FlightRide.Flight f = FlightRide.flightOf(p);
        if (f == null || f.state().doorOpen) return;
        if (!p.isCreative() && p.getInventory().countItem(ReachItems.COCKPIT_KEY.get()) == 0) {
            p.level().playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8F, 1.1F);
            p.displayClientMessage(Component.translatable("message.projectzero.plane.door"), true);
            return;
        }
        f.state().doorOpen = true;
        ServerLevel l = p.serverLevel();
        for (int y = 0; y < 2; y++) {
            BlockPos at = f.origin().offset(DOOR).above(y);
            BlockState s = l.getBlockState(at);
            if (s.hasProperty(BlockStateProperties.OPEN)) l.setBlock(at, s.setValue(BlockStateProperties.OPEN, true), 2 | 16);
        }
        l.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1F, 0.9F);
        p.displayClientMessage(Component.translatable("message.projectzero.plane.door_open"), true);
    }

    public static void onYoke(ServerPlayer p, BlockPos pos) {
        FlightRide.Flight f = FlightRide.flightOf(p);
        if (f == null || p.getVehicle() != null) return;
        if (!f.state().crewOut) {
            p.displayClientMessage(Component.translatable("message.projectzero.plane.hands_off"), true);
            return;
        }
        JourneyWorld.trySit(p, f.origin().offset(SEAT_X, SEAT_Y, pos.getZ() < f.origin().getZ() ? -1 : 1));
    }

    public static void onHatch(ServerPlayer p, BlockPos pos) {
        FlightRide.Flight f = FlightRide.flightOf(p);
        if (f == null || f.state().hatchOpen) return;
        State s = f.state();
        long now = p.serverLevel().getGameTime();
        if (now - s.lastPull < 14) return;
        s.pulls = now - s.lastPull > 200 ? 1 : s.pulls + 1;
        s.lastPull = now;
        ServerLevel l = p.serverLevel();
        l.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1F, 0.6F + s.pulls * 0.12F);
        if (s.pulls < PULLS) {
            p.displayClientMessage(Component.translatable("message.projectzero.plane.hatch." + s.pulls), true);
            return;
        }
        s.hatchOpen = true;
        for (int x = Airliner.DOOR_X0; x <= Airliner.DOOR_X1; x++) for (int y = SEAT_Y; y <= SEAT_Y + 1; y++) l.setBlock(f.origin().offset(x, y, Airliner.DOOR_Z), Blocks.AIR.defaultBlockState(), 2 | 16);
        l.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8F, 1.6F);
        l.playSound(null, pos, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, 1.6F, 0.6F);
        for (ServerPlayer o : l.players()) if (o.distanceToSqr(p) < 40 * 40) warn(o, "hatch");
    }

    // ------------------------------------------------------------------ in the air

    /** One tick of the flight. True when it is over because the plane went somewhere else. */
    static boolean tick(ServerLevel level, BlockPos origin, State s, long now, List<ServerPlayer> aboard) {
        if (s.crossAt >= 0) {
            if (now < s.crossAt) return false;
            for (ServerPlayer p : aboard) if (!s.fallen.contains(p.getUUID())) ReachTravel.crash(p, Realm.UPPER, FlightRide.takeDest(p));
            return true;
        }
        double pull = 0;
        boolean held = false;
        for (ServerPlayer p : aboard) {
            if (!s.crewOut || !(p.getVehicle() instanceof TrainSeatEntity)) continue;
            BlockPos at = p.getVehicle().blockPosition().subtract(origin);
            if (at.getX() != SEAT_X || Math.abs(at.getZ()) != 1) continue;
            held = true;
            pull += p.zza < 0 ? 1 : p.zza > 0 ? -1 : 0;
            if (now % 5 == 0) p.displayClientMessage(Component.translatable("message.projectzero.plane.controls", (int) (9000 + s.height * 21000))
                    .withStyle(s.height > STAGES[2] ? ChatFormatting.RED : s.height > STAGES[1] ? ChatFormatting.GOLD : ChatFormatting.WHITE), true);
        }
        s.height = Math.max(0, s.height + (pull != 0 ? Math.signum(pull) : held ? -0.15 : -0.5) / CLIMB);
        while (s.stage < STAGES.length && s.height >= STAGES[s.stage]) stage(level, origin, s, aboard);
        if (s.stage > 1 && now % 3 == 0) {
            var r = level.random;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, origin.getX() - 1, origin.getY() + 3, origin.getZ() + (r.nextBoolean() ? 9 : -8), 3, 1.2, 0.4, 0.4, 0.04);
            if (s.stage > 2) level.sendParticles(ParticleTypes.END_ROD, origin.getX() + r.nextInt(40) - 10, origin.getY() + 2 + r.nextInt(16), origin.getZ() + (r.nextBoolean() ? 1 : -1) * (5 + r.nextInt(16)), 4, 4, 2, 2, 0.02);
            if (s.stage > 2 && now % 12 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, origin.getX() + 15.0, origin.getY() + 7.2, origin.getZ() + 0.5, 12, 0.3, 0.3, 1.2, 0.2);
        }
        if (s.stage > 1 && now % (s.stage > 2 ? 25 : 60) == 0) {
            level.playSound(null, origin.offset(4, SEAT_Y, 0), s.stage > 2 ? SoundEvents.WARDEN_TENDRIL_CLICKS : SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1.4F, 0.5F);
            for (ServerPlayer p : aboard) p.playNotifySound(SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.BLOCKS, 0.25F + s.stage * 0.1F, 0.5F);
        }
        if (s.height >= 1) {
            s.crossAt = now + 34;
            for (ServerPlayer p : aboard) {
                FlightRide.fade(p, "?", "");
                p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 1.4F, 0.5F);
            }
        }
        return false;
    }

    /** The plane takes harm that everybody can see, and everybody is told what comes next. */
    private static void stage(ServerLevel level, BlockPos origin, State s, List<ServerPlayer> aboard) {
        s.stage++;
        for (ServerPlayer p : aboard) warn(p, "stage." + s.stage);
        List<BlockPos> breaks = new ArrayList<>();
        Airliner.flying().forEach((at, st) -> {
            if (s.stage == 2 && st.is(Blocks.GLASS) && at.getX() < 10 && at.getX() % 6 == 0) breaks.add(at);
            if (s.stage == 3 && at.getY() == Airliner.FLOOR + 3 && Math.abs(at.getZ()) == 2 && at.getX() < 10 && at.getX() % 5 == 0) breaks.add(at);
            if (s.stage == 4 && (at.getY() == 16 || Math.abs(at.getZ()) == Airliner.HALF_SPAN || at.getY() == 9 && at.getX() % 7 == 3 && Math.abs(at.getZ()) == 1 && at.getX() < 0)) breaks.add(at);
        });
        for (BlockPos at : breaks) {
            BlockPos w = origin.offset(at);
            level.levelEvent(2001, w, net.minecraft.world.level.block.Block.getId(level.getBlockState(w)));
            level.setBlock(w, s.stage == 2 ? Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        level.playSound(null, origin.offset(0, SEAT_Y, 0), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.2F, 0.4F);
    }

    private static void warn(ServerPlayer p, String what) {
        SystemNotices.system(p, NoticeType.WARNING, Component.translatable("notice.projectzero.plane." + what));
    }

    /** Someone has left the plane. True if that is a fall that ends somewhere; false puts them back in the aisle. */
    static boolean outside(ServerPlayer p, BlockPos origin, State s) {
        if (!s.hatchOpen || p.getY() > origin.getY() - 2 && p.distanceToSqr(origin.getCenter()) > 60 * 60) return false;
        p.resetFallDistance();
        double below = origin.getY() - p.getY();
        if (below > 18 && s.fallen.add(p.getUUID())) {
            FlightRide.fade(p, "?", "");
            p.playNotifySound(SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT, 1F, 1.4F);
        }
        if (below > FALL) ReachTravel.crash(p, Realm.UNDER, FlightRide.takeDest(p));
        return true;
    }

    /** For testing: puts the plane at this share of the climb. False if there is no flight. */
    public static boolean lift(ServerPlayer p, double share) {
        FlightRide.Flight f = FlightRide.flightOf(p);
        if (f == null) return false;
        f.state().crewOut = f.state().doorOpen = true;
        f.state().height = share;
        return true;
    }

    // ------------------------------------------------------------------ parts of the model

    /** The parts that only a plane in the air has: a shut cockpit, its controls and the hatch by the front door. */
    static void fit(java.util.Map<BlockPos, BlockState> m) {
        for (int y = 0; y < 2; y++) m.put(DOOR.above(y), ReachBlocks.COCKPIT_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, net.minecraft.core.Direction.EAST)
                .setValue(DoorBlock.HALF, y == 0 ? net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER : net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        for (int x = Airliner.DOOR_X0; x <= Airliner.DOOR_X1; x++) for (int y = SEAT_Y; y <= SEAT_Y + 1; y++) {
            m.put(new BlockPos(x, y, Airliner.DOOR_Z), ReachBlocks.CABIN_HATCH.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.SOUTH));
        }
    }

    static void yokes(java.util.Map<BlockPos, BlockState> m) {
        for (int z = -1; z <= 1; z += 2) m.put(new BlockPos(15, SEAT_Y, z), ReachBlocks.FLIGHT_YOKE.get().defaultBlockState());
    }

}
