# Procedural Lucky Blocks — How Generation Works

Unlike fixed-outcome Lucky Block mods that pick one pre-written `.json` outcome from a static pool, **Procedural Lucky Blocks** acts as a deterministic procedural recipe synthesizer (`ProceduralPlanner`) backed by a live registry snapshot (`ProceduralCatalog`) and reloadable datapack generators, archetypes, twists, recipes, and composable effects.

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
- **Structure Templates & Safe Placement (`ProceduralStructureEffect`)**:
  - Reads `StructureTemplateManager.listTemplates()` and keeps structures whose bounding box passes `CatalogFilters.isSuitableStructureSize` (typically `3..12` X/Z, `2..10` Y, excluding oversized jigsaws/end cities).
  - When placing an NBT template, `ProceduralStructureEffect` runs `JigsawReplacementProcessor.INSTANCE` and explicitly filters out `jigsaw`, `structure_block`, `structure_void`, `barrier`, `light`, and any unbreakable (`destroyTime < 0`) blocks so structures are always 100% Survival-clean.
- **Extended Vanilla Registries**:
  - Discovers dynamic `Registries.ENCHANTMENT`, `Registries.JUKEBOX_SONG`, `Registries.TRIM_PATTERN`, and `Registries.TRIM_MATERIAL`, plus all `MobEffect` categories (`BENEFICIAL`, `HARMFUL`, neutral) and simple `ParticleOptions` / suitable `SoundEvent`s.

Because all lists are **lexicographically sorted**, a seed always resolves identically on dedicated servers and clients!

---

## 2. Deterministic Seeding, RNG Salting, Luck Infusion & Roll Codes

When a Chaos Lucky Block triggers (`ChaosLuckyBlock`):
1. It checks for a Roll Code in priority order:
   1. Placed block entity's `procedural_lucky_blocks:chaos_seed` component
   2. Breaking tool's `procedural_lucky_blocks:chaos_seed` component
   3. `ProceduralGeneratorSettings.fixedSeedOverride` / `ProceduralConfig.fixedSeed()`
   4. Fresh random 64-bit `long` seed
2. **Algorithm & Luck**:
   - Reads `ChaosBlockData` (`luck` + optional per-block `algorithm` override) from `procedural_lucky_blocks:chaos_data` and adds the player's `minecraft:luck` attribute.
   - Survival **Luck Infusion** (`procedural_lucky_blocks:luck_infusion`) lets players craft a Chaos Lucky Block with data-driven `item_luck` / `tag_luck` catalysts to shift its `luck` in `[min_luck, max_luck]` while preserving its `algorithm` and updating its `chaos_seed` `:L` value.
   - Computes `effectiveLuck = clamp(round(rawLuck * luckInfluence), -100, +100)`.
3. **Luck Salting** (`algorithm.rng.salt_with_luck`):
   - In `procedural_lucky_blocks:default`, `salt_with_luck = true` ->
     `rngSeed = seed ^ (effectiveLuck * luck_salt_multiplier)` (default `0x9E3779B97F4A7C15L`). Changing Luck creates an entirely different RNG trajectory in addition to continuous Luck curve weighting!
4. A canonical **`RollCode`** is formatted for chat and deciphering:
   ```text
   #<HEX_SEED>:L<luck>:C<chaos>:S<min>-<max>:G0:B1:M1:LI<luckInfluencePct>:T<twistPct>:A<algorithm>
   ```
   (Defaults like `:Adefault`, `:S1-3`, `:G1`, `:B0`, `:M0`, `:LI100` are omitted automatically for compact codes. Non-default namespaced algorithms encode `:` as `@`, e.g. `:Ahyper_chaos@singularity`. Legacy algorithm IDs `classic`, `expanded`, and `vanilla_v3` automatically resolve to `procedural_lucky_blocks:default`.)

---

## 3. Two-Pass Recipe Synthesis (`ProceduralPlanner`)

Every recipe is generated in 4 clean steps using `SplittableRandom(rngSeed)`:

### Step A: Roll `ThemeVariables` (+ Extended Vanilla DNA)
Rolls a cohesive theme for the opening:
- `primaryBlock`, `secondaryBlock`, `accentBlock`
- `primaryItem`, `secondaryItem`
- `primaryEntity`, `secondaryEntity`
- `mobEffect`, `enchantment`, `particle`, `sound` (with `minecraft:levitation` suppressed 100% at `luck > 0`, 90% at `-19..0`, and 50% at `<= -20`)
- `spatialPattern` (`point`, `ring`, `spiral`, `grid`, `tower`, `scatter`)
- `timingPattern` (`instant`, `countdown_drama`, `wave_barrage`, `echo_delay`, `escalating_chain`)

When `algorithm.selection.roll_extended_theme` is `true` (on in `default`), it also rolls:
- `primaryColor` & distinct `secondaryColor` (16 vanilla `DyeColor`s)
- `secondaryMobEffect` & `secondaryEnchantment`
- `themeAttribute` (from `stage_rules.attributes`)
- `fireworkShape` (`small_ball`, `large_ball`, `star`, `creeper`, `burst`)
- `jukeboxSong`, `trimPattern`, `trimMaterial`

And when `roll_contrast_theme` or a contrasting `PaletteStrategy` is active, a `contrastTheme` is rolled so multi-stage openings can contrast or escalate palettes!

### Step B: Choose Stage Count & Palette Strategy
- Rolls `stageCount` uniformly in `[minStages, maxStages]` (up to `1..12`), with an optional `+1` bonus stage if `chaosLevel >= bonus_stage_min_chaos` and `rolledCount < maxStages`.
- Selects `PaletteStrategy` (`UNIFIED`, `DUAL_CONTRAST`, or `ESCALATING_CHAOS`).

### Step C: Draw Archetypes (Built-in + Custom) & Populate Each Stage
- Evaluates `ArchetypeEntry.effectiveWeight(effectiveLuck)` using optional `low_luck_weight` (`<= -20`) and `high_luck_weight` (`>= +15`) overrides, alongside any auto-injected datapack/Java `CustomArchetype` entries matching the active generator by enabled **Categories** (`12` categories), `min_luck`/`max_luck`, `min_chaos`, `allowGriefing`, `allowInventoryTricks`, `allowInteractiveChallenges`, and `combatMode`.
- Fall-damage and teleportation safeguards in `ProceduralPlanner`:
  - `gravity_well` excludes `"anti_gravity"` whenever `luck > -20` and uses `weight: 1, low_luck_weight: 5, high_luck_weight: 0` in `default`.
  - `position_swap` filters `"sky_drop"` and sets `placeSlimePad = false`, with `weight: 1, low_luck_weight: 2, high_luck_weight: 0` in `default`.
  - `projectile_barrage` never fires `"shulker_bullet"` at `luck > -25` (and caps it at 25% when `luck <= -25`).
  - `temp_attribute` re-rolls fall-risk attributes (`gravity`, `jump_strength`, `bounciness`) 65% of the time at `luck > -20` and uses moderated deltas.
  - `mob_totem` uses vanilla riding stacking (`startRiding`) with zero floating custom nametags.
- Built-in stages populate a typed `StageSpec`; custom archetypes resolve their JSON `effects` list through `ThemeTemplateResolver` using that stage's rolled `ThemeVariables`!

### Step D: Roll Twists / Stage Mutators (Built-in + Custom)
Rolls up to `twist_rules.max_twists` twists at probability `twistChancePercent / 100` (or `0.25 + chaosLevel * 0.11` when unset), drawing from `twist_rules.entries` (respecting `low_luck_weight` / `high_luck_weight`) plus any auto-injected `CustomTwist` entries. Pre-stage mutators (`timing: "pre"` custom twists, or scripted mutators if included in a custom generator) execute at start; post-stage twists schedule after the final stage delay.

---

## 4. The Built-in Generator (`procedural_lucky_blocks:default`)

| Property | `procedural_lucky_blocks:default` (*Procedural Chaos (Default)*) |
|---|---|
| **RNG Salting w/ Luck** | On (`0x9E3779B97F4A7C15L`) |
| **Luck Bias Curve** | Sloped from `±15` threshold (`boss_threshold = -55`, `boss_chance = 0.16`) |
| **Signature Pools** | On (`default_personality_bias_percent = 45%`) |
| **Extended Vanilla DNA** | **On** (16 colors, armor trims, jukebox songs, dual potions/enchants, attributes, fireworks) |
| **Palette Strategies** | Weighted `unified` (2), `dual_contrast` (2), `escalating_chaos` (1) |
| **Archetypes (19 organic)** | Weight `9`: `component_relic`, `redstone_contraption`, `vanilla_stash`, `vanilla_spectacle`; Weight `6`: `structure`, `block_transmute`, `mob_totem`, `cursed_loot`, `temp_attribute`, `block_fountain`, `weather_sky`, `lingering_zone`, `chain_reaction`, `inventory_trick`, `mob_swarm`, `projectile_barrage`; Weight `3`: `custom_trader`; Low-luck scaled (`weight: 1`, `high_luck_weight: 0`): `gravity_well` (`low: 5`), `position_swap` (`low: 2`). Zero scripted minigames! |
| **Max Twists (14 organic)** | `2` (`firework_finale`, `potion_shower`, `dyed_bundle_gift`, `jukebox_encore` weight `4`; `echo_mutation`, `fakeout_pause`, `pinata_guardian`, `arena_floor`, `lucky_cascade`, `double_vision`, `sound_carnival`, `chain_mystery_block` weight `2`; `swirl_finale` & `bouncy_reality` weight `1`, `low_luck_weight: 3/2`, `high_luck_weight: 0`) |

---

## 5. Runtime Execution Safety (`ActiveChaosManager`)

All delayed stages, gravity wells, anomalies, temporary attribute modifiers, and entity/block watches run on `ServerTickEvents.END_SERVER_TICK` via `ActiveChaosManager`:
- Bounded queue capacities (`MAX_SCHEDULED_ACTIONS = 1024`, `MAX_TEMP_ATTRIBUTES = 512`, `MAX_GRAVITY_WELLS = 64`, `MAX_ANOMALIES = 64`, `MAX_WATCHES = 256`, `MAX_CHALLENGES = 32`) prevent tick stalls at high stage counts (`1..12`).
- Depth cap (`ProceduralContext.MAX_DEPTH = 8`) prevents infinite recursion across nested `sequence`, `delay`, and custom archetype/twist effect trees.
- Maximum duration clamp (`12000` ticks), unloaded-chunk guards (won't force-load unloaded chunks or misfire watches), world-border/world-height checks, and automatic attribute revert on server shutdown keep worlds safe.
