package com.proceduralluckyblocks.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.block.ChaosLuckyBlock;
import com.proceduralluckyblocks.block.ChaosLuckyBlockEntity;
import com.proceduralluckyblocks.block.ModChaosBlocks;
import com.proceduralluckyblocks.component.ModChaosComponents;
import com.proceduralluckyblocks.data.ChaosBlockData;
import com.proceduralluckyblocks.effect.BlockFountainEffect;
import com.proceduralluckyblocks.effect.BlockTransmuteEffect;
import com.proceduralluckyblocks.effect.ChainReactionEffect;
import com.proceduralluckyblocks.effect.ComponentRelicEffect;
import com.proceduralluckyblocks.effect.CursedLootDropEffect;
import com.proceduralluckyblocks.effect.CustomTraderEffect;
import com.proceduralluckyblocks.effect.EntityMutatorEffect;
import com.proceduralluckyblocks.effect.GravityWellEffect;
import com.proceduralluckyblocks.effect.InventoryTrickEffect;
import com.proceduralluckyblocks.effect.LingeringZoneEffect;
import com.proceduralluckyblocks.effect.LuckyRouletteEffect;
import com.proceduralluckyblocks.effect.MimicContainerEffect;
import com.proceduralluckyblocks.effect.MobSwarmEffect;
import com.proceduralluckyblocks.effect.MobTotemEffect;
import com.proceduralluckyblocks.effect.PositionSwapEffect;
import com.proceduralluckyblocks.effect.ProceduralAnchor;
import com.proceduralluckyblocks.effect.ProceduralContext;
import com.proceduralluckyblocks.effect.ProceduralEffect;
import com.proceduralluckyblocks.effect.ProceduralExecutor;
import com.proceduralluckyblocks.effect.ProceduralStructureEffect;
import com.proceduralluckyblocks.effect.ProjectileBarrageEffect;
import com.proceduralluckyblocks.effect.ReactiveTrapEffect;
import com.proceduralluckyblocks.effect.RedstoneContraptionEffect;
import com.proceduralluckyblocks.effect.TemporaryAttributeEffect;
import com.proceduralluckyblocks.effect.TimedChallengeEffect;
import com.proceduralluckyblocks.effect.VanillaSpectacleEffect;
import com.proceduralluckyblocks.effect.VanillaStashEffect;
import com.proceduralluckyblocks.effect.WorldAnomalyEffect;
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
import com.proceduralluckyblocks.engine.RollHistory;
import com.proceduralluckyblocks.engine.SeedDecipherer;
import com.proceduralluckyblocks.engine.ThemeTemplateResolver;
import com.proceduralluckyblocks.item.ChaosLuckyBlockItem;
import com.proceduralluckyblocks.recipe.LuckInfusionRecipe;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import com.proceduralluckyblocks.worldgen.ModChaosWorldgen;
import com.proceduralluckyblocks.worldgen.NaturalChaosBlockConfig;
import com.proceduralluckyblocks.worldgen.NaturalChaosBlockFeature;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;

public class ProceduralLuckyBlocksGameTests {
	@GameTest
	public void standaloneModLoadsGeneratorsEffectsAndCustomRegistries(GameTestHelper helper) {
		HolderLookup.Provider registries = helper.getLevel().getServer().reloadableRegistries().lookup();
		HolderLookup.RegistryLookup<ProceduralAlgorithm> generators = registries.lookupOrThrow(ModChaosRegistries.GENERATOR_KEY);
		Identifier testCustomId = Identifier.fromNamespaceAndPath("procedural_lucky_blocks_test", "test_custom");

		helper.assertTrue(generators.get(ResourceKey.create(ModChaosRegistries.GENERATOR_KEY, ProceduralAlgorithm.DEFAULT_ID)).isPresent(),
				"Expected built-in default generator to load standalone");
		helper.assertTrue(generators.get(ResourceKey.create(ModChaosRegistries.GENERATOR_KEY, testCustomId)).isPresent(),
				"Expected test_custom datapack generator to load in gametest");
		helper.assertTrue(ModChaosRegistries.EFFECT_TYPE.size() >= 33,
				"Expected at least 33 built-in procedural effect types, found " + ModChaosRegistries.EFFECT_TYPE.size());

		CustomContentSnapshot customSnapshot = ModChaosRegistries.snapshotCustomContent(helper.getLevel().getServer());
		Identifier testArchId = Identifier.fromNamespaceAndPath("procedural_lucky_blocks_test", "crystal_burst");
		Identifier testTwistId = Identifier.fromNamespaceAndPath("procedural_lucky_blocks_test", "golden_salute");
		helper.assertTrue(customSnapshot.archetypes().containsKey(testArchId),
				"Expected custom archetype datapack entry to load: " + testArchId);
		helper.assertTrue(customSnapshot.twists().containsKey(testTwistId),
				"Expected custom twist datapack entry to load: " + testTwistId);

		// Build a custom algorithm referencing both custom datapack entries and execute it live
		ProceduralAlgorithm customAlgo = new ProceduralAlgorithm(
				"GameTest Custom",
				"Uses custom archetype & twist",
				ProceduralAlgorithm.RngRules.CLASSIC,
				ProceduralAlgorithm.LuckRules.CLASSIC,
				ProceduralAlgorithm.SelectionRules.CLASSIC,
				List.of(new ProceduralAlgorithm.WeightedId("unified", 1)),
				List.of("point"),
				List.of("instant"),
				new ProceduralAlgorithm.StageRules(
						6, 0.0, false,
						List.of(new ProceduralAlgorithm.ArchetypeEntry(testArchId.toString(), 1, false, false, false, false)),
						List.of("cursed_loot"),
						ProceduralAlgorithm.DEFAULT_ATTRIBUTES,
						ProceduralAlgorithm.StageTuning.CLASSIC
				),
				new ProceduralAlgorithm.TwistRules(
						1, 4, 0.5, 0, 1, "swirl_finale", false,
						List.of(new ProceduralAlgorithm.TwistEntry(testTwistId.toString(), 1, false, false))
				),
				ProceduralAlgorithm.TitleRules.DEFAULT
		);
		BlockPos absOrigin = helper.absolutePos(new BlockPos(4, 2, 4));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(absOrigin.getX() + 0.5, absOrigin.getY() + 0.5, absOrigin.getZ() + 0.5);

		ProceduralConfig cfg = new ProceduralConfig(
				3, 1, 1, List.of(), false, false, false, Optional.of(0x424242L), false,
				1.0, 100, true, "instant", 0, true, ProceduralAlgorithm.DEFAULT_ID
		);
		ProceduralCatalog.Snapshot catalog = ProceduralCatalog.forLevel(helper.getLevel());
		ProceduralRecipe recipe = ProceduralPlanner.plan(0x424242L, 25, cfg, catalog, customAlgo, customSnapshot);
		helper.assertTrue(!recipe.stages().isEmpty() && recipe.stages().getFirst() instanceof ProceduralRecipe.CustomStage,
				"Expected planned stage to be CustomStage");
		helper.assertTrue(!recipe.twists().isEmpty() && recipe.twists().getFirst().type() == ProceduralRecipe.TwistType.CUSTOM_TWIST,
				"Expected planned twist to be CUSTOM_TWIST");

		ProceduralContext ctx = new ProceduralContext(
				helper.getLevel(), absOrigin, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), 25, 0
		);
		ProceduralExecutor.execute(recipe, ctx, absOrigin, cfg);
		helper.assertTrue(!helper.getEntities(EntityTypes.ITEM, new BlockPos(4, 2, 4), 6.0).isEmpty(),
				"Expected custom datapack archetype to drop themed items");
		helper.assertTrue(!helper.getEntities(EntityTypes.AREA_EFFECT_CLOUD, new BlockPos(4, 2, 4), 4.0).isEmpty(),
				"Expected pre-stage custom datapack twist to spawn lingering cloud");
		helper.succeed();
	}

	@GameTest
	public void liveCatalogDiscoversVanillaRegistriesSafely(GameTestHelper helper) {
		ProceduralCatalog.Snapshot snapshot = ProceduralCatalog.forLevel(helper.getLevel());

		helper.assertTrue(snapshot.solidBlocks().size() >= 100, "Expected >= 100 solid blocks, got " + snapshot.solidBlocks().size());
		helper.assertTrue(snapshot.allItems().size() >= 100, "Expected >= 100 safe items, got " + snapshot.allItems().size());
		helper.assertTrue(snapshot.friendlyEntities().size() + snapshot.hostileEntities().size() >= 30,
				"Expected >= 30 summonable entities");
		helper.assertTrue(snapshot.structureTemplates().size() >= 100,
				"Expected >= 100 vanilla structure templates, got " + snapshot.structureTemplates().size());
		helper.assertTrue(snapshot.beneficialEffects().size() >= 10, "Expected beneficial effects");
		helper.assertTrue(snapshot.enchantments().size() >= 15, "Expected enchantments");
		helper.assertTrue(snapshot.simpleParticles().size() >= 20, "Expected simple particles");
		helper.assertTrue(snapshot.sounds().size() >= 50, "Expected suitable sound events");

		helper.assertFalse(snapshot.solidBlocks().contains(Identifier.withDefaultNamespace("bedrock")), "bedrock must be excluded");
		helper.assertFalse(snapshot.solidBlocks().contains(Identifier.withDefaultNamespace("command_block")), "command_block must be excluded");
		helper.assertFalse(snapshot.allItems().contains(Identifier.withDefaultNamespace("debug_stick")), "debug_stick must be excluded");
		helper.assertFalse(snapshot.hostileEntities().contains(Identifier.withDefaultNamespace("ender_dragon")), "ender_dragon must be excluded");
		helper.assertFalse(snapshot.friendlyEntities().contains(Identifier.withDefaultNamespace("ender_dragon")), "ender_dragon must be excluded");
		helper.assertTrue(snapshot.signatureBlocks().size() >= 25, "Expected >= 25 signature blocks");
		helper.assertTrue(snapshot.signatureItems().size() >= 25, "Expected >= 25 signature items");
		for (String nonMob : List.of("arrow", "trident", "jungle_chest_boat", "oak_boat")) {
			Identifier id = Identifier.withDefaultNamespace(nonMob);
			helper.assertFalse(snapshot.friendlyEntities().contains(id), nonMob + " must not leak into friendlyEntities");
			helper.assertFalse(snapshot.hostileEntities().contains(id), nonMob + " must not leak into hostileEntities");
		}

		helper.succeed();
	}

	@GameTest
	public void chaosLuckyBlockSilkTouchRedstoneAndBreakTriggerWork(GameTestHelper helper) {
		ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		RollHistory.clear();

		BlockPos silkRel = new BlockPos(2, 2, 2);
		BlockPos silkAbs = helper.absolutePos(silkRel);
		ChaosBlockData customData = ChaosBlockData.ofLuck(55);

		helper.setBlock(silkRel, ModChaosBlocks.CHAOS_LUCKY_BLOCK);
		ChaosLuckyBlockEntity silkEntity = helper.getBlockEntity(silkRel, ChaosLuckyBlockEntity.class);
		silkEntity.setChaosData(customData);

		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		Holder<Enchantment> silkTouch = helper.getLevel().registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.SILK_TOUCH);
		pickaxe.enchant(silkTouch, 1);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.MAINHAND, pickaxe);
		player.setPos(silkAbs.getX() + 0.5, silkAbs.getY() + 1.0, silkAbs.getZ() + 0.5);

		helper.assertTrue(player.gameMode.destroyBlock(silkAbs), "Expected silk touch break on Chaos Lucky Block");
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, silkRel, 4.0);
		boolean preserved = drops.stream().anyMatch(e ->
				e.getItem().is(ModChaosBlocks.CHAOS_LUCKY_BLOCK.asItem())
						&& customData.equals(e.getItem().get(ModChaosComponents.CHAOS_DATA))
		);
		helper.assertTrue(preserved, "Expected Silk Touch drop to preserve Chaos Lucky Block ChaosBlockData");

		// Break without Silk Touch triggers standalone ChaosLuckyBlock directly
		BlockPos breakRel = new BlockPos(5, 2, 5);
		BlockPos breakAbs = helper.absolutePos(breakRel);
		helper.setBlock(breakRel, ModChaosBlocks.CHAOS_LUCKY_BLOCK);
		helper.getBlockEntity(breakRel, ChaosLuckyBlockEntity.class).setChaosData(ChaosBlockData.ofLuck(30));
		player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
		player.setPos(breakAbs.getX() + 0.5, breakAbs.getY() + 1.0, breakAbs.getZ() + 0.5);
		helper.assertTrue(player.gameMode.destroyBlock(breakAbs), "Expected regular survival break on Chaos Lucky Block");
		helper.assertTrue(!RollHistory.recent().isEmpty(), "Expected breaking ChaosLuckyBlock to trigger & record a procedural roll");

		// Redstone signal triggers ChaosLuckyBlock cleanly
		int historyBefore = RollHistory.recent().size();
		BlockPos rsTargetRel = new BlockPos(2, 2, 6);
		helper.setBlock(rsTargetRel, ModChaosBlocks.CHAOS_LUCKY_BLOCK);
		helper.setBlock(rsTargetRel.east(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockNotPresent(ModChaosBlocks.CHAOS_LUCKY_BLOCK, rsTargetRel);
		helper.assertTrue(RollHistory.recent().size() >= historyBefore + 1, "Expected Redstone trigger to execute ChaosLuckyBlock");
		helper.succeed();
	}

	@GameTest
	public void proceduralChaosRunsDiverseSeedsWithoutError(GameTestHelper helper) {
		BlockPos rel = new BlockPos(4, 2, 4);
		BlockPos abs = helper.absolutePos(rel);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);

		ProceduralCatalog.Snapshot catalog = ProceduralCatalog.forLevel(helper.getLevel());
		int[] lucks = {-100, -40, 0, 40, 100};
		for (int i = 0; i < 25; i++) {
			int chaos = 1 + (i % 5);
			int luck = lucks[i % lucks.length];
			long seed = 9001L + i * 1337L;
			ProceduralConfig cfg = new ProceduralConfig(chaos, 1, 4, List.of(), false, false, false, Optional.of(seed), false);
			ProceduralRecipe recipe = ProceduralPlanner.plan(seed, luck, cfg, catalog, ProceduralAlgorithm.DEFAULT);
			ProceduralContext ctx = new ProceduralContext(
					helper.getLevel(), abs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
					helper.getLevel().getRandom(), luck, 0
			);
			ProceduralExecutor.execute(recipe, ctx, abs, cfg);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void standaloneUnpredictableEffectsWork(GameTestHelper helper) {
		BlockPos originRel = new BlockPos(4, 2, 4);
		BlockPos originAbs = helper.absolutePos(originRel);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(originAbs.getX() + 0.5, originAbs.getY() + 0.5, originAbs.getZ() + 0.5);
		ProceduralContext ctx = new ProceduralContext(
				helper.getLevel(), originAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), 25, 0
		);

		// 1. InventoryTrickEffect hotbar shuffle preserves every item without loss
		List<Item> hotbarItems = List.of(
				Items.APPLE, Items.BREAD, Items.CARROT, Items.COOKIE, Items.MELON_SLICE,
				Items.PUMPKIN_PIE, Items.GOLDEN_CARROT, Items.BAKED_POTATO, Items.BEETROOT
		);
		for (int i = 0; i < 9; i++) {
			player.getInventory().setItem(i, new ItemStack(hotbarItems.get(i)));
		}
		new InventoryTrickEffect("shuffle_hotbar", Optional.empty(), 1, ProceduralAnchor.PLAYER, BlockPos.ZERO).execute(ctx);
		Set<Item> afterShuffle = new HashSet<>();
		for (int i = 0; i < 9; i++) {
			afterShuffle.add(player.getInventory().getItem(i).getItem());
		}
		helper.assertTrue(afterShuffle.equals(Set.copyOf(hotbarItems)), "Expected hotbar shuffle to preserve all 9 distinct items");

		// 2. BlockTransmuteEffect replaces stone with diamond_block while preserving bedrock
		BlockPos stoneRel = new BlockPos(3, 1, 3);
		BlockPos bedrockRel = new BlockPos(4, 1, 3);
		helper.setBlock(stoneRel, Blocks.STONE);
		helper.setBlock(bedrockRel, Blocks.BEDROCK);
		new BlockTransmuteEffect(List.of(Blocks.DIAMOND_BLOCK), "floor", 2, false, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		helper.assertBlockPresent(Blocks.DIAMOND_BLOCK, stoneRel);
		helper.assertBlockPresent(Blocks.BEDROCK, bedrockRel);

		// 3. MobTotemEffect spawns riding stack with NO floating custom nametags
		new MobTotemEffect(
				List.of(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("pig")), EntityTypes.ZOMBIE),
				1.2F, true, true, Optional.of(Items.GOLDEN_HELMET), Optional.empty(), Optional.of(MobEffects.SPEED),
				Optional.of("Totem Boss"), ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);
		List<Zombie> zombies = helper.getEntities(EntityTypes.ZOMBIE, originRel, 4.0);
		helper.assertTrue(zombies.stream().anyMatch(Zombie::isPassenger), "Expected MobTotem upper mob to ride lower mob");
		for (Zombie z : zombies) {
			helper.assertTrue(z.getCustomName() == null && !z.isCustomNameVisible(),
					"Expected MobTotem upper mob to have no floating custom nametag");
			Entity vehicle = z.getVehicle();
			helper.assertTrue(vehicle != null && vehicle.getCustomName() == null && !vehicle.isCustomNameVisible(),
					"Expected MobTotem base mob to have no floating custom nametag");
		}

		// 4. ProceduralStructureEffect places parametric shrine & template
		BlockPos shrineRel = new BlockPos(7, 2, 4);
		ProceduralContext shrineCtx = ctx.withPos(helper.absolutePos(shrineRel));
		new ProceduralStructureEffect("parametric", Optional.empty(), "pillar", List.of(Blocks.EMERALD_BLOCK, Blocks.QUARTZ_BLOCK), 2, 1.0F, false, ProceduralAnchor.BLOCK, BlockPos.ZERO)
				.execute(shrineCtx);
		helper.assertBlockPresent(Blocks.EMERALD_BLOCK, shrineRel);

		// 5. CursedLootDropEffect, BlockFountainEffect, LingeringZoneEffect, GravityWellEffect, ChainReactionEffect
		new CursedLootDropEffect(List.of(Items.DIAMOND), Optional.empty(), 2, 2, true, Optional.of("Wild Gem"), Optional.of("Chaos"), "ring", ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		helper.assertTrue(helper.getEntities(EntityTypes.ITEM, originRel, 5.0).stream().anyMatch(i -> i.getItem().is(Items.DIAMOND)), "Expected CursedLootDrop item");

		new BlockFountainEffect(List.of(Blocks.GOLD_BLOCK), 3, "ring", 0.5, false, false, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		helper.assertTrue(!helper.getEntities(EntityTypes.FALLING_BLOCK, originRel, 6.0).isEmpty(), "Expected FallingBlockEntity from BlockFountain");

		new LingeringZoneEffect(List.of(MobEffects.SPEED), 1, 2.5F, 40, 0, ParticleTypes.HAPPY_VILLAGER, "point", ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		List<AreaEffectCloud> clouds = helper.getEntities(EntityTypes.AREA_EFFECT_CLOUD, originRel, 4.0);
		helper.assertTrue(!clouds.isEmpty(), "Expected AreaEffectCloud from LingeringZone");

		new GravityWellEffect("anti_gravity", 5.0, 0.12, 10, ParticleTypes.PORTAL, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		new ChainReactionEffect("particles_and_sound", 2, 4, 1.5, Optional.of(Blocks.SAND), ParticleTypes.END_ROD,
				BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_CHIME), ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);

		// 6. TemporaryAttributeEffect applies and reverts after expiry ticks
		Identifier scaleModId = ProceduralLuckyBlocks.id("temp_attr/scale");
		new TemporaryAttributeEffect("scale", 0.5, "add_multiplied_base", 6, "player", 8.0, ProceduralAnchor.PLAYER, BlockPos.ZERO).execute(ctx);
		AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
		helper.assertTrue(scaleAttr != null && scaleAttr.hasModifier(scaleModId), "Expected TemporaryAttributeEffect to apply scale modifier");

		helper.runAfterDelay(8, () -> {
			AttributeInstance after = player.getAttribute(Attributes.SCALE);
			helper.assertTrue(after != null && !after.hasModifier(scaleModId), "Expected TemporaryAttributeEffect to revert scale modifier after duration");
			helper.succeed();
		});
	}

	@GameTest
	public void seededChaosBlockPreservesSeedAndMatchesDecipherer(GameTestHelper helper) {
		ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		RollHistory.clear();

		String rollCodeString = "#CAFEBABE1234:L+40:C3:G0";
		BlockPos silkRel = new BlockPos(2, 2, 2);
		BlockPos silkAbs = helper.absolutePos(silkRel);
		helper.setBlock(silkRel, ModChaosBlocks.CHAOS_LUCKY_BLOCK);
		ChaosLuckyBlockEntity silkEntity = helper.getBlockEntity(silkRel, ChaosLuckyBlockEntity.class);
		silkEntity.setChaosData(ChaosBlockData.ofLuck(40));
		silkEntity.setChaosSeed(rollCodeString);

		ItemStack silkPick = new ItemStack(Items.DIAMOND_PICKAXE);
		Holder<Enchantment> silkTouch = helper.getLevel().registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.SILK_TOUCH);
		silkPick.enchant(silkTouch, 1);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.MAINHAND, silkPick);
		player.setPos(silkAbs.getX() + 0.5, silkAbs.getY() + 1.0, silkAbs.getZ() + 0.5);

		helper.assertTrue(player.gameMode.destroyBlock(silkAbs), "Expected Silk Touch break on seeded Chaos block");
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, silkRel, 4.0);
		boolean preservedSeed = drops.stream().anyMatch(item ->
				rollCodeString.equals(item.getItem().get(ModChaosComponents.CHAOS_SEED))
		);
		helper.assertTrue(preservedSeed, "Expected Silk Touch drop to preserve chaos_seed component");

		// Break a second seeded Chaos block without Silk Touch and verify RollHistory & SeedDecipherer match
		BlockPos breakRel = new BlockPos(5, 2, 5);
		BlockPos breakAbs = helper.absolutePos(breakRel);
		helper.setBlock(breakRel, ModChaosBlocks.CHAOS_LUCKY_BLOCK);
		ChaosLuckyBlockEntity breakEntity = helper.getBlockEntity(breakRel, ChaosLuckyBlockEntity.class);
		breakEntity.setChaosData(ChaosBlockData.DEFAULT);
		breakEntity.setChaosSeed(rollCodeString);

		player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
		player.setPos(breakAbs.getX() + 0.5, breakAbs.getY() + 1.0, breakAbs.getZ() + 0.5);
		helper.assertTrue(player.gameMode.destroyBlock(breakAbs), "Expected survival break on seeded Chaos block");

		List<RollHistory.Entry> recent = RollHistory.recent();
		helper.assertTrue(!recent.isEmpty(), "Expected seeded Chaos block opening to record in RollHistory");
		RollHistory.Entry latest = recent.getFirst();
		helper.assertTrue(latest.code().seed() == 0xCAFEBABE1234L, "Expected exact seed 0xCAFEBABE1234 to execute");
		helper.assertTrue(latest.code().luck().orElse(0) == 40, "Expected roll code luck +40 to execute");

		ProceduralCatalog.Snapshot liveCatalog = ProceduralCatalog.forLevel(helper.getLevel());
		SeedDecipherer.DecipheredReport deciphered = SeedDecipherer.decipher(
				RollCode.parse(rollCodeString).orElseThrow(),
				0,
				ProceduralGeneratorSettings.get().toStandaloneConfig(),
				liveCatalog,
				"GameTest Live",
				ProceduralAlgorithm::builtinById,
				ModChaosRegistries.snapshotCustomContent(helper.getLevel().getServer())
		);
		helper.assertTrue(latest.title().equals(deciphered.recipe().title()),
				"Expected SeedDecipherer title to match executed Chaos Lucky Block title");
		helper.assertTrue(ProceduralExecutor.buildClickableSeedMessage(latest.code(), deciphered.recipe()).getString().contains(latest.formattedCode()),
				"Expected clickable chat message to include formatted roll code");
		helper.succeed();
	}

	@GameTest
	public void brigadierCommandsAcceptHashAndColonRollCodes(GameTestHelper helper) throws Exception {
		ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var source = helper.getLevel().getServer().createCommandSourceStack()
				.withEntity(player)
				.withPosition(player.position());
		var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();

		int customCmd = dispatcher.execute("procedurallucky custom", source);
		helper.assertTrue(customCmd >= 33, "Expected /procedurallucky custom to report built-in effects and custom entries");

		int decipher1 = dispatcher.execute("procedurallucky decipher #CAFEBABE1234:L0:C3:T55", source);
		helper.assertTrue(decipher1 > 0, "Expected decipher with #... RollCode to succeed");

		int decipher2 = dispatcher.execute("procedurallucky decipher #CAFEBABE1234 40 4", source);
		helper.assertTrue(decipher2 > 0, "Expected decipher with trailing luck & chaos args to succeed");

		int compareResult = dispatcher.execute("procedurallucky compare #CAFEBABE1234:L0:C3:T55", source);
		helper.assertTrue(compareResult > 0, "Expected compare with #... RollCode to succeed");

		int giveSeededResult = dispatcher.execute("procedurallucky give_seeded @s #CAFEBABE1234:L+40:C3:T55 2", source);
		helper.assertTrue(giveSeededResult > 0, "Expected give_seeded with #... RollCode to succeed");

		boolean foundSeeded = false;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(ModChaosBlocks.CHAOS_LUCKY_BLOCK.asItem()) && stack.getCount() == 2) {
				String storedSeed = stack.get(ModChaosComponents.CHAOS_SEED);
				ChaosBlockData data = stack.get(ModChaosComponents.CHAOS_DATA);
				if ("#CAFEBABE1234:L+40:C3:T55".equals(storedSeed) && data != null && data.luck() == 40) {
					foundSeeded = true;
					break;
				}
			}
		}
		helper.assertTrue(foundSeeded, "Expected give_seeded to place 2 seeded Chaos Lucky Blocks with luck +40 in inventory");

		int giveResult = dispatcher.execute("procedurallucky give @s 25 1 #DEADBEEF:L+25:C4", source);
		helper.assertTrue(giveResult > 0, "Expected give with trailing RollCode to succeed");
		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void newInteractiveAndMutatorEffectsWork(GameTestHelper helper) {
		ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		BlockPos originRel = new BlockPos(4, 2, 4);
		BlockPos originAbs = helper.absolutePos(originRel);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(originAbs.getX() + 0.5, originAbs.getY() + 0.2, originAbs.getZ() + 0.5);
		ProceduralContext ctx = new ProceduralContext(
				helper.getLevel(), originAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), 25, 0
		);

		// 1. MimicContainerEffect places Chest with items inside
		BlockPos chestRel = new BlockPos(2, 2, 4);
		new MimicContainerEffect(false, List.of(Items.DIAMOND, Items.EMERALD), Optional.empty(), false,
				"jackpot_scatter", Optional.empty(), ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx.withPos(helper.absolutePos(chestRel)));
		helper.assertBlockPresent(Blocks.CHEST, chestRel);

		// 2. MobSwarmEffect spawns tiny swarm + EntityMutatorEffect equips funny hats
		new MobSwarmEffect(List.of(EntityTypes.PIG), "tiny_swarm", 3, 0.5F, true,
				Optional.empty(), Optional.empty(), Optional.of(MobEffects.SPEED), ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		helper.assertTrue(!helper.getEntities(EntityTypes.PIG, originRel, 6.0).isEmpty(), "Expected MobSwarm Pigs");
		new EntityMutatorEffect("funny_hats", 8.0, Optional.of(Items.CARVED_PUMPKIN), Optional.empty(), ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);

		// 3. ProjectileBarrageEffect spawns evoker fangs + shulker bullets + xp bottles
		new ProjectileBarrageEffect("evoker_fangs", "evoker_fang_lines", 6, 0.8, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		new ProjectileBarrageEffect("shulker_bullet", "ring_outward", 2, 0.7, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);
		helper.assertTrue(!helper.getEntities(EntityTypes.SHULKER_BULLET, originRel, 6.0).isEmpty(), "Expected ShulkerBullet projectiles");
		new ProjectileBarrageEffect("xp_bottle", "fountain_geyser", 3, 0.7, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx);

		// 4. WorldAnomalyEffect Midas footsteps transmutes solid stone beneath player
		BlockPos floorUnderPlayer = new BlockPos(4, 1, 4);
		helper.setBlock(floorUnderPlayer, Blocks.STONE);
		new WorldAnomalyEffect("midas_footsteps", 20, List.of(Blocks.GOLD_BLOCK), ParticleTypes.END_ROD, ProceduralAnchor.PLAYER, BlockPos.ZERO).execute(ctx);

		// 5. ReactiveTrapEffect arms break bait + TimedChallengeEffect freeze_statue
		BlockPos baitRel = new BlockPos(6, 2, 4);
		new ReactiveTrapEffect("on_block_break", 40, Optional.of(Blocks.EMERALD_BLOCK), Optional.empty(),
				"loot_jackpot", Optional.of(Items.DIAMOND), Optional.empty(), ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(ctx.withPos(helper.absolutePos(baitRel)));
		helper.assertBlockPresent(Blocks.EMERALD_BLOCK, baitRel.above());

		BlockPos rouletteRel = new BlockPos(6, 2, 6);
		new LuckyRouletteEffect(List.of(Blocks.AMETHYST_BLOCK, Blocks.DIAMOND_BLOCK), "jackpot_loot",
				Optional.of(Blocks.DIAMOND_BLOCK), Optional.of(Items.DIAMOND), Optional.empty(), ProceduralAnchor.BLOCK, BlockPos.ZERO)
				.execute(ctx.withPos(helper.absolutePos(rouletteRel)));

		new TimedChallengeEffect("freeze_statue", 12, Optional.empty(), Optional.of(Items.EMERALD), Optional.empty(),
				ProceduralAnchor.PLAYER, BlockPos.ZERO).execute(ctx);

		helper.runAfterDelay(50, () -> {
			helper.assertBlockPresent(Blocks.GOLD_BLOCK, floorUnderPlayer);
			helper.assertBlockPresent(Blocks.DIAMOND_BLOCK, rouletteRel);
			helper.succeed();
		});
	}

	@GameTest
	public void datapackGeneratorAlgorithmsLoadAndExecuteCleanly(GameTestHelper helper) throws Exception {
		ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		try {
			HolderLookup.Provider registries = helper.getLevel().getServer().reloadableRegistries().lookup();
			HolderLookup.RegistryLookup<ProceduralAlgorithm> generators = registries.lookupOrThrow(ModChaosRegistries.GENERATOR_KEY);
			Identifier testCustomId = Identifier.fromNamespaceAndPath("procedural_lucky_blocks_test", "test_custom");
			helper.assertTrue(generators.get(ResourceKey.create(ModChaosRegistries.GENERATOR_KEY, ProceduralAlgorithm.DEFAULT_ID)).isPresent(),
					"Expected default generator datapack entry to load");
			helper.assertTrue(generators.get(ResourceKey.create(ModChaosRegistries.GENERATOR_KEY, testCustomId)).isPresent(),
					"Expected test_custom generator datapack entry to load");

			BlockPos originAbs = helper.absolutePos(new BlockPos(4, 2, 4));
			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			player.setPos(originAbs.getX() + 0.5, originAbs.getY() + 0.5, originAbs.getZ() + 0.5);
			ProceduralCatalog.Snapshot catalog = ProceduralCatalog.forLevel(helper.getLevel());
			ProceduralContext ctx = new ProceduralContext(
					helper.getLevel(), originAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
					helper.getLevel().getRandom(), 30, 0
			);

			ProceduralConfig defaultCfg = new ProceduralConfig(
					4, 2, 4, List.of(), false, false, false, Optional.of(0x11223344L), false,
					1.0, 100, true, "instant", 45, false, ProceduralAlgorithm.DEFAULT_ID
			);
			ProceduralExecutor.execute(
					ProceduralPlanner.plan(0x11223344L, 30, defaultCfg, catalog,
							ModChaosRegistries.resolve(helper.getLevel(), ProceduralAlgorithm.DEFAULT_ID)),
					ctx, originAbs, defaultCfg
			);

			ProceduralConfig customCfg = new ProceduralConfig(
					4, 2, 4, List.of(), false, false, false, Optional.of(0x55667788L), false,
					1.0, 100, true, "instant", 50, false, testCustomId
			);
			ProceduralExecutor.execute(
					ProceduralPlanner.plan(0x55667788L, 30, customCfg, catalog,
							ModChaosRegistries.resolve(helper.getLevel(), testCustomId)),
					ctx, originAbs, customCfg
			);

			// Legacy built-in ID resolves to default cleanly
			Identifier legacyClassic = Identifier.fromNamespaceAndPath("procedural_lucky_blocks", "classic");
			ProceduralAlgorithm resolvedLegacy = ModChaosRegistries.resolve(helper.getLevel(), legacyClassic);
			helper.assertTrue(ProceduralAlgorithm.DEFAULT.displayName().equals(resolvedLegacy.displayName()),
					"Expected legacy algorithm ID to resolve to unified default generator");

			var source = helper.getLevel().getServer().createCommandSourceStack()
					.withEntity(player)
					.withPosition(player.position());
			var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();

			helper.assertTrue(dispatcher.execute("procedurallucky algorithms", source) >= 2,
					"Expected /procedurallucky algorithms to list at least 2 algorithms");
			helper.assertTrue(dispatcher.execute("procedurallucky config algorithm procedural_lucky_blocks_test:test_custom", source) > 0,
					"Expected /procedurallucky config algorithm procedural_lucky_blocks_test:test_custom to succeed");
			helper.assertTrue(testCustomId.equals(ProceduralGeneratorSettings.get().algorithmId()),
					"Expected settings algorithmId to become procedural_lucky_blocks_test:test_custom");
			helper.assertTrue(dispatcher.execute("procedurallucky decipher #CAFEBABE1234:L+40:C3:Aprocedural_lucky_blocks_test@test_custom", source) > 0,
					"Expected decipher with :Aprocedural_lucky_blocks_test@test_custom to succeed");
			helper.assertTrue(dispatcher.execute("procedurallucky decipher #CAFEBABE1234:L+40:C3:Aclassic", source) > 0,
					"Expected decipher with legacy :Aclassic to succeed via fallback");
			helper.assertTrue(dispatcher.execute("procedurallucky config algorithm default", source) > 0,
					"Expected /procedurallucky config algorithm default to succeed");
			helper.assertTrue(ProceduralAlgorithm.DEFAULT_ID.equals(ProceduralGeneratorSettings.get().algorithmId()),
					"Expected settings algorithmId to become procedural_lucky_blocks:default");
			helper.assertTrue(dispatcher.execute("procedurallucky config stages 2 10", source) > 0,
					"Expected /procedurallucky config stages 2 10 to succeed");
			helper.assertTrue(ProceduralGeneratorSettings.get().minStages == 2 && ProceduralGeneratorSettings.get().maxStages == 10,
					"Expected settings minStages=2 and maxStages=10");
			helper.succeed();
		} finally {
			ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		}
	}

	@GameTest(maxTicks = 60)
	public void pureVanillaV3EffectsWork(GameTestHelper helper) {
		BlockPos originRel = new BlockPos(4, 2, 4);
		BlockPos originAbs = helper.absolutePos(originRel);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(originAbs.getX() + 0.5, originAbs.getY() + 0.5, originAbs.getZ() + 0.5);
		ProceduralContext ctx = new ProceduralContext(
				helper.getLevel(), originAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), 35, 0
		);

		// 1. ComponentRelicEffect creates real data-component relics (edible, totem, wearable, trimmed, custom brew)
		new ComponentRelicEffect(
				"edible_relic", Items.DIAMOND, Optional.of(Items.GOLD_NUGGET),
				List.of(Identifier.withDefaultNamespace("unbreaking")), 2,
				List.of(MobEffects.SPEED, MobEffects.JUMP_BOOST), "jump_strength", 0.5, "add_multiplied_base",
				"cyan", Optional.of(Identifier.withDefaultNamespace("pigstep")),
				List.of(Identifier.withDefaultNamespace("wild"), Identifier.withDefaultNamespace("amethyst")),
				Optional.of("Alchemy Crystal"), ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);
		new ComponentRelicEffect(
				"totem_relic", Items.EMERALD, Optional.empty(), List.of(), 2,
				List.of(MobEffects.REGENERATION), "scale", 0.2, "add_multiplied_base",
				"lime", Optional.empty(), List.of(), Optional.of("Emergency Emerald"), ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);
		new ComponentRelicEffect(
				"trimmed_gear", Items.LEATHER_CHESTPLATE, Optional.empty(),
				List.of(Identifier.withDefaultNamespace("protection")), 2,
				List.of(), "scale", 0.15, "add_multiplied_base", "magenta",
				Optional.empty(), List.of(Identifier.withDefaultNamespace("spire"), Identifier.withDefaultNamespace("diamond")),
				Optional.of("Trimmed Coat"), ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);

		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, originRel, 4.0);
		helper.assertTrue(drops.stream().anyMatch(e -> e.getItem().has(DataComponents.FOOD) && e.getItem().has(DataComponents.CONSUMABLE)),
				"Expected edible relic ItemStack with FOOD + CONSUMABLE components");
		helper.assertTrue(drops.stream().anyMatch(e -> e.getItem().has(DataComponents.DEATH_PROTECTION)),
				"Expected totem relic ItemStack with DEATH_PROTECTION component");
		helper.assertTrue(drops.stream().anyMatch(e -> e.getItem().has(DataComponents.TRIM) && e.getItem().has(DataComponents.DYED_COLOR)),
				"Expected trimmed leather armor with TRIM + DYED_COLOR components");

		// 2. CustomTraderEffect spawns WanderingTrader with 3 vanilla MerchantOffers
		new CustomTraderEffect(
				Optional.of("Starlight Peddler"), Optional.empty(),
				Blocks.AMETHYST_BLOCK, Items.IRON_SWORD, Items.AMETHYST_SHARD, Items.GOLDEN_APPLE,
				Optional.of(Identifier.withDefaultNamespace("sharpness")), List.of(MobEffects.SPEED),
				"cyan", 35, ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);
		List<WanderingTrader> traders = helper.getEntities(EntityTypes.WANDERING_TRADER, originRel, 4.0);
		helper.assertTrue(!traders.isEmpty() && traders.getFirst().getOffers().size() == 3,
				"Expected CustomTraderEffect to spawn WanderingTrader with 3 offers");

		// 3. RedstoneContraptionEffect: dispenser burst + jukebox shrine
		BlockPos dispRel = new BlockPos(3, 2, 3);
		new RedstoneContraptionEffect(
				"dispenser_burst", List.of(Blocks.GOLD_BLOCK, Blocks.QUARTZ_BLOCK),
				Items.WIND_CHARGE, Optional.of(MobEffects.SPEED), Optional.empty(), EntityTypes.BREEZE,
				"cyan", "magenta", "star", ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx.withPos(helper.absolutePos(dispRel)));
		helper.assertBlockPresent(Blocks.DISPENSER, dispRel.north());
		helper.assertTrue(helper.getBlockEntity(dispRel.north(), DispenserBlockEntity.class) != null,
				"Expected DispenserBlockEntity at dispenser_burst arm");

		BlockPos jukeboxRel = new BlockPos(6, 2, 6);
		new RedstoneContraptionEffect(
				"jukebox_shrine", List.of(Blocks.GOLD_BLOCK, Blocks.QUARTZ_BLOCK),
				Items.FIREWORK_ROCKET, Optional.empty(), Optional.of(Identifier.withDefaultNamespace("pigstep")), EntityTypes.PIG,
				"cyan", "magenta", "star", ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx.withPos(helper.absolutePos(jukeboxRel)));
		helper.assertBlockPresent(Blocks.JUKEBOX, jukeboxRel);
		helper.assertBlockPresent(Blocks.NOTE_BLOCK, jukeboxRel.north());
		JukeboxBlockEntity jukeboxBe = helper.getBlockEntity(jukeboxRel, JukeboxBlockEntity.class);
		helper.assertTrue(!jukeboxBe.getTheItem().isEmpty(), "Expected auto-playing JukeboxBlockEntity to hold a playable item");

		// 4. VanillaStashEffect: dyed bundle + decorated pot trio
		new VanillaStashEffect(
				"dyed_bundle", "cyan", List.of(Items.DIAMOND, Items.EMERALD), Blocks.GOLD_BLOCK,
				Optional.of(Identifier.withDefaultNamespace("unbreaking")), List.of(MobEffects.SPEED),
				false, ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);
		helper.assertTrue(helper.getEntities(EntityTypes.ITEM, originRel, 5.0).stream()
						.anyMatch(e -> e.getItem().has(DataComponents.BUNDLE_CONTENTS)),
				"Expected dyed bundle drop with BUNDLE_CONTENTS");

		BlockPos potsRel = new BlockPos(3, 2, 7);
		new VanillaStashEffect(
				"decorated_pot_trio", "magenta", List.of(Items.DIAMOND), Blocks.AMETHYST_BLOCK,
				Optional.empty(), List.of(), true, ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx.withPos(helper.absolutePos(potsRel)));
		helper.assertBlockPresent(Blocks.DECORATED_POT, potsRel);
		helper.assertTrue(!helper.getBlockEntity(potsRel, DecoratedPotBlockEntity.class).getTheItem().isEmpty(),
				"Expected DecoratedPotBlockEntity to hold loot");

		// 5. VanillaSpectacleEffect: display sculpture, firework salute, and potion shower
		new VanillaSpectacleEffect(
				"display_sculpture", 4, "cyan", "magenta", "star",
				List.of(MobEffects.SPEED), List.of(Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK),
				Items.DIAMOND, ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);
		new VanillaSpectacleEffect(
				"firework_salute", 3, "cyan", "magenta", "creeper",
				List.of(), List.of(), Items.DIAMOND, ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);
		new VanillaSpectacleEffect(
				"potion_shower", 3, "cyan", "magenta", "star",
				List.of(MobEffects.JUMP_BOOST), List.of(), Items.DIAMOND, ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);

		helper.assertTrue(!helper.getEntities(EntityTypes.ITEM_DISPLAY, originRel, 5.0).isEmpty(),
				"Expected ItemDisplay centerpiece from VanillaSpectacleEffect");
		helper.assertTrue(!helper.getEntities(EntityTypes.BLOCK_DISPLAY, originRel, 5.0).isEmpty(),
				"Expected BlockDisplay ring from VanillaSpectacleEffect");
		helper.assertTrue(!helper.getEntities(EntityTypes.FIREWORK_ROCKET, originRel, 5.0).isEmpty(),
				"Expected FireworkRocketEntity salute from VanillaSpectacleEffect");

		helper.runAfterDelay(10, () -> {
			helper.assertBlockPresent(Blocks.AIR, dispRel);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void hyperChaosDatapackEffectsDecodeAndExecuteWithRealRegistries(GameTestHelper helper) throws Exception {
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
		helper.assertTrue(packRoot != null, "Expected datapacks/hyper_chaos/pack.mcmeta to exist");

		Path nsRoot = packRoot.resolve("data/hyper_chaos");
		Identifier singularityId = Identifier.fromNamespaceAndPath("hyper_chaos", "singularity");
		Identifier pureCustomId = Identifier.fromNamespaceAndPath("hyper_chaos", "pure_custom");

		ProceduralAlgorithm singularity = ProceduralAlgorithm.CODEC.parse(
				JsonOps.INSTANCE,
				JsonParser.parseString(Files.readString(nsRoot.resolve("procedural_lucky_blocks/generator/singularity.json")))
		).getOrThrow(msg -> new AssertionError("Failed decoding singularity.json: " + msg));
		ProceduralAlgorithm pureCustom = ProceduralAlgorithm.CODEC.parse(
				JsonOps.INSTANCE,
				JsonParser.parseString(Files.readString(nsRoot.resolve("procedural_lucky_blocks/generator/pure_custom.json")))
		).getOrThrow(msg -> new AssertionError("Failed decoding pure_custom.json: " + msg));

		Map<Identifier, CustomArchetype> archetypes = new LinkedHashMap<>();
		try (Stream<Path> s = Files.list(nsRoot.resolve("procedural_lucky_blocks/archetype"))) {
			for (Path p : s.filter(x -> x.toString().endsWith(".json")).sorted().toList()) {
				String file = p.getFileName().toString();
				String name = file.substring(0, file.length() - ".json".length());
				CustomArchetype a = CustomArchetype.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(p)))
						.getOrThrow(msg -> new AssertionError("Failed decoding archetype " + p + ": " + msg));
				archetypes.put(Identifier.fromNamespaceAndPath("hyper_chaos", name), a);
			}
		}

		Map<Identifier, CustomTwist> twists = new LinkedHashMap<>();
		try (Stream<Path> s = Files.list(nsRoot.resolve("procedural_lucky_blocks/twist"))) {
			for (Path p : s.filter(x -> x.toString().endsWith(".json")).sorted().toList()) {
				String file = p.getFileName().toString();
				String name = file.substring(0, file.length() - ".json".length());
				CustomTwist t = CustomTwist.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(p)))
						.getOrThrow(msg -> new AssertionError("Failed decoding twist " + p + ": " + msg));
				twists.put(Identifier.fromNamespaceAndPath("hyper_chaos", name), t);
			}
		}

		helper.assertTrue(archetypes.size() == 12, "Expected 12 custom archetypes, got " + archetypes.size());
		helper.assertTrue(twists.size() == 6, "Expected 6 custom twists, got " + twists.size());

		CustomContentSnapshot customContent = new CustomContentSnapshot(archetypes, twists);
		ProceduralCatalog.Snapshot liveCatalog = ProceduralCatalog.forLevel(helper.getLevel());
		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);

		int[] testChaosLevels = {1, 3, 5};
		int[] testLuckLevels = {-80, 0, 80};
		for (int cIdx = 0; cIdx < testChaosLevels.length; cIdx++) {
			int chaos = testChaosLevels[cIdx];
			int luck = testLuckLevels[cIdx];
			ProceduralConfig cfg = new ProceduralConfig(
					chaos, 1, 2, List.of(), false, false, true, Optional.of(0x13572468L + cIdx),
					false, 1.0, 100, true, "instant", 70, true, pureCustomId
			);
			ProceduralRecipe themeSource = ProceduralPlanner.plan(
					0x13572468L + cIdx, luck, cfg, liveCatalog, pureCustom, customContent
			);

			for (Map.Entry<Identifier, CustomArchetype> entry : archetypes.entrySet()) {
				for (int i = 0; i < entry.getValue().effects().size(); i++) {
					JsonElement resolved = ThemeTemplateResolver.resolveElement(
							entry.getValue().effects().get(i),
							themeSource.theme(),
							luck,
							chaos,
							themeSource.seed(),
							themeSource.title()
					);
					var parsed = ProceduralEffect.CODEC.parse(ops, resolved);
					helper.assertTrue(parsed.error().isEmpty(),
							"Live codec parse failed for archetype " + entry.getKey() + "[" + i + "] (chaos=" + chaos
									+ "): " + parsed.error().map(Object::toString).orElse(""));
				}
			}

			for (Map.Entry<Identifier, CustomTwist> entry : twists.entrySet()) {
				for (int i = 0; i < entry.getValue().effects().size(); i++) {
					JsonElement resolved = ThemeTemplateResolver.resolveElement(
							entry.getValue().effects().get(i),
							themeSource.theme(),
							luck,
							chaos,
							themeSource.seed(),
							themeSource.title()
					);
					var parsed = ProceduralEffect.CODEC.parse(ops, resolved);
					helper.assertTrue(parsed.error().isEmpty(),
							"Live codec parse failed for twist " + entry.getKey() + "[" + i + "] (chaos=" + chaos
									+ "): " + parsed.error().map(Object::toString).orElse(""));
				}
			}
		}

		// Execute planned pure_custom and singularity recipes live in the test world
		BlockPos originAbs = helper.absolutePos(new BlockPos(4, 2, 4));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(originAbs.getX() + 0.5, originAbs.getY() + 0.5, originAbs.getZ() + 0.5);

		ProceduralConfig safePureCfg = new ProceduralConfig(
				5, 3, 4, List.of(), false, false, false, Optional.of(0x99887766L),
				false, 1.0, 100, true, "instant", 70, false, pureCustomId
		);
		ProceduralRecipe pureRecipe = ProceduralPlanner.plan(
				0x99887766L, 40, safePureCfg, liveCatalog, pureCustom, customContent
		);
		ProceduralContext pureCtx = new ProceduralContext(
				helper.getLevel(), originAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), 40, 0
		);
		ProceduralExecutor.execute(pureRecipe, pureCtx, originAbs, safePureCfg);

		ProceduralConfig safeSingularityCfg = new ProceduralConfig(
				5, 4, 6, List.of(), false, false, false, Optional.of(0x55443322L),
				false, 1.0, 100, true, "instant", 70, false, singularityId
		);
		ProceduralRecipe singRecipe = ProceduralPlanner.plan(
				0x55443322L, -25, safeSingularityCfg, liveCatalog, singularity, customContent
		);
		ProceduralContext singCtx = new ProceduralContext(
				helper.getLevel(), originAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), -25, 0
		);
		ProceduralExecutor.execute(singRecipe, singCtx, originAbs, safeSingularityCfg);

		helper.runAfterDelay(50, helper::succeed);
	}

	@GameTest
	public void nonOpPlayerCanDecipherWithoutGivePermission(GameTestHelper helper) throws Exception {
		ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var nonOpSource = helper.getLevel().getServer().createCommandSourceStack()
				.withEntity(player)
				.withPosition(player.position())
				.withPermission(net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS);
		var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();

		helper.assertTrue(dispatcher.execute("procedurallucky decipher #CAFEBABE1234:L0:C3:T55", nonOpSource) > 0,
				"Expected non-OP player to execute /procedurallucky decipher");
		helper.assertTrue(dispatcher.execute("procedurallucky algorithms", nonOpSource) >= 2,
				"Expected non-OP player to execute /procedurallucky algorithms");

		boolean rejectedGive = false;
		try {
			dispatcher.execute("procedurallucky give @s 0 1", nonOpSource);
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException expected) {
			rejectedGive = true;
		}
		helper.assertTrue(rejectedGive, "Expected /procedurallucky give to be rejected without gamemaster permission");

		RollCode code = RollCode.parse("#CAFEBABE1234:L0:C3:T55").orElseThrow();
		ProceduralRecipe recipe = ProceduralPlanner.plan(
				code.seed(),
				0,
				ProceduralGeneratorSettings.get().toStandaloneConfig(),
				ProceduralCatalog.forLevel(helper.getLevel()),
				ProceduralAlgorithm.DEFAULT
		);
		String nonOpMsg = ProceduralExecutor.buildClickableSeedMessage(code, recipe, false).getString();
		helper.assertTrue(nonOpMsg.contains("[Decipher]"), "Expected non-OP chat message to contain [Decipher]");
		helper.assertFalse(nonOpMsg.contains("[Give Block]"), "Expected non-OP chat message not to contain [Give Block]");
		helper.succeed();
	}

	@GameTest
	public void structureTemplateNeverPlacesJigsawOrUnbreakableBlocks(GameTestHelper helper) {
		Identifier templateId = Identifier.withDefaultNamespace("village/plains/houses/plains_small_house_1");
		var templateOpt = helper.getLevel().getStructureTemplateManager().get(templateId);
		helper.assertTrue(templateOpt.isPresent(), "Expected vanilla village template to exist: " + templateId);

		Vec3i size = templateOpt.get().getSize();
		BlockPos originAbs = helper.absolutePos(new BlockPos(5, 2, 5));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(originAbs.getX() + 0.5, originAbs.getY() + 0.5, originAbs.getZ() + 0.5);
		ProceduralContext ctx = new ProceduralContext(
				helper.getLevel(), originAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), 0, 0
		);

		BlockPos centeredOrigin = originAbs.offset(-size.getX() / 2, 0, -size.getZ() / 2);
		Map<BlockPos, BlockState> beforeStates = new LinkedHashMap<>();
		for (int dx = 0; dx < size.getX(); dx++) {
			for (int dy = 0; dy < size.getY(); dy++) {
				for (int dz = 0; dz < size.getZ(); dz++) {
					BlockPos scan = centeredOrigin.offset(dx, dy, dz);
					beforeStates.put(scan, helper.getLevel().getBlockState(scan));
				}
			}
		}

		new ProceduralStructureEffect(
				"template", Optional.of(templateId), "shrine",
				List.of(Blocks.OAK_PLANKS, Blocks.COBBLESTONE), 4, 1.0F, false,
				ProceduralAnchor.BLOCK, BlockPos.ZERO
		).execute(ctx);

		int placedSolidCount = 0;
		for (Map.Entry<BlockPos, BlockState> entry : beforeStates.entrySet()) {
			BlockPos scan = entry.getKey();
			BlockState state = helper.getLevel().getBlockState(scan);
			if (state.equals(entry.getValue()) || state.isAir()) {
				continue;
			}
			placedSolidCount++;
			helper.assertFalse(
					state.is(Blocks.JIGSAW)
							|| state.is(Blocks.STRUCTURE_BLOCK)
							|| state.is(Blocks.STRUCTURE_VOID)
							|| state.is(Blocks.BARRIER)
							|| state.is(Blocks.LIGHT)
							|| state.getBlock().defaultDestroyTime() < 0.0F,
					"Template placed forbidden/unbreakable block " + state + " at " + scan
			);
		}
		helper.assertTrue(placedSolidCount > 10, "Expected template to place structural blocks, found only " + placedSolidCount);
		helper.succeed();
	}

	@GameTest
	public void blockAndLuckInfusionRecipesWorkDataDriven(GameTestHelper helper) {
		var recipeAccess = helper.getLevel().recipeAccess();

		// 1. Verify bundled block crafting recipe works data-driven
		var blockRecipeKey = ResourceKey.create(Registries.RECIPE, ProceduralLuckyBlocks.id("chaos_lucky_block"));
		helper.assertTrue(recipeAccess.byKey(blockRecipeKey).isPresent(), "Expected chaos_lucky_block recipe to load");
		CraftingInput blockInput = CraftingInput.of(3, 3, List.of(
				new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.AMETHYST_SHARD),
				new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DROPPER), new ItemStack(Items.GOLD_INGOT),
				new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.AMETHYST_SHARD)
		));
		Optional<RecipeHolder<CraftingRecipe>> blockMatch = recipeAccess.getRecipeFor(RecipeType.CRAFTING, blockInput, helper.getLevel());
		helper.assertTrue(blockMatch.isPresent(), "Expected shaped chaos_lucky_block recipe to match crafting grid");
		ItemStack craftedBlock = blockMatch.get().value().assemble(blockInput);
		helper.assertTrue(craftedBlock.is(ModChaosBlocks.CHAOS_LUCKY_BLOCK.asItem()),
				"Expected shaped recipe result to be procedural_lucky_blocks:chaos_lucky_block");

		// 2. Verify bundled luck_infusion recipe works via JSON datapack
		var infusionKey = ResourceKey.create(Registries.RECIPE, ProceduralLuckyBlocks.id("chaos_lucky_block_luck_infusion"));
		Optional<RecipeHolder<?>> infusionHolder = recipeAccess.byKey(infusionKey);
		helper.assertTrue(infusionHolder.isPresent() && infusionHolder.get().value() instanceof LuckInfusionRecipe,
				"Expected chaos_lucky_block_luck_infusion recipe to load as LuckInfusionRecipe");

		Identifier customAlgId = Identifier.fromNamespaceAndPath("custom_pack", "my_gen");
		ItemStack baseSeeded = ChaosLuckyBlockItem.createSeededStack(
				ChaosBlockData.ofLuck(0).withAlgorithm(Optional.of(customAlgId)),
				"#CAFEBABE1234:L0:C3:Acustom_pack@my_gen",
				1
		);

		// +20 from diamond, preserves algorithm & updates seed
		CraftingInput diamondGrid = paddedCraftingInput(baseSeeded.copy(), new ItemStack(Items.DIAMOND));
		ItemStack infusedDiamond = recipeAccess.getRecipeFor(RecipeType.CRAFTING, diamondGrid, helper.getLevel())
				.orElseThrow().value().assemble(diamondGrid);
		ChaosBlockData diamondData = infusedDiamond.get(ModChaosComponents.CHAOS_DATA);
		helper.assertTrue(diamondData != null && diamondData.luck() == 20, "Expected diamond infusion to yield +20 luck");
		helper.assertTrue(Optional.of(customAlgId).equals(diamondData.algorithm()), "Expected infusion to preserve algorithm");
		String updatedSeed = infusedDiamond.get(ModChaosComponents.CHAOS_SEED);
		helper.assertTrue(updatedSeed != null && updatedSeed.contains(":L+20") && updatedSeed.contains(":Acustom_pack@my_gen"),
				"Expected chaos_seed to update luck to :L+20 while preserving algorithm, got: " + updatedSeed);

		// Multi-catalyst +35 (diamond + emerald) and cursed -40 (wither_rose)
		CraftingInput comboGrid = paddedCraftingInput(ChaosLuckyBlockItem.createStack(0, 1), new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD));
		ItemStack infusedCombo = recipeAccess.getRecipeFor(RecipeType.CRAFTING, comboGrid, helper.getLevel())
				.orElseThrow().value().assemble(comboGrid);
		helper.assertTrue(infusedCombo.get(ModChaosComponents.CHAOS_DATA).luck() == 35, "Expected diamond + emerald = +35");

		CraftingInput cursedGrid = paddedCraftingInput(ChaosLuckyBlockItem.createStack(0, 1), new ItemStack(Items.WITHER_ROSE));
		ItemStack infusedCursed = recipeAccess.getRecipeFor(RecipeType.CRAFTING, cursedGrid, helper.getLevel())
				.orElseThrow().value().assemble(cursedGrid);
		helper.assertTrue(infusedCursed.get(ModChaosComponents.CHAOS_DATA).luck() == -40, "Expected wither_rose = -40");

		// Clamping at +100 and no-op / unknown catalyst rejection
		CraftingInput clampGrid = paddedCraftingInput(ChaosLuckyBlockItem.createStack(80, 1), new ItemStack(Items.DIAMOND), new ItemStack(Items.DIAMOND));
		ItemStack clamped = recipeAccess.getRecipeFor(RecipeType.CRAFTING, clampGrid, helper.getLevel())
				.orElseThrow().value().assemble(clampGrid);
		helper.assertTrue(clamped.get(ModChaosComponents.CHAOS_DATA).luck() == 100, "Expected luck to clamp at +100");

		CraftingInput cappedGrid = paddedCraftingInput(ChaosLuckyBlockItem.createStack(100, 1), new ItemStack(Items.DIAMOND));
		helper.assertTrue(recipeAccess.getRecipeFor(RecipeType.CRAFTING, cappedGrid, helper.getLevel()).isEmpty(),
				"Expected infusion already at +100 not to match");

		CraftingInput unknownGrid = paddedCraftingInput(ChaosLuckyBlockItem.createStack(0, 1), new ItemStack(Items.DIRT));
		helper.assertTrue(recipeAccess.getRecipeFor(RecipeType.CRAFTING, unknownGrid, helper.getLevel()).isEmpty(),
				"Expected unconfigured item (dirt) not to match luck infusion");

		// 3. Verify custom tag_luck & custom max_luck work with empty item_luck (zero hardcoded items)
		LuckInfusionRecipe tagOnlyRecipe = new LuckInfusionRecipe(
				LuckInfusionRecipe.DEFAULT_BASE_ITEM,
				-50,
				50,
				Map.of(),
				Map.of(ItemTags.PLANKS, 12)
		);
		CraftingInput planksGrid = paddedCraftingInput(ChaosLuckyBlockItem.createStack(0, 1), new ItemStack(Items.OAK_PLANKS));
		helper.assertTrue(tagOnlyRecipe.matches(planksGrid, helper.getLevel()), "Expected tag_luck #minecraft:planks to match oak planks");
		helper.assertTrue(tagOnlyRecipe.assemble(planksGrid).get(ModChaosComponents.CHAOS_DATA).luck() == 12,
				"Expected custom tag_luck infusion to apply +12");

		CraftingInput planksCapGrid = paddedCraftingInput(ChaosLuckyBlockItem.createStack(45, 1), new ItemStack(Items.OAK_PLANKS));
		helper.assertTrue(tagOnlyRecipe.assemble(planksCapGrid).get(ModChaosComponents.CHAOS_DATA).luck() == 50,
				"Expected custom max_luck = 50 clamp");

		helper.assertFalse(tagOnlyRecipe.matches(diamondGrid, helper.getLevel()),
				"Expected empty item_luck map not to fall back to hardcoded vanilla items");

		helper.succeed();
	}

	private static CraftingInput paddedCraftingInput(ItemStack... items) {
		List<ItemStack> grid = new ArrayList<>(9);
		for (int i = 0; i < 9; i++) {
			grid.add(i < items.length ? items[i] : ItemStack.EMPTY);
		}
		return CraftingInput.of(3, 3, grid);
	}

	@GameTest
	public void naturalWorldGenerationFeatureAndToggleWork(GameTestHelper helper) throws Exception {
		ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		try {
			var registryAccess = helper.getLevel().registryAccess();
			var featureLookup = registryAccess.lookupOrThrow(Registries.FEATURE);
			var placedLookup = registryAccess.lookupOrThrow(Registries.PLACED_FEATURE);
			var biomeLookup = registryAccess.lookupOrThrow(Registries.BIOME);

			var configuredFeatureOpt = featureLookup.get(ModChaosWorldgen.NATURAL_CHAOS_LUCKY_BLOCK_FEATURE);
			helper.assertTrue(configuredFeatureOpt.isPresent(),
					"Expected natural_chaos_lucky_block feature to load from datapack");
			helper.assertTrue(configuredFeatureOpt.get().value() instanceof NaturalChaosBlockFeature,
					"Expected loaded feature to be NaturalChaosBlockFeature");

			var placedFeatureOpt = placedLookup.get(ModChaosWorldgen.NATURAL_CHAOS_LUCKY_BLOCK_PLACED);
			helper.assertTrue(placedFeatureOpt.isPresent(),
					"Expected natural_chaos_lucky_block placed_feature to load from datapack");

			Biome plains = biomeLookup.getOrThrow(Biomes.PLAINS).value();
			int surfaceStepIdx = GenerationStep.Decoration.SURFACE_STRUCTURES.ordinal();
			var surfaceFeatures = plains.getGenerationSettings().features();
			helper.assertTrue(
					surfaceFeatures.size() > surfaceStepIdx
							&& surfaceFeatures.get(surfaceStepIdx).contains(placedFeatureOpt.get()),
					"Expected Overworld Biomes.PLAINS to receive natural_chaos_lucky_block via fabric:add_features biome modifier"
			);

			// Build clean open-sky platforms above the test plot bounding cage so heightmap matches surfaceY
			BlockPos loneOriginRel = new BlockPos(4, 10, 2);
			helper.setBlock(loneOriginRel.below(), Blocks.STONE);
			helper.setBlock(loneOriginRel, Blocks.AIR);
			helper.setBlock(loneOriginRel.above(), Blocks.AIR);

			var chunkGen = helper.getLevel().getChunkSource().getGenerator();
			NaturalChaosBlockConfig loneOnlyConfig = new NaturalChaosBlockConfig(
					0.0, -35, 35, 0.5, List.of()
			);
			NaturalChaosBlockFeature loneFeature = new NaturalChaosBlockFeature(loneOnlyConfig);

			// 1. Toggle OFF via command prevents placement
			ServerPlayer op = helper.makeMockServerPlayerInLevel();
			var source = helper.getLevel().getServer().createCommandSourceStack()
					.withEntity(op)
					.withPosition(op.position());
			var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
			helper.assertTrue(dispatcher.execute("procedurallucky config natural_gen false", source) > 0,
					"Expected /procedurallucky config natural_gen false to succeed");
			helper.assertFalse(ProceduralGeneratorSettings.get().naturalGeneration,
					"Expected naturalGeneration setting to become false");
			helper.assertFalse(
					loneFeature.place(helper.getLevel(), chunkGen, RandomSource.create(123L), helper.absolutePos(loneOriginRel)),
					"Expected natural feature not to place when naturalGeneration is false"
			);
			helper.assertBlockPresent(Blocks.AIR, loneOriginRel);

			// 2. Toggle ON places lone Chaos Lucky Block with valid entity luck
			helper.assertTrue(dispatcher.execute("procedurallucky config natural_gen true", source) > 0,
					"Expected /procedurallucky config natural_gen true to succeed");
			helper.assertTrue(ProceduralGeneratorSettings.get().naturalGeneration,
					"Expected naturalGeneration setting to become true");
			BlockPos loneAbs = helper.absolutePos(loneOriginRel);
			helper.assertTrue(
					loneFeature.place(helper.getLevel(), chunkGen, RandomSource.create(123L), loneAbs),
					"Expected lone natural feature to place on open flat stone"
			);
			helper.assertBlockPresent(ModChaosBlocks.CHAOS_LUCKY_BLOCK, loneOriginRel);
			ChaosLuckyBlockEntity loneBe = helper.getBlockEntity(loneOriginRel, ChaosLuckyBlockEntity.class);
			int loneLuck = loneBe.getChaosData().luck();
			helper.assertTrue(loneLuck >= -35 && loneLuck <= 35,
					"Expected lone natural block luck within [-35, 35], got " + loneLuck);

			// 3. Water ground is rejected
			BlockPos waterOriginRel = new BlockPos(2, 10, 2);
			helper.setBlock(waterOriginRel.below(), Blocks.WATER);
			helper.setBlock(waterOriginRel, Blocks.AIR);
			helper.setBlock(waterOriginRel.above(), Blocks.AIR);
			helper.assertFalse(
					loneFeature.place(helper.getLevel(), chunkGen, RandomSource.create(456L), helper.absolutePos(waterOriginRel)),
					"Expected natural feature not to place over water"
			);

			// 4. Shrine placement on a clean 3x3 stone pad
			BlockPos shrineOriginRel = new BlockPos(4, 10, 5);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					helper.setBlock(shrineOriginRel.offset(dx, -1, dz), Blocks.STONE);
					helper.setBlock(shrineOriginRel.offset(dx, 0, dz), Blocks.AIR);
					helper.setBlock(shrineOriginRel.offset(dx, 1, dz), Blocks.AIR);
					helper.setBlock(shrineOriginRel.offset(dx, 2, dz), Blocks.AIR);
				}
			}
			NaturalChaosBlockConfig shrineConfig = new NaturalChaosBlockConfig(
					1.0,
					-35,
					35,
					0.5,
					List.of(new NaturalChaosBlockConfig.ShrineStyle(
							Identifier.withDefaultNamespace("stone_bricks"),
							Identifier.withDefaultNamespace("stone_brick_wall"),
							Identifier.withDefaultNamespace("stone_brick_slab"),
							Identifier.withDefaultNamespace("chiseled_stone_bricks")
					))
			);
			NaturalChaosBlockFeature shrineFeature = new NaturalChaosBlockFeature(shrineConfig);
			helper.assertTrue(
					shrineFeature.place(helper.getLevel(), chunkGen, RandomSource.create(789L), helper.absolutePos(shrineOriginRel)),
					"Expected shrine natural feature to place on open 3x3 stone pad"
			);
			helper.assertBlockPresent(Blocks.STONE_BRICKS, shrineOriginRel);
			helper.assertBlockPresent(Blocks.STONE_BRICK_SLAB, shrineOriginRel.north());
			helper.assertBlockPresent(Blocks.CHISELED_STONE_BRICKS, shrineOriginRel.offset(1, 0, 1));
			helper.assertBlockPresent(Blocks.STONE_BRICK_WALL, shrineOriginRel.offset(1, 1, 1));
			helper.assertBlockPresent(ModChaosBlocks.CHAOS_LUCKY_BLOCK, shrineOriginRel.above());
			ChaosLuckyBlockEntity shrineBe = helper.getBlockEntity(shrineOriginRel.above(), ChaosLuckyBlockEntity.class);
			int shrineLuck = shrineBe.getChaosData().luck();
			helper.assertTrue(shrineLuck >= -35 && shrineLuck <= 35,
					"Expected shrine Chaos Lucky Block luck within [-35, 35], got " + shrineLuck);

			helper.succeed();
		} finally {
			ProceduralGeneratorSettings.setInstance(new ProceduralGeneratorSettings());
		}
	}
}
