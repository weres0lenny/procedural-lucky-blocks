package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public record RedstoneContraptionEffect(
		String contraptionMode,
		List<Block> palette,
		Item ammoItem,
		Optional<Holder<MobEffect>> mobEffect,
		Optional<Identifier> jukeboxSong,
		EntityType<?> spawnerEntity,
		String primaryColor,
		String secondaryColor,
		String fireworkShape,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<RedstoneContraptionEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("contraption_mode", "dispenser_burst").forGetter(RedstoneContraptionEffect::contraptionMode),
			BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("palette", List.of(Blocks.GOLD_BLOCK, Blocks.QUARTZ_BLOCK)).forGetter(RedstoneContraptionEffect::palette),
			BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("ammo_item", Items.FIREWORK_ROCKET).forGetter(RedstoneContraptionEffect::ammoItem),
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("mob_effect").forGetter(RedstoneContraptionEffect::mobEffect),
			Identifier.CODEC.optionalFieldOf("jukebox_song").forGetter(RedstoneContraptionEffect::jukeboxSong),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("spawner_entity", EntityTypes.BREEZE).forGetter(RedstoneContraptionEffect::spawnerEntity),
			Codec.STRING.optionalFieldOf("primary_color", "cyan").forGetter(RedstoneContraptionEffect::primaryColor),
			Codec.STRING.optionalFieldOf("secondary_color", "magenta").forGetter(RedstoneContraptionEffect::secondaryColor),
			Codec.STRING.optionalFieldOf("firework_shape", "star").forGetter(RedstoneContraptionEffect::fireworkShape),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(RedstoneContraptionEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(RedstoneContraptionEffect::offset)
	).apply(instance, RedstoneContraptionEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.REDSTONE_CONTRAPTION;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		BlockPos origin = anchor.resolve(context, offset);
		Block primary = palette.isEmpty() ? Blocks.GOLD_BLOCK : palette.getFirst();
		Block secondary = palette.size() > 1 ? palette.get(1) : primary;
		String mode = contraptionMode == null ? "dispenser_burst" : contraptionMode.toLowerCase(Locale.ROOT);

		switch (mode) {
			case "jukebox_shrine" -> placeJukeboxShrine(level, origin, primary, secondary, jukeboxSong.orElse(null));
			case "slime_launcher" -> placeSlimeLauncher(level, origin, primary, secondary);
			case "tnt_disguise_salute" -> spawnDisguisedTntSalute(level, origin, primary, context);
			case "mob_spawner_altar" -> placeSpawnerAltar(level, origin, primary, secondary, spawnerEntity);
			default -> placeDispenserBurst(level, origin, primary);
		}
	}

	private void placeDispenserBurst(ServerLevel level, BlockPos origin, Block primary) {
		BlockState dispenserUp = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP);
		ItemStack ammo = buildThemedDispenserAmmo();

		BlockPos[] arms = {origin.north(), origin.south(), origin.east(), origin.west()};
		for (BlockPos armPos : arms) {
			if (safePlace(level, armPos, dispenserUp)) {
				if (level.getBlockEntity(armPos) instanceof DispenserBlockEntity dispenser) {
					dispenser.setItem(0, ammo.copy());
					dispenser.setItem(1, ammo.copy());
					dispenser.setChanged();
				}
			}
			safePlace(level, armPos.below(), primary.defaultBlockState());
		}

		if (safePlace(level, origin, Blocks.REDSTONE_BLOCK.defaultBlockState())) {
			ActiveChaosManager.schedule(level, 6, () -> {
				if (level.getBlockState(origin).is(Blocks.REDSTONE_BLOCK)) {
					level.setBlock(origin, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			});
		}
	}

	private ItemStack buildThemedDispenserAmmo() {
		if (mobEffect.isPresent() && (ammoItem == Items.SPLASH_POTION || ammoItem == Items.LINGERING_POTION || ammoItem == Items.POTION)) {
			DyeColor dye = ComponentRelicEffect.resolveDyeColor(primaryColor);
			ItemStack potion = new ItemStack(Items.SPLASH_POTION, 2);
			potion.set(DataComponents.POTION_CONTENTS, new PotionContents(
					Optional.empty(),
					Optional.of(dye.getTextureDiffuseColor()),
					ComponentRelicEffect.toEffectInstances(List.of(mobEffect.get()), 200, 0),
					Optional.empty()
			));
			return potion;
		}
		if (ammoItem == Items.FIREWORK_ROCKET) {
			DyeColor primary = ComponentRelicEffect.resolveDyeColor(primaryColor);
			DyeColor secondary = ComponentRelicEffect.resolveDyeColor(secondaryColor);
			ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET, 2);
			rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(
					VanillaSpectacleEffect.resolveFireworkShape(fireworkShape),
					IntList.of(primary.getFireworkColor(), secondary.getFireworkColor()),
					IntList.of(secondary.getFireworkColor()),
					true,
					true
			))));
			return rocket;
		}
		return new ItemStack(ammoItem == Items.AIR ? Items.WIND_CHARGE : ammoItem, 2);
	}

	private static void placeJukeboxShrine(
			ServerLevel level,
			BlockPos origin,
			Block primary,
			Block secondary,
			Identifier songId
	) {
		safePlace(level, origin.below(), primary.defaultBlockState());
		if (safePlace(level, origin, Blocks.JUKEBOX.defaultBlockState())) {
			if (level.getBlockEntity(origin) instanceof JukeboxBlockEntity jukebox) {
				ItemStack disc = new ItemStack(Items.MUSIC_DISC_PIGSTEP);
				ComponentRelicEffect.resolveJukeboxSong(level, songId).ifPresent(song ->
						disc.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(song)));
				jukebox.setTheItem(disc);
				jukebox.tryForcePlaySong();
				jukebox.setChanged();
			}
		}
		for (BlockPos side : new BlockPos[]{origin.north(), origin.south(), origin.east(), origin.west()}) {
			safePlace(level, side.below(), secondary.defaultBlockState());
			safePlace(level, side, Blocks.NOTE_BLOCK.defaultBlockState());
		}
	}

	private static void placeSlimeLauncher(ServerLevel level, BlockPos origin, Block primary, Block secondary) {
		safePlace(level, origin.below(), secondary.defaultBlockState());
		safePlace(level, origin, Blocks.STICKY_PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP));
		safePlace(level, origin.above(), Blocks.SLIME_BLOCK.defaultBlockState());
		for (BlockPos rim : new BlockPos[]{origin.north(), origin.south(), origin.east(), origin.west()}) {
			safePlace(level, rim, primary.defaultBlockState());
		}
		safePlace(level, origin.north().above(), Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
	}

	private static void spawnDisguisedTntSalute(ServerLevel level, BlockPos origin, Block primary, ProceduralContext context) {
		BlockState disguise = primary.defaultBlockState();
		for (int i = 0; i < 2; i++) {
			double angle = i * Math.PI + context.random().nextDouble() * 0.8;
			PrimedTnt tnt = new PrimedTnt(level, origin.getX() + 0.5, origin.getY() + 0.8, origin.getZ() + 0.5, context.player());
			tnt.setFuse(45 + i * 12);
			tnt.setBlockState(disguise);
			tnt.setDeltaMovement(Math.cos(angle) * 0.25, 0.45, Math.sin(angle) * 0.25);
			tnt.syncVelocity = true;
			level.addFreshEntity(tnt);
		}
	}

	private static void placeSpawnerAltar(
			ServerLevel level,
			BlockPos origin,
			Block primary,
			Block secondary,
			EntityType<?> entityType
	) {
		safePlace(level, origin, secondary.defaultBlockState());
		for (BlockPos corner : new BlockPos[]{
				origin.offset(-1, 0, -1), origin.offset(1, 0, -1),
				origin.offset(-1, 0, 1), origin.offset(1, 0, 1)
		}) {
			safePlace(level, corner, primary.defaultBlockState());
		}
		BlockPos spawnerPos = origin.above();
		if (safePlace(level, spawnerPos, Blocks.SPAWNER.defaultBlockState())) {
			if (level.getBlockEntity(spawnerPos) instanceof SpawnerBlockEntity spawner) {
				spawner.setEntityId(entityType != null ? entityType : EntityTypes.BREEZE, level.getRandom());
				spawner.setChanged();
			}
		}
	}

	private static boolean safePlace(ServerLevel level, BlockPos pos, BlockState state) {
		if (!level.isInWorldBounds(pos)) {
			return false;
		}
		BlockState existing = level.getBlockState(pos);
		if (!existing.isAir()) {
			if (existing.hasBlockEntity() || existing.getDestroySpeed(level, pos) < 0.0F) {
				return false;
			}
		}
		level.setBlock(pos, state, Block.UPDATE_ALL);
		return true;
	}
}
