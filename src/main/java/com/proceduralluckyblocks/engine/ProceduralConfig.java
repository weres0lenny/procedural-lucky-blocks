package com.proceduralluckyblocks.engine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record ProceduralConfig(
		int chaosLevel,
		int minStages,
		int maxStages,
		List<String> categories,
		boolean announce,
		boolean allowBosses,
		boolean allowGriefing,
		Optional<Long> fixedSeed,
		boolean combatMode,
		double luckInfluence,
		int twistChancePercent,
		boolean allowInventoryTricks,
		String forceTimingPattern,
		int personalityBiasPercent,
		boolean allowInteractiveChallenges,
		Identifier algorithmId
) {
	public static final int MAX_STAGES_LIMIT = 12;

	public static final ProceduralConfig DEFAULT = new ProceduralConfig(
			3,
			1,
			3,
			List.of(),
			true,
			false,
			true,
			Optional.empty(),
			false,
			1.0,
			-1,
			true,
			"random",
			45,
			true,
			ProceduralAlgorithm.DEFAULT_ID
	);

	public static final MapCodec<ProceduralConfig> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.intRange(1, 5).optionalFieldOf("chaos_level", 3).forGetter(ProceduralConfig::chaosLevel),
			Codec.intRange(1, MAX_STAGES_LIMIT).optionalFieldOf("min_stages", 1).forGetter(ProceduralConfig::minStages),
			Codec.intRange(1, MAX_STAGES_LIMIT).optionalFieldOf("max_stages", 3).forGetter(ProceduralConfig::maxStages),
			Codec.STRING.listOf().optionalFieldOf("categories", List.of()).forGetter(ProceduralConfig::categories),
			Codec.BOOL.optionalFieldOf("announce", true).forGetter(ProceduralConfig::announce),
			Codec.BOOL.optionalFieldOf("allow_bosses", false).forGetter(ProceduralConfig::allowBosses),
			Codec.BOOL.optionalFieldOf("allow_griefing", true).forGetter(ProceduralConfig::allowGriefing),
			Codec.LONG.optionalFieldOf("seed").forGetter(ProceduralConfig::fixedSeed),
			Codec.BOOL.optionalFieldOf("combat_mode", false).forGetter(ProceduralConfig::combatMode),
			Codec.doubleRange(0.0, 2.0).optionalFieldOf("luck_influence", 1.0).forGetter(ProceduralConfig::luckInfluence),
			Codec.intRange(-1, 100).optionalFieldOf("twist_chance_percent", -1).forGetter(ProceduralConfig::twistChancePercent),
			Codec.BOOL.optionalFieldOf("allow_inventory_tricks", true).forGetter(ProceduralConfig::allowInventoryTricks),
			Codec.STRING.optionalFieldOf("timing_pattern", "random").forGetter(ProceduralConfig::forceTimingPattern),
			Codec.intRange(0, 100).optionalFieldOf("personality_bias_percent", 45).forGetter(ProceduralConfig::personalityBiasPercent),
			Codec.BOOL.optionalFieldOf("allow_interactive_challenges", true).forGetter(ProceduralConfig::allowInteractiveChallenges),
			Identifier.CODEC.optionalFieldOf("algorithm", ProceduralAlgorithm.DEFAULT_ID).forGetter(ProceduralConfig::algorithmId)
	).apply(instance, ProceduralConfig::new));

	public static final Codec<ProceduralConfig> CODEC = MAP_CODEC.codec();

	public ProceduralConfig(
			int chaosLevel,
			int minStages,
			int maxStages,
			List<String> categories,
			boolean announce,
			boolean allowBosses,
			boolean allowGriefing,
			Optional<Long> fixedSeed,
			boolean combatMode
	) {
		this(chaosLevel, minStages, maxStages, categories, announce, allowBosses, allowGriefing, fixedSeed, combatMode,
				1.0, -1, true, "random", 45, true, ProceduralAlgorithm.DEFAULT_ID);
	}

	public ProceduralConfig(
			int chaosLevel,
			int minStages,
			int maxStages,
			List<String> categories,
			boolean announce,
			boolean allowBosses,
			boolean allowGriefing,
			Optional<Long> fixedSeed,
			boolean combatMode,
			double luckInfluence,
			int twistChancePercent,
			boolean allowInventoryTricks,
			String forceTimingPattern
	) {
		this(chaosLevel, minStages, maxStages, categories, announce, allowBosses, allowGriefing, fixedSeed, combatMode,
				luckInfluence, twistChancePercent, allowInventoryTricks, forceTimingPattern, 45, true, ProceduralAlgorithm.DEFAULT_ID);
	}

	public ProceduralConfig(
			int chaosLevel,
			int minStages,
			int maxStages,
			List<String> categories,
			boolean announce,
			boolean allowBosses,
			boolean allowGriefing,
			Optional<Long> fixedSeed,
			boolean combatMode,
			double luckInfluence,
			int twistChancePercent,
			boolean allowInventoryTricks,
			String forceTimingPattern,
			int personalityBiasPercent,
			boolean allowInteractiveChallenges
	) {
		this(chaosLevel, minStages, maxStages, categories, announce, allowBosses, allowGriefing, fixedSeed, combatMode,
				luckInfluence, twistChancePercent, allowInventoryTricks, forceTimingPattern,
				personalityBiasPercent, allowInteractiveChallenges, ProceduralAlgorithm.DEFAULT_ID);
	}

	public ProceduralConfig {
		int clampedMin = Math.clamp(minStages, 1, MAX_STAGES_LIMIT);
		int clampedMax = Math.clamp(Math.max(clampedMin, maxStages), clampedMin, MAX_STAGES_LIMIT);
		chaosLevel = Math.clamp(chaosLevel, 1, 5);
		minStages = clampedMin;
		maxStages = clampedMax;
		categories = List.copyOf(categories);
		luckInfluence = Math.clamp(luckInfluence, 0.0, 2.0);
		twistChancePercent = Math.clamp(twistChancePercent, -1, 100);
		forceTimingPattern = forceTimingPattern == null || forceTimingPattern.isBlank() ? "random" : forceTimingPattern;
		personalityBiasPercent = Math.clamp(personalityBiasPercent, 0, 100);
		algorithmId = algorithmId == null ? ProceduralAlgorithm.DEFAULT_ID : algorithmId;
	}

	public double effectiveTwistProbability() {
		return twistChancePercent >= 0 ? twistChancePercent / 100.0 : (0.25 + chaosLevel * 0.11);
	}
}
