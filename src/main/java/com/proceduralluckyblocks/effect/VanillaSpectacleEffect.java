package com.proceduralluckyblocks.effect;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public record VanillaSpectacleEffect(
		String spectacleMode,
		int count,
		String primaryColor,
		String secondaryColor,
		String fireworkShape,
		List<Holder<MobEffect>> effects,
		List<Block> blocks,
		Item displayItem,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<VanillaSpectacleEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("spectacle_mode", "firework_salute").forGetter(VanillaSpectacleEffect::spectacleMode),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 6).forGetter(VanillaSpectacleEffect::count),
			Codec.STRING.optionalFieldOf("primary_color", "cyan").forGetter(VanillaSpectacleEffect::primaryColor),
			Codec.STRING.optionalFieldOf("secondary_color", "magenta").forGetter(VanillaSpectacleEffect::secondaryColor),
			Codec.STRING.optionalFieldOf("firework_shape", "star").forGetter(VanillaSpectacleEffect::fireworkShape),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().listOf().optionalFieldOf("effects", List.of()).forGetter(VanillaSpectacleEffect::effects),
			BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("blocks", List.of(Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK)).forGetter(VanillaSpectacleEffect::blocks),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("display_item", Items.DIAMOND).forGetter(VanillaSpectacleEffect::displayItem),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(VanillaSpectacleEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(VanillaSpectacleEffect::offset)
	).apply(instance, VanillaSpectacleEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.VANILLA_SPECTACLE;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		RandomSource random = context.random();
		DyeColor primary = ComponentRelicEffect.resolveDyeColor(primaryColor);
		DyeColor secondary = ComponentRelicEffect.resolveDyeColor(secondaryColor);
		int total = Math.clamp(count, 1, 14);
		String mode = spectacleMode == null ? "firework_salute" : spectacleMode.toLowerCase(Locale.ROOT);

		switch (mode) {
			case "potion_shower" -> spawnPotionShower(level, origin, total, primary, random);
			case "tipped_arrow_ring" -> spawnTippedArrowRing(level, origin, total, primary);
			case "display_sculpture" -> spawnDisplaySculpture(level, origin, primary);
			default -> spawnFireworkSalute(level, origin, total, primary, secondary, random);
		}
	}

	private void spawnFireworkSalute(
			ServerLevel level,
			BlockPos origin,
			int total,
			DyeColor primary,
			DyeColor secondary,
			RandomSource random
	) {
		FireworkExplosion.Shape shape = resolveFireworkShape(fireworkShape);
		for (int i = 0; i < total; i++) {
			double angle = (2.0 * Math.PI * i) / total;
			double sx = origin.getX() + 0.5 + Math.cos(angle) * 1.1;
			double sz = origin.getZ() + 0.5 + Math.sin(angle) * 1.1;
			ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
			rocket.set(DataComponents.FIREWORKS, new Fireworks(1 + (i % 2), List.of(new FireworkExplosion(
					shape,
					IntList.of(primary.getFireworkColor(), secondary.getFireworkColor()),
					IntList.of(secondary.getFireworkColor(), primary.getFireworkColor()),
					true,
					true
			))));
			FireworkRocketEntity entity = new FireworkRocketEntity(level, sx, origin.getY() + 0.6, sz, rocket);
			entity.setDeltaMovement(new Vec3(Math.cos(angle) * 0.14, 0.35 + random.nextDouble() * 0.15, Math.sin(angle) * 0.14));
			entity.syncVelocity = true;
			level.addFreshEntity(entity);
		}
	}

	private void spawnPotionShower(
			ServerLevel level,
			BlockPos origin,
			int total,
			DyeColor primary,
			RandomSource random
	) {
		var effectInstances = ComponentRelicEffect.toEffectInstances(effects, 180, 0);
		PotionContents contents = new PotionContents(
				Optional.empty(),
				Optional.of(primary.getTextureDiffuseColor()),
				effectInstances,
				Optional.empty()
		);
		for (int i = 0; i < total; i++) {
			double angle = (2.0 * Math.PI * i) / total;
			boolean lingering = i % 3 == 0;
			ItemStack potionStack = new ItemStack(lingering ? Items.LINGERING_POTION : Items.SPLASH_POTION);
			potionStack.set(DataComponents.POTION_CONTENTS, contents);
			Vec3 vel = new Vec3(Math.cos(angle) * (0.2 + random.nextDouble() * 0.18), 0.55 + random.nextDouble() * 0.25, Math.sin(angle) * (0.2 + random.nextDouble() * 0.18));
			if (lingering) {
				ThrownLingeringPotion thrown = new ThrownLingeringPotion(level, origin.getX() + 0.5, origin.getY() + 1.0, origin.getZ() + 0.5, potionStack);
				thrown.setDeltaMovement(vel);
				thrown.syncVelocity = true;
				level.addFreshEntity(thrown);
			} else {
				ThrownSplashPotion thrown = new ThrownSplashPotion(level, origin.getX() + 0.5, origin.getY() + 1.0, origin.getZ() + 0.5, potionStack);
				thrown.setDeltaMovement(vel);
				thrown.syncVelocity = true;
				level.addFreshEntity(thrown);
			}
		}
	}

	private void spawnTippedArrowRing(ServerLevel level, BlockPos origin, int total, DyeColor primary) {
		var effectInstances = ComponentRelicEffect.toEffectInstances(effects, 140, 0);
		ItemStack tipped = new ItemStack(Items.TIPPED_ARROW);
		tipped.set(DataComponents.POTION_CONTENTS, new PotionContents(
				Optional.empty(),
				Optional.of(primary.getTextureDiffuseColor()),
				effectInstances,
				Optional.empty()
		));
		for (int i = 0; i < total; i++) {
			double angle = (2.0 * Math.PI * i) / total;
			Arrow arrow = new Arrow(level, origin.getX() + 0.5, origin.getY() + 1.2, origin.getZ() + 0.5, tipped.copy(), null);
			arrow.setDeltaMovement(new Vec3(Math.cos(angle) * 0.85, 0.28, Math.sin(angle) * 0.85));
			arrow.syncVelocity = true;
			level.addFreshEntity(arrow);
		}
	}

	private void spawnDisplaySculpture(ServerLevel level, BlockPos origin, DyeColor primary) {
		List<Block> palette = blocks.isEmpty() ? List.of(Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK) : blocks;
		int glowRgb = primary.getTextColor();

		for (int i = 0; i < 4; i++) {
			double angle = i * (Math.PI / 2.0);
			Display.BlockDisplay blockDisplay = EntityTypes.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
			if (blockDisplay == null) {
				continue;
			}
			double bx = origin.getX() + 0.5 + Math.cos(angle) * 1.6;
			double by = origin.getY() + 1.1;
			double bz = origin.getZ() + 0.5 + Math.sin(angle) * 1.6;
			blockDisplay.setPos(bx, by, bz);
			blockDisplay.setBlockState(palette.get(i % palette.size()).defaultBlockState());
			blockDisplay.setTransformation(new Transformation(
					new Vector3f(-0.3F, 0.0F, -0.3F),
					new Quaternionf().rotationXYZ(0.2F, (float) angle, 0.2F),
					new Vector3f(0.6F, 0.6F, 0.6F),
					new Quaternionf()
			));
			blockDisplay.setGlowColorOverride(glowRgb);
			blockDisplay.setGlowingTag(true);
			level.addFreshEntity(blockDisplay);
			ActiveChaosManager.schedule(level, 160, () -> {
				if (blockDisplay.isAlive()) {
					blockDisplay.discard();
				}
			});
		}

		Display.ItemDisplay itemDisplay = EntityTypes.ITEM_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
		if (itemDisplay != null) {
			itemDisplay.setPos(origin.getX() + 0.5, origin.getY() + 2.0, origin.getZ() + 0.5);
			itemDisplay.setItemStack(new ItemStack(displayItem == Items.AIR ? Items.DIAMOND : displayItem));
			itemDisplay.setItemTransform(ItemDisplayContext.FIXED);
			itemDisplay.setBillboardConstraints(Display.BillboardConstraints.CENTER);
			itemDisplay.setTransformation(new Transformation(
					new Vector3f(0.0F, 0.0F, 0.0F),
					new Quaternionf(),
					new Vector3f(1.25F, 1.25F, 1.25F),
					new Quaternionf()
			));
			itemDisplay.setGlowColorOverride(glowRgb);
			itemDisplay.setGlowingTag(true);
			level.addFreshEntity(itemDisplay);
			ActiveChaosManager.schedule(level, 160, () -> {
				if (itemDisplay.isAlive()) {
					itemDisplay.discard();
				}
			});
		}
	}

	public static FireworkExplosion.Shape resolveFireworkShape(String shapeName) {
		if (shapeName == null) {
			return FireworkExplosion.Shape.STAR;
		}
		return switch (shapeName.trim().toLowerCase(Locale.ROOT)) {
			case "small_ball" -> FireworkExplosion.Shape.SMALL_BALL;
			case "large_ball" -> FireworkExplosion.Shape.LARGE_BALL;
			case "creeper" -> FireworkExplosion.Shape.CREEPER;
			case "burst" -> FireworkExplosion.Shape.BURST;
			default -> FireworkExplosion.Shape.STAR;
		};
	}
}
