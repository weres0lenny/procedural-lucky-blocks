package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ExtraCodecs;

public record ParticlesEffect(
		ParticleOptions particle,
		int count,
		double spread,
		double speed,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	private static final Codec<ParticleOptions> SIMPLE_PARTICLE_CODEC = BuiltInRegistries.PARTICLE_TYPE.byNameCodec()
			.comapFlatMap(
					type -> type instanceof ParticleOptions options
							? DataResult.success(options)
							: DataResult.error(() -> "Particle type requires parameters: " + BuiltInRegistries.PARTICLE_TYPE.getKey(type)),
					ParticleOptions::getType
			);

	public static final Codec<ParticleOptions> PARTICLE_CODEC = Codec.withAlternative(ParticleTypes.CODEC, SIMPLE_PARTICLE_CODEC);

	public static final MapCodec<ParticlesEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			PARTICLE_CODEC.fieldOf("particle").forGetter(ParticlesEffect::particle),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 12).forGetter(ParticlesEffect::count),
			Codec.doubleRange(0.0, 16.0).optionalFieldOf("spread", 0.5).forGetter(ParticlesEffect::spread),
			Codec.doubleRange(0.0, 10.0).optionalFieldOf("speed", 0.05).forGetter(ParticlesEffect::speed),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(ParticlesEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ParticlesEffect::offset)
	).apply(instance, ParticlesEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.PARTICLES;
	}

	@Override
	public void execute(ProceduralContext context) {
		BlockPos target = anchor.resolve(context, offset);
		context.level().sendParticles(
				particle,
				target.getX() + 0.5,
				target.getY() + 0.5,
				target.getZ() + 0.5,
				Math.clamp(count, 1, 256),
				spread,
				spread,
				spread,
				speed
		);
	}
}
