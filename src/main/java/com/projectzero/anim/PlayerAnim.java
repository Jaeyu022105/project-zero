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
    DRAW_LIGHT(5), DRAW_MEDIUM(7), DRAW_HEAVY(9), MAP_CHART(16),
    // Appended to preserve the ordinals already used by SkillVisualPacket.
    SKILL_CURSED_EDGE(16), SKILL_COLOSSUS_BREAKER(16), SKILL_IRON_KNUCKLE(12),
    SKILL_RICOCHET_BOLT(14), SKILL_RIPOSTE_STANCE(18), SKILL_AEGIS_BASTION(20),
    SKILL_TEMPEST_CALL(20), SKILL_PACK_HOWL(18), SKILL_SOLAR_CATACLYSM(24),
    SKILL_SOUL_SHACKLE(20), SKILL_SECOND_WIND(18), SKILL_BLOODLUST(18),
    SKILL_DASH(10), SKILL_SHADOW_STEP(14),
    INTERACT_BLOCK(12), INTERACT_ENTITY(12), PLACE_BLOCK(14),
    // Magic (MAGIC-COMBAT-PLAN §9c). Held poses (charge, ward) run long and are replaced or cancelled.
    CAST_OPEN_WAND(8), CAST_WAND_FLICK(12), CAST_WAND_BACKHAND(12), CAST_WAND_PUSH(14),
    CAST_CHARGE_WAND(600), CAST_OPEN_STAFF(10), CAST_CHARGE_STAFF(600), CAST_STAFF_THRUST(18),
    CAST_BACKLASH(14), CAST_SNAP(12), CAST_BLINK(10), CAST_REPULSE(14),
    WARD_RAISE(1200), WARD_PERFECT(10), WARD_BREAK(20),
    // Souls melee overhaul & dodge roll (DESIGN-DOCUMENT.md §26a).
    // TODO(claude-art): draw full-body poses for all 15 Souls combat & dodge animations below.
    DODGE_ROLL(10), BACKSTEP(8),
    HEAVY_SLASH_1(18), HEAVY_SLASH_2(18), HEAVY_SPIN(22), HEAVY_CHARGE(40), HEAVY_SLAM(24),
    FLAT_BLADE_GUARD(16), LIGHT_THRUST(12), JUMP_ATTACK(14), PLUNGE_ATTACK(18),
    WHIP_LASH(14), SCYTHE_REAP(18), DAGGER_FLURRY(10), SPEAR_SWEEP(16),
    // Per-weapon movesets (owner playtest 2026-12-14), poses from tools/anim/weapon_poses.py.
    SWORD_CUT_DIAG(14), SWORD_CUT_RISE(14), SWORD_LUNGE(14), SWORD_OVERHEAD(20), SWORD_LEAP_CLEAVE(24),
    BLADE_CUT_FLAT(11), BLADE_CUT_BACK(11), BLADE_SPIN_CUT(18), BLADE_CROSS_CUT(16), BLADE_DASH_CUT(16),
    KATANA_DRAW(14), KATANA_KESA(14), KATANA_RISE(14), KATANA_OVERHEAD(20), KATANA_FLASH(24),
    RAPIER_LUNGE(11), RAPIER_DOUBLE(12), RAPIER_FLICK(10), RAPIER_RISING(14), RAPIER_FLECHE(18),
    SPEAR_THRUST(13), SPEAR_OVERHEAD(20), SPEAR_DRIVE(16), SPEAR_SKEWER(24), DAGGER_SLASH(9),
    DAGGER_STAB_LOW(9), DAGGER_SPIN(14), DAGGER_POUNCE(20),
    // Legendary classes and the Sword Cultivator line (§31). Appended: the ordinal goes over the network.
    SKILL_SEVERING_DRAW(22), SKILL_HEAVEN_PARTING_ARC(26), SKILL_SANCTUM_HYMN(22), SKILL_VOW_OF_TEN_LIGHTS(24),
    SKILL_HEAVEN_SCORNING_PALM(22), SKILL_BLOOD_DEMON_ASCENSION(22), SKILL_SWORD_FLIGHT(14), SKILL_MYRIAD_SWORD_ARRAY(20),
    // Mace and shield (§32b), poses from tools/anim/weapon_poses.py. Appended: the ordinal goes over the network.
    MACE_CHOP(14), MACE_BACKHAND(14), MACE_CRESCENT(16), MACE_LEAP_SLAM(24), MACE_SHIELD_BASH(12), MACE_PIVOT_SWEEP(18),
    // Boxing (bare fists and worn gauntlets only; WEAPON_FIST is the jab), the strikes worn gauntlets add to a
    // weapon's combo, and hitting with an item that is no weapon (§26a). Appended: the ordinal goes over the network.
    BOX_CROSS(9), BOX_HOOK(10), BOX_UPPERCUT(12), BOX_CHARGE(40),
    GAUNTLET_CROSS(11), GAUNTLET_HOOK(13), GAUNTLET_POMMEL(14), GAUNTLET_SHOULDER(18),
    ITEM_SWAT(11), ITEM_BACKSWAT(11), ITEM_BONK(17),
    // Double daggers, then the Adept and Master moves of each weapon family (§26a), poses from
    // tools/anim/mastery_poses.py. Appended: the ordinal goes over the network. Keep attacks together up to HEAVY_METEOR.
    TWIN_RIGHT(10), TWIN_LEFT(10), TWIN_SCISSOR(12), TWIN_FANG(12), TWIN_WHIRL(16), TWIN_DIVE(22), TWIN_RUSH(12),
    TWIN_FLURRY(14), TWIN_CYCLONE(17),
    BOX_BACKFIST(12), BOX_TWIN_PALM(14), DAGGER_RAKE(12), DAGGER_SHADOWTURN(15), BLADE_WHEEL(16), BLADE_CRESCENT_MOON(20),
    KATANA_SWALLOW(17), KATANA_PASSING(21), RAPIER_TRIAD(14), RAPIER_FINAL_BOW(17), SPEAR_WHEEL(19), SPEAR_RAIN(24),
    WHIP_SERPENT(17), WHIP_THUNDER(20), CHOP_UPROOT(21), CHOP_AVALANCHE(26), HEAVY_UPHEAVAL(29), HEAVY_METEOR(36),
    // Weapon arts: what a Master's full art gauge releases (§26a "mastery"), same generator. Appended; keep arts together.
    ART_BOX(32), ART_DAGGER(29), ART_TWIN(33), ART_BLADE(35), ART_KATANA(40), ART_RAPIER(32), ART_SPEAR(36),
    ART_WHIP(34), ART_CHOP(42), ART_HEAVY(50);

    public final int ticks;

    PlayerAnim(int ticks) {
        this.ticks = ticks;
    }

    /**
     * The value to send for an attack: this animation plus the wind-up and active ticks it really runs with,
     * so every client can land the drawn strike on the tick that hits ({@code client.anim.PoseTiming}).
     */
    public int packMove(int windup, int active) {
        return ordinal() | Math.min(255, windup) << 12 | Math.min(255, active) << 20;
    }

    /** A punch of the bare-handed chain, drawn with both fists in first person. */
    public boolean isBoxing() {
        return this == WEAPON_FIST || this == BOX_CROSS || this == BOX_HOOK || this == BOX_UPPERCUT
                || this == BOX_BACKFIST || this == ART_BOX;
    }

    /** A double dagger move: the off hand has a blade of its own to draw, trail and wrist-cock. */
    public boolean isTwin() {
        return ordinal() >= TWIN_RIGHT.ordinal() && ordinal() <= TWIN_CYCLONE.ordinal() || this == ART_TWIN;
    }

    /** A weapon art: the move a Master's full art gauge turns the charged attack into. */
    public boolean isArt() {
        return ordinal() >= ART_BOX.ordinal() && ordinal() <= ART_HEAVY.ordinal();
    }

    /** A strike with the worn gauntlet, shoulder or pommel while a weapon is in the main hand: no blade ribbon. */
    public boolean isGauntletStrike() {
        return this == GAUNTLET_CROSS || this == GAUNTLET_HOOK || this == GAUNTLET_POMMEL || this == GAUNTLET_SHOULDER;
    }

    public static PlayerAnim byId(int id) {
        PlayerAnim[] all = values();
        return id >= 0 && id < all.length ? all[id] : SLASH;
    }

    /** Which body animation a skill behavior plays, or null for none. */
    public static @Nullable PlayerAnim forBehavior(ResourceLocation behavior) {
        return switch (behavior.getPath()) {
            case "cursed_edge" -> SKILL_CURSED_EDGE;
            case "colossus_breaker" -> SKILL_COLOSSUS_BREAKER;
            case "iron_knuckle" -> SKILL_IRON_KNUCKLE;
            case "ricochet_bolt" -> SKILL_RICOCHET_BOLT;
            case "riposte_stance" -> SKILL_RIPOSTE_STANCE;
            case "aegis_bastion" -> SKILL_AEGIS_BASTION;
            case "tempest_call" -> SKILL_TEMPEST_CALL;
            case "pack_howl" -> SKILL_PACK_HOWL;
            case "solar_cataclysm" -> SKILL_SOLAR_CATACLYSM;
            case "soul_shackle" -> SKILL_SOUL_SHACKLE;
            case "second_wind" -> SKILL_SECOND_WIND;
            case "bloodlust" -> SKILL_BLOODLUST;
            case "dash" -> SKILL_DASH;
            case "shadow_step" -> SKILL_SHADOW_STEP;
            case "severing_draw" -> SKILL_SEVERING_DRAW;
            case "heaven_parting_arc" -> SKILL_HEAVEN_PARTING_ARC;
            case "sanctum_hymn" -> SKILL_SANCTUM_HYMN;
            case "vow_of_ten_lights" -> SKILL_VOW_OF_TEN_LIGHTS;
            case "heaven_scorning_palm" -> SKILL_HEAVEN_SCORNING_PALM;
            case "blood_demon_ascension" -> SKILL_BLOOD_DEMON_ASCENSION;
            case "sword_flight" -> SKILL_SWORD_FLIGHT;
            case "myriad_sword_array" -> SKILL_MYRIAD_SWORD_ARRAY;
            default -> null;
        };
    }
}
