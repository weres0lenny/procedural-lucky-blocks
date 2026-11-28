package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public record CustomTraderEffect(
		Optional<String> traderTitle,
		Optional<EntityType<?>> mountEntity,
		Block primaryBlock,
		Item primaryItem,
		Item secondaryItem,
		Item treasureItem,
		Optional<Identifier> enchantment,
		List<Holder<MobEffect>> effects,
		String primaryColor,
		int luckTier,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<CustomTraderEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("trader_title").forGetter(CustomTraderEffect::traderTitle),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("mount_entity").forGetter(CustomTraderEffect::mountEntity),
			BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("primary_block", Blocks.GOLD_BLOCK).forGetter(CustomTraderEffect::primaryBlock),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("primary_item", Items.DIAMOND_SWORD).forGetter(CustomTraderEffect::primaryItem),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("secondary_item", Items.AMETHYST_SHARD).forGetter(CustomTraderEffect::secondaryItem),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("treasure_item", Items.TOTEM_OF_UNDYING).forGetter(CustomTraderEffect::treasureItem),
			Identifier.CODEC.optionalFieldOf("enchantment").forGetter(CustomTraderEffect::enchantment),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().listOf().optionalFieldOf("effects", List.of()).forGetter(CustomTraderEffect::effects),
			Codec.STRING.optionalFieldOf("primary_color", "cyan").forGetter(CustomTraderEffect::primaryColor),
			Codec.intRange(-100, 100).optionalFieldOf("luck_tier", 0).forGetter(CustomTraderEffect::luckTier),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(CustomTraderEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(CustomTraderEffect::offset)
	).apply(instance, CustomTraderEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.CUSTOM_TRADER;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		WanderingTrader trader = EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.TRIGGERED);
		if (trader == null) {
			return;
		}
		trader.setPos(origin.getX() + 0.5, origin.getY() + 0.2, origin.getZ() + 0.5);
		trader.setDespawnDelay(6000);
		String title = traderTitle.filter(s -> !s.isBlank()).orElse("Alchemy Peddler");
		trader.setCustomName(Component.literal(title).withStyle(ChatFormatting.AQUA));
		trader.setCustomNameVisible(true);

		MerchantOffers offers = trader.getOffers();
		offers.clear();
		ItemStack gearOffer = new ItemStack(primaryItem == Items.AIR ? Items.DIAMOND : primaryItem);
		enchantment.ifPresent(enchId -> level.registryAccess().lookup(Registries.ENCHANTMENT)
				.flatMap(reg -> reg.get(ResourceKey.create(Registries.ENCHANTMENT, enchId)))
				.ifPresent(ench -> gearOffer.enchant(ench, luckTier >= 20 ? 3 : 2)));
		Item costAItem = secondaryItem == Items.AIR ? Items.EMERALD : secondaryItem;
		offers.add(new MerchantOffer(new ItemCost(costAItem, 2), gearOffer, 4, 5, 0.05F));

		DyeColor dye = ComponentRelicEffect.resolveDyeColor(primaryColor);
		var effectInstances = ComponentRelicEffect.toEffectInstances(effects, 300, 0);
		ItemStack brew = new ItemStack(Items.SPLASH_POTION);
		brew.set(DataComponents.POTION_CONTENTS, new PotionContents(
				Optional.empty(),
				Optional.of(dye.getTextureDiffuseColor()),
				effectInstances,
				Optional.empty()
		));
		brew.set(DataComponents.CUSTOM_NAME, Component.literal(title + "'s Brew").withStyle(ChatFormatting.LIGHT_PURPLE));
		Item blockCostItem = primaryBlock.asItem() != Items.AIR ? primaryBlock.asItem() : Items.COBBLESTONE;
		offers.add(new MerchantOffer(new ItemCost(blockCostItem, 4), brew, 4, 8, 0.05F));

		if (luckTier >= 0) {
			ItemStack relicSnack = new ItemStack(treasureItem == Items.AIR ? Items.GOLDEN_APPLE : treasureItem);
			if (!effectInstances.isEmpty()) {
				relicSnack.set(DataComponents.FOOD, new FoodProperties(4, 2.0F, true));
				relicSnack.set(DataComponents.CONSUMABLE, Consumable.builder()
						.consumeSeconds(1.2F)
						.onConsume(new ApplyStatusEffectsConsumeEffect(effectInstances))
						.build());
			}
			offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), relicSnack, 2, 12, 0.05F));
		} else {
			ItemStack prank = new ItemStack(Items.POISONOUS_POTATO);
			prank.set(DataComponents.CUSTOM_NAME, Component.literal("Totally Real Diamond").withStyle(ChatFormatting.YELLOW));
			offers.add(new MerchantOffer(new ItemCost(Items.DIAMOND, 16), prank, 1, 1, 0.0F));
		}

		level.addFreshEntity(trader);

		mountEntity.ifPresent(mountType -> {
			Entity mount = mountType.create(level, EntitySpawnReason.TRIGGERED);
			if (mount instanceof LivingEntity) {
				mount.setPos(origin.getX() + 0.5, origin.getY() + 0.1, origin.getZ() + 0.5);
				level.addFreshEntity(mount);
				trader.startRiding(mount, true, true);
			}
		});
	}
}
