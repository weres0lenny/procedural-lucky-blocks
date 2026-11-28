package com.proceduralluckyblocks.engine;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

public record CustomTwist(
		String displayName,
		String description,
		String timing,
		boolean griefing,
		boolean combatBlocked,
		int minLuck,
		int maxLuck,
		int minChaos,
		List<String> autoInjectInto,
		int autoWeight,
		List<JsonElement> effects
) {
	public static final Codec<CustomTwist> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.optionalFieldOf("display_name", "Custom Twist").forGetter(CustomTwist::displayName),
			Codec.STRING.optionalFieldOf("description", "").forGetter(CustomTwist::description),
			Codec.STRING.optionalFieldOf("timing", "post").forGetter(CustomTwist::timing),
			Codec.BOOL.optionalFieldOf("griefing", false).forGetter(CustomTwist::griefing),
			Codec.BOOL.optionalFieldOf("combat_blocked", false).forGetter(CustomTwist::combatBlocked),
			Codec.intRange(-100, 100).optionalFieldOf("min_luck", -100).forGetter(CustomTwist::minLuck),
			Codec.intRange(-100, 100).optionalFieldOf("max_luck", 100).forGetter(CustomTwist::maxLuck),
			Codec.intRange(1, 5).optionalFieldOf("min_chaos", 1).forGetter(CustomTwist::minChaos),
			Codec.STRING.listOf().optionalFieldOf("auto_inject_into", List.of()).forGetter(CustomTwist::autoInjectInto),
			Codec.intRange(0, 10000).optionalFieldOf("auto_weight", 0).forGetter(CustomTwist::autoWeight),
			ExtraCodecs.JSON.listOf().fieldOf("effects").forGetter(CustomTwist::effects)
	).apply(instance, CustomTwist::new));

	public CustomTwist {
		displayName = (displayName == null || displayName.isBlank()) ? "Custom Twist" : displayName;
		description = description == null ? "" : description;
		timing = (timing == null || timing.isBlank()) ? "post" : timing.trim().toLowerCase(Locale.ROOT);
		minLuck = Math.clamp(minLuck, -100, 100);
		maxLuck = Math.clamp(Math.max(minLuck, maxLuck), minLuck, 100);
		minChaos = Math.clamp(minChaos, 1, 5);
		autoInjectInto = autoInjectInto == null ? List.of() : List.copyOf(autoInjectInto);
		autoWeight = Math.clamp(autoWeight, 0, 10000);
		effects = effects == null ? List.of() : List.copyOf(effects);
	}

	public boolean isPreStage() {
		return "pre".equals(timing);
	}

	public boolean matchesGenerator(Identifier algorithmId) {
		return CustomContentSnapshot.matchesAutoInject(autoInjectInto, autoWeight, algorithmId);
	}
}
