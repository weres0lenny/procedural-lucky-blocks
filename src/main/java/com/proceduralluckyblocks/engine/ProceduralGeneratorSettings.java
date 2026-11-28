package com.proceduralluckyblocks.engine;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public final class ProceduralGeneratorSettings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static volatile ProceduralGeneratorSettings INSTANCE = new ProceduralGeneratorSettings();

	public boolean overrideDatapackDefaults = true;
	public String algorithm = ProceduralAlgorithm.DEFAULT_ID.toString();
	public int chaosLevel = 3;
	public int minStages = 1;
	public int maxStages = 3;
	public double luckInfluence = 1.0;
	public int twistChancePercent = 55;
	public int personalityBiasPercent = 45;
	public boolean allowGriefing = true;
	public boolean allowBosses = false;
	public boolean allowInventoryTricks = true;
	public boolean allowInteractiveChallenges = true;
	public boolean naturalGeneration = true;
	public boolean sendSeedToChat = true;
	public boolean showOverlayTitle = false;
	public String timingPattern = "random";
	public String fixedSeedOverride = "";
	public Map<String, Boolean> enabledCategories = defaultCategoryMap();

	public ProceduralGeneratorSettings() {
	}

	public static Map<String, Boolean> defaultCategoryMap() {
		Map<String, Boolean> map = new LinkedHashMap<>();
		for (ProceduralRecipe.StageCategory category : ProceduralRecipe.StageCategory.values()) {
			map.put(category.id(), true);
		}
		return map;
	}

	public static ProceduralGeneratorSettings get() {
		return INSTANCE;
	}

	public static void setInstance(ProceduralGeneratorSettings settings) {
		settings.sanitize();
		INSTANCE = settings;
	}

	public static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("procedural_lucky_blocks.json");
	}

	public static void load() {
		INSTANCE = loadFrom(configPath());
	}

	public static void save() {
		INSTANCE.sanitize();
		saveTo(INSTANCE, configPath());
	}

	public static void resetToDefaults() {
		INSTANCE = new ProceduralGeneratorSettings();
		saveTo(INSTANCE, configPath());
	}

	public static ProceduralGeneratorSettings loadFrom(Path path) {
		if (Files.isRegularFile(path)) {
			try {
				String json = Files.readString(path, StandardCharsets.UTF_8);
				ProceduralGeneratorSettings loaded = fromJson(json);
				loaded.sanitize();
				return loaded;
			} catch (Exception e) {
				ProceduralLuckyBlocks.LOGGER.warn("Failed loading config from {}, using defaults", path, e);
			}
		}
		ProceduralGeneratorSettings defaults = new ProceduralGeneratorSettings();
		defaults.sanitize();
		return defaults;
	}

	public static void saveTo(ProceduralGeneratorSettings settings, Path path) {
		settings.sanitize();
		try {
			Path parent = path.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
			Files.writeString(tmp, settings.toJson(), StandardCharsets.UTF_8);
			try {
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (IOException atomicUnsupported) {
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			ProceduralLuckyBlocks.LOGGER.warn("Failed saving config to {}", path, e);
		}
	}

	public String toJson() {
		sanitize();
		return GSON.toJson(this);
	}

	public static ProceduralGeneratorSettings fromJson(String json) {
		ProceduralGeneratorSettings parsed = GSON.fromJson(json, ProceduralGeneratorSettings.class);
		if (parsed == null) {
			parsed = new ProceduralGeneratorSettings();
		}
		parsed.sanitize();
		return parsed;
	}

	public void sanitize() {
		Identifier parsedAlg = ProceduralAlgorithm.parseAlgorithmId(algorithm);
		if (ProceduralAlgorithm.isLegacyBuiltinId(parsedAlg)) {
			parsedAlg = ProceduralAlgorithm.DEFAULT_ID;
		}
		algorithm = parsedAlg.toString();
		chaosLevel = Math.clamp(chaosLevel, 1, 5);
		minStages = Math.clamp(minStages, 1, ProceduralConfig.MAX_STAGES_LIMIT);
		maxStages = Math.clamp(Math.max(minStages, maxStages), minStages, ProceduralConfig.MAX_STAGES_LIMIT);
		luckInfluence = Math.clamp(luckInfluence, 0.0, 2.0);
		twistChancePercent = Math.clamp(twistChancePercent, 0, 100);
		personalityBiasPercent = Math.clamp(personalityBiasPercent, 0, 100);
		timingPattern = (timingPattern == null || timingPattern.isBlank()) ? "random" : timingPattern.trim();
		fixedSeedOverride = fixedSeedOverride == null ? "" : fixedSeedOverride.trim();
		if (enabledCategories == null) {
			enabledCategories = defaultCategoryMap();
		} else {
			Map<String, Boolean> normalized = defaultCategoryMap();
			for (ProceduralRecipe.StageCategory category : ProceduralRecipe.StageCategory.values()) {
				Boolean existing = enabledCategories.get(category.id());
				if (existing != null) {
					normalized.put(category.id(), existing);
				}
			}
			enabledCategories = normalized;
		}
	}

	public Identifier algorithmId() {
		return ProceduralAlgorithm.parseAlgorithmId(this.algorithm);
	}

	public ProceduralGeneratorSettings copy() {
		return fromJson(toJson());
	}

	public boolean isCategoryEnabled(String categoryId) {
		if (enabledCategories == null) {
			return true;
		}
		return enabledCategories.getOrDefault(categoryId, true);
	}

	public void setCategoryEnabled(String categoryId, boolean enabled) {
		if (enabledCategories == null) {
			enabledCategories = defaultCategoryMap();
		}
		enabledCategories.put(categoryId, enabled);
	}

	public List<String> activeCategoryList() {
		List<String> list = new ArrayList<>();
		for (ProceduralRecipe.StageCategory category : ProceduralRecipe.StageCategory.values()) {
			if (isCategoryEnabled(category.id())) {
				list.add(category.id());
			}
		}
		return list;
	}

	public ProceduralConfig toStandaloneConfig() {
		sanitize();
		if (!overrideDatapackDefaults) {
			return ProceduralConfig.DEFAULT;
		}
		List<String> enabled = activeCategoryList();
		Optional<Long> parsedSeed = RollCode.parse(fixedSeedOverride).map(RollCode::seed);
		return new ProceduralConfig(
				chaosLevel,
				minStages,
				maxStages,
				enabled.size() == ProceduralRecipe.StageCategory.values().length ? List.of() : enabled,
				showOverlayTitle || sendSeedToChat,
				allowBosses,
				allowGriefing,
				parsedSeed,
				false,
				luckInfluence,
				twistChancePercent,
				allowInventoryTricks,
				timingPattern,
				personalityBiasPercent,
				allowInteractiveChallenges,
				algorithmId()
		);
	}

	public ProceduralConfig applyTo(ProceduralConfig base) {
		sanitize();
		if (!overrideDatapackDefaults) {
			return base;
		}

		List<String> mergedCategories;
		if (base.categories().isEmpty()) {
			List<String> active = activeCategoryList();
			mergedCategories = active.size() == ProceduralRecipe.StageCategory.values().length ? List.of() : active;
		} else {
			List<String> filtered = new ArrayList<>();
			for (String c : base.categories()) {
				if (isCategoryEnabled(c)) {
					filtered.add(c);
				}
			}
			mergedCategories = filtered;
		}

		Optional<Long> resolvedSeed = base.fixedSeed().isPresent()
				? base.fixedSeed()
				: RollCode.parse(fixedSeedOverride).map(RollCode::seed);

		return new ProceduralConfig(
				chaosLevel,
				minStages,
				maxStages,
				mergedCategories,
				base.announce() && (showOverlayTitle || sendSeedToChat),
				base.allowBosses() || allowBosses,
				base.allowGriefing() && allowGriefing,
				resolvedSeed,
				base.combatMode(),
				luckInfluence,
				twistChancePercent,
				allowInventoryTricks,
				timingPattern,
				personalityBiasPercent,
				base.allowInteractiveChallenges() && allowInteractiveChallenges,
				algorithmId()
		);
	}
}
