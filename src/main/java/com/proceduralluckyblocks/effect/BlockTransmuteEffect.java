package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record BlockTransmuteEffect(
		List<Block> palette,
		String pattern,
		int radius,
		boolean replaceNonSolid,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<BlockTransmuteEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("palette").forGetter(BlockTransmuteEffect::palette),
			Codec.STRING.optionalFieldOf("pattern", "floor").forGetter(BlockTransmuteEffect::pattern),
			Codec.intRange(1, 14).optionalFieldOf("radius", 4).forGetter(BlockTransmuteEffect::radius),
			Codec.BOOL.optionalFieldOf("replace_non_solid", false).forGetter(BlockTransmuteEffect::replaceNonSolid),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(BlockTransmuteEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(BlockTransmuteEffect::offset)
	).apply(instance, BlockTransmuteEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.BLOCK_TRANSMUTE;
	}

	@Override
	public void execute(ProceduralContext context) {
		if (palette.isEmpty()) {
			return;
		}
		ServerLevel level = context.level();
		BlockPos center = anchor.resolve(context, offset);
		String mode = pattern.toLowerCase(Locale.ROOT);
		int r = Math.clamp(radius, 1, 14);
		int minY = "sphere".equals(mode) ? -Math.min(3, r) : -1;
		int maxY = "sphere".equals(mode) ? Math.min(3, r) : 0;

		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dy = minY; dy <= maxY; dy++) {
					if (!matchesPattern(mode, dx, dy, dz, r)) {
						continue;
					}
					BlockPos targetPos = center.offset(dx, dy, dz);
					if (!level.isInWorldBounds(targetPos)) {
						continue;
					}
					BlockState existing = level.getBlockState(targetPos);
					if (!canSafelyTransmute(level, targetPos, existing, replaceNonSolid)) {
						continue;
					}
					Block chosen = choosePaletteBlock(palette, mode, dx, dy, dz, context);
					level.setBlock(targetPos, chosen.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	public static boolean canSafelyTransmute(ServerLevel level, BlockPos pos, BlockState state, boolean replaceNonSolid) {
		if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
			return false;
		}
		if (state.getDestroySpeed(level, pos) < 0.0F) {
			return false;
		}
		if (state.is(Blocks.END_PORTAL_FRAME) || state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER)) {
			return false;
		}
		return replaceNonSolid || state.isSolidRender();
	}

	private static boolean matchesPattern(String mode, int dx, int dy, int dz, int r) {
		int distSq = dx * dx + dz * dz;
		return switch (mode) {
			case "sphere" -> distSq + dy * dy <= r * r;
			case "ring" -> dy == -1 && distSq >= (r - 1) * (r - 1) && distSq <= r * r;
			case "spiral" -> {
				if (dy != -1) {
					yield false;
				}
				double angle = Math.atan2(dz, dx) + Math.PI;
				double dist = Math.sqrt(distSq);
				yield Math.abs(((angle / (2.0 * Math.PI)) * 3.0 + dist * 0.45) % 1.0 - 0.5) < 0.25 && dist <= r;
			}
			case "checkerboard" -> dy == -1 && distSq <= r * r;
			default -> dy == -1 && distSq <= r * r; // floor
		};
	}

	private static Block choosePaletteBlock(List<Block> palette, String mode, int dx, int dy, int dz, ProceduralContext context) {
		if (palette.size() == 1) {
			return palette.getFirst();
		}
		if ("checkerboard".equals(mode)) {
			int parity = Math.floorMod(dx + dz, palette.size());
			return palette.get(parity);
		}
		if ("ring".equals(mode) || "spiral".equals(mode)) {
			int ringIdx = (int) Math.round(Math.sqrt(dx * dx + dz * dz)) % palette.size();
			return palette.get(ringIdx);
		}
		return palette.get(context.random().nextInt(palette.size()));
	}
}
