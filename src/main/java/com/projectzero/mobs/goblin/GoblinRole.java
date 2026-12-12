package com.projectzero.mobs.goblin;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;

/** Pack roles for the Goblin family. */
public enum GoblinRole {
    CUTTER("goblin_cutter"),
    SLINGER("goblin_slinger"),
    HEXER("goblin_hexer"),
    TOTEM_BEARER("goblin_totem_bearer");

    private final String id;
    private final ResourceLocation texture;

    GoblinRole(String id) {
        this.id = id;
        this.texture = ProjectZero.id("textures/entity/kin/" + id + ".png");
    }

    public String id() {
        return id;
    }

    public ResourceLocation texture() {
        return texture;
    }
}
