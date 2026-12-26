package com.projectzero.mobs.siren;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.RegistryObject;

/** The song's hold, and the wax that keeps it out. Their icons: tools/textures/siren_items.py. */
public final class SirenEffects {
    private SirenEffects() {}

    /** Amplifier 0 to 9: how hard the song pulls. Sent to the player's own game, which turns the wheel and the feet. */
    public static final RegistryObject<MobEffect> CALL = MythEffects.EFFECTS.register("siren_call", () -> new Plain(MobEffectCategory.HARMFUL, 0x4CE0CC));
    public static final RegistryObject<MobEffect> WAXED = MythEffects.EFFECTS.register("waxed_ears", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xE8B84A));

    /** Loads the class, so that both are registered in time. */
    public static void init() {}

    private static final class Plain extends MobEffect {
        Plain(MobEffectCategory category, int color) { super(category, color); }
    }
}
