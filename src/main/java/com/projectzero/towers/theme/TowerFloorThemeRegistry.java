package com.projectzero.towers.theme;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry of {@link TowerFloorTheme} implementations referenced by {@code data/projectzero/towers/*.json}.
 */
public final class TowerFloorThemeRegistry {
    private TowerFloorThemeRegistry() {}

    private static final Map<String, TowerFloorTheme> THEMES = new LinkedHashMap<>();

    static {
        register(new RootcellarFloorTheme());
        register(new FloodedHallFloorTheme());
        register(new ThornBarracksFloorTheme());
        register(new FrostGalleryFloorTheme());
        register(new ThornCrownFloorTheme());
    }

    public static void register(TowerFloorTheme theme) {
        THEMES.put(theme.id(), theme);
    }

    public static TowerFloorTheme getOrDefault(String id) {
        TowerFloorTheme theme = id == null ? null : THEMES.get(id);
        return theme != null ? theme : THEMES.get(RootcellarFloorTheme.ID);
    }
}
