package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;

public record LingeringZoneEffect(
		List<Holder<MobEffect>> effects,
		int count,
		float radius,
		int durationTicks,
		int amplifier,
		ParticleOptions particle,
		String pattern,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<LingeringZoneEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().listOf().fieldOf("effects").forGetter(LingeringZoneEffect::effects),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(LingeringZoneEffect::count),
			Codec.floatRange(1.0F, 8.0F).optionalFieldOf("radius", 3.5F).forGetter(LingeringZoneEffect::radius),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration_ticks", 160).forGetter(LingeringZoneEffect::durationTicks),
			Codec.intRange(0, 4).optionalFieldOf("amplifier", 0).forGetter(LingeringZoneEffect::amplifier),
			ParticlesEffect.PARTICLE_CODEC.optionalFieldOf("particle", ParticleTypes.WITCH).forGetter(LingeringZoneEffect::particle),
			Codec.STRING.optionalFieldOf("pattern", "point").forGetter(LingeringZoneEffect::pattern),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(LingeringZoneEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(LingeringZoneEffect::offset)
	).apply(instance, LingeringZoneEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.LINGERING_ZONE;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (effects.isEmpty()) {
			return;
		}
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		int total = Math.clamp(count, 1, 5);
		int dur = Math.min(durationTicks, 400);
		boolean ring = "ring".equals(pattern.toLowerCase(Locale.ROOT)) && total > 1;

		for (int i = 0; i < total; i++) {
			double x = origin.getX() + 0.5;
			double y = origin.getY() + 0.1;
			double z = origin.getZ() + 0.5;
			if (ring) {
				double angle = (2.0 * Math.PI * i) / total;
				x += Math.cos(angle) * 3.0;
				z += Math.sin(angle) * 3.0;
			}

			AreaEffectCloud cloud = new AreaEffectCloud(level, x, y, z);
			cloud.setRadius(radius);
			cloud.setDuration(dur);
			cloud.setWaitTime(5);
			cloud.setCustomParticle(particle);
			if (context.player() != null) {
				cloud.setOwner(context.player());
			}
			for (Holder<MobEffect> effect : effects) {
				int effDuration = effect.value().isInstantaneous() ? 1 : 120;
				cloud.addEffect(new MobEffectInstance(effect, effDuration, amplifier));
			}
			level.addFreshEntity(cloud);
		}
	}
}
