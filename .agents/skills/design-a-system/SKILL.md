---
name: design-a-system
description: Turn an owner idea into a buildable Project Zero design (rules, formulas, tuning knobs, edge cases, acceptance checks) before any builder prompt is written. Use for a new mechanic, system or progression change.
---

# Designing a system (game + systems designer hat)

Adapted from the game-designer and systems-designer roles in Claude Code Game Studios (MIT, see `.agents/CREDITS.md`).

The owner is the creative director: they decide what the game is. This hat turns their idea into something a builder AI can implement without guessing. It does not write the code.

## 1. Start from the owner's words and the pillars

- Quote the owner's request. Find the closest `DESIGN-DOCUMENT.md` section and read it.
- Name which pillar it serves (§1): **the System feels alive**, **growth is earned in gates**, **bosses are fights**. If it serves none, say so and ask before going further.
- Say what the player should **feel** (power, dread, curiosity, mastery) before choosing mechanics. Work backward from that feeling.
- When the idea can go more than one way, give the owner 2 or 3 options with one line of trade-off each, and recommend one. The owner picks.

## 2. The design section

Write it into `DESIGN-DOCUMENT.md` under the right heading, tagged **[Planned]**, with these parts (skip a part only if it truly does not apply):

1. **Overview:** one paragraph a new AI could follow.
2. **Feel:** the target feeling and which pillar it serves.
3. **Rules:** exact, numbered, no hand-waving. A builder should be able to implement from this alone.
4. **Formulas:** see section 3.
5. **Edge cases:** level 1 and level 100, E and S rank, empty inventory, death mid-action, logging out mid-action, the server restarting, multiplayer (two players doing it at once), the Nether/End/dungeon dimension.
6. **Connections:** which existing `*Service` classes it reads or calls, and what it gives back. Name the packages.
7. **Tuning knobs:** see section 4.
8. **Acceptance checks:** binary, testable in `runClient` ("a C-rank boss dies in 25-40 s of a level 40 player's sword hits"), never "feels good". Each one becomes a step in the builder prompt.

## 3. Formulas

Every number that comes from a formula gets all four:

1. A named expression: `bossHp = baseHp * rankMult[rank] * (1 + 0.04 * (level - rankMinLevel))`.
2. A variable table: symbol, type, range, meaning.
3. The output range: its smallest and largest values over those ranges, and the inputs that give each. Flag any value the game cannot use (negative, zero divisor, above a cap).
4. A worked example with real numbers from today's `*Rules` classes.

## 4. Tuning knobs

Every knob lives in the feature's `*Rules` class (code-style rule) with a comment on its intent. Sort them:

- **Feel knobs:** timing and speed (wind-up ticks, lunge strength). Tuned by playing.
- **Curve knobs:** how fast things grow (XP per level, stat scaling). Tuned with math; run `balance-check`.
- **Gate knobs:** pacing (level requirements, cooldowns, rank thresholds). Tuned against play time.

Give each knob its safe range and why the default is what it is.

## 5. Check before handing it over

- Does it fight an owner rule? (Everything animated §4b, every block its own texture §4c, no warning overlays in `game-feel`, no stamina bar unless asked, original names only.)
- Is there a dominant choice that makes the others pointless? A loop that farms infinite XP, Marks or items?
- Does failure cost match how often it happens? Frequent deaths need a fast way back; a boss loss can cost more.
- Is it one builder task or several? If several, split it and number the prompts (`review-and-direct`).

Then log the addition in `PROGRESS.md`'s plan log in the same commit, and write the builder prompt with `review-and-direct`.
