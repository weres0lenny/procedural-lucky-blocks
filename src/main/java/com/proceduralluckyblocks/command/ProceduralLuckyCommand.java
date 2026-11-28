package com.proceduralluckyblocks.command;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.data.ChaosBlockData;
import com.proceduralluckyblocks.effect.ProceduralContext;
import com.proceduralluckyblocks.effect.ProceduralExecutor;
import com.proceduralluckyblocks.engine.CustomContentSnapshot;
import com.proceduralluckyblocks.engine.ProceduralAlgorithm;
import com.proceduralluckyblocks.engine.ProceduralCatalog;
import com.proceduralluckyblocks.engine.ProceduralConfig;
import com.proceduralluckyblocks.engine.ProceduralGeneratorSettings;
import com.proceduralluckyblocks.engine.ProceduralPlanner;
import com.proceduralluckyblocks.engine.ProceduralRecipe;
import com.proceduralluckyblocks.engine.RollCode;
import com.proceduralluckyblocks.engine.RollHistory;
import com.proceduralluckyblocks.engine.SeedDecipherer;
import com.proceduralluckyblocks.item.ChaosLuckyBlockItem;
import com.proceduralluckyblocks.item.ModChaosCreativeTabs;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public final class ProceduralLuckyCommand {
	private static final SuggestionProvider<CommandSourceStack> ALGORITHM_SUGGESTIONS = (context, builder) -> {
		Map<Identifier, ProceduralAlgorithm> loaded = ModChaosRegistries.listLoaded(context.getSource().getServer());
		return SharedSuggestionProvider.suggestResource(loaded.keySet(), builder);
	};

	private ProceduralLuckyCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
				dispatcher.register(literal("procedurallucky")
						.then(literal("stats")
								.executes(ProceduralLuckyCommand::showStats))
						.then(literal("algorithms")
								.executes(ProceduralLuckyCommand::listAlgorithms))
						.then(literal("custom")
								.executes(ProceduralLuckyCommand::listCustomContent))
						.then(literal("preview")
								.executes(ctx -> preview(ctx, 0, null, null))
								.then(argument("luck", IntegerArgumentType.integer(-100, 100))
										.executes(ctx -> preview(ctx, IntegerArgumentType.getInteger(ctx, "luck"), null, null))
										.then(argument("chaos_level", IntegerArgumentType.integer(1, 5))
												.executes(ctx -> preview(ctx, IntegerArgumentType.getInteger(ctx, "luck"), IntegerArgumentType.getInteger(ctx, "chaos_level"), null))
												.then(argument("seed_or_code", StringArgumentType.greedyString())
														.executes(ctx -> preview(
																ctx,
																IntegerArgumentType.getInteger(ctx, "luck"),
																IntegerArgumentType.getInteger(ctx, "chaos_level"),
																StringArgumentType.getString(ctx, "seed_or_code")
														))))))
						.then(literal("trigger")
								.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
								.executes(ctx -> trigger(ctx, 0, null, null))
								.then(argument("luck", IntegerArgumentType.integer(-100, 100))
										.executes(ctx -> trigger(ctx, IntegerArgumentType.getInteger(ctx, "luck"), null, null))
										.then(argument("chaos_level", IntegerArgumentType.integer(1, 5))
												.executes(ctx -> trigger(ctx, IntegerArgumentType.getInteger(ctx, "luck"), IntegerArgumentType.getInteger(ctx, "chaos_level"), null))
												.then(argument("seed_or_code", StringArgumentType.greedyString())
														.executes(ctx -> trigger(
																ctx,
																IntegerArgumentType.getInteger(ctx, "luck"),
																IntegerArgumentType.getInteger(ctx, "chaos_level"),
																StringArgumentType.getString(ctx, "seed_or_code")
														))))))
						.then(literal("decipher")
								.then(argument("code_and_options", StringArgumentType.greedyString())
										.executes(ctx -> decipherFromArgs(ctx, StringArgumentType.getString(ctx, "code_and_options")))))
						.then(literal("compare")
								.then(argument("code_and_options", StringArgumentType.greedyString())
										.executes(ctx -> compareFromArgs(ctx, StringArgumentType.getString(ctx, "code_and_options")))))
						.then(literal("history")
								.executes(ProceduralLuckyCommand::history))
						.then(literal("give")
								.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
								.then(argument("targets", EntityArgument.players())
										.executes(ctx -> give(ctx, 0, 1, null))
										.then(argument("luck", IntegerArgumentType.integer(-100, 100))
												.executes(ctx -> give(ctx, IntegerArgumentType.getInteger(ctx, "luck"), 1, null))
												.then(argument("count", IntegerArgumentType.integer(1, 64))
														.executes(ctx -> give(
																ctx,
																IntegerArgumentType.getInteger(ctx, "luck"),
																IntegerArgumentType.getInteger(ctx, "count"),
																null
														))
														.then(argument("seed_or_code", StringArgumentType.greedyString())
																.executes(ctx -> give(
																		ctx,
																		IntegerArgumentType.getInteger(ctx, "luck"),
																		IntegerArgumentType.getInteger(ctx, "count"),
																		StringArgumentType.getString(ctx, "seed_or_code")
																)))))))
						.then(literal("give_seeded")
								.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
								.then(argument("targets", EntityArgument.players())
										.then(argument("code_and_count", StringArgumentType.greedyString())
												.executes(ctx -> giveSeededFromArgs(ctx, StringArgumentType.getString(ctx, "code_and_count"))))))
						.then(literal("config")
								.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
								.executes(ProceduralLuckyCommand::showConfig)
								.then(literal("reset")
										.executes(ProceduralLuckyCommand::resetConfig))
								.then(literal("chaos")
										.then(argument("level", IntegerArgumentType.integer(1, 5))
												.executes(ctx -> {
													ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
													s.chaosLevel = IntegerArgumentType.getInteger(ctx, "level");
													ProceduralGeneratorSettings.save();
													ctx.getSource().sendSuccess(() -> Component.literal("Set chaos level to " + s.chaosLevel), false);
													return 1;
												})))
								.then(literal("stages")
										.then(argument("min", IntegerArgumentType.integer(1, ProceduralConfig.MAX_STAGES_LIMIT))
												.then(argument("max", IntegerArgumentType.integer(1, ProceduralConfig.MAX_STAGES_LIMIT))
														.executes(ctx -> {
															int min = IntegerArgumentType.getInteger(ctx, "min");
															int max = Math.max(min, IntegerArgumentType.getInteger(ctx, "max"));
															ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
															s.minStages = min;
															s.maxStages = max;
															ProceduralGeneratorSettings.save();
															ctx.getSource().sendSuccess(() -> Component.literal("Set stage range to " + s.minStages + "-" + s.maxStages), false);
															return 1;
														}))))
								.then(literal("luck_influence")
										.then(argument("percent", IntegerArgumentType.integer(0, 200))
												.executes(ctx -> {
													ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
													s.luckInfluence = IntegerArgumentType.getInteger(ctx, "percent") / 100.0;
													ProceduralGeneratorSettings.save();
													ctx.getSource().sendSuccess(() -> Component.literal("Set luck influence to " + Math.round(s.luckInfluence * 100) + "%"), false);
													return 1;
												})))
								.then(literal("chat_seed")
										.then(argument("enabled", BoolArgumentType.bool())
												.executes(ctx -> {
													ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
													s.sendSeedToChat = BoolArgumentType.getBool(ctx, "enabled");
													ProceduralGeneratorSettings.save();
													ctx.getSource().sendSuccess(() -> Component.literal("Set clickable seed in chat: " + s.sendSeedToChat), false);
													return 1;
												})))
								.then(literal("griefing")
										.then(argument("enabled", BoolArgumentType.bool())
												.executes(ctx -> {
													ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
													s.allowGriefing = BoolArgumentType.getBool(ctx, "enabled");
													ProceduralGeneratorSettings.save();
													ctx.getSource().sendSuccess(() -> Component.literal("Set allow griefing: " + s.allowGriefing), false);
													return 1;
												})))
								.then(literal("bosses")
										.then(argument("enabled", BoolArgumentType.bool())
												.executes(ctx -> {
													ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
													s.allowBosses = BoolArgumentType.getBool(ctx, "enabled");
													ProceduralGeneratorSettings.save();
													ctx.getSource().sendSuccess(() -> Component.literal("Set allow bosses: " + s.allowBosses), false);
													return 1;
												})))
								.then(literal("natural_gen")
										.then(argument("enabled", BoolArgumentType.bool())
												.executes(ctx -> {
													ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
													s.naturalGeneration = BoolArgumentType.getBool(ctx, "enabled");
													ProceduralGeneratorSettings.save();
													ctx.getSource().sendSuccess(() -> Component.literal("Set natural world generation: " + s.naturalGeneration), false);
													return 1;
												})))
								.then(literal("algorithm")
										.then(argument("algorithm_id", StringArgumentType.greedyString())
												.suggests(ALGORITHM_SUGGESTIONS)
												.executes(ctx -> setAlgorithm(ctx, StringArgumentType.getString(ctx, "algorithm_id"))))))
				)
		);
	}

	private static int showStats(CommandContext<CommandSourceStack> ctx) {
		ProceduralCatalog.Snapshot snapshot = ProceduralCatalog.forLevel(ctx.getSource().getLevel());
		ProceduralCatalog.CatalogStats stats = snapshot.stats();
		ctx.getSource().sendSuccess(() -> Component.literal(
				"Procedural Catalog: " + stats.blockCount() + " blocks, "
						+ stats.itemCount() + " items, "
						+ stats.entityCount() + " entities, "
						+ stats.structureCount() + " templates + " + stats.parametricShapes() + " shapes, "
						+ stats.mobEffectCount() + " effects, "
						+ stats.enchantmentCount() + " enchants, "
						+ stats.particleCount() + " particles, "
						+ stats.soundCount() + " sounds | Estimated combinations: ~" + stats.formattedMagnitude()
		).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		return 1;
	}

	private static int listAlgorithms(CommandContext<CommandSourceStack> ctx) {
		Map<Identifier, ProceduralAlgorithm> loaded = ModChaosRegistries.listLoaded(ctx.getSource().getLevel().getServer());
		Identifier active = ProceduralGeneratorSettings.get().algorithmId();
		ctx.getSource().sendSuccess(() -> Component.literal(
				"Loaded Generator Algorithms (" + loaded.size() + "):"
		).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		loaded.forEach((id, alg) -> {
			boolean isCurrent = id.equals(active);
			ctx.getSource().sendSuccess(() -> Component.literal(
					" - " + id + " : " + alg.displayName()
							+ " [" + alg.stageRules().archetypes().size() + " archetypes, "
							+ alg.twistRules().entries().size() + " twists, maxTwists="
							+ alg.twistRules().maxTwists() + "]"
							+ (isCurrent ? " [ACTIVE]" : "")
			).withStyle(isCurrent ? ChatFormatting.GREEN : ChatFormatting.AQUA), false);
		});
		return loaded.size();
	}

	private static int listCustomContent(CommandContext<CommandSourceStack> ctx) {
		CustomContentSnapshot snapshot = ModChaosRegistries.snapshotCustomContent(ctx.getSource().getLevel().getServer());
		int effectTypes = ModChaosRegistries.EFFECT_TYPE.size();
		ctx.getSource().sendSuccess(() -> Component.literal(
				"Custom Procedural Extensions: " + effectTypes + " registered effect types, "
						+ snapshot.archetypes().size() + " custom archetypes, "
						+ snapshot.twists().size() + " custom twists"
		).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		snapshot.archetypes().forEach((id, arch) ->
				ctx.getSource().sendSuccess(() -> Component.literal(
						" [Archetype] " + id + " : " + arch.displayName()
								+ " (category=" + arch.category() + ", autoWeight=" + arch.autoWeight() + ")"
				).withStyle(ChatFormatting.AQUA), false));
		snapshot.twists().forEach((id, twist) ->
				ctx.getSource().sendSuccess(() -> Component.literal(
						" [Twist] " + id + " : " + twist.displayName()
								+ " (timing=" + twist.timing() + ", autoWeight=" + twist.autoWeight() + ")"
				).withStyle(ChatFormatting.GOLD), false));
		return effectTypes + snapshot.archetypes().size() + snapshot.twists().size();
	}

	private static int setAlgorithm(CommandContext<CommandSourceStack> ctx, String rawId) {
		Map<Identifier, ProceduralAlgorithm> loaded = ModChaosRegistries.listLoaded(ctx.getSource().getLevel().getServer());
		Identifier parsed = ProceduralAlgorithm.parseAlgorithmId(rawId);
		if (!loaded.containsKey(parsed)) {
			String available = String.join(", ", loaded.keySet().stream().map(Identifier::toString).toList());
			ctx.getSource().sendFailure(Component.literal("Unknown generator algorithm: " + rawId + " | Available: " + available));
			return 0;
		}
		ProceduralGeneratorSettings settings = ProceduralGeneratorSettings.get();
		settings.algorithm = parsed.toString();
		ProceduralGeneratorSettings.save();
		ProceduralAlgorithm chosen = loaded.get(parsed);
		ctx.getSource().sendSuccess(() -> Component.literal(
				"Set generator algorithm to " + chosen.displayName() + " (" + parsed + ")"
		).withStyle(ChatFormatting.GREEN), false);
		return 1;
	}

	private static int preview(
			CommandContext<CommandSourceStack> ctx,
			int luck,
			Integer chaosOverride,
			String rawCode
	) {
		ServerLevel level = ctx.getSource().getLevel();
		ProceduralConfig config = buildCommandConfig(chaosOverride);
		Optional<RollCode> parsed = rawCode == null ? Optional.empty() : RollCode.parse(rawCode);
		if (rawCode != null && parsed.isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Invalid seed or roll code: " + rawCode));
			return 0;
		}
		long seed = parsed.map(RollCode::seed).orElseGet(() -> config.fixedSeed().orElseGet(() -> level.getRandom().nextLong()));
		int resolvedLuck = parsed.flatMap(RollCode::luck).orElse(luck);
		ProceduralConfig finalConfig = parsed.map(c -> c.toConfig(config)).orElse(config);

		ProceduralAlgorithm algorithm = ModChaosRegistries.resolve(level, finalConfig.algorithmId());
		ProceduralRecipe recipe = ProceduralPlanner.plan(
				seed, resolvedLuck, finalConfig, ProceduralCatalog.forLevel(level), algorithm,
				ModChaosRegistries.snapshotCustomContent(level.getServer())
		);
		RollCode code = RollCode.fromExecution(seed, resolvedLuck, finalConfig);
		boolean canGive = Commands.LEVEL_GAMEMASTERS.check(ctx.getSource().permissions());
		ctx.getSource().sendSuccess(() -> ProceduralExecutor.buildClickableSeedMessage(code, recipe, canGive), false);
		return 1;
	}

	private static int trigger(
			CommandContext<CommandSourceStack> ctx,
			int luck,
			Integer chaosOverride,
			String rawCode
	) {
		ServerLevel level = ctx.getSource().getLevel();
		ServerPlayer player = ctx.getSource().getPlayer();
		BlockPos pos = BlockPos.containing(ctx.getSource().getPosition());
		ProceduralConfig config = buildCommandConfig(chaosOverride);
		Optional<RollCode> parsed = rawCode == null ? Optional.empty() : RollCode.parse(rawCode);
		if (rawCode != null && parsed.isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Invalid seed or roll code: " + rawCode));
			return 0;
		}
		long seed = parsed.map(RollCode::seed).orElseGet(() -> config.fixedSeed().orElseGet(() -> level.getRandom().nextLong()));
		int resolvedLuck = parsed.flatMap(RollCode::luck).orElse(luck);
		ProceduralConfig finalConfig = parsed.map(c -> c.toConfig(config)).orElse(config);

		ProceduralAlgorithm algorithm = ModChaosRegistries.resolve(level, finalConfig.algorithmId());
		ProceduralRecipe recipe = ProceduralPlanner.plan(
				seed, resolvedLuck, finalConfig, ProceduralCatalog.forLevel(level), algorithm,
				ModChaosRegistries.snapshotCustomContent(level.getServer())
		);
		ProceduralContext proceduralContext = new ProceduralContext(
				level,
				pos,
				Blocks.AIR.defaultBlockState(),
				player,
				ItemStack.EMPTY,
				level.getRandom(),
				resolvedLuck,
				0
		);
		ProceduralExecutor.execute(recipe, proceduralContext, pos, finalConfig);
		return 1;
	}

	private static int decipherFromArgs(CommandContext<CommandSourceStack> ctx, String rawArgs) {
		String[] tokens = rawArgs.trim().split("\\s+");
		if (tokens.length == 0 || tokens[0].isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Expected a seed or roll code."));
			return 0;
		}
		int fallbackLuck = 0;
		Integer chaosOverride = null;
		if (tokens.length >= 2) {
			try {
				fallbackLuck = Math.clamp(Integer.parseInt(tokens[1]), -100, 100);
			} catch (NumberFormatException e) {
				ctx.getSource().sendFailure(Component.literal("Invalid luck integer: " + tokens[1]));
				return 0;
			}
		}
		if (tokens.length >= 3) {
			try {
				chaosOverride = Math.clamp(Integer.parseInt(tokens[2]), 1, 5);
			} catch (NumberFormatException e) {
				ctx.getSource().sendFailure(Component.literal("Invalid chaos level integer (1-5): " + tokens[2]));
				return 0;
			}
		}
		return decipher(ctx, tokens[0], fallbackLuck, chaosOverride);
	}

	private static int compareFromArgs(CommandContext<CommandSourceStack> ctx, String rawArgs) {
		String[] tokens = rawArgs.trim().split("\\s+");
		if (tokens.length == 0 || tokens[0].isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Expected a seed or roll code."));
			return 0;
		}
		Integer chaosOverride = null;
		if (tokens.length >= 2) {
			try {
				chaosOverride = Math.clamp(Integer.parseInt(tokens[1]), 1, 5);
			} catch (NumberFormatException e) {
				ctx.getSource().sendFailure(Component.literal("Invalid chaos level integer (1-5): " + tokens[1]));
				return 0;
			}
		}
		return compare(ctx, tokens[0], chaosOverride);
	}

	private static int decipher(
			CommandContext<CommandSourceStack> ctx,
			String rawCode,
			int fallbackLuck,
			Integer chaosOverride
	) {
		Optional<RollCode> parsed = RollCode.parse(rawCode);
		if (parsed.isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Invalid seed or roll code: " + rawCode));
			return 0;
		}
		ServerLevel level = ctx.getSource().getLevel();
		ProceduralCatalog.Snapshot catalog = ProceduralCatalog.forLevel(level);
		ProceduralConfig base = buildCommandConfig(chaosOverride);
		SeedDecipherer.DecipheredReport report = SeedDecipherer.decipher(
				parsed.get(),
				fallbackLuck,
				base,
				catalog,
				"Server World (" + catalog.structureTemplates().size() + " templates)",
				id -> ModChaosRegistries.resolve(level, id),
				ModChaosRegistries.snapshotCustomContent(level.getServer())
		);
		sendReportLines(ctx.getSource(), report);
		boolean canGive = Commands.LEVEL_GAMEMASTERS.check(ctx.getSource().permissions());
		ctx.getSource().sendSuccess(() -> ProceduralExecutor.buildClickableSeedMessage(report.resolvedCode(), report.recipe(), canGive), false);
		return 1;
	}

	private static int compare(
			CommandContext<CommandSourceStack> ctx,
			String rawCode,
			Integer chaosOverride
	) {
		Optional<RollCode> parsed = RollCode.parse(rawCode);
		if (parsed.isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Invalid seed or roll code: " + rawCode));
			return 0;
		}
		ServerLevel level = ctx.getSource().getLevel();
		ProceduralCatalog.Snapshot catalog = ProceduralCatalog.forLevel(level);
		ProceduralConfig base = parsed.get().toConfig(buildCommandConfig(chaosOverride));
		SeedDecipherer.DecipheredReport report = SeedDecipherer.compareAcrossLuck(
				parsed.get().seed(),
				base,
				catalog,
				"Server World (" + catalog.structureTemplates().size() + " templates)",
				id -> ModChaosRegistries.resolve(level, id),
				ModChaosRegistries.snapshotCustomContent(level.getServer())
		);
		sendReportLines(ctx.getSource(), report);
		return 1;
	}

	private static int history(CommandContext<CommandSourceStack> ctx) {
		List<RollHistory.Entry> recent = RollHistory.recent();
		if (recent.isEmpty()) {
			ctx.getSource().sendSuccess(() -> Component.literal("No procedural rolls recorded in this session yet.").withStyle(ChatFormatting.GRAY), false);
			return 0;
		}
		ctx.getSource().sendSuccess(() -> Component.literal("Recent Procedural Rolls (" + Math.min(10, recent.size()) + "):").withStyle(ChatFormatting.LIGHT_PURPLE), false);
		boolean canGive = Commands.LEVEL_GAMEMASTERS.check(ctx.getSource().permissions());
		int limit = Math.min(10, recent.size());
		for (int i = 0; i < limit; i++) {
			RollHistory.Entry entry = recent.get(i);
			String code = entry.formattedCode();
			MutableComponent line = Component.literal(" " + (i + 1) + ". " + entry.title() + " ").withStyle(ChatFormatting.WHITE);
			line.append(Component.literal("[#" + code + "]")
					.withStyle(s -> s.withColor(ChatFormatting.YELLOW).withUnderlined(true)
							.withClickEvent(new ClickEvent.CopyToClipboard("#" + code))
							.withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to copy roll code")))));
			line.append(Component.literal(" [Decipher]")
					.withStyle(s -> s.withColor(ChatFormatting.AQUA)
							.withClickEvent(new ClickEvent.RunCommand("/procedurallucky decipher #" + code))));
			if (canGive) {
				line.append(Component.literal(" [Give]")
						.withStyle(s -> s.withColor(ChatFormatting.GREEN)
								.withClickEvent(new ClickEvent.RunCommand("/procedurallucky give_seeded @s #" + code + " 1"))));
			}
			ctx.getSource().sendSuccess(() -> line, false);
		}
		return limit;
	}

	private static int give(
			CommandContext<CommandSourceStack> ctx,
			int luck,
			int count,
			String rawCode
	) throws CommandSyntaxException {
		if (rawCode != null && !rawCode.isBlank()) {
			return giveResolved(ctx, EntityArgument.getPlayers(ctx, "targets"), rawCode, luck, count);
		}
		Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
		for (ServerPlayer target : targets) {
			ItemStack stack = ModChaosCreativeTabs.createChaosBlockStack(luck, count);
			if (!target.getInventory().add(stack)) {
				target.drop(stack, false, Prediction.SERVER_ONLY);
			}
		}
		ctx.getSource().sendSuccess(() -> Component.literal("Gave " + count + " Chaos Lucky Block(s) (luck " + luck + ")"), false);
		return targets.size();
	}

	private static int giveSeededFromArgs(
			CommandContext<CommandSourceStack> ctx,
			String rawArgs
	) throws CommandSyntaxException {
		String[] tokens = rawArgs.trim().split("\\s+");
		if (tokens.length == 0 || tokens[0].isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Expected a seed or roll code."));
			return 0;
		}
		int count = 1;
		if (tokens.length >= 2) {
			try {
				count = Math.clamp(Integer.parseInt(tokens[1]), 1, 64);
			} catch (NumberFormatException e) {
				ctx.getSource().sendFailure(Component.literal("Invalid item count (1-64): " + tokens[1]));
				return 0;
			}
		}
		return giveSeeded(ctx, tokens[0], count);
	}

	private static int giveSeeded(
			CommandContext<CommandSourceStack> ctx,
			String rawCode,
			int count
	) throws CommandSyntaxException {
		return giveResolved(ctx, EntityArgument.getPlayers(ctx, "targets"), rawCode, 0, count);
	}

	private static int giveResolved(
			CommandContext<CommandSourceStack> ctx,
			Collection<ServerPlayer> targets,
			String rawCode,
			int defaultLuck,
			int count
	) {
		Optional<RollCode> parsed = RollCode.parse(rawCode);
		if (parsed.isEmpty()) {
			ctx.getSource().sendFailure(Component.literal("Invalid seed or roll code: " + rawCode));
			return 0;
		}
		RollCode code = parsed.get();
		int luck = code.luck().orElse(defaultLuck);
		String storedCode = "#" + code.format();
		ChaosBlockData data = new ChaosBlockData(luck, code.algorithm());

		for (ServerPlayer target : targets) {
			ItemStack stack = ChaosLuckyBlockItem.createSeededStack(data, storedCode, count);
			if (!target.getInventory().add(stack)) {
				target.drop(stack, false, Prediction.SERVER_ONLY);
			}
		}
		ctx.getSource().sendSuccess(() -> Component.literal(
				"Gave " + count + " Seeded Chaos Lucky Block(s) (" + storedCode + ", luck " + luck + ") to " + targets.size() + " player(s)"
		).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		return targets.size();
	}

	private static int showConfig(CommandContext<CommandSourceStack> ctx) {
		ProceduralGeneratorSettings s = ProceduralGeneratorSettings.get();
		ctx.getSource().sendSuccess(() -> Component.literal(
				"Generator Settings: override=" + s.overrideDatapackDefaults
						+ ", algorithm=" + s.algorithm
						+ ", chaos=" + s.chaosLevel
						+ ", stages=" + s.minStages + "-" + s.maxStages
						+ ", luckInfluence=" + Math.round(s.luckInfluence * 100) + "%"
						+ ", twistChance=" + s.twistChancePercent + "%"
						+ ", griefing=" + s.allowGriefing
						+ ", bosses=" + s.allowBosses
						+ ", naturalGen=" + s.naturalGeneration
						+ ", chatSeed=" + s.sendSeedToChat
						+ ", timing=" + s.timingPattern
		).withStyle(ChatFormatting.AQUA), false);
		return 1;
	}

	private static int resetConfig(CommandContext<CommandSourceStack> ctx) {
		ProceduralGeneratorSettings.resetToDefaults();
		ctx.getSource().sendSuccess(() -> Component.literal("Reset Procedural Lucky Blocks settings to defaults.").withStyle(ChatFormatting.GREEN), false);
		return 1;
	}

	private static ProceduralConfig buildCommandConfig(Integer chaosOverride) {
		ProceduralConfig base = ProceduralGeneratorSettings.get().toStandaloneConfig();
		if (chaosOverride == null) {
			return base;
		}
		return new ProceduralConfig(
				chaosOverride,
				base.minStages(),
				Math.max(base.maxStages(), chaosOverride),
				base.categories(),
				base.announce(),
				base.allowBosses(),
				base.allowGriefing(),
				base.fixedSeed(),
				base.combatMode(),
				base.luckInfluence(),
				base.twistChancePercent(),
				base.allowInventoryTricks(),
				base.forceTimingPattern(),
				base.personalityBiasPercent(),
				base.allowInteractiveChallenges(),
				base.algorithmId()
		);
	}

	private static void sendReportLines(CommandSourceStack source, SeedDecipherer.DecipheredReport report) {
		for (SeedDecipherer.Line line : report.lines()) {
			if (line.text().isEmpty()) {
				continue;
			}
			ChatFormatting fmt = ChatFormatting.WHITE;
			if (line.colorRgb() == SeedDecipherer.COLOR_HEADER) {
				fmt = ChatFormatting.LIGHT_PURPLE;
			} else if (line.colorRgb() == SeedDecipherer.COLOR_SECTION) {
				fmt = ChatFormatting.AQUA;
			} else if (line.colorRgb() == SeedDecipherer.COLOR_GOOD) {
				fmt = ChatFormatting.GREEN;
			} else if (line.colorRgb() == SeedDecipherer.COLOR_BAD) {
				fmt = ChatFormatting.RED;
			} else if (line.colorRgb() == SeedDecipherer.COLOR_TWIST) {
				fmt = ChatFormatting.GOLD;
			} else if (line.colorRgb() == SeedDecipherer.COLOR_DIM) {
				fmt = ChatFormatting.GRAY;
			}
			final ChatFormatting color = fmt;
			source.sendSuccess(() -> Component.literal(line.text()).withStyle(color), false);
		}
	}
}
