---
name: playtest-and-bugs
description: Verify a Project Zero build in game (smoke test, feature test cases, playtest notes) and write clear bug reports. Use after any builder AI finishes, before calling a feature done, or when the owner reports a bug.
---

# Playtest and bugs (QA hat)

Adapted from the qa-tester role and the smoke-check, playtest-report and bug-report skills in Claude Code Game Studios (MIT, see `.agents/CREDITS.md`).

Whoever builds runs these; Claude checks the result. If you cannot run Minecraft (Claude's sandbox cannot reach Forge's maven), say so and give the owner the steps instead of claiming it works.

## 1. Smoke test (every build, about 5 minutes)

`gradlew build`, then `gradlew runClient`, new creative world, then:

1. The game reaches the title screen and loads a new world without errors in the log.
2. Press K: the status window opens and shows level and stats.
3. `/pz gate spawn C MEDIUM`: the rift draws; walk in, the dungeon builds, monsters spawn.
4. Kill the boss (`/effect give @s strength 1 255` is fine): shard drops, exit rift opens, you return.
5. J opens skills; cast one; mana drops and the cooldown shows.
6. Swing a sword and a pickaxe in first and third person (F5): both are animated.
7. Raise a hunter shield and take a hit: the guard pose and block work.
8. M opens the world map; the minimap draws in the top right.
9. Save and quit, reload: level, job, gear and backpack contents are still there.
10. The log has no new `ERROR` or repeated `WARN` from `projectzero`.

Any failure here blocks the feature. Add a smoke step when a new core system lands.

## 2. Test cases for the feature

Turn each acceptance check from the design (`design-a-system` §2.8) into:

```
Test: <id> <short name>
Before: <world state, level, rank, items>
Steps: 1. ... 2. ... 3. ...
Expect: <what must be true>
Pass if: <one yes/no condition>
```

Always include the unhappy paths: dying mid-action, logging out mid-action, a second player doing it at the same time (open to LAN), the wrong dimension, a full inventory, and loading a world saved before this change.

If an acceptance check is not measurable ("should feel snappy"), rewrite it as a number or a yes/no before testing, and tell the reviewer.

## 3. Playtest notes

For feel and balance, play it like a player, not a tester. Write down:

- What you expected versus what happened.
- Where you were confused, bored or frustrated, and for how long.
- Time to clear, times you died, and what killed you.
- One thing that felt great, so the next change keeps it.

Put the notes in the HANDOFF session log under **Verification Executed**.

## 4. Bug report

```
Bug: <short title>
Severity: Crash / Blocker / Major / Minor / Cosmetic
How often: always / often / once
Build: <commit hash>, single player or server
Steps:
  1. ...
Expected: ...
Actual: ...
Evidence: log lines (latest.log or crash-reports/), screenshot path
Guess: <suspected class or packet, clearly marked as a guess>
```

Crash and Blocker bugs go in HANDOFF "Known Gaps, Critical / Blocking". Others go in the matching priority list. When a bug is fixed, add a step to the test cases so it is checked next time.
