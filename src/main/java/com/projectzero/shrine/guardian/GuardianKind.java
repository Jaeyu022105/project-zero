package com.projectzero.shrine.guardian;

import com.projectzero.ProjectZero;
import com.projectzero.shrine.ShrineContent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/** The three creatures that can be found but never taught (DESIGN-DOCUMENT §28c). */
public enum GuardianKind implements StringRepresentable {
    MOSS_SHELL_SLEEPER("moss_shell_sleeper", 0x70E8BE),
    LANTERNWHALE("lanternwhale", 0x74F0E2),
    HOARFANG("hoarfang", 0xA8D4FF);

    private final String id;
    public final int color;

    GuardianKind(String id, int color) {
        this.id = id;
        this.color = color;
    }

    @Override public String getSerializedName() { return id; }
    public ResourceLocation entityId() { return ProjectZero.id(id); }
    public Component title() { return Component.translatable("entity.projectzero." + id); }

    public EntityType<? extends GuardianEntity> entity() {
        return switch (this) {
            case MOSS_SHELL_SLEEPER -> ShrineContent.MOSS_SHELL_SLEEPER.get();
            case LANTERNWHALE -> ShrineContent.LANTERNWHALE.get();
            case HOARFANG -> ShrineContent.HOARFANG.get();
        };
    }

    public Item token() {
        return switch (this) {
            case MOSS_SHELL_SLEEPER -> ShrineContent.SHELL_SCALE.get();
            case LANTERNWHALE -> ShrineContent.WHALE_SONG.get();
            case HOARFANG -> ShrineContent.CLOUD_FANG.get();
        };
    }

    public static @Nullable GuardianKind byName(String raw) {
        for (GuardianKind k : values()) if (k.id.equals(raw)) return k;
        return null;
    }
}
