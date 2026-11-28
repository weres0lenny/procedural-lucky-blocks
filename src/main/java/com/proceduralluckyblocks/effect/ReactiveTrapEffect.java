package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public record ReactiveTrapEffect(
		String triggerKind,
		int durationTicks,
		Optional<Block> triggerBlock,
		Optional<EntityType<?>> triggerEntity,
		String payoffKind,
		Optional<Item> payoffItem,
		Optional<EntityType<?>> payoffEntity,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<ReactiveTrapEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("trigger_kind", "on_block_break").forGetter(ReactiveTrapEffect::triggerKind),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration_ticks", 220).forGetter(ReactiveTrapEffect::durationTicks),
			BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("trigger_block").forGetter(ReactiveTrapEffect::triggerBlock),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("trigger_entity").forGetter(ReactiveTrapEffect::triggerEntity),
			Codec.STRING.optionalFieldOf("payoff_kind", "loot_jackpot").forGetter(ReactiveTrapEffect::payoffKind),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("payoff_item").forGetter(ReactiveTrapEffect::payoffItem),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("payoff_entity").forGetter(ReactiveTrapEffect::payoffEntity),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(ReactiveTrapEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ReactiveTrapEffect::offset)
	).apply(instance, ReactiveTrapEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.REACTIVE_TRAP;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		int dur = Math.clamp(durationTicks, 40, 600);
		String kind = triggerKind.toLowerCase(Locale.ROOT);

		switch (kind) {
			case "on_mob_death" -> {
				EntityType<?> type = triggerEntity.orElse(EntityTypes.ZOMBIE);
				Entity spawned = type.create(level, EntitySpawnReason.TRIGGERED);
				if (spawned != null) {
					spawned.setPos(origin.getX() + 0.5, origin.getY() + 0.2, origin.getZ() + 0.5);
					spawned.setCustomName(Component.literal("Mystery Bounty").withStyle(ChatFormatting.GOLD));
					spawned.setCustomNameVisible(true);
					if (spawned instanceof LivingEntity living) {
						living.addEffect(new MobEffectInstance(MobEffects.GLOWING, dur, 0, false, false));
					}
					level.addFreshEntity(spawned);
					ActiveChaosManager.watchMobDeath(level, spawned.getUUID(), dur, () -> triggerPayoff(level, origin, context));
				}
			}
			case "proximity_mines" -> {
				for (int i = 0; i < 3; i++) {
					double angle = (2.0 * Math.PI * i) / 3.0;
					Vec3 minePos = new Vec3(origin.getX() + 0.5 + Math.cos(angle) * 3.0, origin.getY() + 0.1, origin.getZ() + 0.5 + Math.sin(angle) * 3.0);
					ActiveChaosManager.addProximityMine(level, minePos, 1.5, dur, ParticleTypes.FLAME,
							() -> triggerPayoff(level, BlockPos.containing(minePos), context));
				}
			}
			default -> { // on_block_break
				Block bait = triggerBlock.orElse(Blocks.DIAMOND_BLOCK);
				BlockPos baitPos = origin.above();
				if (!level.isInWorldBounds(baitPos) || !level.isLoaded(baitPos)) {
					return;
				}
				BlockState existing = level.getBlockState(baitPos);
				if (existing.isAir() || BlockTransmuteEffect.canSafelyTransmute(level, baitPos, existing, true)) {
					level.setBlock(baitPos, bait.defaultBlockState(), Block.UPDATE_ALL);
					ActiveChaosManager.watchBlockBreak(level, baitPos, bait, dur,
							() -> triggerPayoff(level, baitPos, context),
							null);
				}
			}
		}
	}

	private void triggerPayoff(ServerLevel level, BlockPos pos, ProceduralContext context) {
		switch (payoffKind.toLowerCase(Locale.ROOT)) {
			case "wind_burst" -> new ProjectileBarrageEffect("wind_charge", "ring_outward", 8, 0.9, ProceduralAnchor.BLOCK, BlockPos.ZERO)
					.execute(context.withPos(pos));
			case "mini_explosion" -> level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.0F, Level.ExplosionInteraction.NONE);
			case "heal_buff" -> {
				if (context.player() != null && context.player().isAlive() && !context.player().isRemoved()) {
					context.player().heal(6.0F);
					context.player().addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
					context.player().addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
				}
			}
			case "mob_ambush" -> {
				EntityType<?> type = payoffEntity.orElse(EntityTypes.CAVE_SPIDER);
				for (int i = 0; i < 2; i++) {
					Entity spawned = type.create(level, EntitySpawnReason.TRIGGERED);
					if (spawned != null) {
						spawned.setPos(pos.getX() + 0.5 + (i == 0 ? -0.7 : 0.7), pos.getY() + 0.2, pos.getZ() + 0.5);
						level.addFreshEntity(spawned);
					}
				}
			}
			default -> { // loot_jackpot
				Item reward = payoffItem.orElse(Items.EMERALD);
				ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, new ItemStack(reward, 4));
				entity.setDeltaMovement(new Vec3(0.0, 0.45, 0.0));
				entity.syncVelocity = true;
				level.addFreshEntity(entity);
				level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0F, 1.2F);
			}
		}
	}
}
