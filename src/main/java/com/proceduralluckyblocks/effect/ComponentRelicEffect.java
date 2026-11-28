package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;

public record ComponentRelicEffect(
		String relicMode,
		Item baseItem,
		Optional<Item> remainderItem,
		List<Identifier> enchantments,
		int enchantLevel,
		List<Holder<MobEffect>> effects,
		String attributeName,
		double attributeDelta,
		String attributeOp,
		String primaryColor,
		Optional<Identifier> jukeboxSong,
		List<Identifier> trimIds,
		Optional<String> customName,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<ComponentRelicEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("relic_mode", "edible_relic").forGetter(ComponentRelicEffect::relicMode),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("base_item", Items.GOLDEN_APPLE).forGetter(ComponentRelicEffect::baseItem),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("remainder_item").forGetter(ComponentRelicEffect::remainderItem),
			Identifier.CODEC.listOf().optionalFieldOf("enchantments", List.of()).forGetter(ComponentRelicEffect::enchantments),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("enchant_level", 2).forGetter(ComponentRelicEffect::enchantLevel),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().listOf().optionalFieldOf("effects", List.of()).forGetter(ComponentRelicEffect::effects),
			Codec.STRING.optionalFieldOf("attribute", "jump_strength").forGetter(ComponentRelicEffect::attributeName),
			Codec.DOUBLE.optionalFieldOf("attribute_delta", 0.5).forGetter(ComponentRelicEffect::attributeDelta),
			Codec.STRING.optionalFieldOf("attribute_op", "add_multiplied_base").forGetter(ComponentRelicEffect::attributeOp),
			Codec.STRING.optionalFieldOf("primary_color", "cyan").forGetter(ComponentRelicEffect::primaryColor),
			Identifier.CODEC.optionalFieldOf("jukebox_song").forGetter(ComponentRelicEffect::jukeboxSong),
			Identifier.CODEC.listOf().optionalFieldOf("trim_ids", List.of()).forGetter(ComponentRelicEffect::trimIds),
			Codec.STRING.optionalFieldOf("custom_name").forGetter(ComponentRelicEffect::customName),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(ComponentRelicEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ComponentRelicEffect::offset)
	).apply(instance, ComponentRelicEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.COMPONENT_RELIC;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		ItemStack relic = buildRelicStack(level);
		ItemEntity drop = new ItemEntity(level, origin.getX() + 0.5, origin.getY() + 0.65, origin.getZ() + 0.5, relic);
		drop.setPickUpDelay(8);
		drop.setDeltaMovement(0.0, 0.28, 0.0);
		drop.syncVelocity = true;
		level.addFreshEntity(drop);
	}

	public ItemStack buildRelicStack(ServerLevel level) {
		String mode = relicMode == null ? "edible_relic" : relicMode.toLowerCase(Locale.ROOT);
		DyeColor dye = resolveDyeColor(primaryColor);
		List<MobEffectInstance> effectInstances = toEffectInstances(effects, 260, 0);
		Item targetItem = resolveModeItem(mode, baseItem);
		ItemStack stack = new ItemStack(targetItem);

		switch (mode) {
			case "edible_relic" -> {
				stack.set(DataComponents.FOOD, new FoodProperties(4, 2.4F, true));
				Consumable.Builder cb = Consumable.builder()
						.consumeSeconds(1.2F)
						.animation(ItemUseAnimation.EAT)
						.hasConsumeParticles(true);
				if (!effectInstances.isEmpty()) {
					cb.onConsume(new ApplyStatusEffectsConsumeEffect(effectInstances));
				}
				stack.set(DataComponents.CONSUMABLE, cb.build());
				remainderItem.ifPresent(rem -> {
					if (rem != Items.AIR) {
						stack.set(DataComponents.USE_REMAINDER, new UseRemainder(ItemStackTemplate.fromNonEmptyStack(new ItemStack(rem))));
					}
				});
				applyEnchants(level, stack, enchantments, Math.min(2, enchantLevel));
			}
			case "totem_relic" -> {
				List<net.minecraft.world.item.consume_effects.ConsumeEffect> deathEffects = new ArrayList<>();
				deathEffects.add(ClearAllStatusEffectsConsumeEffect.INSTANCE);
				if (!effectInstances.isEmpty()) {
					deathEffects.add(new ApplyStatusEffectsConsumeEffect(effectInstances));
				}
				stack.set(DataComponents.DEATH_PROTECTION, new DeathProtection(deathEffects));
				stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
				applyEnchants(level, stack, enchantments, enchantLevel);
			}
			case "wearable_charm" -> {
				stack.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
						.setEquipSound(SoundEvents.ARMOR_EQUIP_GENERIC)
						.build());
				applyAttributeModifier(stack, attributeName, attributeDelta, attributeOp, EquipmentSlotGroup.HEAD);
				if (stack.has(DataComponents.MAX_DAMAGE)) {
					stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
				}
				applyEnchants(level, stack, enchantments, enchantLevel);
			}
			case "attribute_tool" -> {
				applyAttributeModifier(stack, attributeName, attributeDelta, attributeOp, EquipmentSlotGroup.MAINHAND);
				stack.set(DataComponents.WEAPON, new Weapon(1, 2.0F));
				if (stack.getMaxStackSize() == 1 && !stack.has(DataComponents.GLIDER)) {
					stack.set(DataComponents.GLIDER, Unit.INSTANCE);
				}
				applyEnchants(level, stack, enchantments, enchantLevel);
			}
			case "custom_brew" -> {
				stack.set(DataComponents.POTION_CONTENTS, new PotionContents(
						Optional.empty(),
						Optional.of(dye.getTextureDiffuseColor()),
						effectInstances,
						Optional.empty()
				));
				stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			}
			case "trimmed_gear" -> {
				Identifier itemId = BuiltInRegistries.ITEM.getKey(targetItem);
				if (itemId != null && itemId.getPath().startsWith("leather_")) {
					stack.set(DataComponents.DYED_COLOR, new DyedItemColor(dye.getTextureDiffuseColor()));
				}
				resolveArmorTrim(level, trimIds).ifPresent(trim -> stack.set(DataComponents.TRIM, trim));
				applyAttributeModifier(stack, attributeName, attributeDelta * 0.6, attributeOp, EquipmentSlotGroup.CHEST);
				applyEnchants(level, stack, enchantments, enchantLevel);
			}
			case "music_relic" -> {
				resolveJukeboxSong(level, jukeboxSong.orElse(null)).ifPresent(song ->
						stack.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(song)));
				stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
				applyEnchants(level, stack, enchantments, Math.min(2, enchantLevel));
			}
			default -> applyEnchants(level, stack, enchantments, enchantLevel);
		}

		customName.filter(name -> !name.isBlank()).ifPresent(name ->
				stack.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(ChatFormatting.GOLD)));
		stack.set(DataComponents.LORE, new ItemLore(List.of(
				Component.literal("Vanilla Alchemy: " + mode.replace('_', ' ')).withStyle(ChatFormatting.AQUA)
		)));
		return stack;
	}

	private static Item resolveModeItem(String mode, Item fallback) {
		if ("custom_brew".equals(mode)) {
			return Items.SPLASH_POTION;
		}
		if ("trimmed_gear".equals(mode)) {
			Equippable eq = fallback.components().get(DataComponents.EQUIPPABLE);
			if (eq != null && eq.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
				return fallback;
			}
			return Items.LEATHER_CHESTPLATE;
		}
		return fallback == Items.AIR ? Items.DIAMOND : fallback;
	}

	private static void applyAttributeModifier(
			ItemStack stack,
			String attrName,
			double delta,
			String opName,
			EquipmentSlotGroup slotGroup
	) {
		Holder<Attribute> holder = TemporaryAttributeEffect.resolveAttribute(attrName);
		if (holder == null) {
			return;
		}
		AttributeModifier.Operation op = TemporaryAttributeEffect.resolveOperation(opName);
		ItemAttributeModifiers current = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
		for (var entry : current.modifiers()) {
			builder.add(entry.attribute(), entry.modifier(), entry.slot(), entry.display());
		}
		builder.add(holder, new AttributeModifier(
				ProceduralLuckyBlocks.id("relic_attr/" + attrName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_")),
				delta,
				op
		), slotGroup);
		stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
	}

	private static void applyEnchants(ServerLevel level, ItemStack stack, List<Identifier> enchantIds, int maxLevel) {
		if (enchantIds == null || enchantIds.isEmpty()) {
			return;
		}
		var lookup = level.registryAccess().lookup(Registries.ENCHANTMENT);
		if (lookup.isEmpty()) {
			return;
		}
		Registry<Enchantment> reg = lookup.get();
		int lvl = Math.clamp(maxLevel, 1, 5);
		for (int i = 0; i < Math.min(2, enchantIds.size()); i++) {
			Identifier id = enchantIds.get(i);
			Optional<Holder.Reference<Enchantment>> ref = reg.get(ResourceKey.create(Registries.ENCHANTMENT, id));
			if (ref.isPresent()) {
				stack.enchant(ref.get(), i == 0 ? lvl : Math.max(1, lvl - 1));
			}
		}
	}

	public static Optional<Holder<JukeboxSong>> resolveJukeboxSong(ServerLevel level, Identifier songId) {
		var lookup = level.registryAccess().lookup(Registries.JUKEBOX_SONG);
		if (lookup.isEmpty()) {
			return Optional.empty();
		}
		Registry<JukeboxSong> reg = lookup.get();
		if (songId != null) {
			Optional<Holder.Reference<JukeboxSong>> direct = reg.get(ResourceKey.create(Registries.JUKEBOX_SONG, songId));
			if (direct.isPresent()) {
				return Optional.of(direct.get());
			}
		}
		return reg.listElements().findFirst().map(h -> (Holder<JukeboxSong>) h);
	}

	public static Optional<ArmorTrim> resolveArmorTrim(ServerLevel level, List<Identifier> trimIds) {
		var patternLookup = level.registryAccess().lookup(Registries.TRIM_PATTERN);
		var materialLookup = level.registryAccess().lookup(Registries.TRIM_MATERIAL);
		if (patternLookup.isEmpty() || materialLookup.isEmpty()) {
			return Optional.empty();
		}
		Identifier patternId = trimIds != null && !trimIds.isEmpty() ? trimIds.get(0) : null;
		Identifier materialId = trimIds != null && trimIds.size() > 1 ? trimIds.get(1) : null;

		Optional<Holder<TrimPattern>> pattern = patternId != null
				? patternLookup.get().get(ResourceKey.create(Registries.TRIM_PATTERN, patternId)).map(h -> (Holder<TrimPattern>) h)
				: Optional.empty();
		if (pattern.isEmpty()) {
			pattern = patternLookup.get().listElements().findFirst().map(h -> (Holder<TrimPattern>) h);
		}

		Optional<Holder<TrimMaterial>> material = materialId != null
				? materialLookup.get().get(ResourceKey.create(Registries.TRIM_MATERIAL, materialId)).map(h -> (Holder<TrimMaterial>) h)
				: Optional.empty();
		if (material.isEmpty()) {
			material = materialLookup.get().listElements().findFirst().map(h -> (Holder<TrimMaterial>) h);
		}

		if (pattern.isPresent() && material.isPresent()) {
			return Optional.of(new ArmorTrim(material.get(), pattern.get()));
		}
		return Optional.empty();
	}

	public static List<MobEffectInstance> toEffectInstances(List<Holder<MobEffect>> effects, int durationTicks, int amplifier) {
		List<MobEffectInstance> list = new ArrayList<>();
		if (effects != null) {
			for (Holder<MobEffect> holder : effects) {
				list.add(new MobEffectInstance(holder, durationTicks, amplifier));
			}
		}
		return list;
	}

	public static DyeColor resolveDyeColor(String colorName) {
		if (colorName != null && !colorName.isBlank()) {
			String normalized = colorName.trim().toLowerCase(Locale.ROOT);
			for (DyeColor color : DyeColor.values()) {
				if (color.getName().equals(normalized)) {
					return color;
				}
			}
		}
		return DyeColor.CYAN;
	}
}
