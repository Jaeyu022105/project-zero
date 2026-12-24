package com.projectzero.transport;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.worldgen.town.TownJob;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Everyone aboard one train (DESIGN-DOCUMENT §16f, passengers and conductor, owner ask 2026-12-23): the passengers in
 * their seats, the engine crew and a conductor for every stretch of aisle that can be walked.
 *
 * <p>Worked out from the train and one seed, the same on both sides, so a moving train only has to sync the seed:
 * the client draws its people as part of it ({@code TrainCrewRenderer}), and when it stands at a platform the server
 * puts real NPCs in the very same places ({@link TrainCrewLive}).
 *
 * <p>Places are in the consist's frame (x backward from the head, z 0..4 across), angles are yaws for a train
 * running west, the direction the consist is built in.
 */
public final class TrainCrew {
    public enum Act {
        SIT(NpcAnimId.TRAIN_SIT), WINDOW(NpcAnimId.TRAIN_SIT), READ(NpcAnimId.TRAIN_READ), DOZE(NpcAnimId.TRAIN_DOZE),
        CHAT(NpcAnimId.TRAIN_CHAT), EAT(NpcAnimId.TRAIN_EAT), CONDUCT(NpcAnimId.IDLE_HANDS_BEHIND_BACK),
        DRIVE(NpcAnimId.TRAIN_DRIVE), DRIVE_SEATED(NpcAnimId.TRAIN_DRIVE_SEATED), STOKE(NpcAnimId.TRAIN_STOKE);

        public final NpcAnimId anim;

        Act(NpcAnimId anim) {
            this.anim = anim;
        }

        public boolean seated() {
            return anim.trainSeat();
        }

        public ItemStack prop() {
            return switch (this) {
                case READ -> new ItemStack(Items.BOOK);
                case EAT -> new ItemStack(Items.BREAD);
                case CONDUCT -> new ItemStack(Items.PAPER);
                case STOKE -> new ItemStack(Items.IRON_SHOVEL);
                default -> ItemStack.EMPTY;
            };
        }
    }

    /** One person. {@code seat} is the consist seat index, or -1; {@code route} is set for a conductor. */
    public record Member(TownJob job, boolean modern, Act act, int seat, double x, double y, double z,
                         float yaw, float headTurn, long look, Route route, String name) {}

    /** A name nobody else on this train has yet. */
    private static String name(Set<String> used, long look) {
        int at = (int) Math.floorMod(look >>> 5, (long) NAMES.length);
        for (int i = 0; i < NAMES.length; i++) {
            String n = NAMES[(at + i) % NAMES.length];
            if (used.add(n)) return n;
        }
        return NAMES[at];
    }

    private static final String[] NAMES = {
            "Osric", "Pell", "Maude", "Tobin", "Hesper", "Anselm", "Greta", "Ludo", "Ines", "Barnaby", "Odette", "Casper",
            "Mirela", "Fitch", "Rosalind", "Emeric", "Thea", "Jory", "Sabine", "Wendel", "Coralie", "Ambrose", "Lisbet", "Hugo",
            "Edda", "Rufus", "Marcel", "Isolde", "Piers", "Nell", "Leopold", "Beatrix", "Alaric", "Winnie", "Conrad", "Ottilie"
    };
    /** Where a sitter's body origin is above the bottom of the seat block (a rider's is 0.43 less the 0.6 it sits down by). */
    private static final double SEAT_DROP = -0.17;
    private static final TownJob[] COUNTRY_FOLK = {
            TownJob.TRAVELLER, TownJob.TRAVELLER, TownJob.TRAVELLER, TownJob.FARMER, TownJob.CARTER, TownJob.BAKER,
            TownJob.CARPENTER, TownJob.SHOPKEEP, TownJob.TANNER, TownJob.PRIEST
    };
    private static final TownJob[] CITY_FOLK = {
            TownJob.COMMUTER, TownJob.COMMUTER, TownJob.COMMUTER, TownJob.COMMUTER, TownJob.TRAVELLER, TownJob.TRAVELLER,
            TownJob.CLERK, TownJob.SCHOLAR, TownJob.HEALER, TownJob.SHOPKEEP
    };

    /** Seat passengers and the engine crew, then the conductors. */
    public final List<Member> members;

    private TrainCrew(List<Member> members) {
        this.members = Collections.unmodifiableList(members);
    }

    /** The first seats stay free: tickets are numbered from seat 1. */
    static int keptFree(TrainConsist c) {
        int n = c.seats.size();
        return n >= 30 ? 8 : n >= 12 ? 4 : 3;
    }

    /**
     * @param taken consist seats held by players: nobody sits there, and the conductor stops at each for the ticket
     */
    public static TrainCrew of(TrainConsist c, long seed, Set<Integer> taken) {
        Random r = new Random(seed * 0x9E3779B97F4A7C15L + c.id.hashCode());
        boolean modern = c.id.startsWith("emu");
        List<Member> out = new ArrayList<>();
        // who sits where is drawn for every seat, players or not, so it never depends on who is aboard
        int n = c.seats.size(), first = keptFree(c);
        double fill = n >= 30 ? 0.55 : n >= 12 ? 0.55 : 0.65;
        boolean[] sat = new boolean[n];
        for (int i = first; i < n; i++) sat[i] = r.nextDouble() < fill;
        if (n > first + 1) sat[first + r.nextInt(n - first)] = true;
        Act[] acts = new Act[n];
        float[] turn = new float[n];
        for (int i = 0; i < n; i++) {
            double k = r.nextDouble();
            acts[i] = k < 0.28 ? Act.WINDOW : k < 0.50 ? Act.READ : k < 0.66 ? Act.DOZE : k < 0.76 ? Act.EAT : Act.SIT;
            StationTemplate.Seat s = c.seats.get(i);
            // the benches of the city trains stand with their backs to the glass
            if (acts[i] == Act.WINDOW && s.look().getAxis() == Direction.Axis.Z) acts[i] = Act.SIT;
            if (acts[i] == Act.WINDOW) turn[i] = towards(s, s.x(), s.z() < 2 ? -3 : 7, 62.0F);
        }
        for (int i = first; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (!sat[i] || !sat[j] || acts[i] == Act.CHAT || acts[j] == Act.CHAT) continue;
                StationTemplate.Seat a = c.seats.get(i), b = c.seats.get(j);
                if (Math.abs(a.x() - b.x()) + Math.abs(a.z() - b.z()) > 2 || r.nextDouble() > 0.4) continue;
                acts[i] = acts[j] = Act.CHAT;
                turn[i] = towards(a, b.x(), b.z(), 58.0F);
                turn[j] = towards(b, a.x(), a.z(), 58.0F);
            }
        }
        TownJob[] folk = modern ? CITY_FOLK : COUNTRY_FOLK;
        List<Integer> rows = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < n; i++) {
            TownJob job = folk[r.nextInt(folk.length)];
            long look = r.nextLong();
            if (!sat[i]) continue;
            String name = name(used, look);
            if (taken.contains(i)) continue;
            StationTemplate.Seat s = c.seats.get(i);
            out.add(new Member(job, false, acts[i], i, s.x(), s.y() + SEAT_DROP, s.z(), s.look().toYRot(), turn[i], look, null, name));
            rows.add(i);
        }
        for (TrainConsist.Post p : c.posts) {
            Act act = "stoke".equals(p.duty()) ? Act.STOKE : "drive_seated".equals(p.duty()) ? Act.DRIVE_SEATED : Act.DRIVE;
            long look = r.nextLong();
            out.add(new Member(TownJob.TRAIN_DRIVER, modern, act, -1, p.x(), p.y() + (act.seated() ? SEAT_DROP : 0), p.z(),
                    p.look().toYRot(), 0, look, null, name(used, look)));
        }
        for (int[] run : aisles(c)) {
            // by the cab in a city train; in a saloon coach at the far vestibule, out of the way of the first door
            int post = modern ? run[0] : run[1], end = modern ? run[1] : run[0];
            long look = r.nextLong();
            Route route = new Route(c, post, end, taken, rows, new Random(look));
            out.add(new Member(TownJob.CONDUCTOR, modern, Act.CONDUCT, -1, post, 1 + carpet(c, post), 2,
                    route.at(0).yaw(), 0, look, route, name(used, look)));
        }
        return new TrainCrew(out);
    }

    /** How far (degrees, clamped) a sitter has to turn their head to look at consist cell (x, z). */
    private static float towards(StationTemplate.Seat s, int x, int z, float max) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(x - s.x()), z - s.z()));
        return Mth.clamp(Mth.wrapDegrees(yaw - s.look().toYRot()), -max, max);
    }

    // ------------------------------------------------------------------ the aisle

    private static double carpet(TrainConsist c, int x) {
        BlockState s = c.stateAt(x, 1, 2);
        return s != null && s.getBlock() instanceof CarpetBlock ? 0.0625 : 0;
    }

    private static boolean walkable(TrainConsist c, int x) {
        BlockState feet = c.stateAt(x, 1, 2);
        return c.stateAt(x, 0, 2) != null && c.stateAt(x, 2, 2) == null
                && (feet == null || feet.getBlock() instanceof CarpetBlock);
    }

    /** Stretches [x0, x1] of the middle row a person can walk end to end, with seats along them. */
    private static List<int[]> aisles(TrainConsist c) {
        List<int[]> out = new ArrayList<>();
        int from = -1;
        for (int x = 0; x <= c.length; x++) {
            boolean ok = x < c.length && walkable(c, x);
            if (ok && from < 0) from = x;
            if (!ok && from >= 0) {
                int a = from, b = x - 1;
                if (c.seats.stream().anyMatch(s -> s.x() >= a && s.x() <= b)) out.add(new int[]{a, b});
                from = -1;
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ the conductor's round

    /** Where the conductor is and what they do at one moment. */
    public record At(double x, float yaw, boolean walking, boolean checking) {}

    /** The conductor stops at a player's seat {@code seat} at {@code tick} of the ride. */
    public record Check(int seat, int tick) {}

    /**
     * Up and down the aisle for as long as the ride lasts: on the first round the conductor stops at every player for
     * the ticket and at some of the other passengers, later rounds only look in on a few.
     */
    public static final class Route {
        private static final double PACE = 0.065;
        /** Ticks at a passenger's seat, at a player's, and the time it takes to turn round. */
        private static final int STOP = 44, PLAYER_STOP = 96, TURN = 8;

        private record Leg(double from, double to, double x0, double x1, float yaw, boolean checking) {}

        private final List<Leg> first = new ArrayList<>(), later = new ArrayList<>();
        private final double firstLen, laterLen;
        public final List<Check> checks = new ArrayList<>();
        private final float rest;

        private Route(TrainConsist c, int post, int end, Set<Integer> players, List<Integer> passengers, Random r) {
            rest = end > post ? 270.0F : 90.0F;
            firstLen = round(c, first, post, end, players, passengers, r, true);
            laterLen = round(c, later, post, end, Set.of(), passengers, r, false);
        }

        private double round(TrainConsist c, List<Leg> legs, int post, int end, Set<Integer> players,
                             List<Integer> passengers, Random r, boolean ticketRound) {
            int lo = Math.min(post, end), hi = Math.max(post, end);
            List<Integer> stops = new ArrayList<>();
            Set<Integer> rows = new HashSet<>();
            for (int i : players) {
                if (i >= 0 && i < c.seats.size() && c.seats.get(i).x() >= lo && c.seats.get(i).x() <= hi) stops.add(i);
            }
            for (int i : passengers) {
                boolean pick = r.nextDouble() < (ticketRound ? 0.4 : 0.15);
                int x = c.seats.get(i).x();
                if (pick && x >= lo && x <= hi && rows.add(x)) stops.add(i);
            }
            int dir = end > post ? 1 : -1;
            stops.sort((a, b) -> dir * Integer.compare(c.seats.get(a).x(), c.seats.get(b).x()));
            float out = dir > 0 ? 270.0F : 90.0F, back = dir > 0 ? 90.0F : 270.0F;   // +x is east
            double t = ticketRound ? 50 : 160, x = post;
            legs.add(new Leg(0, t, post, post, out, false));
            for (int i : stops) {
                StationTemplate.Seat s = c.seats.get(i);
                t = walk(legs, t, x, s.x(), out);
                x = s.x();
                int stay = players.contains(i) ? PLAYER_STOP : STOP;
                legs.add(new Leg(t, t + stay, x, x, s.z() < 2 ? 180.0F : 0.0F, true));
                if (players.contains(i)) checks.add(new Check(i, (int) t));
                t += stay;
            }
            t = walk(legs, t, x, end, out);
            legs.add(new Leg(t, t + 90, end, end, back, false));
            return walk(legs, t + 90, end, post, back);
        }

        private static double walk(List<Leg> legs, double t, double x0, double x1, float yaw) {
            double len = Math.abs(x1 - x0) / PACE;
            if (len <= 0) return t;
            legs.add(new Leg(t, t + len, x0, x1, yaw, false));
            return t + len;
        }

        /** {@code ticks} into the ride; 0 and before is the post, where a standing train has its conductor. */
        public At at(double ticks) {
            double t = Math.max(0, ticks);
            List<Leg> legs = first;
            if (t >= firstLen) {
                t = (t - firstLen) % laterLen;
                legs = later;
            }
            float before = legs == first ? rest : legs.get(legs.size() - 1).yaw();
            for (Leg l : legs) {
                if (t < l.to()) {
                    double u = (t - l.from()) / (l.to() - l.from());
                    float yaw = Mth.rotLerp((float) Math.min(1.0, (t - l.from()) / TURN), before, l.yaw());
                    return new At(l.x0() + (l.x1() - l.x0()) * u, yaw, l.x0() != l.x1(), l.checking());
                }
                before = l.yaw();
            }
            Leg l = legs.get(legs.size() - 1);
            return new At(l.x1(), l.yaw(), false, false);
        }
    }

    // ------------------------------------------------------------------ syncing the players' seats

    static String pack(java.util.Collection<Integer> seats) {
        StringBuilder b = new StringBuilder();
        for (int i : seats) {
            if (b.length() > 0) b.append(',');
            b.append(i);
        }
        return b.toString();
    }

    public static Set<Integer> unpack(String s) {
        Set<Integer> out = new java.util.TreeSet<>();
        for (String p : s.split(",")) {
            try {
                if (!p.isBlank()) out.add(Integer.parseInt(p.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }
}
