---
name: sound-and-music
description: Plan and add Project Zero sounds and music (attack signals, impacts, gate and dungeon ambience, boss themes, UI blips) with Forge 1.21.1 sound events. Use for any new sound, music track or audio review.
---

# Sound and music (audio director + sound designer hat)

Adapted from the audio-director and sound-designer roles in Claude Code Game Studios (MIT, see `.agents/CREDITS.md`).

Sound is how players learn boss rhythms (`game-feel` §2): every attack signal needs one. Keep the Minecraft feel: short, clear, a little crunchy, never cinematic soundtrack walls over the action.

## 1. Sound list first

Before adding files, write an event list for the feature:

| Event id | Trigger | Category | Variants | Pitch range | Range (blocks) | Notes |
|---|---|---|---|---|---|---|
| `boss.<boss>.signal_<move>` | last beat before the strike | hostile | 2 | 0.9-1.1 | 32 | must be heard behind you |

- Ids: `<group>.<thing>.<action>`, lowercase, like `gate.rift.surge`, `skill.shadow_step.cast`, `ui.system.notice`.
- Categories (`SoundSource`): hostile (mobs and bosses), player (your attacks and skills), ambient (gate hum, dungeon air), blocks, music, master for [System] UI blips.
- Every repeated sound gets 2-4 variants and a pitch range so it never sounds like a loop.
- **Blows go through `combat/sound/HitSounds`** (`DESIGN-DOCUMENT.md` §41), never a bare `playSound`: it picks weapon times surface, deals the takes and varies pitch and volume. A new mob needs its `sounds_like/<surface>` entity tag.
- Separate **charge**, **swing** and **impact** sounds; impact plays on the hit tick from the server at the victim (`game-feel` §3.8).

## 2. Ambience layers

For each dungeon world and red-gate world: a base loop (air, water, hum), 3-6 one-shots at random intervals (drips, distant growls, crystal chimes), and a change at the boss cavern (the base drops out, a low pulse comes in). The overworld gate rift hums within about 16 blocks and gets louder as it surges or breaks.

## 3. Music

- Short pieces in context, not wall-to-wall: a boss theme per boss (loops cleanly, can step up at phase 2), a dungeon-world theme played rarely like vanilla music, a quiet Association hub piece, a sting for level up and gate clear.
- Original only. No melodies, motifs or samples from Solo Leveling, Souls games or any other work, and no "in the style of <named composer>" prompts.
- AI music tools (for example ACE-Step, run on the owner's PC) are fine for drafts. Record the tool, its version, the model's license and the prompt in the HANDOFF session log, and check that the license allows use in a released mod. The owner approves every track before it ships.

## 4. Forge 1.21.1 wiring

- Files: `assets/projectzero/sounds/<group>/<name>.ogg`, Ogg Vorbis. **Mono** for anything positional (stereo files do not fade with distance); stereo is fine for music and UI.
- Register in `assets/projectzero/sounds.json` with `"subtitle": "subtitles.projectzero.<id>"`, and add that key to `en_us.json` (accessibility). Music entries use `"stream": true`.
- Register a `SoundEvent` per id with a `DeferredRegister<SoundEvent>` (`SoundEvent.createVariableRangeEvent(ProjectZero.id(id))`), in a `ModSounds` class.
- Play gameplay sounds from the server (`level.playSound(null, ...)`) so everyone nearby hears them; client-only for UI and personal feedback.
- Loudness: keep new sounds about as loud as similar vanilla ones. Boss signals may be a little louder; nothing should clip.

## 5. Review

Listen in game with music on and off, in a busy fight: can you tell each boss move apart with your eyes closed? Is any sound annoying the tenth time? Does the impact land on the hit, not before?
