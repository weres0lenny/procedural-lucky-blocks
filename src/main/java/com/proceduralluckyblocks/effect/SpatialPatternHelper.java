package com.proceduralluckyblocks.effect;

import com.proceduralluckyblocks.engine.ProceduralRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class SpatialPatternHelper {
	private SpatialPatternHelper() {
	}

	public static Vec3 offsetFor(
			ProceduralRecipe.SpatialPattern pattern,
			int index,
			int total,
			double radius,
			RandomSource random
	) {
		int safeTotal = Math.max(1, total);
		return switch (pattern) {
			case RING -> {
				double angle = (2.0 * Math.PI * index) / safeTotal;
				yield new Vec3(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
			}
			case SPIRAL -> {
				double angle = index * 1.1;
				double r = radius * (0.3 + 0.7 * (index / (double) safeTotal));
				yield new Vec3(Math.cos(angle) * r, index * 0.35, Math.sin(angle) * r);
			}
			case GRID -> {
				int side = Math.max(1, (int) Math.ceil(Math.sqrt(safeTotal)));
				int gx = (index % side) - side / 2;
				int gz = (index / side) - side / 2;
				double spacing = Math.max(1.2, (radius * 2.0) / Math.max(1, side));
				yield new Vec3(gx * spacing, 0.0, gz * spacing);
			}
			case TOWER -> new Vec3(0.0, index * 1.1, 0.0);
			case SCATTER -> {
				double angle = random.nextDouble() * Math.PI * 2.0;
				double dist = 1.0 + random.nextDouble() * radius;
				yield new Vec3(Math.cos(angle) * dist, 0.0, Math.sin(angle) * dist);
			}
			case POINT -> Vec3.ZERO;
		};
	}

	public static BlockPos blockOffsetFor(
			ProceduralRecipe.SpatialPattern pattern,
			int index,
			int total,
			double radius,
			RandomSource random
	) {
		Vec3 vec = offsetFor(pattern, index, total, radius, random);
		return BlockPos.containing(Math.round(vec.x), Math.round(vec.y), Math.round(vec.z));
	}
}
