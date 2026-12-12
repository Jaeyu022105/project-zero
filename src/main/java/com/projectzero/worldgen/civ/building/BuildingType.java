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
    QUAY("quay", "river_port", 17, 9, 0, false, 'q'),
    KEEP("keep", "citadel_heights", 27, 27, 6, true, 'C'),

    // Reserved transport lots (§16f, §16i; TODO(transport))
    TRAIN_HALT("train_halt", "outskirts", 11, 7, 0, false, 'h'),
    TRAIN_STATION("train_station", "gate_yard", 21, 13, 0, false, 'X'),
    SUBWAY_ENTRANCE("subway_entrance", "residential", 9, 7, 0, false, 'v'),
    AIRPORT("airport", "outskirts", 160, 48, 0, false, 'J');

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

    public boolean isTransportLot() {
        return this == TRAIN_HALT || this == TRAIN_STATION || this == SUBWAY_ENTRANCE || this == AIRPORT;
    }

    public static BuildingType byId(String id) {
        for (BuildingType t : values()) {
            if (t.id.equals(id)) return t;
        }
        return COTTAGE;
    }
}
