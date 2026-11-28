# Procedural Lucky Blocks — How Generation Works

Unlike fixed-outcome Lucky Block mods that pick one pre-written `.json` outcome from a static pool, **Procedural Lucky Blocks** acts as a deterministic procedural recipe synthesizer (`ProceduralPlanner`) backed by a live registry snapshot (`ProceduralCatalog`) and reloadable datapack generators, archetypes, twists, and composable effects.

---

## 1. Live Registry Discovery (`ProceduralCatalog` & `CatalogFilters`)

On first trigger (and automatically invalidated on `/reload`), `ProceduralCatalog.forLevel(level)` builds a sorted `Snapshot` from Minecraft's registries—including any blocks, items, entities, enchantments, structures, potions, particles, sounds, jukebox songs, or trims added by other mods and datapacks:

- **Blocks** (filtered by `CatalogFilters.isSafeBlock`):
  - Excludes air, fluids, indestructible blocks (`bedrock`, portals, barriers, command/structure/jigsaw blocks), piston heads, infiniburn/technical blocks, and block entities (`chest`, `furnace`, `spawner`, etc.).
  - Sorted into `solidBlocks`, `valuableBlocks` (diamond/emerald/gold/netherite/amethyst/beacon/ancient debris...), `hazardBlocks` (TNT, magma, lava cauldrons, cobwebs, slime/honey, pointed dripstone...), `decorativeBlocks`, and high-personality `signatureBlocks`.
- **Items** (filtered by `CatalogFilters.isSafeItem`):
  - Categorized via MC 26.3 data components (`TOOL`, `WEAPON`, `EQUIPPABLE`, `FOOD`, `CONSUMABLE`) plus `treasureItems`, `noveltyItems`, and `signatureItems`.
- **Entities**:
  - Excludes non-summonable entities, players, Ender Dragons, Withers (unless `allowBosses`), boats, minecarts, projectiles, displays, and `MobCategory.MISC` non-living objects unless explicitly whitelisted (e.g. Iron Golem, Snow Golem, Villager, Allay, Copper Golem).
  - Split into `friendlyEntities`, `hostileEntities`, and `bossEntities`.
- **Structure Templates**:
  - Reads `StructureTemplateManager.listTemplates()` and keeps structures whose bounding box passes `CatalogFilters.isSuitableStructureSize` (typically `3..12` X/Z, `2..10` Y, excluding oversized jigsaws/end cities).
- **Extended Vanilla Registries (`v3` DNA)**:
  - Discovers dynamic `Registries.ENCHANTMENT`, `Registries.JUKEBOX_SONG`, `Registries.TRIM_PATTERN`, and `Registries.TRIM_MATERIAL`, plus all `MobEffect` categories (`BENEFICIAL`, `HARMFUL`, neutral) and simple `ParticleOptions` / suitable `SoundEvent`s.

Because all lists are **lexicographically sorted**, a seed always resolves identically on dedicated servers and clients!

---

## 2. Deterministic Seeding, RNG Salting & Roll Codes

When a Chaos Lucky Block triggers (`ChaosLuckyBlock`):
1. It checks for a Roll Code in priority order:
   1. Placed block entity's `procedural_lucky_blocks:chaos_seed` component
   2. Breaking tool's `procedural_lucky_blocks:chaos_seed` component
   3. `ProceduralGeneratorSettings.fixedSeedOverride` / `ProceduralConfig.fixedSeed()`
   4. Fresh random 64-bit `long` seed
2. **Algorithm & Luck**:
   - Reads `ChaosBlockData` (`luck` + optional per-block `algorithm` override) from `procedural_lucky_blocks:chaos_data` and adds the player's `minecraft:luck` attribute.
   - Computes `effectiveLuck = clamp(round(rawLuck * luckInfluence), -100, +100)`.
3. **Luck Salting** (`algorithm.rng.salt_with_luck`):
   - In **`classic` (`v1`)**: `salt_with_luck = false` -> `rngSeed = seed`. Same RNG stream across luck tiers; Luck changes which candidate pool (`luckyChance` / `unluckyChance`) gets sampled at each theme pick.
   - In **`expanded` (`v2`)** and **`vanilla_v3` (`v3`)**: `salt_with_luck = true` ->
     `rngSeed = seed ^ (effectiveLuck * luck_salt_multiplier)` (default `0x9E3779B97F4A7C15L`). Changing Luck creates an entirely different RNG trajectory in addition to continuous Luck curve weighting!
4. A canonical **`RollCode`** is formatted for chat and deciphering:
   ```text
   #<HEX_SEED>:L<luck>:C<chaos>:S<min>-<max>:G0:B1:M1:LI<luckInfluencePct>:T<twistPct>:A<algorithm>
   ```
   (Defaults like `:Aclassic`, `:S1-3`, `:G1`, `:B0`, `:M0`, `:LI100` are omitted automatically for compact codes. Non-default namespaced algorithms encode `:` as `@`, e.g. `:Amy_pack@custom_algo`.)

---

## 3. Two-Pass Recipe Synthesis (`ProceduralPlanner`)

Every recipe is generated in 4 clean steps using `SplittableRandom(rngSeed)`:

### Step A: Roll `ThemeVariables` (+ Extended Vanilla DNA)
Rolls a cohesive theme for the opening:
- `primaryBlock`, `secondaryBlock`, `accentBlock`
- `primaryItem`, `secondaryItem`
- `primaryEntity`, `secondaryEntity`
- `mobEffect`, `enchantment`, `particle`, `sound`
- `spatialPattern` (`point`, `ring`, `spiral`, `grid`, `tower`, `scatter`)
- `timingPattern` (`instant`, `countdown_drama`, `wave_barrage`, `echo_delay`, `escalating_chain`)

When `algorithm.selection.roll_extended_theme` is `true` (`vanilla_v3`), it also rolls:
- `primaryColor` & distinct `secondaryColor` (16 vanilla `DyeColor`s)
- `secondaryMobEffect` & `secondaryEnchantment`
- `themeAttribute` (from `stage_rules.attributes`)
- `fireworkShape` (`small_ball`, `large_ball`, `star`, `creeper`, `burst`)
- `jukeboxSong`, `trimPattern`, `trimMaterial`

And in `expanded` / `vanilla_v3`, a `contrastTheme` is also rolled so multi-stage openings can contrast or escalate palettes!

### Step B: Choose Stage Count & Palette Strategy
- Rolls `stageCount` uniformly in `[minStages, maxStages]` (up to `1..12`), with an optional `+1` bonus stage if `chaosLevel >= bonus_stage_min_chaos` and `rolledCount < maxStages`.
- Selects `PaletteStrategy` (`UNIFIED`, `DUAL_CONTRAST`, or `ESCALATING_CHAOS`).

### Step C: Draw Archetypes (Built-in + Custom) & Populate Each Stage
- Filters `stage_rules.archetypes` plus any auto-injected datapack/Java `CustomArchetype` entries matching the active generator by enabled **Categories** (`12` categories), `min_luck`/`max_luck`, `min_chaos`, `allowGriefing`, `allowInventoryTricks`, `allowInteractiveChallenges`, and `combatMode`.
- Built-in stages populate a typed `StageSpec`; custom archetypes resolve their JSON `effects` list through `ThemeTemplateResolver` using that stage's rolled `ThemeVariables`!

### Step D: Roll Twists / Stage Mutators (Built-in + Custom)
Rolls up to `twist_rules.max_twists` twists at probability `twistChancePercent / 100` (or `0.25 + chaosLevel * 0.11` when unset), drawing from `twist_rules.entries` plus any auto-injected `CustomTwist` entries. Pre-stage mutators (`fakeout_bait`, `surprise_reverse`, `chaos_arena_ring`, `sky_shift`, `bouncy_reality`, or `timing: "pre"` custom twists) execute at start; post-stage twists schedule after the final stage delay.

---

## 4. Comparing the 3 Built-in Algorithms

| Feature | `classic` (v1 Default) | `expanded` (v2) | `vanilla_v3` (Vanilla Alchemy v3) |
|---|---|---|---|
| **RNG Salting w/ Luck** | Off (fixed stream) | On (`0x9E3779B97F4A7C15L`) | On (`0x9E3779B97F4A7C15L`) |
| **Luck Bias Curve** | Flat step at `±20` | Continuous linear slopes from `±10` | Balanced slopes from `±15` |
| **Signature Pools** | Off (`personalityBias = 0%`) | On (default `60%`) | On (default `45%`) |
| **Extended Vanilla DNA** | Off | Off | **On** (colors, trims, songs, dual potions/enchants, attributes, fireworks) |
| **Palette Strategies** | Always `unified` | `unified`, `dual_contrast`, `escalating_chaos` | Weighted `unified` (2), `dual_contrast` (2), `escalating_chaos` (1) |
| **Archetypes** | 12 classic archetypes | 20 archetypes (adds swarms, mimic containers, timed challenges, anomalies, roulette) | 17 pure-vanilla archetypes (no minigames/mimics; weight `3` for Component Relics / Redstone Contraptions / Vanilla Stashes / Vanilla Spectacles, `2` for classic 12, `1` for rare Custom Peddlers) |
| **Max Twists** | `1` (6 classic twists) | `2` (12 mutators incl. Reverse & Chain Block) | `2` (8 classic/hybrid + 4 vanilla finale twists: Fireworks, Potion Shower, Dyed Bundle, Jukebox Encore) |

---

## 5. Runtime Execution Safety (`ActiveChaosManager`)

All delayed stages, gravity wells, anomalies, temporary attribute modifiers, and entity/block watches run on `ServerTickEvents.END_SERVER_TICK` via `ActiveChaosManager`:
- Bounded queue capacities (`MAX_SCHEDULED_ACTIONS = 1024`, `MAX_TEMP_ATTRIBUTES = 512`, `MAX_GRAVITY_WELLS = 64`, `MAX_ANOMALIES = 64`, `MAX_WATCHES = 256`, `MAX_CHALLENGES = 32`) prevent tick stalls at high stage counts (`1..12`).
- Depth cap (`ProceduralContext.MAX_DEPTH = 8`) prevents infinite recursion across nested `sequence`, `delay`, and custom archetype/twist effect trees.
- Maximum duration clamp (`12000` ticks), unloaded-chunk guards (won't force-load unloaded chunks or misfire watches), world-border/world-height checks, and automatic attribute revert on server shutdown keep worlds safe.
