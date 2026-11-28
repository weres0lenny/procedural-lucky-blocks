package com.proceduralluckyblocks.item;

import com.proceduralluckyblocks.block.ModChaosBlocks;
import com.proceduralluckyblocks.component.ModChaosComponents;
import com.proceduralluckyblocks.data.ChaosBlockData;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public class ChaosLuckyBlockItem extends BlockItem {
	public ChaosLuckyBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	public static ItemStack createStack(int luck, int count) {
		return createStack(ChaosBlockData.ofLuck(luck), count);
	}

	public static ItemStack createStack(ChaosBlockData data, int count) {
		ItemStack stack = new ItemStack(ModChaosBlocks.CHAOS_LUCKY_BLOCK.asItem(), count);
		stack.set(ModChaosComponents.CHAOS_DATA, data == null ? ChaosBlockData.DEFAULT : data);
		return stack;
	}

	public static ItemStack createSeededStack(ChaosBlockData data, String seedCode, int count) {
		ItemStack stack = createStack(data, count);
		if (seedCode != null && !seedCode.isBlank()) {
			stack.set(ModChaosComponents.CHAOS_SEED, seedCode.trim());
		}
		return stack;
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			Item.TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, flag);
		if (tooltipDisplay.shows(ModChaosComponents.CHAOS_DATA)) {
			ChaosBlockData data = stack.getOrDefault(ModChaosComponents.CHAOS_DATA, ChaosBlockData.DEFAULT);
			data.algorithm().ifPresent(alg -> tooltipAdder.accept(
					Component.translatable("tooltip.procedural_lucky_blocks.algorithm", alg.toString())
							.withStyle(ChatFormatting.GRAY)
			));

			int luck = data.luck();
			String formattedLuck = luck > 0 ? "+" + luck : Integer.toString(luck);
			ChatFormatting color = luck > 0
					? ChatFormatting.GREEN
					: (luck < 0 ? ChatFormatting.RED : ChatFormatting.YELLOW);
			tooltipAdder.accept(
					Component.translatable("tooltip.procedural_lucky_blocks.luck", formattedLuck)
							.withStyle(color)
			);
		}
		if (tooltipDisplay.shows(ModChaosComponents.CHAOS_SEED)) {
			String seed = stack.get(ModChaosComponents.CHAOS_SEED);
			if (seed != null && !seed.isBlank()) {
				tooltipAdder.accept(
						Component.translatable("tooltip.procedural_lucky_blocks.seed", seed)
								.withStyle(ChatFormatting.LIGHT_PURPLE)
				);
			}
		}
		tooltipAdder.accept(
				Component.translatable("tooltip.procedural_lucky_blocks.infusion_hint")
						.withStyle(ChatFormatting.DARK_GRAY)
		);
	}
}
