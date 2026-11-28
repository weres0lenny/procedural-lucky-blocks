package com.proceduralluckyblocks.effect;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.block.ChaosLuckyBlockEntity;
import com.proceduralluckyblocks.block.ModChaosBlocks;
import com.proceduralluckyblocks.data.ChaosBlockData;
import com.proceduralluckyblocks.engine.ProceduralConfig;
import com.proceduralluckyblocks.engine.ProceduralGeneratorSettings;
import com.proceduralluckyblocks.engine.ProceduralRecipe;
import com.proceduralluckyblocks.engine.RollCode;
import com.proceduralluckyblocks.engine.RollHistory;
import com.proceduralluckyblocks.engine.SeedDecipherer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ProceduralExecutor {
	private ProceduralExecutor() {
	}

	public static int computeStageDelay(ProceduralRecipe.TimingPattern timing, int stageIndex) {
		return SeedDecipherer.computeStageDelay(timing, stageIndex);
	}

	public static Component buildClickableSeedMessage(RollCode rollCode, ProceduralRecipe recipe) {
		return buildClickableSeedMessage(rollCode, recipe, true);
	}

	public static Component buildClickableSeedMessage(RollCode rollCode, ProceduralRecipe recipe, boolean includeGiveButton) {
		String codeText = rollCode.format();
		ChatFormatting color = recipe.luck() >= 25
				? ChatFormatting.GREEN
				: (recipe.luck() <= -25 ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE);

		Component copyBtn = Component.literal("[#" + codeText + "]")
				.withStyle(style -> style
						.withColor(ChatFormatting.YELLOW)
						.withUnderlined(true)
						.withClickEvent(new ClickEvent.CopyToClipboard("#" + codeText))
						.withHoverEvent(new HoverEvent.ShowText(
								Component.literal("Click to copy roll code (#" + codeText + ") to clipboard")
						)));

		Component decipherBtn = Component.literal(" [Decipher]")
				.withStyle(style -> style
						.withColor(ChatFormatting.AQUA)
						.withClickEvent(new ClickEvent.RunCommand("/procedurallucky decipher #" + codeText))
						.withHoverEvent(new HoverEvent.ShowText(
								Component.literal("Click to decipher this roll in chat")
						)));

		MutableComponent root = Component.literal("[Chaos] ").withStyle(ChatFormatting.DARK_PURPLE);
		root.append(Component.literal(recipe.title() + " ").withStyle(color));
		root.append(copyBtn);
		root.append(decipherBtn);
		if (includeGiveButton) {
			Component giveBtn = Component.literal(" [Give Block]")
					.withStyle(style -> style
							.withColor(ChatFormatting.GREEN)
							.withClickEvent(new ClickEvent.RunCommand("/procedurallucky give_seeded @s #" + codeText + " 1"))
							.withHoverEvent(new HoverEvent.ShowText(
									Component.literal("Click to give yourself a seeded Chaos Lucky Block with #" + codeText)
							)));
			root.append(giveBtn);
		}
		return root;
	}

	public static void execute(
			ProceduralRecipe recipe,
			ProceduralContext baseContext,
			BlockPos resolvedOrigin,
			ProceduralConfig config
	) {
		ProceduralContext context = baseContext.withPos(resolvedOrigin);
		RollCode rollCode = RollCode.fromExecution(recipe.seed(), recipe.luck(), config);
		RollHistory.record(rollCode, recipe);

		Player player = context.player();
		if (config.announce() && player != null) {
			ProceduralGeneratorSettings settings = ProceduralGeneratorSettings.get();
			ChatFormatting color = recipe.luck() >= 25
					? ChatFormatting.GREEN
					: (recipe.luck() <= -25 ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE);
			if (settings.showOverlayTitle) {
				player.sendOverlayMessage(
						Component.literal(recipe.title() + " ")
								.withStyle(color)
								.append(Component.literal("#" + rollCode.format()).withStyle(ChatFormatting.GRAY))
				);
			}
			if (settings.sendSeedToChat) {
				boolean canGive = Commands.LEVEL_GAMEMASTERS.check(player.permissions());
				player.sendSystemMessage(buildClickableSeedMessage(rollCode, recipe, canGive));
			}
		}

		playThemeCue(recipe.theme(), context);

		boolean hasReverse = hasTwist(recipe, ProceduralRecipe.TwistType.SURPRISE_REVERSE);
		boolean hasFakeout = hasTwist(recipe, ProceduralRecipe.TwistType.FAKEOUT_BAIT);
		boolean hasDoubleVision = hasTwist(recipe, ProceduralRecipe.TwistType.DOUBLE_VISION);
		boolean hasSoundCarnival = hasTwist(recipe, ProceduralRecipe.TwistType.SOUND_CARNIVAL);
		boolean hasSkyShift = hasTwist(recipe, ProceduralRecipe.TwistType.SKY_SHIFT);

		BlockPos stageOrigin = hasSkyShift && config.allowGriefing() ? resolvedOrigin.above(4) : resolvedOrigin;
		ProceduralContext stageContext = context.withPos(stageOrigin);

		runPreStageMutators(recipe, context, resolvedOrigin, config);

		int baseShift = hasFakeout ? 30 : 0;
		List<ProceduralRecipe.StageSpec> stages = recipe.stages();
		int maxScheduledDelay = baseShift;

		for (int i = 0; i < stages.size(); i++) {
			int pickedIdx = hasReverse ? (stages.size() - 1 - i) : i;
			final ProceduralRecipe.StageSpec stage = stages.get(pickedIdx);
			final int stepIndex = i;
			int delay = baseShift + computeStageDelay(recipe.theme().timingPattern(), i);
			maxScheduledDelay = Math.max(maxScheduledDelay, delay);

			Runnable execTask = () -> {
				runStage(stage, stageContext, recipe);
				if (hasSoundCarnival) {
					stageContext.level().playSound(null, stageOrigin.getX() + 0.5, stageOrigin.getY() + 0.5, stageOrigin.getZ() + 0.5,
							SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 1.0F, 0.7F + stepIndex * 0.2F);
				}
				if (hasDoubleVision && !(stage instanceof ProceduralRecipe.TimedChallengeStage)) {
					runStage(stage, stageContext.withPos(stageOrigin.offset(5, 0, 0)), recipe);
				}
			};

			if (delay == 0) {
				try {
					execTask.run();
				} catch (Exception e) {
					ProceduralLuckyBlocks.LOGGER.error("Failed executing immediate procedural stage at {}", stageOrigin, e);
				}
			} else {
				ActiveChaosManager.schedule(context.level(), delay, execTask);
			}
		}

		for (ProceduralRecipe.TwistSpec twist : recipe.twists()) {
			if (!isPreOrDuringMutator(twist)) {
				schedulePostMutator(recipe, twist, maxScheduledDelay + twist.delayTicks(), stageContext, config);
			}
		}
	}

	private static boolean hasTwist(ProceduralRecipe recipe, ProceduralRecipe.TwistType type) {
		return recipe.twists().stream().anyMatch(t -> t.type() == type);
	}

	private static boolean isPreOrDuringMutator(ProceduralRecipe.TwistSpec twist) {
		if (twist.type() == ProceduralRecipe.TwistType.CUSTOM_TWIST) {
			return twist.customTwist().map(ProceduralRecipe.CustomTwistData::preStage).orElse(false);
		}
		return switch (twist.type()) {
			case FAKEOUT_BAIT, SURPRISE_REVERSE, CHAOS_ARENA_RING, SKY_SHIFT, BOUNCY_REALITY,
					DOUBLE_VISION, SOUND_CARNIVAL -> true;
			default -> false;
		};
	}

	private static void runPreStageMutators(
			ProceduralRecipe recipe,
			ProceduralContext context,
			BlockPos origin,
			ProceduralConfig config
	) {
		ServerLevel level = context.level();
		for (ProceduralRecipe.TwistSpec twist : recipe.twists()) {
			switch (twist.type()) {
				case CUSTOM_TWIST -> {
					if (twist.customTwist().isPresent() && twist.customTwist().get().preStage()) {
						ProceduralRecipe.CustomTwistData ct = twist.customTwist().get();
						executeCustomJsonEffects(ct.twistId(), ct.resolvedEffects(), context);
					}
				}
				case FAKEOUT_BAIT -> {
					ItemEntity potato = new ItemEntity(level, origin.getX() + 0.5, origin.getY() + 0.8, origin.getZ() + 0.5, new ItemStack(Items.POTATO));
					level.addFreshEntity(potato);
					if (context.player() != null) {
						context.player().sendOverlayMessage(Component.literal("Just a potato...?").withStyle(ChatFormatting.GRAY));
					}
				}
				case SURPRISE_REVERSE -> {
					level.playSound(null, origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5,
							SoundEvents.CREEPER_PRIMED, SoundSource.BLOCKS, 1.0F, 1.1F);
					if (context.player() != null) {
						context.player().sendOverlayMessage(Component.literal("TIMELINE REVERSED!").withStyle(ChatFormatting.RED));
					}
				}
				case CHAOS_ARENA_RING -> {
					if (config.allowGriefing()) {
						new BlockTransmuteEffect(List.of(resolveBlock(twist.twistBlock())), "ring", 5, false, ProceduralAnchor.BLOCK, BlockPos.ZERO)
								.execute(context);
					}
				}
				case SKY_SHIFT -> {
					if (config.allowGriefing() && level.isInWorldBounds(origin)) {
						BlockState existing = level.getBlockState(origin);
						if (existing.isAir() || BlockTransmuteEffect.canSafelyTransmute(level, origin, existing, true)) {
							level.setBlock(origin, Blocks.SLIME_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
						}
					}
				}
				case BOUNCY_REALITY -> {
					new TemporaryAttributeEffect("gravity", -0.5, "add_multiplied_base", 120, "all_nearby", 8.0, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(context);
					new TemporaryAttributeEffect("bounciness", 0.7, "add_value", 120, "all_nearby", 8.0, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(context);
				}
				default -> {
				}
			}
		}
	}

	private static void schedulePostMutator(
			ProceduralRecipe recipe,
			ProceduralRecipe.TwistSpec twist,
			int delayTicks,
			ProceduralContext context,
			ProceduralConfig config
	) {
		ActiveChaosManager.schedule(context.level(), delayTicks, () -> {
			switch (twist.type()) {
				// Classic v1 twists
				case ECHO_MUTATION -> {
					if (!recipe.stages().isEmpty()) {
						runStage(recipe.stages().getFirst(), context, recipe);
					}
				}
				case FAKEOUT_PAUSE -> new CursedLootDropEffect(
						List.of(resolveItem(twist.twistItem())),
						resolveEnchantment(context, recipe.theme().enchantment()),
						3,
						4,
						false,
						Optional.of("Fakeout Jackpot!"),
						Optional.of("Seed #" + Long.toHexString(recipe.seed()).toUpperCase(Locale.ROOT)),
						"pinata",
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
				case PINATA_GUARDIAN -> new MobTotemEffect(
						List.of(resolveEntity(twist.twistEntity())),
						1.2F,
						true,
						true,
						Optional.of(resolveItem(twist.twistItem())),
						resolveEnchantment(context, recipe.theme().enchantment()),
						resolveMobEffect(recipe.theme().mobEffect()),
						Optional.of("Chaos Guardian"),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
				case ARENA_FLOOR -> {
					if (config.allowGriefing()) {
						new BlockTransmuteEffect(
								List.of(resolveBlock(twist.twistBlock()), resolveBlock(recipe.theme().secondaryBlock())),
								"ring",
								5,
								false,
								ProceduralAnchor.BLOCK,
								BlockPos.ZERO
						).execute(context);
					}
				}
				case SWIRL_FINALE -> new GravityWellEffect(
						"orbital_swirl",
						8.0,
						0.25,
						60,
						resolveParticle(recipe.theme().particle()),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
				case LUCKY_CASCADE -> new ChainReactionEffect(
						"fireworks",
						3,
						7,
						2.0,
						Optional.of(resolveBlock(twist.twistBlock())),
						resolveParticle(recipe.theme().particle()),
						resolveSound(recipe.theme().sound()),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
				// Expanded v2 mutators
				case ECHO_ESCALATION -> {
					if (!recipe.stages().isEmpty()) {
						runStage(recipe.stages().getFirst(), context.withPos(context.pos().offset(0, 0, 3)), recipe);
					}
				}
				case PINATA_CURSE -> new EntityMutatorEffect(
						"pinata_curse", 12.0, Optional.of(resolveItem(twist.twistItem())), Optional.empty(), ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context);
				case MIDAS_AFTERSHOCK -> {
					if (config.allowGriefing()) {
						new WorldAnomalyEffect(
								"midas_footsteps", 100, List.of(resolveBlock(twist.twistBlock())),
								resolveParticle(recipe.theme().particle()), ProceduralAnchor.PLAYER, BlockPos.ZERO
						).execute(context);
					}
				}
				case VORTEX_CONVERGENCE -> new GravityWellEffect(
						"orbital_swirl", 8.0, 0.25, 60, resolveParticle(recipe.theme().particle()), ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context);
				case CHAIN_MYSTERY_BLOCK -> {
					if (config.allowGriefing()) {
						BlockPos placePos = context.pos();
						if (!context.level().isInWorldBounds(placePos)) {
							return;
						}
						BlockState existing = context.level().getBlockState(placePos);
						if (!existing.isAir() && !BlockTransmuteEffect.canSafelyTransmute(context.level(), placePos, existing, true)) {
							placePos = placePos.east();
							if (!context.level().isInWorldBounds(placePos)) {
								return;
							}
							existing = context.level().getBlockState(placePos);
						}
						if (existing.isAir() || BlockTransmuteEffect.canSafelyTransmute(context.level(), placePos, existing, true)) {
							context.level().setBlock(placePos, ModChaosBlocks.CHAOS_LUCKY_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
							if (context.level().getBlockEntity(placePos) instanceof ChaosLuckyBlockEntity be) {
								String childCode = "#" + RollCode.fromExecution(twist.childSeed(), recipe.luck(), config).format();
								be.setChaosData(new ChaosBlockData(recipe.luck(), Optional.of(recipe.algorithmId())));
								be.setChaosSeed(childCode);
							}
						}
					}
				}
				// Vanilla Alchemy v3 pure-vanilla twists
				case FIREWORK_FINALE -> new VanillaSpectacleEffect(
						"firework_salute",
						6,
						recipe.theme().primaryColor(),
						recipe.theme().secondaryColor(),
						recipe.theme().fireworkShape(),
						List.of(),
						List.of(resolveBlock(twist.twistBlock())),
						resolveItem(twist.twistItem()),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
				case POTION_SHOWER -> new VanillaSpectacleEffect(
						"potion_shower",
						4,
						recipe.theme().primaryColor(),
						recipe.theme().secondaryColor(),
						recipe.theme().fireworkShape(),
						resolveEffectHolders(recipe.theme().mobEffect(), recipe.theme().secondaryMobEffect()),
						List.of(),
						resolveItem(twist.twistItem()),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
				case DYED_BUNDLE_GIFT -> new VanillaStashEffect(
						"dyed_bundle",
						recipe.theme().primaryColor(),
						List.of(resolveItem(twist.twistItem()), resolveItem(recipe.theme().primaryItem())),
						resolveBlock(twist.twistBlock()),
						Optional.of(recipe.theme().enchantment()),
						resolveEffectHolders(recipe.theme().mobEffect(), null),
						false,
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
				case JUKEBOX_ENCORE -> {
					if (config.allowGriefing()) {
						new RedstoneContraptionEffect(
								"jukebox_shrine",
								List.of(resolveBlock(twist.twistBlock()), resolveBlock(recipe.theme().secondaryBlock())),
								resolveItem(twist.twistItem()),
								resolveMobEffect(recipe.theme().mobEffect()),
								Optional.of(recipe.theme().jukeboxSong()),
								resolveEntity(twist.twistEntity()),
								recipe.theme().primaryColor(),
								recipe.theme().secondaryColor(),
								recipe.theme().fireworkShape(),
								ProceduralAnchor.BLOCK,
								BlockPos.ZERO
						).execute(context);
					} else {
						new ComponentRelicEffect(
								"music_relic",
								Items.AMETHYST_SHARD,
								Optional.empty(),
								List.of(recipe.theme().enchantment()),
								2,
								List.of(),
								recipe.theme().themeAttribute(),
								0.3,
								"add_multiplied_base",
								recipe.theme().primaryColor(),
								Optional.of(recipe.theme().jukeboxSong()),
								List.of(),
								Optional.of("Encore Shard"),
								ProceduralAnchor.BLOCK,
								BlockPos.ZERO
						).execute(context);
					}
				}
				case CUSTOM_TWIST -> {
					if (twist.customTwist().isPresent()) {
						ProceduralRecipe.CustomTwistData ct = twist.customTwist().get();
						executeCustomJsonEffects(ct.twistId(), ct.resolvedEffects(), context);
					}
				}
				default -> {
				}
			}
		});
	}

	private static void playThemeCue(ProceduralRecipe.ThemeVariables theme, ProceduralContext context) {
		new ParticlesEffect(resolveParticle(theme.particle()), 18, 0.75, 0.08, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(context);
		new SoundEffect(resolveSound(theme.sound()), 0.9F, 1.0F, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(context);
	}

	private static void runStage(ProceduralRecipe.StageSpec stage, ProceduralContext context, ProceduralRecipe recipe) {
		switch (stage) {
			case ProceduralRecipe.StructureStage s -> {
				List<Block> blocks = s.palette().stream().map(ProceduralExecutor::resolveBlock).toList();
				new ProceduralStructureEffect(
						s.templateId().isPresent() ? "template" : "parametric",
						s.templateId(),
						s.shape().name().toLowerCase(Locale.ROOT),
						blocks,
						s.size(),
						s.integrity(),
						s.rotateWithPlayer(),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.TransmuteStage t -> {
				List<Block> blocks = t.palette().stream().map(ProceduralExecutor::resolveBlock).toList();
				new BlockTransmuteEffect(blocks, t.pattern(), t.radius(), false, ProceduralAnchor.BLOCK, BlockPos.ZERO).execute(context);
			}
			case ProceduralRecipe.MobTotemStage m -> {
				List<EntityType<?>> types = m.stackEntities().stream().map(ProceduralExecutor::resolveEntity).toList();
				new MobTotemEffect(
						types,
						m.baseScale(),
						m.glowing(),
						m.armored(),
						Optional.of(resolveItem(m.gearItem())),
						resolveEnchantment(context, m.enchantment()),
						resolveMobEffect(m.potionEffect()),
						Optional.of(m.totemTitle()),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.CursedLootStage c -> {
				List<Item> items = c.items().stream().map(ProceduralExecutor::resolveItem).toList();
				new CursedLootDropEffect(
						items,
						resolveEnchantment(context, c.enchantment()),
						c.enchantLevel(),
						c.count(),
						c.glider(),
						c.funnyName() ? Optional.of(c.itemLabel()) : Optional.empty(),
						Optional.of("Chaos Seed #" + Long.toHexString(recipe.seed()).toUpperCase(Locale.ROOT)),
						c.launchPattern(),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.AttributeStage a -> new TemporaryAttributeEffect(
					a.attributeName(), a.amount(), a.operation(), a.durationTicks(), a.targetMode(),
					8.0, ProceduralAnchor.PLAYER, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.BlockFountainStage b -> {
				List<Block> blocks = b.blocks().stream().map(ProceduralExecutor::resolveBlock).toList();
				new BlockFountainEffect(
						blocks, b.count(), b.pattern(), b.speed(), b.hurtEntities(), b.floatMomentarily(),
						ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.GravityWellStage g -> new GravityWellEffect(
					g.mode(), g.radius(), g.strength(), g.durationTicks(),
					resolveParticle(g.particle()), ProceduralAnchor.BLOCK, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.PositionSwapStage p -> new PositionSwapEffect(
					p.mode(), p.maxDistance(), p.placeSlimePad(), ProceduralAnchor.PLAYER, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.WeatherSkyStage w -> new WeatherAndSkyEffect(
					w.weather(), 2400, w.timeShift(), w.lightningCount(), ProceduralAnchor.BLOCK, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.LingeringZoneStage l -> {
				List<Holder<MobEffect>> effects = l.effects().stream()
						.map(ProceduralExecutor::resolveMobEffect)
						.flatMap(Optional::stream)
						.toList();
				new LingeringZoneEffect(
						effects, l.count(), l.radius(), l.durationTicks(), l.amplifier(),
						resolveParticle(l.particle()), l.pattern(), ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.ChainReactionStage r -> new ChainReactionEffect(
					r.waveEffect(), r.waves(), r.intervalTicks(), r.radiusStep(),
					Optional.of(resolveBlock(r.block())), resolveParticle(r.particle()),
					resolveSound(r.sound()), ProceduralAnchor.BLOCK, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.InventoryTrickStage i -> new InventoryTrickEffect(
					i.mode(), Optional.of(resolveItem(i.noveltyItem())), i.count(), ProceduralAnchor.PLAYER, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.MobSwarmStage sw -> {
				List<EntityType<?>> types = sw.entities().stream().map(ProceduralExecutor::resolveEntity).toList();
				new MobSwarmEffect(
						types, sw.formation(), sw.count(), sw.scale(), sw.glowing(),
						Optional.of(resolveItem(sw.gearItem())),
						resolveEnchantment(context, sw.enchantment()),
						resolveMobEffect(sw.mobEffect()),
						ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.ProjectileBarrageStage pb -> new ProjectileBarrageEffect(
					pb.projectileKind(), pb.pattern(), pb.count(), pb.speed(), ProceduralAnchor.BLOCK, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.MimicContainerStage mc -> {
				List<Item> loot = mc.lootItems().stream().map(ProceduralExecutor::resolveItem).toList();
				new MimicContainerEffect(
						mc.barrel(), loot, resolveEnchantment(context, mc.enchantment()),
						mc.trapped(), mc.trapPayoff(), Optional.of(resolveEntity(mc.trapEntity())),
						ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.TimedChallengeStage tc -> new TimedChallengeEffect(
					tc.challengeKind(), tc.durationTicks(),
					Optional.of(resolveBlock(tc.coreBlock())),
					Optional.of(resolveItem(tc.rewardItem())),
					Optional.of(resolveEntity(tc.punishmentEntity())),
					ProceduralAnchor.PLAYER, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.WorldAnomalyStage wa -> {
				List<Block> blocks = wa.palette().stream().map(ProceduralExecutor::resolveBlock).toList();
				new WorldAnomalyEffect(
						wa.anomalyKind(), wa.durationTicks(), blocks,
						resolveParticle(wa.particle()), ProceduralAnchor.PLAYER, BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.ReactiveTrapStage rt -> new ReactiveTrapEffect(
					rt.triggerKind(), rt.durationTicks(),
					Optional.of(resolveBlock(rt.triggerBlockOrEntity())),
					Optional.of(resolveEntity(rt.triggerBlockOrEntity())),
					rt.payoffKind(),
					Optional.of(resolveItem(rt.payoffItem())),
					Optional.of(resolveEntity(rt.payoffEntity())),
					ProceduralAnchor.BLOCK, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.EntityMutatorStage em -> new EntityMutatorEffect(
					em.mutationKind(), em.radius(),
					Optional.of(resolveItem(em.propItem())),
					resolveMobEffect(em.mobEffect()),
					ProceduralAnchor.BLOCK, BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.LuckyRouletteStage lr -> {
				List<Block> previews = lr.previewBlocks().stream().map(ProceduralExecutor::resolveBlock).toList();
				new LuckyRouletteEffect(
						previews, lr.finalPayoff(),
						Optional.of(resolveBlock(lr.payoffBlock())),
						Optional.of(resolveItem(lr.payoffItem())),
						Optional.of(resolveEntity(lr.payoffEntity())),
						ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.ComponentRelicStage cr -> {
				List<Identifier> enchants = cr.secondaryEnchant().equals(cr.primaryEnchant())
						? List.of(cr.primaryEnchant())
						: List.of(cr.primaryEnchant(), cr.secondaryEnchant());
				new ComponentRelicEffect(
						cr.relicMode(),
						resolveItem(cr.baseItem()),
						Optional.of(resolveItem(cr.remainderItem())),
						enchants,
						cr.enchantLevel(),
						resolveEffectHolders(cr.primaryEffect(), cr.secondaryEffect()),
						cr.attributeName(),
						cr.attributeDelta(),
						cr.attributeOp(),
						cr.primaryColor(),
						Optional.of(cr.jukeboxSong()),
						List.of(cr.trimPattern(), cr.trimMaterial()),
						Optional.of(cr.itemLabel()),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.CustomTraderStage ct -> new CustomTraderEffect(
					Optional.of(ct.traderTitle()),
					Optional.of(resolveEntity(ct.mountEntity())),
					resolveBlock(ct.primaryBlock()),
					resolveItem(ct.primaryItem()),
					resolveItem(ct.secondaryItem()),
					resolveItem(ct.treasureItem()),
					Optional.of(ct.enchantment()),
					resolveEffectHolders(ct.mobEffect(), ct.secondaryEffect()),
					ct.primaryColor(),
					ct.luckTier(),
					ProceduralAnchor.BLOCK,
					BlockPos.ZERO
			).execute(context);
			case ProceduralRecipe.RedstoneContraptionStage rc -> {
				List<Block> blocks = rc.palette().stream().map(ProceduralExecutor::resolveBlock).toList();
				new RedstoneContraptionEffect(
						rc.contraptionMode(),
						blocks,
						resolveItem(rc.ammoItem()),
						resolveMobEffect(rc.mobEffect()),
						Optional.of(rc.jukeboxSong()),
						resolveEntity(rc.spawnerEntity()),
						rc.primaryColor(),
						rc.secondaryColor(),
						rc.fireworkShape(),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.VanillaStashStage vs -> {
				List<Item> loot = vs.items().stream().map(ProceduralExecutor::resolveItem).toList();
				new VanillaStashEffect(
						vs.stashMode(),
						vs.primaryColor(),
						loot,
						resolveBlock(vs.blockId()),
						Optional.of(vs.enchantment()),
						resolveEffectHolders(vs.primaryEffect(), vs.secondaryEffect()),
						true,
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.VanillaSpectacleStage vp -> {
				List<Block> blocks = vp.blocks().stream().map(ProceduralExecutor::resolveBlock).toList();
				new VanillaSpectacleEffect(
						vp.spectacleMode(),
						vp.count(),
						vp.primaryColor(),
						vp.secondaryColor(),
						vp.fireworkShape(),
						resolveEffectHolders(vp.primaryEffect(), vp.secondaryEffect()),
						blocks,
						resolveItem(vp.displayItem()),
						ProceduralAnchor.BLOCK,
						BlockPos.ZERO
				).execute(context);
			}
			case ProceduralRecipe.CustomStage cs ->
					executeCustomJsonEffects(cs.archetypeId(), cs.resolvedEffects(), context);
		}
	}

	private static void executeCustomJsonEffects(
			Identifier sourceId,
			List<JsonElement> rawEffects,
			ProceduralContext context
	) {
		if (rawEffects == null || rawEffects.isEmpty()) {
			return;
		}
		if (context.depth() >= ProceduralContext.MAX_DEPTH) {
			ProceduralLuckyBlocks.LOGGER.warn("Aborted custom procedural stage/twist {} at {}: max depth {} exceeded",
					sourceId, context.pos(), ProceduralContext.MAX_DEPTH);
			return;
		}
		var ops = context.level().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		ProceduralContext next = context.withIncrementedDepth();
		int limit = Math.min(rawEffects.size(), 16);
		for (int i = 0; i < limit; i++) {
			final int idx = i;
			JsonElement element = rawEffects.get(i);
			var parsed = ProceduralEffect.CODEC.parse(ops, element);
			if (parsed.error().isPresent()) {
				ProceduralLuckyBlocks.LOGGER.warn("Failed decoding effect {}[{}]: {}",
						sourceId, idx, parsed.error().get().message());
				continue;
			}
			parsed.result().ifPresent(effect -> {
				try {
					effect.execute(next);
				} catch (Exception e) {
					ProceduralLuckyBlocks.LOGGER.error("Failed executing custom procedural effect {}[{}] at {}",
							sourceId, idx, next.pos(), e);
				}
			});
		}
	}

	private static List<Holder<MobEffect>> resolveEffectHolders(Identifier... ids) {
		var list = new java.util.ArrayList<Holder<MobEffect>>();
		for (Identifier id : ids) {
			if (id != null) {
				resolveMobEffect(id).ifPresent(holder -> {
					if (!list.contains(holder)) {
						list.add(holder);
					}
				});
			}
		}
		return List.copyOf(list);
	}

	private static Block resolveBlock(Identifier id) {
		return BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.GOLD_BLOCK);
	}

	private static Item resolveItem(Identifier id) {
		return BuiltInRegistries.ITEM.getOptional(id).orElse(Items.DIAMOND);
	}

	private static EntityType<?> resolveEntity(Identifier id) {
		return BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(EntityTypes.PIG);
	}

	private static Optional<Holder<MobEffect>> resolveMobEffect(Identifier id) {
		return BuiltInRegistries.MOB_EFFECT.get(id).map(ref -> (Holder<MobEffect>) ref);
	}

	private static Optional<Holder<Enchantment>> resolveEnchantment(ProceduralContext context, Identifier id) {
		return context.level().registryAccess().lookup(Registries.ENCHANTMENT)
				.flatMap(reg -> reg.get(ResourceKey.create(Registries.ENCHANTMENT, id)))
				.map(ref -> (Holder<Enchantment>) ref);
	}

	private static ParticleOptions resolveParticle(Identifier id) {
		return BuiltInRegistries.PARTICLE_TYPE.getOptional(id)
				.filter(ParticleOptions.class::isInstance)
				.map(ParticleOptions.class::cast)
				.orElse(ParticleTypes.PORTAL);
	}

	private static Holder<SoundEvent> resolveSound(Identifier id) {
		return BuiltInRegistries.SOUND_EVENT.get(id)
				.map(Holder.Reference::value)
				.map(BuiltInRegistries.SOUND_EVENT::wrapAsHolder)
				.orElseGet(() -> BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_CHIME));
	}
}
