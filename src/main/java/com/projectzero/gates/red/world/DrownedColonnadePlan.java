package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Deterministic whole-world layout plan for **The Drowned Colonnade v2** (~1000 blocks across,
 * radius ~500, 8 distinct districts, causeways, 24 mural tablets, 3 sealed vaults, 8 rubble-sealed
 * hidden rooms, loot caches, and lazy proximity mob zones; DESIGN-DOCUMENT.md §9).
 *
 * <p>Computed once in &lt;5 ms and cached per region slot so {@link DrownedColonnadeChunkBuilder}
 * streams chunks smoothly on demand with zero server freeze on entry.
 */
public final class DrownedColonnadePlan {

    public enum DistrictId {
        LAGOON_GATE("lagoon_gate", "The Lagoon Gate", 0, 355, 110, 0, 2, 412, 'L'),
        COLONNADE_WARD("colonnade_ward", "The Colonnade Ward", -10, 145, 138, 0, 3, 148, 'C'),
        AQUEDUCT_TERRACES("aqueduct_terraces", "The Aqueduct Terraces", -255, 25, 128, -245, 12, 30, 'Q'),
        HANGING_GARDENS("hanging_gardens", "The Hanging Gardens", 240, -145, 122, 232, 26, -138, 'G'),
        TEMPLE_TREE("temple_tree", "The Temple Tree", 245, 115, 120, 222, 4, 138, 'T'),
        ARCHIVE_OF_WEIGHTS("archive_of_weights", "The Archive of Weights", -245, -215, 118, -238, 6, -182, 'A'),
        HIGH_COURT("high_court", "The High Court", 0, -305, 135, 0, 83, -318, 'H'),
        SKY_WARDS("sky_wards", "The Sky Wards", 55, -55, 165, 92, 85, -18, 'S');

        private final String id;
        private final String displayName;
        private final int offX, offZ, radius;
        private final int tpX, tpY, tpZ;
        private final char mapChar;

        DistrictId(String id, String displayName, int offX, int offZ, int radius,
                   int tpX, int tpY, int tpZ, char mapChar) {
            this.id = id;
            this.displayName = displayName;
            this.offX = offX;
            this.offZ = offZ;
            this.radius = radius;
            this.tpX = tpX;
            this.tpY = tpY;
            this.tpZ = tpZ;
            this.mapChar = mapChar;
        }

        public String id() { return id; }
        public String displayName() { return displayName; }
        public int offX() { return offX; }
        public int offZ() { return offZ; }
        public int radius() { return radius; }
        public char mapChar() { return mapChar; }

        public BlockPos center(BlockPos origin) {
            return origin.offset(offX, 0, offZ);
        }

        public BlockPos tpPos(BlockPos origin) {
            return origin.offset(tpX, tpY, tpZ);
        }

        public static @Nullable DistrictId byId(String raw) {
            if (raw == null || raw.isBlank()) return null;
            String n = raw.trim().toLowerCase(Locale.ROOT);
            for (DistrictId d : values()) {
                if (d.id.equals(n) || d.id.startsWith(n)) return d;
            }
            return null;
        }
    }

    public record Causeway(BlockPos from, BlockPos to, int width, int deckYOffset, boolean broken) {}

    public record MuralSpot(int index, DistrictId district, BlockPos pos) {}

    public record CacheSpot(DistrictId district, BlockPos pos, boolean highTier) {}

    public record HiddenRoomSpot(int id, DistrictId district, BlockPos pos, int dirSignZ) {}

    public enum VaultBossType { CHORISTER_WARDEN, LANCER_TIDEBREAKER, GULL_WINDREAVER }

    public record VaultSpot(int index, DistrictId district, BlockPos pos, VaultBossType bossType, String title) {}

    public record SkyFragment(int index, BlockPos center, int radius, boolean reachable, boolean hasVault) {}

    public record MobZone(int bitIndex, DistrictId district, BlockPos center, String primaryMob, String secondaryMob, int count) {}

    private record CacheKey(int slot, BlockPos origin, int radius) {}

    private static final Map<CacheKey, DrownedColonnadePlan> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<CacheKey, DrownedColonnadePlan> eldest) {
                    return size() > 16;
                }
            });

    public final int slot;
    public final BlockPos origin;
    public final int radius;
    public final long seed;
    public final long planTimeMs;

    public final BlockPos arrivalPos;
    public final BlockPos wardensCampPos;
    public final BlockPos bossHallPos;
    public final BlockPos templeTreeCenter;
    public final BlockPos cliffCityBase;

    public final List<Causeway> causeways;
    public final List<MuralSpot> murals;
    public final List<CacheSpot> caches;
    public final List<HiddenRoomSpot> hiddenRooms;
    public final List<VaultSpot> vaults;
    public final List<SkyFragment> skyFragments;
    public final List<MobZone> mobZones;

    private DrownedColonnadePlan(
            int slot, BlockPos origin, int radius, long seed, long planTimeMs,
            BlockPos arrivalPos, BlockPos wardensCampPos, BlockPos bossHallPos,
            BlockPos templeTreeCenter, BlockPos cliffCityBase,
            List<Causeway> causeways, List<MuralSpot> murals, List<CacheSpot> caches,
            List<HiddenRoomSpot> hiddenRooms, List<VaultSpot> vaults,
            List<SkyFragment> skyFragments, List<MobZone> mobZones
    ) {
        this.slot = slot;
        this.origin = origin.immutable();
        this.radius = radius;
        this.seed = seed;
        this.planTimeMs = planTimeMs;
        this.arrivalPos = arrivalPos.immutable();
        this.wardensCampPos = wardensCampPos.immutable();
        this.bossHallPos = bossHallPos.immutable();
        this.templeTreeCenter = templeTreeCenter.immutable();
        this.cliffCityBase = cliffCityBase.immutable();
        this.causeways = List.copyOf(causeways);
        this.murals = List.copyOf(murals);
        this.caches = List.copyOf(caches);
        this.hiddenRooms = List.copyOf(hiddenRooms);
        this.vaults = List.copyOf(vaults);
        this.skyFragments = List.copyOf(skyFragments);
        this.mobZones = List.copyOf(mobZones);
    }

    public static DrownedColonnadePlan getOrCreate(int slot, BlockPos origin, int requestedRadius) {
        int r = Math.max(360, Math.min(540, requestedRadius));
        CacheKey key = new CacheKey(slot, origin.immutable(), r);
        DrownedColonnadePlan existing = CACHE.get(key);
        if (existing != null) return existing;

        long startNs = System.nanoTime();
        long seed = slot * 9187L + 0xA02E1122L;

        BlockPos arrival = origin.offset(0, 2, 412);
        BlockPos wardensCamp = origin.offset(-92, 3, 162);
        BlockPos cliffBase = origin.offset(0, 0, -210);
        BlockPos bossHall = origin.offset(0, 82, -338); // High Court climbs 82+ blocks above lagoon!
        BlockPos templeTree = origin.offset(245, 2, 115);

        // Causeways & broken bridges stitching all 8 districts across the lagoon
        List<Causeway> causeways = List.of(
                new Causeway(origin.offset(0, 0, 404), origin.offset(0, 0, 210), 9, 2, false),        // Lagoon Gate -> Colonnade Ward
                new Causeway(origin.offset(0, 0, 95), origin.offset(0, 0, -206), 9, 2, true),         // Grand Processional Causeway -> High Court foot
                new Causeway(origin.offset(-55, 0, 145), origin.offset(-225, 0, 55), 7, 2, true),     // Colonnade -> Aqueduct Terraces
                new Causeway(origin.offset(55, 0, 145), origin.offset(215, 0, 118), 7, 2, false),     // Colonnade -> Temple Tree
                new Causeway(origin.offset(-250, 0, -30), origin.offset(-245, 0, -170), 7, 3, true),  // Aqueduct -> Archive of Weights
                new Causeway(origin.offset(-185, 0, -215), origin.offset(-52, 0, -225), 7, 4, true),  // Archive -> High Court west approach
                new Causeway(origin.offset(242, 0, 62), origin.offset(238, 0, -82), 7, 3, true),      // Temple Tree -> Hanging Gardens
                new Causeway(origin.offset(178, 0, -175), origin.offset(55, 0, -225), 7, 6, true)     // Hanging Gardens -> High Court east approach
        );

        // Sky Wards floating city fragments (some linked via broken sky bridges & Temple Tree canopy!)
        List<SkyFragment> skyFragments = List.of(
                new SkyFragment(0, origin.offset(162, 78, 52), 20, true, false),   // First leap off Temple Tree upper branch!
                new SkyFragment(1, origin.offset(96, 84, -18), 24, true, false),   // Central Sky Ward Plaza
                new SkyFragment(2, origin.offset(24, 92, -96), 22, true, true),    // Sky Sealed Vault Fragment!
                new SkyFragment(3, origin.offset(-78, 86, -42), 18, true, false),  // West Lookout Shard
                new SkyFragment(4, origin.offset(136, 106, -124), 17, false, false), // High decorative spire
                new SkyFragment(5, origin.offset(-148, 112, 48), 16, false, false),  // Distant aqueduct sky shard
                new SkyFragment(6, origin.offset(28, 118, 82), 15, false, false)     // High vista shard over Colonnade
        );

        // 3 Sealed Vaults (one per vault mini-boss type!)
        List<VaultSpot> vaults = List.of(
                new VaultSpot(0, DistrictId.COLONNADE_WARD, origin.offset(-118, 2, 108),
                        VaultBossType.CHORISTER_WARDEN, "Vault Canticle Warden"),
                new VaultSpot(1, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-286, 4, -242),
                        VaultBossType.LANCER_TIDEBREAKER, "Vault Tidebreaker"),
                new VaultSpot(2, DistrictId.SKY_WARDS, origin.offset(24, 93, -96),
                        VaultBossType.GULL_WINDREAVER, "Vault Wind-Reaver")
        );

        // 24 Mural Tablets spread across all 8 districts (lore.projectzero.aurelline.mural_0..23)
        List<MuralSpot> murals = List.of(
                // Lagoon Gate (0..2)
                new MuralSpot(0, DistrictId.LAGOON_GATE, origin.offset(0, 3, 396)),
                new MuralSpot(1, DistrictId.LAGOON_GATE, origin.offset(-46, 3, 356)),
                new MuralSpot(2, DistrictId.LAGOON_GATE, origin.offset(48, 4, 344)),
                // Colonnade Ward (3..6)
                new MuralSpot(3, DistrictId.COLONNADE_WARD, origin.offset(0, 3, 178)),
                new MuralSpot(4, DistrictId.COLONNADE_WARD, origin.offset(-88, 4, 162)),
                new MuralSpot(5, DistrictId.COLONNADE_WARD, origin.offset(68, 3, 140)),
                new MuralSpot(6, DistrictId.COLONNADE_WARD, origin.offset(-12, 3, 98)),
                // Aqueduct Terraces (7..9)
                new MuralSpot(7, DistrictId.AQUEDUCT_TERRACES, origin.offset(-248, 12, 66)),
                new MuralSpot(8, DistrictId.AQUEDUCT_TERRACES, origin.offset(-282, 24, 12)),
                new MuralSpot(9, DistrictId.AQUEDUCT_TERRACES, origin.offset(-214, 12, -18)),
                // Hanging Gardens (10..12)
                new MuralSpot(10, DistrictId.HANGING_GARDENS, origin.offset(224, 16, -112)),
                new MuralSpot(11, DistrictId.HANGING_GARDENS, origin.offset(248, 30, -148)),
                new MuralSpot(12, DistrictId.HANGING_GARDENS, origin.offset(268, 44, -182)),
                // Temple Tree (13..15)
                new MuralSpot(13, DistrictId.TEMPLE_TREE, origin.offset(222, 4, 134)),
                new MuralSpot(14, DistrictId.TEMPLE_TREE, origin.offset(268, 4, 96)),
                new MuralSpot(15, DistrictId.TEMPLE_TREE, origin.offset(245, 42, 115)),
                // Archive of Weights (16..19) — heaviest concentration of tablets!
                new MuralSpot(16, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-245, 5, -188)),
                new MuralSpot(17, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-268, 5, -215)),
                new MuralSpot(18, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-222, 5, -215)),
                new MuralSpot(19, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-245, 5, -242)),
                // High Court (20..21)
                new MuralSpot(20, DistrictId.HIGH_COURT, origin.offset(-14, 24, -238)),
                new MuralSpot(21, DistrictId.HIGH_COURT, origin.offset(14, 54, -284)),
                // Sky Wards (22..23)
                new MuralSpot(22, DistrictId.SKY_WARDS, origin.offset(96, 85, -12)),
                new MuralSpot(23, DistrictId.SKY_WARDS, origin.offset(-78, 87, -42))
        );

        // 8 Hidden Rooms sealed behind breakable gravel rubble (#projectzero:instance_breakable)
        List<HiddenRoomSpot> hiddenRooms = List.of(
                new HiddenRoomSpot(0, DistrictId.LAGOON_GATE, origin.offset(56, 3, 358), 1),
                new HiddenRoomSpot(1, DistrictId.COLONNADE_WARD, origin.offset(78, 3, 168), -1),
                new HiddenRoomSpot(2, DistrictId.AQUEDUCT_TERRACES, origin.offset(-294, 3, 46), 1),
                new HiddenRoomSpot(3, DistrictId.HANGING_GARDENS, origin.offset(272, 18, -126), -1),
                new HiddenRoomSpot(4, DistrictId.TEMPLE_TREE, origin.offset(286, 3, 128), -1),
                new HiddenRoomSpot(5, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-214, 5, -248), 1),
                new HiddenRoomSpot(6, DistrictId.HIGH_COURT, origin.offset(-34, 36, -264), 1),
                new HiddenRoomSpot(7, DistrictId.SKY_WARDS, origin.offset(162, 79, 44), 1)
        );

        // 24 Loot Caches (3 per district)
        List<CacheSpot> caches = List.of(
                new CacheSpot(DistrictId.LAGOON_GATE, origin.offset(-54, 3, 368), false),
                new CacheSpot(DistrictId.LAGOON_GATE, origin.offset(42, 3, 336), false),
                new CacheSpot(DistrictId.LAGOON_GATE, origin.offset(-18, 2, 314), false),

                new CacheSpot(DistrictId.COLONNADE_WARD, origin.offset(-48, 3, 146), false),
                new CacheSpot(DistrictId.COLONNADE_WARD, origin.offset(52, 3, 152), false),
                new CacheSpot(DistrictId.COLONNADE_WARD, origin.offset(12, 3, 108), true),

                new CacheSpot(DistrictId.AQUEDUCT_TERRACES, origin.offset(-254, 12, 48), false),
                new CacheSpot(DistrictId.AQUEDUCT_TERRACES, origin.offset(-274, 24, 18), true),
                new CacheSpot(DistrictId.AQUEDUCT_TERRACES, origin.offset(-228, 3, -8), false),

                new CacheSpot(DistrictId.HANGING_GARDENS, origin.offset(216, 16, -128), false),
                new CacheSpot(DistrictId.HANGING_GARDENS, origin.offset(242, 32, -158), true),
                new CacheSpot(DistrictId.HANGING_GARDENS, origin.offset(262, 48, -172), true),

                new CacheSpot(DistrictId.TEMPLE_TREE, origin.offset(218, 4, 96), false),
                new CacheSpot(DistrictId.TEMPLE_TREE, origin.offset(272, 4, 134), false),
                new CacheSpot(DistrictId.TEMPLE_TREE, origin.offset(245, 58, 115), true),

                new CacheSpot(DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-264, 5, -196), false),
                new CacheSpot(DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-226, 5, -234), true),
                new CacheSpot(DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-245, 13, -215), true),

                new CacheSpot(DistrictId.HIGH_COURT, origin.offset(-28, 24, -242), true),
                new CacheSpot(DistrictId.HIGH_COURT, origin.offset(28, 52, -282), true),
                new CacheSpot(DistrictId.HIGH_COURT, origin.offset(-18, 83, -326), true),

                new CacheSpot(DistrictId.SKY_WARDS, origin.offset(162, 79, 58), true),
                new CacheSpot(DistrictId.SKY_WARDS, origin.offset(96, 85, -24), true),
                new CacheSpot(DistrictId.SKY_WARDS, origin.offset(-78, 87, -36), true)
        );

        // 18 Proximity Mob Zones (spawned lazily as players approach, never all at once!)
        List<MobZone> mobZones = List.of(
                // Lagoon Gate & Colonnade Ward: Brine Lancers (+ occasional Chorister)
                new MobZone(0, DistrictId.LAGOON_GATE, origin.offset(-26, 3, 355), "brine_lancer", "brine_lancer", 3),
                new MobZone(1, DistrictId.LAGOON_GATE, origin.offset(34, 3, 330), "brine_lancer", "gull_wraith", 3),
                new MobZone(2, DistrictId.COLONNADE_WARD, origin.offset(-34, 3, 175), "brine_lancer", "brine_lancer", 4),
                new MobZone(3, DistrictId.COLONNADE_WARD, origin.offset(42, 3, 142), "brine_lancer", "hollow_chorister", 4),
                new MobZone(4, DistrictId.COLONNADE_WARD, origin.offset(0, 3, 92), "brine_lancer", "hollow_chorister", 4),
                // Aqueduct Terraces: Gull-wraiths & Brine Lancers
                new MobZone(5, DistrictId.AQUEDUCT_TERRACES, origin.offset(-252, 16, 46), "gull_wraith", "brine_lancer", 4),
                new MobZone(6, DistrictId.AQUEDUCT_TERRACES, origin.offset(-268, 26, -6), "gull_wraith", "gull_wraith", 4),
                // Hanging Gardens: Gull-wraiths & Hollow Choristers
                new MobZone(7, DistrictId.HANGING_GARDENS, origin.offset(228, 20, -122), "gull_wraith", "hollow_chorister", 4),
                new MobZone(8, DistrictId.HANGING_GARDENS, origin.offset(254, 40, -168), "gull_wraith", "hollow_chorister", 4),
                // Temple Tree: Hollow Choristers
                new MobZone(9, DistrictId.TEMPLE_TREE, origin.offset(226, 4, 118), "hollow_chorister", "hollow_chorister", 4),
                new MobZone(10, DistrictId.TEMPLE_TREE, origin.offset(262, 4, 102), "hollow_chorister", "gull_wraith", 4),
                // Archive of Weights: Hollow Choristers
                new MobZone(11, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-245, 5, -196), "hollow_chorister", "hollow_chorister", 4),
                new MobZone(12, DistrictId.ARCHIVE_OF_WEIGHTS, origin.offset(-245, 5, -234), "hollow_chorister", "brine_lancer", 4),
                // Sky Wards: Gull-wraiths
                new MobZone(13, DistrictId.SKY_WARDS, origin.offset(136, 86, 22), "gull_wraith", "gull_wraith", 4),
                new MobZone(14, DistrictId.SKY_WARDS, origin.offset(62, 94, -56), "gull_wraith", "hollow_chorister", 4),
                // High Court: Denser packs ascending toward the Last Magistrate!
                new MobZone(15, DistrictId.HIGH_COURT, origin.offset(0, 22, -236), "brine_lancer", "hollow_chorister", 6),
                new MobZone(16, DistrictId.HIGH_COURT, origin.offset(0, 52, -278), "hollow_chorister", "gull_wraith", 6),
                new MobZone(17, DistrictId.HIGH_COURT, origin.offset(0, 82, -310), "brine_lancer", "hollow_chorister", 5)
        );

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        DrownedColonnadePlan plan = new DrownedColonnadePlan(
                slot, origin, r, seed, elapsedMs,
                arrival, wardensCamp, bossHall, templeTree, cliffBase,
                causeways, murals, caches, hiddenRooms, vaults, skyFragments, mobZones
        );
        CACHE.put(key, plan);
        return plan;
    }

    /** Renders a crisp ASCII map of the ~1000-block Drowned Colonnade v2 layout. */
    public String renderAsciiMap() {
        int size = 55;
        char[][] g = new char[size][size];
        double scale = (radius * 2.08) / size;

        for (int r = 0; r < size; r++) {
            double dz = (r - size / 2.0) * scale;
            for (int c = 0; c < size; c++) {
                double dx = (c - size / 2.0) * scale;
                double d = Math.hypot(dx, dz);
                if (d > radius + 8) g[r][c] = ' ';
                else if (d > radius - 14) g[r][c] = '#';
                else g[r][c] = '~';
            }
        }

        // Paint causeways
        for (Causeway cw : causeways) {
            int steps = 40;
            for (int i = 0; i <= steps; i++) {
                double x = cw.from().getX() + (cw.to().getX() - cw.from().getX()) * (i / (double) steps) - origin.getX();
                double z = cw.from().getZ() + (cw.to().getZ() - cw.from().getZ()) * (i / (double) steps) - origin.getZ();
                int cc = (int) Math.round(x / scale + size / 2.0);
                int rr = (int) Math.round(z / scale + size / 2.0);
                if (rr >= 0 && rr < size && cc >= 0 && cc < size) g[rr][cc] = cw.broken() ? ':' : '=';
            }
        }

        // Paint districts
        for (DistrictId d : DistrictId.values()) {
            if (d == DistrictId.SKY_WARDS) continue;
            for (int r = 0; r < size; r++) {
                double dz = (r - size / 2.0) * scale - d.offZ();
                for (int c = 0; c < size; c++) {
                    double dx = (c - size / 2.0) * scale - d.offX();
                    if (dx * dx + dz * dz <= (d.radius() * 0.62) * (d.radius() * 0.62)) {
                        g[r][c] = d.mapChar();
                    }
                }
            }
        }

        // Stamp Sky Wards fragments, Vaults, Arrival, and High Court Boss Hall
        for (SkyFragment sf : skyFragments) {
            plot(g, size, scale, sf.center().getX() - origin.getX(), sf.center().getZ() - origin.getZ(), 'S');
        }
        for (VaultSpot v : vaults) {
            plot(g, size, scale, v.pos().getX() - origin.getX(), v.pos().getZ() - origin.getZ(), 'V');
        }
        plot(g, size, scale, arrivalPos.getX() - origin.getX(), arrivalPos.getZ() - origin.getZ(), '@');
        plot(g, size, scale, wardensCampPos.getX() - origin.getX(), wardensCampPos.getZ() - origin.getZ(), 'W');
        plot(g, size, scale, bossHallPos.getX() - origin.getX(), bossHallPos.getZ() - origin.getZ(), '!');

        StringBuilder sb = new StringBuilder();
        sb.append("=== The Drowned Colonnade v2 Plan (slot ").append(slot)
                .append(", diameter=").append(radius * 2)
                .append(" blocks, 8 districts, ").append(murals.size()).append(" murals, ")
                .append(vaults.size()).append(" vaults, ").append(hiddenRooms.size()).append(" hidden rooms, ")
                .append(caches.size()).append(" caches, ").append(mobZones.size()).append(" mob zones) ===\n");
        for (int r = 0; r < size; r++) {
            sb.append(g[r]).append('\n');
        }
        sb.append("Legend: # Fog Wall & Bound Stone | ~ Lagoon | = Causeway | : Broken Bridge\n");
        sb.append("        @ Arrival (Lagoon Gate L) | C Colonnade Ward | W Wardens' Camp | Q Aqueduct Terraces\n");
        sb.append("        A Archive of Weights | T Temple Tree | G Hanging Gardens | H High Court | ! Last Magistrate\n");
        sb.append("        S Sky Wards (floating y+78..+128) | V Sealed Vault (3x mini-boss)\n");
        return sb.toString();
    }

    private static void plot(char[][] g, int size, double scale, double dx, double dz, char ch) {
        int c = (int) Math.round(dx / scale + size / 2.0);
        int r = (int) Math.round(dz / scale + size / 2.0);
        if (r >= 0 && r < size && c >= 0 && c < size) g[r][c] = ch;
    }
}
