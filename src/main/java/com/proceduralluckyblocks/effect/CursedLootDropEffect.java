package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;

public record CursedLootDropEffect(
		List<Item> items,
		Optional<Holder<Enchantment>> enchantment,
		int enchantLevel,
		int count,
		boolean glider,
		Optional<String> customName,
		Optional<String> loreLine,
		String launchPattern,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<CursedLootDropEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("items").forGetter(CursedLootDropEffect::items),
			Enchantment.CODEC.optionalFieldOf("enchantment").forGetter(CursedLootDropEffect::enchantment),
			Codec.intRange(1, 5).optionalFieldOf("enchant_level", 2).forGetter(CursedLootDropEffect::enchantLevel),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 3).forGetter(CursedLootDropEffect::count),
			Codec.BOOL.optionalFieldOf("glider", false).forGetter(CursedLootDropEffect::glider),
			Codec.STRING.optionalFieldOf("custom_name").forGetter(CursedLootDropEffect::customName),
			Codec.STRING.optionalFieldOf("lore").forGetter(CursedLootDropEffect::loreLine),
			Codec.STRING.optionalFieldOf("launch_pattern", "fountain").forGetter(CursedLootDropEffect::launchPattern),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(CursedLootDropEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(CursedLootDropEffect::offset)
	).apply(instance, CursedLootDropEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.CURSED_LOOT_DROP;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (items.isEmpty()) {
			return;
		}
		ServerLevel level = context.level();
		RandomSource random = context.random();
		BlockPos target = anchor.resolve(context, offset);
		int total = Math.clamp(count, 1, 24);
		String pattern = launchPattern.toLowerCase(Locale.ROOT);

		for (int i = 0; i < total; i++) {
			Item item = items.get(random.nextInt(items.size()));
			ItemStack stack = new ItemStack(item);
			if (i == 0 && customName.isPresent() && !customName.get().isBlank()) {
				stack.set(DataComponents.CUSTOM_NAME, Component.literal(customName.get()).withStyle(ChatFormatting.LIGHT_PURPLE));
			}
			loreLine.ifPresent(line ->
					stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(line).withStyle(ChatFormatting.GRAY))))
			);
			enchantment.ifPresent(ench -> stack.enchant(ench, Math.clamp(enchantLevel, 1, 5)));
			if (glider && stack.getMaxStackSize() == 1) {
				stack.set(DataComponents.GLIDER, Unit.INSTANCE);
			}

			double x = target.getX() + 0.5;
			double y = target.getY() + 0.7;
			double z = target.getZ() + 0.5;
			ItemEntity entity = new ItemEntity(level, x, y, z, stack);
			entity.setPickUpDelay(10);

			Vec3 velocity = switch (pattern) {
				case "ring" -> {
					double angle = (2.0 * Math.PI * i) / total;
					yield new Vec3(Math.cos(angle) * 0.35, 0.35, Math.sin(angle) * 0.35);
				}
				case "pinata" -> {
					double angle = random.nextDouble() * Math.PI * 2.0;
					double spd = 0.25 + random.nextDouble() * 0.45;
					yield new Vec3(Math.cos(angle) * spd, 0.45 + random.nextDouble() * 0.4, Math.sin(angle) * spd);
				}
				default -> new Vec3((random.nextDouble() - 0.5) * 0.35, 0.4 + random.nextDouble() * 0.35, (random.nextDouble() - 0.5) * 0.35);
			};
			entity.setDeltaMovement(velocity);
			entity.syncVelocity = true;
			level.addFreshEntity(entity);
		}
	}
}
