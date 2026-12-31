package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.registry.ModBlocks;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * A flight between two continents (DESIGN-DOCUMENT §36d). Like the old train ride it plays in the
 * {@code projectzero:rail_journey} dimension: the passengers fade out of the parked plane and into the same seat of the
 * same {@link Airliner} high over a cloud deck. The plane stands still and the clouds move. They may walk the cabin and
 * the cockpit. Meanwhile the far airport generates; when it is ready the screen fades again and they sit in the same
 * seat on the other continent.
 */
final class FlightRide {
    private FlightRide() {}

    /** Flights fly in their own strip of the journey dimension, far from the trains. */
    private static final int SLOT_SPACING = 4096, FLIGHT_Z = 100_000, BASE_Y = 200;
    /** Air speed in blocks a tick, and how far ahead and behind there are clouds. */
    private static final double SPEED = 1.6, VIEW = 176.0;
    private static final int BOARD_DELAY = 28, FADE = 30, MIN_TICKS = 20 * 60, MAX_TICKS = 20 * 240;
    private static final int DEST_RADIUS = 5;
    /** On a passenger while they are in the air: where to put them if they or the server leave mid-flight. */
    private static final String TAG_DEST = "pz_flight_dest";

    private static final TicketType<ChunkPos> TICKET = TicketType.create("pz_flight", Comparator.comparingLong(ChunkPos::toLong));

    private static final List<Session> SESSIONS = new ArrayList<>();

    private record Rider(UUID id, int seat) {}

    /** A cloud: a few stretched blocks that glide past together. */
    private static final class Cloud {
        final List<Display.BlockDisplay> parts = new ArrayList<>();
        final List<float[]> boxes = new ArrayList<>();
        long armAt, dieAt;
    }

    private static final class Session {
        ServerLevel journey, there;
        AirportSavedData.Airport from;
        AirportSavedData.Route to;
        int fromContinent, slot;
        BlockPos origin;
        ChunkPos destChunk;
        long boardAt, earliest, latest, endAt = -1;
        double nextDeck, nextNear;
        boolean boarded;
        final List<Rider> riders = new ArrayList<>();
        final List<Cloud> clouds = new ArrayList<>();
        final RandomSource rng = RandomSource.create();
        final Takeover.State air = new Takeover.State();
    }

    // ------------------------------------------------------------------ start

    static boolean start(ServerLevel home, AirportSavedData.Airport from, AirportSavedData.Route to, ServerLevel there, List<ServerPlayer> players) {
        ServerLevel journey = home.getServer().getLevel(JourneyWorld.JOURNEY);
        if (journey == null) return false;
        Session s = new Session();
        s.journey = journey;
        s.there = there;
        s.from = from;
        s.to = to;
        s.fromContinent = Continent.orFirst(home).number();
        while (true) {
            int slot = s.slot;
            if (SESSIONS.stream().noneMatch(o -> o.slot == slot)) break;
            s.slot++;
        }
        s.origin = new BlockPos(s.slot * SLOT_SPACING, BASE_Y, FLIGHT_Z);
        s.destChunk = new ChunkPos(FlightService.planeToWorld(s.to.lot(), 0, 0, 0));
        long now = journey.getServer().overworld().getGameTime();
        s.boardAt = now + BOARD_DELAY;
        s.earliest = s.boardAt + MIN_TICKS;
        s.latest = s.boardAt + MAX_TICKS;
        for (ServerPlayer p : players) {
            int seat = p.getVehicle() instanceof TrainSeatEntity e ? e.seatNumber() - 1 : 0;
            s.riders.add(new Rider(p.getUUID(), Math.floorMod(seat, Airliner.SEATS.size())));
        }
        journey.getChunkSource().addRegionTicket(TICKET, new ChunkPos(s.origin), 4, new ChunkPos(s.origin));
        there.getChunkSource().addRegionTicket(TICKET, s.destChunk, DEST_RADIUS, s.destChunk);
        // Solids first, then what hangs on them.
        for (int pass = 0; pass < 2; pass++) {
            boolean attached = pass == 1;
            Airliner.flying().forEach((p, st) -> {
                if (!st.isAir() && st.canOcclude() != attached) journey.setBlock(s.origin.offset(p), st, 2 | 16);
            });
        }
        // Clouds all the way to the horizon from the first moment, not only ahead.
        for (double x = -VIEW; x < VIEW; x += 11) deck(s, x, now);
        for (double x = -VIEW; x < VIEW; x += 34) near(s, x, now);
        for (ServerPlayer p : players) fade(p, s, "Take-off");
        SESSIONS.add(s);
        return true;
    }

    /** A flight as {@link Takeover} sees it. */
    record Flight(BlockPos origin, Takeover.State state) {}

    static @org.jetbrains.annotations.Nullable Flight flightOf(ServerPlayer p) {
        for (Session s : SESSIONS) if (p.level() == s.journey && s.riders.stream().anyMatch(r -> r.id().equals(p.getUUID()))) return new Flight(s.origin, s.air);
        return null;
    }

    /** Where this passenger was bound for, taken off them: they are not going there any more. */
    static CompoundTag takeDest(ServerPlayer p) {
        CompoundTag dest = p.getPersistentData().getCompound(TAG_DEST);
        p.getPersistentData().remove(TAG_DEST);
        return dest;
    }

    static void fade(ServerPlayer p, String title, String label) {
        ModNetwork.sendToPlayer(p, new TrainFadePacket(title, label, TrainRules.FADE_TICKS));
    }

    private static void fade(ServerPlayer p, Session s, String label) {
        ModNetwork.sendToPlayer(p, new TrainFadePacket(s.to.townName(), label, TrainRules.FADE_TICKS));
    }

    // ------------------------------------------------------------------ clouds

    private static void box(Session s, Cloud c, double x, double y, double z, double sx, double sy, double sz) {
        BlockState st = Blocks.SNOW_BLOCK.defaultBlockState();
        float[] b = {(float) (x - sx / 2), (float) y, (float) (z - sz / 2), (float) sx, (float) sy, (float) sz};
        // The anchor is above the plane's back, in the open and close to the passengers, so every part is lit and tracked.
        Display.BlockDisplay d = JourneyWorld.display(s.journey, s.origin.getX() + 0.5, s.origin.getY() + 20.0, s.origin.getZ() + 0.5, st,
                b[0], b[1] - 20.0F, b[2], b[3], b[4], b[5]);
        // Their own light: shaded by the sky alone, the sides toward the plane were slate grey.
        CompoundTag tag = d.saveWithoutId(new CompoundTag());
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 9);
        tag.put("brightness", light);
        d.load(tag);
        s.journey.addFreshEntity(d);
        c.parts.add(d);
        c.boxes.add(b);
    }

    private static void launch(Session s, Cloud c, double x, long now) {
        c.armAt = now + 2;
        c.dieAt = c.armAt + (long) Math.max(20, (x + VIEW) / SPEED);
        s.clouds.add(c);
    }

    /** The cloud deck below: broad flat banks. */
    private static void deck(Session s, double x, long now) {
        Cloud c = new Cloud();
        for (int side = -1; side <= 1; side++) {
            double z = side * 70 + s.rng.nextDouble() * 50 - 25;
            double y = -34 - s.rng.nextDouble() * 8 - s.air.above();
            double w = 26 + s.rng.nextDouble() * 26, d = 30 + s.rng.nextDouble() * 34;
            box(s, c, x, y, z, w, 5, d);
            box(s, c, x + 4, y + 4.5, z + 5, w * 0.6, 3 + s.rng.nextDouble() * 3, d * 0.6);
        }
        launch(s, c, x, now);
    }

    /** A small cloud at the plane's own height, always clear of the wing tips. */
    private static void near(Session s, double x, long now) {
        Cloud c = new Cloud();
        double z = (s.rng.nextBoolean() ? 1 : -1) * (34 + s.rng.nextDouble() * 40), y = -10 + s.rng.nextDouble() * 22 - s.air.above() * 0.8;
        for (int i = 0; i < 3; i++) {
            double w = 14 - i * 3 + s.rng.nextDouble() * 4;
            box(s, c, x + s.rng.nextDouble() * 6 - 3, y + i * 1.8, z + s.rng.nextDouble() * 4 - 2, w, 2.4, w * 0.7);
        }
        launch(s, c, x, now);
    }

    // ------------------------------------------------------------------ tick

    static void tick(MinecraftServer server) {
        if (SESSIONS.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (Iterator<Session> it = SESSIONS.iterator(); it.hasNext(); ) {
            Session s = it.next();
            boolean over;
            try {
                over = tick(server, s, now);
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.error("Flight to {} failed in the air; landing the passengers", s.to.townName(), e);
                for (Rider r : s.riders) {
                    ServerPlayer p = server.getPlayerList().getPlayer(r.id());
                    if (p != null && p.level() == s.journey) onLogin(p); // straight to the lounge
                }
                over = true;
            }
            if (over) {
                cleanup(s);
                it.remove();
            }
        }
    }

    private static boolean tick(MinecraftServer server, Session s, long now) {
        if (now < s.boardAt) return false;
        if (!s.boarded) {
            s.boarded = true;
            board(server, s);
            Takeover.crew(s.journey, s.origin, s.air);
        }
        for (Iterator<Cloud> it = s.clouds.iterator(); it.hasNext(); ) {
            Cloud c = it.next();
            if (now >= c.dieAt) {
                c.parts.forEach(Display.BlockDisplay::discard);
                it.remove();
            } else if (c.armAt >= 0 && now >= c.armAt) {
                int dur = (int) (c.dieAt - now);
                for (int i = 0; i < c.parts.size(); i++) {
                    float[] b = c.boxes.get(i);
                    JourneyWorld.glide(c.parts.get(i), b[0] - (float) (dur * SPEED), b[1] - 20.0F, b[2], b[3], b[4], b[5], dur);
                }
                c.armAt = -1;
            }
        }
        double flown = (now - s.boardAt) * SPEED;
        while (flown >= s.nextDeck) {
            deck(s, VIEW, now);
            s.nextDeck += 11;
        }
        while (flown >= s.nextNear) {
            near(s, VIEW, now);
            s.nextNear += 34;
        }
        List<ServerPlayer> aboard = aboard(server, s);
        for (ServerPlayer p : aboard) {
            if ((now - s.boardAt) % 80 == 0) {
                p.playNotifySound(SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT, 0.12F, 0.5F);
            }
            BlockPos aisle = s.origin.offset(0, Airliner.FLOOR + 1, 0);
            if (Takeover.outside(p, s.origin, s.air)) continue;
            if (p.getY() < s.origin.getY() - 2 || p.blockPosition().distSqr(aisle) > 26 * 26) {
                p.teleportTo(s.journey, aisle.getX() + 0.5, aisle.getY(), aisle.getZ() + 0.5, p.getYRot(), p.getXRot());
            }
        }
        aboard = aboard(server, s);
        if (aboard.isEmpty()) return true;
        if (s.endAt < 0 && Takeover.tick(s.journey, s.origin, s.air, now, aboard)) return true;
        if (s.air.astray()) return false;
        if (s.endAt < 0) {
            boolean ready = airportReady(s);
            if (now >= s.earliest && (ready || now >= s.latest)) {
                s.endAt = now + FADE;
                for (ServerPlayer p : aboard) fade(p, s, "Landing");
            } else if (now >= s.earliest && now % 40 == 0) {
                for (ServerPlayer p : aboard) p.displayClientMessage(Component.translatable("notice.projectzero.flight.holding"), true);
            }
            return false;
        }
        if (now < s.endAt) return false;
        land(server, s);
        return true;
    }

    private static List<ServerPlayer> aboard(MinecraftServer server, Session s) {
        List<ServerPlayer> l = new ArrayList<>();
        for (Rider r : s.riders) {
            ServerPlayer p = server.getPlayerList().getPlayer(r.id());
            if (p != null && !p.isRemoved() && p.level() == s.journey) l.add(p);
        }
        return l;
    }

    /** The chunks under the whole plane and its bridge are there, so nobody lands in a hole. */
    private static boolean airportReady(Session s) {
        for (int x = -32; x <= 32; x += 16) for (int z = -32; z <= 16; z += 16) {
            BlockPos p = FlightService.planeToWorld(s.to.lot(), x, 0, z);
            if (s.there.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null) return false;
        }
        return !s.to.strip() || Airstrip.ready(s.there, s.to, false);
    }

    private static void board(MinecraftServer server, Session s) {
        for (Rider r : s.riders) {
            ServerPlayer p = server.getPlayerList().getPlayer(r.id());
            if (p == null || p.isRemoved()) continue;
            CompoundTag dest = new CompoundTag();
            dest.putString("Level", s.there.dimension().location().toString());
            dest.putLong("Pos", FlightService.lounge(s.to).asLong());
            p.getPersistentData().put(TAG_DEST, dest);
            if (p.getVehicle() != null) p.stopRiding();
            Airliner.Seat seat = Airliner.SEATS.get(r.seat());
            seat(p, s.journey, s.origin.offset(seat.x(), seat.y(), seat.z()), net.minecraft.core.Direction.EAST.toYRot(), r.seat());
        }
    }

    private static void seat(ServerPlayer p, ServerLevel level, BlockPos at, float yaw, int seat) {
        p.teleportTo(level, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, yaw, 0.0F);
        TrainSeatEntity e = TrainSeatEntity.createAt(level, at, yaw, "flight", seat + 1);
        level.addFreshEntity(e);
        p.startRiding(e, true);
    }

    private static void land(MinecraftServer server, Session s) {
        TrainStationLayout.LotGeom lot = s.to.lot();
        if (s.to.strip()) Airstrip.ready(s.there, s.to, true);
        FlightService.remember(s.there, s.to, new AirportSavedData.Route(s.fromContinent, s.from.townId(), s.from.townName(), s.from.lot()));
        float yaw = lot.worldDir(net.minecraft.core.Direction.EAST).toYRot();
        int hint = 0;
        for (Rider r : s.riders) {
            ServerPlayer p = server.getPlayerList().getPlayer(r.id());
            if (p == null || p.isRemoved() || p.level() != s.journey) continue;
            if (p.getVehicle() != null) p.stopRiding();
            Airliner.Seat seat = Airliner.SEATS.get(r.seat());
            BlockPos at = FlightService.planeToWorld(lot, seat.x(), seat.y(), seat.z());
            s.there.getChunk(at.getX() >> 4, at.getZ() >> 4);
            if (s.there.getBlockState(at).is(ModBlocks.TRAIN_SEAT.get())) {
                seat(p, s.there, at, yaw, r.seat());
            } else {
                putInLounge(p, s.there, FlightService.lounge(s.to), hint++);
            }
            p.getPersistentData().remove(TAG_DEST);
            com.projectzero.reach.ReachProgress.count(p, "flights", com.projectzero.reach.ReachProgress.count(p, "flights") + 1);
            SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.flight.arrived", s.to.townName(),
                    Component.translatable("continent.projectzero." + s.to.continent())));
        }
    }

    private static void putInLounge(ServerPlayer p, ServerLevel level, BlockPos lounge, int hint) {
        level.getChunk(lounge.getX() >> 4, lounge.getZ() >> 4);
        BlockPos safe = TrainService.findSafeArrivalSpot(level, lounge, hint);
        p.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, p.getYRot(), 0.0F);
    }

    private static void cleanup(Session s) {
        s.air.crew.forEach(net.minecraft.world.entity.Entity::discard);
        for (Cloud c : s.clouds) c.parts.forEach(Display.BlockDisplay::discard);
        s.clouds.clear();
        List<BlockPos> cells = new ArrayList<>(Airliner.flying().keySet());
        for (int i = cells.size() - 1; i >= 0; i--) s.journey.setBlock(s.origin.offset(cells.get(i)), Blocks.AIR.defaultBlockState(), 2 | 16);
        s.journey.getChunkSource().removeRegionTicket(TICKET, new ChunkPos(s.origin), 4, new ChunkPos(s.origin));
        s.there.getChunkSource().removeRegionTicket(TICKET, s.destChunk, DEST_RADIUS, s.destChunk);
    }

    // ------------------------------------------------------------------ leaving mid-flight

    /** Someone who left the game in the air wakes up in the lounge they were flying to. False if they were not flying. */
    static boolean onLogin(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TAG_DEST)) return false;
        CompoundTag dest = data.getCompound(TAG_DEST);
        data.remove(TAG_DEST);
        ResourceLocation id = ResourceLocation.tryParse(dest.getString("Level"));
        ServerLevel to = id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (to == null) return false;
        putInLounge(player, to, BlockPos.of(dest.getLong("Pos")), 0);
        return true;
    }

    /** Takes the planes and clouds out of the journey world before it is saved. */
    static void shutDown(MinecraftServer server) {
        SESSIONS.forEach(FlightRide::cleanup);
        SESSIONS.clear();
    }
}
