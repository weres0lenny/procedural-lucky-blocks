package com.proceduralluckyblocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.engine.CatalogFilters;
import com.proceduralluckyblocks.engine.CustomArchetype;
import com.proceduralluckyblocks.engine.CustomContentSnapshot;
import com.proceduralluckyblocks.engine.CustomTwist;
import com.proceduralluckyblocks.engine.ProceduralAlgorithm;
import com.proceduralluckyblocks.engine.ProceduralCatalog;
import com.proceduralluckyblocks.engine.ProceduralConfig;
import com.proceduralluckyblocks.engine.ProceduralGeneratorSettings;
import com.proceduralluckyblocks.engine.ProceduralPlanner;
import com.proceduralluckyblocks.engine.ProceduralRecipe;
import com.proceduralluckyblocks.engine.RollCode;
import com.proceduralluckyblocks.engine.SeedDecipherer;
import com.proceduralluckyblocks.recipe.LuckInfusionData;
import com.proceduralluckyblocks.worldgen.NaturalChaosBlockConfig;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import org.junit.jupiter.api.Test;

class ProceduralEngineTest {
	private static ProceduralCatalog.Snapshot sampleCatalog() {
		return new ProceduralCatalog.Snapshot(
				List.of(id("gold_block"), id("quartz_block"), id("amethyst_block"), id("obsidian"), id("prismarine"), id("emerald_block"), id("diamond_block"), id("slime_block")),
				List.of(id("diamond_block"), id("emerald_block"), id("gold_block"), id("amethyst_block"), id("netherite_block")),
				List.of(id("tnt"), id("magma_block"), id("cobweb"), id("cactus")),
				List.of(id("sea_lantern"), id("glowstone"), id("redstone_lamp"), id("sculk_sensor")),
				List.of(id("slime_block"), id("honey_block"), id("tnt"), id("amethyst_block"), id("cake"), id("sponge")),
				List.of(id("diamond"), id("golden_apple"), id("ender_pearl"), id("potato"), id("slime_ball"), id("wind_charge"), id("trident"), id("sponge")),
				List.of(id("diamond_sword"), id("iron_axe"), id("trident"), id("bow"), id("mace"), id("netherite_chestplate")),
				List.of(id("golden_apple"), id("enchanted_golden_apple"), id("honey_bottle"), id("pufferfish"), id("chorus_fruit")),
				List.of(id("diamond"), id("emerald"), id("netherite_ingot"), id("totem_of_undying"), id("elytra")),
				List.of(id("poisonous_potato"), id("sponge"), id("goat_horn"), id("slime_ball"), id("bell")),
				List.of(id("wind_charge"), id("ender_pearl"), id("chorus_fruit"), id("goat_horn"), id("firework_rocket"), id("slime_ball")),
				List.of(id("pig"), id("wolf"), id("cat"), id("fox"), id("allay"), id("iron_golem"), id("axolotl")),
				List.of(id("zombie"), id("skeleton"), id("creeper"), id("breeze"), id("witch"), id("enderman")),
				List.of(id("warden"), id("wither")),
				List.of(id("village/plains/houses/plains_small_house_1"), id("igloo/top"), id("ruined_portal/portal_1")),
				List.of(id("speed"), id("jump_boost"), id("regeneration"), id("night_vision"), id("slow_falling")),
				List.of(id("slowness"), id("weakness"), id("levitation"), id("glowing"), id("nausea")),
				List.of(id("oozing"), id("wind_charged"), id("weaving")),
				List.of(id("sharpness"), id("unbreaking"), id("feather_falling"), id("knockback"), id("looting"), id("efficiency")),
				List.of(id("happy_villager"), id("portal"), id("flame"), id("witch"), id("end_rod"), id("electric_spark")),
				List.of(id("entity.player.levelup"), id("block.amethyst_block.chime"), id("entity.wind_charge.wind_burst"))
		);
	}

	private static Identifier id(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	private static ProceduralAlgorithm loadBundledAlgorithmJson(String name) throws Exception {
		String resourcePath = "data/procedural_lucky_blocks/procedural_lucky_blocks/generator/" + name + ".json";
		try (InputStream stream = ProceduralEngineTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
			assertTrue(stream != null, "Missing built-in generator resource: " + resourcePath);
			try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
				JsonElement json = JsonParser.parseReader(reader);
				return ProceduralAlgorithm.CODEC.parse(JsonOps.INSTANCE, json)
						.getOrThrow(msg -> new AssertionError("Failed decoding " + resourcePath + ": " + msg));
			}
		}
	}

	@Test
	void builtInGeneratorJsonFilesMatchJavaDefaultsAndRoundTrip() throws Exception {
		ProceduralAlgorithm decodedDefault = loadBundledAlgorithmJson("default");

		assertEquals(ProceduralAlgorithm.DEFAULT, decodedDefault);

		JsonElement reencodedDefault = ProceduralAlgorithm.CODEC.encodeStart(JsonOps.INSTANCE, decodedDefault)
				.getOrThrow(AssertionError::new);
		ProceduralAlgorithm roundTrippedDefault = ProceduralAlgorithm.CODEC.parse(JsonOps.INSTANCE, reencodedDefault)
				.getOrThrow(AssertionError::new);
		assertEquals(decodedDefault, roundTrippedDefault);
	}

	@Test
	void defaultAlgorithmUsesExtendedVanillaSynthesisAndMigratesLegacyIds() {
		ProceduralGeneratorSettings defaultSettings = new ProceduralGeneratorSettings();
		assertEquals(ProceduralAlgorithm.DEFAULT_ID, ProceduralConfig.DEFAULT.algorithmId());
		assertEquals(ProceduralAlgorithm.DEFAULT_ID, defaultSettings.algorithmId());
		assertEquals(45, ProceduralConfig.DEFAULT.personalityBiasPercent());
		assertEquals(45, defaultSettings.personalityBiasPercent);

		for (String legacyPath : List.of("classic", "expanded", "vanilla_v3")) {
			Identifier legacyId = Identifier.fromNamespaceAndPath("procedural_lucky_blocks", legacyPath);
			assertTrue(ProceduralAlgorithm.isLegacyBuiltinId(legacyId), "Expected legacy id match: " + legacyId);
			ProceduralGeneratorSettings legacySettings = new ProceduralGeneratorSettings();
			legacySettings.algorithm = legacyId.toString();
			legacySettings.sanitize();
			assertEquals(ProceduralAlgorithm.DEFAULT_ID, legacySettings.algorithmId(),
					"Expected legacy algorithm " + legacyPath + " to migrate cleanly to default");
		}
		assertFalse(ProceduralAlgorithm.isLegacyBuiltinId(ProceduralAlgorithm.DEFAULT_ID));

		ProceduralAlgorithm.StageRules defaultStageRules = ProceduralAlgorithm.DEFAULT.stageRules();
		int traderWeight = defaultStageRules.archetypes().stream()
				.filter(a -> "custom_trader".equals(a.id()))
				.findFirst()
				.orElseThrow()
				.weight();
		int otherMinWeight = defaultStageRules.archetypes().stream()
				.filter(a -> List.of("component_relic", "redstone_contraption", "vanilla_stash", "vanilla_spectacle").contains(a.id()))
				.mapToInt(ProceduralAlgorithm.ArchetypeEntry::weight)
				.min()
				.orElseThrow();
		assertEquals(3, traderWeight, "Expected custom_trader weight to stay low (3)");
		assertTrue(traderWeight < otherMinWeight, "Expected custom_trader weight to be lower than showcase archetypes");

		ProceduralAlgorithm.ArchetypeEntry gravityEntry = defaultStageRules.archetypes().stream()
				.filter(a -> "gravity_well".equals(a.id())).findFirst().orElseThrow();
		assertEquals(1, gravityEntry.effectiveWeight(0));
		assertEquals(5, gravityEntry.effectiveWeight(-50));
		assertEquals(0, gravityEntry.effectiveWeight(50));

		ProceduralCatalog.Snapshot catalog = sampleCatalog();
		ProceduralConfig chaos5 = new ProceduralConfig(
				5, 3, 5, List.of(), true, false, true, Optional.empty(), false,
				1.0, -1, true, "random", 45, true, ProceduralAlgorithm.DEFAULT_ID
		);

		EnumSet<ProceduralRecipe.StageCategory> seenCategories = EnumSet.noneOf(ProceduralRecipe.StageCategory.class);
		EnumSet<ProceduralRecipe.TwistType> seenTwists = EnumSet.noneOf(ProceduralRecipe.TwistType.class);
		EnumSet<ProceduralRecipe.TwistType> forbiddenScriptedTwists = EnumSet.of(
				ProceduralRecipe.TwistType.FAKEOUT_BAIT,
				ProceduralRecipe.TwistType.PINATA_CURSE,
				ProceduralRecipe.TwistType.MIDAS_AFTERSHOCK,
				ProceduralRecipe.TwistType.SKY_SHIFT,
				ProceduralRecipe.TwistType.SURPRISE_REVERSE,
				ProceduralRecipe.TwistType.ECHO_ESCALATION,
				ProceduralRecipe.TwistType.CHAOS_ARENA_RING,
				ProceduralRecipe.TwistType.VORTEX_CONVERGENCE
		);
		Set<String> seenColors = new HashSet<>();
		Set<String> seenAttrs = new HashSet<>();
		Set<String> seenFireworks = new HashSet<>();
		Set<Identifier> seenSongs = new HashSet<>();

		boolean sawRelic = false;
		boolean sawTrader = false;
		boolean sawContraption = false;
		boolean sawStash = false;
		boolean sawSpectacle = false;
		boolean sawStackedTwists = false;

		for (int i = 0; i < 360; i++) {
			ProceduralRecipe recipe = ProceduralPlanner.plan(i * 104729L, 0, chaos5, catalog);
			assertEquals(ProceduralAlgorithm.DEFAULT_ID, recipe.algorithmId());
			seenColors.add(recipe.theme().primaryColor());
			seenAttrs.add(recipe.theme().themeAttribute());
			seenFireworks.add(recipe.theme().fireworkShape());
			seenSongs.add(recipe.theme().jukeboxSong());
			if (recipe.twists().size() >= 2) {
				sawStackedTwists = true;
			}

			for (ProceduralRecipe.StageSpec stage : recipe.stages()) {
				seenCategories.add(stage.category());
				assertFalse(stage instanceof ProceduralRecipe.MimicContainerStage);
				assertFalse(stage instanceof ProceduralRecipe.TimedChallengeStage);
				assertFalse(stage instanceof ProceduralRecipe.ReactiveTrapStage);
				assertFalse(stage instanceof ProceduralRecipe.LuckyRouletteStage);
				assertFalse(stage instanceof ProceduralRecipe.WorldAnomalyStage);
				assertFalse(stage instanceof ProceduralRecipe.EntityMutatorStage);
				if (stage instanceof ProceduralRecipe.ComponentRelicStage) {
					sawRelic = true;
				} else if (stage instanceof ProceduralRecipe.CustomTraderStage) {
					sawTrader = true;
				} else if (stage instanceof ProceduralRecipe.RedstoneContraptionStage) {
					sawContraption = true;
				} else if (stage instanceof ProceduralRecipe.VanillaStashStage) {
					sawStash = true;
				} else if (stage instanceof ProceduralRecipe.VanillaSpectacleStage) {
					sawSpectacle = true;
				}
			}
			for (ProceduralRecipe.TwistSpec twist : recipe.twists()) {
				seenTwists.add(twist.type());
				assertFalse(forbiddenScriptedTwists.contains(twist.type()),
						"Unexpected scripted v2 twist in default generator: " + twist.type());
			}
		}

		assertTrue(sawRelic && sawTrader && sawContraption && sawStash && sawSpectacle,
				"Expected all 5 showcase vanilla stage archetypes to appear");
		assertTrue(sawStackedTwists, "Expected up to 2 stacked vanilla twists at chaos 5");
		assertFalse(seenCategories.contains(ProceduralRecipe.StageCategory.CHALLENGES));
		assertFalse(seenCategories.contains(ProceduralRecipe.StageCategory.ANOMALIES));
		assertEquals(10, seenCategories.size(), "Expected all 10 organic categories in default generator");
		assertTrue(seenTwists.containsAll(List.of(
				ProceduralRecipe.TwistType.FIREWORK_FINALE,
				ProceduralRecipe.TwistType.POTION_SHOWER,
				ProceduralRecipe.TwistType.DYED_BUNDLE_GIFT,
				ProceduralRecipe.TwistType.JUKEBOX_ENCORE
		)), "Expected all 4 pure-vanilla finale twists to appear");
		assertTrue(seenColors.size() >= 8 && seenAttrs.size() >= 6 && seenFireworks.size() >= 4 && seenSongs.size() >= 3,
				"Expected extended ThemeVariables DNA to vary richly");

		int treasurePicksHighLuck = 0;
		int treasurePicksLowLuck = 0;
		for (int i = 0; i < 100; i++) {
			long seed = 5000L + i * 31L;
			ProceduralRecipe lucky = ProceduralPlanner.plan(seed, 80, ProceduralConfig.DEFAULT, catalog);
			ProceduralRecipe neutral = ProceduralPlanner.plan(seed, 0, ProceduralConfig.DEFAULT, catalog);
			ProceduralRecipe unlucky = ProceduralPlanner.plan(seed, -80, ProceduralConfig.DEFAULT, catalog);
			if (catalog.treasureItems().contains(lucky.theme().primaryItem())) {
				treasurePicksHighLuck++;
			}
			if (catalog.treasureItems().contains(unlucky.theme().primaryItem())) {
				treasurePicksLowLuck++;
			}
			assertNotEquals(lucky.summary(), unlucky.summary());
			assertNotEquals(lucky.summary(), neutral.summary());
		}
		assertTrue(treasurePicksHighLuck > treasurePicksLowLuck,
				"Expected high luck to pick treasure items more often (" + treasurePicksHighLuck + " vs " + treasurePicksLowLuck + ")");
	}

	@Test
	void fallDamageAndTeleportationAreBiasedTowardLowLuckAndSkyDropIsRemoved() {
		ProceduralCatalog.Snapshot catalog = sampleCatalog();
		ProceduralConfig highChaos = new ProceduralConfig(
				5, 4, 5, List.of(), true, false, true, Optional.empty(), false,
				1.0, 100, true, "random", 45, true, ProceduralAlgorithm.DEFAULT_ID
		);
		Identifier levitation = id("levitation");

		int highGravityCount = 0;
		int highSwapCount = 0;
		for (int i = 0; i < 500; i++) {
			ProceduralRecipe r = ProceduralPlanner.plan(70_000L + i * 4099L, 50, highChaos, catalog);
			assertNotEquals(levitation, r.theme().mobEffect(), "Levitation must never be rolled at positive luck");
			assertNotEquals(levitation, r.theme().secondaryMobEffect(), "Secondary effect must not be levitation at positive luck");
			for (ProceduralRecipe.StageSpec stage : r.stages()) {
				if (stage instanceof ProceduralRecipe.GravityWellStage) {
					highGravityCount++;
				} else if (stage instanceof ProceduralRecipe.PositionSwapStage) {
					highSwapCount++;
				} else if (stage instanceof ProceduralRecipe.LingeringZoneStage lz) {
					assertFalse(lz.effects().contains(levitation), "LingeringZone must not roll levitation at positive luck");
				} else if (stage instanceof ProceduralRecipe.ProjectileBarrageStage pb) {
					assertNotEquals("shulker_bullet", pb.projectileKind(), "Shulker bullets must not fire at luck > -25");
				}
			}
			for (ProceduralRecipe.TwistSpec twist : r.twists()) {
				assertNotEquals(ProceduralRecipe.TwistType.SWIRL_FINALE, twist.type(), "swirl_finale disabled at high luck");
				assertNotEquals(ProceduralRecipe.TwistType.BOUNCY_REALITY, twist.type(), "bouncy_reality disabled at high luck");
			}
		}
		assertEquals(0, highGravityCount, "Expected zero gravity_well stages at luck +50");
		assertEquals(0, highSwapCount, "Expected zero position_swap stages at luck +50");

		int neutralGravityCount = 0;
		int neutralSwapCount = 0;
		for (int i = 0; i < 600; i++) {
			ProceduralRecipe r = ProceduralPlanner.plan(80_000L + i * 5003L, 0, highChaos, catalog);
			for (ProceduralRecipe.StageSpec stage : r.stages()) {
				if (stage instanceof ProceduralRecipe.GravityWellStage gw) {
					neutralGravityCount++;
					assertNotEquals("anti_gravity", gw.mode(), "anti_gravity must not roll at luck > -20");
				} else if (stage instanceof ProceduralRecipe.PositionSwapStage ps) {
					neutralSwapCount++;
					assertNotEquals("sky_drop", ps.mode(), "sky_drop must be removed");
					assertFalse(ps.placeSlimePad(), "Pre-made slime pad must never be placed");
				} else if (stage instanceof ProceduralRecipe.ProjectileBarrageStage pb) {
					assertNotEquals("shulker_bullet", pb.projectileKind(), "Shulker bullets must not fire at neutral luck");
				}
			}
		}

		int lowGravityCount = 0;
		int lowAntiGravityCount = 0;
		int lowSwapCount = 0;
		int lowShulkerBullets = 0;
		for (int i = 0; i < 600; i++) {
			ProceduralRecipe r = ProceduralPlanner.plan(90_000L + i * 6007L, -50, highChaos, catalog);
			for (ProceduralRecipe.StageSpec stage : r.stages()) {
				if (stage instanceof ProceduralRecipe.GravityWellStage gw) {
					lowGravityCount++;
					if ("anti_gravity".equals(gw.mode())) {
						lowAntiGravityCount++;
					}
				} else if (stage instanceof ProceduralRecipe.PositionSwapStage ps) {
					lowSwapCount++;
					assertNotEquals("sky_drop", ps.mode(), "sky_drop must be removed even at low luck");
					assertFalse(ps.placeSlimePad(), "Pre-made slime pad must never be placed");
				} else if (stage instanceof ProceduralRecipe.ProjectileBarrageStage pb) {
					if ("shulker_bullet".equals(pb.projectileKind())) {
						lowShulkerBullets++;
					}
				}
			}
		}
		assertTrue(lowGravityCount > neutralGravityCount && lowAntiGravityCount > 0,
				"Expected gravity_well to be much more common at low luck (" + lowGravityCount + " vs " + neutralGravityCount + ")");
		assertTrue(lowSwapCount > neutralSwapCount,
				"Expected position_swap to be more common at low luck (" + lowSwapCount + " vs " + neutralSwapCount + ")");
		assertTrue(lowShulkerBullets > 0, "Expected occasional shulker_bullet at luck <= -25");
	}

	@Test
	void deterministicSeedingAndUniquenessWork() {
		ProceduralCatalog.Snapshot catalog = sampleCatalog();
		ProceduralConfig config = ProceduralConfig.DEFAULT;

		ProceduralRecipe first = ProceduralPlanner.plan(123456789L, 20, config, catalog);
		ProceduralRecipe second = ProceduralPlanner.plan(123456789L, 20, config, catalog);
		assertEquals(first, second);

		Set<String> summaries = new HashSet<>();
		for (int i = 0; i < 60; i++) {
			ProceduralRecipe recipe = ProceduralPlanner.plan(1000L + i * 7919L, 0, config, catalog);
			summaries.add(recipe.title() + "::" + recipe.summary());
		}
		assertTrue(summaries.size() >= 55, "Expected nearly all 60 seeds to synthesize distinct outcomes, got " + summaries.size());
	}

	@Test
	void customDatapackAlgorithmJsonControlsGenerationLogic() {
		String customJson = """
				{
				  "display_name": "Swarm Test Generator",
				  "description": "Custom datapack test algorithm",
				  "rng": { "salt_with_luck": false },
				  "palette_strategies": [{ "id": "dual_contrast", "weight": 1 }],
				  "stage_rules": {
				    "allow_duplicate_archetypes": true,
				    "archetypes": [
				      { "id": "mob_swarm", "weight": 5 }
				    ]
				  },
				  "twist_rules": {
				    "max_twists": 1,
				    "delay_min_ticks": 10,
				    "delay_span_ticks": 5,
				    "fallback_twist": "lucky_cascade",
				    "entries": [
				      { "id": "pinata_curse", "weight": 1 }
				    ]
				  },
				  "title_rules": {
				    "adjectives": ["Datapack"],
				    "nouns": ["Override"]
				  }
				}
				""";
		ProceduralAlgorithm custom = ProceduralAlgorithm.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(customJson))
				.getOrThrow(AssertionError::new);
		Identifier customId = Identifier.fromNamespaceAndPath("custom_pack", "swarm_only");
		ProceduralConfig cfg = new ProceduralConfig(
				3, 2, 2, List.of(), true, false, true, Optional.empty(), false,
				1.0, 100, true, "random", 0, true, customId
		);
		ProceduralRecipe recipe = ProceduralPlanner.plan(42L, 0, cfg, sampleCatalog(), custom);

		assertEquals(customId, recipe.algorithmId());
		assertTrue(recipe.title().startsWith("Datapack ") && recipe.title().endsWith(" Override"));
		assertEquals(ProceduralRecipe.PaletteStrategy.DUAL_CONTRAST, recipe.paletteStrategy());
		assertEquals(2, recipe.stages().size());
		for (ProceduralRecipe.StageSpec stage : recipe.stages()) {
			assertTrue(stage instanceof ProceduralRecipe.MobSwarmStage);
		}
		assertEquals(1, recipe.twists().size());
		assertEquals(ProceduralRecipe.TwistType.PINATA_CURSE, recipe.twists().getFirst().type());
	}

	@Test
	void safetyFiltersRejectTechnicalBoatsAndProjectiles() {
		assertFalse(CatalogFilters.isSafeBlock(id("bedrock")));
		assertFalse(CatalogFilters.isSafeBlock(id("command_block")));
		assertFalse(CatalogFilters.isSafeBlock(id("end_portal_frame")));
		assertFalse(CatalogFilters.isSafeBlock(id("structure_void")));
		assertTrue(CatalogFilters.isSafeBlock(id("amethyst_block")));

		assertFalse(CatalogFilters.isSafeItem(id("barrier")));
		assertFalse(CatalogFilters.isSafeItem(id("debug_stick")));
		assertFalse(CatalogFilters.isSafeItem(id("command_block_minecart")));
		assertTrue(CatalogFilters.isSafeItem(id("golden_apple")));

		assertFalse(CatalogFilters.isAllowedEntity(id("ender_dragon"), false));
		assertFalse(CatalogFilters.isAllowedEntity(id("ender_dragon"), true));
		assertFalse(CatalogFilters.isAllowedEntity(id("player"), false));
		assertFalse(CatalogFilters.isAllowedEntity(id("arrow"), false));
		assertFalse(CatalogFilters.isAllowedEntity(id("trident"), false));
		assertFalse(CatalogFilters.isAllowedEntity(id("jungle_chest_boat"), false));
		assertFalse(CatalogFilters.isAllowedEntity(id("oak_boat"), false));
		assertFalse(CatalogFilters.isAllowedEntity(id("warden"), false));
		assertTrue(CatalogFilters.isAllowedEntity(id("warden"), true));
		assertTrue(CatalogFilters.isAllowedEntity(id("fox"), false));
		assertTrue(CatalogFilters.isAllowedLivingMiscEntity(id("iron_golem")));
		assertTrue(CatalogFilters.isAllowedLivingMiscEntity(id("villager")));
		assertFalse(CatalogFilters.isAllowedLivingMiscEntity(id("jungle_chest_boat")));
	}

	@Test
	void combinationSpaceExceedsHumanScale() {
		ProceduralCatalog.CatalogStats stats = sampleCatalog().stats();
		BigInteger combos = stats.estimatedCombinations();
		assertTrue(combos.compareTo(BigInteger.TEN.pow(12)) > 0, "Expected astronomical combination space even on sample catalog, got " + combos);
	}

	@Test
	void rollCodeParsesHexDecimalAndFullCodesAndRoundTrips() {
		RollCode rawHex = RollCode.parse("#CAFEBABE1234").orElseThrow();
		assertEquals(0xCAFEBABE1234L, rawHex.seed());
		assertTrue(rawHex.luck().isEmpty());
		assertTrue(rawHex.algorithm().isEmpty());

		RollCode negativeDec = RollCode.parse("-987654321").orElseThrow();
		assertEquals(-987654321L, negativeDec.seed());

		RollCode full = RollCode.parse("#A3F91C8B:L+45:C4:S2-5:G0:B1:M1:LI150:T80:Acustom_test").orElseThrow();
		assertEquals(0xA3F91C8BL, full.seed());
		assertEquals(45, full.luck().orElseThrow());
		assertEquals(4, full.chaosLevel().orElseThrow());
		assertEquals(2, full.minStages().orElseThrow());
		assertEquals(5, full.maxStages().orElseThrow());
		assertFalse(full.allowGriefing().orElseThrow());
		assertTrue(full.allowBosses().orElseThrow());
		assertTrue(full.combatMode().orElseThrow());
		assertEquals(150, full.luckInfluencePercent().orElseThrow());
		assertEquals(80, full.twistChancePercent().orElseThrow());
		assertEquals(ProceduralLuckyBlocks.id("custom_test"), full.algorithm().orElseThrow());

		RollCode reparsed = RollCode.parse("#" + full.format()).orElseThrow();
		assertEquals(full, reparsed);

		RollCode customNs = RollCode.parse("#BEEF:Amy_pack@sub/algo").orElseThrow();
		assertEquals(Identifier.fromNamespaceAndPath("my_pack", "sub/algo"), customNs.algorithm().orElseThrow());
		assertEquals("BEEF:Amy_pack@sub/algo", customNs.format());

		// Default algorithm is omitted from formatted codes
		RollCode defaultFromExec = RollCode.fromExecution(0xDEADL, 0, ProceduralConfig.DEFAULT);
		assertTrue(defaultFromExec.algorithm().isEmpty());
		assertFalse(defaultFromExec.format().contains(":A"));

		// Stage span up to 12 parses cleanly, oversized inputs are rejected safely
		RollCode highStages = RollCode.parse("#CAFEBABE:L0:C5:S4-12").orElseThrow();
		assertEquals(4, highStages.minStages().orElseThrow());
		assertEquals(12, highStages.maxStages().orElseThrow());
		assertEquals(12, ProceduralConfig.MAX_STAGES_LIMIT);
		assertTrue(RollCode.parse("#" + "A".repeat(300)).isEmpty());

		assertTrue(RollCode.parse("not-a-valid-seed").isEmpty());
	}

	@Test
	void seedDeciphererExplainsTimelineAndComparesLuck() {
		ProceduralCatalog.Snapshot catalog = sampleCatalog();
		RollCode code = RollCode.parse("#DEAD1234BEEF:L+60:C4").orElseThrow();
		SeedDecipherer.DecipheredReport report = SeedDecipherer.decipher(
				code, 0, ProceduralConfig.DEFAULT, catalog, "Unit Test Catalog"
		);

		assertTrue(report.plainText().contains(report.recipe().title()));
		assertTrue(report.plainText().contains("Generator: Procedural Chaos (Default)"));
		assertTrue(report.plainText().contains("How Luck Affects This Roll"));
		assertTrue(report.plainText().contains("What Happens"));
		assertTrue(report.plainText().contains("Right away:") || report.plainText().contains("After "));
		assertFalse(report.plainText().contains("add_multiplied_base"));
		assertFalse(report.plainText().contains("t+0t"));
		assertFalse(report.plainText().contains("trapped chests"));

		SeedDecipherer.DecipheredReport compared = SeedDecipherer.compareAcrossLuck(
				0xCAFEBABE1234L, ProceduralConfig.DEFAULT, catalog, "Unit Test Catalog"
		);
		assertTrue(compared.plainText().contains("Procedural Chaos (Default)"));
		assertTrue(compared.plainText().contains("[Unlucky (-80)]"));
		assertTrue(compared.plainText().contains("[Neutral (0)]"));
		assertTrue(compared.plainText().contains("[Lucky (+80)]"));
		assertFalse(compared.plainText().contains("trapped chests"));
	}

	@Test
	void customArchetypesTwistsAndThemeTemplatesWork() {
		String customArchetypeJson = """
				{
				  "display_name": "{primary_block_name} Crystal Shower",
				  "description": "Drops {chaos*3+4} enchanted {primary_item_name} from {title}",
				  "category": "items",
				  "griefing": false,
				  "min_luck": -100,
				  "max_luck": 100,
				  "min_chaos": 1,
				  "auto_inject_into": ["*"],
				  "auto_weight": 5000,
				  "effects": [
				    {
				      "type": "procedural_lucky_blocks:cursed_loot_drop",
				      "items": ["{primary_item}", "{secondary_item}"],
				      "count": "{chaos*3+4}",
				      "enchant_level": "{chaos}",
				      "custom_name": "{primary_block_name} Shard",
				      "lore": "Roll: {title}"
				    }
				  ]
				}
				""";
		String customTwistJson = """
				{
				  "display_name": "Golden Finale",
				  "description": "Sparks {chaos*2} rockets after {title}",
				  "timing": "post",
				  "griefing": false,
				  "min_chaos": 1,
				  "auto_inject_into": ["procedural_lucky_blocks:default"],
				  "auto_weight": 5000,
				  "effects": [
				    {
				      "type": "procedural_lucky_blocks:vanilla_spectacle",
				      "spectacle_mode": "firework_salute",
				      "count": "{chaos*2}",
				      "primary_color": "{primary_color}",
				      "secondary_color": "{secondary_color}",
				      "firework_shape": "{firework_shape}",
				      "display_item": "{primary_item}"
				    }
				  ]
				}
				""";

		CustomArchetype arch = CustomArchetype.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(customArchetypeJson))
				.getOrThrow(AssertionError::new);
		CustomTwist twist = CustomTwist.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(customTwistJson))
				.getOrThrow(AssertionError::new);

		Identifier archId = Identifier.fromNamespaceAndPath("custom_pack", "crystal_shower");
		Identifier twistId = Identifier.fromNamespaceAndPath("custom_pack", "golden_finale");
		CustomContentSnapshot customContent = new CustomContentSnapshot(
				Map.of(archId, arch),
				Map.of(twistId, twist)
		);

		ProceduralConfig cfg = new ProceduralConfig(
				3, 1, 1, List.of("items"), true, false, true, Optional.empty(), false,
				1.0, 100, true, "random", 0, true, ProceduralAlgorithm.DEFAULT_ID
		);
		ProceduralCatalog.Snapshot catalog = sampleCatalog();
		ProceduralRecipe recipe = ProceduralPlanner.plan(
				777777L, 40, cfg, catalog, ProceduralAlgorithm.DEFAULT, customContent
		);

		assertEquals(1, recipe.stages().size());
		assertTrue(recipe.stages().getFirst() instanceof ProceduralRecipe.CustomStage,
				"Expected high-weight auto-injected CustomArchetype to be chosen");
		ProceduralRecipe.CustomStage cs = (ProceduralRecipe.CustomStage) recipe.stages().getFirst();
		assertEquals(archId, cs.archetypeId());
		assertEquals(13, cs.resolvedEffects().getFirst().getAsJsonObject().get("count").getAsInt(),
				"Expected {chaos*3+4} at chaos=3 to resolve as JSON integer 13");
		assertEquals(recipe.title(), cs.resolvedEffects().getFirst().getAsJsonObject().get("lore").getAsString().substring("Roll: ".length()),
				"Expected {title} to resolve to final recipe title");
		assertTrue(cs.resolvedDescription().contains("Drops 13 enchanted") && cs.resolvedDescription().contains(recipe.title()));

		assertFalse(recipe.twists().isEmpty(), "Expected twist to roll at 100% twist chance");
		assertEquals(ProceduralRecipe.TwistType.CUSTOM_TWIST, recipe.twists().getFirst().type(),
				"Expected high-weight auto-injected CustomTwist to be chosen");
		ProceduralRecipe.CustomTwistData ct = recipe.twists().getFirst().customTwist().orElseThrow();
		assertEquals(6, ct.resolvedEffects().getFirst().getAsJsonObject().get("count").getAsInt(),
				"Expected {chaos*2} at chaos=3 to resolve as JSON integer 6");

		SeedDecipherer.DecipheredReport report = SeedDecipherer.decipher(
				RollCode.parse("#" + Long.toHexString(777777L) + ":L+40:C3:T100").orElseThrow(),
				0, cfg, catalog, "Unit Test Catalog",
				ProceduralAlgorithm::builtinById, customContent
		);
		assertTrue(report.plainText().contains(cs.displayName()));
		assertTrue(report.plainText().contains(ct.displayName()));
	}

	@Test
	void generatorSettingsJsonRoundTripAndApplyToConfigWork() {
		ProceduralGeneratorSettings defaults = new ProceduralGeneratorSettings();
		assertEquals(ProceduralAlgorithm.DEFAULT_ID, defaults.algorithmId());
		assertTrue(defaults.naturalGeneration, "Expected naturalGeneration to be enabled by default");
		assertFalse(defaults.showOverlayTitle, "Expected showOverlayTitle to be disabled by default");

		ProceduralGeneratorSettings legacyPartial = ProceduralGeneratorSettings.fromJson("{\"chaosLevel\":4}");
		assertEquals(4, legacyPartial.chaosLevel);
		assertTrue(legacyPartial.naturalGeneration, "Expected missing naturalGeneration field in JSON to default to true");
		assertFalse(legacyPartial.showOverlayTitle, "Expected missing showOverlayTitle field in JSON to default to false");

		ProceduralGeneratorSettings settings = new ProceduralGeneratorSettings();
		settings.algorithm = "my_pack:custom_gen";
		settings.chaosLevel = 5;
		settings.minStages = 4;
		settings.maxStages = 10;
		settings.luckInfluence = 1.5;
		settings.twistChancePercent = 85;
		settings.personalityBiasPercent = 90;
		settings.allowGriefing = false;
		settings.allowInteractiveChallenges = false;
		settings.naturalGeneration = false;
		settings.sendSeedToChat = false;
		settings.showOverlayTitle = true;
		settings.timingPattern = "countdown_drama";
		settings.fixedSeedOverride = "#BEEF42";
		settings.setCategoryEnabled("structures", false);

		ProceduralGeneratorSettings reloaded = ProceduralGeneratorSettings.fromJson(settings.toJson());
		assertEquals(Identifier.fromNamespaceAndPath("my_pack", "custom_gen"), reloaded.algorithmId());
		assertEquals(5, reloaded.chaosLevel);
		assertEquals(4, reloaded.minStages);
		assertEquals(10, reloaded.maxStages);
		assertEquals(1.5, reloaded.luckInfluence);
		assertEquals(85, reloaded.twistChancePercent);
		assertEquals(90, reloaded.personalityBiasPercent);
		assertFalse(reloaded.allowGriefing);
		assertFalse(reloaded.allowInteractiveChallenges);
		assertFalse(reloaded.naturalGeneration);
		assertFalse(reloaded.sendSeedToChat);
		assertTrue(reloaded.showOverlayTitle);
		assertEquals("countdown_drama", reloaded.timingPattern);
		assertFalse(reloaded.isCategoryEnabled("structures"));

		ProceduralConfig merged = reloaded.applyTo(ProceduralConfig.DEFAULT);
		assertEquals(Identifier.fromNamespaceAndPath("my_pack", "custom_gen"), merged.algorithmId());
		assertEquals(5, merged.chaosLevel());
		assertEquals(0xBEEF42L, merged.fixedSeed().orElseThrow());
		assertFalse(merged.allowGriefing());
		assertFalse(merged.allowInteractiveChallenges());
		assertEquals(90, merged.personalityBiasPercent());
		assertFalse(merged.categories().contains("structures"));

		ProceduralRecipe upTo12 = ProceduralPlanner.plan(777L, 0, merged, sampleCatalog());
		assertTrue(upTo12.stages().size() >= 4 && upTo12.stages().size() <= 10,
				"Expected stage count in 4..10, got " + upTo12.stages().size());
	}

	@Test
	void hyperChaosDatapackFilesDecodeAndPlanCleanly() throws Exception {
		Path cursor = Path.of("").toAbsolutePath();
		Path packRoot = null;
		for (int i = 0; i < 4 && cursor != null; i++) {
			Path candidate = cursor.resolve("datapacks/hyper_chaos");
			if (Files.isRegularFile(candidate.resolve("pack.mcmeta"))) {
				packRoot = candidate;
				break;
			}
			cursor = cursor.getParent();
		}
		assertTrue(packRoot != null, "Expected datapacks/hyper_chaos/pack.mcmeta to exist");

		JsonObject mcmeta = JsonParser.parseString(Files.readString(packRoot.resolve("pack.mcmeta"))).getAsJsonObject();
		JsonObject packObj = mcmeta.getAsJsonObject("pack");
		assertEquals(121, packObj.get("min_format").getAsInt());
		assertEquals(121, packObj.get("max_format").getAsInt());

		Path nsRoot = packRoot.resolve("data/hyper_chaos");
		try (Stream<Path> fnStream = Files.list(nsRoot.resolve("function"))) {
			List<Path> functions = fnStream.filter(p -> p.toString().endsWith(".mcfunction")).toList();
			assertEquals(3, functions.size(), "Expected 3 .mcfunction files in hyper_chaos");
		}

		Map<Identifier, ProceduralAlgorithm> generators = new LinkedHashMap<>();
		try (Stream<Path> genStream = Files.list(nsRoot.resolve("procedural_lucky_blocks/generator"))) {
			for (Path path : genStream.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
				String fileName = path.getFileName().toString();
				String name = fileName.substring(0, fileName.length() - ".json".length());
				JsonElement json = JsonParser.parseString(Files.readString(path));
				ProceduralAlgorithm alg = ProceduralAlgorithm.CODEC.parse(JsonOps.INSTANCE, json)
						.getOrThrow(msg -> new AssertionError("Failed decoding generator " + path + ": " + msg));
				generators.put(Identifier.fromNamespaceAndPath("hyper_chaos", name), alg);
			}
		}
		assertEquals(2, generators.size(), "Expected 2 hyper_chaos generator files");

		Map<Identifier, CustomArchetype> archetypes = new LinkedHashMap<>();
		try (Stream<Path> archStream = Files.list(nsRoot.resolve("procedural_lucky_blocks/archetype"))) {
			for (Path path : archStream.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
				String fileName = path.getFileName().toString();
				String name = fileName.substring(0, fileName.length() - ".json".length());
				JsonElement json = JsonParser.parseString(Files.readString(path));
				CustomArchetype arch = CustomArchetype.CODEC.parse(JsonOps.INSTANCE, json)
						.getOrThrow(msg -> new AssertionError("Failed decoding archetype " + path + ": " + msg));
				assertTrue(!arch.effects().isEmpty(), "Expected effects in " + path);
				archetypes.put(Identifier.fromNamespaceAndPath("hyper_chaos", name), arch);
			}
		}
		assertEquals(12, archetypes.size(), "Expected 12 hyper_chaos custom archetypes");

		Map<Identifier, CustomTwist> twists = new LinkedHashMap<>();
		try (Stream<Path> twistStream = Files.list(nsRoot.resolve("procedural_lucky_blocks/twist"))) {
			for (Path path : twistStream.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
				String fileName = path.getFileName().toString();
				String name = fileName.substring(0, fileName.length() - ".json".length());
				JsonElement json = JsonParser.parseString(Files.readString(path));
				CustomTwist twist = CustomTwist.CODEC.parse(JsonOps.INSTANCE, json)
						.getOrThrow(msg -> new AssertionError("Failed decoding twist " + path + ": " + msg));
				assertTrue(!twist.effects().isEmpty(), "Expected effects in " + path);
				twists.put(Identifier.fromNamespaceAndPath("hyper_chaos", name), twist);
			}
		}
		assertEquals(6, twists.size(), "Expected 6 hyper_chaos custom twists");

		CustomContentSnapshot customContent = new CustomContentSnapshot(archetypes, twists);
		ProceduralCatalog.Snapshot catalog = sampleCatalog();
		Identifier singularityId = Identifier.fromNamespaceAndPath("hyper_chaos", "singularity");
		Identifier pureCustomId = Identifier.fromNamespaceAndPath("hyper_chaos", "pure_custom");
		ProceduralAlgorithm singularity = generators.get(singularityId);
		ProceduralAlgorithm pureCustom = generators.get(pureCustomId);

		ProceduralConfig singularityCfg = new ProceduralConfig(
				5, 3, 6, List.of(), true, false, true, Optional.empty(), false,
				1.0, 100, true, "random", 70, true, singularityId
		);
		ProceduralConfig pureCustomCfg = new ProceduralConfig(
				5, 3, 5, List.of(), true, false, true, Optional.empty(), false,
				1.0, 100, true, "random", 70, true, pureCustomId
		);

		Set<Identifier> seenCustomArchInSingularity = new HashSet<>();
		Set<Identifier> seenCustomTwistInSingularity = new HashSet<>();
		int maxTwistsSeen = 0;
		boolean sawBuiltinInSingularity = false;

		Set<Identifier> seenCustomArchInPure = new HashSet<>();
		Set<Identifier> seenCustomTwistInPure = new HashSet<>();

		for (int i = 0; i < 250; i++) {
			long seed = 10_000L + i * 7919L;
			int luck = (i % 5 - 2) * 35;

			ProceduralRecipe singRecipe = ProceduralPlanner.plan(seed, luck, singularityCfg, catalog, singularity, customContent);
			assertEquals(singularityId, singRecipe.algorithmId());
			maxTwistsSeen = Math.max(maxTwistsSeen, singRecipe.twists().size());
			for (ProceduralRecipe.StageSpec stage : singRecipe.stages()) {
				if (stage instanceof ProceduralRecipe.CustomStage cs) {
					seenCustomArchInSingularity.add(cs.archetypeId());
				} else {
					sawBuiltinInSingularity = true;
				}
			}
			for (ProceduralRecipe.TwistSpec twist : singRecipe.twists()) {
				twist.customTwist().ifPresent(ct -> seenCustomTwistInSingularity.add(ct.twistId()));
			}

			ProceduralRecipe pureRecipe = ProceduralPlanner.plan(seed, luck, pureCustomCfg, catalog, pureCustom, customContent);
			assertEquals(pureCustomId, pureRecipe.algorithmId());
			assertFalse(pureRecipe.stages().isEmpty());
			for (ProceduralRecipe.StageSpec stage : pureRecipe.stages()) {
				assertTrue(stage instanceof ProceduralRecipe.CustomStage,
						"pure_custom must yield only CustomStage, got " + stage.getClass().getSimpleName());
				seenCustomArchInPure.add(((ProceduralRecipe.CustomStage) stage).archetypeId());
			}
			for (ProceduralRecipe.TwistSpec twist : pureRecipe.twists()) {
				assertEquals(ProceduralRecipe.TwistType.CUSTOM_TWIST, twist.type(),
						"pure_custom must yield only CUSTOM_TWIST");
				seenCustomTwistInPure.add(twist.customTwist().orElseThrow().twistId());
			}
		}

		assertEquals(archetypes.keySet(), seenCustomArchInSingularity, "Expected all 12 custom archetypes in singularity");
		assertEquals(twists.keySet(), seenCustomTwistInSingularity, "Expected all 6 custom twists in singularity");
		assertTrue(maxTwistsSeen >= 3, "Expected stacked 3-4 twists in singularity, max seen=" + maxTwistsSeen);
		assertTrue(sawBuiltinInSingularity, "Expected singularity to mix built-in and custom archetypes");

		assertEquals(archetypes.keySet(), seenCustomArchInPure, "Expected all 12 custom archetypes in pure_custom");
		assertEquals(twists.keySet(), seenCustomTwistInPure, "Expected all 6 custom twists in pure_custom");

		// Verify auto_inject_into into built-in default generator
		ProceduralConfig defaultCfg = new ProceduralConfig(
				5, 4, 6, List.of(), true, false, true, Optional.empty(), false,
				1.0, 100, true, "random", 0, true, ProceduralAlgorithm.DEFAULT_ID
		);
		boolean autoInjectedArchSeen = false;
		boolean autoInjectedTwistSeen = false;
		for (int i = 0; i < 80; i++) {
			ProceduralRecipe r = ProceduralPlanner.plan(50_000L + i * 101L, 0, defaultCfg, catalog, ProceduralAlgorithm.DEFAULT, customContent);
			for (ProceduralRecipe.StageSpec stage : r.stages()) {
				if (stage instanceof ProceduralRecipe.CustomStage cs && "hyper_chaos".equals(cs.archetypeId().getNamespace())) {
					autoInjectedArchSeen = true;
				}
			}
			for (ProceduralRecipe.TwistSpec twist : r.twists()) {
				if (twist.customTwist().isPresent() && "hyper_chaos".equals(twist.customTwist().get().twistId().getNamespace())) {
					autoInjectedTwistSeen = true;
				}
			}
		}
		assertTrue(autoInjectedArchSeen, "Expected hyper_chaos archetypes to auto-inject into default generator");
		assertTrue(autoInjectedTwistSeen, "Expected hyper_chaos twists to auto-inject into default generator");

		// Verify SeedDecipherer resolves all custom placeholders cleanly
		SeedDecipherer.DecipheredReport report = SeedDecipherer.decipher(
				RollCode.parse("#CAFEBABE1234:L+30:C5:T100:Ahyper_chaos@pure_custom").orElseThrow(),
				0,
				pureCustomCfg,
				catalog,
				"Unit Test Catalog",
				id -> generators.getOrDefault(id, ProceduralAlgorithm.builtinById(id)),
				customContent
		);
		String plain = report.plainText();
		assertTrue(plain.contains("Generator: Hyper Chaos: Custom Showcase"));
		assertFalse(plain.contains("{primary_"), "Unresolved placeholder in decipherer output:\n" + plain);
		assertFalse(plain.contains("{chaos"), "Unresolved chaos placeholder in decipherer output:\n" + plain);
		assertFalse(plain.contains("{title}"), "Unresolved title placeholder in decipherer output:\n" + plain);
	}

	@Test
	void bundledRecipesAreDataDrivenAndRoundTrip() throws Exception {
		try (InputStream blockStream = ProceduralEngineTest.class.getClassLoader()
				.getResourceAsStream("data/procedural_lucky_blocks/recipe/chaos_lucky_block.json")) {
			assertTrue(blockStream != null, "Missing bundled block crafting recipe");
			JsonObject blockJson = JsonParser.parseReader(new InputStreamReader(blockStream, StandardCharsets.UTF_8)).getAsJsonObject();
			assertEquals("minecraft:crafting_shaped", blockJson.get("type").getAsString());
			assertEquals("procedural_lucky_blocks:chaos_lucky_block", blockJson.getAsJsonObject("result").get("id").getAsString());
		}

		LuckInfusionData bundledInfusion;
		try (InputStream infStream = ProceduralEngineTest.class.getClassLoader()
				.getResourceAsStream("data/procedural_lucky_blocks/recipe/chaos_lucky_block_luck_infusion.json")) {
			assertTrue(infStream != null, "Missing bundled luck infusion recipe");
			JsonElement infJson = JsonParser.parseReader(new InputStreamReader(infStream, StandardCharsets.UTF_8));
			bundledInfusion = LuckInfusionData.MAP_CODEC.codec().parse(JsonOps.INSTANCE, infJson)
					.getOrThrow(AssertionError::new);
		}
		assertEquals(ProceduralLuckyBlocks.id("chaos_lucky_block"), bundledInfusion.baseItem());
		assertEquals(-100, bundledInfusion.minLuck());
		assertEquals(100, bundledInfusion.maxLuck());
		assertEquals(28, bundledInfusion.itemLuckValues().size());
		assertEquals(20, bundledInfusion.itemLuckValues().get(id("diamond")));
		assertEquals(-40, bundledInfusion.itemLuckValues().get(id("wither_rose")));
		assertTrue(bundledInfusion.tagLuckValues().isEmpty());

		JsonElement reencoded = LuckInfusionData.MAP_CODEC.codec().encodeStart(JsonOps.INSTANCE, bundledInfusion)
				.getOrThrow(AssertionError::new);
		LuckInfusionData roundTripped = LuckInfusionData.MAP_CODEC.codec().parse(JsonOps.INSTANCE, reencoded)
				.getOrThrow(AssertionError::new);
		assertEquals(bundledInfusion, roundTripped);

		String customInfusionJson = """
				{
				  "type": "procedural_lucky_blocks:luck_infusion",
				  "base_item": "procedural_lucky_blocks:chaos_lucky_block",
				  "min_luck": -50,
				  "max_luck": 50,
				  "item_luck": {},
				  "tag_luck": {
				    "#minecraft:planks": 12,
				    "minecraft:logs": -8
				  }
				}
				""";
		LuckInfusionData customInfusion = LuckInfusionData.MAP_CODEC.codec()
				.parse(JsonOps.INSTANCE, JsonParser.parseString(customInfusionJson))
				.getOrThrow(AssertionError::new);
		assertTrue(customInfusion.itemLuckValues().isEmpty(), "Expected zero hidden hardcoded items when item_luck is empty");
		assertEquals(-50, customInfusion.minLuck());
		assertEquals(50, customInfusion.maxLuck());
		assertEquals(12, customInfusion.tagLuckValues().get(ItemTags.PLANKS));
		assertEquals(-8, customInfusion.tagLuckValues().get(ItemTags.LOGS));
	}

	@Test
	void bundledWorldgenFilesAreDataDrivenAndRoundTrip() throws Exception {
		NaturalChaosBlockConfig config;
		try (InputStream featStream = ProceduralEngineTest.class.getClassLoader()
				.getResourceAsStream("data/procedural_lucky_blocks/worldgen/feature/natural_chaos_lucky_block.json")) {
			assertTrue(featStream != null, "Missing bundled worldgen feature JSON");
			JsonObject featJson = JsonParser.parseReader(new InputStreamReader(featStream, StandardCharsets.UTF_8)).getAsJsonObject();
			assertEquals("procedural_lucky_blocks:natural_chaos_lucky_block", featJson.get("type").getAsString());
			config = NaturalChaosBlockConfig.MAP_CODEC.codec().parse(JsonOps.INSTANCE, featJson)
					.getOrThrow(AssertionError::new);
		}
		assertEquals(0.30, config.shrineChance(), 1e-6);
		assertEquals(-35, config.minLuck());
		assertEquals(35, config.maxLuck());
		assertEquals(0.60, config.neutralLuckChance(), 1e-6);
		assertEquals(4, config.shrineStyles().size());

		JsonElement reencoded = NaturalChaosBlockConfig.MAP_CODEC.codec().encodeStart(JsonOps.INSTANCE, config)
				.getOrThrow(AssertionError::new);
		NaturalChaosBlockConfig roundTripped = NaturalChaosBlockConfig.MAP_CODEC.codec().parse(JsonOps.INSTANCE, reencoded)
				.getOrThrow(AssertionError::new);
		assertEquals(config, roundTripped);

		try (InputStream placedStream = ProceduralEngineTest.class.getClassLoader()
				.getResourceAsStream("data/procedural_lucky_blocks/worldgen/placed_feature/natural_chaos_lucky_block.json")) {
			assertTrue(placedStream != null, "Missing bundled placed_feature JSON");
			JsonObject placedJson = JsonParser.parseReader(new InputStreamReader(placedStream, StandardCharsets.UTF_8)).getAsJsonObject();
			assertEquals("procedural_lucky_blocks:natural_chaos_lucky_block", placedJson.get("feature").getAsString());
			assertTrue(placedJson.getAsJsonArray("placement").size() >= 3);
			assertEquals("minecraft:rarity_filter",
					placedJson.getAsJsonArray("placement").get(0).getAsJsonObject().get("type").getAsString());
		}

		try (InputStream modStream = ProceduralEngineTest.class.getClassLoader()
				.getResourceAsStream("data/procedural_lucky_blocks/fabric/biome_modifier/add_natural_chaos_lucky_block.json")) {
			assertTrue(modStream != null, "Missing bundled fabric biome modifier JSON");
			JsonObject modJson = JsonParser.parseReader(new InputStreamReader(modStream, StandardCharsets.UTF_8)).getAsJsonObject();
			assertEquals("fabric:add_features", modJson.get("type").getAsString());
			assertEquals("#minecraft:is_overworld", modJson.get("biomes").getAsString());
			assertEquals("procedural_lucky_blocks:natural_chaos_lucky_block", modJson.get("features").getAsString());
			assertEquals("surface_structures", modJson.get("step").getAsString());
		}
	}
}
