package com.proceduralluckyblocks.block;

import com.proceduralluckyblocks.component.ModChaosComponents;
import com.proceduralluckyblocks.data.ChaosBlockData;
import com.proceduralluckyblocks.effect.ProceduralContext;
import com.proceduralluckyblocks.effect.ProceduralExecutor;
import com.proceduralluckyblocks.engine.ProceduralAlgorithm;
import com.proceduralluckyblocks.engine.ProceduralCatalog;
import com.proceduralluckyblocks.engine.ProceduralConfig;
import com.proceduralluckyblocks.engine.ProceduralGeneratorSettings;
import com.proceduralluckyblocks.engine.ProceduralPlanner;
import com.proceduralluckyblocks.engine.ProceduralRecipe;
import com.proceduralluckyblocks.engine.RollCode;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

public class ChaosLuckyBlock extends Block implements EntityBlock {
	public ChaosLuckyBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ChaosLuckyBlockEntity(pos, state);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
		if (includeData && level.getBlockEntity(pos) instanceof ChaosLuckyBlockEntity chaosBe) {
			stack.set(ModChaosComponents.CHAOS_DATA, chaosBe.getChaosData());
			String seed = chaosBe.getChaosSeed();
			if (seed != null && !seed.isBlank()) {
				stack.set(ModChaosComponents.CHAOS_SEED, seed);
			}
		}
		return stack;
	}

	@Override
	protected void neighborChanged(
			BlockState state,
			Level level,
			BlockPos pos,
			Block neighborBlock,
			@Nullable Orientation orientation,
			boolean movedByPiston
	) {
		super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
		if (level instanceof ServerLevel serverLevel
				&& serverLevel.getBlockState(pos).is(this)
				&& serverLevel.hasNeighborSignal(pos)) {
			ChaosBlockData data = ChaosBlockData.DEFAULT;
			String seed = null;
			if (serverLevel.getBlockEntity(pos) instanceof ChaosLuckyBlockEntity chaosBe) {
				data = chaosBe.getChaosData();
				seed = chaosBe.getChaosSeed();
			}
			if (!serverLevel.removeBlock(pos, false)) {
				return;
			}

			Player nearest = serverLevel.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16.0, false);
			triggerChaosBlock(serverLevel, pos, state, nearest, ItemStack.EMPTY, data, seed);
		}
	}

	@Override
	public void playerDestroy(
			ServerLevel level,
			ServerPlayer player,
			BlockPos pos,
			BlockState state,
			@Nullable BlockEntity blockEntity,
			ItemStack tool
	) {
		super.playerDestroy(level, player, pos, state, blockEntity, tool);

		boolean hasSilkTouch = level.registryAccess()
				.lookup(Registries.ENCHANTMENT)
				.flatMap(registry -> registry.get(Enchantments.SILK_TOUCH))
				.map(silkTouch -> EnchantmentHelper.getItemEnchantmentLevel(silkTouch, tool) > 0)
				.orElse(false);
		if (hasSilkTouch) {
			return;
		}

		ChaosBlockData data = ChaosBlockData.DEFAULT;
		String seed = null;
		if (blockEntity instanceof ChaosLuckyBlockEntity chaosBe) {
			data = chaosBe.getChaosData();
			seed = chaosBe.getChaosSeed();
		}
		triggerChaosBlock(level, pos, state, player, tool, data, seed);
	}

	public static void triggerChaosBlock(
			ServerLevel level,
			BlockPos pos,
			BlockState brokenState,
			@Nullable Player player,
			ItemStack tool,
			ChaosBlockData data,
			@Nullable String blockEntitySeed
	) {
		int playerLuck = player != null ? (int) Math.round(player.getAttributeValue(Attributes.LUCK)) : 0;
		int resolvedLuck = data.luck() + playerLuck;

		ProceduralConfig effectiveConfig = ProceduralGeneratorSettings.get().toStandaloneConfig();
		if (data.algorithm().isPresent()) {
			effectiveConfig = withAlgorithm(effectiveConfig, data.algorithm().get());
		}

		String explicitCode = blockEntitySeed;
		if ((explicitCode == null || explicitCode.isBlank()) && !tool.isEmpty()) {
			String toolSeed = tool.get(ModChaosComponents.CHAOS_SEED);
			if (toolSeed != null && !toolSeed.isBlank()) {
				explicitCode = toolSeed;
			}
		}

		long seed;
		if (explicitCode != null && !explicitCode.isBlank()) {
			Optional<RollCode> parsed = RollCode.parse(explicitCode);
			if (parsed.isPresent()) {
				RollCode rollCode = parsed.get();
				seed = rollCode.seed();
				resolvedLuck = rollCode.luck().orElse(resolvedLuck);
				effectiveConfig = rollCode.toConfig(effectiveConfig);
			} else {
				seed = explicitCode.hashCode();
			}
		} else {
			seed = effectiveConfig.fixedSeed().orElseGet(() -> level.getRandom().nextLong());
		}

		ProceduralCatalog.Snapshot catalog = ProceduralCatalog.forLevel(level);
		ProceduralAlgorithm algorithm = ModChaosRegistries.resolve(level, effectiveConfig.algorithmId());
		ProceduralRecipe recipe = ProceduralPlanner.plan(
				seed,
				resolvedLuck,
				effectiveConfig,
				catalog,
				algorithm,
				ModChaosRegistries.snapshotCustomContent(level.getServer())
		);
		ProceduralContext context = new ProceduralContext(
				level,
				pos.immutable(),
				brokenState,
				player,
				tool,
				level.getRandom(),
				resolvedLuck,
				0
		);
		ProceduralExecutor.execute(recipe, context, pos.immutable(), effectiveConfig);
	}

	private static ProceduralConfig withAlgorithm(ProceduralConfig base, net.minecraft.resources.Identifier algorithmId) {
		return new ProceduralConfig(
				base.chaosLevel(),
				base.minStages(),
				base.maxStages(),
				base.categories(),
				base.announce(),
				base.allowBosses(),
				base.allowGriefing(),
				base.fixedSeed(),
				base.combatMode(),
				base.luckInfluence(),
				base.twistChancePercent(),
				base.allowInventoryTricks(),
				base.forceTimingPattern(),
				base.personalityBiasPercent(),
				base.allowInteractiveChallenges(),
				algorithmId
		);
	}
}
