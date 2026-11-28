package com.proceduralluckyblocks.engine;

import com.google.gson.JsonElement;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record ProceduralRecipe(
		long seed,
		int luck,
		int chaosLevel,
		Identifier algorithmId,
		String title,
		String summary,
		PaletteStrategy paletteStrategy,
		ThemeVariables theme,
		List<StageSpec> stages,
		List<TwistSpec> twists
) {
	public enum StageCategory {
		STRUCTURES("structures"),
		BLOCKS("blocks"),
		ENTITIES("entities"),
		ITEMS("items"),
		ATTRIBUTES("attributes"),
		EFFECTS("effects"),
		PHYSICS("physics"),
		WEATHER("weather"),
		CHAIN("chain"),
		TRICKS("tricks"),
		CHALLENGES("challenges"),
		ANOMALIES("anomalies");

		private final String id;

		StageCategory(String id) {
			this.id = id;
		}

		public String id() {
			return id;
		}
	}

	public enum SpatialPattern {
		POINT,
		RING,
		SPIRAL,
		GRID,
		TOWER,
		SCATTER
	}

	public enum TimingPattern {
		INSTANT,
		COUNTDOWN_DRAMA,
		WAVE_BARRAGE,
		ECHO_DELAY,
		ESCALATING_CHAIN
	}

	public enum PaletteStrategy {
		UNIFIED,
		DUAL_CONTRAST,
		ESCALATING_CHAOS
	}

	public enum StructureShape {
		PILLAR,
		DOME,
		PYRAMID,
		CAGE,
		CHECKERBOARD,
		SPIRAL_STAIRCASE,
		FLOATING_ISLAND,
		RING_ARENA,
		BRIDGE_CROSS,
		SHRINE,
		HOLLOW_ROOM,
		METEOR_CRATER
	}

	public enum TwistType {
		// Classic v1 twists
		ECHO_MUTATION,
		FAKEOUT_PAUSE,
		PINATA_GUARDIAN,
		ARENA_FLOOR,
		SWIRL_FINALE,
		LUCKY_CASCADE,
		// Expanded v2 mutators
		DOUBLE_VISION,
		FAKEOUT_BAIT,
		ECHO_ESCALATION,
		PINATA_CURSE,
		MIDAS_AFTERSHOCK,
		BOUNCY_REALITY,
		SKY_SHIFT,
		SOUND_CARNIVAL,
		CHAIN_MYSTERY_BLOCK,
		CHAOS_ARENA_RING,
		VORTEX_CONVERGENCE,
		SURPRISE_REVERSE,
		// Vanilla Alchemy v3 pure-vanilla twists
		FIREWORK_FINALE,
		POTION_SHOWER,
		DYED_BUNDLE_GIFT,
		JUKEBOX_ENCORE,
		// Datapack or Java addon custom twist
		CUSTOM_TWIST
	}

	public record ThemeVariables(
			Identifier primaryBlock,
			Identifier secondaryBlock,
			Identifier accentBlock,
			Identifier primaryItem,
			Identifier secondaryItem,
			Identifier primaryEntity,
			Identifier secondaryEntity,
			Identifier mobEffect,
			Identifier enchantment,
			Identifier particle,
			Identifier sound,
			SpatialPattern spatialPattern,
			TimingPattern timingPattern,
			Identifier secondaryMobEffect,
			Identifier secondaryEnchantment,
			String primaryColor,
			String secondaryColor,
			String themeAttribute,
			String fireworkShape,
			Identifier jukeboxSong,
			Identifier trimPattern,
			Identifier trimMaterial
	) {
		public ThemeVariables(
				Identifier primaryBlock,
				Identifier secondaryBlock,
				Identifier accentBlock,
				Identifier primaryItem,
				Identifier secondaryItem,
				Identifier primaryEntity,
				Identifier secondaryEntity,
				Identifier mobEffect,
				Identifier enchantment,
				Identifier particle,
				Identifier sound,
				SpatialPattern spatialPattern,
				TimingPattern timingPattern
		) {
			this(
					primaryBlock,
					secondaryBlock,
					accentBlock,
					primaryItem,
					secondaryItem,
					primaryEntity,
					secondaryEntity,
					mobEffect,
					enchantment,
					particle,
					sound,
					spatialPattern,
					timingPattern,
					mobEffect,
					enchantment,
					"cyan",
					"magenta",
					"jump_strength",
					"star",
					Identifier.withDefaultNamespace("pigstep"),
					Identifier.withDefaultNamespace("wild"),
					Identifier.withDefaultNamespace("amethyst")
			);
		}
	}

	public record CustomTwistData(
			Identifier twistId,
			String displayName,
			String resolvedDescription,
			boolean preStage,
			List<JsonElement> resolvedEffects
	) {
	}

	public record TwistSpec(
			TwistType type,
			int delayTicks,
			Identifier twistBlock,
			Identifier twistEntity,
			Identifier twistItem,
			long childSeed,
			Optional<CustomTwistData> customTwist
	) {
		public TwistSpec(
				TwistType type,
				int delayTicks,
				Identifier twistBlock,
				Identifier twistEntity,
				Identifier twistItem,
				long childSeed
		) {
			this(type, delayTicks, twistBlock, twistEntity, twistItem, childSeed, Optional.empty());
		}
	}

	public sealed interface StageSpec permits
			StructureStage,
			TransmuteStage,
			MobTotemStage,
			CursedLootStage,
			AttributeStage,
			BlockFountainStage,
			GravityWellStage,
			PositionSwapStage,
			WeatherSkyStage,
			LingeringZoneStage,
			ChainReactionStage,
			InventoryTrickStage,
			MobSwarmStage,
			ProjectileBarrageStage,
			MimicContainerStage,
			TimedChallengeStage,
			WorldAnomalyStage,
			ReactiveTrapStage,
			EntityMutatorStage,
			LuckyRouletteStage,
			ComponentRelicStage,
			CustomTraderStage,
			RedstoneContraptionStage,
			VanillaStashStage,
			VanillaSpectacleStage,
			CustomStage {
		StageCategory category();
	}

	public record StructureStage(
			Optional<Identifier> templateId,
			StructureShape shape,
			List<Identifier> palette,
			int size,
			float integrity,
			boolean rotateWithPlayer
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.STRUCTURES;
		}
	}

	public record TransmuteStage(
			String pattern,
			int radius,
			List<Identifier> palette
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.BLOCKS;
		}
	}

	public record MobTotemStage(
			List<Identifier> stackEntities,
			float baseScale,
			boolean glowing,
			boolean armored,
			Identifier gearItem,
			Identifier enchantment,
			Identifier potionEffect,
			String totemTitle
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ENTITIES;
		}
	}

	public record CursedLootStage(
			List<Identifier> items,
			Identifier enchantment,
			int enchantLevel,
			int count,
			boolean glider,
			boolean funnyName,
			String launchPattern,
			String itemLabel
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ITEMS;
		}
	}

	public record AttributeStage(
			String attributeName,
			double amount,
			String operation,
			int durationTicks,
			String targetMode
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ATTRIBUTES;
		}
	}

	public record BlockFountainStage(
			List<Identifier> blocks,
			int count,
			String pattern,
			double speed,
			boolean hurtEntities,
			boolean floatMomentarily
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.BLOCKS;
		}
	}

	public record GravityWellStage(
			String mode,
			double radius,
			double strength,
			int durationTicks,
			Identifier particle
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.PHYSICS;
		}
	}

	public record PositionSwapStage(
			String mode,
			double maxDistance,
			boolean placeSlimePad
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.TRICKS;
		}
	}

	public record WeatherSkyStage(
			String weather,
			Optional<Long> timeShift,
			int lightningCount
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.WEATHER;
		}
	}

	public record LingeringZoneStage(
			List<Identifier> effects,
			int count,
			float radius,
			int durationTicks,
			int amplifier,
			Identifier particle,
			String pattern
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.EFFECTS;
		}
	}

	public record ChainReactionStage(
			String waveEffect,
			int waves,
			int intervalTicks,
			double radiusStep,
			Identifier block,
			Identifier particle,
			Identifier sound
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.CHAIN;
		}
	}

	public record InventoryTrickStage(
			String mode,
			Identifier noveltyItem,
			int count
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.TRICKS;
		}
	}

	public record MobSwarmStage(
			List<Identifier> entities,
			String formation,
			int count,
			float scale,
			boolean glowing,
			Identifier gearItem,
			Identifier enchantment,
			Identifier mobEffect
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ENTITIES;
		}
	}

	public record ProjectileBarrageStage(
			String projectileKind,
			String pattern,
			int count,
			double speed
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.PHYSICS;
		}
	}

	public record MimicContainerStage(
			boolean barrel,
			List<Identifier> lootItems,
			Identifier enchantment,
			boolean trapped,
			String trapPayoff,
			Identifier trapEntity
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.CHALLENGES;
		}
	}

	public record TimedChallengeStage(
			String challengeKind,
			int durationTicks,
			Identifier coreBlock,
			Identifier rewardItem,
			Identifier punishmentEntity
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.CHALLENGES;
		}
	}

	public record WorldAnomalyStage(
			String anomalyKind,
			int durationTicks,
			List<Identifier> palette,
			Identifier particle
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ANOMALIES;
		}
	}

	public record ReactiveTrapStage(
			String triggerKind,
			int durationTicks,
			Identifier triggerBlockOrEntity,
			String payoffKind,
			Identifier payoffItem,
			Identifier payoffEntity
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.CHALLENGES;
		}
	}

	public record EntityMutatorStage(
			String mutationKind,
			double radius,
			Identifier propItem,
			Identifier mobEffect
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ANOMALIES;
		}
	}

	public record LuckyRouletteStage(
			List<Identifier> previewBlocks,
			String finalPayoff,
			Identifier payoffBlock,
			Identifier payoffItem,
			Identifier payoffEntity
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.TRICKS;
		}
	}

	public record ComponentRelicStage(
			String relicMode,
			Identifier baseItem,
			Identifier remainderItem,
			Identifier primaryEnchant,
			Identifier secondaryEnchant,
			int enchantLevel,
			Identifier primaryEffect,
			Identifier secondaryEffect,
			String attributeName,
			double attributeDelta,
			String attributeOp,
			String primaryColor,
			Identifier jukeboxSong,
			Identifier trimPattern,
			Identifier trimMaterial,
			Identifier sound,
			String itemLabel
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ITEMS;
		}
	}

	public record CustomTraderStage(
			String traderTitle,
			Identifier mountEntity,
			Identifier primaryBlock,
			Identifier primaryItem,
			Identifier secondaryItem,
			Identifier treasureItem,
			Identifier enchantment,
			Identifier mobEffect,
			Identifier secondaryEffect,
			String primaryColor,
			int luckTier
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ENTITIES;
		}
	}

	public record RedstoneContraptionStage(
			String contraptionMode,
			List<Identifier> palette,
			Identifier ammoItem,
			Identifier mobEffect,
			Identifier jukeboxSong,
			Identifier spawnerEntity,
			String primaryColor,
			String secondaryColor,
			String fireworkShape
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.BLOCKS;
		}
	}

	public record VanillaStashStage(
			String stashMode,
			String primaryColor,
			List<Identifier> items,
			Identifier blockId,
			Identifier enchantment,
			Identifier primaryEffect,
			Identifier secondaryEffect,
			Identifier mobEntity
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.ITEMS;
		}
	}

	public record VanillaSpectacleStage(
			String spectacleMode,
			int count,
			String primaryColor,
			String secondaryColor,
			String fireworkShape,
			Identifier primaryEffect,
			Identifier secondaryEffect,
			List<Identifier> blocks,
			Identifier displayItem
	) implements StageSpec {
		@Override
		public StageCategory category() {
			return StageCategory.PHYSICS;
		}
	}

	public record CustomStage(
			Identifier archetypeId,
			String displayName,
			String resolvedDescription,
			StageCategory category,
			List<JsonElement> resolvedEffects
	) implements StageSpec {
	}
}
