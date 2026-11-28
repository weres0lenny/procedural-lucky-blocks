package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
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

public record MobSwarmEffect(
		List<EntityType<?>> entities,
		String formation,
		int count,
		float scale,
		boolean glowing,
		Optional<Item> gearItem,
		Optional<Holder<Enchantment>> enchantment,
		Optional<Holder<MobEffect>> mobEffect,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<MobSwarmEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf().fieldOf("entities").forGetter(MobSwarmEffect::entities),
			Codec.STRING.optionalFieldOf("formation", "circle").forGetter(MobSwarmEffect::formation),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 5).forGetter(MobSwarmEffect::count),
			Codec.floatRange(0.25F, 3.0F).optionalFieldOf("scale", 0.7F).forGetter(MobSwarmEffect::scale),
			Codec.BOOL.optionalFieldOf("glowing", false).forGetter(MobSwarmEffect::glowing),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("gear_item").forGetter(MobSwarmEffect::gearItem),
			Enchantment.CODEC.optionalFieldOf("enchantment").forGetter(MobSwarmEffect::enchantment),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("mob_effect").forGetter(MobSwarmEffect::mobEffect),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(MobSwarmEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(MobSwarmEffect::offset)
	).apply(instance, MobSwarmEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.MOB_SWARM;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (entities.isEmpty()) {
			return;
		}
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		int total = Math.clamp(count, 1, 12);
		String mode = formation.toLowerCase(Locale.ROOT);
		double radius = "ambush_ring".equals(mode) ? 4.5 : 3.0;

		for (int i = 0; i < total; i++) {
			EntityType<?> type = entities.get(context.random().nextInt(entities.size()));
			Entity entity = type.create(level, EntitySpawnReason.TRIGGERED);
			if (entity == null) {
				continue;
			}
			double angle = (2.0 * Math.PI * i) / total;
			double yOff = "parachute_drop".equals(mode) ? 7.0 : 0.2;
			double x = origin.getX() + 0.5 + Math.cos(angle) * radius;
			double y = origin.getY() + yOff;
			double z = origin.getZ() + 0.5 + Math.sin(angle) * radius;
			entity.setPos(x, y, z);

			if (entity instanceof LivingEntity living) {
				AttributeInstance scaleAttr = living.getAttribute(Attributes.SCALE);
				if (scaleAttr != null && Math.abs(scale - 1.0F) > 0.05F) {
					scaleAttr.addOrUpdateTransientModifier(new AttributeModifier(
							ProceduralLuckyBlocks.id("swarm_scale"),
							scale - 1.0F,
							AttributeModifier.Operation.ADD_MULTIPLIED_BASE
					));
				}
				if ("tiny_swarm".equals(mode)) {
					AttributeInstance speedAttr = living.getAttribute(Attributes.MOVEMENT_SPEED);
					if (speedAttr != null) {
						speedAttr.addOrUpdateTransientModifier(new AttributeModifier(
								ProceduralLuckyBlocks.id("swarm_speed"),
								0.35,
								AttributeModifier.Operation.ADD_MULTIPLIED_BASE
						));
					}
				}
				if ("parachute_drop".equals(mode)) {
					living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0, false, true));
				}
				if (glowing) {
					living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false));
				}
				mobEffect.ifPresent(eff -> living.addEffect(new MobEffectInstance(eff, 200, 0, false, true)));
				if (i == 0 && gearItem.isPresent()) {
					ItemStack stack = new ItemStack(gearItem.get());
					enchantment.ifPresent(ench -> stack.enchant(ench, 2));
					Equippable eq = stack.get(DataComponents.EQUIPPABLE);
					EquipmentSlot slot = eq != null ? eq.slot() : EquipmentSlot.MAINHAND;
					living.setItemSlot(slot, stack);
					if (living instanceof Mob mob) {
						mob.setDropChance(slot, 0.25F);
					}
				}
			}
			level.addFreshEntity(entity);
		}
	}
}
