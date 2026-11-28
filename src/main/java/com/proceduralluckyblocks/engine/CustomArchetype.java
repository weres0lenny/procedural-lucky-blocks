package com.proceduralluckyblocks.engine;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

public record CustomArchetype(
		String displayName,
		String description,
		String category,
		boolean griefing,
		boolean combatBlocked,
		boolean inventoryTrick,
		boolean interactiveChallenge,
		int minLuck,
		int maxLuck,
		int minChaos,
		List<String> autoInjectInto,
		int autoWeight,
		List<JsonElement> effects
) {
	public static final Codec<CustomArchetype> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.optionalFieldOf("display_name", "Custom Stage").forGetter(CustomArchetype::displayName),
			Codec.STRING.optionalFieldOf("description", "").forGetter(CustomArchetype::description),
			Codec.STRING.optionalFieldOf("category", "tricks").forGetter(CustomArchetype::category),
			Codec.BOOL.optionalFieldOf("griefing", false).forGetter(CustomArchetype::griefing),
			Codec.BOOL.optionalFieldOf("combat_blocked", false).forGetter(CustomArchetype::combatBlocked),
			Codec.BOOL.optionalFieldOf("inventory_trick", false).forGetter(CustomArchetype::inventoryTrick),
			Codec.BOOL.optionalFieldOf("interactive_challenge", false).forGetter(CustomArchetype::interactiveChallenge),
			Codec.intRange(-100, 100).optionalFieldOf("min_luck", -100).forGetter(CustomArchetype::minLuck),
			Codec.intRange(-100, 100).optionalFieldOf("max_luck", 100).forGetter(CustomArchetype::maxLuck),
			Codec.intRange(1, 5).optionalFieldOf("min_chaos", 1).forGetter(CustomArchetype::minChaos),
			Codec.STRING.listOf().optionalFieldOf("auto_inject_into", List.of()).forGetter(CustomArchetype::autoInjectInto),
			Codec.intRange(0, 10000).optionalFieldOf("auto_weight", 0).forGetter(CustomArchetype::autoWeight),
			ExtraCodecs.JSON.listOf().fieldOf("effects").forGetter(CustomArchetype::effects)
	).apply(instance, CustomArchetype::new));

	public CustomArchetype {
		displayName = (displayName == null || displayName.isBlank()) ? "Custom Stage" : displayName;
		description = description == null ? "" : description;
		category = (category == null || category.isBlank()) ? "tricks" : category.trim().toLowerCase(Locale.ROOT);
		minLuck = Math.clamp(minLuck, -100, 100);
		maxLuck = Math.clamp(Math.max(minLuck, maxLuck), minLuck, 100);
		minChaos = Math.clamp(minChaos, 1, 5);
		autoInjectInto = autoInjectInto == null ? List.of() : List.copyOf(autoInjectInto);
		autoWeight = Math.clamp(autoWeight, 0, 10000);
		effects = effects == null ? List.of() : List.copyOf(effects);
	}

	public boolean matchesGenerator(Identifier algorithmId) {
		return CustomContentSnapshot.matchesAutoInject(autoInjectInto, autoWeight, algorithmId);
	}

	public ProceduralRecipe.StageCategory resolvedCategory() {
		for (ProceduralRecipe.StageCategory value : ProceduralRecipe.StageCategory.values()) {
			if (value.id().equals(category)) {
				return value;
			}
		}
		return ProceduralRecipe.StageCategory.TRICKS;
	}
}
