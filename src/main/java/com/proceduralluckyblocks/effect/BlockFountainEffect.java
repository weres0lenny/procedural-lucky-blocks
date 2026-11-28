package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public record BlockFountainEffect(
		List<Block> palette,
		int count,
		String pattern,
		double speed,
		boolean hurtEntities,
		boolean floatMomentarily,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<BlockFountainEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("palette").forGetter(BlockFountainEffect::palette),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 10).forGetter(BlockFountainEffect::count),
			Codec.STRING.optionalFieldOf("pattern", "fountain").forGetter(BlockFountainEffect::pattern),
			Codec.doubleRange(0.1, 2.5).optionalFieldOf("speed", 0.65).forGetter(BlockFountainEffect::speed),
			Codec.BOOL.optionalFieldOf("hurt_entities", false).forGetter(BlockFountainEffect::hurtEntities),
			Codec.BOOL.optionalFieldOf("float_momentarily", false).forGetter(BlockFountainEffect::floatMomentarily),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(BlockFountainEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(BlockFountainEffect::offset)
	).apply(instance, BlockFountainEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.BLOCK_FOUNTAIN;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (palette.isEmpty()) {
			return;
		}
		ServerLevel level = context.level();
		RandomSource random = context.random();
		BlockPos origin = anchor.resolve(context, offset);
		int total = Math.clamp(count, 1, 48);
		String mode = pattern.toLowerCase(Locale.ROOT);

		for (int i = 0; i < total; i++) {
			Block chosen = palette.get(random.nextInt(palette.size()));
			double spawnX = origin.getX() + 0.5;
			double spawnY = origin.getY() + 1.0;
			double spawnZ = origin.getZ() + 0.5;
			Vec3 velocity;

			if ("rain".equals(mode)) {
				double rx = (random.nextDouble() - 0.5) * 8.0;
				double rz = (random.nextDouble() - 0.5) * 8.0;
				spawnX += rx;
				spawnZ += rz;
				spawnY += 8.0 + random.nextDouble() * 4.0;
				velocity = new Vec3(0.0, -0.15, 0.0);
			} else if ("ring".equals(mode)) {
				double angle = (2.0 * Math.PI * i) / total;
				velocity = new Vec3(Math.cos(angle) * speed, 0.5 + random.nextDouble() * 0.25, Math.sin(angle) * speed);
			} else if ("spiral".equals(mode)) {
				double angle = i * 0.85;
				double radial = speed * (0.35 + (i / (double) total) * 0.75);
				velocity = new Vec3(Math.cos(angle) * radial, 0.45 + (i / (double) total) * 0.45, Math.sin(angle) * radial);
			} else {
				double angle = random.nextDouble() * Math.PI * 2.0;
				double horiz = speed * (0.25 + random.nextDouble() * 0.75);
				velocity = new Vec3(Math.cos(angle) * horiz, 0.5 + random.nextDouble() * 0.5, Math.sin(angle) * horiz);
			}

			FallingBlockEntity falling = FallingBlockEntity.fall(
					level,
					BlockPos.containing(spawnX, spawnY, spawnZ),
					chosen.defaultBlockState()
			);
			falling.dropItem = false;
			if (hurtEntities) {
				falling.setHurtsEntities(1.5F, 20);
			}
			falling.setDeltaMovement(velocity);
			falling.syncVelocity = true;

			if (floatMomentarily) {
				falling.setNoGravity(true);
				ActiveChaosManager.schedule(level, 16 + random.nextInt(14), () -> {
					if (falling.isAlive()) {
						falling.setNoGravity(false);
					}
				});
			}
		}
	}
}
