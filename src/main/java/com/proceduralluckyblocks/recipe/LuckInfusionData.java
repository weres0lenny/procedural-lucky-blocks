package com.proceduralluckyblocks.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.data.ChaosBlockData;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Pure data definition for datapack-driven Luck Infusion recipes, kept decoupled from
 * Minecraft's static {@code Recipe} registry bootstrap so it can be decoded in unit tests too.
 */
public record LuckInfusionData(
		Identifier baseItem,
		int minLuck,
		int maxLuck,
		Map<Identifier, Integer> itemLuckValues,
		Map<TagKey<Item>, Integer> tagLuckValues
) {
	public static final Identifier DEFAULT_BASE_ITEM = ProceduralLuckyBlocks.id("chaos_lucky_block");

	public static final Codec<TagKey<Item>> TAG_KEY_CODEC = Codec.STRING.comapFlatMap(
			raw -> {
				String clean = raw == null ? "" : raw.trim();
				if (clean.startsWith("#")) {
					clean = clean.substring(1);
				}
				return Identifier.read(clean).map(id -> TagKey.create(Registries.ITEM, id));
			},
			tag -> "#" + tag.location()
	);

	public static final MapCodec<LuckInfusionData> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.optionalFieldOf("base_item", DEFAULT_BASE_ITEM).forGetter(LuckInfusionData::baseItem),
			Codec.intRange(ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK)
					.optionalFieldOf("min_luck", ChaosBlockData.MIN_LUCK)
					.forGetter(LuckInfusionData::minLuck),
			Codec.intRange(ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK)
					.optionalFieldOf("max_luck", ChaosBlockData.MAX_LUCK)
					.forGetter(LuckInfusionData::maxLuck),
			Codec.unboundedMap(Identifier.CODEC, Codec.intRange(-100, 100))
					.optionalFieldOf("item_luck", Map.of())
					.forGetter(LuckInfusionData::itemLuckValues),
			Codec.unboundedMap(TAG_KEY_CODEC, Codec.intRange(-100, 100))
					.optionalFieldOf("tag_luck", Map.of())
					.forGetter(LuckInfusionData::tagLuckValues)
	).apply(instance, LuckInfusionData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, LuckInfusionData> STREAM_CODEC = StreamCodec.composite(
			Identifier.STREAM_CODEC,
			LuckInfusionData::baseItem,
			ByteBufCodecs.VAR_INT,
			LuckInfusionData::minLuck,
			ByteBufCodecs.VAR_INT,
			LuckInfusionData::maxLuck,
			ByteBufCodecs.map(LinkedHashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.VAR_INT),
			data -> new LinkedHashMap<>(data.itemLuckValues()),
			ByteBufCodecs.map(LinkedHashMap::new, TagKey.streamCodec(Registries.ITEM), ByteBufCodecs.VAR_INT),
			data -> new LinkedHashMap<>(data.tagLuckValues()),
			LuckInfusionData::new
	);

	public LuckInfusionData {
		baseItem = baseItem == null ? DEFAULT_BASE_ITEM : baseItem;
		int clampedMin = Math.clamp(minLuck, ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK);
		int clampedMax = Math.clamp(maxLuck, ChaosBlockData.MIN_LUCK, ChaosBlockData.MAX_LUCK);
		minLuck = Math.min(clampedMin, clampedMax);
		maxLuck = Math.max(clampedMin, clampedMax);
		itemLuckValues = itemLuckValues == null
				? Map.of()
				: Collections.unmodifiableMap(new LinkedHashMap<>(itemLuckValues));
		tagLuckValues = tagLuckValues == null
				? Map.of()
				: Collections.unmodifiableMap(new LinkedHashMap<>(tagLuckValues));
	}
}
