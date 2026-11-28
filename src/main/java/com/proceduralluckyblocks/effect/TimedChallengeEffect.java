package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public record TimedChallengeEffect(
		String challengeKind,
		int durationTicks,
		Optional<Block> coreBlock,
		Optional<Item> rewardItem,
		Optional<EntityType<?>> punishmentEntity,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<TimedChallengeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("challenge_kind", "freeze_statue").forGetter(TimedChallengeEffect::challengeKind),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration_ticks", 80).forGetter(TimedChallengeEffect::durationTicks),
			BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("core_block").forGetter(TimedChallengeEffect::coreBlock),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("reward_item").forGetter(TimedChallengeEffect::rewardItem),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("punishment_entity").forGetter(TimedChallengeEffect::punishmentEntity),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.PLAYER).forGetter(TimedChallengeEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(TimedChallengeEffect::offset)
	).apply(instance, TimedChallengeEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.TIMED_CHALLENGE;
	}

	@Override
	public void execute(ProceduralContext context) {
		Player player = context.player();
		if (player == null) {
			return;
		}
		ServerLevel level = context.level();
		int dur = Math.clamp(durationTicks, 10, 300);
		String kind = challengeKind.toLowerCase(Locale.ROOT);
		BlockPos origin = anchor.resolve(context, offset);
		Vec3 startPos = player.position();
		double startY = player.getY();

		switch (kind) {
			case "break_the_core" -> {
				Block targetBlock = coreBlock.orElse(Blocks.AMETHYST_BLOCK);
				BlockPos corePos = origin.above();
				if (!level.isInWorldBounds(corePos) || !level.isLoaded(corePos)) {
					return;
				}
				BlockState existing = level.getBlockState(corePos);
				if (existing.isAir() || BlockTransmuteEffect.canSafelyTransmute(level, corePos, existing, true)) {
					level.setBlock(corePos, targetBlock.defaultBlockState(), Block.UPDATE_ALL);
					player.sendSystemMessage(Component.literal("CHALLENGE: Smash the " + targetBlock.getName().getString() + " within " + (dur / 20) + "s!").withStyle(ChatFormatting.GOLD));
					ActiveChaosManager.watchBlockBreak(level, corePos, targetBlock, dur,
							() -> rewardPlayer(level, player, corePos),
							() -> {
								if (level.isInWorldBounds(corePos) && level.isLoaded(corePos) && level.getBlockState(corePos).is(targetBlock)) {
									level.setBlock(corePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
								}
								punishPlayer(level, player);
							});
					ActiveChaosManager.addTimedChallenge(
							level, dur,
							secs -> {
								if (!player.isAlive() || player.isRemoved()) {
									return;
								}
								player.sendOverlayMessage(Component.literal("Break core: " + secs + "s!").withStyle(ChatFormatting.YELLOW));
							},
							() -> level.isInWorldBounds(corePos) && level.isLoaded(corePos) && !level.getBlockState(corePos).is(targetBlock),
							() -> {
							},
							() -> {
							},
							corePos,
							targetBlock
					);
				}
			}
			case "dont_touch_floor" -> {
				player.sendSystemMessage(Component.literal("CHALLENGE: Jump/climb >= 1.5 blocks higher before timer ends!").withStyle(ChatFormatting.GOLD));
				ActiveChaosManager.addTimedChallenge(
						level, dur,
						secs -> {
							if (!player.isAlive() || player.isRemoved()) {
								return;
							}
							player.sendOverlayMessage(Component.literal("GET OFF THE FLOOR! " + secs + "s").withStyle(ChatFormatting.RED));
						},
						() -> player.getY() >= startY + 1.5 || !player.onGround(),
						() -> rewardPlayer(level, player, player.blockPosition()),
						() -> punishPlayer(level, player),
						null, null
				);
			}
			case "hot_potato_run" -> {
				player.sendSystemMessage(Component.literal("CHALLENGE: Sprint >= 6 blocks away before the timer ends!").withStyle(ChatFormatting.GOLD));
				ActiveChaosManager.addTimedChallenge(
						level, dur,
						secs -> {
							if (!player.isAlive() || player.isRemoved()) {
								return;
							}
							player.sendOverlayMessage(Component.literal("RUN AWAY! " + secs + "s").withStyle(ChatFormatting.GOLD));
						},
						() -> player.position().distanceToSqr(startPos) >= 36.0,
						() -> rewardPlayer(level, player, player.blockPosition()),
						() -> punishPlayer(level, player),
						null, null
				);
			}
			default -> { // freeze_statue
				player.sendSystemMessage(Component.literal("CHALLENGE: FREEZE! Don't move for " + Math.max(1, dur / 20) + "s!").withStyle(ChatFormatting.AQUA));
				ActiveChaosManager.addTimedChallenge(
						level, dur,
						secs -> {
							if (!player.isAlive() || player.isRemoved()) {
								return;
							}
							player.sendOverlayMessage(Component.literal("DON'T MOVE! " + secs + "s").withStyle(ChatFormatting.AQUA));
						},
						() -> player.position().distanceToSqr(startPos) <= 1.5,
						() -> rewardPlayer(level, player, player.blockPosition()),
						() -> punishPlayer(level, player),
						null, null
				);
			}
		}
	}

	private void rewardPlayer(ServerLevel level, Player player, BlockPos pos) {
		if (!player.isAlive() || player.isRemoved()) {
			return;
		}
		Item reward = rewardItem.orElse(Items.EMERALD);
		ItemStack stack = new ItemStack(reward, 3);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("Challenge Trophy").withStyle(ChatFormatting.GREEN));
		ItemEntity entity = new ItemEntity(level, player.getX(), player.getY() + 0.7, player.getZ(), stack);
		entity.setPickUpDelay(0);
		level.addFreshEntity(entity);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 16, 0.5, 0.5, 0.5, 0.05);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.2F);
		player.sendOverlayMessage(Component.literal("CHALLENGE PASSED!").withStyle(ChatFormatting.GREEN));
	}

	private void punishPlayer(ServerLevel level, Player player) {
		if (!player.isAlive() || player.isRemoved()) {
			return;
		}
		EntityType<?> type = punishmentEntity.orElse(EntityTypes.ZOMBIE);
		var mob = type.create(level, EntitySpawnReason.TRIGGERED);
		if (mob != null) {
			mob.setPos(player.getX() + 1.5, player.getY() + 0.2, player.getZ() + 1.5);
			level.addFreshEntity(mob);
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 0.9F);
		player.sendOverlayMessage(Component.literal("CHALLENGE FAILED!").withStyle(ChatFormatting.RED));
	}
}
