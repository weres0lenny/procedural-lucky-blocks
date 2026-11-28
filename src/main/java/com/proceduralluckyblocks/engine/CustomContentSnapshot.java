package com.proceduralluckyblocks.engine;

import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record CustomContentSnapshot(
		Map<Identifier, CustomArchetype> archetypes,
		Map<Identifier, CustomTwist> twists
) {
	public static final CustomContentSnapshot EMPTY = new CustomContentSnapshot(Map.of(), Map.of());

	public CustomContentSnapshot {
		archetypes = archetypes == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(archetypes));
		twists = twists == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(twists));
	}

	public record ResolvedEntry<T>(Identifier id, T value) {
	}

	public Optional<ResolvedEntry<CustomArchetype>> findArchetype(String rawId) {
		return findById(archetypes, rawId);
	}

	public Optional<ResolvedEntry<CustomTwist>> findTwist(String rawId) {
		return findById(twists, rawId);
	}

	private static <T> Optional<ResolvedEntry<T>> findById(Map<Identifier, T> map, String rawId) {
		if (map.isEmpty() || rawId == null || rawId.isBlank()) {
			return Optional.empty();
		}
		String clean = rawId.trim().toLowerCase(Locale.ROOT);
		Identifier parsed = clean.contains(":")
				? Identifier.tryParse(clean)
				: Identifier.fromNamespaceAndPath(ProceduralLuckyBlocks.MOD_ID, clean);
		if (parsed == null) {
			return Optional.empty();
		}
		T exact = map.get(parsed);
		if (exact != null) {
			return Optional.of(new ResolvedEntry<>(parsed, exact));
		}
		if (!clean.contains(":")) {
			for (Map.Entry<Identifier, T> entry : map.entrySet()) {
				if (entry.getKey().getPath().equals(clean)) {
					return Optional.of(new ResolvedEntry<>(entry.getKey(), entry.getValue()));
				}
			}
		}
		return Optional.empty();
	}

	public static boolean matchesAutoInject(List<String> autoInjectInto, int autoWeight, Identifier algorithmId) {
		if (autoWeight <= 0 || autoInjectInto == null || autoInjectInto.isEmpty() || algorithmId == null) {
			return false;
		}
		for (String target : autoInjectInto) {
			if (target == null || target.isBlank()) {
				continue;
			}
			String clean = target.trim().toLowerCase(Locale.ROOT);
			if ("*".equals(clean) || "all".equals(clean)) {
				return true;
			}
			if (ProceduralAlgorithm.parseAlgorithmId(clean).equals(algorithmId)) {
				return true;
			}
		}
		return false;
	}
}
