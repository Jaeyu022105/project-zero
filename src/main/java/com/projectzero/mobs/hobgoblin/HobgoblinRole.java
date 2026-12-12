package com.projectzero.mobs.hobgoblin;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;

/** Squad roles for the Hobgoblin family. */
public enum HobgoblinRole {
    SHIELDBEARER("hobgoblin_shieldbearer"),
    SPEARMAN("hobgoblin_spearman"),
    CAPTAIN("hobgoblin_captain");

    private final String id;
    private final ResourceLocation texture;

    HobgoblinRole(String id) {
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
