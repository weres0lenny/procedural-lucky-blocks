package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public record WorldAnomalyEffect(
		String anomalyKind,
		int durationTicks,
		List<Block> palette,
		ParticleOptions particle,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<WorldAnomalyEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("anomaly_kind", "spring_trail").forGetter(WorldAnomalyEffect::anomalyKind),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration_ticks", 140).forGetter(WorldAnomalyEffect::durationTicks),
			BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("palette", List.of(Blocks.GOLD_BLOCK, Blocks.EMERALD_BLOCK)).forGetter(WorldAnomalyEffect::palette),
			ParticlesEffect.PARTICLE_CODEC.optionalFieldOf("particle", ParticleTypes.END_ROD).forGetter(WorldAnomalyEffect::particle),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.PLAYER).forGetter(WorldAnomalyEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(WorldAnomalyEffect::offset)
	).apply(instance, WorldAnomalyEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.WORLD_ANOMALY;
	}

	@Override
	public void execute(ProceduralContext context) {
		Player player = context.player();
		if (player == null) {
			return;
		}
		ServerLevel level = context.level();
		int dur = Math.clamp(durationTicks, 20, 400);
		String kind = anomalyKind.toLowerCase(Locale.ROOT);
		List<Block> blocks = palette.isEmpty() ? List.of(Blocks.GOLD_BLOCK) : palette;

		if ("phantom_prank".equals(kind)) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CREEPER_PRIMED, SoundSource.PLAYERS, 1.0F, 1.0F);
			ActiveChaosManager.schedule(level, 25, () -> {
				if (player.isAlive() && !player.isRemoved()) {
					level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.0F);
					player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false));
					player.sendOverlayMessage(Component.literal("Something lurks nearby...").withStyle(ChatFormatting.DARK_RED));
				}
			});
			ActiveChaosManager.schedule(level, 55, () -> {
				if (player.isAlive() && !player.isRemoved()) {
					level.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 1.2, player.getZ(), 24, 0.7, 0.7, 0.7, 0.08);
					level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.0F, 1.2F);
					ItemEntity cookie = new ItemEntity(level, player.getX(), player.getY() + 0.8, player.getZ(), new ItemStack(Items.COOKIE, 3));
					level.addFreshEntity(cookie);
					player.sendOverlayMessage(Component.literal("JK! Have some cookies!").withStyle(ChatFormatting.GOLD));
				}
			});
			return;
		}

		ActiveChaosManager.addAnomaly(level, player.getUUID(), kind, blocks, particle, dur);
	}
}
