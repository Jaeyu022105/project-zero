package com.projectzero.gates.hidden.rules;

import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of all pluggable Hidden Dungeon rule rooms (DESIGN-DOCUMENT.md §9).
 * Add new rule rooms here so ordinary hidden sections can roll them automatically.
 */
public final class HiddenRuleRoomRegistry {
    private HiddenRuleRoomRegistry() {}

    private static final Map<String, HiddenRuleRoom> ROOMS = new LinkedHashMap<>();

    static {
        register(new TurnedFacesRoom());
        register(new StillWaterRoom());
        register(new LowArchRoom());
    }

    public static void register(HiddenRuleRoom room) {
        ROOMS.put(room.id(), room);
    }

    public static @Nullable HiddenRuleRoom get(String id) {
        return id == null ? null : ROOMS.get(id);
    }

    public static Collection<HiddenRuleRoom> all() {
        return List.copyOf(ROOMS.values());
    }

    public static List<String> ids() {
        return List.copyOf(ROOMS.keySet());
    }

    /**
     * Picks the ordered sequence of rule rooms for a Hidden Section.
     * The Kneeling Court always uses the scripted order: Turned Faces -> Still Water -> Low Arch.
     */
    public static List<HiddenRuleRoom> pickRooms(RandomSource random, boolean kneelingCourt) {
        if (kneelingCourt) {
            return List.of(
                    ROOMS.get(TurnedFacesRoom.ID),
                    ROOMS.get(StillWaterRoom.ID),
                    ROOMS.get(LowArchRoom.ID)
            );
        }
        List<HiddenRuleRoom> list = new ArrayList<>(ROOMS.values());
        // Deterministic Fisher-Yates shuffle using the slot's RandomSource
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Collections.swap(list, i, j);
        }
        return list;
    }
}
