package com.proceduralluckyblocks.registry;

import com.mojang.serialization.MapCodec;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.api.ProceduralCustomRegistry;
import com.proceduralluckyblocks.effect.ProceduralEffect;
import com.proceduralluckyblocks.engine.CustomArchetype;
import com.proceduralluckyblocks.engine.CustomContentSnapshot;
import com.proceduralluckyblocks.engine.CustomTwist;
import com.proceduralluckyblocks.engine.ProceduralAlgorithm;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

public final class ModChaosRegistries {
	public static final ResourceKey<Registry<MapCodec<? extends ProceduralEffect>>> EFFECT_TYPE_KEY =
			ResourceKey.createRegistryKey(ProceduralLuckyBlocks.id("effect_type"));

	public static final Registry<MapCodec<? extends ProceduralEffect>> EFFECT_TYPE =
			FabricRegistryBuilder.create(EFFECT_TYPE_KEY).buildAndRegister();

	public static final ResourceKey<Registry<ProceduralAlgorithm>> GENERATOR_KEY =
			ResourceKey.createRegistryKey(ProceduralLuckyBlocks.id("generator"));

	public static final ResourceKey<Registry<CustomArchetype>> ARCHETYPE_KEY =
			ResourceKey.createRegistryKey(ProceduralLuckyBlocks.id("archetype"));

	public static final ResourceKey<Registry<CustomTwist>> TWIST_KEY =
			ResourceKey.createRegistryKey(ProceduralLuckyBlocks.id("twist"));

	private ModChaosRegistries() {
	}

	public static void initialize() {
		DynamicRegistries.registerReloadable(GENERATOR_KEY, ProceduralAlgorithm.CODEC);
		DynamicRegistries.registerReloadable(ARCHETYPE_KEY, CustomArchetype.CODEC);
		DynamicRegistries.registerReloadable(TWIST_KEY, CustomTwist.CODEC);
	}

	public static ProceduralAlgorithm resolve(ServerLevel level, Identifier algorithmId) {
		return resolve(level.getServer(), algorithmId);
	}

	public static ProceduralAlgorithm resolve(@Nullable MinecraftServer server, Identifier algorithmId) {
		Identifier target = algorithmId != null ? algorithmId : ProceduralAlgorithm.DEFAULT_ID;
		if (ProceduralAlgorithm.isLegacyBuiltinId(target)) {
			target = ProceduralAlgorithm.DEFAULT_ID;
		}
		if (server != null) {
			var lookupOpt = server.reloadableRegistries().lookup().lookup(GENERATOR_KEY);
			if (lookupOpt.isPresent()) {
				var entry = lookupOpt.get().get(ResourceKey.create(GENERATOR_KEY, target));
				if (entry.isPresent()) {
					return entry.get().value();
				}
				if (!ProceduralAlgorithm.DEFAULT_ID.equals(target)) {
					var fallback = lookupOpt.get().get(ResourceKey.create(GENERATOR_KEY, ProceduralAlgorithm.DEFAULT_ID));
					if (fallback.isPresent()) {
						return fallback.get().value();
					}
				}
			}
		}
		return ProceduralAlgorithm.builtinById(target);
	}

	public static CustomContentSnapshot snapshotCustomContent(@Nullable MinecraftServer server) {
		Map<Identifier, CustomArchetype> sortedArchetypes = new TreeMap<>(Comparator.comparing(Identifier::toString));
		sortedArchetypes.putAll(ProceduralCustomRegistry.javaArchetypes());

		Map<Identifier, CustomTwist> sortedTwists = new TreeMap<>(Comparator.comparing(Identifier::toString));
		sortedTwists.putAll(ProceduralCustomRegistry.javaTwists());

		if (server != null) {
			var lookup = server.reloadableRegistries().lookup();
			lookup.lookup(ARCHETYPE_KEY).ifPresent(reg ->
					reg.listElements().forEach(holder -> sortedArchetypes.put(holder.key().identifier(), holder.value()))
			);
			lookup.lookup(TWIST_KEY).ifPresent(reg ->
					reg.listElements().forEach(holder -> sortedTwists.put(holder.key().identifier(), holder.value()))
			);
		}
		if (sortedArchetypes.isEmpty() && sortedTwists.isEmpty()) {
			return CustomContentSnapshot.EMPTY;
		}
		return new CustomContentSnapshot(sortedArchetypes, sortedTwists);
	}

	public static Map<Identifier, ProceduralAlgorithm> listLoaded(@Nullable MinecraftServer server) {
		Map<Identifier, ProceduralAlgorithm> raw = new LinkedHashMap<>();
		if (server != null) {
			server.reloadableRegistries().lookup().lookup(GENERATOR_KEY).ifPresent(lookup ->
					lookup.listElements().forEach(holder -> raw.put(holder.key().identifier(), holder.value()))
			);
		}
		if (raw.isEmpty()) {
			raw.put(ProceduralAlgorithm.DEFAULT_ID, ProceduralAlgorithm.DEFAULT);
		}

		Map<Identifier, ProceduralAlgorithm> ordered = new LinkedHashMap<>();
		if (raw.containsKey(ProceduralAlgorithm.DEFAULT_ID)) {
			ordered.put(ProceduralAlgorithm.DEFAULT_ID, raw.get(ProceduralAlgorithm.DEFAULT_ID));
		}

		List<Identifier> remaining = new ArrayList<>();
		for (Identifier id : raw.keySet()) {
			if (!ordered.containsKey(id)) {
				remaining.add(id);
			}
		}
		remaining.sort(Comparator.comparing(Identifier::toString));
		for (Identifier id : remaining) {
			ordered.put(id, raw.get(id));
		}
		return ordered;
	}
}
