package com.proceduralluckyblocks.engine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;

public final class ThemeTemplateResolver {
	private static final Pattern EXACT_EXPR_PATTERN = Pattern.compile(
			"^\\{\\s*(chaos|luck)(?:\\s*([*/+-])\\s*(-?\\d+))?(?:\\s*([+-])\\s*(-?\\d+))?\\s*}$"
	);
	private static final Pattern INLINE_PLACEHOLDER_PATTERN = Pattern.compile("\\{([^{}]+)}");

	private ThemeTemplateResolver() {
	}

	public static JsonElement resolveElement(
			JsonElement template,
			ProceduralRecipe.ThemeVariables theme,
			int luck,
			int chaos,
			long seed,
			String title
	) {
		if (template == null || template.isJsonNull()) {
			return JsonNull.INSTANCE;
		}
		if (template.isJsonObject()) {
			JsonObject out = new JsonObject();
			for (Map.Entry<String, JsonElement> entry : template.getAsJsonObject().entrySet()) {
				out.add(entry.getKey(), resolveElement(entry.getValue(), theme, luck, chaos, seed, title));
			}
			return out;
		}
		if (template.isJsonArray()) {
			JsonArray out = new JsonArray();
			for (JsonElement item : template.getAsJsonArray()) {
				out.add(resolveElement(item, theme, luck, chaos, seed, title));
			}
			return out;
		}
		if (template.isJsonPrimitive()) {
			JsonPrimitive prim = template.getAsJsonPrimitive();
			if (prim.isString()) {
				String raw = prim.getAsString();
				Integer numeric = tryEvaluateExactNumeric(raw.trim(), luck, chaos);
				if (numeric != null) {
					return new JsonPrimitive(numeric);
				}
				return new JsonPrimitive(resolveText(raw, theme, luck, chaos, seed, title));
			}
			return prim;
		}
		return template.deepCopy();
	}

	public static String resolveText(
			String raw,
			ProceduralRecipe.ThemeVariables theme,
			int luck,
			int chaos,
			long seed,
			String title
	) {
		if (raw == null || raw.isEmpty() || raw.indexOf('{') < 0) {
			return raw == null ? "" : raw;
		}
		Matcher matcher = INLINE_PLACEHOLDER_PATTERN.matcher(raw);
		StringBuilder sb = new StringBuilder();
		while (matcher.find()) {
			String token = matcher.group(1).trim();
			String replacement = resolveToken(token, theme, luck, chaos, seed, title);
			matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
		}
		matcher.appendTail(sb);
		return sb.toString();
	}

	private static String resolveToken(
			String token,
			ProceduralRecipe.ThemeVariables theme,
			int luck,
			int chaos,
			long seed,
			String title
	) {
		Integer numeric = tryEvaluateExactNumeric("{" + token + "}", luck, chaos);
		if (numeric != null) {
			return Integer.toString(numeric);
		}
		return switch (token.toLowerCase(Locale.ROOT)) {
			case "primary_block" -> theme.primaryBlock().toString();
			case "secondary_block" -> theme.secondaryBlock().toString();
			case "accent_block" -> theme.accentBlock().toString();
			case "primary_item" -> theme.primaryItem().toString();
			case "secondary_item" -> theme.secondaryItem().toString();
			case "primary_entity" -> theme.primaryEntity().toString();
			case "secondary_entity" -> theme.secondaryEntity().toString();
			case "mob_effect" -> theme.mobEffect().toString();
			case "secondary_mob_effect" -> theme.secondaryMobEffect().toString();
			case "enchantment" -> theme.enchantment().toString();
			case "secondary_enchantment" -> theme.secondaryEnchantment().toString();
			case "particle" -> theme.particle().toString();
			case "sound" -> theme.sound().toString();
			case "primary_color" -> theme.primaryColor();
			case "secondary_color" -> theme.secondaryColor();
			case "theme_attribute" -> theme.themeAttribute();
			case "firework_shape" -> theme.fireworkShape();
			case "jukebox_song" -> theme.jukeboxSong().toString();
			case "trim_pattern" -> theme.trimPattern().toString();
			case "trim_material" -> theme.trimMaterial().toString();
			case "spatial_pattern" -> theme.spatialPattern().name().toLowerCase(Locale.ROOT);
			case "timing_pattern" -> theme.timingPattern().name().toLowerCase(Locale.ROOT);
			case "primary_block_name" -> formatNiceName(theme.primaryBlock());
			case "secondary_block_name" -> formatNiceName(theme.secondaryBlock());
			case "accent_block_name" -> formatNiceName(theme.accentBlock());
			case "primary_item_name" -> formatNiceName(theme.primaryItem());
			case "secondary_item_name" -> formatNiceName(theme.secondaryItem());
			case "primary_entity_name" -> formatNiceName(theme.primaryEntity());
			case "secondary_entity_name" -> formatNiceName(theme.secondaryEntity());
			case "mob_effect_name" -> formatNiceName(theme.mobEffect());
			case "enchantment_name" -> formatNiceName(theme.enchantment());
			case "jukebox_song_name" -> formatNiceName(theme.jukeboxSong());
			case "luck" -> Integer.toString(luck);
			case "chaos" -> Integer.toString(chaos);
			case "luck_signed" -> luck > 0 ? "+" + luck : Integer.toString(luck);
			case "seed" -> Long.toString(seed);
			case "seed_hex" -> Long.toHexString(seed).toUpperCase(Locale.ROOT);
			case "title" -> title == null ? "{title}" : (title.isBlank() ? formatNiceName(theme.primaryBlock()) + " Roll" : title);
			default -> "{" + token + "}";
		};
	}

	private static Integer tryEvaluateExactNumeric(String trimmed, int luck, int chaos) {
		Matcher m = EXACT_EXPR_PATTERN.matcher(trimmed);
		if (!m.matches()) {
			return null;
		}
		long val = "chaos".equals(m.group(1)) ? chaos : luck;
		String op1 = m.group(2);
		String num1 = m.group(3);
		if (op1 != null && num1 != null) {
			long rhs = Long.parseLong(num1);
			val = switch (op1) {
				case "*" -> val * rhs;
				case "/" -> rhs == 0 ? val : val / rhs;
				case "+" -> val + rhs;
				case "-" -> val - rhs;
				default -> val;
			};
		}
		String op2 = m.group(4);
		String num2 = m.group(5);
		if (op2 != null && num2 != null) {
			long rhs2 = Long.parseLong(num2);
			val = "+".equals(op2) ? val + rhs2 : val - rhs2;
		}
		return (int) Math.clamp(val, -10000L, 10000L);
	}

	private static String formatNiceName(Identifier id) {
		return ProceduralPlanner.formatName(id);
	}
}
