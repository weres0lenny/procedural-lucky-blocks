package com.proceduralluckyblocks.engine;

import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class ProceduralCatalog {
	public record CatalogStats(
			int blockCount,
			int itemCount,
			int entityCount,
			int structureCount,
			int mobEffectCount,
			int enchantmentCount,
			int particleCount,
			int soundCount,
			int parametricShapes,
			int stageArchetypes,
			int attributeCount,
			int twistCount
	) {
		public BigInteger estimatedCombinations() {
			// Single 3-stage recipe combines blocks(3), items(2), entities(2), structures, attributes,
			// mob effects, particles, sounds, spatial/timing patterns, twists, and stage permutations.
			BigInteger themeSpace = BigInteger.valueOf(Math.max(1, blockCount)).pow(3)
					.multiply(BigInteger.valueOf(Math.max(1, itemCount)).pow(2))
					.multiply(BigInteger.valueOf(Math.max(1, entityCount)).pow(2))
					.multiply(BigInteger.valueOf(Math.max(1, structureCount + parametricShapes)))
					.multiply(BigInteger.valueOf(Math.max(1, mobEffectCount)))
					.multiply(BigInteger.valueOf(Math.max(1, enchantmentCount)))
					.multiply(BigInteger.valueOf(Math.max(1, particleCount)))
					.multiply(BigInteger.valueOf(Math.max(1, soundCount)))
					.multiply(BigInteger.valueOf(Math.max(1, attributeCount)));

			BigInteger archetypeTriples = BigInteger.valueOf(Math.max(1, stageArchetypes))
					.pow(3)
					.multiply(BigInteger.valueOf(6)) // 6 spatial patterns
					.multiply(BigInteger.valueOf(5)) // 5 timing patterns
					.multiply(BigInteger.valueOf(Math.max(1, twistCount)));

			return themeSpace.multiply(archetypeTriples);
		}

		public String formattedMagnitude() {
			String digits = estimatedCombinations().toString();
			if (digits.length() <= 6) {
				return digits;
			}
			int exponent = digits.length() - 1;
			return digits.charAt(0) + "." + digits.substring(1, 3) + " x 10^" + exponent;
		}
	}

	public record Snapshot(
			List<Identifier> solidBlocks,
			List<Identifier> valuableBlocks,
			List<Identifier> hazardBlocks,
			List<Identifier> decorativeBlocks,
			List<Identifier> signatureBlocks,
			List<Identifier> allItems,
			List<Identifier> gearItems,
			List<Identifier> consumableItems,
			List<Identifier> treasureItems,
			List<Identifier> noveltyItems,
			List<Identifier> signatureItems,
			List<Identifier> friendlyEntities,
			List<Identifier> hostileEntities,
			List<Identifier> bossEntities,
			List<Identifier> structureTemplates,
			List<Identifier> beneficialEffects,
			List<Identifier> harmfulEffects,
			List<Identifier> weirdEffects,
			List<Identifier> enchantments,
			List<Identifier> simpleParticles,
			List<Identifier> sounds,
			List<Identifier> jukeboxSongs,
			List<Identifier> trimPatterns,
			List<Identifier> trimMaterials
	) {
		private static final List<Identifier> DEFAULT_JUKEBOX_SONGS = List.of(
				Identifier.withDefaultNamespace("pigstep"),
				Identifier.withDefaultNamespace("otherside"),
				Identifier.withDefaultNamespace("cat"),
				Identifier.withDefaultNamespace("blocks"),
				Identifier.withDefaultNamespace("creator"),
				Identifier.withDefaultNamespace("precipice")
		);
		private static final List<Identifier> DEFAULT_TRIM_PATTERNS = List.of(
				Identifier.withDefaultNamespace("wild"),
				Identifier.withDefaultNamespace("sentry"),
				Identifier.withDefaultNamespace("vex"),
				Identifier.withDefaultNamespace("tide"),
				Identifier.withDefaultNamespace("spire"),
				Identifier.withDefaultNamespace("silence"),
				Identifier.withDefaultNamespace("bolt"),
				Identifier.withDefaultNamespace("flow")
		);
		private static final List<Identifier> DEFAULT_TRIM_MATERIALS = List.of(
				Identifier.withDefaultNamespace("amethyst"),
				Identifier.withDefaultNamespace("diamond"),
				Identifier.withDefaultNamespace("emerald"),
				Identifier.withDefaultNamespace("gold"),
				Identifier.withDefaultNamespace("quartz"),
				Identifier.withDefaultNamespace("redstone"),
				Identifier.withDefaultNamespace("lapis"),
				Identifier.withDefaultNamespace("copper")
		);

		public Snapshot {
			solidBlocks = List.copyOf(solidBlocks);
			valuableBlocks = List.copyOf(valuableBlocks);
			hazardBlocks = List.copyOf(hazardBlocks);
			decorativeBlocks = List.copyOf(decorativeBlocks);
			signatureBlocks = List.copyOf(signatureBlocks);
			allItems = List.copyOf(allItems);
			gearItems = List.copyOf(gearItems);
			consumableItems = List.copyOf(consumableItems);
			treasureItems = List.copyOf(treasureItems);
			noveltyItems = List.copyOf(noveltyItems);
			signatureItems = List.copyOf(signatureItems);
			friendlyEntities = List.copyOf(friendlyEntities);
			hostileEntities = List.copyOf(hostileEntities);
			bossEntities = List.copyOf(bossEntities);
			structureTemplates = List.copyOf(structureTemplates);
			beneficialEffects = List.copyOf(beneficialEffects);
			harmfulEffects = List.copyOf(harmfulEffects);
			weirdEffects = List.copyOf(weirdEffects);
			enchantments = List.copyOf(enchantments);
			simpleParticles = List.copyOf(simpleParticles);
			sounds = List.copyOf(sounds);
			jukeboxSongs = List.copyOf(jukeboxSongs);
			trimPatterns = List.copyOf(trimPatterns);
			trimMaterials = List.copyOf(trimMaterials);
		}

		public Snapshot(
				List<Identifier> solidBlocks,
				List<Identifier> valuableBlocks,
				List<Identifier> hazardBlocks,
				List<Identifier> decorativeBlocks,
				List<Identifier> signatureBlocks,
				List<Identifier> allItems,
				List<Identifier> gearItems,
				List<Identifier> consumableItems,
				List<Identifier> treasureItems,
				List<Identifier> noveltyItems,
				List<Identifier> signatureItems,
				List<Identifier> friendlyEntities,
				List<Identifier> hostileEntities,
				List<Identifier> bossEntities,
				List<Identifier> structureTemplates,
				List<Identifier> beneficialEffects,
				List<Identifier> harmfulEffects,
				List<Identifier> weirdEffects,
				List<Identifier> enchantments,
				List<Identifier> simpleParticles,
				List<Identifier> sounds
		) {
			this(solidBlocks, valuableBlocks, hazardBlocks, decorativeBlocks, signatureBlocks,
					allItems, gearItems, consumableItems, treasureItems, noveltyItems, signatureItems,
					friendlyEntities, hostileEntities, bossEntities, structureTemplates,
					beneficialEffects, harmfulEffects, weirdEffects, enchantments, simpleParticles, sounds,
					DEFAULT_JUKEBOX_SONGS, DEFAULT_TRIM_PATTERNS, DEFAULT_TRIM_MATERIALS);
		}

		public Snapshot(
				List<Identifier> solidBlocks,
				List<Identifier> valuableBlocks,
				List<Identifier> hazardBlocks,
				List<Identifier> decorativeBlocks,
				List<Identifier> allItems,
				List<Identifier> gearItems,
				List<Identifier> consumableItems,
				List<Identifier> treasureItems,
				List<Identifier> noveltyItems,
				List<Identifier> friendlyEntities,
				List<Identifier> hostileEntities,
				List<Identifier> bossEntities,
				List<Identifier> structureTemplates,
				List<Identifier> beneficialEffects,
				List<Identifier> harmfulEffects,
				List<Identifier> weirdEffects,
				List<Identifier> enchantments,
				List<Identifier> simpleParticles,
				List<Identifier> sounds
		) {
			this(solidBlocks, valuableBlocks, hazardBlocks, decorativeBlocks, List.of(),
					allItems, gearItems, consumableItems, treasureItems, noveltyItems, List.of(),
					friendlyEntities, hostileEntities, bossEntities, structureTemplates,
					beneficialEffects, harmfulEffects, weirdEffects, enchantments, simpleParticles, sounds,
					DEFAULT_JUKEBOX_SONGS, DEFAULT_TRIM_PATTERNS, DEFAULT_TRIM_MATERIALS);
		}

		public CatalogStats stats() {
			Set<Identifier> uniqueBlocks = new LinkedHashSet<>();
			uniqueBlocks.addAll(solidBlocks);
			uniqueBlocks.addAll(valuableBlocks);
			uniqueBlocks.addAll(hazardBlocks);
			uniqueBlocks.addAll(decorativeBlocks);

			Set<Identifier> uniqueEntities = new LinkedHashSet<>();
			uniqueEntities.addAll(friendlyEntities);
			uniqueEntities.addAll(hostileEntities);
			uniqueEntities.addAll(bossEntities);

			int effectCount = beneficialEffects.size() + harmfulEffects.size() + weirdEffects.size();
			return new CatalogStats(
					uniqueBlocks.size(),
					allItems.size(),
					uniqueEntities.size(),
					structureTemplates.size(),
					effectCount,
					enchantments.size(),
					simpleParticles.size(),
					sounds.size(),
					12,
					25,
					13,
					ProceduralRecipe.TwistType.values().length
			);
		}
	}

	private static final AtomicReference<CachedSnapshot> CACHE = new AtomicReference<>();
	private static final AtomicReference<Snapshot> CLIENT_FALLBACK_CACHE = new AtomicReference<>();
	private static boolean listenersRegistered = false;

	private record CachedSnapshot(MinecraftServer server, Snapshot snapshot) {
	}

	private ProceduralCatalog() {
	}

	public static void initialize() {
		if (listenersRegistered) {
			return;
		}
		listenersRegistered = true;
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			CACHE.set(null);
			CLIENT_FALLBACK_CACHE.set(null);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> CACHE.set(null));
	}

	public static Snapshot forLevel(ServerLevel level) {
		MinecraftServer server = level.getServer();
		CachedSnapshot existing = CACHE.get();
		if (existing != null && existing.server() == server) {
			return existing.snapshot();
		}
		Snapshot built = buildSnapshot(level.getStructureTemplateManager(), level.registryAccess());
		CACHE.set(new CachedSnapshot(server, built));
		ProceduralLuckyBlocks.LOGGER.info(
				"Built procedural catalog: {} blocks, {} items, {} entities, {} structures (~{} combinations)",
				built.solidBlocks().size() + built.decorativeBlocks().size(),
				built.allItems().size(),
				built.friendlyEntities().size() + built.hostileEntities().size(),
				built.structureTemplates().size(),
				built.stats().formattedMagnitude()
		);
		return built;
	}

	public static Snapshot forClientFallback(HolderLookup.Provider registryAccess) {
		if (registryAccess != null) {
			return buildSnapshot(null, registryAccess);
		}
		Snapshot cached = CLIENT_FALLBACK_CACHE.get();
		if (cached != null) {
			return cached;
		}
		Snapshot built = buildSnapshot(null, null);
		CLIENT_FALLBACK_CACHE.set(built);
		return built;
	}

	private static Snapshot buildSnapshot(StructureTemplateManager templateManager, HolderLookup.Provider registryAccess) {
		List<Identifier> solidBlocks = new ArrayList<>();
		List<Identifier> valuableBlocks = new ArrayList<>();
		List<Identifier> hazardBlocks = new ArrayList<>();
		List<Identifier> decorativeBlocks = new ArrayList<>();
		List<Identifier> signatureBlocks = new ArrayList<>();

		for (Block block : BuiltInRegistries.BLOCK) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			if (!CatalogFilters.isSafeBlock(id)) {
				continue;
			}
			BlockState state = block.defaultBlockState();
			if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
				continue;
			}
			if (block.defaultDestroyTime() < 0.0F) {
				continue;
			}
			if (CatalogFilters.isHazardBlock(id)) {
				hazardBlocks.add(id);
			}
			if (CatalogFilters.isValuableBlock(id)) {
				valuableBlocks.add(id);
			}
			if (state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
				solidBlocks.add(id);
				if (CatalogFilters.isSignatureBlock(id)) {
					signatureBlocks.add(id);
				}
			} else if (!block.hasDynamicShape()) {
				decorativeBlocks.add(id);
			}
		}

		List<Identifier> allItems = new ArrayList<>();
		List<Identifier> gearItems = new ArrayList<>();
		List<Identifier> consumableItems = new ArrayList<>();
		List<Identifier> treasureItems = new ArrayList<>();
		List<Identifier> noveltyItems = new ArrayList<>();
		List<Identifier> signatureItems = new ArrayList<>();

		for (Item item : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			if (!CatalogFilters.isSafeItem(id)) {
				continue;
			}
			allItems.add(id);
			if (item.components().has(DataComponents.TOOL)
					|| item.components().has(DataComponents.WEAPON)
					|| item.components().has(DataComponents.EQUIPPABLE)) {
				gearItems.add(id);
			}
			if (item.components().has(DataComponents.FOOD)
					|| item.components().has(DataComponents.CONSUMABLE)) {
				consumableItems.add(id);
			}
			if (CatalogFilters.isTreasureItem(id)) {
				treasureItems.add(id);
			}
			if (CatalogFilters.isNoveltyItem(id)) {
				noveltyItems.add(id);
			}
			if (CatalogFilters.isSignatureItem(id)) {
				signatureItems.add(id);
			}
		}

		List<Identifier> friendlyEntities = new ArrayList<>();
		List<Identifier> hostileEntities = new ArrayList<>();
		List<Identifier> bossEntities = new ArrayList<>();

		for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
			Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
			if (!entityType.canSummon()) {
				continue;
			}
			if (CatalogFilters.isBossEntity(id) && CatalogFilters.isAllowedEntity(id, true)) {
				bossEntities.add(id);
				continue;
			}
			if (!CatalogFilters.isAllowedEntity(id, false)) {
				continue;
			}
			MobCategory category = entityType.getCategory();
			// Handle MISC BEFORE isFriendly() because MobCategory.MISC reports isFriendly() == true
			// and contains boats, arrows, tridents, and non-living projectiles.
			if (category == MobCategory.MISC) {
				if (CatalogFilters.isAllowedLivingMiscEntity(id)) {
					friendlyEntities.add(id);
				}
			} else if (category == MobCategory.MONSTER) {
				hostileEntities.add(id);
			} else if (category.isFriendly() || category == MobCategory.CREATURE || category == MobCategory.AXOLOTLS) {
				friendlyEntities.add(id);
			}
		}

		List<Identifier> structureTemplates = new ArrayList<>();
		if (templateManager != null) {
			templateManager.listTemplates().forEach(id -> {
				try {
					Optional<StructureTemplate> loaded = templateManager.get(id);
					if (loaded.isPresent()) {
						var size = loaded.get().getSize();
						if (CatalogFilters.isSuitableStructureSize(id, size.getX(), size.getY(), size.getZ())) {
							structureTemplates.add(id);
						}
					}
				} catch (Exception ignored) {
					// Skip malformed third-party structure templates safely.
				}
			});
		}

		List<Identifier> beneficialEffects = new ArrayList<>();
		List<Identifier> harmfulEffects = new ArrayList<>();
		List<Identifier> weirdEffects = new ArrayList<>();
		for (MobEffect effect : BuiltInRegistries.MOB_EFFECT) {
			Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
			if (id == null) {
				continue;
			}
			MobEffectCategory category = effect.getCategory();
			if (category == MobEffectCategory.BENEFICIAL) {
				beneficialEffects.add(id);
			} else if (category == MobEffectCategory.HARMFUL) {
				harmfulEffects.add(id);
			} else {
				weirdEffects.add(id);
			}
		}

		List<Identifier> enchantments = new ArrayList<>();
		if (registryAccess != null) {
			registryAccess.lookup(Registries.ENCHANTMENT)
					.ifPresent(lookup -> lookup.listElements().map(Holder.Reference::key).forEach(key -> enchantments.add(key.identifier())));
		}
		if (enchantments.isEmpty()) {
			for (String path : List.of("unbreaking", "sharpness", "efficiency", "fortune", "looting", "protection",
					"feather_falling", "knockback", "fire_aspect", "mending", "thorns", "power", "punch", "infinity")) {
				enchantments.add(Identifier.withDefaultNamespace(path));
			}
		}

		List<Identifier> simpleParticles = new ArrayList<>();
		for (ParticleType<?> particleType : BuiltInRegistries.PARTICLE_TYPE) {
			if (particleType instanceof ParticleOptions) {
				Identifier id = BuiltInRegistries.PARTICLE_TYPE.getKey(particleType);
				if (id != null) {
					simpleParticles.add(id);
				}
			}
		}

		List<Identifier> sounds = new ArrayList<>();
		for (SoundEvent soundEvent : BuiltInRegistries.SOUND_EVENT) {
			Identifier id = BuiltInRegistries.SOUND_EVENT.getKey(soundEvent);
			if (id != null && CatalogFilters.isSuitableSound(id)) {
				sounds.add(id);
			}
		}

		List<Identifier> jukeboxSongs = new ArrayList<>();
		List<Identifier> trimPatterns = new ArrayList<>();
		List<Identifier> trimMaterials = new ArrayList<>();
		if (registryAccess != null) {
			registryAccess.lookup(Registries.JUKEBOX_SONG)
					.ifPresent(lookup -> lookup.listElements().map(Holder.Reference::key).forEach(k -> jukeboxSongs.add(k.identifier())));
			registryAccess.lookup(Registries.TRIM_PATTERN)
					.ifPresent(lookup -> lookup.listElements().map(Holder.Reference::key).forEach(k -> trimPatterns.add(k.identifier())));
			registryAccess.lookup(Registries.TRIM_MATERIAL)
					.ifPresent(lookup -> lookup.listElements().map(Holder.Reference::key).forEach(k -> trimMaterials.add(k.identifier())));
		}
		if (jukeboxSongs.isEmpty()) {
			jukeboxSongs.addAll(Snapshot.DEFAULT_JUKEBOX_SONGS);
		}
		if (trimPatterns.isEmpty()) {
			trimPatterns.addAll(Snapshot.DEFAULT_TRIM_PATTERNS);
		}
		if (trimMaterials.isEmpty()) {
			trimMaterials.addAll(Snapshot.DEFAULT_TRIM_MATERIALS);
		}

		Collections.sort(solidBlocks);
		Collections.sort(valuableBlocks);
		Collections.sort(hazardBlocks);
		Collections.sort(decorativeBlocks);
		Collections.sort(signatureBlocks);
		Collections.sort(allItems);
		Collections.sort(gearItems);
		Collections.sort(consumableItems);
		Collections.sort(treasureItems);
		Collections.sort(noveltyItems);
		Collections.sort(signatureItems);
		Collections.sort(friendlyEntities);
		Collections.sort(hostileEntities);
		Collections.sort(bossEntities);
		Collections.sort(structureTemplates);
		Collections.sort(beneficialEffects);
		Collections.sort(harmfulEffects);
		Collections.sort(weirdEffects);
		Collections.sort(enchantments);
		Collections.sort(simpleParticles);
		Collections.sort(sounds);
		Collections.sort(jukeboxSongs);
		Collections.sort(trimPatterns);
		Collections.sort(trimMaterials);

		return new Snapshot(
				solidBlocks,
				valuableBlocks,
				hazardBlocks,
				decorativeBlocks,
				signatureBlocks,
				allItems,
				gearItems,
				consumableItems,
				treasureItems,
				noveltyItems,
				signatureItems,
				friendlyEntities,
				hostileEntities,
				bossEntities,
				structureTemplates,
				beneficialEffects,
				harmfulEffects,
				weirdEffects,
				enchantments,
				simpleParticles,
				sounds,
				jukeboxSongs,
				trimPatterns,
				trimMaterials
		);
	}
}
