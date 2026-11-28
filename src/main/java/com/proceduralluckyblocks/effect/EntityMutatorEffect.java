package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record EntityMutatorEffect(
		String mutationKind,
		double radius,
		Optional<Item> propItem,
		Optional<Holder<MobEffect>> mobEffect,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<EntityMutatorEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("mutation_kind", "pinata_curse").forGetter(EntityMutatorEffect::mutationKind),
			Codec.doubleRange(2.0, 24.0).optionalFieldOf("radius", 8.0).forGetter(EntityMutatorEffect::radius),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("prop_item").forGetter(EntityMutatorEffect::propItem),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("mob_effect").forGetter(EntityMutatorEffect::mobEffect),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(EntityMutatorEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(EntityMutatorEffect::offset)
	).apply(instance, EntityMutatorEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.ENTITY_MUTATOR;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		Vec3 center = Vec3.atCenterOf(anchor.resolve(context, offset));
		double rSq = radius * radius;
		AABB box = AABB.ofSize(center, radius * 2.0, radius * 2.0, radius * 2.0);
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e ->
				e.isAlive() && e.distanceToSqr(center) <= rSq
		);
		String kind = mutationKind.toLowerCase(Locale.ROOT);
		Item prop = propItem.orElse(Items.COOKIE);

		for (LivingEntity target : targets) {
			switch (kind) {
				case "shrink_frenzy" -> ActiveChaosManager.applyTemporaryAttribute(
						target, Attributes.SCALE, ProceduralLuckyBlocks.id("mutator_scale"), -0.55,
						AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 240
				);
				case "titan_growth" -> ActiveChaosManager.applyTemporaryAttribute(
						target, Attributes.SCALE, ProceduralLuckyBlocks.id("mutator_scale"), 0.85,
						AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 240
				);
				case "bouncy_party" -> {
					ActiveChaosManager.applyTemporaryAttribute(
							target, Attributes.BOUNCINESS, ProceduralLuckyBlocks.id("mutator_bounce"), 0.9,
							AttributeModifier.Operation.ADD_VALUE, 240
					);
					target.setDeltaMovement(target.getDeltaMovement().add(0.0, 0.55, 0.0));
					target.syncVelocity = true;
				}
				case "sky_launch" -> {
					target.setDeltaMovement(target.getDeltaMovement().add(0.0, 0.85, 0.0));
					target.syncVelocity = true;
				}
				case "funny_hats" -> {
					if (!(target instanceof Player) && target.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
						ItemStack hat = new ItemStack(prop);
						hat.set(DataComponents.CUSTOM_NAME, Component.literal("Chaos Hat").withStyle(ChatFormatting.YELLOW));
						target.setItemSlot(EquipmentSlot.HEAD, hat);
					}
					mobEffect.ifPresent(eff -> target.addEffect(new MobEffectInstance(eff, 160, 0, false, true)));
				}
				default -> { // pinata_curse
					if (!(target instanceof Player)) {
						target.setCustomName(Component.literal("Loot Pinata").withStyle(ChatFormatting.LIGHT_PURPLE));
						target.setCustomNameVisible(true);
						final Vec3 lastPos = target.position();
						ActiveChaosManager.watchMobDeath(level, target.getUUID(), 300, () -> {
							Vec3 burstPos = target.position().lengthSqr() > 0.0 ? target.position() : lastPos;
							for (int i = 0; i < 3; i++) {
								ItemEntity drop = new ItemEntity(level, burstPos.x, burstPos.y + 0.5, burstPos.z, new ItemStack(prop));
								double a = (2.0 * Math.PI * i) / 3.0;
								drop.setDeltaMovement(new Vec3(Math.cos(a) * 0.3, 0.45, Math.sin(a) * 0.3));
								drop.syncVelocity = true;
								level.addFreshEntity(drop);
							}
							level.sendParticles(ParticleTypes.FIREWORK, burstPos.x, burstPos.y + 0.6, burstPos.z, 15, 0.4, 0.4, 0.4, 0.06);
						});
					}
				}
			}
		}
	}
}
