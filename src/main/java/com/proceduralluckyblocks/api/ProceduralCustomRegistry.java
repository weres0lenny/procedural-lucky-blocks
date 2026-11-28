package com.proceduralluckyblocks.api;

import com.mojang.serialization.MapCodec;
import com.proceduralluckyblocks.effect.ProceduralEffect;
import com.proceduralluckyblocks.engine.CustomArchetype;
import com.proceduralluckyblocks.engine.CustomTwist;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

/**
 * Public Java extension point for registering custom {@link ProceduralEffect} codecs,
 * custom stage archetypes, and custom twists alongside reloadable datapacks.
 */
public final class ProceduralCustomRegistry {
	private static final Map<Identifier, CustomArchetype> JAVA_ARCHETYPES = Collections.synchronizedMap(new LinkedHashMap<>());
	private static final Map<Identifier, CustomTwist> JAVA_TWISTS = Collections.synchronizedMap(new LinkedHashMap<>());

	private ProceduralCustomRegistry() {
	}

	public static <T extends ProceduralEffect> MapCodec<T> registerEffectType(Identifier id, MapCodec<T> codec) {
		return Registry.register(ModChaosRegistries.EFFECT_TYPE, id, codec);
	}

	public static void registerArchetype(Identifier id, CustomArchetype archetype) {
		if (id != null && archetype != null) {
			JAVA_ARCHETYPES.put(id, archetype);
		}
	}

	public static void registerTwist(Identifier id, CustomTwist twist) {
		if (id != null && twist != null) {
			JAVA_TWISTS.put(id, twist);
		}
	}

	public static Map<Identifier, CustomArchetype> javaArchetypes() {
		synchronized (JAVA_ARCHETYPES) {
			return Map.copyOf(JAVA_ARCHETYPES);
		}
	}

	public static Map<Identifier, CustomTwist> javaTwists() {
		synchronized (JAVA_TWISTS) {
			return Map.copyOf(JAVA_TWISTS);
		}
	}
}
