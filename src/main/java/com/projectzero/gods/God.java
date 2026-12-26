package com.projectzero.gods;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** The four who still answer in the Nordic islands (DESIGN-DOCUMENT §36q). */
public enum God implements StringRepresentable {
    POSEIDON(0x3FC8D8, "tidecall"),
    THOR(0x9FC4FF, "stormfall"),
    ARES(0xE8563C, "warcry"),
    HEL(0xA4B4E0, "gravecall");

    public final int color;
    public final ResourceLocation skill;

    God(int color, String skill) {
        this.color = color;
        this.skill = ProjectZero.id(skill);
    }

    public String key() { return name().toLowerCase(Locale.ROOT); }
    @Override public String getSerializedName() { return key(); }
    public int bit() { return 1 << ordinal(); }

    /** The sea against the thunder, the war against the grave. */
    public God rival() {
        return switch (this) {
            case POSEIDON -> THOR;
            case THOR -> POSEIDON;
            case ARES -> HEL;
            case HEL -> ARES;
        };
    }

    public MutableComponent title() { return Component.translatable("entity.projectzero." + key()).withColor(color); }

    public EntityType<? extends GodEntity> entity() {
        return switch (this) {
            case POSEIDON -> GodContent.POSEIDON.get();
            case THOR -> GodContent.THOR.get();
            case ARES -> GodContent.ARES.get();
            case HEL -> GodContent.HEL.get();
        };
    }

    /** What this god sends after somebody it does not like. */
    public EntityType<?> beast() {
        return switch (this) {
            case POSEIDON -> ModEntities.BRINE_LANCER.get();
            case THOR -> ModEntities.WARG.get();
            case ARES -> ModEntities.VOWLESS_SWORN.get();
            case HEL -> ModEntities.RIME_HUSK.get();
        };
    }

    public static @Nullable God byKey(String key) {
        for (God g : values()) if (g.key().equals(key)) return g;
        return null;
    }
}
