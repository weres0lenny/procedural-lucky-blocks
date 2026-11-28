# Procedural Lucky Blocks (Fabric 26.3)

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-brightgreen.svg)](https://fabricmc.net/)
[![Fabric API](https://img.shields.io/badge/Loader-Fabric-blue.svg)](https://fabricmc.net/)

So basically after I created my own data-driven lucky blocks mod (see link below), I thought: "Why not use the Minecraft's built-ins to mix them and create truly random and chaotic lucky blocks?" and then it also evolved into a sort of a counterpart to the first mod where instead of creating datapacks that contain fixed drops, it uses datapacks that contain drop generation algorithms.

---

A standalone, **block-only Fabric 26.3 Procedural Lucky Block mod** that synthesizes deterministic, multi-stage outcomes on the fly by scanning Minecraft's live loaded registries (blocks, items, entities, NBT structure templates, status effects, enchantments, particles, sounds, jukebox songs, and armor trims) — **and lets players and datapack creators add their own generator algorithms, custom archetypes, custom twists, custom recipes, and custom effect types**.

> **Looking for fixed-outcome datapack Lucky Blocks (including the Classic Lucky Blocks recreation)?** Check out the companion standalone mod [**Customizable Lucky Blocks**](https://github.com/weres0lenny/customizable-lucky-blocks).

---

## Highlights

- **100% Standalone, Block-Only & Data-Driven Recipes**:
  - Craft the **Chaos Lucky Block** (`procedural_lucky_blocks:chaos_lucky_block`) via the datapack-editable shaped recipe (`data/procedural_lucky_blocks/recipe/chaos_lucky_block.json`): **4 Amethyst Shards + 4 Gold Ingots surrounding 1 Dropper** (`AGA / GDG / AGA`).
  - **Survival Luck Infusion**: Combine any Chaos Lucky Block shapelessly with valuables (**+Luck**, up to `+100`) or cursed items (**-Luck**, down to `-100`) to tune its Luck in Survival—preserving its custom `algorithm` and updating its `chaos_seed`! Defined 100% in JSON (`data/procedural_lucky_blocks/recipe/chaos_lucky_block_luck_infusion.json`) with configurable `base_item`, `min_luck`, `max_luck`, `item_luck`, and `tag_luck` (zero hardcoded item tables).
  - **Optional Natural World Generation (ON by default)**: Rare Chaos Lucky Blocks and small 3x3 decorative shrines generate naturally on the Overworld surface (`biome_modifier` + `placed_feature` + `feature`, 100% datapack-customizable). Toggle anytime in **Mod Menu → Natural World Gen** or `/procedurallucky config natural_gen <true|false>`.
  - Break in Survival without Silk Touch—or trigger with Redstone—to unleash procedural chaos. **Silk Touch** preserves `procedural_lucky_blocks:chaos_data` (`luck` & optional `algorithm`) and `procedural_lucky_blocks:chaos_seed`!
  - Includes **Neutral**, **Lucky (+80)**, and **Unlucky (-80)** Chaos Lucky Blocks in the Creative tab.
- **Unified Built-in Generator (`procedural_lucky_blocks:default`)** (hot-reloadable via `/reload`):
  - **Procedural Chaos (Default)** (`procedural_lucky_blocks:default`) — Combines luck-salted RNG (`0x9E3779B97F4A7C15L`), extended vanilla DNA (16 dye colors, dual potions/enchantments, fireworks, armor trims, jukebox songs, custom data-component relics), signature block/item pools, 3 palette strategies, **19 organic vanilla archetypes** (zero scripted minigames), and up to **2 pure-vanilla twists** per opening.
  - Fall-damage & teleportation outcomes (`gravity_well`, `position_swap`, `swirl_finale`, `bouncy_reality`, `minecraft:levitation`, `shulker_bullet`) are suppressed at neutral/positive luck and biased toward low luck via `low_luck_weight` / `high_luck_weight`; pre-made `sky_drop` slime pads are removed.
  - Structure template spawning runs `JigsawReplacementProcessor` and filters out Jigsaw, Structure Block, Structure Void, Barrier, Light, and unbreakable blocks.
  - Vanilla stacked Mob Totems spawn cleanly without floating custom nametags.
  - Legacy algorithm IDs (`classic`, `expanded`, `vanilla_v3`) in older configs, held blocks, or Roll Codes migrate automatically to `procedural_lucky_blocks:default`.
- **Add Your Own Generators, Archetypes, Twists, Recipes & Effect Types**:
  - **Custom Datapack Generators** (`data/<ns>/procedural_lucky_blocks/generator/*.json`), **Archetypes** (`archetype/*.json`), **Twists** (`twist/*.json`), and **Recipes** (`recipe/*.json`) with dynamic theme placeholders (`{primary_block}`, `{chaos*3+4}`, `{primary_color}`, `{title}`, etc.) and conflict-free `auto_inject_into` rules!
  - **33 Built-in Composable Effect Types** (`procedural_lucky_blocks:effect_type` registry, including `sequence`, `delay`, `particles`, `sound`, `message`, `explode`, `command`, `run_function`, plus all procedural stage engines) — plus Java registration via `ProceduralCustomRegistry`.
- **Configurable Stages (`1–12`), Hover Tooltips & Settings** in **Mod Menu** (`config/procedural_lucky_blocks.json`), with explanatory tooltips on every control.
- **Deterministic Seeds, Clickable Chat Roll Codes & Player-Friendly Seed Decipherer**:
  - Copy Roll Codes from chat (`#<SEED>:L+40:C3`), click `[Decipher]` for an easy-to-read step-by-step breakdown in plain English, or click `[Give Block]` to replay any roll identically!

---

## Documentation Guides

- [**How It Works**](docs/HOW_IT_WORKS.md) — Deep dive into `ProceduralCatalog`, `CatalogFilters`, seed & Luck mathematics, `ThemeVariables` & Extended Vanilla DNA, luck-scaled weights, Jigsaw-free structures, data-driven recipes, and runtime safety limits.
- [**Datapack, Custom Generators, Archetypes, Twists, Recipes & Effects Guide**](docs/DATAPACK_AND_CUSTOM_GENERATORS.md) — Complete JSON schemas for custom generator algorithms (including `low_luck_weight` / `high_luck_weight`), custom archetypes, custom twists, custom block & luck-infusion recipes (`item_luck` & `tag_luck`), theme placeholders, all **33 `procedural_lucky_blocks:*` effect types**, and Java addon registration via `ProceduralCustomRegistry`.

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
4. Because all 12 custom archetypes and 6 custom twists use `"auto_inject_into": ["*"]`, they also enrich `procedural_lucky_blocks:default` automatically unless overridden!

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
- `/procedurallucky config ...` — Inspect or edit settings (`algorithm <id>`, `chaos <1..5>`, `stages <min> <max>`, `luck_influence <0..200>`, `natural_gen <true|false>`, `chat_seed`, `griefing`, `bosses`, `reset`).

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

Virtually all of the Java source code, datapack generator definitions, tests, and documentation in this repository were written with AI assistance under human direction, design iteration, and hands-on playtesting. All procedural planning, seed determinism, Silk Touch preservation, datapack parsing, data-driven recipes, and gameplay effects are verified by automated JUnit unit tests and Minecraft Fabric GameTests.
