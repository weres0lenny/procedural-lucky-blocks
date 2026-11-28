package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.proceduralluckyblocks.ProceduralLuckyBlocks;

public record DelayEffect(
		int ticks,
		ProceduralEffect effect
) implements ProceduralEffect {
	public static final MapCodec<DelayEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.intRange(0, 2400).optionalFieldOf("ticks", 20).forGetter(DelayEffect::ticks),
			ProceduralEffect.CODEC.fieldOf("effect").forGetter(DelayEffect::effect)
	).apply(instance, DelayEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.DELAY;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (context.depth() >= ProceduralContext.MAX_DEPTH) {
			ProceduralLuckyBlocks.LOGGER.warn("Aborted delay effect at {}: exceeded max nesting depth {}",
					context.pos(), ProceduralContext.MAX_DEPTH);
			return;
		}
		int clampedTicks = Math.clamp(ticks, 0, 2400);
		ProceduralContext next = context.withIncrementedDepth();
		if (clampedTicks == 0) {
			effect.execute(next);
		} else {
			ActiveChaosManager.schedule(context.level(), clampedTicks, () -> effect.execute(next));
		}
	}
}
