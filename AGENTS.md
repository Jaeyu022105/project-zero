# AGENTS.md — Project Zero

Shared instructions for every AI agent working on this repo (Claude, Gemini, Codex, Copilot...). Agent-specific notes live in `CLAUDE.md` and `GEMINI.md`; both defer to this file.

## 1. Read first

1. `PROGRESS.md`: one page on what's done, in progress and next, plus the log of plan additions.
2. `HANDOFF.md`: what exists now, known gaps, session logs.
3. `DESIGN-DOCUMENT.md`: the game design and where it is going.
4. `.agents/rules/`: code style and workflow rules.
5. `.agents/skills/`: step-by-step playbooks. Pick the one that fits your task.

## 2. Project facts

- Minecraft **1.21.1**, Forge **52.1.0**, Java **21**, official Mojang mappings. Mod id `projectzero`, package `com.projectzero`.
- Build: `gradlew build`. Play test: `gradlew runClient`. (Windows: `gradlew.bat`.)
- Owner: Jaime (GitHub `Jaeyu022105`). Repo: `Jaeyu022105/project-zero`. Working clone: `C:\Users\Jaime\Downloads\project-zero`.

## 3. Hard rules

- **No `Co-Authored-By` or AI attribution lines in commits or PRs.**
- Do not change Minecraft or Forge versions, or add a library, without asking the owner.
- Server is authoritative. Validate every client packet on the server.
- Do not copy names, characters, art or text from Solo Leveling or any existing game. Inspired by, never copied.
- Update `HANDOFF.md` (session log + any stale reference section) at the end of every task.
- Keep `PROGRESS.md` current: move finished and started work between its lists, and when the owner adds to the plan, log it there in the same commit as the `DESIGN-DOCUMENT.md` change.

## 4. Roles

The owner works with several AI chats at once. One acts as **adviser/reviewer**: it critiques work and writes the exact instructions ("commands") for the builder chats. Builder chats implement. If you are a builder, follow the reviewer's instructions, but push back with reasons when something conflicts with this file or the design doc.

**Art ownership (owner, 2026-12-03):** Codex/ChatGPT builders do code only: no textures, models, GUI art or visual design. Where art is needed, leave a `TODO(claude-art)` marker; Claude draws and polishes it. Gemini art still goes through Claude's review (DESIGN-DOCUMENT §17b).

## 4a. Studio roles (hats)

Ideas from Claude Code Game Studios (MIT, `.agents/CREDITS.md`): a game team has roles, and each role has a playbook. We do not run one agent per role. Each role is a hat that one of our AIs wears, and the skill is its playbook.

| Role | Who wears it | Skill |
|---|---|---|
| Creative director (final say on what the game is and how it feels) | The owner | — |
| Game and systems designer (rules, formulas, tuning knobs) | Claude | `design-a-system` |
| Level designer (gate dungeons, arenas, structures) | Claude | `design-gate-layout` |
| Producer and lead (scope, builder prompts, reviews) | Claude | `review-and-direct` |
| Gameplay programmer (big feature builds) | Codex, Gemini | `forge-mod-dev`, `add-game-content` |
| Art director and technical artist (textures, models, FX, UI art) | Claude (Gemini art goes through Claude's review) | `pixel-art-style`, `system-ui-style`, `game-feel` |
| Audio director and sound designer | Claude plans, the owner approves tracks | `sound-and-music` |
| Balance | Claude | `balance-check` |
| QA (smoke test, test cases, bug reports) | Whoever built it runs it; Claude checks | `playtest-and-bugs` |

A feature goes through the hats in this order: design (owner idea → `design-a-system`, owner approves) → prompt (`review-and-direct` with a scope check) → build (Codex or Gemini) → art and sound (Claude, at the `TODO(claude-art)` markers) → QA (`playtest-and-bugs`) → owner sign-off. Skip the hats a change does not need.

## 4b. Owner rule: everything is animated

Every movement of the player is animated in third **and** first person: walk, run, jump, land, crouch, idle, turn, attacks and skills. Every mob we add, in dungeons or the overworld, ships with a full movement and attack animation set and a blood type. The specifics are in `.agents/skills/game-feel/SKILL.md` §8.

**Every item and every action gets its own animation.** Bare hands box, swords chain slashes, pickaxes peck, shovels scoop, and so on. When you add an item, give it its own key set in `PlayerPoses` and map it in `PlayerPoses.forHeld`. Never leave it on the generic `TAP` fallback.

## 4c. Owner rule: every block is its own thing

Every block and item gets its own texture, drawn for its material. Nothing of a different nature shares a texture, and a recolor does not count as a new one. Custom non-cube shapes are welcome when they fit the feel. Details and the allowed exceptions are in `DESIGN-DOCUMENT.md` §17a; `python tools/textures/check_unique.py` must pass before an art pass is done.

## 5. Skills index (`.agents/skills/`)

| Skill | Use it when |
|---|---|
| `forge-mod-dev` | Writing or fixing any Java/Gradle code for this mod |
| `add-game-content` | Adding a job, skill, title, stat effect, mob or gate type |
| `review-and-direct` | Acting as the reviewer: critiquing work and writing instructions for other chats |
| `handoff-update` | Ending a task: updating `HANDOFF.md` and the design doc |
| `system-ui-style` | Building any screen, HUD or [System] message |
| `game-feel` | Making a skill, attack, boss move or mob animation feel weighty and readable (Souls timing + hit juice, Minecraft-safe) |
| `pixel-art-style` | Drawing or reviewing original 16x16 Project Zero textures |
| `design-a-system` | Turning an owner idea into a buildable design (rules, formulas, tuning knobs, acceptance checks) |
| `design-gate-layout` | Planning a gate dungeon, red-gate world, boss arena or structure layout |
| `balance-check` | Checking numbers in `*Rules` classes: time-to-kill, XP curve, Marks economy, loot, dominant options |
| `playtest-and-bugs` | Smoke testing a build, writing test cases and playtest notes, reporting bugs |
| `sound-and-music` | Planning or adding sounds, ambience and music |

Each skill is a folder with a `SKILL.md` (YAML front matter `name` + `description`, then instructions). Claude Code and Gemini CLI both read this format.

## Owner rule: references are inspiration, not copies (2026-12-18)

When the owner sends reference clips or pictures (builds, terrain, mobs, moves), make our own version that people can see was inspired by it, but that no one would call a copy and that doesn't insult the original creator.

- **Keep** the idea that makes the reference good: its scale, overall shape or composition, mood and the way it sits in the land. Similar enough that the inspiration shows is fine.
- **Change at least three** of: main palette (materials and colours), signature motif (the one detail people remember it by), layout or proportions, added features of our own, setting (biome, story role). Say which ones you changed when you report.
- **Never** copy block for block, import or trace a schematic, reuse a preset, datapack or config, or use the creator's names, logos, text, characters or watermark.
- **Tie it to our world**: give it our own name and a reason to exist in Project Zero (a gate stone, a ruin of a lost people, a lookout for gate watchers).
- **Write it down**: the design doc entry names which reference inspired it and what we changed (see DESIGN-DOCUMENT §15b for the format).

## Worldgen rule: features only read nearby chunks

A feature may only read and write the 3x3 chunks around its origin chunk. `level.getBiome(pos)` (or getBlockState) farther out crashes the server ("Requested chunk unavailable during world generation"), which shows up in game as "connection lost". To check biomes farther away, never read biomes through the level; ask the generator's biome source: `ctx.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), level.getLevel().getChunkSource().randomState().sampler())`.

Structure pieces (`StructurePiece.postProcess`) follow the same rule: only read and write inside the `box` they are given, grown by one chunk. A helper that reads the ground at a far spot (a lamp, a bench, a prop) must be skipped when its footprint doesn't touch `box`. Town props broke this on 2026-12-13 and world creation crashed.
