package com.projectzero.worldgen.civ.building;

/**
 * All settlement building types supported by the Project Zero modular building kit
 * (DESIGN-DOCUMENT.md §16a, §16f, §16i).
 */
public enum BuildingType {
    ASSOCIATION_OFFICE("association_office", "market_square", 23, 17, 0, false, 'A'),
    INN_TAVERN("inn_tavern", "market_square", 17, 13, 4, true, 'I'),
    MARKET_STALL("market_stall", "market_square", 5, 4, 0, false, 'm'),
    TOWNHOUSE("townhouse", "market_square", 9, 9, 2, true, 'T'),
    SHOP_HOUSE("shop_house", "market_square", 11, 9, 2, true, 'S'),
    SMITHY("smithy", "craft_lane", 11, 9, 1, false, 'F'),
    BAKERY("bakery", "craft_lane", 10, 8, 1, false, 'B'),
    CARPENTER("carpenter", "craft_lane", 11, 9, 1, false, 'K'),
    TANNERY("tannery", "craft_lane", 10, 8, 1, false, 'N'),
    GRANARY("granary", "craft_lane", 10, 10, 0, false, 'G'),
    STABLES("stables", "cart_yard_and_sheds", 13, 9, 1, false, 'E'),
    SHRINE("shrine", "shrine_rise", 11, 11, 1, false, 'R'),
    WATCHTOWER("watchtower", "outskirts", 7, 7, 1, false, 'W'),
    COTTAGE("cottage", "residential", 9, 8, 2, true, 'c'),
    TWO_STOREY_HOUSE("two_storey_house", "residential", 11, 9, 3, true, 'H'),
    FARMHOUSE_BARN("farmhouse_barn", "farms", 13, 10, 2, true, 'f'),
    WATERMILL("watermill", "farms", 11, 9, 1, false, 'M'),
    YSOLDE_COTTAGE("ysolde_cottage", "cart_yard_and_sheds", 9, 8, 1, true, 'Y'),
    SHABBY_SHED("shabby_shed", "cart_yard_and_sheds", 6, 6, 0, true, 's'),

    // Tiers 2-4 architectural types (§16a)
    GATE_TOWER("gate_tower", "walls", 9, 9, 1, false, 'D'),
    GUILD_HALL("guild_hall", "guild_quarter", 17, 15, 0, false, 'U'),
    TEMPLE("temple", "temple_rise", 17, 21, 1, false, 'P'),
    WAREHOUSE("warehouse", "river_port", 15, 9, 0, false, 'w'),
    QUAY("quay", "river_port", 17, 13, 0, false, 'q'),
    KEEP("keep", "citadel_heights", 27, 27, 6, true, 'C'),
    CIVIC_HALL("civic_hall", "high_town", 27, 27, 0, false, 'O'),
    TENEMENT("tenement", "main_avenue", 13, 11, 6, true, 'L'),
    FISH_MARKET("fish_market", "harbour_quarter", 9, 6, 0, false, 'k'),

    // Reserved transport lots (§16f, §16i; TODO(transport))
    TRAIN_HALT("train_halt", "outskirts", 27, 20, 0, false, 'h'),
    TRAIN_STATION("train_station", "gate_yard", 47, 24, 0, false, 'X'),
    SUBWAY_ENTRANCE("subway_entrance", "residential", SubwayStation.WIDTH, SubwayStation.LENGTH, 0, false, 'v'),
    AIRPORT("airport", "outskirts", Airport.WIDTH, Airport.DEPTH, 0, false, 'J'),
    /** The third continent's cities (§36f): the airship itself lies over the back of the lot. */
    AIRSHIP_DOCK("airship_dock", "outskirts", com.projectzero.transport.AirshipDock.WIDTH, com.projectzero.transport.AirshipDock.DEPTH, 0, false, 'z'),
    /** The fourth continent's towns and cities (§36m): the back half of the lot is water, and the ferry lies there. */
    FERRY_DOCK("ferry_dock", "harbour_quarter", com.projectzero.transport.AirshipDock.WIDTH, com.projectzero.transport.AirshipDock.DEPTH, 0, false, 'Y'),
    /** The third continent's temple towns and cities (§36f): the ropes leave by the back of the lot. */
    CABLE_STATION("cable_station", "outskirts", com.projectzero.transport.CableLine.WIDTH, com.projectzero.transport.CableLine.DEPTH, 0, false, 'y'),
    // Tier 3 mid-century city (§16j)
    APARTMENT_BLOCK("apartment_block", "main_avenue", 15, 12, 10, true, 'a'),
    OFFICE_BLOCK("office_block", "main_avenue", 13, 13, 0, false, 'o'),
    DEPARTMENT_STORE("department_store", "market_square", 21, 17, 0, false, '$'),
    SHOP_ROW("shop_row", "main_avenue", 17, 10, 3, true, 'r'),
    CLINIC("clinic", "high_town", 15, 11, 6, false, '+'),
    // Tier 2 market town (§16j): clock tower on the square, half-timber and brick row houses, alchemist
    CLOCK_TOWER("clock_tower", "market_square", 11, 11, 0, false, 'Q'),
    ROW_HOUSE("row_house", "residential", 9, 10, 3, true, 'b'),
    ALCHEMIST_SHOP("alchemist_shop", "craft_square", 11, 9, 1, false, 'y'),
    // Tier 3 city landmarks (§16j)
    CITY_HALL("city_hall", "market_square", 29, 21, 0, false, 'Z'),
    AUCTION_HOUSE("auction_house", "market_square", 23, 19, 0, false, '@'),
    ARENA("arena", "outskirts", 41, 41, 0, false, '%'),
    // Tier 4 modern capital (§16j)
    SKYSCRAPER("skyscraper", "main_avenue", 19, 19, 0, false, '^'),
    GRAND_HQ("grand_hq", "high_town", 27, 27, 0, false, '&'),
    CATHEDRAL("cathedral", "temple_rise", 27, 47, 1, false, 't'),
    RESEARCH_INSTITUTE("research_institute", "high_town", 25, 21, 0, false, 'i'),
    LOTUS_PARK("lotus_park", "park", 27, 23, 0, false, 'l'),
    /** Towns and cities of the second and third continents (§46): a koi pond with its bridge, and a pavilion behind it. */
    KOI_GARDEN("koi_garden", "park", 25, 25, 0, false, 'x'),
    // The old houses of the first continent's towns (§48), drawn by OldTownHouses; keep them together and in this order
    LANTERNSTAIR("lanternstair_house", "residential", 17, 17, 4, true, 'u'),
    BROADEAVE("broadeave_lodge", "residential", 19, 16, 3, true, 'u'),
    CROOKRIDGE("crookridge_house", "residential", 19, 17, 4, true, 'u'),
    THREESKIRT("threeskirt_hall", "residential", 21, 20, 3, true, 'u'),
    MOSSWAIN("mosswain_lodge", "residential", 21, 18, 4, true, 'u'),
    THRESHWICK("threshwick_mill", "farms", 25, 19, 3, true, 'u'),
    RUSHWATER("rushwater_house", "farms", 23, 18, 5, true, 'u'),
    UNDERWAY("underway_house", "residential", 25, 18, 5, true, 'u'),
    RIMEHEARTH("rimehearth_lodge", "residential", 21, 18, 5, true, 'u'),
    TWINSPIRE("twinspire_perch", "high_town", 27, 21, 4, true, 'u'),
    GILDENMOOR("gildenmoor_manor", "high_town", 29, 22, 6, true, 'u'),
    WHITLOW("whitlow_house", "high_town", 41, 34, 8, true, 'u');

    private final String id;
    private final String defaultDistrict;
    private final int baseWidth;
    private final int baseDepth;
    private final int bedSlots;
    private final boolean hasWaypoint;
    private final char mapChar;

    BuildingType(String id, String defaultDistrict, int baseWidth, int baseDepth,
                 int bedSlots, boolean hasWaypoint, char mapChar) {
        this.id = id;
        this.defaultDistrict = defaultDistrict;
        this.baseWidth = baseWidth;
        this.baseDepth = baseDepth;
        this.bedSlots = bedSlots;
        this.hasWaypoint = hasWaypoint;
        this.mapChar = mapChar;
    }

    public String id() { return id; }
    public String defaultDistrict() { return defaultDistrict; }
    public int baseWidth() { return baseWidth; }
    public int baseDepth() { return baseDepth; }
    public int bedSlots() { return bedSlots; }
    public boolean hasWaypoint() { return hasWaypoint; }
    public char mapChar() { return mapChar; }

    /** Flat-roofed modern buildings (Tier 3-4): drawn in their own style, not the old-town window and pane pass. */
    public boolean isModern() {
        return switch (this) {
            case APARTMENT_BLOCK, OFFICE_BLOCK, DEPARTMENT_STORE, SHOP_ROW, CLINIC, CITY_HALL, AUCTION_HOUSE, ARENA,
                 SKYSCRAPER, GRAND_HQ, RESEARCH_INSTITUTE, LOTUS_PARK -> true;
            default -> false;
        };
    }

    /** How far above the lot floor this building may reach (the structure piece's clip box). */
    public int heightAbove() {
        return switch (this) {
            case SKYSCRAPER -> 150;
            case GRAND_HQ -> 196;
            case CATHEDRAL -> 72;
            case CLOCK_TOWER -> 50;
            case KEEP, AIRSHIP_DOCK, FERRY_DOCK -> 56;
            case CABLE_STATION -> 32;
            case TWINSPIRE -> 50;
            default -> 42;
        };
    }

    public boolean isTransportLot() {
        return this == TRAIN_HALT || this == TRAIN_STATION || this == SUBWAY_ENTRANCE || this == AIRPORT || this == AIRSHIP_DOCK || this == FERRY_DOCK
                || this == CABLE_STATION;
    }

    /**
     * Local lot coordinates {lx, lz} of the block just outside this building's door, matching where each recipe in
     * {@link BuildingRecipes} calls {@code placeDoor}. lz = -1 is in front of the front wall, lz = d behind the back
     * wall. Keep in step with the recipes: the planner lays each house's footpath from here.
     */
    public int[] doorOutsideLocal(int w, int d) {
        return switch (this) {
            case INN_TAVERN -> new int[]{(w - 5) / 2, -1};
            case SHOP_HOUSE, COTTAGE, TENEMENT -> new int[]{2, -1};
            case SMITHY -> new int[]{(w / 2) / 2, -1};
            case CARPENTER, TANNERY -> new int[]{(w - 4) / 2, -1};
            case FARMHOUSE_BARN -> new int[]{3, -1};
            case WATERMILL -> new int[]{w / 2, d};
            case YSOLDE_COTTAGE -> new int[]{w / 2 + 1, -1};
            case TEMPLE -> new int[]{w / 2 - 1, -1};
            case TRAIN_STATION, TRAIN_HALT -> new int[]{stationDoorX(w, d), -1};
            case RUSHWATER -> new int[]{16, -1};
            case TWINSPIRE -> new int[]{18, -1};
            default -> new int[]{w / 2, -1};
        };
    }

    /** A station's front doors are in line with its ticket gate; with its tracks running on to one side, that is not the lot's middle. */
    private int stationDoorX(int w, int d) {
        com.projectzero.transport.StationTemplate t =
                com.projectzero.transport.StationTemplate.forLot(this == TRAIN_STATION, w, d);
        return t != null && t.gateTown != null ? t.gateTown[0] : w / 2;
    }

    public static BuildingType byId(String id) {
        for (BuildingType t : values()) {
            if (t.id.equals(id)) return t;
        }
        return COTTAGE;
    }
}
