package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public record ExplodeEffect(
		float power,
		boolean fire,
		Level.ExplosionInteraction blockInteraction,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<ExplodeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.floatRange(0.0F, 32.0F).fieldOf("power").forGetter(ExplodeEffect::power),
			Codec.BOOL.optionalFieldOf("fire", false).forGetter(ExplodeEffect::fire),
			Level.ExplosionInteraction.CODEC.optionalFieldOf("block_interaction", Level.ExplosionInteraction.TNT)
					.forGetter(ExplodeEffect::blockInteraction),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(ExplodeEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ExplodeEffect::offset)
	).apply(instance, ExplodeEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.EXPLODE;
	}

	@Override
	public void execute(ProceduralContext context) {
		BlockPos target = anchor.resolve(context, offset);
		context.level().explode(
				null,
				target.getX() + 0.5,
				target.getY() + 0.5,
				target.getZ() + 0.5,
				power,
				fire,
				blockInteraction
		);
	}
}
