#!/usr/bin/env python3
"""Which magic circles each casting monster opens (DESIGN-DOCUMENT 38), and the roof attacks of the den bosses.

Writes data/projectzero/enemy_glyphs/<mob>.json and enemy_attacks/<boss>/<roof attack>.json.
The designs themselves are drawn by tools/textures/enemy_glyphs.py.

    python3 tools/mobs/enemy_glyphs.py
"""
import json
from pathlib import Path

DATA = Path(__file__).resolve().parents[2] / "src/main/resources/data/projectzero"


def g(at, radius, **kw):
    return {"at": at, "radius": radius, **kw}


def feet(r, **kw): return g("feet", r, **kw)
def over(r, h=1.2, **kw): return g("overhead", r, height=h, **kw)
def back(r, **kw): return g("back", r, **kw)
def front(r, **kw): return g("front", r, **kw)
def fan(r, n, dist, **kw): return g("fan", r, count=n, dist=dist, **kw)
def orbit(r, n, dist, **kw): return g("orbit", r, count=n, dist=dist, **kw)
def cage(r, n=3, **kw): return g("cage", r, count=n, **kw)
def on(part, r, along=1.0, **kw): return g("weapon", r, part=part, along=along, **kw)
def target(r, **kw): return g("target", r, **kw)
def above(r, h=5.0, **kw): return g("above_target", r, height=h, **kw)
def trail(r, n, step, **kw): return g("trail", r, count=n, dist=step, **kw)


# mob: (design, core colour, edge colour, {attack: circles})
CASTERS = {
    # ---- den bosses
    "hravane": ("hoar", "FFFFFF", "7AD0FF", {
        "frost_lances": [front(1.8, count=2, dist=0.9), on("hand_r", 0.9)],
        "glacier_line": [feet(2.8), on("hand_r", 1.0)],
        "permafrost": [feet(5.0, wall=True, hold=6), over(2.2)],
        "white_step": [feet(2.6)],
        "call_the_hunt": [feet(3.4), back(2.6)],
        "hanging_winter": [feet(3.8, wall=True, hold=30), over(2.8, 1.4, count=2, dist=0.8, hold=30)],
        "whiteout": [feet(5.4, wall=True), over(2.8, 1.6), back(3.0, delay=6)],
    }),
    "caldrith": ("vigil", "FFE0C0", "C8283A", {
        "planted_vow": [feet(4.2, wall=True, hold=6), on("hand_r", 1.1)],
        "standing_vigil": [feet(3.6, wall=True, hold=30), over(2.8, 1.4, hold=30)],
    }),
    "izkarath": ("pyre", "FFF2C8", "FF6A1E", {
        "haul_in": [on("hand_l", 1.0)],
        "brand_the_floor": [feet(5.2, wall=True, hold=30), on("hand_r", 1.1)],
        "call_the_bailiffs": [feet(3.6), back(2.8)],
        "white_judgement": [over(3.2, 1.6, count=2, dist=0.9, hold=30), above(2.4, 7.0)],
        "all_debts_due": [feet(8.0, wall=True, hold=40), back(3.6, hold=40), over(3.0, 1.8, delay=8, hold=30)],
    }),
    "halvorn": ("timetable", "FFE9B0", "FF9A2E", {
        "lamp_swing": [on("hand_l", 1.1)],
        "closing_doors": [feet(3.4), front(1.9, count=2, dist=0.9)],
        "rush_hour": [feet(4.2, wall=True), over(2.4)],
        "stand_clear": [back(2.9), over(2.2, 1.6, delay=8)],
    }),
    "brondt": ("forge", "FFD08A", "FF5A1E", {
        "hammer_sweep": [on("hand_r", 1.0)],
        "hammer_fall": [on("hand_r", 1.2, count=2, dist=0.7), target(1.8)],
        "anvil_ring": [feet(5.2, wall=True, hold=6), on("hand_r", 1.1)],
        "furnace_breath": [front(1.9, count=3, dist=1.0, hold=16)],
        "ladle_throw": [on("hand_l", 1.0)],
        "open_vents": [feet(4.0), over(2.4)],
        "hanging_blades": [feet(3.6, wall=True, hold=30), over(2.8, 1.4, count=2, dist=0.8, hold=30)],
    }),
    "haesol": ("ledger", "FFD9A0", "D8262E", {
        "brush_sweep": [on("hand_r", 0.9)],
        "brush_stroke": [on("hand_r", 1.0, count=2, dist=0.6), trail(0.9, 4, 1.5)],
        "read_the_page": [back(2.9), over(2.6, 1.4)],
        "red_seal": [above(2.4, 5.5), on("hand_r", 0.8)],
        "ink_line": [on("hand_r", 0.9), trail(0.9, 7, 2.0)],
        "summon_bailiffs": [feet(3.6), back(2.4)],
        "ten_courts": [back(3.4, hold=10), orbit(0.8, 10, 3.4, hold=10), feet(4.4, wall=True)],
        "nailed_decree": [back(3.2, hold=40), fan(0.6, 5, 3.3, hold=40)],
    }),
    "aurelith": ("starchart", "FFFFFF", "8A7BFF", {
        "crown_lance": [on("hand_r", 1.3, count=3, dist=0.9)],
        "wing_shear": [back(2.6)],
        "comet_fan": [fan(0.8, 7, 3.2)],
        "falling_stars": [over(4.6, 2.2, hold=30), on("hand_r", 0.9)],
        "draw_constellation": [front(2.4), over(2.8, 1.6, delay=8)],
        "borrowed_cast": [back(3.2), feet(3.4)],
        "curtain_nova": [feet(6.5, wall=True, hold=8), over(4.0, 2.0, count=3, dist=1.0, hold=8), cage(3.4)],
        "balcony_stars": [back(3.4, hold=60), over(3.6, 2.0, hold=60), orbit(0.6, 8, 3.2)],
    }),
    "merrakhen": ("tomb", "FFF0B0", "F0A81E", {
        "sceptre_sweep": [on("sceptre_r", 1.0)],
        "sceptre_back": [on("sceptre_l", 1.0)],
        "lid_slam": [feet(4.6, wall=True)],
        "relic_volley": [fan(0.8, 5, 3.0)],
        "falling_treasure": [above(2.6, 6.5), on("sceptre_r", 0.9)],
        "wake_the_court": [feet(3.8), over(2.6, 1.6)],
        "court_spears": [back(3.4, hold=30), feet(4.0, wall=True)],
    }),
    "orvane": ("draft", "F4FBFF", "3E9BE8", {
        "compass_sweep": [on("staff_r", 1.0)],
        "ruler_fall": [on("staff_r", 1.1, count=2, dist=0.7), trail(0.8, 4, 1.6)],
        "straight_line": [front(1.6), trail(0.8, 8, 2.0)],
        "drawn_circle": [target(4.4), on("staff_r", 0.8)],
        "raise_walls": [feet(3.6, wall=True), on("staff_r", 0.9)],
        "redraft": [feet(6.0, hold=10), over(3.0, 1.8, count=2, dist=0.9), cage(2.8, 2)],
        "plotted_points": [back(2.9, hold=24), front(1.8, hold=24)],
    }),
    "corvelle": ("strings", "FFE6EA", "E0305A", {
        "finger_rake": [on("arm_r_fore", 0.8)],
        "finger_rake_back": [on("arm_l_fore", 0.8)],
        "string_pull": [on("arm_r_fore", 0.8), on("arm_l_fore", 0.8), target(1.6)],
        "spotlight": [above(2.6, 7.0)],
        "enter_the_cast": [over(3.2, 1.6), feet(3.2)],
        "curtain_fall": [over(4.4, 2.0, count=2, dist=1.0, hold=10), feet(5.0, wall=True)],
        "needlework": [back(3.0, hold=60), on("arm_r_fore", 0.9, hold=60), on("arm_l_fore", 0.9, hold=60), on("arm2_r_fore", 0.7, delay=6), on("arm2_l_fore", 0.7, delay=6)],
    }),
    "urzhak": ("warpaint", "FFC46A", "F0461E", {
        "staff_sweep": [on("core", 0.9, 0.5)],
        "staff_quake": [on("core", 0.9, 0.5), feet(4.2)],
        "walking_fire": [on("core", 1.0, 0.5), trail(1.0, 7, 2.0)],
        "ember_fan": [on("core", 0.9, 0.5), fan(0.6, 5, 2.6)],
        "war_call": [feet(3.8, wall=True), back(2.6)],
    }),
    # ---- monsters of the gates
    "pyre_cantor": ("pyre", "FFE6B0", "F0461E", {
        "three_names": [front(1.0), fan(0.4, 3, 1.5)],
        "call_the_roll": [feet(2.8, wall=True), over(1.4, 0.9)],
    }),
    "namebearer": ("ledger", "FFD9A0", "D8262E", {"call_name": [back(1.5), target(1.1)]}),
    "starhusk": ("eclipse", "FFFFFF", "9B6BFF", {"lent_light": [front(1.0, count=2, dist=0.6)], "star_drop": [on("hand_r", 0.7)]}),
    "voidhound": ("eclipse", "D8B8FF", "6A2BD8", {"blink_bite": [feet(1.5), target(1.5)]}),
    "rift_magus": ("arcane", "FFFFFF", "9A6BFF", {
        "frost_lance": [back(1.7, style="frost"), fan(0.45, 3, 1.7, style="frost")],
        "sun_orbfall": [feet(2.2, style="sun"), above(2.2, 6.0, style="sun")],
        "storm_chain": [over(1.9, 0.8, count=2, dist=0.5, style="storm"), feet(1.8, style="storm")],
        "orb_nova": [feet(3.2, wall=True), cage(1.6), orbit(0.45, 6, 1.8)],
    }),
    "goblin_hexer": ("hex", "E8C8FF", "9A2BD0", {"curse": [target(1.3), feet(1.1)]}),
    "spire_examiner": ("arcane", "FFFFFF", "6A8BFF", {
        "arcane_lance": [back(1.3)],
        "star_volley": [fan(0.4, 5, 1.6)],
        "sundering_ring": [feet(3.0, wall=True), over(1.4, 0.8)],
    }),
    "duskborn_spellblade": ("hex", "F0D8FF", "8A3BE0", {
        "dusk_lance": [back(1.2)],
        "spell_edge": [on("weapon", 0.7, 0.8, count=2, dist=0.5)],
        "spell_edge_2": [on("weapon", 0.7, 0.8, count=2, dist=0.5)],
    }),
    "hexweaver": ("web", "F0E0FF", "A03BD8", {"hex_bolt": [front(1.1), over(1.5, 0.8)]}),
    "orc_bonecaller": ("bones", "F4F0D8", "7CCB6A", {"raise_bone_shield": [feet(2.2, wall=True), orbit(0.45, 5, 1.7)]}),
    "hollow_chorister": ("hymn", "E8FBFF", "5AB8D8", {"chorister_hymn": [back(1.4), over(1.5, 0.7, count=3, dist=0.45)]}),
    "glyph_warden": ("geomancy", "FFF0C0", "D89A3A", {
        "glyph_sweep": [front(1.6)],
        "rune_slam": [feet(3.4, wall=True)],
    }),
    "last_magistrate": ("tide", "E0FFFA", "1EB8B0", {
        "sentence": [above(2.4, 6.0), back(2.4)],
        "tide_verdict": [feet(4.6, wall=True), over(2.6, 1.2)],
        "weighing": [back(2.6), orbit(0.8, 2, 2.8)],
    }),
    "stormthread_serpent": ("storm", "FFFFFF", "5AC8FF", {"lightning_arcs": [target(1.8), front(1.7, count=2, dist=0.9)]}),
    "vowless_banneret": ("warpaint", "FFE0A0", "C83232", {"rally_cry": [feet(3.0, wall=True)]}),
    "mist_wraith": ("soul", "E8FFFF", "6AB8C8", {"mist_wail": [front(1.0, count=3, dist=0.6), feet(1.6)]}),
    "scalekin_brood_priest": ("blight", "E8FFC0", "6AC83A", {"lay_clutch": [feet(2.0), orbit(0.4, 4, 1.5)]}),
    "rime_husk": ("frost", "FFFFFF", "7AD0FF", {"frost_breath": [front(0.8, count=2, dist=0.6, hold=8)]}),
}

# boss: (attack, windup, signal, end pose, recover, weight, cooldown, first phase, sound of the wind-up)
ROOF = {
    "aurelith": ("balcony_stars", 24, 8, 26, 26, 30, 320, 1, "block.beacon.power_select"),
    "haesol": ("nailed_decree", 22, 8, 24, 26, 30, 320, 1, "block.bell.resonate"),
    "brondt": ("hanging_blades", 24, 8, 20, 26, 32, 300, 1, "block.blastfurnace.fire_crackle"),
    "merrakhen": ("court_spears", 22, 8, 20, 26, 32, 300, 1, "block.conduit.activate"),
    "orvane": ("plotted_points", 20, 8, 20, 24, 32, 280, 1, "block.beacon.activate"),
    "hravane": ("hanging_winter", 24, 8, 26, 26, 28, 320, 1, "block.powder_snow.step"),
    "caldrith": ("standing_vigil", 22, 8, 22, 24, 28, 420, 1, "block.bell.resonate"),
    "corvelle": ("needlework", 20, 8, 26, 26, 32, 300, 1, "block.note_block.harp"),
}


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")


def main():
    for boss, (name, windup, signal, end, recover, weight, cooldown, phase, sound) in ROOF.items():
        dump(DATA / f"enemy_attacks/{boss}/{name}.json", {
            "type": "melee", "windup": windup, "signal": signal, "strike": 4, "end_pose": end, "recover": recover, "reach": 1.5, "arc": 40,
            "damage": 0.0, "poise_damage": 0, "knockback": 0.0, "parryable": False, "ground_only": False, "lunge": 0.0,
            "min_range": 0, "max_range": 30, "weight": weight, "cooldown": cooldown, "min_phase": phase,
            "sounds": {"windup": f"minecraft:{sound}", "signal": "minecraft:block.amethyst_block.resonate",
                       "strike": "minecraft:entity.evoker.cast_spell", "impact": "minecraft:entity.player.attack.strong"}})
    for mob, (style, core, edge, attacks) in CASTERS.items():
        for a in attacks:
            if not (DATA / f"enemy_attacks/{mob}/{a}.json").exists():
                raise SystemExit(f"{mob} has no attack {a}")
        dump(DATA / f"enemy_glyphs/{mob}.json", {"style": style, "core": core, "edge": edge, "attacks": attacks})
    print(len(CASTERS), "casters,", sum(len(c[3]) for c in CASTERS.values()), "attacks with circles,", len(ROOF), "roof attacks")


if __name__ == "__main__":
    main()
