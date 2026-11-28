package com.proceduralluckyblocks.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public record ProceduralContext(
		ServerLevel level,
		BlockPos pos,
		BlockState brokenState,
		@Nullable Player player,
		ItemStack tool,
		RandomSource random,
		int luck,
		int depth,
		@Nullable Entity targetEntity
) {
	public static final int MAX_DEPTH = 8;

	public ProceduralContext(
			ServerLevel level,
			BlockPos pos,
			BlockState brokenState,
			@Nullable Player player,
			ItemStack tool,
			RandomSource random,
			int luck,
			int depth
	) {
		this(level, pos, brokenState, player, tool, random, luck, depth, null);
	}

	public ProceduralContext withIncrementedDepth() {
		return new ProceduralContext(level, pos, brokenState, player, tool, random, luck, depth + 1, targetEntity);
	}

	public ProceduralContext withLuck(int newLuck) {
		return new ProceduralContext(level, pos, brokenState, player, tool, random, newLuck, depth, targetEntity);
	}

	public ProceduralContext withTarget(@Nullable Entity newTarget) {
		return new ProceduralContext(level, pos, brokenState, player, tool, random, luck, depth, newTarget);
	}

	public ProceduralContext withPos(BlockPos newPos) {
		return new ProceduralContext(level, newPos, brokenState, player, tool, random, luck, depth, targetEntity);
	}

	public BlockPos anchorPos(ProceduralAnchor anchor) {
		return switch (anchor) {
			case PLAYER -> player != null ? player.blockPosition() : pos;
			case TARGET -> targetEntity != null ? targetEntity.blockPosition() : pos;
			case BLOCK -> pos;
		};
	}

	public Rotation horizontalRotation() {
		if (player == null) {
			return Rotation.NONE;
		}
		return switch (player.getDirection()) {
			case EAST -> Rotation.CLOCKWISE_90;
			case SOUTH -> Rotation.CLOCKWISE_180;
			case WEST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	public static BlockPos rotateOffset(BlockPos offset, Rotation rotation) {
		return switch (rotation) {
			case NONE -> offset;
			case CLOCKWISE_90 -> new BlockPos(-offset.getZ(), offset.getY(), offset.getX());
			case CLOCKWISE_180 -> new BlockPos(-offset.getX(), offset.getY(), -offset.getZ());
			case COUNTERCLOCKWISE_90 -> new BlockPos(offset.getZ(), offset.getY(), -offset.getX());
		};
	}
}
