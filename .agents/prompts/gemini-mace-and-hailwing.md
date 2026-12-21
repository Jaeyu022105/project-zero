# Gemini task: mace and shield moveset, and the Hailwing's entity (code only)

Read `AGENTS.md`, `GEMINI.md`, `HANDOFF.md` and **DESIGN-DOCUMENT.md §32b and §32d** first; they are the spec. The usual rules apply: build with the JDK 21 path (`Downloads\project-zero-leftovers\build-main.bat`), test in a loaded world, commits authored by Jaeyu022105 with no co-author or AI lines, no new dependencies, numbers in the feature's `*Rules` class. **No art**: models, textures, poses and animation are Claude's. Leave `TODO(claude-art)` where a pose or model is needed and use the nearest existing pose or a placeholder renderer until then.

## Part 1: the mace and shield (§32b)

1. `WeaponClass`: add `MACE("mace", "Mace")`. In `WeaponClassRules`, vanilla `MaceItem` (both lookups, lines ~158 and ~186) resolves to `MACE` instead of `HAMMER`. Give `MACE` its own `Stats` row: one-handed, a little faster than the hammer, same guard-break poise against blocking targets (the `HAMMER || ...` guard-break check must include `MACE`). Keep the off hand free for `HunterShieldItem`.
2. `data/projectzero/movesets/mace.json` in the same format as `hammer.json`:
   - `light_1` short overhead chop (ARC ~100°), `light_2` rising backhand (ARC ~120°), `light_3` wide flat crescent (ARC 150°), chained 1→2→3→1.
   - `heavy`: run-up leap into an overhead slam, plus a small RING shock (radius ~2) that staggers. Use the heavy hit recipe (§29b) the same way `hammer.json`'s slam does.
   - `running`, `jumping`, `plunge`: like the hammer's, a touch faster.
   - Poses: reuse `HEAVY_SLASH_1`, `HEAVY_SLASH_2`, `HEAVY_SLAM`, `HEAVY_SPIN` for now and add `TODO(claude-art): mace poses`.
3. **Shield bash:** attacking while guarding with a shield in the off hand runs a new move `shield_bash` (short CONE, high knockback, low damage, about 0.4 s). A hit opens a riposte window of 10 ticks on the target, using the same riposte path as a parry (`ParryService`). Add the `shield_bash` key to `MoveSet` (optional, default none) so other one-handed sets can use it later; only `mace.json` sets it now.
4. **Pivot sweep:** a light attack within 8 ticks after a dodge roll ends runs `pivot_sweep` (RING, 360°, `body_spin_deg` 360). Add an optional `after_roll` key to `MoveSet` the same way.
5. Without a shield the mace works the same, minus the bash.

## Part 2: the Hailwing's entity (§32d)

1. `WyrmKind.HAILWING`: a four-winged drake of the Crystal Tundra, Ice Cathedral and Rimewatch heights; frost breath in short puffs (reuse Rimecrest's frost breath attack with a shorter cone), the six usual habits plus `SNOW_ROLL`. Same growth stages, taming and riding as the other kinds (`AbstractWyrmEntity`).
2. `HailwingDrakeEntity extends AbstractWyrmEntity`, registered, spawn egg, natural spawns and nests like Rimecrest (`WyrmNestFeature`, §31d), favourite food raw cod/salmon.
3. Flight: four wings give steadier lift. In `WyrmRules`, slightly more lift per speed and a little less stamina per flap than Rimecrest.
4. Renderer: register it with `WyrmRenderer` on Rimecrest's rig until Claude's 4-wing rig lands; Claude adds the second wing pair in `tools/mobs/wyrms.py`, `WyrmRigs` and `WyrmModel`.

## Test

- Hold a vanilla mace with a Hunter shield: the light chain runs 3 hits, heavy leaps and slams with the shock ring, guard plus attack bashes and a following hit ripostes, roll plus attack spins.
- A mace hit on a blocking hobgoblin shieldbearer breaks its guard as the hammer did.
- `/summon projectzero:hailwing_drake`, all growth stages: walks, flies, breathes frost, nests in the tundra.
- Write a HANDOFF entry and mark §32b and §32d `[Built, code]` (art still Claude's).
