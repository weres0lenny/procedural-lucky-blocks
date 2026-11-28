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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public record InventoryTrickEffect(
		String mode,
		Optional<Item> noveltyItem,
		int count,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	private static final int HOTBAR_SIZE = 9;

	public static final MapCodec<InventoryTrickEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("mode", "shuffle_hotbar").forGetter(InventoryTrickEffect::mode),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("novelty_item").forGetter(InventoryTrickEffect::noveltyItem),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 6).forGetter(InventoryTrickEffect::count),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.PLAYER).forGetter(InventoryTrickEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(InventoryTrickEffect::offset)
	).apply(instance, InventoryTrickEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.INVENTORY_TRICK;
	}

	@Override
	public void execute(ProceduralContext context) {
		Player player = context.player();
		String normalized = mode.toLowerCase(Locale.ROOT);
		if (player == null || "decoy_fountain".equals(normalized)) {
			spawnDecoyFountain(context);
			return;
		}

		switch (normalized) {
			case "funny_hat" -> {
				if (player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
					Item hatItem = noveltyItem.orElse(Items.CARVED_PUMPKIN);
					ItemStack hat = new ItemStack(hatItem);
					hat.set(DataComponents.CUSTOM_NAME, Component.literal("Chaos Crown").withStyle(ChatFormatting.GOLD));
					player.setItemSlot(EquipmentSlot.HEAD, hat);
					context.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.3F);
				} else {
					spawnDecoyFountain(context);
				}
			}
			default -> shuffleHotbar(player, context.random());
		}
	}

	private void shuffleHotbar(Player player, RandomSource random) {
		Inventory inv = player.getInventory();
		List<ItemStack> hotbar = new ArrayList<>(HOTBAR_SIZE);
		for (int i = 0; i < HOTBAR_SIZE; i++) {
			hotbar.add(inv.getItem(i).copy());
		}
		for (int i = HOTBAR_SIZE - 1; i > 0; i--) {
			int j = random.nextInt(i + 1);
			ItemStack tmp = hotbar.get(i);
			hotbar.set(i, hotbar.get(j));
			hotbar.set(j, tmp);
		}
		for (int i = 0; i < HOTBAR_SIZE; i++) {
			inv.setItem(i, hotbar.get(i));
		}
		inv.setChanged();
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.9F);
	}

	private void spawnDecoyFountain(ProceduralContext context) {
		Item item = noveltyItem.orElse(Items.POISONOUS_POTATO);
		BlockPos pos = anchor.resolve(context, offset);
		RandomSource random = context.random();
		int total = Math.clamp(count, 1, 16);
		for (int i = 0; i < total; i++) {
			ItemStack stack = new ItemStack(item);
			stack.set(DataComponents.CUSTOM_NAME, Component.literal("Suspicious Souvenir").withStyle(ChatFormatting.AQUA));
			ItemEntity drop = new ItemEntity(context.level(), pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, stack);
			drop.setPickUpDelay(20);
			double angle = (2.0 * Math.PI * i) / total;
			drop.setDeltaMovement(new Vec3(Math.cos(angle) * 0.35, 0.4 + random.nextDouble() * 0.25, Math.sin(angle) * 0.35));
			drop.syncVelocity = true;
			context.level().addFreshEntity(drop);
		}
	}
}
