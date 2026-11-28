package com.proceduralluckyblocks.engine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;

public record ProceduralAlgorithm(
		String displayName,
		String description,
		RngRules rng,
		LuckRules luckRules,
		SelectionRules selection,
		List<WeightedId> paletteStrategies,
		List<String> spatialPatterns,
		List<String> timingPatterns,
		StageRules stageRules,
		TwistRules twistRules,
		TitleRules titleRules
) {
	public static final Identifier CLASSIC_ID = ProceduralLuckyBlocks.id("classic");
	public static final Identifier EXPANDED_ID = ProceduralLuckyBlocks.id("expanded");
	public static final Identifier VANILLA_V3_ID = ProceduralLuckyBlocks.id("vanilla_v3");
	public static final Identifier DEFAULT_ID = CLASSIC_ID;

	public static final long DEFAULT_LUCK_SALT_MULTIPLIER = 0x9E3779B97F4A7C15L;

	public record WeightedId(String id, int weight) {
		public static final Codec<WeightedId> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.fieldOf("id").forGetter(WeightedId::id),
				Codec.intRange(0, 10000).optionalFieldOf("weight", 1).forGetter(WeightedId::weight)
		).apply(instance, WeightedId::new));
	}

	public record RngRules(boolean saltWithLuck, long luckSaltMultiplier) {
		public static final RngRules CLASSIC = new RngRules(false, DEFAULT_LUCK_SALT_MULTIPLIER);
		public static final RngRules EXPANDED = new RngRules(true, DEFAULT_LUCK_SALT_MULTIPLIER);

		public static final Codec<RngRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.BOOL.optionalFieldOf("salt_with_luck", false).forGetter(RngRules::saltWithLuck),
				Codec.LONG.optionalFieldOf("luck_salt_multiplier", DEFAULT_LUCK_SALT_MULTIPLIER).forGetter(RngRules::luckSaltMultiplier)
		).apply(instance, RngRules::new));
	}

	public record LuckBiasCurve(
			double luckyBase,
			double luckySlope,
			double unluckyBase,
			double unluckySlope,
			double maxChance
	) {
		public static final Codec<LuckBiasCurve> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.doubleRange(0.0, 1.0).fieldOf("lucky_base").forGetter(LuckBiasCurve::luckyBase),
				Codec.doubleRange(0.0, 2.0).fieldOf("lucky_slope").forGetter(LuckBiasCurve::luckySlope),
				Codec.doubleRange(0.0, 1.0).fieldOf("unlucky_base").forGetter(LuckBiasCurve::unluckyBase),
				Codec.doubleRange(0.0, 2.0).fieldOf("unlucky_slope").forGetter(LuckBiasCurve::unluckySlope),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("max_chance", 0.90).forGetter(LuckBiasCurve::maxChance)
		).apply(instance, LuckBiasCurve::new));

		public double luckyChance(int effLuck) {
			return Math.clamp(luckyBase + (effLuck / 100.0) * luckySlope, 0.0, maxChance);
		}

		public double unluckyChance(int effLuck) {
			return Math.clamp(unluckyBase + (-effLuck / 100.0) * unluckySlope, 0.0, maxChance);
		}
	}

	public record LuckRules(
			int threshold,
			LuckBiasCurve blocks,
			LuckBiasCurve items,
			LuckBiasCurve entities,
			LuckBiasCurve effects,
			int bossThreshold,
			double bossChance,
			double gearChance,
			double consumableChance,
			double weirdEffectChance
	) {
		public static final LuckRules CLASSIC = new LuckRules(
				20,
				new LuckBiasCurve(0.65, 0.0, 0.55, 0.0, 0.90),
				new LuckBiasCurve(0.65, 0.0, 0.55, 0.0, 0.90),
				new LuckBiasCurve(0.72, 0.0, 0.72, 0.0, 0.90),
				new LuckBiasCurve(0.75, 0.0, 0.70, 0.0, 0.90),
				-50,
				0.15,
				0.25,
				0.25,
				0.35
		);

		public static final LuckRules EXPANDED = new LuckRules(
				10,
				new LuckBiasCurve(0.35, 0.55, 0.35, 0.55, 0.90),
				new LuckBiasCurve(0.35, 0.55, 0.35, 0.55, 0.90),
				new LuckBiasCurve(0.45, 0.45, 0.45, 0.45, 0.90),
				new LuckBiasCurve(0.45, 0.45, 0.45, 0.45, 0.90),
				-50,
				0.18,
				0.25,
				0.25,
				0.35
		);

		public static final Codec<LuckRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.intRange(0, 100).optionalFieldOf("threshold", 20).forGetter(LuckRules::threshold),
				LuckBiasCurve.CODEC.fieldOf("blocks").forGetter(LuckRules::blocks),
				LuckBiasCurve.CODEC.fieldOf("items").forGetter(LuckRules::items),
				LuckBiasCurve.CODEC.fieldOf("entities").forGetter(LuckRules::entities),
				LuckBiasCurve.CODEC.fieldOf("effects").forGetter(LuckRules::effects),
				Codec.intRange(-100, 0).optionalFieldOf("boss_threshold", -50).forGetter(LuckRules::bossThreshold),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("boss_chance", 0.15).forGetter(LuckRules::bossChance),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("gear_chance", 0.25).forGetter(LuckRules::gearChance),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("consumable_chance", 0.25).forGetter(LuckRules::consumableChance),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("weird_effect_chance", 0.35).forGetter(LuckRules::weirdEffectChance)
		).apply(instance, LuckRules::new));
	}

	public record SelectionRules(
			boolean useSignaturePools,
			boolean rollContrastTheme,
			int defaultPersonalityBiasPercent,
			boolean rollExtendedTheme
	) {
		public static final SelectionRules CLASSIC = new SelectionRules(false, false, 0, false);
		public static final SelectionRules EXPANDED = new SelectionRules(true, true, 60, false);
		public static final SelectionRules VANILLA_V3 = new SelectionRules(true, true, 45, true);

		public SelectionRules(
				boolean useSignaturePools,
				boolean rollContrastTheme,
				int defaultPersonalityBiasPercent
		) {
			this(useSignaturePools, rollContrastTheme, defaultPersonalityBiasPercent, false);
		}

		public static final Codec<SelectionRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.BOOL.optionalFieldOf("use_signature_pools", false).forGetter(SelectionRules::useSignaturePools),
				Codec.BOOL.optionalFieldOf("roll_contrast_theme", false).forGetter(SelectionRules::rollContrastTheme),
				Codec.intRange(0, 100).optionalFieldOf("default_personality_bias_percent", 0).forGetter(SelectionRules::defaultPersonalityBiasPercent),
				Codec.BOOL.optionalFieldOf("roll_extended_theme", false).forGetter(SelectionRules::rollExtendedTheme)
		).apply(instance, SelectionRules::new));
	}

	public record ArchetypeEntry(
			String id,
			int weight,
			boolean griefing,
			boolean combatBlocked,
			boolean inventoryTrick,
			boolean interactiveChallenge
	) {
		public static final Codec<ArchetypeEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.fieldOf("id").forGetter(ArchetypeEntry::id),
				Codec.intRange(0, 10000).optionalFieldOf("weight", 1).forGetter(ArchetypeEntry::weight),
				Codec.BOOL.optionalFieldOf("griefing", false).forGetter(ArchetypeEntry::griefing),
				Codec.BOOL.optionalFieldOf("combat_blocked", false).forGetter(ArchetypeEntry::combatBlocked),
				Codec.BOOL.optionalFieldOf("inventory_trick", false).forGetter(ArchetypeEntry::inventoryTrick),
				Codec.BOOL.optionalFieldOf("interactive_challenge", false).forGetter(ArchetypeEntry::interactiveChallenge)
		).apply(instance, ArchetypeEntry::new));
	}

	public record AttributeOption(
			String name,
			double goodDelta,
			double chaoticDelta,
			String operation
	) {
		public static final Codec<AttributeOption> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.fieldOf("name").forGetter(AttributeOption::name),
				Codec.DOUBLE.fieldOf("good_delta").forGetter(AttributeOption::goodDelta),
				Codec.DOUBLE.fieldOf("chaotic_delta").forGetter(AttributeOption::chaoticDelta),
				Codec.STRING.fieldOf("operation").forGetter(AttributeOption::operation)
		).apply(instance, AttributeOption::new));
	}

	public record StageTuning(
			double structureTemplateChance,
			double gliderBaseChance,
			double gliderLuckSlope,
			String attributeLuckMode,
			String fountainHurtMode,
			List<String> transmutePatterns,
			List<String> fountainPatterns,
			List<String> gravityModes,
			List<String> warpModes,
			List<String> inventoryModes,
			List<String> anomalyKinds,
			List<String> challengeKinds,
			List<String> entityMutations
	) {
		private static final List<String> DEFAULT_TRANSMUTE_PATTERNS = List.of("floor", "sphere", "checkerboard", "spiral", "ring");
		private static final List<String> DEFAULT_FOUNTAIN_PATTERNS = List.of("fountain", "ring", "spiral", "rain");
		private static final List<String> DEFAULT_GRAVITY_MODES = List.of("vortex", "anti_gravity", "orbital_swirl", "repulsor");
		private static final List<String> DEFAULT_WARP_MODES = List.of("random_blink", "sky_drop", "swap_nearest_entity", "spin_dizzy");
		private static final List<String> DEFAULT_INVENTORY_MODES = List.of("shuffle_hotbar", "funny_hat", "decoy_fountain");
		private static final List<String> DEFAULT_ANOMALY_KINDS = List.of("midas_footsteps", "spring_trail", "item_magnet_storm", "gravity_pulse", "phantom_prank");
		private static final List<String> DEFAULT_CHALLENGE_KINDS = List.of("dont_touch_floor", "break_the_core", "freeze_statue", "hot_potato_run");
		private static final List<String> DEFAULT_ENTITY_MUTATIONS = List.of("shrink_frenzy", "titan_growth", "bouncy_party", "pinata_curse", "sky_launch", "funny_hats");

		public static final StageTuning CLASSIC = new StageTuning(
				0.40,
				0.25,
				0.0,
				"step",
				"threshold",
				DEFAULT_TRANSMUTE_PATTERNS,
				DEFAULT_FOUNTAIN_PATTERNS,
				DEFAULT_GRAVITY_MODES,
				DEFAULT_WARP_MODES,
				DEFAULT_INVENTORY_MODES,
				DEFAULT_ANOMALY_KINDS,
				DEFAULT_CHALLENGE_KINDS,
				DEFAULT_ENTITY_MUTATIONS
		);

		public static final StageTuning EXPANDED = new StageTuning(
				0.40,
				0.12,
				0.25,
				"continuous",
				"tiered",
				DEFAULT_TRANSMUTE_PATTERNS,
				DEFAULT_FOUNTAIN_PATTERNS,
				DEFAULT_GRAVITY_MODES,
				DEFAULT_WARP_MODES,
				DEFAULT_INVENTORY_MODES,
				DEFAULT_ANOMALY_KINDS,
				DEFAULT_CHALLENGE_KINDS,
				DEFAULT_ENTITY_MUTATIONS
		);

		public static final Codec<StageTuning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("structure_template_chance", 0.40).forGetter(StageTuning::structureTemplateChance),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("glider_base_chance", 0.25).forGetter(StageTuning::gliderBaseChance),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("glider_luck_slope", 0.0).forGetter(StageTuning::gliderLuckSlope),
				Codec.STRING.optionalFieldOf("attribute_luck_mode", "step").forGetter(StageTuning::attributeLuckMode),
				Codec.STRING.optionalFieldOf("fountain_hurt_mode", "threshold").forGetter(StageTuning::fountainHurtMode),
				Codec.STRING.listOf().optionalFieldOf("transmute_patterns", DEFAULT_TRANSMUTE_PATTERNS).forGetter(StageTuning::transmutePatterns),
				Codec.STRING.listOf().optionalFieldOf("fountain_patterns", DEFAULT_FOUNTAIN_PATTERNS).forGetter(StageTuning::fountainPatterns),
				Codec.STRING.listOf().optionalFieldOf("gravity_modes", DEFAULT_GRAVITY_MODES).forGetter(StageTuning::gravityModes),
				Codec.STRING.listOf().optionalFieldOf("warp_modes", DEFAULT_WARP_MODES).forGetter(StageTuning::warpModes),
				Codec.STRING.listOf().optionalFieldOf("inventory_modes", DEFAULT_INVENTORY_MODES).forGetter(StageTuning::inventoryModes),
				Codec.STRING.listOf().optionalFieldOf("anomaly_kinds", DEFAULT_ANOMALY_KINDS).forGetter(StageTuning::anomalyKinds),
				Codec.STRING.listOf().optionalFieldOf("challenge_kinds", DEFAULT_CHALLENGE_KINDS).forGetter(StageTuning::challengeKinds),
				Codec.STRING.listOf().optionalFieldOf("entity_mutations", DEFAULT_ENTITY_MUTATIONS).forGetter(StageTuning::entityMutations)
		).apply(instance, StageTuning::new));
	}

	public record StageRules(
			int bonusStageMinChaos,
			double bonusStageChance,
			boolean allowDuplicateArchetypes,
			List<ArchetypeEntry> archetypes,
			List<String> fallbackArchetypes,
			List<AttributeOption> attributes,
			StageTuning tuning
	) {
		public static final Codec<StageRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.intRange(1, 6).optionalFieldOf("bonus_stage_min_chaos", 4).forGetter(StageRules::bonusStageMinChaos),
				Codec.doubleRange(0.0, 1.0).optionalFieldOf("bonus_stage_chance", 0.5).forGetter(StageRules::bonusStageChance),
				Codec.BOOL.optionalFieldOf("allow_duplicate_archetypes", false).forGetter(StageRules::allowDuplicateArchetypes),
				ArchetypeEntry.CODEC.listOf().fieldOf("archetypes").forGetter(StageRules::archetypes),
				Codec.STRING.listOf().optionalFieldOf("fallback_archetypes", List.of("cursed_loot", "temp_attribute", "lingering_zone")).forGetter(StageRules::fallbackArchetypes),
				AttributeOption.CODEC.listOf().optionalFieldOf("attributes", DEFAULT_ATTRIBUTES).forGetter(StageRules::attributes),
				StageTuning.CODEC.optionalFieldOf("tuning", StageTuning.CLASSIC).forGetter(StageRules::tuning)
		).apply(instance, StageRules::new));
	}

	public record TwistEntry(
			String id,
			int weight,
			boolean griefing,
			boolean combatBlocked
	) {
		public static final Codec<TwistEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.fieldOf("id").forGetter(TwistEntry::id),
				Codec.intRange(0, 10000).optionalFieldOf("weight", 1).forGetter(TwistEntry::weight),
				Codec.BOOL.optionalFieldOf("griefing", false).forGetter(TwistEntry::griefing),
				Codec.BOOL.optionalFieldOf("combat_blocked", false).forGetter(TwistEntry::combatBlocked)
		).apply(instance, TwistEntry::new));
	}

	public record TwistRules(
			int maxTwists,
			int secondTwistMinChaos,
			double secondTwistChanceMultiplier,
			int delayMinTicks,
			int delaySpanTicks,
			String fallbackTwist,
			boolean griefingRemapToFallback,
			List<TwistEntry> entries
	) {
		public static final Codec<TwistRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.intRange(0, 4).optionalFieldOf("max_twists", 1).forGetter(TwistRules::maxTwists),
				Codec.intRange(1, 6).optionalFieldOf("second_twist_min_chaos", 4).forGetter(TwistRules::secondTwistMinChaos),
				Codec.doubleRange(0.0, 2.0).optionalFieldOf("second_twist_chance_multiplier", 0.55).forGetter(TwistRules::secondTwistChanceMultiplier),
				Codec.intRange(0, 400).optionalFieldOf("delay_min_ticks", 18).forGetter(TwistRules::delayMinTicks),
				Codec.intRange(1, 400).optionalFieldOf("delay_span_ticks", 25).forGetter(TwistRules::delaySpanTicks),
				Codec.STRING.optionalFieldOf("fallback_twist", "swirl_finale").forGetter(TwistRules::fallbackTwist),
				Codec.BOOL.optionalFieldOf("griefing_remap_to_fallback", false).forGetter(TwistRules::griefingRemapToFallback),
				TwistEntry.CODEC.listOf().fieldOf("entries").forGetter(TwistRules::entries)
		).apply(instance, TwistRules::new));
	}

	public record TitleRules(List<String> adjectives, List<String> nouns) {
		public static final TitleRules DEFAULT = new TitleRules(
				List.of(
						"Quantum", "Unstable", "Feral", "Cosmic", "Gilded", "Cursed", "Glitchy",
						"Hyper", "Bouncy", "Chrono", "Astral", "Wild", "Electric", "Phantom",
						"Paradox", "Chaotic", "Spicy", "Turbo", "Luminous", "Volatile"
				),
				List.of(
						"Cascade", "Totem", "Convergence", "Eruption", "Mirage", "Rift",
						"Pinata", "Vortex", "Tempest", "Alchemy", "Catalyst", "Singularity",
						"Carnival", "Omen", "Reckoning", "Anomaly", "Surge", "Jamboree"
				)
		);

		public static final Codec<TitleRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.listOf().optionalFieldOf("adjectives", DEFAULT.adjectives()).forGetter(TitleRules::adjectives),
				Codec.STRING.listOf().optionalFieldOf("nouns", DEFAULT.nouns()).forGetter(TitleRules::nouns)
		).apply(instance, TitleRules::new));
	}

	public static final List<AttributeOption> DEFAULT_ATTRIBUTES = List.of(
			new AttributeOption("scale", 0.35, -0.55, "add_multiplied_base"),
			new AttributeOption("gravity", -0.55, 0.85, "add_multiplied_base"),
			new AttributeOption("bounciness", 0.65, 0.85, "add_value"),
			new AttributeOption("jump_strength", 0.65, 1.15, "add_multiplied_base"),
			new AttributeOption("movement_speed", 0.45, -0.35, "add_multiplied_base"),
			new AttributeOption("step_height", 1.5, 2.5, "add_value"),
			new AttributeOption("block_interaction_range", 4.0, -1.5, "add_value"),
			new AttributeOption("entity_interaction_range", 3.5, -1.0, "add_value"),
			new AttributeOption("attack_knockback", 2.5, 4.0, "add_value"),
			new AttributeOption("mining_efficiency", 6.0, -0.4, "add_value"),
			new AttributeOption("friction_modifier", -0.15, -0.25, "add_value")
	);

	private static final List<String> DEFAULT_SPATIAL_PATTERNS = List.of(
			"point", "ring", "spiral", "grid", "tower", "scatter"
	);

	private static final List<String> DEFAULT_TIMING_PATTERNS = List.of(
			"instant", "countdown_drama", "wave_barrage", "echo_delay", "escalating_chain"
	);

	private static final List<ArchetypeEntry> CLASSIC_ARCHETYPES = List.of(
			new ArchetypeEntry("structure", 1, true, true, false, false),
			new ArchetypeEntry("block_transmute", 1, true, false, false, false),
			new ArchetypeEntry("mob_totem", 1, false, false, false, false),
			new ArchetypeEntry("cursed_loot", 1, false, false, false, false),
			new ArchetypeEntry("temp_attribute", 1, false, false, false, false),
			new ArchetypeEntry("block_fountain", 1, false, false, false, false),
			new ArchetypeEntry("gravity_well", 1, false, false, false, false),
			new ArchetypeEntry("position_swap", 1, false, false, false, false),
			new ArchetypeEntry("weather_sky", 1, false, true, false, false),
			new ArchetypeEntry("lingering_zone", 1, false, false, false, false),
			new ArchetypeEntry("chain_reaction", 1, false, false, false, false),
			new ArchetypeEntry("inventory_trick", 1, false, false, true, false)
	);

	private static final List<ArchetypeEntry> EXPANDED_ARCHETYPES = List.of(
			new ArchetypeEntry("structure", 1, true, true, false, false),
			new ArchetypeEntry("block_transmute", 1, true, false, false, false),
			new ArchetypeEntry("mob_totem", 1, false, false, false, false),
			new ArchetypeEntry("cursed_loot", 1, false, false, false, false),
			new ArchetypeEntry("temp_attribute", 1, false, false, false, false),
			new ArchetypeEntry("block_fountain", 1, false, false, false, false),
			new ArchetypeEntry("gravity_well", 1, false, false, false, false),
			new ArchetypeEntry("position_swap", 1, false, false, false, false),
			new ArchetypeEntry("weather_sky", 1, false, true, false, false),
			new ArchetypeEntry("lingering_zone", 1, false, false, false, false),
			new ArchetypeEntry("chain_reaction", 1, false, false, false, false),
			new ArchetypeEntry("inventory_trick", 1, false, false, true, false),
			new ArchetypeEntry("mob_swarm", 1, false, false, false, false),
			new ArchetypeEntry("projectile_barrage", 1, false, false, false, false),
			new ArchetypeEntry("mimic_container", 1, true, true, false, true),
			new ArchetypeEntry("timed_challenge", 1, false, true, false, true),
			new ArchetypeEntry("world_anomaly", 1, false, false, false, false),
			new ArchetypeEntry("reactive_trap", 1, false, false, false, true),
			new ArchetypeEntry("entity_mutator", 1, false, false, false, false),
			new ArchetypeEntry("lucky_roulette", 1, false, true, false, false)
	);

	public static final ProceduralAlgorithm CLASSIC_V1 = new ProceduralAlgorithm(
			"Classic Procedural (v1 Default)",
			"Original v1 synthesis: unsalted luck odds (+/-20 threshold), unified palette, 12 stage archetypes across 10 categories, and up to 1 twist.",
			RngRules.CLASSIC,
			LuckRules.CLASSIC,
			SelectionRules.CLASSIC,
			List.of(new WeightedId("unified", 1)),
			DEFAULT_SPATIAL_PATTERNS,
			DEFAULT_TIMING_PATTERNS,
			new StageRules(
					4,
					0.5,
					false,
					CLASSIC_ARCHETYPES,
					List.of("cursed_loot", "temp_attribute", "lingering_zone"),
					DEFAULT_ATTRIBUTES,
					StageTuning.CLASSIC
			),
			new TwistRules(
					1,
					4,
					0.55,
					18,
					25,
					"swirl_finale",
					true,
					List.of(
							new TwistEntry("echo_mutation", 1, false, false),
							new TwistEntry("fakeout_pause", 1, false, false),
							new TwistEntry("pinata_guardian", 1, false, false),
							new TwistEntry("arena_floor", 1, true, false),
							new TwistEntry("swirl_finale", 1, false, false),
							new TwistEntry("lucky_cascade", 1, false, false)
					)
			),
			TitleRules.DEFAULT
	);

	public static final ProceduralAlgorithm EXPANDED_V2 = new ProceduralAlgorithm(
			"Expanded Chaos (v2)",
			"Luck-salted RNG, signature block/item pools, 3 palette strategies, 20 stage archetypes (challenges & anomalies), and up to 2 stacked mutators.",
			RngRules.EXPANDED,
			LuckRules.EXPANDED,
			SelectionRules.EXPANDED,
			List.of(
					new WeightedId("unified", 1),
					new WeightedId("dual_contrast", 1),
					new WeightedId("escalating_chaos", 1)
			),
			DEFAULT_SPATIAL_PATTERNS,
			DEFAULT_TIMING_PATTERNS,
			new StageRules(
					4,
					0.5,
					false,
					EXPANDED_ARCHETYPES,
					List.of("cursed_loot", "temp_attribute", "lingering_zone"),
					DEFAULT_ATTRIBUTES,
					StageTuning.EXPANDED
			),
			new TwistRules(
					2,
					4,
					0.55,
					16,
					24,
					"vortex_convergence",
					false,
					List.of(
							new TwistEntry("double_vision", 1, false, false),
							new TwistEntry("fakeout_bait", 1, false, false),
							new TwistEntry("echo_escalation", 1, false, false),
							new TwistEntry("pinata_curse", 1, false, false),
							new TwistEntry("midas_aftershock", 1, true, false),
							new TwistEntry("bouncy_reality", 1, false, false),
							new TwistEntry("sky_shift", 1, false, false),
							new TwistEntry("sound_carnival", 1, false, false),
							new TwistEntry("chain_mystery_block", 1, true, true),
							new TwistEntry("chaos_arena_ring", 1, true, false),
							new TwistEntry("vortex_convergence", 1, false, false),
							new TwistEntry("surprise_reverse", 1, false, false)
					)
			),
			TitleRules.DEFAULT
	);

	public static final ProceduralAlgorithm VANILLA_V3 = new ProceduralAlgorithm(
			"Vanilla Alchemy (v3)",
			"Pure-vanilla combinatorial synthesis: extended theme DNA (colors, dual potions/enchants, attributes, fireworks, trims, songs), 17 vanilla archetypes (zero scripted minigames), and pure-vanilla twists.",
			RngRules.EXPANDED,
			new LuckRules(
					15,
					new LuckBiasCurve(0.35, 0.50, 0.35, 0.50, 0.88),
					new LuckBiasCurve(0.35, 0.50, 0.35, 0.50, 0.88),
					new LuckBiasCurve(0.40, 0.45, 0.40, 0.45, 0.88),
					new LuckBiasCurve(0.40, 0.45, 0.40, 0.45, 0.88),
					-55,
					0.16,
					0.25,
					0.25,
					0.35
			),
			SelectionRules.VANILLA_V3,
			List.of(
					new WeightedId("unified", 2),
					new WeightedId("dual_contrast", 2),
					new WeightedId("escalating_chaos", 1)
			),
			DEFAULT_SPATIAL_PATTERNS,
			DEFAULT_TIMING_PATTERNS,
			new StageRules(
					4,
					0.5,
					false,
					List.of(
							new ArchetypeEntry("structure", 2, true, true, false, false),
							new ArchetypeEntry("block_transmute", 2, true, false, false, false),
							new ArchetypeEntry("mob_totem", 2, false, false, false, false),
							new ArchetypeEntry("cursed_loot", 2, false, false, false, false),
							new ArchetypeEntry("temp_attribute", 2, false, false, false, false),
							new ArchetypeEntry("block_fountain", 2, false, false, false, false),
							new ArchetypeEntry("gravity_well", 2, false, false, false, false),
							new ArchetypeEntry("position_swap", 2, false, false, false, false),
							new ArchetypeEntry("weather_sky", 2, false, true, false, false),
							new ArchetypeEntry("lingering_zone", 2, false, false, false, false),
							new ArchetypeEntry("chain_reaction", 2, false, false, false, false),
							new ArchetypeEntry("inventory_trick", 2, false, false, true, false),
							new ArchetypeEntry("component_relic", 3, false, false, false, false),
							new ArchetypeEntry("custom_trader", 1, false, true, false, false),
							new ArchetypeEntry("redstone_contraption", 3, true, true, false, false),
							new ArchetypeEntry("vanilla_stash", 3, false, false, false, false),
							new ArchetypeEntry("vanilla_spectacle", 3, false, false, false, false)
					),
					List.of("component_relic", "cursed_loot", "temp_attribute", "vanilla_spectacle"),
					DEFAULT_ATTRIBUTES,
					StageTuning.EXPANDED
			),
			new TwistRules(
					2,
					4,
					0.45,
					16,
					24,
					"firework_finale",
					false,
					List.of(
							new TwistEntry("echo_mutation", 1, false, false),
							new TwistEntry("fakeout_pause", 1, false, false),
							new TwistEntry("pinata_guardian", 1, false, false),
							new TwistEntry("arena_floor", 1, true, false),
							new TwistEntry("swirl_finale", 1, false, false),
							new TwistEntry("lucky_cascade", 1, false, false),
							new TwistEntry("double_vision", 1, false, false),
							new TwistEntry("bouncy_reality", 1, false, false),
							new TwistEntry("firework_finale", 2, false, false),
							new TwistEntry("potion_shower", 2, false, false),
							new TwistEntry("dyed_bundle_gift", 2, false, false),
							new TwistEntry("jukebox_encore", 2, false, false)
					)
			),
			TitleRules.DEFAULT
	);

	public static final Codec<ProceduralAlgorithm> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.optionalFieldOf("display_name", "Custom Procedural Generator").forGetter(ProceduralAlgorithm::displayName),
			Codec.STRING.optionalFieldOf("description", "").forGetter(ProceduralAlgorithm::description),
			RngRules.CODEC.optionalFieldOf("rng", RngRules.CLASSIC).forGetter(ProceduralAlgorithm::rng),
			LuckRules.CODEC.optionalFieldOf("luck_rules", LuckRules.CLASSIC).forGetter(ProceduralAlgorithm::luckRules),
			SelectionRules.CODEC.optionalFieldOf("selection", SelectionRules.CLASSIC).forGetter(ProceduralAlgorithm::selection),
			WeightedId.CODEC.listOf().optionalFieldOf("palette_strategies", List.of(new WeightedId("unified", 1))).forGetter(ProceduralAlgorithm::paletteStrategies),
			Codec.STRING.listOf().optionalFieldOf("spatial_patterns", DEFAULT_SPATIAL_PATTERNS).forGetter(ProceduralAlgorithm::spatialPatterns),
			Codec.STRING.listOf().optionalFieldOf("timing_patterns", DEFAULT_TIMING_PATTERNS).forGetter(ProceduralAlgorithm::timingPatterns),
			StageRules.CODEC.fieldOf("stage_rules").forGetter(ProceduralAlgorithm::stageRules),
			TwistRules.CODEC.fieldOf("twist_rules").forGetter(ProceduralAlgorithm::twistRules),
			TitleRules.CODEC.optionalFieldOf("title_rules", TitleRules.DEFAULT).forGetter(ProceduralAlgorithm::titleRules)
	).apply(instance, ProceduralAlgorithm::new));

	public static ProceduralAlgorithm builtinById(Identifier id) {
		if (VANILLA_V3_ID.equals(id)) {
			return VANILLA_V3;
		}
		if (EXPANDED_ID.equals(id)) {
			return EXPANDED_V2;
		}
		return CLASSIC_V1;
	}

	public static Identifier parseAlgorithmId(String raw) {
		if (raw == null) {
			return DEFAULT_ID;
		}
		String clean = raw.trim().toLowerCase(Locale.ROOT);
		if (clean.isEmpty()) {
			return DEFAULT_ID;
		}
		Identifier parsed = clean.contains(":")
				? Identifier.tryParse(clean)
				: Identifier.tryParse(ProceduralLuckyBlocks.MOD_ID + ":" + clean);
		return parsed != null ? parsed : DEFAULT_ID;
	}
}
