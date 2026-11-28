package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

public record WeatherAndSkyEffect(
		String weather,
		int durationTicks,
		Optional<Long> setTime,
		int lightningCount,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<WeatherAndSkyEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("weather", "keep").forGetter(WeatherAndSkyEffect::weather),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration_ticks", 2400).forGetter(WeatherAndSkyEffect::durationTicks),
			Codec.LONG.optionalFieldOf("set_time").forGetter(WeatherAndSkyEffect::setTime),
			ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("lightning_count", 0).forGetter(WeatherAndSkyEffect::lightningCount),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(WeatherAndSkyEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(WeatherAndSkyEffect::offset)
	).apply(instance, WeatherAndSkyEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.WEATHER_AND_SKY;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		MinecraftServer server = level.getServer();
		int duration = Math.min(durationTicks, 24000);

		switch (weather.toLowerCase(Locale.ROOT)) {
			case "clear" -> server.setWeatherParameters(duration, 0, false, false);
			case "rain" -> server.setWeatherParameters(0, duration, true, false);
			case "thunder" -> server.setWeatherParameters(0, duration, true, true);
			default -> {
			}
		}

		setTime.ifPresent(targetTime ->
				server.registryAccess().lookup(Registries.WORLD_CLOCK)
						.flatMap(reg -> reg.get(WorldClocks.OVERWORLD))
						.ifPresent(clock -> server.clockManager().setTotalTicks(clock, targetTime))
		);

		if (lightningCount > 0) {
			BlockPos center = anchor.resolve(context, offset);
			int count = Math.min(lightningCount, 8);
			for (int i = 0; i < count; i++) {
				double angle = (2.0 * Math.PI * i) / count;
				double r = count == 1 ? 0.0 : 3.5;
				double lx = center.getX() + 0.5 + Math.cos(angle) * r;
				double lz = center.getZ() + 0.5 + Math.sin(angle) * r;
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
				if (bolt != null) {
					bolt.setPos(new Vec3(lx, center.getY(), lz));
					bolt.setVisualOnly(true);
					if (context.player() instanceof ServerPlayer player) {
						bolt.setCause(player);
					}
					level.addFreshEntity(bolt);
				}
			}
		}
	}
}
