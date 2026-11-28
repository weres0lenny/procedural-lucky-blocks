package com.proceduralluckyblocks.item;

import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.block.ModChaosBlocks;
import com.proceduralluckyblocks.data.ChaosBlockData;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

public final class ModChaosCreativeTabs {
	public static final ResourceKey<CreativeModeTab> CHAOS_TAB_KEY = ResourceKey.create(
			Registries.CREATIVE_MODE_TAB,
			ProceduralLuckyBlocks.id("main")
	);

	public static final CreativeModeTab CHAOS_TAB = Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			CHAOS_TAB_KEY,
			FabricCreativeModeTab.builder()
					.title(Component.translatable("itemGroup.procedural_lucky_blocks.main"))
					.icon(() -> createChaosBlockStack(0, 1))
					.displayItems((context, output) -> {
						output.accept(createChaosBlockStack(0, 1));
						output.accept(createChaosBlockStack(80, 1));
						output.accept(createChaosBlockStack(-80, 1));
					})
					.build()
	);

	private ModChaosCreativeTabs() {
	}

	public static ItemStack createChaosBlockStack(int luck, int count) {
		return ChaosLuckyBlockItem.createStack(ChaosBlockData.ofLuck(luck), count);
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output ->
				output.accept(ModChaosBlocks.CHAOS_LUCKY_BLOCK)
		);
	}
}
