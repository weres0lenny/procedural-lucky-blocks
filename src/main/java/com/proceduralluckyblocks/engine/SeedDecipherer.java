package com.proceduralluckyblocks.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.resources.Identifier;

public final class SeedDecipherer {
	public static final int COLOR_HEADER = 0xFFE599FF;
	public static final int COLOR_SECTION = 0xFF66E5FF;
	public static final int COLOR_NORMAL = 0xFFE8E8F0;
	public static final int COLOR_DIM = 0xFFA5A8B8;
	public static final int COLOR_GOOD = 0xFF70F57A;
	public static final int COLOR_BAD = 0xFFFF7272;
	public static final int COLOR_TWIST = 0xFFFFD460;

	public record Line(String text, int colorRgb) {
	}

	public record DecipheredReport(
			RollCode resolvedCode,
			ProceduralRecipe recipe,
			List<Line> lines,
			String plainText
	) {
	}

	private SeedDecipherer() {
	}

	public static int computeStageDelay(ProceduralRecipe.TimingPattern timing, int stageIndex) {
		return switch (timing) {
			case COUNTDOWN_DRAMA -> 15 + stageIndex * 12;
			case WAVE_BARRAGE, ESCALATING_CHAIN -> stageIndex * 10;
			case ECHO_DELAY -> stageIndex == 0 ? 0 : 20 + (stageIndex - 1) * 12;
			case INSTANT -> 0;
		};
	}

	public static DecipheredReport decipher(
			RollCode inputCode,
			int fallbackLuck,
			ProceduralConfig fallbackConfig,
			ProceduralCatalog.Snapshot catalog,
			String catalogSourceLabel
	) {
		return decipher(inputCode, fallbackLuck, fallbackConfig, catalog, catalogSourceLabel,
				ProceduralAlgorithm::builtinById, CustomContentSnapshot.EMPTY);
	}

	public static DecipheredReport decipher(
			RollCode inputCode,
			int fallbackLuck,
			ProceduralConfig fallbackConfig,
			ProceduralCatalog.Snapshot catalog,
			String catalogSourceLabel,
			Function<Identifier, ProceduralAlgorithm> algorithmResolver
	) {
		return decipher(inputCode, fallbackLuck, fallbackConfig, catalog, catalogSourceLabel,
				algorithmResolver, CustomContentSnapshot.EMPTY);
	}

	public static DecipheredReport decipher(
			RollCode inputCode,
			int fallbackLuck,
			ProceduralConfig fallbackConfig,
			ProceduralCatalog.Snapshot catalog,
			String catalogSourceLabel,
			Function<Identifier, ProceduralAlgorithm> algorithmResolver,
			CustomContentSnapshot customContent
	) {
		int luck = inputCode.luck().orElse(fallbackLuck);
		ProceduralConfig resolvedConfig = inputCode.toConfig(fallbackConfig);
		ProceduralAlgorithm algorithm = algorithmResolver.apply(resolvedConfig.algorithmId());
		ProceduralRecipe recipe = ProceduralPlanner.plan(
				inputCode.seed(), luck, resolvedConfig, catalog, algorithm, customContent
		);
		RollCode canonicalCode = RollCode.fromExecution(recipe.seed(), recipe.luck(), resolvedConfig);

		int effectiveLuck = ProceduralPlanner.effectiveLuck(luck, resolvedConfig);
		int luckColor = effectiveLuck >= 20 ? COLOR_GOOD : (effectiveLuck <= -20 ? COLOR_BAD : COLOR_NORMAL);
		String signedLuck = effectiveLuck > 0 ? "+" + effectiveLuck : Integer.toString(effectiveLuck);

		List<Line> lines = new ArrayList<>();
		lines.add(new Line("=== " + recipe.title() + " ===", COLOR_HEADER));
		lines.add(new Line("Roll Code: #" + canonicalCode.format(), COLOR_TWIST));
		lines.add(new Line("Generator: " + algorithm.displayName(), COLOR_SECTION));
		lines.add(new Line(
				"Luck: " + signedLuck + " (" + luckTierLabel(effectiveLuck) + ") | Chaos: "
						+ resolvedConfig.chaosLevel() + "/5 | Pacing: " + formatPacing(recipe.theme().timingPattern()),
				luckColor
		));

		lines.add(new Line("", COLOR_NORMAL));
		lines.add(new Line("-- How Luck Affects This Roll --", COLOR_SECTION));
		for (String explanation : describeLuckMechanics(effectiveLuck, resolvedConfig, algorithm)) {
			lines.add(new Line("  " + explanation, luckColor));
		}

		ProceduralRecipe.ThemeVariables theme = recipe.theme();
		lines.add(new Line("", COLOR_NORMAL));
		lines.add(new Line("-- Block Theme --", COLOR_SECTION));
		lines.add(new Line("  Blocks: " + prettyId(theme.primaryBlock()) + ", " + prettyId(theme.secondaryBlock()) + ", " + prettyId(theme.accentBlock()), COLOR_NORMAL));
		lines.add(new Line("  Items: " + prettyId(theme.primaryItem()) + " & " + prettyId(theme.secondaryItem()), COLOR_NORMAL));
		lines.add(new Line("  Mobs: " + prettyId(theme.primaryEntity()) + " & " + prettyId(theme.secondaryEntity()), COLOR_NORMAL));
		lines.add(new Line("  Magic: " + prettyId(theme.mobEffect()) + " effect & " + prettyId(theme.enchantment()) + " enchant", COLOR_NORMAL));
		if (algorithm.selection().rollExtendedTheme()) {
			lines.add(new Line("  Extras: " + prettyWord(theme.primaryColor()) + " & " + prettyWord(theme.secondaryColor())
					+ " colors | " + prettyWord(theme.fireworkShape()) + " fireworks | " + prettyId(theme.jukeboxSong()) + " music", COLOR_DIM));
		}

		boolean hasReverse = recipe.twists().stream().anyMatch(t -> t.type() == ProceduralRecipe.TwistType.SURPRISE_REVERSE);
		boolean hasFakeout = recipe.twists().stream().anyMatch(t -> t.type() == ProceduralRecipe.TwistType.FAKEOUT_BAIT);
		int baseShift = hasFakeout ? 30 : 0;

		lines.add(new Line("", COLOR_NORMAL));
		lines.add(new Line("-- What Happens (" + recipe.stages().size() + (recipe.stages().size() == 1 ? " step" : " steps") + ") --", COLOR_SECTION));
		int maxDelay = baseShift;
		for (int i = 0; i < recipe.stages().size(); i++) {
			int stageIdx = hasReverse ? (recipe.stages().size() - 1 - i) : i;
			int delay = baseShift + computeStageDelay(theme.timingPattern(), i);
			maxDelay = Math.max(maxDelay, delay);
			lines.add(new Line("  [" + (i + 1) + "] " + formatFriendlyTime(delay) + ": " + describeStage(recipe.stages().get(stageIdx)), COLOR_NORMAL));
		}

		lines.add(new Line("", COLOR_NORMAL));
		lines.add(new Line("-- Bonus Twists (" + recipe.twists().size() + ") --", COLOR_SECTION));
		if (recipe.twists().isEmpty()) {
			lines.add(new Line("  None for this seed", COLOR_DIM));
		} else {
			for (ProceduralRecipe.TwistSpec twist : recipe.twists()) {
				String prefix;
				if (isContinuousMutator(twist.type())) {
					prefix = "Throughout";
				} else if (isPreStageMutator(twist)) {
					prefix = "Before it starts";
				} else {
					prefix = formatFriendlyTime(maxDelay + twist.delayTicks());
				}
				lines.add(new Line("  " + prefix + ": " + describeTwist(twist), COLOR_TWIST));
			}
		}

		return new DecipheredReport(canonicalCode, recipe, List.copyOf(lines), joinPlainText(lines));
	}

	public static DecipheredReport compareAcrossLuck(
			long seed,
			ProceduralConfig fallbackConfig,
			ProceduralCatalog.Snapshot catalog,
			String catalogSourceLabel
	) {
		return compareAcrossLuck(seed, fallbackConfig, catalog, catalogSourceLabel,
				ProceduralAlgorithm::builtinById, CustomContentSnapshot.EMPTY);
	}

	public static DecipheredReport compareAcrossLuck(
			long seed,
			ProceduralConfig fallbackConfig,
			ProceduralCatalog.Snapshot catalog,
			String catalogSourceLabel,
			Function<Identifier, ProceduralAlgorithm> algorithmResolver
	) {
		return compareAcrossLuck(seed, fallbackConfig, catalog, catalogSourceLabel,
				algorithmResolver, CustomContentSnapshot.EMPTY);
	}

	public static DecipheredReport compareAcrossLuck(
			long seed,
			ProceduralConfig fallbackConfig,
			ProceduralCatalog.Snapshot catalog,
			String catalogSourceLabel,
			Function<Identifier, ProceduralAlgorithm> algorithmResolver,
			CustomContentSnapshot customContent
	) {
		int[] luckLevels = {-80, 0, 80};
		String[] labels = {"Unlucky (-80)", "Neutral (0)", "Lucky (+80)"};
		int[] colors = {COLOR_BAD, COLOR_TWIST, COLOR_GOOD};
		ProceduralAlgorithm algorithm = algorithmResolver.apply(fallbackConfig.algorithmId());

		List<Line> lines = new ArrayList<>();
		lines.add(new Line("=== How Luck Changes Seed #" + Long.toHexString(seed).toUpperCase(Locale.ROOT) + " ===", COLOR_HEADER));
		lines.add(new Line("Generator: " + algorithm.displayName(), COLOR_DIM));
		lines.add(new Line(algorithm.rng().saltWithLuck()
				? "Luck completely reshuffles this generator's outcomes at each luck level."
				: "Luck keeps the same event structure, but shifts rewards vs. hazards in your favor or against you.", COLOR_DIM));

		ProceduralRecipe neutralRecipe = null;
		for (int idx = 0; idx < luckLevels.length; idx++) {
			int l = luckLevels[idx];
			ProceduralRecipe r = ProceduralPlanner.plan(seed, l, fallbackConfig, catalog, algorithm, customContent);
			if (idx == 1) {
				neutralRecipe = r;
			}
			RollCode c = RollCode.fromExecution(seed, l, fallbackConfig);
			lines.add(new Line("", COLOR_NORMAL));
			lines.add(new Line("[" + labels[idx] + "] " + r.title() + " (#" + c.format() + ")", colors[idx]));
			lines.add(new Line("  Theme: " + prettyId(r.theme().primaryBlock()) + " | " + prettyId(r.theme().primaryItem())
					+ " | " + prettyId(r.theme().primaryEntity()), COLOR_NORMAL));
			for (int s = 0; s < r.stages().size(); s++) {
				int delay = computeStageDelay(r.theme().timingPattern(), s);
				lines.add(new Line("  - " + formatFriendlyTime(delay) + ": " + describeStage(r.stages().get(s)), COLOR_NORMAL));
			}
			String twistDesc = r.twists().isEmpty()
					? "None"
					: String.join(" + ", r.twists().stream().map(SeedDecipherer::describeTwist).toList());
			lines.add(new Line("  - Twists: " + twistDesc, COLOR_DIM));
		}

		RollCode defaultCode = RollCode.fromExecution(seed, 0, fallbackConfig);
		return new DecipheredReport(defaultCode, neutralRecipe, List.copyOf(lines), joinPlainText(lines));
	}

	private static boolean isContinuousMutator(ProceduralRecipe.TwistType type) {
		return type == ProceduralRecipe.TwistType.DOUBLE_VISION || type == ProceduralRecipe.TwistType.SOUND_CARNIVAL;
	}

	private static boolean isPreStageMutator(ProceduralRecipe.TwistSpec twist) {
		if (twist.type() == ProceduralRecipe.TwistType.CUSTOM_TWIST) {
			return twist.customTwist().map(ProceduralRecipe.CustomTwistData::preStage).orElse(false);
		}
		return twist.type() == ProceduralRecipe.TwistType.FAKEOUT_BAIT
				|| twist.type() == ProceduralRecipe.TwistType.SURPRISE_REVERSE
				|| twist.type() == ProceduralRecipe.TwistType.CHAOS_ARENA_RING
				|| twist.type() == ProceduralRecipe.TwistType.SKY_SHIFT
				|| twist.type() == ProceduralRecipe.TwistType.BOUNCY_REALITY;
	}

	private static List<String> describeLuckMechanics(
			int effLuck,
			ProceduralConfig config,
			ProceduralAlgorithm algorithm
	) {
		ProceduralAlgorithm.LuckRules luckRules = algorithm.luckRules();
		int threshold = luckRules.threshold();
		List<String> out = new ArrayList<>();
		if (effLuck >= threshold) {
			int blockPct = (int) Math.round(luckRules.blocks().luckyChance(effLuck) * 100);
			int mobPct = (int) Math.round(luckRules.entities().luckyChance(effLuck) * 100);
			out.add(String.format(Locale.ROOT, "Lucky roll (+%d): %d%% chance of valuable blocks/treasure and %d%% chance of friendly mobs & buffs.",
					effLuck, blockPct, mobPct));
			out.add("Favors helpful stat boosts, softer landings on sky drops, gliding gear, and clearer weather.");
		} else if (effLuck <= -threshold) {
			int blockPct = (int) Math.round(luckRules.blocks().unluckyChance(effLuck) * 100);
			int mobPct = (int) Math.round(luckRules.entities().unluckyChance(effLuck) * 100);
			out.add(String.format(Locale.ROOT, "Unlucky roll (%d): %d%% chance of hazards & trick blocks and %d%% chance of hostile mobs & debuffs.",
					effLuck, blockPct, mobPct));
			out.add(config.allowBosses() && effLuck <= luckRules.bossThreshold()
					? String.format(Locale.ROOT, "Boss ambush risk active (%d%% per mob roll), with harsh stat changes and trapped chests.",
							(int) Math.round(luckRules.bossChance() * 100))
					: "Harsh stat effects, trapped chests, and falling blocks are much more likely.");
		} else {
			out.add("Neutral luck: balanced mix of treasure, surprises, helpful effects, and hazards.");
		}
		return out;
	}

	private static String describeStage(ProceduralRecipe.StageSpec stage) {
		return switch (stage) {
			case ProceduralRecipe.StructureStage s -> {
				String what = s.templateId().isPresent()
						? "Spawns a '" + prettyId(s.templateId().get()) + "' structure"
						: "Builds a " + prettyWord(s.shape().name()) + " (" + s.size() + " blocks wide) out of " + joinPrettyIds(s.palette());
				yield s.integrity() < 0.99F ? what + " (" + Math.round(s.integrity() * 100) + "% intact)" : what;
			}
			case ProceduralRecipe.TransmuteStage t ->
					"Turns a nearby " + prettyWord(t.pattern()) + " (" + t.radius() + "-block radius) into " + joinPrettyIds(t.palette());
			case ProceduralRecipe.MobTotemStage m ->
					"Summons \"" + m.totemTitle() + "\", a stack of " + joinPrettyIds(m.stackEntities())
							+ (m.armored() ? " wearing " + prettyId(m.gearItem()) : "")
							+ (m.glowing() ? " (glowing)" : "");
			case ProceduralRecipe.CursedLootStage c ->
					"Launches " + c.count() + "x \"" + c.itemLabel() + "\" (" + joinPrettyIds(c.items()) + ")"
							+ " enchanted with " + prettyId(c.enchantment()) + " " + formatRoman(c.enchantLevel())
							+ (c.glider() ? " (Glider!)" : "");
			case ProceduralRecipe.AttributeStage a ->
					describeAttribute(a.attributeName(), a.amount(), a.operation(), a.targetMode(), a.durationTicks());
			case ProceduralRecipe.BlockFountainStage b -> {
				String base = switch (b.pattern()) {
					case "rain" -> "Rains down " + b.count() + " falling blocks (" + joinPrettyIds(b.blocks()) + ")";
					case "ring" -> "Launches a ring of " + b.count() + " falling blocks (" + joinPrettyIds(b.blocks()) + ")";
					case "spiral" -> "Launches a spiral of " + b.count() + " falling blocks (" + joinPrettyIds(b.blocks()) + ")";
					default -> "Erupts a fountain of " + b.count() + " falling blocks (" + joinPrettyIds(b.blocks()) + ")";
				};
				if (b.hurtEntities()) {
					base += " that hurt on impact";
				} else if (b.floatMomentarily()) {
					base += " that hover briefly in mid-air";
				}
				yield base;
			}
			case ProceduralRecipe.GravityWellStage g -> {
				String dur = formatDuration(g.durationTicks());
				yield switch (g.mode()) {
					case "anti_gravity" -> "Low-gravity zone lifts everything up for " + dur;
					case "repulsor" -> "Force field blasts nearby mobs and items away for " + dur;
					case "orbital_swirl" -> "Whirlpool spins everything around the block for " + dur;
					default -> "Gravity well pulls nearby mobs and items inward for " + dur;
				};
			}
			case ProceduralRecipe.PositionSwapStage p -> switch (p.mode()) {
				case "sky_drop" -> "Launches you high into the sky"
						+ (p.placeSlimePad() ? " with a Slime Block safety pad below" : " with Slow Falling");
				case "swap_nearest_entity" -> "Swaps your position with the nearest mob";
				case "spin_dizzy" -> "Spins your camera around and gives you a Dizzy hop";
				default -> "Randomly teleports you up to " + (int) Math.round(p.maxDistance()) + " blocks away";
			};
			case ProceduralRecipe.WeatherSkyStage w -> {
				String weatherText = switch (w.weather()) {
					case "clear" -> "Clears the sky";
					case "rain" -> "Starts a rainstorm";
					case "thunder" -> "Summons a thunderstorm";
					default -> "Changes the sky";
				};
				String timeText = w.timeShift().map(t -> {
					if (t <= 2000L) {
						return " to Morning";
					}
					if (t <= 8000L) {
						return " to Noon";
					}
					if (t <= 14500L) {
						return " to Sunset";
					}
					return " to Midnight";
				}).orElse("");
				String bolts = w.lightningCount() > 0 ? " with " + w.lightningCount() + " lightning strikes" : "";
				yield weatherText + timeText + bolts;
			}
			case ProceduralRecipe.LingeringZoneStage l ->
					"Leaves " + (l.count() == 1 ? "a lingering potion cloud" : l.count() + " lingering potion clouds")
							+ " (" + joinPrettyIds(l.effects()) + " " + formatRoman(l.amplifier() + 1) + ") for " + formatDuration(l.durationTicks());
			case ProceduralRecipe.ChainReactionStage r -> {
				String what = switch (r.waveEffect()) {
					case "lightning" -> "lightning strikes";
					case "wind_charge" -> "Wind Charge bursts";
					case "falling_blocks" -> prettyId(r.block()) + " showers";
					case "fireworks" -> "firework rings";
					default -> "sound & particle shockwaves";
				};
				yield "Triggers " + r.waves() + " expanding waves of " + what;
			}
			case ProceduralRecipe.InventoryTrickStage i -> switch (i.mode()) {
				case "shuffle_hotbar" -> "Safely shuffles the items in your hotbar";
				case "funny_hat" -> "Drops " + i.count() + "x " + prettyId(i.noveltyItem()) + " & fits you with a silly hat";
				default -> "Fountains " + i.count() + " decoy " + prettyId(i.noveltyItem()) + " items around you";
			};
			case ProceduralRecipe.MobSwarmStage sw ->
					"Spawns a swarm of " + sw.count() + " " + joinPrettyIds(sw.entities())
							+ switch (sw.formation()) {
						case "tiny_swarm" -> " (tiny & speedy)";
						case "parachute_drop" -> " dropping from above with Slow Falling";
						case "ambush_ring" -> " surrounding you";
						default -> " in a circle";
					};
			case ProceduralRecipe.ProjectileBarrageStage pb ->
					"Fires " + pb.count() + " " + switch (pb.projectileKind()) {
						case "evoker_fangs" -> "Evoker Fang jaws";
						case "shulker_bullet" -> "homing Shulker Bullets";
						case "fireball" -> "Fireballs";
						case "arrow_fan" -> "Arrows";
						case "snowball" -> "Snowballs";
						case "xp_bottle" -> "XP Bottles";
						case "firework" -> "Firework Rockets";
						default -> "Wind Charges";
					} + switch (pb.pattern()) {
						case "fountain_geyser" -> " upward like a geyser";
						case "sky_meteor" -> " raining from the sky";
						case "evoker_fang_lines" -> " in snapping lines";
						default -> " in a burst";
					};
			case ProceduralRecipe.MimicContainerStage mc -> {
				String container = mc.barrel() ? "Barrel" : "Chest";
				String loot = joinPrettyIds(mc.lootItems());
				if (!mc.trapped()) {
					yield "Places a Treasure " + container + " filled with " + loot;
				}
				String trapDesc = switch (mc.trapPayoff()) {
					case "wind_burst" -> "a Wind Charge trap";
					case "jackpot_scatter" -> "a surprise jackpot pop";
					default -> "a hidden " + prettyId(mc.trapEntity()) + " ambush";
				};
				yield "Places a Trapped " + container + " hiding " + loot + " (opening triggers " + trapDesc + ")";
			}
			case ProceduralRecipe.TimedChallengeStage tc -> {
				String dur = formatDuration(tc.durationTicks());
				String challenge = switch (tc.challengeKind()) {
					case "break_the_core" -> "Break the " + prettyId(tc.coreBlock()) + " within " + dur;
					case "dont_touch_floor" -> "Stay off the ground for " + dur;
					case "hot_potato_run" -> "Keep moving for " + dur;
					default -> "Stand completely still for " + dur;
				};
				yield "Challenge: " + challenge + " -> Win " + prettyId(tc.rewardItem())
						+ " (Fail: spawns " + prettyId(tc.punishmentEntity()) + ")";
			}
			case ProceduralRecipe.WorldAnomalyStage wa -> {
				String dur = formatDuration(wa.durationTicks());
				yield switch (wa.anomalyKind()) {
					case "midas_footsteps" -> "For " + dur + ", blocks you walk on turn into " + joinPrettyIds(wa.palette());
					case "item_magnet_storm" -> "For " + dur + ", nearby dropped items zip straight to you";
					case "gravity_pulse" -> "For " + dur + ", pulsing shockwaves bounce nearby mobs";
					case "phantom_prank" -> "Plays a spooky Warden fakeout, then surprises you with cookies";
					default -> "For " + dur + ", walking leaves a glowing trail of particles & hops";
				};
			}
			case ProceduralRecipe.ReactiveTrapStage rt -> {
				String dur = formatDuration(rt.durationTicks());
				String trigger = switch (rt.triggerKind()) {
					case "on_block_break" -> "bait " + prettyId(rt.triggerBlockOrEntity()) + " (triggers when mined within " + dur + ")";
					case "on_mob_death" -> "marked " + prettyId(rt.triggerBlockOrEntity()) + " (triggers when defeated)";
					default -> "hidden pressure mines (armed for " + dur + ")";
				};
				String payoff = switch (rt.payoffKind()) {
					case "loot_jackpot" -> "drops " + prettyId(rt.payoffItem());
					case "heal_buff" -> "heals & buffs you";
					case "mini_explosion" -> "sets off a blast";
					case "mob_ambush" -> "spawns " + prettyId(rt.payoffEntity());
					default -> "sets off Wind Bursts";
				};
				yield "Trap: Places " + trigger + " -> " + payoff;
			}
			case ProceduralRecipe.EntityMutatorStage em -> switch (em.mutationKind()) {
				case "shrink_frenzy" -> "Shrinks nearby mobs to half size & makes them super fast";
				case "titan_growth" -> "Turns nearby mobs into giants";
				case "bouncy_party" -> "Makes nearby mobs super bouncy";
				case "pinata_curse" -> "Turns nearby mobs into loot pinatas dropping " + prettyId(em.propItem());
				case "sky_launch" -> "Launches nearby mobs into the sky with Slow Falling";
				default -> "Gives every nearby mob a silly " + prettyId(em.propItem()) + " hat";
			};
			case ProceduralRecipe.LuckyRouletteStage lr ->
					"Spins a prize wheel block (" + joinPrettyIds(lr.previewBlocks()) + ") that lands on "
							+ switch (lr.finalPayoff()) {
						case "mob_totem" -> "a " + prettyId(lr.payoffEntity()) + " totem";
						case "mini_fountain" -> "a fountain of " + prettyId(lr.payoffBlock());
						case "mystery_buff" -> "a mystery buff burst";
						default -> "a " + prettyId(lr.payoffItem()) + " jackpot";
					};
			case ProceduralRecipe.ComponentRelicStage cr -> switch (cr.relicMode()) {
				case "edible_relic" -> "Drops an edible \"" + cr.itemLabel() + "\" (" + prettyId(cr.baseItem())
						+ ") that grants " + prettyId(cr.primaryEffect());
				case "totem_relic" -> "Drops a Totem-blessed \"" + cr.itemLabel() + "\" that saves you from death";
				case "wearable_charm" -> "Drops a wearable head charm \"" + cr.itemLabel() + "\"";
				case "attribute_tool" -> "Drops a custom weapon/glider \"" + cr.itemLabel() + "\"";
				case "custom_brew" -> "Drops a custom splash potion \"" + cr.itemLabel() + "\" ("
						+ prettyId(cr.primaryEffect()) + " & " + prettyId(cr.secondaryEffect()) + ")";
				case "trimmed_gear" -> "Drops dyed & trimmed armor \"" + cr.itemLabel() + "\" ("
						+ prettyWord(cr.primaryColor()) + ", " + prettyId(cr.trimPattern()) + " trim)";
				case "music_relic" -> "Drops a musical relic \"" + cr.itemLabel() + "\" that plays " + prettyId(cr.jukeboxSong());
				default -> "Drops custom relic \"" + cr.itemLabel() + "\"";
			};
			case ProceduralRecipe.CustomTraderStage ct ->
					"Spawns Wandering Trader \"" + ct.traderTitle() + "\" riding a " + prettyId(ct.mountEntity())
							+ " offering " + prettyId(ct.primaryItem()) + ", " + prettyId(ct.treasureItem()) + ", and custom brews";
			case ProceduralRecipe.RedstoneContraptionStage rc -> switch (rc.contraptionMode()) {
				case "dispenser_burst" -> "Builds an auto-firing 4-way Dispenser turret loaded with " + prettyId(rc.ammoItem());
				case "jukebox_shrine" -> "Builds a Jukebox Shrine playing " + prettyId(rc.jukeboxSong()) + " with Note Blocks";
				case "slime_launcher" -> "Builds a Redstone Slime Block launch pad that catapults you skyward";
				case "tnt_disguise_salute" -> "Spawns an Illusion TNT block that turns into colorful fireworks";
				case "mob_spawner_altar" -> "Places a Trial/Mob Spawner altar summoning " + prettyId(rc.spawnerEntity());
				default -> "Builds a Redstone contraption";
			};
			case ProceduralRecipe.VanillaStashStage vs -> switch (vs.stashMode()) {
				case "dyed_bundle" -> "Drops a " + prettyWord(vs.primaryColor()) + " Bundle packed with " + joinPrettyIds(vs.items());
				case "shulker_box_drop" -> "Drops a " + prettyWord(vs.primaryColor()) + " Shulker Box filled with " + joinPrettyIds(vs.items());
				case "minecart_convoy" -> "Spawns a Chest Minecart train carrying " + joinPrettyIds(vs.items());
				case "decorated_pot_trio" -> "Places 3 Decorated Pots hiding " + joinPrettyIds(vs.items());
				default -> "Creates a stash with " + joinPrettyIds(vs.items());
			};
			case ProceduralRecipe.VanillaSpectacleStage vp -> switch (vp.spectacleMode()) {
				case "firework_salute" -> "Launches " + vp.count() + " " + prettyWord(vp.primaryColor()) + " "
						+ prettyWord(vp.fireworkShape()) + " fireworks";
				case "potion_shower" -> "Showers " + vp.count() + " splash potions (" + prettyId(vp.primaryEffect()) + ")";
				case "tipped_arrow_ring" -> "Shoots a ring of " + vp.count() + " tipped arrows (" + prettyId(vp.primaryEffect()) + ")";
				case "display_sculpture" -> "Summons a floating crystal centerpiece displaying " + prettyId(vp.displayItem());
				default -> "Triggers a visual spectacle";
			};
			case ProceduralRecipe.CustomStage cs ->
					cs.resolvedDescription().isBlank()
							? "Custom event: " + cs.displayName()
							: cs.displayName() + " — " + cs.resolvedDescription();
		};
	}

	private static String describeTwist(ProceduralRecipe.TwistSpec twist) {
		if (twist.type() == ProceduralRecipe.TwistType.CUSTOM_TWIST && twist.customTwist().isPresent()) {
			ProceduralRecipe.CustomTwistData ct = twist.customTwist().get();
			return ct.resolvedDescription().isBlank()
					? ct.displayName()
					: ct.displayName() + " — " + ct.resolvedDescription();
		}
		return switch (twist.type()) {
			// Classic v1 twists
			case ECHO_MUTATION -> "Echoes and repeats Step 1 one more time";
			case FAKEOUT_PAUSE -> "Fools you with a pause, then bursts enchanted " + prettyId(twist.twistItem()) + " pinata loot";
			case PINATA_GUARDIAN -> "Spawns a Chaos Guardian (" + prettyId(twist.twistEntity()) + ") carrying enchanted " + prettyId(twist.twistItem());
			case ARENA_FLOOR -> "Turns a ring around the floor into " + prettyId(twist.twistBlock());
			case SWIRL_FINALE -> "Whirlpool spins nearby mobs and items";
			case LUCKY_CASCADE -> "Launches 3 expanding rings of fireworks";
			// Expanded v2 mutators
			case DOUBLE_VISION -> "Every step happens twice — once here and once 5 blocks east";
			case FAKEOUT_BAIT -> "Drops a lone potato decoy, then waits 1.5s before starting the real surprise";
			case ECHO_ESCALATION -> "Echoes Step 1 three blocks over";
			case PINATA_CURSE -> "Defeating nearby mobs makes them burst into " + prettyId(twist.twistItem());
			case MIDAS_AFTERSHOCK -> "For 5s, your footsteps turn the ground into " + prettyId(twist.twistBlock());
			case BOUNCY_REALITY -> "Gives everyone low Moon Gravity & super bounciness for 6s";
			case SKY_SHIFT -> "Builds a Slime landing pad and runs all steps 4 blocks up in the air";
			case SOUND_CARNIVAL -> "Plays rising musical notes on every step";
			case CHAIN_MYSTERY_BLOCK -> "Spawns a bonus seeded Chaos Lucky Block (#"
					+ Long.toHexString(twist.childSeed()).toUpperCase(Locale.ROOT) + ")!";
			case CHAOS_ARENA_RING -> "Draws a " + prettyId(twist.twistBlock()) + " arena ring around the block";
			case VORTEX_CONVERGENCE -> "Orbital vortex pulls nearby mobs and loot inward";
			case SURPRISE_REVERSE -> "Plays a Creeper hiss and runs all steps in reverse order!";
			// Vanilla Alchemy v3 pure-vanilla twists
			case FIREWORK_FINALE -> "Launches a 6-rocket themed firework salute";
			case POTION_SHOWER -> "Splashes a fan of themed potions into the air";
			case DYED_BUNDLE_GIFT -> "Drops a bonus dyed Bundle stuffed with " + prettyId(twist.twistItem());
			case JUKEBOX_ENCORE -> "Adds a musical Jukebox encore shrine or song shard";
			case CUSTOM_TWIST -> "Custom twist";
		};
	}

	private static String describeAttribute(String attrName, double amount, String op, String targetMode, int durationTicks) {
		String who = switch (targetMode) {
			case "target" -> "the target";
			case "nearby_living" -> "nearby mobs";
			case "all_nearby" -> "everyone nearby";
			default -> "you";
		};
		String dur = formatDuration(durationTicks);
		String pct = Math.abs(Math.round(amount * 100.0)) + "%";
		boolean percentOp = !"add_value".equalsIgnoreCase(op);
		String clean = attrName == null ? "" : attrName.toLowerCase(Locale.ROOT);
		if (clean.contains(":")) {
			clean = clean.substring(clean.indexOf(':') + 1);
		}
		return switch (clean) {
			case "scale" -> (amount >= 0 ? "Makes " + who + " " + pct + " bigger" : "Shrinks " + who + " by " + pct) + " for " + dur;
			case "gravity" -> (amount < 0 ? "Gives " + who + " low Moon Gravity" : "Makes gravity heavier for " + who) + " for " + dur;
			case "bounciness" -> "Makes " + who + " super bouncy for " + dur;
			case "jump_strength" -> (amount >= 0 ? "Boosts" : "Lowers") + " jump height for " + who + (percentOp ? " by " + pct : "") + " for " + dur;
			case "movement_speed" -> (amount >= 0 ? "Speeds up " : "Slows down ") + who + (percentOp ? " by " + pct : "") + " for " + dur;
			case "step_height" -> "Lets " + who + " walk straight up taller ledges for " + dur;
			case "block_interaction_range", "entity_interaction_range" ->
					(amount >= 0 ? "Extends reach" : "Shortens reach") + " for " + who + " for " + dur;
			case "attack_knockback" -> "Gives " + who + " mega knockback hits for " + dur;
			case "mining_efficiency" -> (amount >= 0 ? "Supercharges mining speed" : "Slows down mining") + " for " + who + " for " + dur;
			case "friction_modifier" -> "Makes the ground super slippery for " + who + " for " + dur;
			case "safe_fall_distance" -> "Cushions high falls for " + who + " for " + dur;
			case "max_health" -> (amount >= 0 ? "Boosts" : "Lowers") + " max health for " + who + " for " + dur;
			default -> "Changes " + prettyWord(clean) + " for " + who + " for " + dur;
		};
	}

	private static String luckTierLabel(int effLuck) {
		if (effLuck >= 50) {
			return "Very Lucky";
		}
		if (effLuck >= 10) {
			return "Lucky";
		}
		if (effLuck <= -50) {
			return "Very Unlucky";
		}
		if (effLuck <= -10) {
			return "Unlucky";
		}
		return "Neutral";
	}

	private static String formatPacing(ProceduralRecipe.TimingPattern timing) {
		return switch (timing) {
			case INSTANT -> "All at once";
			case COUNTDOWN_DRAMA -> "Suspense countdown";
			case WAVE_BARRAGE -> "Wave after wave";
			case ECHO_DELAY -> "Double beat";
			case ESCALATING_CHAIN -> "Speeding up";
		};
	}

	private static String formatFriendlyTime(int ticks) {
		if (ticks <= 0) {
			return "Right away";
		}
		return "After " + formatDuration(ticks);
	}

	private static String formatDuration(int ticks) {
		if (ticks % 20 == 0) {
			return (ticks / 20) + "s";
		}
		return String.format(Locale.ROOT, "%.1fs", ticks / 20.0);
	}

	private static String formatRoman(int level) {
		return switch (level) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			case 6 -> "VI";
			default -> Integer.toString(Math.max(1, level));
		};
	}

	private static String joinPrettyIds(List<Identifier> ids) {
		List<String> names = new ArrayList<>(ids.size());
		for (Identifier id : ids) {
			names.add(prettyId(id));
		}
		return String.join(", ", names);
	}

	private static String prettyId(Identifier id) {
		if (id == null) {
			return "Mystery";
		}
		String path = id.getPath();
		int slash = path.lastIndexOf('/');
		if (slash >= 0 && slash + 1 < path.length()) {
			path = path.substring(slash + 1);
		}
		if (path.contains(".")) {
			path = path.substring(path.lastIndexOf('.') + 1);
		}
		String pretty = prettyWord(path);
		return "minecraft".equals(id.getNamespace()) ? pretty : id.getNamespace() + ": " + pretty;
	}

	private static String prettyWord(String raw) {
		if (raw == null || raw.isBlank()) {
			return "";
		}
		String[] parts = raw.trim().toLowerCase(Locale.ROOT).split("[_\\s]+");
		StringBuilder sb = new StringBuilder();
		for (String part : parts) {
			if (part.isEmpty()) {
				continue;
			}
			if (!sb.isEmpty()) {
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.toString();
	}

	private static String joinPlainText(List<Line> lines) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < lines.size(); i++) {
			if (i > 0) {
				sb.append('\n');
			}
			sb.append(lines.get(i).text());
		}
		return sb.toString();
	}
}
