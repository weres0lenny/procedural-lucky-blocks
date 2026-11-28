package com.proceduralluckyblocks.worldgen;

import com.mojang.serialization.MapCodec;
import com.proceduralluckyblocks.block.ChaosLuckyBlockEntity;
import com.proceduralluckyblocks.block.ModChaosBlocks;
import com.proceduralluckyblocks.data.ChaosBlockData;
import com.proceduralluckyblocks.engine.ProceduralGeneratorSettings;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Data-driven Overworld surface feature placing rare Chaos Lucky Blocks either standalone
 * or atop a small 3x3 decorative pedestal/shrine.
 */
public record NaturalChaosBlockFeature(NaturalChaosBlockConfig config) implements Feature {
	public static final MapCodec<NaturalChaosBlockFeature> CODEC = NaturalChaosBlockConfig.MAP_CODEC
			.xmap(NaturalChaosBlockFeature::new, NaturalChaosBlockFeature::config);

	@Override
	public MapCodec<NaturalChaosBlockFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (!ProceduralGeneratorSettings.get().naturalGeneration) {
			return false;
		}
		if (origin.getY() < level.getMinY() + 2 || origin.getY() >= level.getMaxY() - 6 || !level.ensureCanWrite(origin)) {
			return false;
		}

		int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ());
		if (origin.getY() < surfaceY - 1) {
			return false;
		}
		if (!isValidGround(level, origin.below())
				|| !isClearReplaceable(level, origin)
				|| !isClearReplaceable(level, origin.above())) {
			return false;
		}

		if (!config.shrineStyles().isEmpty() && random.nextDouble() < config.shrineChance()) {
			NaturalChaosBlockConfig.ShrineStyle style = pickShrineStyle(level, origin.below(), random, config.shrineStyles());
			if (tryPlaceShrine(level, origin, random, style)) {
				return true;
			}
		}

		level.setBlock(origin, ModChaosBlocks.CHAOS_LUCKY_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
		applyNaturalLuck(level, origin, random);
		return true;
	}

	private boolean tryPlaceShrine(
			WorldGenLevel level,
			BlockPos origin,
			RandomSource random,
			NaturalChaosBlockConfig.ShrineStyle style
	) {
		if (!isClearReplaceable(level, origin.above(2))) {
			return false;
		}

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos colBase = origin.offset(dx, 0, dz);
				if (!level.ensureCanWrite(colBase)) {
					return false;
				}
				if (!isClearReplaceable(level, colBase) || !isClearReplaceable(level, colBase.above())) {
					return false;
				}
				BlockPos below = colBase.below();
				if (!isValidGround(level, below)) {
					if (!(isClearReplaceable(level, below) && isValidGround(level, below.below()))) {
						return false;
					}
				}
			}
		}

		Block baseBlock = resolveBlock(style.base(), Blocks.STONE_BRICKS);
		Block pillarBlock = resolveBlock(style.pillar(), Blocks.STONE_BRICK_WALL);
		Block slabBlock = resolveBlock(style.slab(), Blocks.STONE_BRICK_SLAB);
		Block accentBlock = resolveBlock(style.accent(), Blocks.CHISELED_STONE_BRICKS);

		// Fill any 1-block perimeter dips so the 3x3 base sits flush with natural terrain
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos below = origin.offset(dx, -1, dz);
				if (!isValidGround(level, below)) {
					level.setBlock(below, accentBlock.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}

		BlockState slabState = slabBlock.defaultBlockState();
		BlockState pillarState = pillarBlock.defaultBlockState();
		BlockState accentState = accentBlock.defaultBlockState();

		level.setBlock(origin, baseBlock.defaultBlockState(), Block.UPDATE_CLIENTS);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				BlockPos ringPos = origin.offset(dx, 0, dz);
				boolean isCorner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
				if (isCorner) {
					level.setBlock(ringPos, accentState, Block.UPDATE_CLIENTS);
					level.setBlock(ringPos.above(), pillarState, Block.UPDATE_CLIENTS);
				} else {
					level.setBlock(ringPos, slabState, Block.UPDATE_CLIENTS);
				}
			}
		}

		BlockPos luckyPos = origin.above();
		level.setBlock(luckyPos, ModChaosBlocks.CHAOS_LUCKY_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
		applyNaturalLuck(level, luckyPos, random);
		return true;
	}

	private static NaturalChaosBlockConfig.ShrineStyle pickShrineStyle(
			WorldGenLevel level,
			BlockPos groundPos,
			RandomSource random,
			List<NaturalChaosBlockConfig.ShrineStyle> styles
	) {
		BlockState ground = level.getBlockState(groundPos);
		if (ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA)) {
			for (NaturalChaosBlockConfig.ShrineStyle style : styles) {
				if (style.base().getPath().toLowerCase(Locale.ROOT).contains("sandstone")) {
					return style;
				}
			}
		}
		return styles.get(random.nextInt(styles.size()));
	}

	private void applyNaturalLuck(WorldGenLevel level, BlockPos pos, RandomSource random) {
		int luck = config.rollNaturalLuck(random);
		if (level.getBlockEntity(pos) instanceof ChaosLuckyBlockEntity be) {
			be.setChaosData(ChaosBlockData.ofLuck(luck));
		}
	}

	private static Block resolveBlock(Identifier id, Block fallback) {
		return BuiltInRegistries.BLOCK.getOptional(id).orElse(fallback);
	}

	private static boolean isValidGround(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity()) {
			return false;
		}
		if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) {
			return false;
		}
		if (state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)
				|| state.is(Blocks.BEDROCK) || state.is(Blocks.CACTUS) || state.is(Blocks.MAGMA_BLOCK)) {
			return false;
		}
		return state.isFaceSturdy(level, pos, Direction.UP);
	}

	private static boolean isClearReplaceable(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return (state.isAir() || state.canBeReplaced())
				&& state.getFluidState().isEmpty()
				&& !state.hasBlockEntity();
	}
}
