package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

public record GravityWellEffect(
		String mode,
		double radius,
		double strength,
		int durationTicks,
		ParticleOptions particle,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<GravityWellEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("mode", "vortex").forGetter(GravityWellEffect::mode),
			Codec.doubleRange(2.0, 24.0).optionalFieldOf("radius", 8.0).forGetter(GravityWellEffect::radius),
			Codec.doubleRange(0.02, 1.5).optionalFieldOf("strength", 0.22).forGetter(GravityWellEffect::strength),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration_ticks", 80).forGetter(GravityWellEffect::durationTicks),
			ParticlesEffect.PARTICLE_CODEC.optionalFieldOf("particle", ParticleTypes.PORTAL).forGetter(GravityWellEffect::particle),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(GravityWellEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(GravityWellEffect::offset)
	).apply(instance, GravityWellEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.GRAVITY_WELL;
	}

	@Override
	public void execute(ProceduralContext context) {
		BlockPos centerPos = anchor.resolve(context, offset);
		ActiveChaosManager.addGravityWell(
				context.level(),
				Vec3.atCenterOf(centerPos),
				mode,
				radius,
				strength,
				particle,
				Math.min(durationTicks, 400)
		);
	}
}
