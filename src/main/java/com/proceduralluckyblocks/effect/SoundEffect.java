package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public record SoundEffect(
		Holder<SoundEvent> sound,
		float volume,
		float pitch,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<SoundEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			SoundEvent.CODEC.fieldOf("sound").forGetter(SoundEffect::sound),
			Codec.floatRange(0.0F, 16.0F).optionalFieldOf("volume", 1.0F).forGetter(SoundEffect::volume),
			Codec.floatRange(0.0F, 4.0F).optionalFieldOf("pitch", 1.0F).forGetter(SoundEffect::pitch),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(SoundEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(SoundEffect::offset)
	).apply(instance, SoundEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.SOUND;
	}

	@Override
	public void execute(ProceduralContext context) {
		BlockPos target = anchor.resolve(context, offset);
		context.level().playSound(
				null,
				target.getX() + 0.5,
				target.getY() + 0.5,
				target.getZ() + 0.5,
				sound,
				SoundSource.BLOCKS,
				volume,
				pitch
		);
	}
}
