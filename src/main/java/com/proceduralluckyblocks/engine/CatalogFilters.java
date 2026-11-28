package com.proceduralluckyblocks.engine;

import java.util.Set;
import net.minecraft.resources.Identifier;

public final class CatalogFilters {
	private static final Set<String> UNSAFE_BLOCKS = Set.of(
			"air", "cave_air", "void_air", "bedrock", "barrier", "light",
			"command_block", "chain_command_block", "repeating_command_block",
			"structure_block", "structure_void", "jigsaw",
			"end_portal", "end_portal_frame", "end_gateway", "nether_portal",
			"moving_piston", "piston_head", "reinforced_deepslate",
			"spawner", "trial_spawner", "vault",
			"fire", "soul_fire", "dragon_egg", "frosted_ice",
			"test_block", "test_instance_block", "water", "lava", "bubble_column",
			"powder_snow", "end_crystal"
	);

	private static final Set<String> HAZARD_BLOCKS = Set.of(
			"tnt", "magma_block", "cobweb", "sweet_berry_bush", "wither_rose",
			"cactus", "pointed_dripstone", "campfire", "soul_campfire",
			"sculk_shrieker", "slime_block", "honey_block", "infested_stone",
			"infested_cobblestone", "infested_deepslate", "soul_sand"
	);

	private static final Set<String> VALUABLE_BLOCKS = Set.of(
			"diamond_block", "emerald_block", "gold_block", "iron_block",
			"lapis_block", "redstone_block", "netherite_block", "amethyst_block",
			"raw_gold_block", "raw_iron_block", "raw_copper_block", "copper_block",
			"gilded_blackstone", "glowstone", "sea_lantern", "shroomlight",
			"ochre_froglight", "verdant_froglight", "pearlescent_froglight",
			"crying_obsidian", "cake", "honeycomb_block", "slime_block",
			"prismarine_bricks", "purpur_block", "quartz_block", "beacon"
	);

	private static final Set<String> SIGNATURE_BLOCKS = Set.of(
			"slime_block", "honey_block", "tnt", "magma_block", "packed_ice", "blue_ice",
			"cobweb", "sponge", "wet_sponge", "amethyst_block", "budding_amethyst",
			"sculk", "sculk_catalyst", "obsidian", "crying_obsidian", "glowstone",
			"sea_lantern", "shroomlight", "ochre_froglight", "verdant_froglight",
			"pearlescent_froglight", "cake", "hay_block", "target", "note_block",
			"bell", "lightning_rod", "soul_sand", "moss_block", "diamond_block",
			"emerald_block", "gold_block", "redstone_block", "lapis_block",
			"netherite_block", "prismarine_bricks", "purpur_block", "bone_block",
			"bamboo_mosaic", "copper_bulb", "waxed_copper_bulb", "honeycomb_block",
			"gilded_blackstone", "pointed_dripstone", "ancient_debris", "melon",
			"jack_o_lantern", "tinted_glass", "powder_snow_cauldron"
	);

	private static final Set<String> UNSAFE_ITEMS = Set.of(
			"air", "barrier", "light", "debug_stick", "knowledge_book",
			"command_block", "chain_command_block", "repeating_command_block",
			"command_block_minecart", "structure_block", "structure_void",
			"jigsaw", "spawner", "trial_spawner", "vault", "bedrock",
			"end_portal_frame", "reinforced_deepslate", "test_block",
			"test_instance_block", "frogspawn"
	);

	private static final Set<String> NOVELTY_ITEMS = Set.of(
			"potato", "baked_potato", "poisonous_potato", "sponge", "wet_sponge",
			"slime_ball", "clock", "compass", "recovery_compass", "spyglass",
			"goat_horn", "lead", "name_tag", "saddle", "cookie", "cake",
			"pufferfish", "spider_eye", "rotten_flesh", "bone", "feather",
			"egg", "snowball", "ender_pearl", "firework_rocket",
			"carved_pumpkin", "totem_of_undying", "bell", "wind_charge",
			"magma_cream", "honey_bottle", "chorus_fruit", "popped_chorus_fruit",
			"slime_block", "anvil", "fishing_rod", "carrot_on_a_stick", "suspicious_stew"
	);

	private static final Set<String> TREASURE_ITEMS = Set.of(
			"diamond", "emerald", "gold_ingot", "iron_ingot", "netherite_ingot",
			"netherite_scrap", "amethyst_shard", "golden_apple", "enchanted_golden_apple",
			"totem_of_undying", "ender_pearl", "blaze_rod", "ghast_tear",
			"heart_of_the_sea", "nautilus_shell", "echo_shard", "heavy_core",
			"breeze_rod", "experience_bottle", "elytra", "trident", "mace",
			"diamond_block", "emerald_block", "gold_block", "netherite_upgrade_smithing_template"
	);

	private static final Set<String> SIGNATURE_ITEMS = Set.of(
			"wind_charge", "ender_pearl", "chorus_fruit", "trident", "mace", "elytra",
			"firework_rocket", "totem_of_undying", "golden_apple", "enchanted_golden_apple",
			"goat_horn", "spyglass", "fishing_rod", "crossbow", "bow", "shield",
			"snowball", "egg", "experience_bottle", "water_bucket", "lava_bucket",
			"powder_snow_bucket", "milk_bucket", "slime_ball", "tnt", "flint_and_steel",
			"lead", "saddle", "cake", "pufferfish", "suspicious_stew", "anvil", "bell",
			"clock", "compass", "recovery_compass", "sponge", "name_tag", "breeze_rod",
			"heavy_core", "echo_shard", "heart_of_the_sea", "end_crystal",
			"diamond", "emerald", "netherite_ingot", "golden_carrot", "speckled_melon",
			"lucky_sword", "lucky_bow", "lucky_potion", "lucky_block", "chaos_lucky_block"
	);

	private static final Set<String> EXCLUDED_ENTITIES = Set.of(
			"player", "ender_dragon", "marker", "interaction",
			"item_display", "block_display", "text_display",
			"fishing_bobber", "painting", "leash_knot",
			"item_frame", "glow_item_frame", "falling_block",
			"item", "experience_orb", "armor_stand", "area_effect_cloud",
			"mannequin", "lightning_bolt", "tnt", "tnt_minecart",
			"chest_minecart", "hopper_minecart", "furnace_minecart",
			"command_block_minecart", "spawner_minecart", "minecart",
			"eye_of_ender", "evoker_fangs", "ominous_item_spawner",
			"arrow", "spectral_arrow", "trident", "snowball", "egg",
			"ender_pearl", "fireball", "small_fireball", "dragon_fireball",
			"wither_skull", "shulker_bullet", "llama_spit", "wind_charge",
			"breeze_wind_charge", "potion", "experience_bottle", "firework_rocket",
			"block_attached", "acacia_boat", "birch_boat", "cherry_boat",
			"dark_oak_boat", "jungle_boat", "mangrove_boat", "oak_boat",
			"pale_oak_boat", "spruce_boat", "bamboo_raft"
	);

	private static final Set<String> LIVING_MISC_ENTITIES = Set.of(
			"villager", "wandering_trader", "iron_golem", "snow_golem",
			"copper_golem", "allay", "happy_ghast"
	);

	private static final Set<String> BOSS_ENTITIES = Set.of(
			"wither", "warden", "elder_guardian", "ravager"
	);

	private CatalogFilters() {
	}

	public static boolean isSafeBlock(Identifier id) {
		String path = id.getPath();
		if (UNSAFE_BLOCKS.contains(path)) {
			return false;
		}
		return !path.contains("command_block")
				&& !path.endsWith("_bed")
				&& !path.endsWith("_door")
				&& !path.endsWith("_banner")
				&& !path.endsWith("_sign")
				&& !path.endsWith("_hanging_sign")
				&& !path.contains("potted_")
				&& !path.contains("candle_cake")
				&& !path.contains("cauldron");
	}

	public static boolean isHazardBlock(Identifier id) {
		return HAZARD_BLOCKS.contains(id.getPath());
	}

	public static boolean isValuableBlock(Identifier id) {
		String path = id.getPath();
		return VALUABLE_BLOCKS.contains(path) || path.endsWith("_ore");
	}

	public static boolean isSignatureBlock(Identifier id) {
		return SIGNATURE_BLOCKS.contains(id.getPath()) || !"minecraft".equals(id.getNamespace());
	}

	public static boolean isSafeItem(Identifier id) {
		String path = id.getPath();
		if (UNSAFE_ITEMS.contains(path)) {
			return false;
		}
		return !path.contains("command_block") && !path.contains("debug");
	}

	public static boolean isTreasureItem(Identifier id) {
		String path = id.getPath();
		return TREASURE_ITEMS.contains(path)
				|| path.contains("diamond_")
				|| path.contains("netherite_")
				|| path.contains("music_disc_")
				|| path.contains("smithing_template");
	}

	public static boolean isNoveltyItem(Identifier id) {
		String path = id.getPath();
		return NOVELTY_ITEMS.contains(path) || path.startsWith("music_disc_");
	}

	public static boolean isSignatureItem(Identifier id) {
		String path = id.getPath();
		return SIGNATURE_ITEMS.contains(path)
				|| path.startsWith("music_disc_")
				|| !"minecraft".equals(id.getNamespace());
	}

	public static boolean isAllowedEntity(Identifier id, boolean isBossList) {
		String path = id.getPath();
		if (EXCLUDED_ENTITIES.contains(path)
				|| path.endsWith("_boat")
				|| path.endsWith("_chest_boat")
				|| path.endsWith("_raft")
				|| path.endsWith("_chest_raft")
				|| path.endsWith("_minecart")
				|| path.endsWith("_arrow")
				|| path.endsWith("_fireball")) {
			return false;
		}
		return isBossList == BOSS_ENTITIES.contains(path);
	}

	public static boolean isAllowedLivingMiscEntity(Identifier id) {
		if (!isAllowedEntity(id, false)) {
			return false;
		}
		String path = id.getPath();
		return LIVING_MISC_ENTITIES.contains(path)
				|| path.contains("golem")
				|| path.contains("villager")
				|| path.contains("allay");
	}

	public static boolean isBossEntity(Identifier id) {
		return BOSS_ENTITIES.contains(id.getPath());
	}

	public static boolean isSuitableStructureSize(Identifier id, int sizeX, int sizeY, int sizeZ) {
		int volume = sizeX * sizeY * sizeZ;
		if (volume < 8 || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) {
			return false;
		}
		if (sizeX > 20 || sizeY > 20 || sizeZ > 20) {
			return false;
		}
		String path = id.getPath();
		return !path.contains("ancient_city/city_center") && !path.contains("end_city/");
	}

	public static boolean isSuitableSound(Identifier id) {
		String path = id.getPath();
		if (path.startsWith("music.") || path.startsWith("music_disc.") || path.startsWith("ambient.")) {
			return false;
		}
		return !path.endsWith(".loop") && !path.contains("intentionally_empty");
	}
}
