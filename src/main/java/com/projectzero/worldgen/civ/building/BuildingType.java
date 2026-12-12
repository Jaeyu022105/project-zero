package com.projectzero.worldgen.civ.building;

/**
 * All settlement building types supported by the Project Zero modular building kit
 * (DESIGN-DOCUMENT.md §16a).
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
    SHABBY_SHED("shabby_shed", "cart_yard_and_sheds", 6, 6, 0, true, 's');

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

    /**
     * Local lot coordinates {lx, lz} of the block just outside this building's door, matching where each recipe in
     * {@link BuildingRecipes} calls {@code placeDoor}. lz = -1 is in front of the front wall, lz = d behind the back
     * wall. Keep in step with the recipes: the planner lays each house's footpath from here.
     */
    public int[] doorOutsideLocal(int w, int d) {
        return switch (this) {
            case INN_TAVERN -> new int[]{(w - 5) / 2, -1};
            case SHOP_HOUSE, COTTAGE -> new int[]{2, -1};
            case SMITHY -> new int[]{(w / 2) / 2, -1};
            case CARPENTER, TANNERY -> new int[]{(w - 4) / 2, -1};
            case FARMHOUSE_BARN -> new int[]{3, -1};
            case WATERMILL -> new int[]{w / 2, d};
            case YSOLDE_COTTAGE -> new int[]{w / 2 + 1, -1};
            default -> new int[]{w / 2, -1};
        };
    }

    public static BuildingType byId(String id) {
        for (BuildingType t : values()) {
            if (t.id.equals(id)) return t;
        }
        return COTTAGE;
    }
}
