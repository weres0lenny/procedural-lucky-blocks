package com.proceduralluckyblocks.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record ChaosBlockData(int luck, Optional<Identifier> algorithm) {
	public static final int MIN_LUCK = -100;
	public static final int MAX_LUCK = 100;
	public static final ChaosBlockData DEFAULT = new ChaosBlockData(0, Optional.empty());

	public static final Codec<ChaosBlockData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.intRange(MIN_LUCK, MAX_LUCK).optionalFieldOf("luck", 0).forGetter(ChaosBlockData::luck),
			Identifier.CODEC.optionalFieldOf("algorithm").forGetter(ChaosBlockData::algorithm)
	).apply(instance, ChaosBlockData::new));

	public static final StreamCodec<ByteBuf, ChaosBlockData> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ChaosBlockData::luck,
			ByteBufCodecs.optional(Identifier.STREAM_CODEC), ChaosBlockData::algorithm,
			ChaosBlockData::new
	);

	public ChaosBlockData {
		luck = Math.clamp(luck, MIN_LUCK, MAX_LUCK);
		algorithm = algorithm == null ? Optional.empty() : algorithm;
	}

	public static ChaosBlockData ofLuck(int luck) {
		return new ChaosBlockData(luck, Optional.empty());
	}

	public ChaosBlockData withLuck(int newLuck) {
		return new ChaosBlockData(newLuck, this.algorithm);
	}

	public ChaosBlockData withAlgorithm(Optional<Identifier> newAlgorithm) {
		return new ChaosBlockData(this.luck, newAlgorithm);
	}
}
