package com.proceduralluckyblocks.component;

import com.mojang.serialization.Codec;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.data.ChaosBlockData;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModChaosComponents {
	public static final DataComponentType<ChaosBlockData> CHAOS_DATA = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			ProceduralLuckyBlocks.id("chaos_data"),
			DataComponentType.<ChaosBlockData>builder()
					.persistent(ChaosBlockData.CODEC)
					.networkSynchronized(ChaosBlockData.STREAM_CODEC)
					.build()
	);

	public static final DataComponentType<String> CHAOS_SEED = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			ProceduralLuckyBlocks.id("chaos_seed"),
			DataComponentType.<String>builder()
					.persistent(Codec.string(0, 256))
					.networkSynchronized(ByteBufCodecs.stringUtf8(256))
					.build()
	);

	private ModChaosComponents() {
	}

	public static void initialize() {
	}
}
