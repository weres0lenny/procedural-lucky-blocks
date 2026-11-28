package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;

public enum ProceduralAnchor implements StringRepresentable {
	BLOCK("block"),
	PLAYER("player"),
	TARGET("target");

	public static final Codec<ProceduralAnchor> CODEC = StringRepresentable.fromEnum(ProceduralAnchor::values);
	private final String serializedName;

	ProceduralAnchor(String serializedName) {
		this.serializedName = serializedName;
	}

	@Override
	public String getSerializedName() {
		return this.serializedName;
	}

	public BlockPos resolve(ProceduralContext context, BlockPos offset) {
		return context.anchorPos(this).offset(offset);
	}
}
