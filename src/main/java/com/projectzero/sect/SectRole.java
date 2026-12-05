package com.projectzero.sect;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * All Hanging Mist Sect NPC roles plus structure marker post roles ({@link #STEPS_FOOT},
 * {@link #STILLNESS_SEAT}) that Claude's monastery structures place without spawning an NPC.
 */
public enum SectRole {
    GATEKEEPER("gatekeeper", true),
    SECT_MASTER("sect_master", true),
    ELDER_OF_STEPS("elder_of_steps", true),
    ELDER_OF_PALM("elder_of_palm", true),
    ELDER_OF_STILLNESS("elder_of_stillness", true),
    ELDER_OF_STAFF("elder_of_staff", true),
    SENIOR_DISCIPLE("senior_disciple", true),
    OUTER_DISCIPLE("outer_disciple", true),
    HERBALIST("herbalist", true),
    SCRIPTURE_KEEPER("scripture_keeper", true),
    STEPS_FOOT("steps_foot", false),
    STILLNESS_SEAT("stillness_seat", false);

    private final String id;
    private final boolean spawnsNpc;
    private final ResourceLocation texture;

    SectRole(String id, boolean spawnsNpc) {
        this.id = id;
        this.spawnsNpc = spawnsNpc;
        this.texture = ProjectZero.id("textures/entity/sect/" + id + ".png");
    }

    public String id() {
        return id;
    }

    public boolean spawnsNpc() {
        return spawnsNpc;
    }

    public ResourceLocation texture() {
        return texture;
    }

    public String titleKey() {
        return "sect.projectzero.role." + id;
    }

    public static @Nullable SectRole byId(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String lower = raw.toLowerCase(Locale.ROOT);
        for (SectRole r : values()) {
            if (r.id.equals(lower) || r.name().equalsIgnoreCase(lower)) {
                return r;
            }
        }
        return null;
    }

    public static SectRole byOrdinal(int ord) {
        SectRole[] all = values();
        return ord >= 0 && ord < all.length ? all[ord] : OUTER_DISCIPLE;
    }
}
