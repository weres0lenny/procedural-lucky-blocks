package com.proceduralluckyblocks.block;

import com.proceduralluckyblocks.component.ModChaosComponents;
import com.proceduralluckyblocks.data.ChaosBlockData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class ChaosLuckyBlockEntity extends BlockEntity {
	private static final String TAG_CHAOS_DATA = "chaos_data";
	private static final String TAG_CHAOS_SEED = "chaos_seed";
	private ChaosBlockData chaosData = ChaosBlockData.DEFAULT;
	private @Nullable String chaosSeed;

	public ChaosLuckyBlockEntity(BlockPos pos, BlockState state) {
		super(ModChaosBlocks.CHAOS_LUCKY_BLOCK_ENTITY, pos, state);
	}

	public ChaosBlockData getChaosData() {
		return this.chaosData;
	}

	public void setChaosData(ChaosBlockData chaosData) {
		this.chaosData = chaosData == null ? ChaosBlockData.DEFAULT : chaosData;
		this.setChanged();
	}

	public @Nullable String getChaosSeed() {
		return this.chaosSeed;
	}

	public void setChaosSeed(@Nullable String chaosSeed) {
		this.chaosSeed = normalizeSeed(chaosSeed);
		this.setChanged();
	}

	private static @Nullable String normalizeSeed(@Nullable String raw) {
		if (raw == null) {
			return null;
		}
		String trimmed = raw.trim();
		if (trimmed.isEmpty()) {
			return null;
		}
		return trimmed.length() > 256 ? trimmed.substring(0, 256) : trimmed;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (this.level != null && !this.level.isClientSide()) {
			BlockState state = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store(TAG_CHAOS_DATA, ChaosBlockData.CODEC, this.chaosData);
		if (this.chaosSeed != null && !this.chaosSeed.isBlank()) {
			output.putString(TAG_CHAOS_SEED, this.chaosSeed);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.chaosData = input.read(TAG_CHAOS_DATA, ChaosBlockData.CODEC).orElse(ChaosBlockData.DEFAULT);
		this.chaosSeed = input.getString(TAG_CHAOS_SEED).map(ChaosLuckyBlockEntity::normalizeSeed).orElse(null);
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter getter) {
		super.applyImplicitComponents(getter);
		this.chaosData = getter.getOrDefault(ModChaosComponents.CHAOS_DATA, ChaosBlockData.DEFAULT);
		this.chaosSeed = normalizeSeed(getter.get(ModChaosComponents.CHAOS_SEED));
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);
		builder.set(ModChaosComponents.CHAOS_DATA, this.chaosData);
		if (this.chaosSeed != null && !this.chaosSeed.isBlank()) {
			builder.set(ModChaosComponents.CHAOS_SEED, this.chaosSeed);
		}
	}

	@Override
	public void removeComponentsFromTag(ValueOutput output) {
		super.removeComponentsFromTag(output);
		output.discard(TAG_CHAOS_DATA);
		output.discard(TAG_CHAOS_SEED);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registryLookup) {
		return this.saveWithoutMetadata(registryLookup);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
