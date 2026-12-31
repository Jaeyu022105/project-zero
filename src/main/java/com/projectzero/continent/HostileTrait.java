package com.projectzero.continent;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * What a continent's land does to a body that isn't ready for it (DESIGN-DOCUMENT §16g, §16k). Each trait shows as an
 * effect beside the inventory (level II in full, level I when a seal has halved it) and is kept off by its own ward.
 * Icons: tools/textures/continent_items.py.
 */
public enum HostileTrait {
    NONE(null, 0, 0),
    /** Second continent: mana drains away and comes back slowly. */
    MANA_PRESSURE("mana_pressure", 0x5A6CF0, 0x8FB8FF),
    /** Third continent, above the sea of clouds: stamina comes back slowly and sprinting costs more. */
    THIN_AIR("thin_air", 0xA8C4D8, 0xDFF4FF),
    /** Fourth continent, outdoors: the cold creeps in until it bites. */
    BITTER_COLD("bitter_cold", 0x7FD0F0, 0xFFB060);

    private final @Nullable String key;
    private final @Nullable RegistryObject<MobEffect> effect, ward;

    HostileTrait(@Nullable String key, int color, int wardColor) {
        this.key = key;
        this.effect = key == null ? null : MythEffects.EFFECTS.register(key, () -> new Plain(MobEffectCategory.HARMFUL, color));
        this.ward = key == null ? null : MythEffects.EFFECTS.register(key + "_ward", () -> new Plain(MobEffectCategory.BENEFICIAL, wardColor));
    }

    /** Loads the class in time for the effect registry. */
    public static void init() {}

    public @Nullable RegistryObject<MobEffect> effect() { return effect; }
    public @Nullable RegistryObject<MobEffect> ward() { return ward; }

    public Component text() { return Component.translatable(key == null ? "trait.projectzero.none" : "effect." + ProjectZero.MOD_ID + "." + key); }
    public Component description() { return Component.translatable("trait.projectzero." + (key == null ? "none" : key) + ".desc"); }
    public Component counter() { return Component.translatable("trait.projectzero." + (key == null ? "none" : key) + ".counter"); }

    private static final class Plain extends MobEffect {
        Plain(MobEffectCategory category, int color) { super(category, color); }
    }
}
