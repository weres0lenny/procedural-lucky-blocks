package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import it.unimi.dsi.fastutil.ints.IntList;

public record ChainReactionEffect(
		String waveEffect,
		int waves,
		int intervalTicks,
		double radiusStep,
		Optional<Block> block,
		ParticleOptions particle,
		Holder<SoundEvent> sound,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<ChainReactionEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("wave_effect", "particles_and_sound").forGetter(ChainReactionEffect::waveEffect),
			Codec.intRange(1, 8).optionalFieldOf("waves", 4).forGetter(ChainReactionEffect::waves),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("interval_ticks", 8).forGetter(ChainReactionEffect::intervalTicks),
			Codec.doubleRange(0.5, 4.0).optionalFieldOf("radius_step", 1.8).forGetter(ChainReactionEffect::radiusStep),
			BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("block").forGetter(ChainReactionEffect::block),
			ParticlesEffect.PARTICLE_CODEC.optionalFieldOf("particle", ParticleTypes.FIREWORK).forGetter(ChainReactionEffect::particle),
			SoundEvent.CODEC.optionalFieldOf("sound", BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_CHIME)).forGetter(ChainReactionEffect::sound),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(ChainReactionEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ChainReactionEffect::offset)
	).apply(instance, ChainReactionEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.CHAIN_REACTION;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		int waveCount = Math.clamp(waves, 1, 8);
		int stepTicks = Math.min(intervalTicks, 40);
		String mode = waveEffect.toLowerCase(Locale.ROOT);
		Block fallingBlock = block.orElse(Blocks.SAND);

		for (int wave = 0; wave < waveCount; wave++) {
			final int waveIndex = wave;
			ActiveChaosManager.schedule(level, wave * stepTicks, () ->
					executeWave(level, origin, waveIndex, mode, fallingBlock, context)
			);
		}
	}

	private void executeWave(
			ServerLevel level,
			BlockPos origin,
			int waveIndex,
			String mode,
			Block fallingBlock,
			ProceduralContext context
	) {
		double r = (waveIndex + 1) * radiusStep;
		int points = Math.min(10, 4 + waveIndex * 2);

		level.playSound(
				null,
				origin.getX() + 0.5,
				origin.getY() + 0.5,
				origin.getZ() + 0.5,
				sound,
				SoundSource.BLOCKS,
				0.9F,
				0.8F + waveIndex * 0.15F
		);

		for (int i = 0; i < points; i++) {
			double angle = (2.0 * Math.PI * i) / points;
			double x = origin.getX() + 0.5 + Math.cos(angle) * r;
			double y = origin.getY() + 0.6;
			double z = origin.getZ() + 0.5 + Math.sin(angle) * r;

			level.sendParticles(particle, x, y + 0.4, z, 3, 0.2, 0.2, 0.2, 0.03);

			switch (mode) {
				case "lightning" -> {
					if (i % 2 == 0) {
						LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
						if (bolt != null) {
							bolt.setPos(new Vec3(x, origin.getY(), z));
							bolt.setVisualOnly(true);
							level.addFreshEntity(bolt);
						}
					}
				}
				case "wind_charge" -> {
					if (i % 2 == 0) {
						WindCharge charge = new WindCharge(level, x, y + 1.5, z, new Vec3(0.0, -0.35, 0.0));
						level.addFreshEntity(charge);
					}
				}
				case "falling_blocks" -> {
					FallingBlockEntity falling = FallingBlockEntity.fall(
							level,
							BlockPos.containing(x, y + 2.0, z),
							fallingBlock.defaultBlockState()
					);
					falling.dropItem = false;
					falling.setDeltaMovement(new Vec3(0.0, 0.25, 0.0));
					falling.syncVelocity = true;
				}
				case "fireworks" -> {
					if (i % 2 == 0) {
						ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
						FireworkExplosion explosion = new FireworkExplosion(
								FireworkExplosion.Shape.BURST,
								IntList.of(0xFF44CC, 0x44EEFF, 0xFFDD44),
								IntList.of(0xFFFFFF),
								false,
								true
						);
						stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));
						FireworkRocketEntity rocket = new FireworkRocketEntity(level, x, y + 0.5, z, stack);
						level.addFreshEntity(rocket);
					}
				}
				default -> {
					// particles_and_sound handled above
				}
			}
		}
	}
}
