package com.projectzero.gates.red;

import com.projectzero.gates.red.world.ColonnadeWorld;
import com.projectzero.gates.red.world.QuietAfterWorld;
import com.projectzero.gates.red.world.UndersideWorld;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The code behind each red gate world, by the id of its JSON. A world needs one line here and one JSON file. */
public final class RedWorlds {
    private RedWorlds() {}

    private static final Map<String, RedWorld> BY_ID = new LinkedHashMap<>();

    static {
        add(new ColonnadeWorld());
        add(new UndersideWorld());
        add(new QuietAfterWorld());
    }

    private static void add(RedWorld world) { BY_ID.put(world.id(), world); }

    /** Never null: a world that no longer exists falls back to the Colonnade. */
    public static RedWorld byId(String id) {
        RedWorld w = BY_ID.get(id);
        return w != null ? w : BY_ID.get(RedWorldRegistry.DROWNED_COLONNADE);
    }

    public static boolean has(String id) { return BY_ID.containsKey(id); }

    public static List<RedWorld> all() { return List.copyOf(BY_ID.values()); }
}
