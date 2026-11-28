package com.proceduralluckyblocks.engine;

import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record RollCode(
		long seed,
		Optional<Integer> luck,
		Optional<Integer> chaosLevel,
		Optional<Integer> minStages,
		Optional<Integer> maxStages,
		Optional<Boolean> allowGriefing,
		Optional<Boolean> allowBosses,
		Optional<Boolean> combatMode,
		Optional<Integer> luckInfluencePercent,
		Optional<Integer> twistChancePercent,
		Optional<Identifier> algorithm
) {
	public RollCode(
			long seed,
			Optional<Integer> luck,
			Optional<Integer> chaosLevel,
			Optional<Integer> minStages,
			Optional<Integer> maxStages,
			Optional<Boolean> allowGriefing,
			Optional<Boolean> allowBosses,
			Optional<Boolean> combatMode,
			Optional<Integer> luckInfluencePercent,
			Optional<Integer> twistChancePercent
	) {
		this(seed, luck, chaosLevel, minStages, maxStages, allowGriefing, allowBosses, combatMode,
				luckInfluencePercent, twistChancePercent, Optional.empty());
	}

	public static RollCode ofSeed(long seed) {
		return new RollCode(seed, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
				Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
	}

	public static RollCode fromExecution(long seed, int luck, ProceduralConfig config) {
		Optional<Integer> minOpt = (config.minStages() == 1 && config.maxStages() == 3)
				? Optional.empty() : Optional.of(config.minStages());
		Optional<Integer> maxOpt = (config.minStages() == 1 && config.maxStages() == 3)
				? Optional.empty() : Optional.of(config.maxStages());
		Optional<Boolean> griefOpt = config.allowGriefing() ? Optional.empty() : Optional.of(false);
		Optional<Boolean> bossOpt = config.allowBosses() ? Optional.of(true) : Optional.empty();
		Optional<Boolean> combatOpt = config.combatMode() ? Optional.of(true) : Optional.empty();
		int liPct = (int) Math.round(config.luckInfluence() * 100.0);
		Optional<Integer> liOpt = liPct == 100 ? Optional.empty() : Optional.of(liPct);
		Optional<Integer> twistOpt = config.twistChancePercent() >= 0 ? Optional.of(config.twistChancePercent()) : Optional.empty();
		Optional<Identifier> algOpt = ProceduralAlgorithm.DEFAULT_ID.equals(config.algorithmId())
				? Optional.empty() : Optional.of(config.algorithmId());

		return new RollCode(
				seed,
				Optional.of(Math.clamp(luck, -100, 100)),
				Optional.of(config.chaosLevel()),
				minOpt,
				maxOpt,
				griefOpt,
				bossOpt,
				combatOpt,
				liOpt,
				twistOpt,
				algOpt
		);
	}

	public String format() {
		StringBuilder sb = new StringBuilder();
		sb.append(Long.toHexString(seed).toUpperCase(Locale.ROOT));
		luck.ifPresent(l -> sb.append(":L").append(l > 0 ? "+" + l : Integer.toString(l)));
		chaosLevel.ifPresent(c -> sb.append(":C").append(c));
		if (minStages.isPresent() || maxStages.isPresent()) {
			int min = minStages.orElse(1);
			int max = maxStages.orElse(Math.max(min, 3));
			sb.append(":S").append(min).append("-").append(max);
		}
		allowGriefing.ifPresent(g -> {
			if (!g) {
				sb.append(":G0");
			}
		});
		allowBosses.ifPresent(b -> {
			if (b) {
				sb.append(":B1");
			}
		});
		combatMode.ifPresent(m -> {
			if (m) {
				sb.append(":M1");
			}
		});
		luckInfluencePercent.ifPresent(li -> {
			if (li != 100) {
				sb.append(":LI").append(li);
			}
		});
		twistChancePercent.ifPresent(t -> sb.append(":T").append(t));
		algorithm.ifPresent(id -> {
			if (!ProceduralAlgorithm.DEFAULT_ID.equals(id)) {
				sb.append(":A").append(ProceduralLuckyBlocks.MOD_ID.equals(id.getNamespace())
						? id.getPath()
						: id.getNamespace() + "@" + id.getPath());
			}
		});
		return sb.toString();
	}

	public static Optional<RollCode> parse(String rawInput) {
		if (rawInput == null || rawInput.length() > 256) {
			return Optional.empty();
		}
		String trimmed = rawInput.trim();
		if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
			trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
		}
		if (trimmed.isEmpty()) {
			return Optional.empty();
		}

		boolean hasHexPrefix = false;
		if (trimmed.startsWith("#")) {
			hasHexPrefix = true;
			trimmed = trimmed.substring(1).trim();
		} else if (trimmed.startsWith("0x") || trimmed.startsWith("0X")) {
			hasHexPrefix = true;
			trimmed = trimmed.substring(2).trim();
		}
		if (trimmed.isEmpty()) {
			return Optional.empty();
		}

		String[] parts = trimmed.split(":");
		Optional<Long> parsedSeed = parseSeedToken(parts[0].trim(), hasHexPrefix);
		if (parsedSeed.isEmpty()) {
			return Optional.empty();
		}

		Optional<Integer> luck = Optional.empty();
		Optional<Integer> chaos = Optional.empty();
		Optional<Integer> minStages = Optional.empty();
		Optional<Integer> maxStages = Optional.empty();
		Optional<Boolean> grief = Optional.empty();
		Optional<Boolean> bosses = Optional.empty();
		Optional<Boolean> combat = Optional.empty();
		Optional<Integer> liPct = Optional.empty();
		Optional<Integer> twistPct = Optional.empty();
		Optional<Identifier> algorithm = Optional.empty();

		for (int i = 1; i < parts.length; i++) {
			String rawToken = parts[i].trim();
			if (rawToken.isEmpty()) {
				continue;
			}
			if ((rawToken.charAt(0) == 'A' || rawToken.charAt(0) == 'a') && rawToken.length() > 1) {
				String algText = rawToken.substring(1).trim().toLowerCase(Locale.ROOT).replace('@', ':');
				if (!algText.isEmpty()) {
					algorithm = Optional.of(ProceduralAlgorithm.parseAlgorithmId(algText));
				}
				continue;
			}
			String token = rawToken.toUpperCase(Locale.ROOT);
			try {
				if (token.startsWith("LI")) {
					liPct = Optional.of(Math.clamp(Integer.parseInt(token.substring(2)), 0, 200));
				} else if (token.startsWith("L")) {
					luck = Optional.of(Math.clamp(Integer.parseInt(token.substring(1)), -100, 100));
				} else if (token.startsWith("C")) {
					chaos = Optional.of(Math.clamp(Integer.parseInt(token.substring(1)), 1, 5));
				} else if (token.startsWith("S")) {
					String span = token.substring(1);
					int dash = span.indexOf('-');
					if (dash > 0) {
						int a = Math.clamp(Integer.parseInt(span.substring(0, dash)), 1, ProceduralConfig.MAX_STAGES_LIMIT);
						int b = Math.clamp(Integer.parseInt(span.substring(dash + 1)), a, ProceduralConfig.MAX_STAGES_LIMIT);
						minStages = Optional.of(a);
						maxStages = Optional.of(b);
					}
				} else if (token.startsWith("G")) {
					grief = Optional.of(!"0".equals(token.substring(1)));
				} else if (token.startsWith("B")) {
					bosses = Optional.of("1".equals(token.substring(1)));
				} else if (token.startsWith("M")) {
					combat = Optional.of("1".equals(token.substring(1)));
				} else if (token.startsWith("T")) {
					twistPct = Optional.of(Math.clamp(Integer.parseInt(token.substring(1)), 0, 100));
				}
			} catch (NumberFormatException ignored) {
				// Ignore malformed optional modifier token while keeping parsed seed.
			}
		}

		return Optional.of(new RollCode(
				parsedSeed.get(),
				luck,
				chaos,
				minStages,
				maxStages,
				grief,
				bosses,
				combat,
				liPct,
				twistPct,
				algorithm
		));
	}

	private static Optional<Long> parseSeedToken(String token, boolean forceHex) {
		if (token.isEmpty()) {
			return Optional.empty();
		}
		if (token.startsWith("0x") || token.startsWith("0X")) {
			forceHex = true;
			token = token.substring(2);
		}
		if (token.isEmpty()) {
			return Optional.empty();
		}
		try {
			if (forceHex || containsHexLetter(token)) {
				return Optional.of(Long.parseUnsignedLong(token, 16));
			}
			if (token.startsWith("-") || token.startsWith("+")) {
				return Optional.of(Long.parseLong(token, 10));
			}
			try {
				return Optional.of(Long.parseLong(token, 10));
			} catch (NumberFormatException e) {
				return Optional.of(Long.parseUnsignedLong(token, 16));
			}
		} catch (NumberFormatException e) {
			return Optional.empty();
		}
	}

	private static boolean containsHexLetter(String s) {
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if ((c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F')) {
				return true;
			}
		}
		return false;
	}

	public ProceduralConfig toConfig(ProceduralConfig fallback) {
		return new ProceduralConfig(
				chaosLevel.orElse(fallback.chaosLevel()),
				minStages.orElse(fallback.minStages()),
				maxStages.orElse(fallback.maxStages()),
				fallback.categories(),
				fallback.announce(),
				allowBosses.orElse(fallback.allowBosses()),
				allowGriefing.orElse(fallback.allowGriefing()),
				Optional.of(seed),
				combatMode.orElse(fallback.combatMode()),
				luckInfluencePercent.map(pct -> pct / 100.0).orElse(fallback.luckInfluence()),
				twistChancePercent.orElse(fallback.twistChancePercent()),
				fallback.allowInventoryTricks(),
				fallback.forceTimingPattern(),
				fallback.personalityBiasPercent(),
				fallback.allowInteractiveChallenges(),
				algorithm.orElse(fallback.algorithmId())
		);
	}
}
