---
name: balance-check
description: Check Project Zero numbers for outliers, dead zones, infinite loops and dominant choices (combat time-to-kill per rank, XP and level curve, Marks economy, loot, weapon classes). Use when tuning or reviewing any *Rules class.
---

# Balance check (systems designer hat)

Adapted from the balance-check skill in Claude Code Game Studios (MIT, see `.agents/CREDITS.md`).

## 0. No data means no verdict

List the inputs you need and mark each FOUND or ABSENT. If a section's inputs are absent, write **NOT ASSESSED: no data** for it and name what is missing. Never estimate a number you could not read, and never report "balanced" because there was nothing to check. A clean result is only clean if something was actually compared.

## 1. Pick the domain

- **Combat:** player damage per weapon class and skill at each level band, mob and boss health by rank, time-to-kill both ways, poise and parry windows.
- **Progression:** XP per level (`LevelingRules`, `XpRewards`), XP per gate rank, stat points and soft caps (`StatEffects`), job and skill unlocks.
- **Economy:** every way Marks and items enter (faucets: bounties, selling parts, chests) and leave (sinks: shop, repairs, rerolls, Awakening Stones) in `EconomyRules`, `BountyRules`, `MaterialRules`, the shop data.
- **Loot:** chest and drop rates by rank, shard and accessory odds, surge bonuses in `GateRules`.

## 2. Read the sources

- The `*Rules` classes for the domain (`find src -name '*Rules.java'`), plus data JSON under `src/main/resources/data/projectzero/`.
- The target from `DESIGN-DOCUMENT.md`: the stated intent, ranges and comments ("about 3 hits to kill an E-rank player"). A value with no stated target is listed as **no target, not judged**, not called an outlier.

## 3. Checks

- **Compare each value to its target.** Outside the range = outlier row.
- **Time-to-kill table:** rows = rank E..S at its typical player level, columns = basic sword, best weapon class, best skill. Boss fights should stay in the Souls range (long enough to learn patterns, not a sponge); ordinary gate mobs should die in a few hits at the right level.
- **Dead zones and spikes:** walk the level curve 1..100. Flag any band where nothing new unlocks for a long stretch, or where one level jumps power far more than its neighbours.
- **Dominant options:** a weapon class, skill, shield or job that is better than another in every column. Name what the weaker one should be best at instead.
- **Unkillable states:** stacks of armor weight, parry window, regen and shields that let a player or boss take no net damage.
- **Loops:** any way to turn a resource into more of itself (sell X, buy X cheaper; farm a respawning mob that gives gate XP; break-and-replace a block for XP). Treat a loop as critical.
- **Faucet vs sink:** Marks per hour of normal play against what a player wants to buy at that rank. Savings should grow, but not so fast that the shop stops mattering.

## 4. Report

```
## Balance check: <domain>  (date)
Sources: <files read>   Missing: <files or targets not found>
Verdict: OK / CONCERNS / BROKEN / NOT ASSESSED

### Outliers
| Value | File:line | Now | Target | Fix |

### Tables (TTK, curve, faucets/sinks)

### Dominant options and loops

### Values with no target (not judged)
```

Fixes change numbers in the `*Rules` class with a new intent comment, never a hardcoded number in game logic. Write the result into the HANDOFF session log.
