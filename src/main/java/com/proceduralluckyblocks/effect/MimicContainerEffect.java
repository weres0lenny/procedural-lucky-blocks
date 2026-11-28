package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public record MimicContainerEffect(
		boolean barrel,
		List<Item> lootItems,
		Optional<Holder<Enchantment>> enchantment,
		boolean trapped,
		String trapPayoff,
		Optional<EntityType<?>> trapEntity,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<MimicContainerEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.BOOL.optionalFieldOf("barrel", false).forGetter(MimicContainerEffect::barrel),
			BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("loot_items").forGetter(MimicContainerEffect::lootItems),
			Enchantment.CODEC.optionalFieldOf("enchantment").forGetter(MimicContainerEffect::enchantment),
			Codec.BOOL.optionalFieldOf("trapped", true).forGetter(MimicContainerEffect::trapped),
			Codec.STRING.optionalFieldOf("trap_payoff", "ambush_mobs").forGetter(MimicContainerEffect::trapPayoff),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("trap_entity").forGetter(MimicContainerEffect::trapEntity),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(MimicContainerEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(MimicContainerEffect::offset)
	).apply(instance, MimicContainerEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.MIMIC_CONTAINER;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos targetPos = anchor.resolve(context, offset);
		BlockState existing = level.getBlockState(targetPos);
		if (!existing.isAir() && !BlockTransmuteEffect.canSafelyTransmute(level, targetPos, existing, true)) {
			return;
		}

		Block containerBlock = barrel ? Blocks.BARREL : Blocks.CHEST;
		level.setBlock(targetPos, containerBlock.defaultBlockState(), Block.UPDATE_ALL);

		if (level.getBlockEntity(targetPos) instanceof RandomizableContainerBlockEntity container && !lootItems.isEmpty()) {
			int slots = Math.min(container.getContainerSize(), 4 + context.random().nextInt(4));
			for (int i = 0; i < slots; i++) {
				int slot = context.random().nextInt(container.getContainerSize());
				Item item = lootItems.get(context.random().nextInt(lootItems.size()));
				ItemStack stack = new ItemStack(item);
				if (i == 0 && stack.getMaxStackSize() == 1) {
					enchantment.ifPresent(ench -> stack.enchant(ench, 2));
				}
				container.setItem(slot, stack);
			}
			container.setChanged();
		}

		if (trapped) {
			level.playSound(null, targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5,
					SoundEvents.CREEPER_PRIMED, SoundSource.BLOCKS, 0.7F, 1.3F);
			if (context.player() != null) {
				context.player().sendSystemMessage(
						Component.literal("A suspicious " + (barrel ? "barrel" : "chest") + " appeared! Break it or leave it carefully...")
								.withStyle(ChatFormatting.GOLD)
				);
			}
			ActiveChaosManager.watchBlockBreak(level, targetPos, containerBlock, 240, () -> triggerPayoff(level, targetPos, context), null);
		}
	}

	private void triggerPayoff(ServerLevel level, BlockPos pos, ProceduralContext context) {
		switch (trapPayoff) {
			case "jackpot_scatter" -> {
				for (Item item : lootItems) {
					ItemStack stack = new ItemStack(item, 2);
					ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, stack);
					drop.setDeltaMovement(new Vec3((level.getRandom().nextDouble() - 0.5) * 0.4, 0.5, (level.getRandom().nextDouble() - 0.5) * 0.4));
					drop.syncVelocity = true;
					level.addFreshEntity(drop);
				}
			}
			case "wind_burst" -> new ProjectileBarrageEffect("wind_charge", "ring_outward", 6, 0.85, ProceduralAnchor.BLOCK, BlockPos.ZERO)
					.execute(context.withPos(pos));
			default -> {
				EntityType<?> type = trapEntity.orElse(EntityTypes.SILVERFISH);
				for (int i = 0; i < 3; i++) {
					var mob = type.create(level, EntitySpawnReason.TRIGGERED);
					if (mob != null) {
						mob.setPos(pos.getX() + 0.5 + (i - 1) * 0.7, pos.getY() + 0.2, pos.getZ() + 0.5);
						mob.setCustomName(Component.literal("Chest Mimic"));
						level.addFreshEntity(mob);
					}
				}
			}
		}
	}
}
