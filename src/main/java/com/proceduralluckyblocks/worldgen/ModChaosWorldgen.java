package com.proceduralluckyblocks.worldgen;

import com.mojang.serialization.MapCodec;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class ModChaosWorldgen {
	public static final MapCodec<NaturalChaosBlockFeature> NATURAL_CHAOS_LUCKY_BLOCK = Registry.register(
			BuiltInRegistries.FEATURE_TYPE,
			ProceduralLuckyBlocks.id("natural_chaos_lucky_block"),
			NaturalChaosBlockFeature.CODEC
	);

	public static final ResourceKey<Feature> NATURAL_CHAOS_LUCKY_BLOCK_FEATURE = ResourceKey.create(
			Registries.FEATURE,
			ProceduralLuckyBlocks.id("natural_chaos_lucky_block")
	);

	public static final ResourceKey<PlacedFeature> NATURAL_CHAOS_LUCKY_BLOCK_PLACED = ResourceKey.create(
			Registries.PLACED_FEATURE,
			ProceduralLuckyBlocks.id("natural_chaos_lucky_block")
	);

	private ModChaosWorldgen() {
	}

	public static void initialize() {
		// Triggers static feature type registration.
	}
}
