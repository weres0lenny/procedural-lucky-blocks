package com.proceduralluckyblocks.recipe;

import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModChaosRecipes {
	public static final RecipeSerializer<LuckInfusionRecipe> LUCK_INFUSION = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER,
			ProceduralLuckyBlocks.id("luck_infusion"),
			new RecipeSerializer<>(LuckInfusionRecipe.MAP_CODEC, LuckInfusionRecipe.STREAM_CODEC)
	);

	private ModChaosRecipes() {
	}

	public static void initialize() {
		// Triggers static serializer registration.
	}
}
