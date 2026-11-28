# Procedural Lucky Blocks (Fabric 26.3)

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-brightgreen.svg)](https://fabricmc.net/)
[![Fabric API](https://img.shields.io/badge/Loader-Fabric-blue.svg)](https://fabricmc.net/)

So basically after I created my own data-driven lucky blocks mod (see link below), I thought: "Why not use the Minecraft's built-ins to mix them and create truly random and chaotic lucky blocks?" and then it also evolved into a sort of a counterpart to the first mod where instead of creating datapacks that contain fixed drops, it uses datapacks that contain drop generation algorithms.

---

A standalone, **block-only Fabric 26.3 Procedural Lucky Block mod** that synthesizes deterministic, multi-stage outcomes on the fly by scanning Minecraft's live loaded registries (blocks, items, entities, NBT structure templates, status effects, enchantments, particles, sounds, jukebox songs, and armor trims) — **and lets players and datapack creators add their own generator algorithms, custom archetypes, custom twists, and custom effect types**.

> **Looking for fixed-outcome datapack Lucky Blocks (including the Classic Lucky Blocks recreation)?** Check out the companion standalone mod [**Customizable Lucky Blocks**](https://github.com/weres0lenny/customizable-lucky-blocks).

---

## Highlights

- **100% Standalone & Block-Only**:
  - Craft the **Chaos Lucky Block** (`procedural_lucky_blocks:chaos_lucky_block`) using pure-vanilla ingredients: **4 Amethyst Shards + 4 Gold Ingots surrounding 1 Dropper** (`AGA / GDG / AGA`).
  - Break in Survival without Silk Touch—or trigger with Redstone—to unleash procedural chaos. **Silk Touch** preserves `procedural_lucky_blocks:chaos_data` (`luck` & optional `algorithm`) and `procedural_lucky_blocks:chaos_seed`!
  - Includes **Neutral**, **Lucky (+80)**, and **Unlucky (-80)** Chaos Lucky Blocks in the Creative tab.
- **Three Switchable Datapack Generator Algorithms** (hot-reloadable via `/reload`):
  - **`procedural_lucky_blocks:classic` (v1 Default)** — classic unsalted luck odds, unified palette, 12 archetypes, up to 1 twist.
  - **`procedural_lucky_blocks:expanded` (v2)** — luck-salted RNG, signature block/item pools, 3 palette strategies, 20 archetypes (including interactive challenges & anomalies), up to 2 stacked mutators.
  - **`procedural_lucky_blocks:vanilla_v3` ("Vanilla Alchemy v3")** — pure-vanilla synthesis combining 17 archetypes (custom data-component relics, rare wandering traders, redstone shrines/dispensers, dyed bundles/shulkers/pots, display sculptures) and 4 pure-vanilla twists without scripted minigames.
- **Add Your Own Archetypes, Twists & Effect Types**:
  - **Custom Datapack Archetypes** (`data/<ns>/procedural_lucky_blocks/archetype/*.json`) & **Custom Datapack Twists** (`data/<ns>/procedural_lucky_blocks/twist/*.json`) with dynamic theme placeholders (`{primary_block}`, `{chaos*3+4}`, `{primary_color}`, `{title}`, etc.) and conflict-free `auto_inject_into` rules!
  - **33 Built-in Composable Effect Types** (`procedural_lucky_blocks:effect_type` registry, including `sequence`, `delay`, `particles`, `sound`, `message`, `explode`, `command`, `run_function`, plus all 25 procedural stage engines) — plus Java registration via `ProceduralCustomRegistry`.
- **Configurable Stages (`1–12`) & Settings** in **Mod Menu** (`config/procedural_lucky_blocks.json`).
- **Deterministic Seeds, Clickable Chat Roll Codes & Player-Friendly Seed Decipherer**:
  - Copy Roll Codes from chat (`#<SEED>:L+40:C3:Avanilla_v3`), click `[Decipher]` for an easy-to-read step-by-step breakdown in plain English, or click `[Give Block]` to replay any roll identically!

---

## Documentation Guides

- [**How It Works**](docs/HOW_IT_WORKS.md) — Deep dive into `ProceduralCatalog`, `CatalogFilters`, seed & Luck mathematics, `ThemeVariables` & Extended Vanilla DNA, palette strategies, `classic` vs `expanded` vs `vanilla_v3`, and runtime safety limits.
- [**Datapack, Custom Generators, Archetypes, Twists & Effects Guide**](docs/DATAPACK_AND_CUSTOM_GENERATORS.md) — Complete JSON schemas for custom generator algorithms, custom archetypes, custom twists, theme placeholders, all **33 `procedural_lucky_blocks:*` effect types**, and Java addon registration via `ProceduralCustomRegistry`.

---

## Included Example Datapack (`Hyper Chaos`)

Ready to drop into any world right away:
- Unpacked datapack folder: [`datapacks/hyper_chaos/`](datapacks/hyper_chaos/)
- Ready-to-install archive: [`datapacks/hyper_chaos.zip`](datapacks/hyper_chaos.zip)

### Installing & Selecting It
1. Drop `datapacks/hyper_chaos.zip` (or the `datapacks/hyper_chaos/` folder) into `<world>/datapacks/`.
2. Run `/reload` in-game (or enable it when creating a new world).
3. Select one of its two generators in **Mod Menu → Algorithm** or by command:
   - **`hyper_chaos:singularity`** (*Hyper Chaos: Singularity*) — mixes all **12 custom archetypes**, 23 built-in archetypes, escalating palette contrast, extended vanilla DNA, and up to **4 stacked pre/post twists** per opening.
   - **`hyper_chaos:pure_custom`** (*Hyper Chaos: Custom Showcase*) — draws exclusively from the 12 custom archetypes and 6 custom twists (`max_twists: 3`).
4. Because all 12 custom archetypes and 6 custom twists use `"auto_inject_into": ["*"]`, they also enrich `classic`, `expanded`, and `vanilla_v3` automatically unless overridden!

---

## Commands (`/procedurallucky`)

**Player / Read-Only Commands** (usable by all players, including Survival with Cheats OFF, so chat `[Decipher]` works without OP):
- `/procedurallucky algorithms` — List loaded generator algorithms and see which is active.
- `/procedurallucky custom` — List registered effect types plus loaded custom datapack & Java archetypes and twists.
- `/procedurallucky stats` — Show live discovered registry counts and estimated combination count.
- `/procedurallucky preview [luck] [chaos_level] [seed_or_code]` — Preview a roll with clickable chat controls.
- `/procedurallucky decipher <seed_or_code> [luck] [chaos_level]` — Decode exact timeline, steps, twists, and Luck effects in plain English.
- `/procedurallucky compare <seed_or_code> [chaos_level]` — Compare the same seed across `-80`, `0`, and `+80` Luck.
- `/procedurallucky history` — Browse the last 20 procedural rolls with `[Copy]` and `[Decipher]` (plus `[Give]` for OPs).

**Gamemaster / OP Commands**:
- `/procedurallucky trigger [luck] [chaos_level] [seed_or_code]` — Execute a procedural roll immediately.
- `/procedurallucky give <targets> [luck] [count] [seed_or_code]` — Give Chaos Lucky Blocks (optionally pre-seeded).
- `/procedurallucky give_seeded <targets> <seed_or_code> [count]` — Give Chaos Lucky Blocks pinned to a specific Roll Code.
- `/procedurallucky config ...` — Inspect or edit settings (`algorithm <id>`, `chaos <1..5>`, `stages <min> <max>`, `luck_influence <0..200>`, `chat_seed`, `griefing`, `bosses`, `reset`).

---

## Building & Testing

Minecraft **26.3** targets **Java 25** with Fabric Loader `>=0.20.1` and Fabric API (plus optional Mod Menu for the in-game settings & Seed Decipherer screen):

```bash
export JAVA_HOME=/path/to/java-25
export PATH="$JAVA_HOME/bin:$PATH"

./gradlew test runGametest build --no-daemon
```

Output JAR: `build/libs/procedural-lucky-blocks-0.1.0.jar`

---

## AI Assistance Disclosure

Virtually all of the Java source code, datapack generator definitions, tests, and documentation in this repository were written with AI assistance under human direction, design iteration, and hands-on playtesting. All procedural planning, seed determinism, Silk Touch preservation, datapack parsing, and gameplay effects are verified by automated JUnit unit tests and Minecraft Fabric GameTests.
