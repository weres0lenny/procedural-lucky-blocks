package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.equipment.Equippable;

public record MobTotemEffect(
		List<EntityType<?>> entities,
		float baseScale,
		boolean glowing,
		boolean armored,
		Optional<Item> gearItem,
		Optional<Holder<Enchantment>> enchantment,
		Optional<Holder<MobEffect>> potionEffect,
		Optional<String> totemTitle,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<MobTotemEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf().fieldOf("entities").forGetter(MobTotemEffect::entities),
			Codec.floatRange(0.25F, 4.0F).optionalFieldOf("base_scale", 1.0F).forGetter(MobTotemEffect::baseScale),
			Codec.BOOL.optionalFieldOf("glowing", false).forGetter(MobTotemEffect::glowing),
			Codec.BOOL.optionalFieldOf("armored", false).forGetter(MobTotemEffect::armored),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("gear_item").forGetter(MobTotemEffect::gearItem),
			Enchantment.CODEC.optionalFieldOf("enchantment").forGetter(MobTotemEffect::enchantment),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("potion_effect").forGetter(MobTotemEffect::potionEffect),
			Codec.STRING.optionalFieldOf("totem_title").forGetter(MobTotemEffect::totemTitle),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(MobTotemEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(MobTotemEffect::offset)
	).apply(instance, MobTotemEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.MOB_TOTEM;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (entities.isEmpty()) {
			return;
		}
		ServerLevel level = context.level();
		BlockPos targetPos = anchor.resolve(context, offset);
		int count = Math.min(entities.size(), 5);
		List<Entity> spawned = new ArrayList<>(count);

		for (int i = 0; i < count; i++) {
			EntityType<?> type = entities.get(i);
			Entity entity = type.create(level, EntitySpawnReason.TRIGGERED);
			if (entity == null) {
				continue;
			}
			entity.setPos(targetPos.getX() + 0.5, targetPos.getY() + i * 0.9, targetPos.getZ() + 0.5);
			if (i == count - 1 && totemTitle.isPresent() && !totemTitle.get().isBlank()) {
				entity.setCustomName(Component.literal(totemTitle.get()));
				entity.setCustomNameVisible(true);
			}
			if (entity instanceof LivingEntity living) {
				configureLivingLayer(living, i);
			}
			level.addFreshEntity(entity);
			spawned.add(entity);
		}

		for (int i = 1; i < spawned.size(); i++) {
			Entity rider = spawned.get(i);
			Entity mount = spawned.get(i - 1);
			rider.startRiding(mount, true, true);
		}
	}

	private void configureLivingLayer(LivingEntity living, int layerIndex) {
		float layerScale = Math.clamp(baseScale * (1.0F - layerIndex * 0.12F), 0.3F, 3.5F);
		double delta = layerScale - 1.0;
		AttributeInstance scaleAttr = living.getAttribute(Attributes.SCALE);
		if (scaleAttr != null && Math.abs(delta) > 0.05) {
			scaleAttr.addOrUpdateTransientModifier(new AttributeModifier(
					ProceduralLuckyBlocks.id("totem_scale_" + layerIndex),
					delta,
					AttributeModifier.Operation.ADD_MULTIPLIED_BASE
			));
		}

		if (glowing) {
			living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0, false, false));
		}
		potionEffect.ifPresent(effect -> living.addEffect(new MobEffectInstance(effect, 240, 0, false, true)));

		if (armored && gearItem.isPresent()) {
			ItemStack gear = new ItemStack(gearItem.get());
			enchantment.ifPresent(ench -> gear.enchant(ench, 2));
			Equippable equippable = gear.get(DataComponents.EQUIPPABLE);
			EquipmentSlot slot = equippable != null ? equippable.slot() : EquipmentSlot.MAINHAND;
			living.setItemSlot(slot, gear);
			if (living instanceof Mob mob) {
				mob.setDropChance(slot, 0.25F);
			}
		}
	}
}
