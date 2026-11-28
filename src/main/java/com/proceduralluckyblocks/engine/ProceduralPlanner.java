package com.proceduralluckyblocks.engine;

import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class ProceduralPlanner {
	private enum Archetype {
		STRUCTURE("structure", ProceduralRecipe.StageCategory.STRUCTURES),
		BLOCK_TRANSMUTE("block_transmute", ProceduralRecipe.StageCategory.BLOCKS),
		MOB_TOTEM("mob_totem", ProceduralRecipe.StageCategory.ENTITIES),
		CURSED_LOOT("cursed_loot", ProceduralRecipe.StageCategory.ITEMS),
		TEMP_ATTRIBUTE("temp_attribute", ProceduralRecipe.StageCategory.ATTRIBUTES),
		BLOCK_FOUNTAIN("block_fountain", ProceduralRecipe.StageCategory.BLOCKS),
		GRAVITY_WELL("gravity_well", ProceduralRecipe.StageCategory.PHYSICS),
		POSITION_SWAP("position_swap", ProceduralRecipe.StageCategory.TRICKS),
		WEATHER_SKY("weather_sky", ProceduralRecipe.StageCategory.WEATHER),
		LINGERING_ZONE("lingering_zone", ProceduralRecipe.StageCategory.EFFECTS),
		CHAIN_REACTION("chain_reaction", ProceduralRecipe.StageCategory.CHAIN),
		INVENTORY_TRICK("inventory_trick", ProceduralRecipe.StageCategory.TRICKS),
		MOB_SWARM("mob_swarm", ProceduralRecipe.StageCategory.ENTITIES),
		PROJECTILE_BARRAGE("projectile_barrage", ProceduralRecipe.StageCategory.PHYSICS),
		MIMIC_CONTAINER("mimic_container", ProceduralRecipe.StageCategory.CHALLENGES),
		TIMED_CHALLENGE("timed_challenge", ProceduralRecipe.StageCategory.CHALLENGES),
		WORLD_ANOMALY("world_anomaly", ProceduralRecipe.StageCategory.ANOMALIES),
		REACTIVE_TRAP("reactive_trap", ProceduralRecipe.StageCategory.CHALLENGES),
		ENTITY_MUTATOR("entity_mutator", ProceduralRecipe.StageCategory.ANOMALIES),
		LUCKY_ROULETTE("lucky_roulette", ProceduralRecipe.StageCategory.TRICKS),
		COMPONENT_RELIC("component_relic", ProceduralRecipe.StageCategory.ITEMS),
		CUSTOM_TRADER("custom_trader", ProceduralRecipe.StageCategory.ENTITIES),
		REDSTONE_CONTRAPTION("redstone_contraption", ProceduralRecipe.StageCategory.BLOCKS),
		VANILLA_STASH("vanilla_stash", ProceduralRecipe.StageCategory.ITEMS),
		VANILLA_SPECTACLE("vanilla_spectacle", ProceduralRecipe.StageCategory.PHYSICS);

		final String id;
		final ProceduralRecipe.StageCategory category;

		Archetype(String id, ProceduralRecipe.StageCategory category) {
			this.id = id;
			this.category = category;
		}

		static Optional<Archetype> fromId(String raw) {
			if (raw == null || raw.isBlank()) {
				return Optional.empty();
			}
			String normalized = raw.trim().toLowerCase(Locale.ROOT);
			for (Archetype value : values()) {
				if (value.id.equals(normalized)) {
					return Optional.of(value);
				}
			}
			return Optional.empty();
		}
	}

	private record WeightedArchetype(
			@Nullable Archetype builtin,
			CustomContentSnapshot.@Nullable ResolvedEntry<CustomArchetype> custom,
			int weight
	) {
		String uniqueKey() {
			return builtin != null ? "builtin:" + builtin.id : "custom:" + custom.id();
		}
	}

	private record WeightedTwist(
			ProceduralRecipe.@Nullable TwistType builtin,
			CustomContentSnapshot.@Nullable ResolvedEntry<CustomTwist> custom,
			int weight,
			boolean griefing,
			boolean combatBlocked
	) {
		String uniqueKey() {
			return builtin != null ? "builtin:" + builtin.name() : "custom:" + custom.id();
		}
	}

	private static final String[] DYE_COLORS = {
			"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
	};
	private static final String[] FIREWORK_SHAPES = {
			"small_ball", "large_ball", "star", "creeper", "burst"
	};

	private static final Identifier FALLBACK_BLOCK = Identifier.withDefaultNamespace("gold_block");
	private static final Identifier FALLBACK_CONTRAST_BLOCK = Identifier.withDefaultNamespace("amethyst_block");
	private static final Identifier FALLBACK_ITEM = Identifier.withDefaultNamespace("diamond");
	private static final Identifier FALLBACK_ENTITY = Identifier.withDefaultNamespace("pig");
	private static final Identifier FALLBACK_EFFECT = Identifier.withDefaultNamespace("speed");
	private static final Identifier FALLBACK_ENCHANTMENT = Identifier.withDefaultNamespace("unbreaking");
	private static final Identifier FALLBACK_PARTICLE = Identifier.withDefaultNamespace("happy_villager");
	private static final Identifier FALLBACK_SOUND = Identifier.withDefaultNamespace("entity.player.levelup");
	private static final Identifier FALLBACK_JUKEBOX_SONG = Identifier.withDefaultNamespace("pigstep");
	private static final Identifier FALLBACK_TRIM_PATTERN = Identifier.withDefaultNamespace("wild");
	private static final Identifier FALLBACK_TRIM_MATERIAL = Identifier.withDefaultNamespace("amethyst");

	private ProceduralPlanner() {
	}

	public static int effectiveLuck(int rawLuck, ProceduralConfig config) {
		return (int) Math.round(Math.clamp(rawLuck * config.luckInfluence(), -100.0, 100.0));
	}

	public static ProceduralRecipe plan(
			long seed,
			int luck,
			ProceduralConfig config,
			ProceduralCatalog.Snapshot catalog
	) {
		return plan(seed, luck, config, catalog, ProceduralAlgorithm.builtinById(config.algorithmId()), CustomContentSnapshot.EMPTY);
	}

	public static ProceduralRecipe plan(
			long seed,
			int luck,
			ProceduralConfig config,
			ProceduralCatalog.Snapshot catalog,
			ProceduralAlgorithm algorithm
	) {
		return plan(seed, luck, config, catalog, algorithm, CustomContentSnapshot.EMPTY);
	}

	private static final Identifier LEVITATION_EFFECT = Identifier.withDefaultNamespace("levitation");

	public static ProceduralRecipe plan(
			long seed,
			int luck,
			ProceduralConfig config,
			ProceduralCatalog.Snapshot catalog,
			ProceduralAlgorithm algorithm,
			CustomContentSnapshot customContent
	) {
		ProceduralAlgorithm effectiveAlg = algorithm != null ? algorithm : ProceduralAlgorithm.DEFAULT;
		CustomContentSnapshot effectiveCustom = customContent != null ? customContent : CustomContentSnapshot.EMPTY;
		int effectiveLuck = effectiveLuck(luck, config);
		long rngSeed = (effectiveAlg.rng().saltWithLuck() && effectiveLuck != 0)
				? (seed ^ ((long) effectiveLuck * effectiveAlg.rng().luckSaltMultiplier()))
				: seed;
		SplittableRandom rng = new SplittableRandom(rngSeed);

		int personalityPct = effectiveAlg.selection().useSignaturePools() ? config.personalityBiasPercent() : 0;
		boolean extendedTheme = effectiveAlg.selection().rollExtendedTheme();
		ProceduralAlgorithm.LuckRules luckRules = effectiveAlg.luckRules();

		Identifier primaryBlock = pickBiasedBlock(rng, effectiveLuck, personalityPct, catalog, luckRules);
		Identifier secondaryBlock = pickPersonalityOrGeneralBlock(rng, personalityPct, catalog, primaryBlock);
		Identifier accentBlock = pickAny(rng, catalog.decorativeBlocks(), secondaryBlock);
		Identifier primaryItem = pickBiasedItem(rng, effectiveLuck, personalityPct, catalog, luckRules);
		Identifier secondaryItem = pickPersonalityOrGeneralItem(rng, personalityPct, catalog, primaryItem);
		Identifier primaryEntity = pickBiasedEntity(rng, effectiveLuck, config.allowBosses(), catalog, luckRules);
		Identifier secondaryEntity = pickAny(rng, catalog.friendlyEntities(), primaryEntity);
		Identifier mobEffect = pickBiasedEffect(rng, effectiveLuck, catalog, luckRules);
		Identifier enchantment = pickAny(rng, catalog.enchantments(), FALLBACK_ENCHANTMENT);
		Identifier particle = pickAny(rng, catalog.simpleParticles(), FALLBACK_PARTICLE);
		Identifier sound = pickAny(rng, catalog.sounds(), FALLBACK_SOUND);

		ProceduralRecipe.SpatialPattern spatialPattern = pickSpatialPattern(rng, effectiveAlg.spatialPatterns());
		ProceduralRecipe.TimingPattern timingPattern = pickTimingPattern(rng, effectiveAlg.timingPatterns(), config.forceTimingPattern());
		ProceduralRecipe.PaletteStrategy paletteStrategy = pickPaletteStrategy(rng, effectiveAlg.paletteStrategies());

		ProceduralRecipe.ThemeVariables baseTheme = createTheme(
				rng, extendedTheme, effectiveLuck, catalog, effectiveAlg,
				primaryBlock, secondaryBlock, accentBlock,
				primaryItem, secondaryItem,
				primaryEntity, secondaryEntity,
				mobEffect, enchantment, particle, sound,
				spatialPattern, timingPattern
		);

		ProceduralRecipe.ThemeVariables contrastTheme = (effectiveAlg.selection().rollContrastTheme()
				|| paletteStrategy != ProceduralRecipe.PaletteStrategy.UNIFIED)
				? buildContrastTheme(rng, extendedTheme, effectiveLuck, personalityPct, config, catalog, baseTheme, effectiveAlg)
				: baseTheme;

		ProceduralAlgorithm.StageRules stageRules = effectiveAlg.stageRules();
		List<WeightedArchetype> candidateArchetypes = filterArchetypes(config, stageRules, effectiveCustom, effectiveLuck);
		int stageSpan = config.maxStages() - config.minStages() + 1;
		int rolledCount = config.minStages() + rng.nextInt(Math.max(1, stageSpan));
		if (config.chaosLevel() >= stageRules.bonusStageMinChaos()
				&& rolledCount < config.maxStages()
				&& rng.nextDouble() < stageRules.bonusStageChance()) {
			rolledCount++;
		}
		int stageCount = stageRules.allowDuplicateArchetypes()
				? rolledCount
				: Math.min(rolledCount, Math.max(1, candidateArchetypes.size()));

		List<WeightedArchetype> pool = new ArrayList<>(candidateArchetypes);
		List<ProceduralRecipe.StageSpec> stages = new ArrayList<>(stageCount);
		List<ProceduralRecipe.ThemeVariables> stageThemes = new ArrayList<>(stageCount);
		for (int i = 0; i < stageCount; i++) {
			WeightedArchetype chosen = drawArchetype(rng, pool, !stageRules.allowDuplicateArchetypes());
			ProceduralRecipe.ThemeVariables stageTheme = switch (paletteStrategy) {
				case UNIFIED -> baseTheme;
				case DUAL_CONTRAST -> (i % 2 == 0) ? baseTheme : contrastTheme;
				case ESCALATING_CHAOS -> (i == 0)
						? baseTheme
						: buildContrastTheme(rng, extendedTheme, effectiveLuck, personalityPct, config, catalog, baseTheme, effectiveAlg);
			};
			stageThemes.add(stageTheme);
			if (chosen.custom() != null) {
				stages.add(buildCustomStage(chosen.custom(), effectiveLuck, config.chaosLevel(), seed, stageTheme, null));
			} else {
				stages.add(buildStage(chosen.builtin(), rng, effectiveLuck, personalityPct, config, catalog, stageTheme, effectiveAlg));
			}
		}

		List<ProceduralRecipe.TwistSpec> twists = rollTwists(seed, rng, effectiveLuck, personalityPct, config, catalog, baseTheme, effectiveAlg, effectiveCustom);
		List<String> adjectives = nonEmptyList(effectiveAlg.titleRules().adjectives(), ProceduralAlgorithm.TitleRules.DEFAULT.adjectives());
		List<String> nouns = nonEmptyList(effectiveAlg.titleRules().nouns(), ProceduralAlgorithm.TitleRules.DEFAULT.nouns());
		String title = adjectives.get(rng.nextInt(adjectives.size())) + " "
				+ formatName(primaryBlock) + " "
				+ nouns.get(rng.nextInt(nouns.size()));
		if (effectiveCustom != CustomContentSnapshot.EMPTY) {
			stages = resolveCustomStageTitles(stages, stageThemes, effectiveLuck, config.chaosLevel(), seed, title);
			twists = resolveCustomTwistTitles(twists, baseTheme, effectiveLuck, config.chaosLevel(), seed, title);
		}
		String summary = buildSummary(seed, luck, stages, twists);

		return new ProceduralRecipe(
				seed,
				luck,
				config.chaosLevel(),
				config.algorithmId(),
				title,
				summary,
				paletteStrategy,
				baseTheme,
				List.copyOf(stages),
				List.copyOf(twists)
		);
	}

	private static ProceduralRecipe.ThemeVariables createTheme(
			SplittableRandom rng,
			boolean extended,
			int effectiveLuck,
			ProceduralCatalog.Snapshot catalog,
			ProceduralAlgorithm algorithm,
			Identifier primaryBlock,
			Identifier secondaryBlock,
			Identifier accentBlock,
			Identifier primaryItem,
			Identifier secondaryItem,
			Identifier primaryEntity,
			Identifier secondaryEntity,
			Identifier mobEffect,
			Identifier enchantment,
			Identifier particle,
			Identifier sound,
			ProceduralRecipe.SpatialPattern spatialPattern,
			ProceduralRecipe.TimingPattern timingPattern
	) {
		if (!extended) {
			return new ProceduralRecipe.ThemeVariables(
					primaryBlock, secondaryBlock, accentBlock,
					primaryItem, secondaryItem, primaryEntity, secondaryEntity,
					mobEffect, enchantment, particle, sound,
					spatialPattern, timingPattern
			);
		}
		Identifier secondaryEffect = pickBiasedEffect(rng, effectiveLuck, catalog, algorithm.luckRules());
		Identifier secondaryEnchant = pickAny(rng, catalog.enchantments(), enchantment);
		int primaryColorIdx = rng.nextInt(DYE_COLORS.length);
		int secondaryColorIdx = rng.nextInt(DYE_COLORS.length);
		if (secondaryColorIdx == primaryColorIdx) {
			secondaryColorIdx = (primaryColorIdx + 3) % DYE_COLORS.length;
		}
		String primaryColor = DYE_COLORS[primaryColorIdx];
		String secondaryColor = DYE_COLORS[secondaryColorIdx];
		List<ProceduralAlgorithm.AttributeOption> attrs = nonEmptyList(
				algorithm.stageRules().attributes(), ProceduralAlgorithm.DEFAULT_ATTRIBUTES);
		String themeAttribute = attrs.get(rng.nextInt(attrs.size())).name();
		String fireworkShape = FIREWORK_SHAPES[rng.nextInt(FIREWORK_SHAPES.length)];
		Identifier jukeboxSong = pickAny(rng, catalog.jukeboxSongs(), FALLBACK_JUKEBOX_SONG);
		Identifier trimPattern = pickAny(rng, catalog.trimPatterns(), FALLBACK_TRIM_PATTERN);
		Identifier trimMaterial = pickAny(rng, catalog.trimMaterials(), FALLBACK_TRIM_MATERIAL);
		return new ProceduralRecipe.ThemeVariables(
				primaryBlock, secondaryBlock, accentBlock,
				primaryItem, secondaryItem, primaryEntity, secondaryEntity,
				mobEffect, enchantment, particle, sound,
				spatialPattern, timingPattern,
				secondaryEffect, secondaryEnchant,
				primaryColor, secondaryColor, themeAttribute, fireworkShape,
				jukeboxSong, trimPattern, trimMaterial
		);
	}

	private static ProceduralRecipe.ThemeVariables buildContrastTheme(
			SplittableRandom rng,
			boolean extendedTheme,
			int effectiveLuck,
			int personalityPct,
			ProceduralConfig config,
			ProceduralCatalog.Snapshot catalog,
			ProceduralRecipe.ThemeVariables base,
			ProceduralAlgorithm algorithm
	) {
		ProceduralAlgorithm.LuckRules luckRules = algorithm.luckRules();
		Identifier blockA = pickPersonalityOrGeneralBlock(rng, personalityPct, catalog, FALLBACK_CONTRAST_BLOCK);
		Identifier blockB = pickPersonalityOrGeneralBlock(rng, personalityPct, catalog, base.secondaryBlock());
		Identifier accent = pickAny(rng, catalog.decorativeBlocks(), blockA);
		Identifier itemA = pickBiasedItem(rng, effectiveLuck, personalityPct, catalog, luckRules);
		Identifier itemB = pickPersonalityOrGeneralItem(rng, personalityPct, catalog, itemA);
		Identifier entityA = pickBiasedEntity(rng, effectiveLuck, config.allowBosses(), catalog, luckRules);
		Identifier entityB = pickBiasedEntity(rng, -effectiveLuck / 2, false, catalog, luckRules);
		Identifier effect = pickBiasedEffect(rng, effectiveLuck, catalog, luckRules);
		Identifier ench = pickAny(rng, catalog.enchantments(), base.enchantment());
		Identifier particle = pickAny(rng, catalog.simpleParticles(), base.particle());
		Identifier sound = pickAny(rng, catalog.sounds(), base.sound());
		return createTheme(
				rng, extendedTheme, effectiveLuck, catalog, algorithm,
				blockA, blockB, accent, itemA, itemB, entityA, entityB,
				effect, ench, particle, sound,
				base.spatialPattern(), base.timingPattern()
		);
	}

	private static ProceduralRecipe.SpatialPattern pickSpatialPattern(SplittableRandom rng, List<String> allowed) {
		List<ProceduralRecipe.SpatialPattern> valid = new ArrayList<>();
		if (allowed != null) {
			for (String raw : allowed) {
				parseEnum(ProceduralRecipe.SpatialPattern.class, raw).ifPresent(valid::add);
			}
		}
		if (valid.isEmpty()) {
			return pickEnum(rng, ProceduralRecipe.SpatialPattern.class);
		}
		return valid.get(rng.nextInt(valid.size()));
	}

	private static ProceduralRecipe.TimingPattern pickTimingPattern(
			SplittableRandom rng,
			List<String> allowed,
			String forcedPattern
	) {
		List<ProceduralRecipe.TimingPattern> valid = new ArrayList<>();
		if (allowed != null) {
			for (String raw : allowed) {
				parseEnum(ProceduralRecipe.TimingPattern.class, raw).ifPresent(valid::add);
			}
		}
		ProceduralRecipe.TimingPattern rolled = valid.isEmpty()
				? pickEnum(rng, ProceduralRecipe.TimingPattern.class)
				: valid.get(rng.nextInt(valid.size()));
		if (forcedPattern == null || forcedPattern.isBlank() || "random".equalsIgnoreCase(forcedPattern)) {
			return rolled;
		}
		return parseEnum(ProceduralRecipe.TimingPattern.class, forcedPattern).orElse(rolled);
	}

	private static ProceduralRecipe.PaletteStrategy pickPaletteStrategy(
			SplittableRandom rng,
			List<ProceduralAlgorithm.WeightedId> strategies
	) {
		if (strategies == null || strategies.isEmpty()) {
			return ProceduralRecipe.PaletteStrategy.UNIFIED;
		}
		List<ProceduralRecipe.PaletteStrategy> resolved = new ArrayList<>();
		List<Integer> weights = new ArrayList<>();
		for (ProceduralAlgorithm.WeightedId entry : strategies) {
			if (entry.weight() <= 0) {
				continue;
			}
			parseEnum(ProceduralRecipe.PaletteStrategy.class, entry.id()).ifPresent(val -> {
				resolved.add(val);
				weights.add(entry.weight());
			});
		}
		if (resolved.isEmpty()) {
			return ProceduralRecipe.PaletteStrategy.UNIFIED;
		}
		if (resolved.size() == 1) {
			return resolved.getFirst();
		}
		return pickWeighted(rng, resolved, weights);
	}

	private static List<WeightedArchetype> filterArchetypes(
			ProceduralConfig config,
			ProceduralAlgorithm.StageRules stageRules,
			CustomContentSnapshot customContent,
			int effectiveLuck
	) {
		Set<ProceduralRecipe.StageCategory> allowedCategories = EnumSet.noneOf(ProceduralRecipe.StageCategory.class);
		if (config.categories().isEmpty()) {
			allowedCategories.addAll(EnumSet.allOf(ProceduralRecipe.StageCategory.class));
		} else {
			for (String raw : config.categories()) {
				String normalized = raw.trim().toLowerCase(Locale.ROOT);
				for (ProceduralRecipe.StageCategory cat : ProceduralRecipe.StageCategory.values()) {
					if (cat.id().equals(normalized)) {
						allowedCategories.add(cat);
					}
				}
			}
			if (allowedCategories.isEmpty()) {
				allowedCategories.addAll(EnumSet.allOf(ProceduralRecipe.StageCategory.class));
			}
		}

		List<WeightedArchetype> result = new ArrayList<>();
		Set<String> seenKeys = new HashSet<>();
		for (ProceduralAlgorithm.ArchetypeEntry entry : stageRules.archetypes()) {
			int resolvedWeight = entry.effectiveWeight(effectiveLuck);
			if (resolvedWeight <= 0) {
				continue;
			}
			Optional<Archetype> opt = Archetype.fromId(entry.id());
			if (opt.isPresent()) {
				Archetype archetype = opt.get();
				if (!isArchetypeEligible(config, allowedCategories, archetype.category,
						entry.griefing(), entry.inventoryTrick(), entry.interactiveChallenge(), entry.combatBlocked())) {
					continue;
				}
				WeightedArchetype picked = new WeightedArchetype(archetype, null, resolvedWeight);
				seenKeys.add(picked.uniqueKey());
				result.add(picked);
				continue;
			}

			Optional<CustomContentSnapshot.ResolvedEntry<CustomArchetype>> customOpt = customContent.findArchetype(entry.id());
			if (customOpt.isPresent()) {
				CustomContentSnapshot.ResolvedEntry<CustomArchetype> resolved = customOpt.get();
				CustomArchetype c = resolved.value();
				if (effectiveLuck < c.minLuck() || effectiveLuck > c.maxLuck() || config.chaosLevel() < c.minChaos()) {
					continue;
				}
				if (!isArchetypeEligible(config, allowedCategories, c.resolvedCategory(),
						entry.griefing() || c.griefing(),
						entry.inventoryTrick() || c.inventoryTrick(),
						entry.interactiveChallenge() || c.interactiveChallenge(),
						entry.combatBlocked() || c.combatBlocked())) {
					continue;
				}
				WeightedArchetype picked = new WeightedArchetype(null, resolved, resolvedWeight);
				if (seenKeys.add(picked.uniqueKey())) {
					result.add(picked);
				}
			}
		}

		for (Map.Entry<Identifier, CustomArchetype> mapEntry : customContent.archetypes().entrySet()) {
			CustomContentSnapshot.ResolvedEntry<CustomArchetype> resolved =
					new CustomContentSnapshot.ResolvedEntry<>(mapEntry.getKey(), mapEntry.getValue());
			CustomArchetype c = resolved.value();
			String key = "custom:" + resolved.id();
			if (seenKeys.contains(key) || !c.matchesGenerator(config.algorithmId())) {
				continue;
			}
			if (effectiveLuck < c.minLuck() || effectiveLuck > c.maxLuck() || config.chaosLevel() < c.minChaos()) {
				continue;
			}
			if (!isArchetypeEligible(config, allowedCategories, c.resolvedCategory(),
					c.griefing(), c.inventoryTrick(), c.interactiveChallenge(), c.combatBlocked())) {
				continue;
			}
			seenKeys.add(key);
			result.add(new WeightedArchetype(null, resolved, c.autoWeight()));
		}

		if (result.isEmpty()) {
			for (String fallbackId : stageRules.fallbackArchetypes()) {
				Archetype.fromId(fallbackId).ifPresent(a -> result.add(new WeightedArchetype(a, null, 1)));
			}
		}
		if (result.isEmpty()) {
			result.add(new WeightedArchetype(Archetype.CURSED_LOOT, null, 1));
			result.add(new WeightedArchetype(Archetype.TEMP_ATTRIBUTE, null, 1));
			result.add(new WeightedArchetype(Archetype.LINGERING_ZONE, null, 1));
		}
		return result;
	}

	private static boolean isArchetypeEligible(
			ProceduralConfig config,
			Set<ProceduralRecipe.StageCategory> allowedCategories,
			ProceduralRecipe.StageCategory category,
			boolean griefing,
			boolean inventoryTrick,
			boolean interactiveChallenge,
			boolean combatBlocked
	) {
		if (!allowedCategories.contains(category)) {
			return false;
		}
		if (!config.allowGriefing() && griefing) {
			return false;
		}
		if (!config.allowInventoryTricks() && inventoryTrick) {
			return false;
		}
		if (!config.allowInteractiveChallenges() && interactiveChallenge) {
			return false;
		}
		return !(config.combatMode() && combatBlocked);
	}

	private static WeightedArchetype drawArchetype(SplittableRandom rng, List<WeightedArchetype> pool, boolean remove) {
		if (pool.size() == 1) {
			return remove ? pool.remove(0) : pool.getFirst();
		}
		int firstWeight = pool.getFirst().weight();
		boolean uniform = true;
		int totalWeight = 0;
		for (WeightedArchetype item : pool) {
			totalWeight += item.weight();
			if (item.weight() != firstWeight) {
				uniform = false;
			}
		}
		if (uniform || totalWeight <= 0) {
			int idx = rng.nextInt(pool.size());
			return remove ? pool.remove(idx) : pool.get(idx);
		}
		int roll = rng.nextInt(totalWeight);
		int running = 0;
		for (int i = 0; i < pool.size(); i++) {
			running += pool.get(i).weight();
			if (roll < running) {
				return remove ? pool.remove(i) : pool.get(i);
			}
		}
		int last = pool.size() - 1;
		return remove ? pool.remove(last) : pool.get(last);
	}

	private static ProceduralRecipe.CustomStage buildCustomStage(
			CustomContentSnapshot.ResolvedEntry<CustomArchetype> entry,
			int luck,
			int chaos,
			long seed,
			ProceduralRecipe.ThemeVariables theme,
			@Nullable String title
	) {
		CustomArchetype def = entry.value();
		String name = ThemeTemplateResolver.resolveText(def.displayName(), theme, luck, chaos, seed, title);
		String desc = ThemeTemplateResolver.resolveText(def.description(), theme, luck, chaos, seed, title);
		List<JsonElement> resolvedEffects = resolveJsonEffectList(def.effects(), theme, luck, chaos, seed, title);
		return new ProceduralRecipe.CustomStage(entry.id(), name, desc, def.resolvedCategory(), resolvedEffects);
	}

	private static List<JsonElement> resolveJsonEffectList(
			List<JsonElement> rawEffects,
			ProceduralRecipe.ThemeVariables theme,
			int luck,
			int chaos,
			long seed,
			@Nullable String title
	) {
		int limit = Math.min(rawEffects.size(), 16);
		List<JsonElement> resolved = new ArrayList<>(limit);
		for (int i = 0; i < limit; i++) {
			resolved.add(ThemeTemplateResolver.resolveElement(rawEffects.get(i), theme, luck, chaos, seed, title));
		}
		return List.copyOf(resolved);
	}

	private static List<ProceduralRecipe.StageSpec> resolveCustomStageTitles(
			List<ProceduralRecipe.StageSpec> stages,
			List<ProceduralRecipe.ThemeVariables> stageThemes,
			int luck,
			int chaos,
			long seed,
			String title
	) {
		boolean anyCustom = false;
		for (ProceduralRecipe.StageSpec stage : stages) {
			if (stage instanceof ProceduralRecipe.CustomStage) {
				anyCustom = true;
				break;
			}
		}
		if (!anyCustom) {
			return stages;
		}
		List<ProceduralRecipe.StageSpec> updated = new ArrayList<>(stages.size());
		for (int i = 0; i < stages.size(); i++) {
			ProceduralRecipe.StageSpec stage = stages.get(i);
			if (stage instanceof ProceduralRecipe.CustomStage cs) {
				ProceduralRecipe.ThemeVariables theme = stageThemes.get(i);
				String name = ThemeTemplateResolver.resolveText(cs.displayName(), theme, luck, chaos, seed, title);
				String desc = ThemeTemplateResolver.resolveText(cs.resolvedDescription(), theme, luck, chaos, seed, title);
				List<JsonElement> effects = resolveJsonEffectList(cs.resolvedEffects(), theme, luck, chaos, seed, title);
				updated.add(new ProceduralRecipe.CustomStage(cs.archetypeId(), name, desc, cs.category(), effects));
			} else {
				updated.add(stage);
			}
		}
		return List.copyOf(updated);
	}

	private static List<ProceduralRecipe.TwistSpec> resolveCustomTwistTitles(
			List<ProceduralRecipe.TwistSpec> twists,
			ProceduralRecipe.ThemeVariables theme,
			int luck,
			int chaos,
			long seed,
			String title
	) {
		boolean anyCustom = false;
		for (ProceduralRecipe.TwistSpec twist : twists) {
			if (twist.customTwist().isPresent()) {
				anyCustom = true;
				break;
			}
		}
		if (!anyCustom) {
			return twists;
		}
		List<ProceduralRecipe.TwistSpec> updated = new ArrayList<>(twists.size());
		for (ProceduralRecipe.TwistSpec twist : twists) {
			if (twist.customTwist().isPresent()) {
				ProceduralRecipe.CustomTwistData ct = twist.customTwist().get();
				String name = ThemeTemplateResolver.resolveText(ct.displayName(), theme, luck, chaos, seed, title);
				String desc = ThemeTemplateResolver.resolveText(ct.resolvedDescription(), theme, luck, chaos, seed, title);
				List<JsonElement> effects = resolveJsonEffectList(ct.resolvedEffects(), theme, luck, chaos, seed, title);
				updated.add(new ProceduralRecipe.TwistSpec(
						twist.type(), twist.delayTicks(), twist.twistBlock(), twist.twistEntity(), twist.twistItem(), twist.childSeed(),
						Optional.of(new ProceduralRecipe.CustomTwistData(ct.twistId(), name, desc, ct.preStage(), effects))
				));
			} else {
				updated.add(twist);
			}
		}
		return List.copyOf(updated);
	}

	private static ProceduralRecipe.StageSpec buildStage(
			Archetype archetype,
			SplittableRandom rng,
			int luck,
			int personalityPct,
			ProceduralConfig config,
			ProceduralCatalog.Snapshot catalog,
			ProceduralRecipe.ThemeVariables theme,
			ProceduralAlgorithm algorithm
	) {
		int chaos = config.chaosLevel();
		ProceduralAlgorithm.LuckRules luckRules = algorithm.luckRules();
		ProceduralAlgorithm.StageRules stageRules = algorithm.stageRules();
		ProceduralAlgorithm.StageTuning tuning = stageRules.tuning();

		return switch (archetype) {
			case STRUCTURE -> {
				boolean useTemplate = !catalog.structureTemplates().isEmpty() && rng.nextDouble() < tuning.structureTemplateChance();
				Optional<Identifier> templateId = useTemplate
						? Optional.of(pickAny(rng, catalog.structureTemplates(), null))
						: Optional.empty();
				ProceduralRecipe.StructureShape shape = pickEnum(rng, ProceduralRecipe.StructureShape.class);
				List<Identifier> palette = List.of(theme.primaryBlock(), theme.secondaryBlock(), theme.accentBlock());
				int size = 3 + rng.nextInt(2 + chaos);
				float integrity = rng.nextDouble() < 0.35 ? (0.65F + (float) rng.nextDouble() * 0.3F) : 1.0F;
				yield new ProceduralRecipe.StructureStage(templateId, shape, palette, size, integrity, rng.nextBoolean());
			}
			case BLOCK_TRANSMUTE -> {
				List<String> patterns = nonEmptyList(tuning.transmutePatterns(), ProceduralAlgorithm.StageTuning.CLASSIC.transmutePatterns());
				String pattern = patterns.get(rng.nextInt(patterns.size()));
				int radius = 3 + rng.nextInt(2 + chaos);
				List<Identifier> palette = rng.nextBoolean()
						? List.of(theme.primaryBlock(), theme.secondaryBlock())
						: List.of(theme.primaryBlock(), theme.secondaryBlock(), theme.accentBlock());
				yield new ProceduralRecipe.TransmuteStage(pattern, radius, palette);
			}
			case MOB_TOTEM -> {
				int height = 1 + rng.nextInt(Math.min(4, 1 + chaos));
				List<Identifier> stack = new ArrayList<>(height);
				for (int i = 0; i < height; i++) {
					stack.add(i == 0
							? theme.primaryEntity()
							: pickBiasedEntity(rng, luck, config.allowBosses(), catalog, luckRules));
				}
				float scale = 0.55F + (float) (rng.nextDouble() * (0.9 + chaos * 0.25));
				Identifier gear = pickAny(rng, catalog.gearItems(), theme.primaryItem());
				yield new ProceduralRecipe.MobTotemStage(
						List.copyOf(stack),
						scale,
						rng.nextDouble() < 0.6,
						rng.nextDouble() < 0.55,
						gear,
						theme.enchantment(),
						theme.mobEffect(),
						formatName(stack.getLast()) + " Totem"
				);
			}
			case CURSED_LOOT -> {
				int itemTypes = 1 + rng.nextInt(3);
				List<Identifier> items = new ArrayList<>(itemTypes);
				items.add(theme.primaryItem());
				for (int i = 1; i < itemTypes; i++) {
					items.add(pickBiasedItem(rng, luck, personalityPct, catalog, luckRules));
				}
				int enchantLevel = 1 + rng.nextInt(3 + chaos);
				int count = 2 + rng.nextInt(4 + chaos * 2);
				String[] patterns = {"fountain", "ring", "pinata"};
				String pattern = patterns[rng.nextInt(patterns.length)];
				double gliderChance = luck >= 0
						? Math.clamp(tuning.gliderBaseChance() + (luck / 100.0) * tuning.gliderLuckSlope(), 0.0, 1.0)
						: 0.0;
				List<String> adjectives = nonEmptyList(algorithm.titleRules().adjectives(), ProceduralAlgorithm.TitleRules.DEFAULT.adjectives());
				yield new ProceduralRecipe.CursedLootStage(
						List.copyOf(items),
						theme.enchantment(),
						enchantLevel,
						count,
						rng.nextDouble() < gliderChance,
						true,
						pattern,
						adjectives.get(rng.nextInt(adjectives.size())) + " " + formatName(theme.primaryItem())
				);
			}
			case TEMP_ATTRIBUTE -> buildAttributeStage(rng, luck, config, stageRules);
			case BLOCK_FOUNTAIN -> {
				List<Identifier> palette = List.of(theme.primaryBlock(), theme.secondaryBlock(), theme.accentBlock());
				int count = 6 + rng.nextInt(6 + chaos * 3);
				List<String> patterns = nonEmptyList(tuning.fountainPatterns(), ProceduralAlgorithm.StageTuning.CLASSIC.fountainPatterns());
				String pattern = patterns.get(rng.nextInt(patterns.size()));
				double speed = 0.45 + rng.nextDouble() * 0.45;
				boolean hurt = "tiered".equalsIgnoreCase(tuning.fountainHurtMode())
						? rng.nextDouble() < (luck >= 20 ? 0.08 : (luck <= -20 ? 0.55 : 0.28))
						: (luck < 15 && rng.nextDouble() < 0.45);
				yield new ProceduralRecipe.BlockFountainStage(palette, count, pattern, speed, hurt, rng.nextDouble() < 0.35);
			}
			case GRAVITY_WELL -> {
				List<String> modes = nonEmptyList(tuning.gravityModes(), ProceduralAlgorithm.StageTuning.EXPANDED.gravityModes());
				if (luck > -20) {
					List<String> saferModes = modes.stream().filter(m -> !"anti_gravity".equals(m)).toList();
					if (!saferModes.isEmpty()) {
						modes = saferModes;
					}
				}
				String mode = modes.get(rng.nextInt(modes.size()));
				double radius = 6.0 + rng.nextInt(5 + chaos);
				double strength = 0.14 + rng.nextDouble() * (0.14 + chaos * 0.04);
				int duration = 60 + rng.nextInt(60 + chaos * 20);
				yield new ProceduralRecipe.GravityWellStage(mode, radius, strength, duration, theme.particle());
			}
			case POSITION_SWAP -> {
				List<String> modes = nonEmptyList(tuning.warpModes(), ProceduralAlgorithm.StageTuning.EXPANDED.warpModes());
				List<String> saferModes = modes.stream().filter(m -> !"sky_drop".equals(m)).toList();
				if (!saferModes.isEmpty()) {
					modes = saferModes;
				}
				String mode = modes.get(rng.nextInt(modes.size()));
				double distance = 6.0 + rng.nextInt(8 + chaos * 2);
				boolean slimePad = false;
				yield new ProceduralRecipe.PositionSwapStage(mode, distance, slimePad);
			}
			case WEATHER_SKY -> {
				String[] weathers = luck >= 20
						? new String[]{"clear", "rain", "keep"}
						: new String[]{"clear", "rain", "thunder", "keep"};
				String weather = weathers[rng.nextInt(weathers.length)];
				Optional<Long> timeShift = rng.nextDouble() < 0.65
						? Optional.of(switch (rng.nextInt(4)) {
							case 0 -> 1000L;
							case 1 -> 6000L;
							case 2 -> 13000L;
							default -> 18500L;
						})
						: Optional.empty();
				int lightningCount = "thunder".equals(weather) ? 1 + rng.nextInt(2 + chaos) : 0;
				yield new ProceduralRecipe.WeatherSkyStage(weather, timeShift, lightningCount);
			}
			case LINGERING_ZONE -> {
				List<Identifier> effects = new ArrayList<>();
				effects.add(theme.mobEffect());
				if (rng.nextDouble() < 0.5) {
					effects.add(pickBiasedEffect(rng, luck, catalog, luckRules));
				}
				int count = 1 + rng.nextInt(Math.min(4, 1 + chaos));
				float radius = 2.5F + (float) rng.nextDouble() * 2.5F;
				int duration = 120 + rng.nextInt(160);
				int amplifier = rng.nextInt(Math.max(1, Math.min(3, chaos)));
				String[] patterns = {"point", "ring"};
				yield new ProceduralRecipe.LingeringZoneStage(
						List.copyOf(effects),
						count,
						radius,
						duration,
						amplifier,
						theme.particle(),
						patterns[rng.nextInt(patterns.length)]
				);
			}
			case CHAIN_REACTION -> {
				String[] waveEffects = config.allowGriefing()
						? new String[]{"particles_and_sound", "lightning", "wind_charge", "falling_blocks", "fireworks"}
						: new String[]{"particles_and_sound", "wind_charge", "fireworks"};
				String waveEffect = waveEffects[rng.nextInt(waveEffects.length)];
				int waves = 3 + rng.nextInt(3);
				int interval = 6 + rng.nextInt(8);
				double step = 1.5 + rng.nextDouble() * 1.2;
				yield new ProceduralRecipe.ChainReactionStage(
						waveEffect, waves, interval, step, theme.primaryBlock(), theme.particle(), theme.sound()
				);
			}
			case INVENTORY_TRICK -> {
				List<String> modes = nonEmptyList(tuning.inventoryModes(), ProceduralAlgorithm.StageTuning.CLASSIC.inventoryModes());
				String mode = modes.get(rng.nextInt(modes.size()));
				Identifier novelty = pickAny(rng, catalog.noveltyItems(), theme.secondaryItem());
				yield new ProceduralRecipe.InventoryTrickStage(mode, novelty, 5 + rng.nextInt(6));
			}
			case MOB_SWARM -> {
				String[] formations = {"circle", "ambush_ring", "tiny_swarm", "parachute_drop"};
				String formation = formations[rng.nextInt(formations.length)];
				int count = 3 + rng.nextInt(3 + chaos);
				float scale = "tiny_swarm".equals(formation) ? (0.4F + (float) rng.nextDouble() * 0.25F) : (0.75F + (float) rng.nextDouble() * 0.65F);
				List<Identifier> swarmEntities = List.of(
						theme.primaryEntity(),
						pickBiasedEntity(rng, luck, false, catalog, luckRules)
				);
				Identifier gear = pickAny(rng, catalog.gearItems(), theme.primaryItem());
				yield new ProceduralRecipe.MobSwarmStage(
						swarmEntities, formation, count, scale, rng.nextBoolean(), gear, theme.enchantment(), theme.mobEffect()
				);
			}
			case PROJECTILE_BARRAGE -> {
				String[] kinds = luck >= 20
						? new String[]{"firework", "xp_bottle", "snowball", "wind_charge"}
						: new String[]{"evoker_fangs", "wind_charge", "fireball", "arrow_fan", "snowball", "xp_bottle"};
				String kind = (luck <= -25 && rng.nextDouble() < 0.25)
						? "shulker_bullet"
						: kinds[rng.nextInt(kinds.length)];
				String[] patterns = {"ring_outward", "fountain_geyser", "evoker_fang_lines", "sky_meteor"};
				String pattern = "evoker_fangs".equals(kind) ? "evoker_fang_lines" : patterns[rng.nextInt(patterns.length)];
				int count = 6 + rng.nextInt(5 + chaos * 2);
				double speed = 0.65 + rng.nextDouble() * 0.6;
				yield new ProceduralRecipe.ProjectileBarrageStage(kind, pattern, count, speed);
			}
			case MIMIC_CONTAINER -> {
				boolean barrel = rng.nextBoolean();
				List<Identifier> loot = List.of(
						theme.primaryItem(),
						pickBiasedItem(rng, Math.max(20, luck), personalityPct, catalog, luckRules),
						pickBiasedItem(rng, luck, personalityPct, catalog, luckRules)
				);
				boolean trapped = luck <= 20 && rng.nextDouble() < (luck <= -20 ? 0.85 : 0.55);
				String[] payoffs = {"ambush_mobs", "wind_burst", "jackpot_scatter"};
				String payoff = payoffs[rng.nextInt(payoffs.length)];
				yield new ProceduralRecipe.MimicContainerStage(barrel, loot, theme.enchantment(), trapped, payoff, theme.primaryEntity());
			}
			case TIMED_CHALLENGE -> {
				List<String> kinds = nonEmptyList(tuning.challengeKinds(), ProceduralAlgorithm.StageTuning.EXPANDED.challengeKinds());
				String kind = kinds.get(rng.nextInt(kinds.size()));
				int duration = 60 + rng.nextInt(60);
				Identifier reward = pickAny(rng, catalog.treasureItems(), theme.primaryItem());
				Identifier punish = pickAny(rng, catalog.hostileEntities(), theme.primaryEntity());
				yield new ProceduralRecipe.TimedChallengeStage(kind, duration, theme.primaryBlock(), reward, punish);
			}
			case WORLD_ANOMALY -> {
				List<String> baseKinds = nonEmptyList(tuning.anomalyKinds(), ProceduralAlgorithm.StageTuning.EXPANDED.anomalyKinds());
				List<String> allowedKinds = config.allowGriefing()
						? baseKinds
						: baseKinds.stream().filter(k -> !"midas_footsteps".equals(k)).toList();
				if (allowedKinds.isEmpty()) {
					allowedKinds = List.of("spring_trail");
				}
				String kind = allowedKinds.get(rng.nextInt(allowedKinds.size()));
				int duration = 100 + rng.nextInt(80 + chaos * 20);
				List<Identifier> palette = List.of(theme.primaryBlock(), theme.secondaryBlock(), theme.accentBlock());
				yield new ProceduralRecipe.WorldAnomalyStage(kind, duration, palette, theme.particle());
			}
			case REACTIVE_TRAP -> {
				String[] triggers = config.allowGriefing()
						? new String[]{"on_mob_death", "on_block_break", "proximity_mines"}
						: new String[]{"on_mob_death", "proximity_mines"};
				String trig = triggers[rng.nextInt(triggers.length)];
				int duration = 180 + rng.nextInt(140);
				Identifier targetId = "on_mob_death".equals(trig) ? theme.primaryEntity() : theme.primaryBlock();
				String[] payoffs = luck >= 20
						? new String[]{"loot_jackpot", "heal_buff", "mini_explosion"}
						: new String[]{"wind_burst", "mob_ambush", "mini_explosion", "loot_jackpot"};
				String payoff = payoffs[rng.nextInt(payoffs.length)];
				yield new ProceduralRecipe.ReactiveTrapStage(
						trig, duration, targetId, payoff,
						pickAny(rng, catalog.treasureItems(), theme.primaryItem()),
						pickBiasedEntity(rng, luck, false, catalog, luckRules)
				);
			}
			case ENTITY_MUTATOR -> {
				List<String> muts = nonEmptyList(tuning.entityMutations(), ProceduralAlgorithm.StageTuning.EXPANDED.entityMutations());
				String mut = muts.get(rng.nextInt(muts.size()));
				double radius = 7.0 + rng.nextInt(4 + chaos);
				Identifier prop = pickAny(rng, catalog.noveltyItems(), theme.secondaryItem());
				yield new ProceduralRecipe.EntityMutatorStage(mut, radius, prop, theme.mobEffect());
			}
			case LUCKY_ROULETTE -> {
				List<Identifier> previews = List.of(
						theme.primaryBlock(),
						theme.secondaryBlock(),
						theme.accentBlock(),
						pickBiasedBlock(rng, luck, personalityPct, catalog, luckRules)
				);
				String[] payoffs = {"jackpot_loot", "mob_totem", "mini_fountain", "mystery_buff"};
				String payoff = payoffs[rng.nextInt(payoffs.length)];
				yield new ProceduralRecipe.LuckyRouletteStage(
						previews,
						payoff,
						theme.primaryBlock(),
						pickBiasedItem(rng, luck, personalityPct, catalog, luckRules),
						theme.primaryEntity()
				);
			}
			case COMPONENT_RELIC -> {
				String[] modes = {
						"edible_relic", "totem_relic", "wearable_charm",
						"attribute_tool", "custom_brew", "trimmed_gear", "music_relic"
				};
				String mode = modes[rng.nextInt(modes.length)];
				Identifier baseItem = switch (mode) {
					case "attribute_tool", "wearable_charm" -> pickAny(rng, catalog.gearItems(), theme.primaryItem());
					case "edible_relic" -> rng.nextBoolean()
							? pickAny(rng, catalog.consumableItems(), theme.primaryItem())
							: theme.primaryItem();
					default -> theme.primaryItem();
				};
				Identifier remainderItem = pickAny(rng, catalog.signatureItems(), theme.secondaryItem());
				List<ProceduralAlgorithm.AttributeOption> attrs = nonEmptyList(
						stageRules.attributes(), ProceduralAlgorithm.DEFAULT_ATTRIBUTES);
				ProceduralAlgorithm.AttributeOption chosenAttr = attrs.stream()
						.filter(a -> a.name().equals(theme.themeAttribute()))
						.findFirst()
						.orElseGet(() -> attrs.get(rng.nextInt(attrs.size())));
				double goodProb = Math.clamp(0.5 + (luck / 100.0) * 0.4, 0.1, 0.9);
				double attrDelta = rng.nextDouble() < goodProb ? chosenAttr.goodDelta() : chosenAttr.chaoticDelta();
				int enchLevel = 1 + rng.nextInt(2 + chaos);
				List<String> adjectives = nonEmptyList(algorithm.titleRules().adjectives(), ProceduralAlgorithm.TitleRules.DEFAULT.adjectives());
				String label = adjectives.get(rng.nextInt(adjectives.size())) + " " + formatName(baseItem);
				yield new ProceduralRecipe.ComponentRelicStage(
						mode,
						baseItem,
						remainderItem,
						theme.enchantment(),
						theme.secondaryEnchantment(),
						enchLevel,
						theme.mobEffect(),
						theme.secondaryMobEffect(),
						chosenAttr.name(),
						attrDelta,
						chosenAttr.operation(),
						theme.primaryColor(),
						theme.jukeboxSong(),
						theme.trimPattern(),
						theme.trimMaterial(),
						theme.sound(),
						label
				);
			}
			case CUSTOM_TRADER -> {
				List<String> adjectives = nonEmptyList(algorithm.titleRules().adjectives(), ProceduralAlgorithm.TitleRules.DEFAULT.adjectives());
				String traderTitle = adjectives.get(rng.nextInt(adjectives.size())) + " "
						+ formatName(theme.primaryBlock()) + " Peddler";
				Identifier mount = pickAny(rng, catalog.friendlyEntities(), theme.secondaryEntity());
				Identifier treasure = pickAny(rng, catalog.treasureItems(), theme.primaryItem());
				yield new ProceduralRecipe.CustomTraderStage(
						traderTitle,
						mount,
						theme.primaryBlock(),
						theme.primaryItem(),
						theme.secondaryItem(),
						treasure,
						theme.enchantment(),
						theme.mobEffect(),
						theme.secondaryMobEffect(),
						theme.primaryColor(),
						luck
				);
			}
			case REDSTONE_CONTRAPTION -> {
				String[] modes = config.allowGriefing()
						? new String[]{"dispenser_burst", "jukebox_shrine", "slime_launcher", "tnt_disguise_salute", "mob_spawner_altar"}
						: new String[]{"jukebox_shrine", "tnt_disguise_salute"};
				String mode = modes[rng.nextInt(modes.length)];
				List<Identifier> palette = List.of(theme.primaryBlock(), theme.secondaryBlock(), theme.accentBlock());
				Identifier[] ammoChoices = {
						Identifier.withDefaultNamespace("firework_rocket"),
						Identifier.withDefaultNamespace("splash_potion"),
						Identifier.withDefaultNamespace("wind_charge"),
						Identifier.withDefaultNamespace("arrow"),
						theme.primaryItem()
				};
				Identifier ammo = ammoChoices[rng.nextInt(ammoChoices.length)];
				Identifier spawnerMob = luck >= 20
						? theme.secondaryEntity()
						: pickAny(rng, catalog.hostileEntities(), theme.primaryEntity());
				yield new ProceduralRecipe.RedstoneContraptionStage(
						mode,
						palette,
						ammo,
						theme.mobEffect(),
						theme.jukeboxSong(),
						spawnerMob,
						theme.primaryColor(),
						theme.secondaryColor(),
						theme.fireworkShape()
				);
			}
			case VANILLA_STASH -> {
				String[] modes = config.allowGriefing()
						? new String[]{"dyed_bundle", "shulker_box_drop", "minecart_convoy", "decorated_pot_trio"}
						: new String[]{"dyed_bundle", "shulker_box_drop"};
				String mode = modes[rng.nextInt(modes.length)];
				List<Identifier> loot = List.of(
						theme.primaryItem(),
						theme.secondaryItem(),
						pickBiasedItem(rng, luck, personalityPct, catalog, luckRules)
				);
				yield new ProceduralRecipe.VanillaStashStage(
						mode,
						theme.primaryColor(),
						loot,
						theme.primaryBlock(),
						theme.enchantment(),
						theme.mobEffect(),
						theme.secondaryMobEffect(),
						theme.primaryEntity()
				);
			}
			case VANILLA_SPECTACLE -> {
				String[] modes = {"firework_salute", "potion_shower", "tipped_arrow_ring", "display_sculpture"};
				String mode = modes[rng.nextInt(modes.length)];
				int count = 4 + rng.nextInt(4 + chaos);
				List<Identifier> blocks = List.of(theme.primaryBlock(), theme.secondaryBlock(), theme.accentBlock());
				yield new ProceduralRecipe.VanillaSpectacleStage(
						mode,
						count,
						theme.primaryColor(),
						theme.secondaryColor(),
						theme.fireworkShape(),
						theme.mobEffect(),
						theme.secondaryMobEffect(),
						blocks,
						theme.primaryItem()
				);
			}
		};
	}

	private static ProceduralRecipe.AttributeStage buildAttributeStage(
			SplittableRandom rng,
			int luck,
			ProceduralConfig config,
			ProceduralAlgorithm.StageRules stageRules
	) {
		List<ProceduralAlgorithm.AttributeOption> choices = nonEmptyList(stageRules.attributes(), ProceduralAlgorithm.DEFAULT_ATTRIBUTES);
		ProceduralAlgorithm.AttributeOption picked = choices.get(rng.nextInt(choices.size()));
		if (luck > -20 && isFallRiskAttribute(picked.name()) && rng.nextDouble() < 0.65) {
			List<ProceduralAlgorithm.AttributeOption> safer = choices.stream()
					.filter(option -> !isFallRiskAttribute(option.name()))
					.toList();
			if (!safer.isEmpty()) {
				picked = safer.get(rng.nextInt(safer.size()));
			}
		}
		boolean favorGood;
		if ("continuous".equalsIgnoreCase(stageRules.tuning().attributeLuckMode())) {
			double goodProb = Math.clamp(0.5 + (luck / 100.0) * 0.4, 0.1, 0.9);
			favorGood = rng.nextDouble() < goodProb;
		} else {
			favorGood = luck > 0 || (luck == 0 && rng.nextBoolean());
		}
		double delta = favorGood ? picked.goodDelta() : picked.chaoticDelta();
		int duration = 160 + rng.nextInt(140 + config.chaosLevel() * 40);
		String target = config.combatMode()
				? "target"
				: (rng.nextDouble() < 0.72 ? "player" : "all_nearby");
		return new ProceduralRecipe.AttributeStage(picked.name(), delta, picked.operation(), duration, target);
	}

	private static boolean isFallRiskAttribute(String name) {
		return "gravity".equals(name) || "jump_strength".equals(name) || "bounciness".equals(name);
	}

	private static List<ProceduralRecipe.TwistSpec> rollTwists(
			long baseSeed,
			SplittableRandom rng,
			int luck,
			int personalityPct,
			ProceduralConfig config,
			ProceduralCatalog.Snapshot catalog,
			ProceduralRecipe.ThemeVariables baseTheme,
			ProceduralAlgorithm algorithm,
			CustomContentSnapshot customContent
	) {
		ProceduralAlgorithm.TwistRules twistRules = algorithm.twistRules();
		List<ProceduralRecipe.TwistSpec> result = new ArrayList<>();
		double chance = config.effectiveTwistProbability();
		if (twistRules.maxTwists() <= 0 || (twistRules.entries().isEmpty() && customContent.twists().isEmpty()) || rng.nextDouble() >= chance) {
			return result;
		}

		Set<String> used = new HashSet<>();
		WeightedTwist first = pickAllowedTwist(rng, luck, config, twistRules, customContent, used);
		used.add(first.uniqueKey());
		result.add(makeTwistSpec(first, baseSeed, rng, luck, personalityPct, config, catalog, baseTheme, algorithm));

		long twistSeedBase = baseSeed;
		for (int slot = 1; slot < twistRules.maxTwists(); slot++) {
			if (config.chaosLevel() < twistRules.secondTwistMinChaos()
					|| rng.nextDouble() >= chance * twistRules.secondTwistChanceMultiplier()) {
				break;
			}
			WeightedTwist next = pickAllowedTwist(rng, luck, config, twistRules, customContent, used);
			if (used.contains(next.uniqueKey())) {
				break;
			}
			used.add(next.uniqueKey());
			twistSeedBase ^= 0x517CC1B727220A95L * slot;
			result.add(makeTwistSpec(next, twistSeedBase, rng, luck, personalityPct, config, catalog, baseTheme, algorithm));
		}
		return result;
	}

	private static WeightedTwist pickAllowedTwist(
			SplittableRandom rng,
			int effectiveLuck,
			ProceduralConfig config,
			ProceduralAlgorithm.TwistRules rules,
			CustomContentSnapshot customContent,
			Set<String> excluding
	) {
		ProceduralRecipe.TwistType fallback = parseEnum(ProceduralRecipe.TwistType.class, rules.fallbackTwist())
				.orElse(ProceduralRecipe.TwistType.FIREWORK_FINALE);
		List<WeightedTwist> allowed = new ArrayList<>();
		Set<String> seenKeys = new HashSet<>();
		for (ProceduralAlgorithm.TwistEntry entry : rules.entries()) {
			int resolvedWeight = entry.effectiveWeight(effectiveLuck);
			if (resolvedWeight <= 0) {
				continue;
			}
			Optional<ProceduralRecipe.TwistType> typeOpt = parseEnum(ProceduralRecipe.TwistType.class, entry.id());
			if (typeOpt.isPresent()) {
				WeightedTwist candidate = new WeightedTwist(typeOpt.get(), null, resolvedWeight, entry.griefing(), entry.combatBlocked());
				if (excluding.contains(candidate.uniqueKey())) {
					continue;
				}
				if (!rules.griefingRemapToFallback()) {
					if (!config.allowGriefing() && entry.griefing()) {
						continue;
					}
					if (config.combatMode() && entry.combatBlocked()) {
						continue;
					}
				}
				seenKeys.add(candidate.uniqueKey());
				allowed.add(candidate);
				continue;
			}

			Optional<CustomContentSnapshot.ResolvedEntry<CustomTwist>> customOpt = customContent.findTwist(entry.id());
			if (customOpt.isPresent()) {
				CustomContentSnapshot.ResolvedEntry<CustomTwist> resolved = customOpt.get();
				CustomTwist ct = resolved.value();
				boolean grief = entry.griefing() || ct.griefing();
				boolean combat = entry.combatBlocked() || ct.combatBlocked();
				WeightedTwist candidate = new WeightedTwist(null, resolved, resolvedWeight, grief, combat);
				if (excluding.contains(candidate.uniqueKey()) || seenKeys.contains(candidate.uniqueKey())) {
					continue;
				}
				if (effectiveLuck < ct.minLuck() || effectiveLuck > ct.maxLuck() || config.chaosLevel() < ct.minChaos()) {
					continue;
				}
				if (!rules.griefingRemapToFallback()) {
					if (!config.allowGriefing() && grief) {
						continue;
					}
					if (config.combatMode() && combat) {
						continue;
					}
				}
				seenKeys.add(candidate.uniqueKey());
				allowed.add(candidate);
			}
		}

		for (Map.Entry<Identifier, CustomTwist> mapEntry : customContent.twists().entrySet()) {
			CustomContentSnapshot.ResolvedEntry<CustomTwist> resolved =
					new CustomContentSnapshot.ResolvedEntry<>(mapEntry.getKey(), mapEntry.getValue());
			CustomTwist ct = resolved.value();
			String key = "custom:" + resolved.id();
			if (excluding.contains(key) || seenKeys.contains(key) || !ct.matchesGenerator(config.algorithmId())) {
				continue;
			}
			if (effectiveLuck < ct.minLuck() || effectiveLuck > ct.maxLuck() || config.chaosLevel() < ct.minChaos()) {
				continue;
			}
			if (!config.allowGriefing() && ct.griefing()) {
				continue;
			}
			if (config.combatMode() && ct.combatBlocked()) {
				continue;
			}
			seenKeys.add(key);
			allowed.add(new WeightedTwist(null, resolved, ct.autoWeight(), ct.griefing(), ct.combatBlocked()));
		}

		if (allowed.isEmpty()) {
			return new WeightedTwist(fallback, null, 1, false, false);
		}

		int firstWeight = allowed.getFirst().weight();
		boolean uniform = true;
		int totalWeight = 0;
		for (WeightedTwist item : allowed) {
			totalWeight += item.weight();
			if (item.weight() != firstWeight) {
				uniform = false;
			}
		}

		WeightedTwist picked;
		if (uniform || totalWeight <= 0) {
			picked = allowed.get(rng.nextInt(allowed.size()));
		} else {
			int roll = rng.nextInt(totalWeight);
			int running = 0;
			picked = allowed.getLast();
			for (WeightedTwist candidate : allowed) {
				running += candidate.weight();
				if (roll < running) {
					picked = candidate;
					break;
				}
			}
		}

		if (rules.griefingRemapToFallback() && !config.allowGriefing() && picked.griefing()) {
			return new WeightedTwist(fallback, null, 1, false, false);
		}
		return picked;
	}

	private static ProceduralRecipe.TwistSpec makeTwistSpec(
			WeightedTwist picked,
			long baseSeed,
			SplittableRandom rng,
			int luck,
			int personalityPct,
			ProceduralConfig config,
			ProceduralCatalog.Snapshot catalog,
			ProceduralRecipe.ThemeVariables baseTheme,
			ProceduralAlgorithm algorithm
	) {
		ProceduralAlgorithm.TwistRules rules = algorithm.twistRules();
		ProceduralAlgorithm.LuckRules luckRules = algorithm.luckRules();
		int delay = rules.delayMinTicks() + rng.nextInt(Math.max(1, rules.delaySpanTicks()));
		Identifier twistBlock = pickBiasedBlock(rng, luck, personalityPct, catalog, luckRules);
		Identifier twistEntity = pickBiasedEntity(rng, luck, config.allowBosses(), catalog, luckRules);
		Identifier twistItem = pickBiasedItem(rng, luck, personalityPct, catalog, luckRules);
		long childSeed = baseSeed ^ ProceduralAlgorithm.DEFAULT_LUCK_SALT_MULTIPLIER;
		if (picked.custom() != null) {
			CustomContentSnapshot.ResolvedEntry<CustomTwist> entry = picked.custom();
			CustomTwist def = entry.value();
			String name = ThemeTemplateResolver.resolveText(def.displayName(), baseTheme, luck, config.chaosLevel(), baseSeed, null);
			String desc = ThemeTemplateResolver.resolveText(def.description(), baseTheme, luck, config.chaosLevel(), baseSeed, null);
			List<JsonElement> effects = resolveJsonEffectList(def.effects(), baseTheme, luck, config.chaosLevel(), baseSeed, null);
			return new ProceduralRecipe.TwistSpec(
					ProceduralRecipe.TwistType.CUSTOM_TWIST,
					delay,
					twistBlock,
					twistEntity,
					twistItem,
					childSeed,
					Optional.of(new ProceduralRecipe.CustomTwistData(entry.id(), name, desc, def.isPreStage(), effects))
			);
		}
		return new ProceduralRecipe.TwistSpec(picked.builtin(), delay, twistBlock, twistEntity, twistItem, childSeed);
	}

	private static Identifier pickPersonalityOrGeneralBlock(
			SplittableRandom rng,
			int personalityPct,
			ProceduralCatalog.Snapshot catalog,
			Identifier fallback
	) {
		if (personalityPct > 0 && !catalog.signatureBlocks().isEmpty() && rng.nextInt(100) < personalityPct) {
			return pickAny(rng, catalog.signatureBlocks(), fallback);
		}
		return pickAny(rng, catalog.solidBlocks(), fallback);
	}

	private static Identifier pickPersonalityOrGeneralItem(
			SplittableRandom rng,
			int personalityPct,
			ProceduralCatalog.Snapshot catalog,
			Identifier fallback
	) {
		if (personalityPct > 0 && !catalog.signatureItems().isEmpty() && rng.nextInt(100) < personalityPct) {
			return pickAny(rng, catalog.signatureItems(), fallback);
		}
		return pickAny(rng, catalog.allItems(), fallback);
	}

	private static Identifier pickBiasedBlock(
			SplittableRandom rng,
			int luck,
			int personalityPct,
			ProceduralCatalog.Snapshot catalog,
			ProceduralAlgorithm.LuckRules luckRules
	) {
		if (luck >= luckRules.threshold() && !catalog.valuableBlocks().isEmpty()
				&& rng.nextDouble() < luckRules.blocks().luckyChance(luck)) {
			return pickAny(rng, catalog.valuableBlocks(), FALLBACK_BLOCK);
		}
		if (luck <= -luckRules.threshold() && !catalog.hazardBlocks().isEmpty()
				&& rng.nextDouble() < luckRules.blocks().unluckyChance(luck)) {
			return pickAny(rng, catalog.hazardBlocks(), FALLBACK_BLOCK);
		}
		return pickPersonalityOrGeneralBlock(rng, personalityPct, catalog, FALLBACK_BLOCK);
	}

	private static Identifier pickBiasedItem(
			SplittableRandom rng,
			int luck,
			int personalityPct,
			ProceduralCatalog.Snapshot catalog,
			ProceduralAlgorithm.LuckRules luckRules
	) {
		if (luck >= luckRules.threshold() && !catalog.treasureItems().isEmpty()
				&& rng.nextDouble() < luckRules.items().luckyChance(luck)) {
			return pickAny(rng, catalog.treasureItems(), FALLBACK_ITEM);
		}
		if (luck <= -luckRules.threshold() && !catalog.noveltyItems().isEmpty()
				&& rng.nextDouble() < luckRules.items().unluckyChance(luck)) {
			return pickAny(rng, catalog.noveltyItems(), FALLBACK_ITEM);
		}
		double roll = rng.nextDouble();
		if (roll < luckRules.gearChance() && !catalog.gearItems().isEmpty()) {
			return pickAny(rng, catalog.gearItems(), FALLBACK_ITEM);
		}
		if (roll < (luckRules.gearChance() + luckRules.consumableChance()) && !catalog.consumableItems().isEmpty()) {
			return pickAny(rng, catalog.consumableItems(), FALLBACK_ITEM);
		}
		return pickPersonalityOrGeneralItem(rng, personalityPct, catalog, FALLBACK_ITEM);
	}

	private static Identifier pickBiasedEntity(
			SplittableRandom rng,
			int luck,
			boolean allowBosses,
			ProceduralCatalog.Snapshot catalog,
			ProceduralAlgorithm.LuckRules luckRules
	) {
		if (allowBosses && luck <= luckRules.bossThreshold() && !catalog.bossEntities().isEmpty()
				&& rng.nextDouble() < luckRules.bossChance()) {
			return pickAny(rng, catalog.bossEntities(), FALLBACK_ENTITY);
		}
		if (luck >= luckRules.threshold() && !catalog.friendlyEntities().isEmpty()
				&& rng.nextDouble() < luckRules.entities().luckyChance(luck)) {
			return pickAny(rng, catalog.friendlyEntities(), FALLBACK_ENTITY);
		}
		if (luck <= -luckRules.threshold() && !catalog.hostileEntities().isEmpty()
				&& rng.nextDouble() < luckRules.entities().unluckyChance(luck)) {
			return pickAny(rng, catalog.hostileEntities(), FALLBACK_ENTITY);
		}
		if (rng.nextBoolean() && !catalog.friendlyEntities().isEmpty()) {
			return pickAny(rng, catalog.friendlyEntities(), FALLBACK_ENTITY);
		}
		if (!catalog.hostileEntities().isEmpty()) {
			return pickAny(rng, catalog.hostileEntities(), FALLBACK_ENTITY);
		}
		return pickAny(rng, catalog.friendlyEntities(), FALLBACK_ENTITY);
	}

	private static Identifier pickBiasedEffect(
			SplittableRandom rng,
			int luck,
			ProceduralCatalog.Snapshot catalog,
			ProceduralAlgorithm.LuckRules luckRules
	) {
		if (luck >= luckRules.threshold() && !catalog.beneficialEffects().isEmpty()
				&& rng.nextDouble() < luckRules.effects().luckyChance(luck)) {
			return pickFilteredEffect(rng, catalog.beneficialEffects(), luck, catalog);
		}
		if (luck <= -luckRules.threshold() && !catalog.harmfulEffects().isEmpty()
				&& rng.nextDouble() < luckRules.effects().unluckyChance(luck)) {
			return pickFilteredEffect(rng, catalog.harmfulEffects(), luck, catalog);
		}
		if (!catalog.weirdEffects().isEmpty() && rng.nextDouble() < luckRules.weirdEffectChance()) {
			return pickFilteredEffect(rng, catalog.weirdEffects(), luck, catalog);
		}
		if (rng.nextBoolean() && !catalog.beneficialEffects().isEmpty()) {
			return pickFilteredEffect(rng, catalog.beneficialEffects(), luck, catalog);
		}
		if (!catalog.harmfulEffects().isEmpty()) {
			return pickFilteredEffect(rng, catalog.harmfulEffects(), luck, catalog);
		}
		return pickFilteredEffect(rng, catalog.beneficialEffects(), luck, catalog);
	}

	private static Identifier pickFilteredEffect(
			SplittableRandom rng,
			List<Identifier> pool,
			int luck,
			ProceduralCatalog.Snapshot catalog
	) {
		Identifier candidate = pickAny(rng, pool, FALLBACK_EFFECT);
		if (!LEVITATION_EFFECT.equals(candidate)) {
			return candidate;
		}
		double suppressChance = luck > 0 ? 1.0 : (luck > -20 ? 0.90 : 0.50);
		if (luck <= 0 && rng.nextDouble() >= suppressChance) {
			return candidate;
		}
		List<Identifier> alternatives = pool.stream()
				.filter(id -> !LEVITATION_EFFECT.equals(id))
				.toList();
		if (!alternatives.isEmpty()) {
			return alternatives.get(rng.nextInt(alternatives.size()));
		}
		for (List<Identifier> backup : List.of(catalog.weirdEffects(), catalog.harmfulEffects(), catalog.beneficialEffects())) {
			List<Identifier> safeBackup = backup.stream()
					.filter(id -> !LEVITATION_EFFECT.equals(id))
					.toList();
			if (!safeBackup.isEmpty()) {
				return safeBackup.get(rng.nextInt(safeBackup.size()));
			}
		}
		return FALLBACK_EFFECT;
	}

	private static <T> T pickWeighted(SplittableRandom rng, List<T> values, List<Integer> weights) {
		int total = 0;
		for (int w : weights) {
			total += w;
		}
		if (total <= 0) {
			return values.get(rng.nextInt(values.size()));
		}
		int roll = rng.nextInt(total);
		int running = 0;
		for (int i = 0; i < values.size(); i++) {
			running += weights.get(i);
			if (roll < running) {
				return values.get(i);
			}
		}
		return values.getLast();
	}

	private static <T> List<T> nonEmptyList(List<T> candidate, List<T> fallback) {
		return (candidate == null || candidate.isEmpty()) ? fallback : candidate;
	}

	private static <E extends Enum<E>> Optional<E> parseEnum(Class<E> enumClass, String raw) {
		if (raw == null || raw.isBlank()) {
			return Optional.empty();
		}
		String clean = raw.trim().toUpperCase(Locale.ROOT);
		for (E constant : enumClass.getEnumConstants()) {
			if (constant.name().equals(clean)) {
				return Optional.of(constant);
			}
		}
		return Optional.empty();
	}

	private static <T> T pickAny(SplittableRandom rng, List<T> list, T fallback) {
		if (list == null || list.isEmpty()) {
			return fallback;
		}
		return list.get(rng.nextInt(list.size()));
	}

	private static <E extends Enum<E>> E pickEnum(SplittableRandom rng, Class<E> enumClass) {
		E[] constants = enumClass.getEnumConstants();
		return constants[rng.nextInt(constants.length)];
	}

	private static String buildSummary(
			long seed,
			int luck,
			List<ProceduralRecipe.StageSpec> stages,
			List<ProceduralRecipe.TwistSpec> twists
	) {
		List<String> labels = new ArrayList<>(stages.size());
		for (ProceduralRecipe.StageSpec stage : stages) {
			labels.add(switch (stage) {
				case ProceduralRecipe.StructureStage s -> "Structure(" + (s.templateId().isPresent() ? formatName(s.templateId().get()) : s.shape().name().toLowerCase(Locale.ROOT)) + ")";
				case ProceduralRecipe.TransmuteStage t -> "Transmute(" + t.pattern() + ")";
				case ProceduralRecipe.MobTotemStage m -> "Totem(" + m.stackEntities().size() + "x)";
				case ProceduralRecipe.CursedLootStage c -> "Loot(" + c.itemLabel() + ")";
				case ProceduralRecipe.AttributeStage a -> "Attr(" + a.attributeName() + ")";
				case ProceduralRecipe.BlockFountainStage b -> "Fountain(" + b.pattern() + ")";
				case ProceduralRecipe.GravityWellStage g -> "Gravity(" + g.mode() + ")";
				case ProceduralRecipe.PositionSwapStage p -> "Warp(" + p.mode() + ")";
				case ProceduralRecipe.WeatherSkyStage w -> "Sky(" + w.weather() + ")";
				case ProceduralRecipe.LingeringZoneStage l -> "Cloud(" + l.count() + "x)";
				case ProceduralRecipe.ChainReactionStage r -> "Chain(" + r.waveEffect() + ")";
				case ProceduralRecipe.InventoryTrickStage i -> "Trick(" + i.mode() + ")";
				case ProceduralRecipe.MobSwarmStage sw -> "Swarm(" + sw.count() + "x " + sw.formation() + ")";
				case ProceduralRecipe.ProjectileBarrageStage pb -> "Barrage(" + pb.projectileKind() + ")";
				case ProceduralRecipe.MimicContainerStage mc -> (mc.trapped() ? "Mimic" : "Stash") + (mc.barrel() ? "(barrel)" : "(chest)");
				case ProceduralRecipe.TimedChallengeStage tc -> "Challenge(" + tc.challengeKind() + ")";
				case ProceduralRecipe.WorldAnomalyStage wa -> "Anomaly(" + wa.anomalyKind() + ")";
				case ProceduralRecipe.ReactiveTrapStage rt -> "Trap(" + rt.triggerKind() + ")";
				case ProceduralRecipe.EntityMutatorStage em -> "Mutate(" + em.mutationKind() + ")";
				case ProceduralRecipe.LuckyRouletteStage lr -> "Roulette(" + lr.finalPayoff() + ")";
				case ProceduralRecipe.ComponentRelicStage cr -> "Relic(" + cr.relicMode() + ")";
				case ProceduralRecipe.CustomTraderStage ct -> "Trader(" + ct.traderTitle() + ")";
				case ProceduralRecipe.RedstoneContraptionStage rc -> "Contraption(" + rc.contraptionMode() + ")";
				case ProceduralRecipe.VanillaStashStage vs -> "Stash(" + vs.stashMode() + ")";
				case ProceduralRecipe.VanillaSpectacleStage vp -> "Spectacle(" + vp.spectacleMode() + ")";
				case ProceduralRecipe.CustomStage cs -> "Custom(" + cs.displayName() + ")";
			});
		}
		String twistText = "";
		if (!twists.isEmpty()) {
			List<String> tNames = twists.stream()
					.map(t -> t.customTwist().map(ProceduralRecipe.CustomTwistData::displayName)
							.orElseGet(() -> t.type().name().toLowerCase(Locale.ROOT)))
					.toList();
			twistText = " + Mutators(" + String.join(", ", tNames) + ")";
		}
		return String.format(Locale.ROOT, "[#%s | luck %d] %s%s",
				Long.toHexString(seed).toUpperCase(Locale.ROOT),
				luck,
				String.join(" -> ", labels),
				twistText);
	}

	public static String formatName(Identifier id) {
		String path = id.getPath();
		int slash = path.lastIndexOf('/');
		if (slash >= 0 && slash + 1 < path.length()) {
			path = path.substring(slash + 1);
		}
		String[] parts = path.split("_");
		StringBuilder sb = new StringBuilder();
		for (String part : parts) {
			if (part.isEmpty()) {
				continue;
			}
			if (!sb.isEmpty()) {
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.isEmpty() ? "Mystery" : sb.toString();
	}
}
