package com.proceduralluckyblocks;

import com.proceduralluckyblocks.block.ModChaosBlocks;
import com.proceduralluckyblocks.command.ProceduralLuckyCommand;
import com.proceduralluckyblocks.component.ModChaosComponents;
import com.proceduralluckyblocks.effect.ActiveChaosManager;
import com.proceduralluckyblocks.effect.ModProceduralEffects;
import com.proceduralluckyblocks.engine.ProceduralGeneratorSettings;
import com.proceduralluckyblocks.item.ModChaosCreativeTabs;
import com.proceduralluckyblocks.recipe.ModChaosRecipes;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import com.proceduralluckyblocks.worldgen.ModChaosWorldgen;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProceduralLuckyBlocks implements ModInitializer {
	public static final String MOD_ID = "procedural_lucky_blocks";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ProceduralGeneratorSettings.load();
		ModChaosRegistries.initialize();
		ModProceduralEffects.initialize();
		ModChaosComponents.initialize();
		ModChaosBlocks.initialize();
		ModChaosCreativeTabs.initialize();
		ModChaosRecipes.initialize();
		ModChaosWorldgen.initialize();
		ActiveChaosManager.initialize();
		ProceduralLuckyCommand.register();

		LOGGER.info("Procedural Lucky Blocks initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
