package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import java.util.function.Function;

public interface ProceduralEffect {
	Codec<ProceduralEffect> CODEC = Codec.lazyInitialized(() ->
			ModChaosRegistries.EFFECT_TYPE.byNameCodec()
					.dispatch(ProceduralEffect::codec, Function.identity())
	);

	MapCodec<? extends ProceduralEffect> codec();

	void execute(ProceduralContext context);
}
