# Codex task 9: backpacks drawn on the player (two stages)

You are a builder agent on **Project Zero**, a Minecraft 1.21.1 Forge mod.

## Setup
```
cd C:\Users\Jaime\Downloads\pz-codex-4
git fetch origin
git switch -c codex/9-worn-backpack origin/codex/8-weapon-weight
```
Read `AGENTS.md` (§4b), `HANDOFF.md` (last 3 logs), skills `forge-mod-dev`, `game-feel` (§8), `handoff-update`. Study `client/GauntletLayer.java` and how `ClientModEvents` registers it and its layer definitions, how `ClientWornGear` learns what other players wear, `client/anim/Joints`, and Codex 7's backpack code.

## Rules
Commit only as `git -c user.name=Jaeyu022105 -c user.email=Jaeyu022105@users.noreply.github.com commit` with no AI lines. Push only to `codex/9-worn-backpack`, never force-push. Build with Java 21 (`$env:JAVA_HOME = "C:\Users\Jaime\AppData\Roaming\.minecraft\runtime\java-runtime-delta\windows\java-runtime-delta"; .\gradlew.bat build --no-daemon`), never commit a failing build. Original art only, drawn with Pillow in `tools/textures/backpacks.py`.

## Stage 1: worn backpack model
- A `BackpackLayer` render layer (same approach as `GauntletLayer`) that draws the equipped backpack on the player's back, attached to the body so it follows our animated torso, for wide and slim skins. Three looks: leather satchel (small flap bag, one strap), hunter's pack (bigger, bedroll on top), rank pack (large, pelt trim, a monster crystal glowing on the flap). A 64x32 texture per pack.
- Other players see it too: sync the equipped backpack the same way worn gauntlets are synced to other clients.
- It must not clip with chestplates (sit a little further out when armor is worn) and is hidden on invisible players.
**Checkpoint 1:** build, commit `feat(client): backpacks on the player's back`, push. Past about 60% of budget? Go to Finish.

## Stage 2: motion
- The pack bounces slightly with each step, sways when turning, and settles on landing (small rotations on the layer, driven by limb swing and fall distance), per `game-feel` §8.
- A soft leather rustle sound when opening the backpack with B.
**Checkpoint 2:** build, commit `feat(client): backpack sway and sounds`, push.

## Finish
Append `### Session Log — 2026-11-29 (Codex 9: worn backpacks)` to `HANDOFF.md` (changes, build result, say plainly you couldn't test in game, and what to check in `runClient`: third person F5, with and without a chestplate, walking and jumping). Update `PROGRESS.md` and `DESIGN-DOCUMENT.md` §12. Commit `docs: handoff for Codex 9`, push, reply with stages done and budget left.
