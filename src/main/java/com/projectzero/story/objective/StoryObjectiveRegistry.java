package com.projectzero.story.objective;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry mapping JSON {@code objective_type} ids to {@link StoryObjectiveHandler} instances.
 */
public final class StoryObjectiveRegistry {
    private StoryObjectiveRegistry() {}

    private static final Map<String, StoryObjectiveHandler> HANDLERS = new ConcurrentHashMap<>();

    static {
        register(new TalkToObjectiveHandler());
        register(new ReachObjectiveHandler());
        register(new HuntObjectiveHandler());
        register(new ClearGateObjectiveHandler());
        register(new ReachLevelObjectiveHandler());
        register(new HaveFlagObjectiveHandler());
        register(new ItemObjectiveHandler());
        register(new CompleteBountyObjectiveHandler());
        register(new EnterGateObjectiveHandler());
        register(new EnterHiddenObjectiveHandler());
        register(new HiddenTrialObjectiveHandler());
        register(new TowerFloorObjectiveHandler());
        register(new JobAdvancedObjectiveHandler());
    }

    public static void register(StoryObjectiveHandler handler) {
        if (handler == null || handler.id() == null || handler.id().isEmpty()) return;
        HANDLERS.put(handler.id().trim().toUpperCase(Locale.ROOT), handler);
    }

    public static @Nullable StoryObjectiveHandler get(String id) {
        if (id == null || id.isEmpty()) return null;
        return HANDLERS.get(id.trim().toUpperCase(Locale.ROOT));
    }
}
