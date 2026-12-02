package com.projectzero.anim;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Player body animations for skills. The ordinal goes over the network (SkillVisualPacket kind ANIM,
 * rgb = ordinal, ticks = duration). Poses live client-side in {@code client.anim.PlayerPoses}.
 * Timing follows the game-feel skill: short wind-up, snappy strike, a held end pose, then return.
 */
public enum PlayerAnim {
    SLASH(12), SLAM(14), PUNCH(10), THROW(10), GUARD(16), CAST_UP(16), NOVA(18), PUSH(14), ROAR(16), DASH(10),
    BOND_CRYSTAL(18), INTERACT(10), BACKPACK_OPEN(12),
    WEAPON_FIST(8), WEAPON_DAGGER(10), WEAPON_SWORD(14), WEAPON_SWORD_BACK(14),
    WEAPON_TRIDENT(16), WEAPON_AXE(20), WEAPON_MACE(24), WEAPON_HEAVY(20),
    // TODO(claude-art): placeholder guard/parry/riposte/shield-bash/run-slash/draw durations until per-weapon poses exist.
    GUARD_RAISE(12), PARRY_DEFLECT(10), RIPOSTE(18), SHIELD_BASH(12), RUN_SLASH(14),
    DRAW_LIGHT(5), DRAW_MEDIUM(7), DRAW_HEAVY(9), MAP_CHART(16);

    public final int ticks;

    PlayerAnim(int ticks) {
        this.ticks = ticks;
    }

    public static PlayerAnim byId(int id) {
        PlayerAnim[] all = values();
        return id >= 0 && id < all.length ? all[id] : SLASH;
    }

    /** Which body animation a skill behavior plays, or null for none. */
    public static @Nullable PlayerAnim forBehavior(ResourceLocation behavior) {
        return switch (behavior.getPath()) {
            case "cursed_edge" -> SLASH;
            case "colossus_breaker" -> SLAM;
            case "iron_knuckle" -> PUNCH;
            case "ricochet_bolt" -> THROW;
            case "riposte_stance", "aegis_bastion" -> GUARD;
            case "tempest_call", "pack_howl" -> CAST_UP;
            case "solar_cataclysm" -> NOVA;
            case "soul_shackle" -> PUSH;
            case "second_wind", "bloodlust" -> ROAR;
            case "dash", "shadow_step" -> DASH;
            default -> null;
        };
    }
}
