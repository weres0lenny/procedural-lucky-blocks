package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockRotProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jspecify.annotations.Nullable;

public record ProceduralStructureEffect(
		String mode,
		Optional<Identifier> template,
		String shape,
		List<Block> palette,
		int size,
		float integrity,
		boolean rotateWithPlayer,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<ProceduralStructureEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("mode", "parametric").forGetter(ProceduralStructureEffect::mode),
			Identifier.CODEC.optionalFieldOf("template").forGetter(ProceduralStructureEffect::template),
			Codec.STRING.optionalFieldOf("shape", "shrine").forGetter(ProceduralStructureEffect::shape),
			BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("palette", List.of(Blocks.GOLD_BLOCK, Blocks.QUARTZ_BLOCK)).forGetter(ProceduralStructureEffect::palette),
			Codec.intRange(2, 10).optionalFieldOf("size", 4).forGetter(ProceduralStructureEffect::size),
			Codec.floatRange(0.25F, 1.0F).optionalFieldOf("integrity", 1.0F).forGetter(ProceduralStructureEffect::integrity),
			Codec.BOOL.optionalFieldOf("rotate_with_player", true).forGetter(ProceduralStructureEffect::rotateWithPlayer),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(ProceduralStructureEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ProceduralStructureEffect::offset)
	).apply(instance, ProceduralStructureEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.PROCEDURAL_STRUCTURE;
	}

	@Override
	public void execute(ProceduralContext context) {
		List<Block> activePalette = palette.isEmpty() ? List.of(Blocks.GOLD_BLOCK, Blocks.QUARTZ_BLOCK) : palette;
		ServerLevel level = context.level();
		Rotation rotation = rotateWithPlayer ? context.horizontalRotation() : Rotation.NONE;
		BlockPos origin = anchor.resolve(context, offset);

		if ("template".equalsIgnoreCase(mode) && template.isPresent()) {
			Optional<StructureTemplate> loaded = level.getStructureTemplateManager().get(template.get());
			if (loaded.isPresent()) {
				placeSwappedTemplate(level, loaded.get(), origin, rotation, activePalette, integrity, context);
				return;
			}
		}

		placeParametricShape(level, origin, rotation, shape.toLowerCase(Locale.ROOT), activePalette, Math.clamp(size, 2, 10));
	}

	private static void placeSwappedTemplate(
			ServerLevel level,
			StructureTemplate template,
			BlockPos origin,
			Rotation rotation,
			List<Block> palette,
			float integrity,
			ProceduralContext context
	) {
		var rotatedSize = template.getSize(rotation);
		BlockPos centeredOrigin = origin.offset(-rotatedSize.getX() / 2, 0, -rotatedSize.getZ() / 2);

		StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
		settings.addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
		settings.addProcessor(JigsawReplacementProcessor.INSTANCE);
		if (integrity < 0.99F) {
			settings.addProcessor(new BlockRotProcessor(integrity));
		}
		settings.addProcessor(new PaletteSwapProcessor(palette));

		template.placeInWorld(level, centeredOrigin, centeredOrigin, settings, context.random(), Block.UPDATE_CLIENTS);
	}

	private static final class PaletteSwapProcessor implements StructureProcessor {
		private final List<Block> palette;

		PaletteSwapProcessor(List<Block> palette) {
			this.palette = palette;
		}

		@Override
		public StructureTemplate.@Nullable StructureBlockInfo processBlock(
				LevelReader levelReader,
				BlockPos targetPosition,
				BlockPos referencePos,
				BlockPos templateRelativePos,
				StructureTemplate.StructureBlockInfo processedBlockInfo,
				StructurePlaceSettings settings
		) {
			BlockState worldState = levelReader.getBlockState(processedBlockInfo.pos());
			if (!worldState.isAir() && worldState.getDestroySpeed(levelReader, processedBlockInfo.pos()) < 0.0F) {
				return null;
			}
			if (!worldState.isAir() && worldState.hasBlockEntity()) {
				return null;
			}

			BlockState incoming = processedBlockInfo.state();
			if (incoming.is(Blocks.JIGSAW)
					|| incoming.is(Blocks.STRUCTURE_BLOCK)
					|| incoming.is(Blocks.STRUCTURE_VOID)
					|| incoming.is(Blocks.BARRIER)
					|| incoming.is(Blocks.LIGHT)
					|| (!incoming.isAir() && incoming.getBlock().defaultDestroyTime() < 0.0F)) {
				return null;
			}
			if (incoming.isAir() || processedBlockInfo.nbt() != null || !incoming.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING) && !incoming.isSolidRender()) {
				return processedBlockInfo;
			}
			if (incoming.hasBlockEntity() || !incoming.getFluidState().isEmpty()) {
				return processedBlockInfo;
			}

			int idx = Math.floorMod(incoming.getBlock().hashCode(), palette.size());
			Block swapped = palette.get(idx);
			return new StructureTemplate.StructureBlockInfo(processedBlockInfo.pos(), swapped.defaultBlockState(), null);
		}

		@Override
		public MapCodec<? extends StructureProcessor> codec() {
			return null;
		}
	}

	private static void placeParametricShape(
			ServerLevel level,
			BlockPos origin,
			Rotation rotation,
			String shape,
			List<Block> palette,
			int s
	) {
		Block primary = palette.getFirst();
		Block secondary = palette.size() > 1 ? palette.get(1) : primary;
		Block accent = palette.size() > 2 ? palette.get(2) : secondary;

		switch (shape) {
			case "pillar" -> {
				int height = s + 2;
				for (int y = 0; y < height; y++) {
					Block block = y == height - 1 ? accent : (y % 2 == 0 ? primary : secondary);
					safeSet(level, origin.above(y), block);
				}
			}
			case "dome" -> {
				int r = Math.min(5, s);
				for (int dx = -r; dx <= r; dx++) {
					for (int dy = 0; dy <= r; dy++) {
						for (int dz = -r; dz <= r; dz++) {
							int d2 = dx * dx + dy * dy + dz * dz;
							if (d2 <= r * r && d2 >= (r - 1) * (r - 1)) {
								safeSet(level, origin.offset(dx, dy, dz), dy == r ? accent : (dx + dz) % 2 == 0 ? primary : secondary);
							}
						}
					}
				}
			}
			case "pyramid" -> {
				int h = Math.min(5, s);
				for (int layer = 0; layer < h; layer++) {
					int span = h - 1 - layer;
					Block b = layer == h - 1 ? accent : (layer % 2 == 0 ? primary : secondary);
					for (int dx = -span; dx <= span; dx++) {
						for (int dz = -span; dz <= span; dz++) {
							safeSet(level, origin.offset(dx, layer, dz), b);
						}
					}
				}
			}
			case "cage" -> {
				for (int dx = -2; dx <= 2; dx++) {
					for (int dy = 0; dy <= 3; dy++) {
						for (int dz = -2; dz <= 2; dz++) {
							boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2 || dy == 3;
							if (edge) {
								boolean bar = (dy > 0 && dy < 3) && (dx == 0 || dz == 0);
								safeSet(level, origin.offset(dx, dy, dz), bar ? Blocks.IRON_BARS : (dy == 3 ? accent : primary));
							} else {
								safeSet(level, origin.offset(dx, dy, dz), Blocks.AIR);
							}
						}
					}
				}
			}
			case "checkerboard" -> {
				int r = Math.min(5, s);
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						safeSet(level, origin.offset(dx, -1, dz), Math.floorMod(dx + dz, 2) == 0 ? primary : secondary);
					}
				}
			}
			case "spiral_staircase" -> {
				int steps = s * 3;
				for (int i = 0; i < steps; i++) {
					double angle = i * (Math.PI / 3.0);
					int dx = (int) Math.round(Math.cos(angle) * 2.0);
					int dz = (int) Math.round(Math.sin(angle) * 2.0);
					safeSet(level, origin.offset(dx, i / 2, dz), i == steps - 1 ? accent : (i % 2 == 0 ? primary : secondary));
				}
			}
			case "floating_island" -> {
				int r = Math.min(4, s);
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						int d2 = dx * dx + dz * dz;
						if (d2 <= r * r) {
							safeSet(level, origin.offset(dx, 5, dz), d2 == 0 ? accent : primary);
							if (d2 <= (r - 1) * (r - 1)) {
								safeSet(level, origin.offset(dx, 4, dz), secondary);
							}
						}
					}
				}
				safeSet(level, origin.above(3), accent);
			}
			case "ring_arena" -> {
				int r = Math.min(6, s + 1);
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						int d2 = dx * dx + dz * dz;
						if (d2 <= r * r && d2 >= (r - 1) * (r - 1)) {
							safeSet(level, origin.offset(dx, 0, dz), primary);
							if ((dx == 0 || dz == 0)) {
								safeSet(level, origin.offset(dx, 1, dz), secondary);
								safeSet(level, origin.offset(dx, 2, dz), accent);
							}
						}
					}
				}
			}
			case "bridge_cross" -> {
				int arm = Math.min(5, s + 1);
				for (int i = -arm; i <= arm; i++) {
					safeSet(level, origin.offset(i, 0, 0), primary);
					safeSet(level, origin.offset(0, 0, i), secondary);
				}
				safeSet(level, origin, accent);
			}
			case "hollow_room" -> {
				int r = Math.min(4, Math.max(2, s));
				for (int dx = -r; dx <= r; dx++) {
					for (int dy = 0; dy <= 3; dy++) {
						for (int dz = -r; dz <= r; dz++) {
							boolean shell = Math.abs(dx) == r || Math.abs(dz) == r || dy == 0 || dy == 3;
							if (shell) {
								boolean doorway = Math.abs(dx) == 0 && dz == r && (dy == 1 || dy == 2);
								safeSet(level, origin.offset(dx, dy, dz), doorway ? Blocks.AIR : (dy == 3 ? secondary : primary));
							} else {
								safeSet(level, origin.offset(dx, dy, dz), Blocks.AIR);
							}
						}
					}
				}
				safeSet(level, origin.above(), accent);
			}
			case "meteor_crater" -> {
				int r = Math.min(5, s);
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						double dist = Math.sqrt(dx * dx + dz * dz);
						if (dist <= r - 1.2) {
							safeSet(level, origin.offset(dx, 0, dz), Blocks.AIR);
							safeSet(level, origin.offset(dx, -1, dz), primary);
						} else if (dist <= r) {
							safeSet(level, origin.offset(dx, 0, dz), secondary);
						}
					}
				}
				safeSet(level, origin, accent);
			}
			default -> { // shrine
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						safeSet(level, origin.offset(dx, 0, dz), Math.abs(dx) == 2 && Math.abs(dz) == 2 ? secondary : primary);
					}
				}
				for (int cornerX : new int[]{-2, 2}) {
					for (int cornerZ : new int[]{-2, 2}) {
						safeSet(level, origin.offset(cornerX, 1, cornerZ), secondary);
						safeSet(level, origin.offset(cornerX, 2, cornerZ), secondary);
						safeSet(level, origin.offset(cornerX, 3, cornerZ), accent);
					}
				}
				BlockPos facingMarker = origin.offset(ProceduralContext.rotateOffset(new BlockPos(0, 1, -1), rotation));
				safeSet(level, facingMarker, accent);
			}
		}
	}

	private static void safeSet(ServerLevel level, BlockPos pos, Block block) {
		if (!level.isInWorldBounds(pos)) {
			return;
		}
		BlockState existing = level.getBlockState(pos);
		if (!existing.isAir()) {
			if (existing.hasBlockEntity() || existing.getDestroySpeed(level, pos) < 0.0F) {
				return;
			}
		}
		level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
	}
}
