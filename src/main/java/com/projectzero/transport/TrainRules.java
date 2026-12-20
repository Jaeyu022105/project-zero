package com.projectzero.transport;

import com.projectzero.association.HunterRank;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * All tuning knobs, fares, license rank checks, schedule slots, and ticket encoding for Project Zero
 * trains (DESIGN-DOCUMENT.md §16f, §16i).
 */
public final class TrainRules {
    private TrainRules() {}

    // ---- Operating hours & departure schedule (Minecraft dayTime % 24000: 0 = 06:00, 16000 = 22:00) ----

    /** First open tick of the day (06:00). */
    public static final long OPEN_DAY_TIME = 0L;
    /** Last departure / closing tick of the day (22:00). */
    public static final long CLOSE_DAY_TIME = 16000L;
    /** Interval between scheduled departures: 2 in-game hours = 2000 ticks (06:00, 08:00, ..., 22:00). */
    public static final long DEPARTURE_INTERVAL_TICKS = 2000L;

    // ---- Boarding, countdown, gate, and ride-skip timing ----

    /** 10-second real-time departure notice &amp; countdown before the train pulls out. */
    public static final int COUNTDOWN_TICKS = 200;
    /** Duration of the client fade-to-black ride-skip overlay (~3 seconds). */
    public static final int FADE_TICKS = 60;
    /** Midpoint of the fade when the server teleports seated passengers to the destination carriage. */
    public static final int TELEPORT_DELAY_TICKS = 28;
    /** How long the Station Guard holds the platform gate open after checking a ticket. */
    public static final int GATE_OPEN_TICKS = 100;
    /** Maximum radius (blocks) around a station to search for an active ticket window or gate. */
    public static final int STATION_INTERACT_RADIUS = 28;
    /** Chunk search radius (chunks) for {@code findNearestMapStructure} when resolving up/down lines. */
    public static final int LINE_SEARCH_RADIUS_CHUNKS = 2000;  // towns stay far apart (reached by train; cells 3k-12.8k blocks) and many cells are sea or rough ground: the next town up can be 20-30 km off

    // ---- Carriage capacities ----

    public static final int HALT_SEAT_COUNT = 8;
    public static final int STATION_SEAT_COUNT = 16;

    // ---- Fares (Marks): base per leg + distance rate per 100 blocks; Tier 1 leg is priciest per block (§16f) ----

    public static final long BASE_FARE_T1_T2 = 120L;
    public static final long BASE_FARE_T2_T3 = 180L;
    public static final long BASE_FARE_T3_T4 = 260L;

    /** Marks per 100 blocks on Tier 1 <-> Tier 2 (most expensive per block per §16f "it's costly"). */
    public static final double PER_100_BLOCKS_T1_T2 = 18.0;
    /** Marks per 100 blocks on Tier 2 <-> Tier 3. */
    public static final double PER_100_BLOCKS_T2_T3 = 12.0;
    /** Marks per 100 blocks on Tier 3 <-> Tier 4. */
    public static final double PER_100_BLOCKS_T3_T4 = 10.0;

    /** Minimum clamped distance (blocks) used for fare &amp; ride-time estimation. */
    public static final double MIN_DISTANCE_BLOCKS = 200.0;
    /** Maximum clamped distance (blocks) used for fare calculation so distant capitals stay affordable. */
    public static final double MAX_FARE_DISTANCE_BLOCKS = 10000.0;
    /** Hunter rank discount: 5% off per rank above E (E=0%, D=5%, C=10%, B=15%, A=20%, S=25%). */
    public static final double RANK_DISCOUNT_PER_STEP = 0.05;
    /** Floor fare after discounts. */
    public static final long MIN_FARE_MARKS = 50L;

    /** Nominal train speed (blocks per in-game hour) used for the flavour ride-time label on the fade screen. */
    public static final double NOMINAL_BLOCKS_PER_GAME_HOUR = 650.0;

    // ---- Ticket NBT keys (stored inside vanilla PAPER DataComponents.CUSTOM_DATA) ----

    public static final String TAG_TICKET = "pz_train_ticket";

    public record TicketData(
            long departureId,
            String originTownId,
            String originName,
            String destTownId,
            String destName,
            int destTier,
            int destX,
            int destY,
            int destZ,
            int destLotW,
            int destLotD,
            int destLotFacing2D,
            int seatNumber,
            UUID buyerUuid,
            String buyerName,
            String direction,
            int distanceBlocks
    ) {}

    /** True when the station is open for ticket sales and departures (06:00–22:00). */
    public static boolean isStationOpen(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= OPEN_DAY_TIME && t <= CLOSE_DAY_TIME;
    }

    /**
     * Returns the absolute world {@code dayTime} of the next scheduled departure slot
     * (every 2 in-game hours from 06:00 to 22:00: dayTime % 24000 in {0, 2000, ..., 16000}).
     */
    public static long nextScheduledDepartureDayTime(long dayTime) {
        long safe = Math.max(0L, dayTime);
        long dayStart = (safe / 24000L) * 24000L;
        long t = safe - dayStart;
        if (t >= CLOSE_DAY_TIME) {
            // Next day at 06:00
            return dayStart + 24000L + OPEN_DAY_TIME;
        }
        long nextSlot = ((t / DEPARTURE_INTERVAL_TICKS) + 1L) * DEPARTURE_INTERVAL_TICKS;
        if (nextSlot > CLOSE_DAY_TIME) {
            return dayStart + 24000L + OPEN_DAY_TIME;
        }
        return dayStart + nextSlot;
    }

    /** Formats a Minecraft dayTime as 24-hour {@code HH:MM} (0 = 06:00, 6000 = 12:00, 16000 = 22:00). */
    public static String formatGameClock(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        long totalMinutes = ((t + 6000L) % 24000L) * 60L / 1000L;
        long hours = (totalMinutes / 60L) % 24L;
        long minutes = totalMinutes % 60L;
        return String.format("%02d:%02d", hours, minutes);
    }

    /** Flavour ride-time string shown on the fade-to-black screen (e.g. {@code ~1h 45m}). */
    public static String formatRideTime(double distanceBlocks) {
        double hours = Math.max(0.25, distanceBlocks / NOMINAL_BLOCKS_PER_GAME_HOUR);
        int totalMins = Math.max(15, (int) Math.round(hours * 60.0));
        int h = totalMins / 60;
        int m = totalMins % 60;
        return h > 0 ? String.format("~%dh %02dm", h, m) : String.format("~%dm", m);
    }

    /**
     * License rank required for this leg:
     * <ul>
     *   <li>Going UP: T1→2 needs E (any registered hunter), T2→3 needs D, T3→4 needs C.</li>
     *   <li>Going DOWN: needs only E (registered hunter with a license).</li>
     * </ul>
     */
    public static HunterRank requiredRank(int fromTier, int toTier) {
        if (toTier <= fromTier) {
            return HunterRank.E;
        }
        return switch (toTier) {
            case 2 -> HunterRank.E;
            case 3 -> HunterRank.D;
            default -> HunterRank.C;
        };
    }

    /** Computes the Marks fare for a leg, applying the 5%/rank discount above E. */
    public static long fare(int fromTier, int toTier, double distanceBlocks, @Nullable HunterRank rank) {
        int lowTier = Math.min(fromTier, toTier);
        long base;
        double per100;
        if (lowTier <= 1) {
            base = BASE_FARE_T1_T2;
            per100 = PER_100_BLOCKS_T1_T2;
        } else if (lowTier == 2) {
            base = BASE_FARE_T2_T3;
            per100 = PER_100_BLOCKS_T2_T3;
        } else {
            base = BASE_FARE_T3_T4;
            per100 = PER_100_BLOCKS_T3_T4;
        }
        double clampedDist = Math.max(MIN_DISTANCE_BLOCKS, Math.min(MAX_FARE_DISTANCE_BLOCKS, distanceBlocks));
        double raw = base + (clampedDist / 100.0) * per100;
        int rankSteps = rank != null ? Math.max(0, rank.ordinal()) : 0;
        double mult = Math.max(0.5, 1.0 - rankSteps * RANK_DISCOUNT_PER_STEP);
        return Math.max(MIN_FARE_MARKS, Math.round(raw * mult));
    }

    /** Creates a buyer-bound train ticket stack using vanilla paper + data components (TODO(claude-art): ticket item). */
    public static ItemStack createTicketStack(TicketData data) {
        ItemStack stack = new ItemStack(Items.PAPER);
        CompoundTag inner = new CompoundTag();
        inner.putLong("DepartureId", data.departureId());
        inner.putString("OriginTownId", data.originTownId());
        inner.putString("OriginName", data.originName());
        inner.putString("DestTownId", data.destTownId());
        inner.putString("DestName", data.destName());
        inner.putInt("DestTier", data.destTier());
        inner.putInt("DestX", data.destX());
        inner.putInt("DestY", data.destY());
        inner.putInt("DestZ", data.destZ());
        inner.putInt("DestLotW", data.destLotW());
        inner.putInt("DestLotD", data.destLotD());
        inner.putInt("DestLotFacing", data.destLotFacing2D());
        inner.putInt("SeatNumber", data.seatNumber());
        inner.putUUID("BuyerUuid", data.buyerUuid());
        inner.putString("BuyerName", data.buyerName());
        inner.putString("Direction", data.direction());
        inner.putInt("Distance", data.distanceBlocks());

        CompoundTag root = new CompoundTag();
        root.put(TAG_TICKET, inner);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Train Ticket: " + data.destName() + " (Seat #" + data.seatNumber() + ")"));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("From: " + data.originName() + " -> " + data.destName()),
                Component.literal("Seat #" + data.seatNumber() + " · Departs " + formatGameClock(data.departureId())),
                Component.literal("Holder: " + data.buyerName())
        )));
        return stack;
    }

    /** Parses a train ticket stack, or returns null if the stack is not a valid ticket. */
    public static @Nullable TicketData readTicket(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.PAPER)) return null;
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        CompoundTag root = cd.copyTag();
        if (!root.contains(TAG_TICKET)) return null;
        CompoundTag t = root.getCompound(TAG_TICKET);
        if (!t.hasUUID("BuyerUuid")) return null;
        return new TicketData(
                t.getLong("DepartureId"),
                t.getString("OriginTownId"),
                t.getString("OriginName"),
                t.getString("DestTownId"),
                t.getString("DestName"),
                t.getInt("DestTier"),
                t.getInt("DestX"),
                t.getInt("DestY"),
                t.getInt("DestZ"),
                t.getInt("DestLotW"),
                t.getInt("DestLotD"),
                t.getInt("DestLotFacing"),
                t.getInt("SeatNumber"),
                t.getUUID("BuyerUuid"),
                t.getString("BuyerName"),
                t.getString("Direction"),
                t.getInt("Distance")
        );
    }
}
