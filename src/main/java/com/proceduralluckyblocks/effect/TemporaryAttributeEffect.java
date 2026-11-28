package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record TemporaryAttributeEffect(
		String attribute,
		double amount,
		String operation,
		int durationTicks,
		String target,
		double radius,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	private static final Map<String, Holder<Attribute>> ATTRIBUTE_MAP = Map.ofEntries(
			Map.entry("scale", Attributes.SCALE),
			Map.entry("gravity", Attributes.GRAVITY),
			Map.entry("bounciness", Attributes.BOUNCINESS),
			Map.entry("friction_modifier", Attributes.FRICTION_MODIFIER),
			Map.entry("jump_strength", Attributes.JUMP_STRENGTH),
			Map.entry("movement_speed", Attributes.MOVEMENT_SPEED),
			Map.entry("step_height", Attributes.STEP_HEIGHT),
			Map.entry("block_interaction_range", Attributes.BLOCK_INTERACTION_RANGE),
			Map.entry("entity_interaction_range", Attributes.ENTITY_INTERACTION_RANGE),
			Map.entry("attack_knockback", Attributes.ATTACK_KNOCKBACK),
			Map.entry("mining_efficiency", Attributes.MINING_EFFICIENCY),
			Map.entry("camera_distance", Attributes.CAMERA_DISTANCE),
			Map.entry("safe_fall_distance", Attributes.SAFE_FALL_DISTANCE)
	);

	public static final MapCodec<TemporaryAttributeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.fieldOf("attribute").forGetter(TemporaryAttributeEffect::attribute),
			Codec.DOUBLE.fieldOf("amount").forGetter(TemporaryAttributeEffect::amount),
			Codec.STRING.optionalFieldOf("operation", "add_multiplied_base").forGetter(TemporaryAttributeEffect::operation),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration_ticks", 240).forGetter(TemporaryAttributeEffect::durationTicks),
			Codec.STRING.optionalFieldOf("target", "player").forGetter(TemporaryAttributeEffect::target),
			Codec.doubleRange(1.0, 32.0).optionalFieldOf("radius", 8.0).forGetter(TemporaryAttributeEffect::radius),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.PLAYER).forGetter(TemporaryAttributeEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(TemporaryAttributeEffect::offset)
	).apply(instance, TemporaryAttributeEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.TEMPORARY_ATTRIBUTE;
	}

	@Override
	public void execute(ProceduralContext context) {
		Holder<Attribute> holder = resolveAttribute(attribute);
		if (holder == null) {
			return;
		}
		AttributeModifier.Operation op = resolveOperation(operation);
		IdentifierKey key = new IdentifierKey(attribute);
		var modifierId = ProceduralLuckyBlocks.id("temp_attr/" + key.sanitized());
		int ticks = Math.min(durationTicks, 1200);

		switch (target.toLowerCase(Locale.ROOT)) {
			case "target" -> {
				LivingEntity living = context.targetEntity() instanceof LivingEntity t ? t : context.player();
				if (living != null) {
					ActiveChaosManager.applyTemporaryAttribute(living, holder, modifierId, amount, op, ticks);
				}
			}
			case "nearby_living" -> applyToNearby(context, holder, modifierId, op, ticks, false);
			case "all_nearby" -> applyToNearby(context, holder, modifierId, op, ticks, true);
			default -> {
				if (context.player() != null) {
					ActiveChaosManager.applyTemporaryAttribute(context.player(), holder, modifierId, amount, op, ticks);
				} else {
					applyToNearby(context, holder, modifierId, op, ticks, true);
				}
			}
		}
	}

	private void applyToNearby(
			ProceduralContext context,
			Holder<Attribute> holder,
			net.minecraft.resources.Identifier modifierId,
			AttributeModifier.Operation op,
			int ticks,
			boolean includePlayer
	) {
		Vec3 center = Vec3.atCenterOf(anchor.resolve(context, offset));
		double rSq = radius * radius;
		AABB box = AABB.ofSize(center, radius * 2.0, radius * 2.0, radius * 2.0);
		List<LivingEntity> entities = context.level().getEntitiesOfClass(LivingEntity.class, box, living ->
				(includePlayer || living != context.player()) && living.distanceToSqr(center) <= rSq
		);
		for (LivingEntity living : entities) {
			ActiveChaosManager.applyTemporaryAttribute(living, holder, modifierId, amount, op, ticks);
		}
	}

	public static Holder<Attribute> resolveAttribute(String name) {
		if (name == null) {
			return null;
		}
		String clean = name.toLowerCase(Locale.ROOT);
		int colon = clean.indexOf(':');
		if (colon >= 0) {
			clean = clean.substring(colon + 1);
		}
		return ATTRIBUTE_MAP.get(clean);
	}

	public static AttributeModifier.Operation resolveOperation(String opName) {
		return switch (opName.toLowerCase(Locale.ROOT)) {
			case "add_value" -> AttributeModifier.Operation.ADD_VALUE;
			case "add_multiplied_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
			default -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
		};
	}

	private record IdentifierKey(String raw) {
		String sanitized() {
			String lower = raw.toLowerCase(Locale.ROOT);
			int colon = lower.indexOf(':');
			if (colon >= 0) {
				lower = lower.substring(colon + 1);
			}
			return lower.replaceAll("[^a-z0-9_]", "_");
		}
	}
}
