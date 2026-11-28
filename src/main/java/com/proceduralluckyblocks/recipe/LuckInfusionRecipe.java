package com.proceduralluckyblocks.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.proceduralluckyblocks.component.ModChaosComponents;
import com.proceduralluckyblocks.data.ChaosBlockData;
import com.proceduralluckyblocks.engine.RollCode;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Data-driven shapeless crafting recipe that infuses a Chaos Lucky Block with positive or negative Luck
 * using exact item IDs or item tags defined in recipe JSON.
 */
public class LuckInfusionRecipe extends CustomRecipe {
	public static final Identifier DEFAULT_BASE_ITEM = LuckInfusionData.DEFAULT_BASE_ITEM;
	public static final Codec<TagKey<Item>> TAG_KEY_CODEC = LuckInfusionData.TAG_KEY_CODEC;

	public static final MapCodec<LuckInfusionRecipe> MAP_CODEC = LuckInfusionData.MAP_CODEC
			.xmap(LuckInfusionRecipe::new, LuckInfusionRecipe::data);

	public static final StreamCodec<RegistryFriendlyByteBuf, LuckInfusionRecipe> STREAM_CODEC =
			LuckInfusionData.STREAM_CODEC.map(LuckInfusionRecipe::new, LuckInfusionRecipe::data);

	private final LuckInfusionData data;

	public LuckInfusionRecipe(LuckInfusionData data) {
		this.data = data == null ? new LuckInfusionData(DEFAULT_BASE_ITEM, ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK, Map.of(), Map.of()) : data;
	}

	public LuckInfusionRecipe(
			Identifier baseItem,
			int minLuck,
			int maxLuck,
			Map<Identifier, Integer> itemLuckValues,
			Map<TagKey<Item>, Integer> tagLuckValues
	) {
		this(new LuckInfusionData(baseItem, minLuck, maxLuck, itemLuckValues, tagLuckValues));
	}

	public LuckInfusionData data() {
		return data;
	}

	public Identifier baseItem() {
		return data.baseItem();
	}

	public int minLuck() {
		return data.minLuck();
	}

	public int maxLuck() {
		return data.maxLuck();
	}

	public Map<Identifier, Integer> itemLuckValues() {
		return data.itemLuckValues();
	}

	public Map<TagKey<Item>, Integer> tagLuckValues() {
		return data.tagLuckValues();
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return evaluate(input) != null;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		MatchResult match = evaluate(input);
		if (match == null) {
			return ItemStack.EMPTY;
		}
		ItemStack result = match.luckyStack().copyWithCount(1);
		ChaosBlockData existingData = result.getOrDefault(ModChaosComponents.CHAOS_DATA, ChaosBlockData.DEFAULT);
		result.set(ModChaosComponents.CHAOS_DATA, existingData.withLuck(match.newLuck()));

		String existingSeed = result.get(ModChaosComponents.CHAOS_SEED);
		if (existingSeed != null && !existingSeed.isBlank()) {
			RollCode.parse(existingSeed).ifPresent(parsed -> {
				RollCode updated = new RollCode(
						parsed.seed(),
						Optional.of(match.newLuck()),
						parsed.chaosLevel(),
						parsed.minStages(),
						parsed.maxStages(),
						parsed.allowGriefing(),
						parsed.allowBosses(),
						parsed.combatMode(),
						parsed.luckInfluencePercent(),
						parsed.twistChancePercent(),
						parsed.algorithm()
				);
				result.set(ModChaosComponents.CHAOS_SEED, "#" + updated.format());
			});
		}
		return result;
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return ModChaosRecipes.LUCK_INFUSION;
	}

	private @Nullable MatchResult evaluate(CraftingInput input) {
		ItemStack luckyStack = ItemStack.EMPTY;
		int infusionItems = 0;
		int totalDelta = 0;

		for (ItemStack stack : input.items()) {
			if (stack.isEmpty()) {
				continue;
			}
			Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
			if (itemId.equals(data.baseItem())) {
				if (!luckyStack.isEmpty()) {
					return null;
				}
				luckyStack = stack;
				continue;
			}
			Integer delta = resolveDelta(stack, itemId);
			if (delta == null || delta == 0) {
				return null;
			}
			totalDelta += delta;
			infusionItems++;
		}

		if (luckyStack.isEmpty() || infusionItems == 0) {
			return null;
		}
		int currentLuck = luckyStack.getOrDefault(ModChaosComponents.CHAOS_DATA, ChaosBlockData.DEFAULT).luck();
		int newLuck = Math.clamp(currentLuck + totalDelta, data.minLuck(), data.maxLuck());
		if (newLuck == currentLuck) {
			return null;
		}
		return new MatchResult(luckyStack, newLuck);
	}

	private @Nullable Integer resolveDelta(ItemStack stack, Identifier itemId) {
		Integer exact = data.itemLuckValues().get(itemId);
		if (exact != null) {
			return exact;
		}
		for (Map.Entry<TagKey<Item>, Integer> entry : data.tagLuckValues().entrySet()) {
			if (stack.is(entry.getKey())) {
				return entry.getValue();
			}
		}
		return null;
	}

	private record MatchResult(ItemStack luckyStack, int newLuck) {
	}
}
