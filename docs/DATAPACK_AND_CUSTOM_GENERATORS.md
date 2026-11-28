# Procedural Lucky Blocks — Datapack, Custom Generators, Archetypes, Twists & Effects Guide

**Procedural Lucky Blocks** exposes **three reloadable datapack registries** (`/reload`-friendly) plus a **codec-backed `ProceduralEffect` registry** for Java addons:

```text
<your_datapack>/
├── pack.mcmeta
└── data/<namespace>/procedural_lucky_blocks/
    ├── generator/<algorithm_id>.json   # Generator algorithms
    ├── archetype/<archetype_id>.json   # Custom stage archetypes (with theme placeholders!)
    └── twist/<twist_id>.json           # Custom pre/post twists
```

---

## 1. Custom Datapack Generator Algorithms (`generator/*.json`)

Create new synthesis algorithms—or override `classic`, `expanded`, or `vanilla_v3`—without writing Java code!

Select your generator via:
- **Mod Menu** -> **Algorithm**
- `/procedurallucky config algorithm <namespace>:<algorithm_id>`
- `:A<namespace>@<algorithm_id>` inside a Roll Code (`:A<path>` for `procedural_lucky_blocks:*`)

### Full Generator JSON Schema

```json
{
  "display_name": "Skyblock Chaos",
  "description": "High-frequency fountains, zero griefing/bosses, heavy firework finales.",
  "rng": {
    "salt_with_luck": true,
    "luck_salt_multiplier": -7046029254386353131
  },
  "luck_rules": {
    "threshold": 15,
    "blocks":   { "lucky_base": 0.4, "lucky_slope": 0.5, "unlucky_base": 0.35, "unlucky_slope": 0.5, "max_chance": 0.9 },
    "items":    { "lucky_base": 0.4, "lucky_slope": 0.5, "unlucky_base": 0.35, "unlucky_slope": 0.5, "max_chance": 0.9 },
    "entities": { "lucky_base": 0.5, "lucky_slope": 0.4, "unlucky_base": 0.4,  "unlucky_slope": 0.4, "max_chance": 0.9 },
    "effects":  { "lucky_base": 0.5, "lucky_slope": 0.4, "unlucky_base": 0.4,  "unlucky_slope": 0.4, "max_chance": 0.9 },
    "boss_threshold": -55,
    "boss_chance": 0.15,
    "gear_chance": 0.30,
    "consumable_chance": 0.30,
    "weird_effect_chance": 0.35
  },
  "selection": {
    "use_signature_pools": true,
    "roll_contrast_theme": true,
    "default_personality_bias_percent": 65,
    "roll_extended_theme": true
  },
  "palette_strategies": [
    { "id": "unified", "weight": 1 },
    { "id": "dual_contrast", "weight": 2 },
    { "id": "escalating_chaos", "weight": 2 }
  ],
  "spatial_patterns": ["point", "ring", "spiral", "grid", "tower", "scatter"],
  "timing_patterns": ["instant", "countdown_drama", "wave_barrage", "echo_delay", "escalating_chain"],
  "stage_rules": {
    "bonus_stage_min_chaos": 4,
    "bonus_stage_chance": 0.5,
    "allow_duplicate_archetypes": false,
    "archetypes": [
      { "id": "component_relic", "weight": 4, "griefing": false, "combat_blocked": false, "inventory_trick": false, "interactive_challenge": false },
      { "id": "block_fountain", "weight": 3, "griefing": false, "combat_blocked": false, "inventory_trick": false, "interactive_challenge": false },
      { "id": "my_pack:crystal_burst", "weight": 3, "griefing": false, "combat_blocked": false, "inventory_trick": false, "interactive_challenge": false }
    ],
    "fallback_archetypes": ["component_relic", "cursed_loot", "vanilla_spectacle"],
    "attributes": [
      { "name": "jump_strength", "good_delta": 0.75, "chaotic_delta": 1.35, "operation": "add_multiplied_base" },
      { "name": "gravity", "good_delta": -0.5, "chaotic_delta": 0.65, "operation": "add_multiplied_base" }
    ],
    "tuning": {
      "structure_template_chance": 0.4,
      "glider_base_chance": 0.15,
      "glider_luck_slope": 0.30,
      "attribute_luck_mode": "continuous",
      "fountain_hurt_mode": "tiered",
      "transmute_patterns": ["floor", "sphere", "checkerboard", "spiral", "ring"],
      "fountain_patterns": ["fountain", "ring", "spiral", "rain"],
      "gravity_modes": ["vortex", "anti_gravity", "orbital_swirl", "repulsor"],
      "warp_modes": ["random_blink", "sky_drop", "swap_nearest_entity", "spin_dizzy"],
      "inventory_modes": ["shuffle_hotbar", "funny_hat", "decoy_fountain"],
      "anomaly_kinds": ["spring_trail", "item_magnet_storm", "gravity_pulse", "phantom_prank"],
      "challenge_kinds": ["dont_touch_floor", "break_the_core", "freeze_statue", "hot_potato_run"],
      "entity_mutations": ["shrink_frenzy", "titan_growth", "bouncy_party", "pinata_curse", "sky_launch", "funny_hats"]
    }
  },
  "twist_rules": {
    "max_twists": 2,
    "second_twist_min_chaos": 3,
    "second_twist_chance_multiplier": 0.5,
    "delay_min_ticks": 12,
    "delay_span_ticks": 20,
    "fallback_twist": "firework_finale",
    "griefing_remap_to_fallback": true,
    "entries": [
      { "id": "firework_finale", "weight": 3, "griefing": false, "combat_blocked": false },
      { "id": "potion_shower", "weight": 2, "griefing": false, "combat_blocked": false },
      { "id": "my_pack:golden_salute", "weight": 2, "griefing": false, "combat_blocked": false }
    ]
  },
  "title_rules": {
    "adjectives": ["Skyborn", "Solar", "Astral"],
    "nouns": ["Shower", "Cascade", "Relic"]
  }
}
```

### Built-in Archetype IDs (25)
- Classic 12: `structure`, `block_transmute`, `mob_totem`, `cursed_loot`, `temp_attribute`, `block_fountain`, `gravity_well`, `position_swap`, `weather_sky`, `lingering_zone`, `chain_reaction`, `inventory_trick`
- Expanded 8 (`v2`): `mob_swarm`, `projectile_barrage`, `mimic_container`, `timed_challenge`, `world_anomaly`, `reactive_trap`, `entity_mutator`, `lucky_roulette`
- Vanilla Alchemy 5 (`v3`): `component_relic`, `custom_trader`, `redstone_contraption`, `vanilla_stash`, `vanilla_spectacle`

### Built-in Twist IDs (22)
- Classic 6 (`v1`): `echo_mutation`, `fakeout_pause`, `pinata_guardian`, `arena_floor`, `swirl_finale`, `lucky_cascade`
- Expanded 12 (`v2`): `double_vision`, `fakeout_bait`, `echo_escalation`, `pinata_curse`, `midas_aftershock`, `bouncy_reality`, `sky_shift`, `sound_carnival`, `chain_mystery_block`, `chaos_arena_ring`, `vortex_convergence`, `surprise_reverse`
- Vanilla Alchemy 4 (`v3`): `firework_finale`, `potion_shower`, `dyed_bundle_gift`, `jukebox_encore`

---

## 2. Custom Datapack Archetypes (`archetype/*.json`) & Twists (`twist/*.json`)

Players and modpack authors can add **new procedural stage archetypes** and **new twists** using any combination of the 33 registered `procedural_lucky_blocks:effect_type` codecs—**without editing existing generator JSONs**!

- Set `"auto_inject_into": ["*"]` (or list specific algorithms like `["procedural_lucky_blocks:classic", "procedural_lucky_blocks:vanilla_v3"]`) and `"auto_weight": 3` so multiple datapacks compose cleanly side by side without overriding each other.
- Or reference your `<namespace>:<id>` directly inside a custom generator's `stage_rules.archetypes` or `twist_rules.entries`.

### Custom Archetype Example (`data/my_pack/procedural_lucky_blocks/archetype/crystal_shower.json`)

```json
{
  "display_name": "{primary_block_name} Crystal Shower",
  "description": "Drops {chaos*3+4} enchanted shards from {title}",
  "category": "items",
  "griefing": false,
  "combat_blocked": false,
  "inventory_trick": false,
  "interactive_challenge": false,
  "min_luck": -100,
  "max_luck": 100,
  "min_chaos": 1,
  "auto_inject_into": ["*"],
  "auto_weight": 3,
  "effects": [
    {
      "type": "procedural_lucky_blocks:sequence",
      "effects": [
        {
          "type": "procedural_lucky_blocks:particles",
          "particle": "{particle}",
          "count": "{chaos*5}",
          "spread": 0.9,
          "speed": 0.08
        },
        {
          "type": "procedural_lucky_blocks:cursed_loot_drop",
          "items": ["{primary_item}", "{secondary_item}"],
          "enchantment": "{enchantment}",
          "enchant_level": "{chaos}",
          "count": "{chaos*2+2}",
          "custom_name": "{primary_block_name} Relic",
          "lore": "Rolled from {title}",
          "launch_pattern": "ring"
        }
      ]
    }
  ]
}
```

### Custom Twist Example (`data/my_pack/procedural_lucky_blocks/twist/aurora_finale.json`)

```json
{
  "display_name": "Aurora Finale",
  "description": "Celebrates {title} with {chaos*2} fireworks and a glowing potion cloud",
  "timing": "post",
  "griefing": false,
  "combat_blocked": false,
  "min_luck": 0,
  "max_luck": 100,
  "min_chaos": 1,
  "auto_inject_into": ["procedural_lucky_blocks:vanilla_v3"],
  "auto_weight": 2,
  "effects": [
    {
      "type": "procedural_lucky_blocks:vanilla_spectacle",
      "spectacle_mode": "firework_salute",
      "count": "{chaos*2}",
      "primary_color": "{primary_color}",
      "secondary_color": "{secondary_color}",
      "firework_shape": "{firework_shape}",
      "display_item": "{primary_item}"
    },
    {
      "type": "procedural_lucky_blocks:delay",
      "ticks": 20,
      "effect": {
        "type": "procedural_lucky_blocks:lingering_zone",
        "effects": ["{mob_effect}"],
        "count": 1,
        "radius": 3.0,
        "duration_ticks": 120
      }
    }
  ]
}
```
- `"timing"`: `"pre"` runs before Stage 1; `"post"` (default) runs after the stage timeline.

### Theme Placeholders & Dynamic Math (`ThemeTemplateResolver`)

Any JSON value or `display_name`/`description` string inside a custom archetype or twist supports placeholders filled deterministically from the block's rolled theme:
- **Exact numeric expressions** (become real JSON numbers!): `"{chaos}"`, `"{luck}"`, `"{chaos*3+4}"`, `"{chaos*2}"`, `"{luck/10}"`, etc.
- **Registry IDs**: `{primary_block}`, `{secondary_block}`, `{accent_block}`, `{primary_item}`, `{secondary_item}`, `{primary_entity}`, `{secondary_entity}`, `{mob_effect}`, `{secondary_mob_effect}`, `{enchantment}`, `{secondary_enchantment}`, `{particle}`, `{sound}`, `{jukebox_song}`, `{trim_pattern}`, `{trim_material}`.
- **Theme strings**: `{primary_color}`, `{secondary_color}`, `{theme_attribute}`, `{firework_shape}`, `{spatial_pattern}`, `{timing_pattern}`.
- **Pretty player-friendly names**: `{primary_block_name}`, `{secondary_block_name}`, `{accent_block_name}`, `{primary_item_name}`, `{secondary_item_name}`, `{primary_entity_name}`, `{secondary_entity_name}`, `{mob_effect_name}`, `{enchantment_name}`, `{jukebox_song_name}`.
- **Roll metadata**: `{luck}`, `{luck_signed}`, `{chaos}`, `{seed}`, `{seed_hex}`, `{title}`.

Verify loaded packs anytime with `/procedurallucky custom` and `/reload`!

---

## 3. All 33 Built-in Effect Types (`procedural_lucky_blocks:*`)

Use inside `archetype/*.json`, `twist/*.json`, `sequence`, or `delay`:

### Composable Control & Utility Effects (8)
1. **`sequence`**: `{ "effects": [ { ... }, { ... } ] }`
2. **`delay`**: `{ "ticks": 20, "effect": { ... } }` (`0..2400` ticks)
3. **`particles`**: `{ "particle": "minecraft:happy_villager", "count": 12, "spread": 0.5, "speed": 0.05, "anchor": "block", "offset": [0,0,0] }`
4. **`sound`**: `{ "sound": "minecraft:entity.player.levelup", "volume": 1.0, "pitch": 1.0, "anchor": "block", "offset": [0,0,0] }`
5. **`message`**: `{ "text": { "text": "Surprise!", "color": "gold" }, "overlay": false, "broadcast": false }`
6. **`explode`**: `{ "power": 2.5, "fire": false, "block_interaction": "tnt|block|mob|none|trigger", "anchor": "block", "offset": [0,0,0] }`
7. **`command`**: `{ "command": "say Chaos!", "anchor": "block", "offset": [0,0,0], "silent": true }` (runs at gamemaster permission level)
8. **`run_function`**: `{ "function": "my_pack:my_fn", "tag": false, "anchor": "block", "offset": [0,0,0] }`

### Core Procedural Primitives (12)
9. **`temporary_attribute`**: `{ "attribute": "scale|gravity|bounciness|friction_modifier|jump_strength|movement_speed|step_height|block_interaction_range|entity_interaction_range|attack_knockback|mining_efficiency|camera_distance|safe_fall_distance", "amount": 0.5, "operation": "add_multiplied_base|add_value|add_multiplied_total", "duration_ticks": 240, "target": "player|target|nearby_living|all_nearby", "radius": 8.0 }`
10. **`block_transmute`**: `{ "palette": ["minecraft:gold_block", "minecraft:amethyst_block"], "pattern": "floor|sphere|ring|spiral|checkerboard", "radius": 4, "replace_non_solid": false }`
11. **`gravity_well`**: `{ "mode": "vortex|anti_gravity|orbital_swirl|repulsor", "radius": 8.0, "strength": 0.22, "duration_ticks": 80, "particle": "minecraft:portal" }`
12. **`block_fountain`**: `{ "palette": ["minecraft:sand", "minecraft:gold_block"], "count": 10, "pattern": "fountain|ring|spiral|rain", "speed": 0.65, "hurt_entities": false, "float_momentarily": false }`
13. **`mob_totem`**: `{ "entities": ["minecraft:pig", "minecraft:zombie"], "base_scale": 1.0, "glowing": false, "armored": false, "gear_item": "minecraft:golden_helmet", "enchantment": "minecraft:protection", "potion_effect": "minecraft:speed", "totem_title": "Tower Boss" }`
14. **`position_swap`**: `{ "mode": "random_blink|sky_drop|swap_nearest_entity|spin_dizzy", "max_distance": 10.0, "place_slime_pad": true }`
15. **`weather_and_sky`**: `{ "weather": "clear|rain|thunder|keep", "duration_ticks": 2400, "set_time": 13000, "lightning_count": 0 }`
16. **`lingering_zone`**: `{ "effects": ["minecraft:speed"], "count": 1, "radius": 3.5, "duration_ticks": 160, "amplifier": 0, "particle": "minecraft:witch", "pattern": "point|ring" }`
17. **`procedural_structure`**: `{ "mode": "parametric|template", "template": "minecraft:igloo/top", "shape": "shrine|pillar|dome|pyramid|cage|checkerboard|spiral_staircase|floating_island|ring_arena|bridge_cross|hollow_room|meteor_crater", "palette": ["minecraft:gold_block","minecraft:quartz_block"], "size": 4, "integrity": 1.0, "rotate_with_player": true }`
18. **`cursed_loot_drop`**: `{ "items": ["minecraft:diamond"], "enchantment": "minecraft:unbreaking", "enchant_level": 2, "count": 3, "glider": false, "custom_name": "Relic", "lore": "Seed #...", "launch_pattern": "fountain|ring|pinata" }`
19. **`chain_reaction`**: `{ "wave_effect": "particles_and_sound|lightning|wind_charge|falling_blocks|fireworks", "waves": 4, "interval_ticks": 8, "radius_step": 1.8, "block": "minecraft:sand", "particle": "minecraft:firework", "sound": "minecraft:block.amethyst_block.chime" }`
20. **`inventory_trick`**: `{ "mode": "shuffle_hotbar|funny_hat|decoy_fountain", "novelty_item": "minecraft:poisonous_potato", "count": 6 }`

### Interactive, Reactive & Anomaly Effects (`v2`, 8)
21. **`mob_swarm`**: `{ "entities": ["minecraft:pig"], "formation": "circle|ambush_ring|tiny_swarm|parachute_drop", "count": 5, "scale": 0.7, "glowing": false, "gear_item": "...", "enchantment": "...", "mob_effect": "..." }`
22. **`projectile_barrage`**: `{ "projectile_kind": "wind_charge|evoker_fangs|shulker_bullet|fireball|arrow_fan|snowball|xp_bottle|firework", "pattern": "ring_outward|fountain_geyser|evoker_fang_lines|sky_meteor", "count": 8, "speed": 0.85 }`
23. **`mimic_container`**: `{ "barrel": false, "loot_items": ["minecraft:diamond"], "enchantment": "...", "trapped": true, "trap_payoff": "ambush_mobs|wind_burst|jackpot_scatter", "trap_entity": "minecraft:silverfish" }`
24. **`timed_challenge`**: `{ "challenge_kind": "freeze_statue|break_the_core|dont_touch_floor|hot_potato_run", "duration_ticks": 80, "core_block": "minecraft:amethyst_block", "reward_item": "minecraft:emerald", "punishment_entity": "minecraft:zombie" }`
25. **`world_anomaly`**: `{ "anomaly_kind": "spring_trail|midas_footsteps|item_magnet_storm|gravity_pulse|phantom_prank", "duration_ticks": 140, "palette": ["minecraft:gold_block"], "particle": "minecraft:end_rod" }`
26. **`reactive_trap`**: `{ "trigger_kind": "on_block_break|on_mob_death|proximity_mines", "duration_ticks": 220, "trigger_block": "minecraft:diamond_block", "trigger_entity": "minecraft:zombie", "payoff_kind": "loot_jackpot|wind_burst|mini_explosion|heal_buff|mob_ambush", "payoff_item": "...", "payoff_entity": "..." }`
27. **`entity_mutator`**: `{ "mutation_kind": "pinata_curse|shrink_frenzy|titan_growth|bouncy_party|sky_launch|funny_hats", "radius": 8.0, "prop_item": "minecraft:cookie", "mob_effect": "..." }`
28. **`lucky_roulette`**: `{ "preview_blocks": ["minecraft:gold_block","minecraft:diamond_block"], "final_payoff": "jackpot_loot|mob_totem|mini_fountain|mystery_buff", "payoff_block": "...", "payoff_item": "...", "payoff_entity": "..." }`

### Pure-Vanilla Combinatorial Effects (`v3`, 5)
29. **`component_relic`**: `{ "relic_mode": "edible_relic|totem_relic|wearable_charm|attribute_tool|custom_brew|trimmed_gear|music_relic", "base_item": "minecraft:golden_apple", "remainder_item": "minecraft:gold_nugget", "enchantments": ["minecraft:unbreaking"], "enchant_level": 2, "effects": ["minecraft:speed"], "attribute": "jump_strength", "attribute_delta": 0.5, "attribute_op": "add_multiplied_base", "primary_color": "cyan", "jukebox_song": "minecraft:pigstep", "trim_ids": ["minecraft:wild","minecraft:amethyst"], "custom_name": "Relic" }`
30. **`custom_trader`**: `{ "trader_title": "Alchemy Peddler", "mount_entity": "minecraft:camel", "primary_block": "minecraft:gold_block", "primary_item": "minecraft:diamond_sword", "secondary_item": "minecraft:amethyst_shard", "treasure_item": "minecraft:totem_of_undying", "enchantment": "minecraft:sharpness", "effects": ["minecraft:speed"], "primary_color": "cyan", "luck_tier": 25 }`
31. **`redstone_contraption`**: `{ "contraption_mode": "dispenser_burst|jukebox_shrine|slime_launcher|tnt_disguise_salute|mob_spawner_altar", "palette": ["minecraft:gold_block","minecraft:quartz_block"], "ammo_item": "minecraft:firework_rocket", "mob_effect": "minecraft:speed", "jukebox_song": "minecraft:pigstep", "spawner_entity": "minecraft:breeze", "primary_color": "cyan", "secondary_color": "magenta", "firework_shape": "star" }`
32. **`vanilla_stash`**: `{ "stash_mode": "dyed_bundle|shulker_box_drop|minecart_convoy|decorated_pot_trio", "primary_color": "cyan", "items": ["minecraft:diamond"], "block": "minecraft:gold_block", "enchantment": "minecraft:unbreaking", "effects": ["minecraft:speed"], "allow_place_blocks": true }`
33. **`vanilla_spectacle`**: `{ "spectacle_mode": "firework_salute|potion_shower|tipped_arrow_ring|display_sculpture", "count": 6, "primary_color": "cyan", "secondary_color": "magenta", "firework_shape": "star", "effects": ["minecraft:speed"], "blocks": ["minecraft:gold_block"], "display_item": "minecraft:diamond" }`

---

## 4. Java Mod Developer Extensibility (`ProceduralCustomRegistry`)

Other Fabric mods can register brand-new `ProceduralEffect` codecs directly into `procedural_lucky_blocks:effect_type`—and once registered, datapack authors can immediately reference them inside `archetype/*.json` and `twist/*.json` (complete with `{theme}` placeholder substitution!):

```java
// 1. Implement ProceduralEffect
public record HealBurstEffect(float amount) implements ProceduralEffect {
    public static final MapCodec<HealBurstEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.FLOAT.fieldOf("amount").forGetter(HealBurstEffect::amount)
    ).apply(i, HealBurstEffect::new));

    @Override
    public MapCodec<? extends ProceduralEffect> codec() {
        return MyEffects.HEAL_BURST;
    }

    @Override
    public void execute(ProceduralContext context) {
        if (context.player() != null) {
            context.player().heal(amount);
        }
    }
}

// 2. Register during mod init:
public static final MapCodec<HealBurstEffect> HEAL_BURST = ProceduralCustomRegistry.registerEffectType(
    Identifier.fromNamespaceAndPath("my_mod", "heal_burst"),
    HealBurstEffect.CODEC
);
```

Java mods can also call `ProceduralCustomRegistry.registerArchetype(id, customArchetype)` and `ProceduralCustomRegistry.registerTwist(id, customTwist)` to contribute default procedural stages/twists programmatically (datapack entries with the same ID override Java defaults cleanly on `/reload`).
