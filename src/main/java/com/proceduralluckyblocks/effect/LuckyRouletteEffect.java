package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public record LuckyRouletteEffect(
		List<Block> previewBlocks,
		String finalPayoff,
		Optional<Block> payoffBlock,
		Optional<Item> payoffItem,
		Optional<EntityType<?>> payoffEntity,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<LuckyRouletteEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("preview_blocks", List.of(Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK, Blocks.EMERALD_BLOCK, Blocks.DIAMOND_BLOCK)).forGetter(LuckyRouletteEffect::previewBlocks),
			Codec.STRING.optionalFieldOf("final_payoff", "jackpot_loot").forGetter(LuckyRouletteEffect::finalPayoff),
			BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("payoff_block").forGetter(LuckyRouletteEffect::payoffBlock),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("payoff_item").forGetter(LuckyRouletteEffect::payoffItem),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("payoff_entity").forGetter(LuckyRouletteEffect::payoffEntity),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(LuckyRouletteEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(LuckyRouletteEffect::offset)
	).apply(instance, LuckyRouletteEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.LUCKY_ROULETTE;
	}

	@Override
	public void execute(ProceduralContext context) {
		List<Block> cycle = previewBlocks.isEmpty() ? List.of(Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK) : previewBlocks;
		ServerLevel level = context.level();
		BlockPos displayPos = anchor.resolve(context, offset);
		int[] stepTicks = {0, 6, 12, 18, 25, 33};

		for (int s = 0; s < stepTicks.length; s++) {
			final int step = s;
			final Block shown = cycle.get(s % cycle.size());
			ActiveChaosManager.schedule(level, stepTicks[s], () -> {
				if (!level.isInWorldBounds(displayPos) || !level.isLoaded(displayPos)) {
					return;
				}
				BlockState cur = level.getBlockState(displayPos);
				if (cur.isAir() || BlockTransmuteEffect.canSafelyTransmute(level, displayPos, cur, true)) {
					level.setBlock(displayPos, shown.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				level.playSound(null, displayPos.getX() + 0.5, displayPos.getY() + 0.5, displayPos.getZ() + 0.5,
						SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.9F, 0.7F + step * 0.14F);
				if (context.player() != null && context.player().isAlive() && !context.player().isRemoved()) {
					context.player().sendOverlayMessage(Component.literal("ROULETTE: " + shown.getName().getString()).withStyle(ChatFormatting.YELLOW));
				}
			});
		}

		ActiveChaosManager.schedule(level, 40, () -> {
			if (!level.isInWorldBounds(displayPos) || !level.isLoaded(displayPos)) {
				return;
			}
			Block winner = payoffBlock.orElse(cycle.getFirst());
			BlockState cur = level.getBlockState(displayPos);
			if (cur.isAir() || BlockTransmuteEffect.canSafelyTransmute(level, displayPos, cur, true)) {
				level.setBlock(displayPos, winner.defaultBlockState(), Block.UPDATE_ALL);
			}
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, displayPos.getX() + 0.5, displayPos.getY() + 1.2, displayPos.getZ() + 0.5, 20, 0.5, 0.5, 0.5, 0.06);
			level.playSound(null, displayPos.getX() + 0.5, displayPos.getY() + 0.5, displayPos.getZ() + 0.5,
					SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0F, 1.3F);

			switch (finalPayoff.toLowerCase(Locale.ROOT)) {
				case "mob_totem" -> new MobTotemEffect(
						List.of(payoffEntity.orElse(EntityTypes.PIG), EntityTypes.LLAMA),
						1.0F, true, false, Optional.empty(), Optional.empty(), Optional.empty(),
						Optional.of("Roulette Winner"), ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context.withPos(displayPos.above()));
				case "mini_fountain" -> new BlockFountainEffect(
						List.of(winner), 6, "fountain", 0.55, false, false, ProceduralAnchor.BLOCK, BlockPos.ZERO
				).execute(context.withPos(displayPos.above()));
				case "mystery_buff" -> {
					if (context.player() != null && context.player().isAlive() && !context.player().isRemoved()) {
						context.player().addEffect(new MobEffectInstance(MobEffects.SPEED, 240, 1));
						context.player().addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 240, 1));
					}
				}
				default -> {
					Item prize = payoffItem.orElse(Items.DIAMOND);
					ItemEntity entity = new ItemEntity(level, displayPos.getX() + 0.5, displayPos.getY() + 1.2, displayPos.getZ() + 0.5, new ItemStack(prize, 3));
					entity.setDeltaMovement(new Vec3(0.0, 0.4, 0.0));
					entity.syncVelocity = true;
					level.addFreshEntity(entity);
				}
			}
		});
	}
}
