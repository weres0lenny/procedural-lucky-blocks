package com.proceduralluckyblocks.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import java.util.List;

public record SequenceEffect(List<ProceduralEffect> effects) implements ProceduralEffect {
	private static final int MAX_SEQUENCE_SIZE = 32;

	public static final MapCodec<SequenceEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ProceduralEffect.CODEC.listOf().fieldOf("effects").forGetter(SequenceEffect::effects)
	).apply(instance, SequenceEffect::new));

	public SequenceEffect {
		effects = List.copyOf(effects);
	}

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.SEQUENCE;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (context.depth() >= ProceduralContext.MAX_DEPTH) {
			ProceduralLuckyBlocks.LOGGER.warn("Aborted sequence effect at {}: exceeded max nesting depth {}",
					context.pos(), ProceduralContext.MAX_DEPTH);
			return;
		}
		ProceduralContext next = context.withIncrementedDepth();
		int limit = Math.min(effects.size(), MAX_SEQUENCE_SIZE);
		for (int i = 0; i < limit; i++) {
			effects.get(i).execute(next);
		}
	}
}
