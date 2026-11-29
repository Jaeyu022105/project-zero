# Codex task 8: backpack screen fix, then weighty weapon attacks (two stages)

You are a builder agent on **Project Zero**, a Minecraft 1.21.1 Forge mod. Two stages only.

## 0. Setup

Work in `C:\Users\Jaime\Downloads\pz-codex-4` (never in `C:\Users\Jaime\Downloads\project-zero`):
```
cd C:\Users\Jaime\Downloads\pz-codex-4
git fetch origin
git switch -c codex/8-weapon-weight origin/codex/7-backpacks
```
Read: `AGENTS.md` (§4b), `HANDOFF.md` (last 3 session logs), `.agents/rules/*.md`, skills `forge-mod-dev`, `game-feel` (all of it, especially §1 phases and the player wind-up rule), `system-ui-style`, `handoff-update`. Look at `client/anim/` (`PlayerPoses`, `PlayerAnimEvents`, `Joints`), the backpack menu/screen from Codex 7, and `combat/`.

## Rules

- **Commit only as the owner, with no AI lines:** `git -c user.name=Jaeyu022105 -c user.email=Jaeyu022105@users.noreply.github.com commit -m "..."`. No `Co-authored-by`, no mention of Codex or any AI.
- Push only to `codex/8-weapon-weight`. Never push to `main` or `claude/*`, never force-push.
- Build with Java 21, never commit code that doesn't build:
  ```
  $env:JAVA_HOME = "C:\Users\Jaime\AppData\Roaming\.minecraft\runtime\java-runtime-delta\windows\java-runtime-delta"
  .\gradlew.bat build --no-daemon
  ```
- Server is authoritative. Numbers in `*Rules`. No warning overlays (game-feel rule): weight comes from the body, the weapon and sound.

## Stage 1: backpack screen (owner's screenshot)

Pressing B opens the backpack, but the **player inventory section is empty**: no inventory or hotbar slots are drawn under the "Inventory" label, so items can't be moved in. The "Inventory" label is also drawn through the divider line (looks struck through). One backpack slot shows a solid grey square. Fix it: draw the 27 inventory + 9 hotbar slots in the same System style and make sure they're real menu slots at the drawn positions (shift-click both ways), move the label above its divider, and fix the grey square (likely the hover highlight drawn wrong, or a slot background bug). Check all three sizes (9, 18, 27) and a small GUI scale.
**Checkpoint 1:** build, commit `fix(equipment): backpack screen shows the player inventory`, push. Past about 50% of your budget? Skip to "Finish".

## Stage 2: weapons with weight

The owner: "the weapons feel like they have no weight, no wind-up or anticipation." Today the swing plays after the hit, so there's nothing to anticipate.

1. **Delay the hit to the strike frame.** On left-click with a melee weapon, the client starts the attack animation and **does not hit yet**; at the strike frame it sends the attack (target entity id) to the server, which checks reach, line of sight, the attack-strength cooldown and that the attacker still holds the same item, then applies the normal vanilla attack (`player.attack(target)`), so enchantments, crits, sweep and our skills all still work. Block-breaking stays instant.
2. **Wind-up by weapon weight** in a `WeaponFeelRules` table (ticks): bare hand 1, dagger/short 2, sword 3, trident/spear 4, axe 6, mace/heavy 8. Modded or unknown weapons fall back by attack speed attribute. Player wind-ups stay short (game-feel: 2 to 6 ticks; heavies may go a bit over).
3. **The animation for each weapon class**, in third and first person (`PlayerPoses` key sets): anticipation (weight shifts back, weapon draws back, slight crouch, elbows coil), a fast strike with a short forward lunge on heavies, an overshoot follow-through, and a slower recovery. Sword combos alternate directions (keep the existing chain). The axe swing from Codex 7 gets the longer draw-back over the shoulder.
4. **Juice at impact:** a swish sound at the strike frame (pitch lower for heavy weapons), and a brief hit-stop on hit using the existing `HitFeelRenderer` / screen shake settings, scaled by weight.
5. Cancelling: switching item or taking a heavy hit during the wind-up cancels the swing (no hit).
**Checkpoint 2:** build, commit `feat(combat): weapon wind-ups and strike-frame hits`, push.

## Finish (always)

1. `HANDOFF.md`: append `### Session Log — 2026-11-29 (Codex 8: backpack screen, weapon weight)` (changes, build result, say plainly you couldn't test in game, and what to check in `runClient`: each weapon's feel, hits landing at the strike frame, multiplayer-safe validation).
2. `PROGRESS.md`, and `DESIGN-DOCUMENT.md` if the combat design changed: note the strike-frame hit rule.
3. Commit `docs: handoff for Codex 8`, push. Reply with stages done, commits, build result and roughly how much budget is left.
