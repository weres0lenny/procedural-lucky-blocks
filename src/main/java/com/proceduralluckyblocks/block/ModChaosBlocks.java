package com.proceduralluckyblocks.block;

import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.component.ModChaosComponents;
import com.proceduralluckyblocks.data.ChaosBlockData;
import com.proceduralluckyblocks.item.ChaosLuckyBlockItem;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModChaosBlocks {
	public static final BlockItemId CHAOS_LUCKY_BLOCK_ID = createId("chaos_lucky_block");

	public static final Block CHAOS_LUCKY_BLOCK = registerWithItem(CHAOS_LUCKY_BLOCK_ID);

	public static final BlockEntityType<ChaosLuckyBlockEntity> CHAOS_LUCKY_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			ProceduralLuckyBlocks.id("chaos_lucky_block"),
			FabricBlockEntityTypeBuilder.create(ChaosLuckyBlockEntity::new, CHAOS_LUCKY_BLOCK).build()
	);

	private ModChaosBlocks() {
	}

	private static BlockItemId createId(String name) {
		Identifier id = ProceduralLuckyBlocks.id(name);
		return BlockItemId.create(id, id);
	}

	private static Block registerWithItem(BlockItemId id) {
		BlockBehaviour.Properties blockProps = BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_PURPLE)
				.strength(0.8F, 5.0F)
				.sound(SoundType.AMETHYST)
				.setId(id.block());
		Block block = Registry.register(BuiltInRegistries.BLOCK, id.block(), new ChaosLuckyBlock(blockProps));

		Item.Properties itemProps = new Item.Properties()
				.useBlockDescriptionPrefix()
				.setId(id.item())
				.component(ModChaosComponents.CHAOS_DATA, ChaosBlockData.DEFAULT);
		Registry.register(BuiltInRegistries.ITEM, id.item(), new ChaosLuckyBlockItem(block, itemProps));
		return block;
	}

	public static void initialize() {
	}
}
