package com.proceduralluckyblocks.effect;

import com.mojang.serialization.MapCodec;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import net.minecraft.core.Registry;

public final class ModProceduralEffects {
	// Procedural archetypes & building blocks
	public static final MapCodec<TemporaryAttributeEffect> TEMPORARY_ATTRIBUTE = register("temporary_attribute", TemporaryAttributeEffect.CODEC);
	public static final MapCodec<BlockTransmuteEffect> BLOCK_TRANSMUTE = register("block_transmute", BlockTransmuteEffect.CODEC);
	public static final MapCodec<GravityWellEffect> GRAVITY_WELL = register("gravity_well", GravityWellEffect.CODEC);
	public static final MapCodec<BlockFountainEffect> BLOCK_FOUNTAIN = register("block_fountain", BlockFountainEffect.CODEC);
	public static final MapCodec<MobTotemEffect> MOB_TOTEM = register("mob_totem", MobTotemEffect.CODEC);
	public static final MapCodec<PositionSwapEffect> POSITION_SWAP = register("position_swap", PositionSwapEffect.CODEC);
	public static final MapCodec<WeatherAndSkyEffect> WEATHER_AND_SKY = register("weather_and_sky", WeatherAndSkyEffect.CODEC);
	public static final MapCodec<LingeringZoneEffect> LINGERING_ZONE = register("lingering_zone", LingeringZoneEffect.CODEC);
	public static final MapCodec<ProceduralStructureEffect> PROCEDURAL_STRUCTURE = register("procedural_structure", ProceduralStructureEffect.CODEC);
	public static final MapCodec<CursedLootDropEffect> CURSED_LOOT_DROP = register("cursed_loot_drop", CursedLootDropEffect.CODEC);
	public static final MapCodec<ChainReactionEffect> CHAIN_REACTION = register("chain_reaction", ChainReactionEffect.CODEC);
	public static final MapCodec<InventoryTrickEffect> INVENTORY_TRICK = register("inventory_trick", InventoryTrickEffect.CODEC);
	public static final MapCodec<MobSwarmEffect> MOB_SWARM = register("mob_swarm", MobSwarmEffect.CODEC);
	public static final MapCodec<ProjectileBarrageEffect> PROJECTILE_BARRAGE = register("projectile_barrage", ProjectileBarrageEffect.CODEC);
	public static final MapCodec<MimicContainerEffect> MIMIC_CONTAINER = register("mimic_container", MimicContainerEffect.CODEC);
	public static final MapCodec<TimedChallengeEffect> TIMED_CHALLENGE = register("timed_challenge", TimedChallengeEffect.CODEC);
	public static final MapCodec<WorldAnomalyEffect> WORLD_ANOMALY = register("world_anomaly", WorldAnomalyEffect.CODEC);
	public static final MapCodec<ReactiveTrapEffect> REACTIVE_TRAP = register("reactive_trap", ReactiveTrapEffect.CODEC);
	public static final MapCodec<EntityMutatorEffect> ENTITY_MUTATOR = register("entity_mutator", EntityMutatorEffect.CODEC);
	public static final MapCodec<LuckyRouletteEffect> LUCKY_ROULETTE = register("lucky_roulette", LuckyRouletteEffect.CODEC);
	public static final MapCodec<ComponentRelicEffect> COMPONENT_RELIC = register("component_relic", ComponentRelicEffect.CODEC);
	public static final MapCodec<CustomTraderEffect> CUSTOM_TRADER = register("custom_trader", CustomTraderEffect.CODEC);
	public static final MapCodec<RedstoneContraptionEffect> REDSTONE_CONTRAPTION = register("redstone_contraption", RedstoneContraptionEffect.CODEC);
	public static final MapCodec<VanillaStashEffect> VANILLA_STASH = register("vanilla_stash", VanillaStashEffect.CODEC);
	public static final MapCodec<VanillaSpectacleEffect> VANILLA_SPECTACLE = register("vanilla_spectacle", VanillaSpectacleEffect.CODEC);

	// Composable utility effects
	public static final MapCodec<SequenceEffect> SEQUENCE = register("sequence", SequenceEffect.CODEC);
	public static final MapCodec<DelayEffect> DELAY = register("delay", DelayEffect.CODEC);
	public static final MapCodec<ParticlesEffect> PARTICLES = register("particles", ParticlesEffect.CODEC);
	public static final MapCodec<SoundEffect> SOUND = register("sound", SoundEffect.CODEC);
	public static final MapCodec<MessageEffect> MESSAGE = register("message", MessageEffect.CODEC);
	public static final MapCodec<ExplodeEffect> EXPLODE = register("explode", ExplodeEffect.CODEC);
	public static final MapCodec<CommandEffect> COMMAND = register("command", CommandEffect.CODEC);
	public static final MapCodec<RunFunctionEffect> RUN_FUNCTION = register("run_function", RunFunctionEffect.CODEC);

	private ModProceduralEffects() {
	}

	private static <T extends ProceduralEffect> MapCodec<T> register(String name, MapCodec<T> codec) {
		return Registry.register(ModChaosRegistries.EFFECT_TYPE, ProceduralLuckyBlocks.id(name), codec);
	}

	public static void initialize() {
	}
}
