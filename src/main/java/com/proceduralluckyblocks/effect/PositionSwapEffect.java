package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record PositionSwapEffect(
		String mode,
		double maxDistance,
		boolean placeSlimePad,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<PositionSwapEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("mode", "random_blink").forGetter(PositionSwapEffect::mode),
			Codec.doubleRange(2.0, 32.0).optionalFieldOf("max_distance", 10.0).forGetter(PositionSwapEffect::maxDistance),
			Codec.BOOL.optionalFieldOf("place_slime_pad", true).forGetter(PositionSwapEffect::placeSlimePad),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.PLAYER).forGetter(PositionSwapEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(PositionSwapEffect::offset)
	).apply(instance, PositionSwapEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.POSITION_SWAP;
	}

	@Override
	public void execute(ProceduralContext context) {
		Entity subject = context.targetEntity() != null ? context.targetEntity() : context.player();
		if (subject == null) {
			return;
		}
		ServerLevel level = context.level();
		RandomSource random = context.random();
		String normalized = mode.toLowerCase(Locale.ROOT);

		switch (normalized) {
			case "sky_drop" -> executeSkyDrop(level, subject, random, maxDistance);
			case "swap_nearest_entity" -> executeEntitySwap(level, subject, maxDistance, random);
			case "spin_dizzy" -> executeSpinDizzy(level, subject, random);
			default -> executeSafeBlink(level, subject, random, maxDistance);
		}
	}

	private void executeSkyDrop(ServerLevel level, Entity subject, RandomSource random, double distance) {
		BlockPos basePos = subject.blockPosition();
		int maxClearY = basePos.getY();
		int scanLimit = Math.min(level.getMaxY() - 2, basePos.getY() + 18);
		for (int y = basePos.getY() + 2; y <= scanLimit; y++) {
			BlockPos check = new BlockPos(basePos.getX(), y, basePos.getZ());
			if (!level.getBlockState(check).getCollisionShape(level, check).isEmpty()
					|| !level.getBlockState(check.above()).getCollisionShape(level, check.above()).isEmpty()) {
				break;
			}
			maxClearY = y;
		}
		int clearance = maxClearY - basePos.getY();
		if (clearance < 4) {
			if (subject instanceof LivingEntity living) {
				living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
			}
			executeSafeBlink(level, subject, random, distance);
			return;
		}

		boolean placedPad = false;
		if (placeSlimePad) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					BlockPos padPos = basePos.offset(dx, -1, dz);
					if (!level.isInWorldBounds(padPos)) {
						continue;
					}
					BlockState existing = level.getBlockState(padPos);
					if (existing.isAir() || BlockTransmuteEffect.canSafelyTransmute(level, padPos, existing, true)) {
						level.setBlock(padPos, Blocks.SLIME_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
						placedPad = true;
					}
				}
			}
		}
		if (!placedPad && subject instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
		}

		double targetY = maxClearY;
		teleportEntity(level, subject, basePos.getX() + 0.5, targetY, basePos.getZ() + 0.5, subject.getYRot(), 65.0F);
		level.playSound(null, subject.getX(), targetY, subject.getZ(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 1.1F);
	}

	private void executeEntitySwap(ServerLevel level, Entity subject, double distance, RandomSource random) {
		Vec3 center = subject.position();
		double rSq = distance * distance;
		AABB box = AABB.ofSize(center, distance * 2.0, distance * 2.0, distance * 2.0);
		List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box, e ->
				e != subject && e.isAlive() && !e.isSpectator()
						&& level.getWorldBorder().isWithinBounds(e.blockPosition())
						&& e.distanceToSqr(center) <= rSq
		);
		if (candidates.isEmpty()) {
			executeSafeBlink(level, subject, random, Math.min(8.0, distance));
			return;
		}
		LivingEntity partner = candidates.get(random.nextInt(candidates.size()));
		Vec3 subjectPos = subject.position();
		Vec3 partnerPos = partner.position();

		teleportEntity(level, subject, partnerPos.x, partnerPos.y, partnerPos.z, partner.getYRot(), subject.getXRot());
		teleportEntity(level, partner, subjectPos.x, subjectPos.y, subjectPos.z, subject.getYRot(), partner.getXRot());
		level.playSound(null, partnerPos.x, partnerPos.y, partnerPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	private void executeSpinDizzy(ServerLevel level, Entity subject, RandomSource random) {
		float newYaw = random.nextFloat() * 360.0F;
		teleportEntity(level, subject, subject.getX(), subject.getY(), subject.getZ(), newYaw, -25.0F + random.nextFloat() * 50.0F);
		subject.setDeltaMovement(subject.getDeltaMovement().add(0.0, 0.55, 0.0));
		subject.syncVelocity = true;
		if (subject instanceof Player player) {
			player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0));
		}
		level.playSound(null, subject.getX(), subject.getY(), subject.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);
	}

	private void executeSafeBlink(ServerLevel level, Entity subject, RandomSource random, double distance) {
		BlockPos origin = subject.blockPosition();
		int range = Math.max(2, (int) Math.round(distance));
		for (int attempt = 0; attempt < 16; attempt++) {
			int dx = random.nextInt(range * 2 + 1) - range;
			int dz = random.nextInt(range * 2 + 1) - range;
			if (dx == 0 && dz == 0) {
				continue;
			}
			for (int dy = 4; dy >= -4; dy--) {
				BlockPos candidate = origin.offset(dx, dy, dz);
				if (!level.isInWorldBounds(candidate) || !level.isInWorldBounds(candidate.above()) || !level.getWorldBorder().isWithinBounds(candidate)) {
					continue;
				}
				BlockState feet = level.getBlockState(candidate);
				BlockState head = level.getBlockState(candidate.above());
				BlockState floor = level.getBlockState(candidate.below());
				if (feet.isAir() && head.isAir() && floor.isSolidRender()) {
					teleportEntity(level, subject, candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5, subject.getYRot(), subject.getXRot());
					level.playSound(null, candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.1F);
					return;
				}
			}
		}
	}

	private static void teleportEntity(ServerLevel level, Entity entity, double x, double y, double z, float yaw, float pitch) {
		entity.teleportTo(level, x, y, z, Set.of(), yaw, pitch, false);
	}
}
