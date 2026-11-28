package com.proceduralluckyblocks.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.data.ChaosBlockData;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

/**
 * Pure data definition for natural Overworld surface generation of Chaos Lucky Blocks
 * and optional small decorative shrines.
 */
public record NaturalChaosBlockConfig(
		double shrineChance,
		int minLuck,
		int maxLuck,
		double neutralLuckChance,
		List<ShrineStyle> shrineStyles
) {
	public record ShrineStyle(
			Identifier base,
			Identifier pillar,
			Identifier slab,
			Identifier accent
	) {
		public static final Codec<ShrineStyle> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Identifier.CODEC.fieldOf("base").forGetter(ShrineStyle::base),
				Identifier.CODEC.fieldOf("pillar").forGetter(ShrineStyle::pillar),
				Identifier.CODEC.fieldOf("slab").forGetter(ShrineStyle::slab),
				Identifier.CODEC.fieldOf("accent").forGetter(ShrineStyle::accent)
		).apply(instance, ShrineStyle::new));
	}

	public static final MapCodec<NaturalChaosBlockConfig> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.doubleRange(0.0, 1.0).optionalFieldOf("shrine_chance", 0.30).forGetter(NaturalChaosBlockConfig::shrineChance),
			Codec.intRange(ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK)
					.optionalFieldOf("min_luck", -35)
					.forGetter(NaturalChaosBlockConfig::minLuck),
			Codec.intRange(ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK)
					.optionalFieldOf("max_luck", 35)
					.forGetter(NaturalChaosBlockConfig::maxLuck),
			Codec.doubleRange(0.0, 1.0).optionalFieldOf("neutral_luck_chance", 0.60).forGetter(NaturalChaosBlockConfig::neutralLuckChance),
			ShrineStyle.CODEC.listOf().optionalFieldOf("shrine_styles", List.of()).forGetter(NaturalChaosBlockConfig::shrineStyles)
	).apply(instance, NaturalChaosBlockConfig::new));

	public NaturalChaosBlockConfig {
		shrineChance = Math.clamp(shrineChance, 0.0, 1.0);
		int clampedMin = Math.clamp(minLuck, ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK);
		int clampedMax = Math.clamp(maxLuck, ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK);
		minLuck = Math.min(clampedMin, clampedMax);
		maxLuck = Math.max(clampedMin, clampedMax);
		neutralLuckChance = Math.clamp(neutralLuckChance, 0.0, 1.0);
		shrineStyles = shrineStyles == null ? List.of() : List.copyOf(shrineStyles);
	}

	/**
	 * Rolls a natural Luck value, favoring neutral (0) with configured probability and otherwise sampling {@code [minLuck, maxLuck]}.
	 */
	public int rollNaturalLuck(RandomSource random) {
		if ((minLuck == 0 && maxLuck == 0) || random.nextDouble() < neutralLuckChance) {
			return 0;
		}
		return random.nextIntBetweenInclusive(minLuck, maxLuck);
	}
}
