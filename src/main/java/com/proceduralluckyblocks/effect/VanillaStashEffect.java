package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public record VanillaStashEffect(
		String stashMode,
		String primaryColor,
		List<Item> items,
		Block block,
		Optional<Identifier> enchantment,
		List<Holder<MobEffect>> effects,
		boolean allowPlaceBlocks,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<VanillaStashEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("stash_mode", "dyed_bundle").forGetter(VanillaStashEffect::stashMode),
			Codec.STRING.optionalFieldOf("primary_color", "cyan").forGetter(VanillaStashEffect::primaryColor),
			BuiltInRegistries.ITEM.byNameCodec().listOf().optionalFieldOf("items", List.of(Items.DIAMOND, Items.GOLDEN_APPLE)).forGetter(VanillaStashEffect::items),
			BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("block", Blocks.GOLD_BLOCK).forGetter(VanillaStashEffect::block),
			Identifier.CODEC.optionalFieldOf("enchantment").forGetter(VanillaStashEffect::enchantment),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().listOf().optionalFieldOf("effects", List.of()).forGetter(VanillaStashEffect::effects),
			Codec.BOOL.optionalFieldOf("allow_place_blocks", true).forGetter(VanillaStashEffect::allowPlaceBlocks),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(VanillaStashEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(VanillaStashEffect::offset)
	).apply(instance, VanillaStashEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.VANILLA_STASH;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		DyeColor dye = ComponentRelicEffect.resolveDyeColor(primaryColor);
		List<ItemStack> lootStacks = buildLootStacks(level, dye);
		String mode = stashMode == null ? "dyed_bundle" : stashMode.toLowerCase(Locale.ROOT);

		switch (mode) {
			case "shulker_box_drop" -> {
				Item shulkerItem = BuiltInRegistries.ITEM
						.getOptional(Identifier.withDefaultNamespace(dye.getName() + "_shulker_box"))
						.orElse(Items.SHULKER_BOX);
				ItemStack box = new ItemStack(shulkerItem);
				List<ItemStack> safeContents = lootStacks.stream()
						.filter(BundleContents::canItemBeInBundle)
						.toList();
				box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(safeContents));
				box.set(DataComponents.CUSTOM_NAME, Component.literal(capitalize(dye.getName()) + " Chaos Shulker").withStyle(ChatFormatting.LIGHT_PURPLE));
				dropItem(level, origin, box);
			}
			case "minecart_convoy" -> {
				if (allowPlaceBlocks) {
					for (int dx = -1; dx <= 1; dx++) {
						BlockPos railPos = origin.offset(dx, 0, 0);
						safePlace(level, railPos.below(), dx == 0 ? Blocks.REDSTONE_BLOCK.defaultBlockState() : block.defaultBlockState());
						safePlace(level, railPos, Blocks.POWERED_RAIL.defaultBlockState());
					}
				}
				MinecartChest cart = EntityTypes.CHEST_MINECART.create(level, EntitySpawnReason.TRIGGERED);
				if (cart != null) {
					cart.setPos(origin.getX() + 0.5, origin.getY() + 0.2, origin.getZ() + 0.5);
					for (int i = 0; i < Math.min(cart.getContainerSize(), lootStacks.size()); i++) {
						cart.setItem(i, lootStacks.get(i).copy());
					}
					cart.setDeltaMovement(0.28, 0.0, 0.0);
					level.addFreshEntity(cart);
				}
			}
			case "decorated_pot_trio" -> {
				if (!allowPlaceBlocks) {
					for (ItemStack stack : lootStacks) {
						dropItem(level, origin, stack);
					}
					return;
				}
				BlockPos[] positions = {origin.west(), origin, origin.east()};
				for (int i = 0; i < positions.length; i++) {
					BlockPos potPos = positions[i];
					if (safePlace(level, potPos, Blocks.DECORATED_POT.defaultBlockState())) {
						if (level.getBlockEntity(potPos) instanceof DecoratedPotBlockEntity pot) {
							pot.setTheItem(lootStacks.get(i % lootStacks.size()).copy());
							pot.setChanged();
						}
					}
				}
			}
			default -> {
				Item bundleItem = BuiltInRegistries.ITEM
						.getOptional(Identifier.withDefaultNamespace(dye.getName() + "_bundle"))
						.orElse(Items.BUNDLE);
				ItemStack bundle = new ItemStack(bundleItem);
				List<ItemStackTemplate> templates = new ArrayList<>();
				for (ItemStack stack : lootStacks) {
					if (templates.size() >= 4) {
						break;
					}
					ItemStack single = stack.copyWithCount(1);
					if (!single.isEmpty() && BundleContents.canItemBeInBundle(single)) {
						templates.add(ItemStackTemplate.fromNonEmptyStack(single));
					}
				}
				if (!templates.isEmpty()) {
					bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(templates));
				}
				bundle.set(DataComponents.CUSTOM_NAME, Component.literal(capitalize(dye.getName()) + " Mystery Bundle").withStyle(ChatFormatting.AQUA));
				dropItem(level, origin, bundle);
			}
		}
	}

	private List<ItemStack> buildLootStacks(ServerLevel level, DyeColor dye) {
		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < items.size(); i++) {
			Item item = items.get(i);
			if (item == Items.AIR) {
				continue;
			}
			ItemStack stack = new ItemStack(item, item.getDefaultMaxStackSize() > 1 ? 2 : 1);
			if (i == 0 && enchantment.isPresent()) {
				level.registryAccess().lookup(Registries.ENCHANTMENT)
						.flatMap(reg -> reg.get(ResourceKey.create(Registries.ENCHANTMENT, enchantment.get())))
						.ifPresent(ench -> stack.enchant(ench, 2));
			}
			stacks.add(stack);
		}
		if (!effects.isEmpty()) {
			ItemStack potion = new ItemStack(Items.SPLASH_POTION);
			potion.set(DataComponents.POTION_CONTENTS, new PotionContents(
					Optional.empty(),
					Optional.of(dye.getTextureDiffuseColor()),
					ComponentRelicEffect.toEffectInstances(effects, 240, 0),
					Optional.empty()
			));
			stacks.add(potion);
		}
		if (block.asItem() != Items.AIR) {
			stacks.add(new ItemStack(block.asItem(), 4));
		}
		if (stacks.isEmpty()) {
			stacks.add(new ItemStack(Items.DIAMOND, 2));
		}
		return stacks;
	}

	private static void dropItem(ServerLevel level, BlockPos origin, ItemStack stack) {
		ItemEntity entity = new ItemEntity(level, origin.getX() + 0.5, origin.getY() + 0.7, origin.getZ() + 0.5, stack);
		entity.setPickUpDelay(8);
		entity.setDeltaMovement(0.0, 0.3, 0.0);
		entity.syncVelocity = true;
		level.addFreshEntity(entity);
	}

	private static boolean safePlace(ServerLevel level, BlockPos pos, BlockState state) {
		if (!level.isInWorldBounds(pos)) {
			return false;
		}
		BlockState existing = level.getBlockState(pos);
		if (!existing.isAir()) {
			if (existing.hasBlockEntity() || existing.getDestroySpeed(level, pos) < 0.0F) {
				return false;
			}
		}
		level.setBlock(pos, state, Block.UPDATE_ALL);
		return true;
	}

	private static String capitalize(String raw) {
		if (raw == null || raw.isEmpty()) {
			return "Cyan";
		}
		return Character.toUpperCase(raw.charAt(0)) + raw.substring(1).replace('_', ' ');
	}
}
