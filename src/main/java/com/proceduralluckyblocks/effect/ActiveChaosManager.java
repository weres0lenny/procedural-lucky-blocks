package com.proceduralluckyblocks.effect;

import com.proceduralluckyblocks.ProceduralLuckyBlocks;
import com.proceduralluckyblocks.engine.ProceduralCatalog;
import com.proceduralluckyblocks.engine.RollHistory;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class ActiveChaosManager {
	private static final class TempAttrEntry {
		final ServerLevel level;
		final UUID entityId;
		final Holder<Attribute> attribute;
		final Identifier modifierId;
		int remainingTicks;

		TempAttrEntry(ServerLevel level, UUID entityId, Holder<Attribute> attribute, Identifier modifierId, int remainingTicks) {
			this.level = level;
			this.entityId = entityId;
			this.attribute = attribute;
			this.modifierId = modifierId;
			this.remainingTicks = remainingTicks;
		}
	}

	private static final class ActiveGravityWell {
		final ServerLevel level;
		final Vec3 center;
		final String mode;
		final double radius;
		final double strength;
		final ParticleOptions particle;
		int remainingTicks;

		ActiveGravityWell(
				ServerLevel level,
				Vec3 center,
				String mode,
				double radius,
				double strength,
				ParticleOptions particle,
				int remainingTicks
		) {
			this.level = level;
			this.center = center;
			this.mode = mode;
			this.radius = radius;
			this.strength = strength;
			this.particle = particle;
			this.remainingTicks = remainingTicks;
		}
	}

	private static final class ScheduledAction {
		final ServerLevel level;
		final Runnable action;
		int remainingTicks;

		ScheduledAction(ServerLevel level, int remainingTicks, Runnable action) {
			this.level = level;
			this.remainingTicks = remainingTicks;
			this.action = action;
		}
	}

	private static final class ActiveAnomaly {
		final ServerLevel level;
		final UUID playerId;
		final String kind;
		final List<Block> palette;
		final ParticleOptions particle;
		int remainingTicks;

		ActiveAnomaly(
				ServerLevel level,
				UUID playerId,
				String kind,
				List<Block> palette,
				ParticleOptions particle,
				int remainingTicks
		) {
			this.level = level;
			this.playerId = playerId;
			this.kind = kind;
			this.palette = List.copyOf(palette);
			this.particle = particle;
			this.remainingTicks = remainingTicks;
		}
	}

	private static final class MobDeathWatch {
		final ServerLevel level;
		final UUID entityId;
		final Runnable onKilled;
		int remainingTicks;

		MobDeathWatch(ServerLevel level, UUID entityId, int remainingTicks, Runnable onKilled) {
			this.level = level;
			this.entityId = entityId;
			this.remainingTicks = remainingTicks;
			this.onKilled = onKilled;
		}
	}

	private static final class BlockBreakWatch {
		final ServerLevel level;
		final BlockPos pos;
		final Block expectedBlock;
		final Runnable onBroken;
		final @Nullable Runnable onExpired;
		int remainingTicks;

		BlockBreakWatch(
				ServerLevel level,
				BlockPos pos,
				Block expectedBlock,
				int remainingTicks,
				Runnable onBroken,
				@Nullable Runnable onExpired
		) {
			this.level = level;
			this.pos = pos.immutable();
			this.expectedBlock = expectedBlock;
			this.remainingTicks = remainingTicks;
			this.onBroken = onBroken;
			this.onExpired = onExpired;
		}
	}

	private static final class ProximityMine {
		final ServerLevel level;
		final Vec3 center;
		final double radiusSq;
		final ParticleOptions particle;
		final Runnable onTriggered;
		int remainingTicks;

		ProximityMine(
				ServerLevel level,
				Vec3 center,
				double radius,
				int remainingTicks,
				ParticleOptions particle,
				Runnable onTriggered
		) {
			this.level = level;
			this.center = center;
			this.radiusSq = radius * radius;
			this.remainingTicks = remainingTicks;
			this.particle = particle;
			this.onTriggered = onTriggered;
		}
	}

	private static final class TimedChallengeEntry {
		final ServerLevel level;
		final IntConsumer onSecond;
		final Supplier<Boolean> didPass;
		final Runnable onPass;
		final Runnable onFail;
		final @Nullable BlockPos cancelIfBrokenPos;
		final @Nullable Block cancelBlock;
		int remainingTicks;

		TimedChallengeEntry(
				ServerLevel level,
				int durationTicks,
				IntConsumer onSecond,
				Supplier<Boolean> didPass,
				Runnable onPass,
				Runnable onFail,
				@Nullable BlockPos cancelIfBrokenPos,
				@Nullable Block cancelBlock
		) {
			this.level = level;
			this.remainingTicks = durationTicks;
			this.onSecond = onSecond;
			this.didPass = didPass;
			this.onPass = onPass;
			this.onFail = onFail;
			this.cancelIfBrokenPos = cancelIfBrokenPos;
			this.cancelBlock = cancelBlock;
		}
	}

	public static final int MAX_SCHEDULED_ACTIONS = 1024;
	public static final int MAX_TEMP_ATTRIBUTES = 512;
	public static final int MAX_GRAVITY_WELLS = 64;
	public static final int MAX_ANOMALIES = 64;
	public static final int MAX_WATCHES = 256;
	public static final int MAX_CHALLENGES = 32;
	public static final int MAX_DURATION_TICKS = 12000;

	private static final List<TempAttrEntry> TEMP_ATTRIBUTES = new ArrayList<>();
	private static final List<ActiveGravityWell> GRAVITY_WELLS = new ArrayList<>();
	private static final List<ScheduledAction> SCHEDULED_ACTIONS = new ArrayList<>();
	private static final List<ActiveAnomaly> ANOMALIES = new ArrayList<>();
	private static final List<MobDeathWatch> MOB_WATCHES = new ArrayList<>();
	private static final List<BlockBreakWatch> BLOCK_WATCHES = new ArrayList<>();
	private static final List<ProximityMine> PROXIMITY_MINES = new ArrayList<>();
	private static final List<TimedChallengeEntry> TIMED_CHALLENGES = new ArrayList<>();
	private static boolean registered = false;

	private ActiveChaosManager() {
	}

	public static void initialize() {
		ProceduralCatalog.initialize();
		if (registered) {
			return;
		}
		registered = true;
		ServerTickEvents.END_SERVER_TICK.register(ActiveChaosManager::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(ActiveChaosManager::onStopping);
	}

	public static synchronized void applyTemporaryAttribute(
			LivingEntity entity,
			Holder<Attribute> attribute,
			Identifier modifierId,
			double amount,
			AttributeModifier.Operation operation,
			int durationTicks
	) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId, amount, operation));

		UUID uuid = entity.getUUID();
		TEMP_ATTRIBUTES.removeIf(entry -> entry.entityId.equals(uuid) && entry.modifierId.equals(modifierId));
		int clamped = Math.min(durationTicks, MAX_DURATION_TICKS);
		if (clamped > 0 && TEMP_ATTRIBUTES.size() < MAX_TEMP_ATTRIBUTES) {
			TEMP_ATTRIBUTES.add(new TempAttrEntry(level, uuid, attribute, modifierId, clamped));
		} else if (clamped > 0) {
			ProceduralLuckyBlocks.LOGGER.warn("Temporary attribute tracker reached capacity {}; expired cleanup skipped", MAX_TEMP_ATTRIBUTES);
		}
	}

	public static synchronized void addGravityWell(
			ServerLevel level,
			Vec3 center,
			String mode,
			double radius,
			double strength,
			ParticleOptions particle,
			int durationTicks
	) {
		int clamped = Math.min(durationTicks, MAX_DURATION_TICKS);
		if (clamped <= 0) {
			return;
		}
		if (GRAVITY_WELLS.size() >= MAX_GRAVITY_WELLS) {
			ProceduralLuckyBlocks.LOGGER.warn("Dropped gravity well at {}: active cap {} reached", center, MAX_GRAVITY_WELLS);
			return;
		}
		GRAVITY_WELLS.add(new ActiveGravityWell(level, center, mode, radius, strength, particle, clamped));
	}

	public static synchronized void schedule(ServerLevel level, int delayTicks, Runnable action) {
		if (level.getServer().isStopped()) {
			return;
		}
		int clamped = Math.min(delayTicks, MAX_DURATION_TICKS);
		if (clamped <= 0) {
			runSafely(level, action);
			return;
		}
		if (SCHEDULED_ACTIONS.size() >= MAX_SCHEDULED_ACTIONS) {
			ProceduralLuckyBlocks.LOGGER.warn("Dropped scheduled chaos action: queue cap {} reached", MAX_SCHEDULED_ACTIONS);
			return;
		}
		SCHEDULED_ACTIONS.add(new ScheduledAction(level, clamped, action));
	}

	public static synchronized void addAnomaly(
			ServerLevel level,
			UUID playerId,
			String kind,
			List<Block> palette,
			ParticleOptions particle,
			int durationTicks
	) {
		int clamped = Math.min(durationTicks, MAX_DURATION_TICKS);
		if (clamped > 0 && ANOMALIES.size() < MAX_ANOMALIES) {
			ANOMALIES.add(new ActiveAnomaly(level, playerId, kind, palette, particle, clamped));
		} else if (clamped > 0) {
			ProceduralLuckyBlocks.LOGGER.warn("Dropped world anomaly {}: active cap {} reached", kind, MAX_ANOMALIES);
		}
	}

	public static synchronized void watchMobDeath(
			ServerLevel level,
			UUID entityId,
			int maxTicks,
			Runnable onKilled
	) {
		int clamped = Math.min(maxTicks, MAX_DURATION_TICKS);
		if (clamped > 0 && MOB_WATCHES.size() < MAX_WATCHES) {
			MOB_WATCHES.add(new MobDeathWatch(level, entityId, clamped, onKilled));
		}
	}

	public static synchronized void watchBlockBreak(
			ServerLevel level,
			BlockPos pos,
			Block expectedBlock,
			int maxTicks,
			Runnable onBroken,
			@Nullable Runnable onExpired
	) {
		int clamped = Math.min(maxTicks, MAX_DURATION_TICKS);
		if (clamped > 0 && BLOCK_WATCHES.size() < MAX_WATCHES) {
			BLOCK_WATCHES.add(new BlockBreakWatch(level, pos, expectedBlock, clamped, onBroken, onExpired));
		}
	}

	public static synchronized void addProximityMine(
			ServerLevel level,
			Vec3 center,
			double radius,
			int maxTicks,
			ParticleOptions particle,
			Runnable onTriggered
	) {
		int clamped = Math.min(maxTicks, MAX_DURATION_TICKS);
		if (clamped > 0 && PROXIMITY_MINES.size() < MAX_WATCHES) {
			PROXIMITY_MINES.add(new ProximityMine(level, center, radius, clamped, particle, onTriggered));
		}
	}

	public static synchronized void addTimedChallenge(
			ServerLevel level,
			int durationTicks,
			IntConsumer onSecond,
			Supplier<Boolean> didPass,
			Runnable onPass,
			Runnable onFail,
			@Nullable BlockPos cancelIfBrokenPos,
			@Nullable Block cancelBlock
	) {
		int clamped = Math.min(durationTicks, MAX_DURATION_TICKS);
		if (clamped <= 0) {
			runSafely(level, Boolean.TRUE.equals(didPass.get()) ? onPass : onFail);
			return;
		}
		if (TIMED_CHALLENGES.size() >= MAX_CHALLENGES) {
			ProceduralLuckyBlocks.LOGGER.warn("Dropped timed challenge: active cap {} reached", MAX_CHALLENGES);
			return;
		}
		TIMED_CHALLENGES.add(new TimedChallengeEntry(
				level, clamped, onSecond, didPass, onPass, onFail, cancelIfBrokenPos, cancelBlock
		));
	}

	public static synchronized void clearAll() {
		TEMP_ATTRIBUTES.clear();
		GRAVITY_WELLS.clear();
		SCHEDULED_ACTIONS.clear();
		ANOMALIES.clear();
		MOB_WATCHES.clear();
		BLOCK_WATCHES.clear();
		PROXIMITY_MINES.clear();
		TIMED_CHALLENGES.clear();
	}

	private static void onStopping(MinecraftServer server) {
		List<TempAttrEntry> toRevert;
		synchronized (ActiveChaosManager.class) {
			toRevert = new ArrayList<>(TEMP_ATTRIBUTES);
			clearAll();
		}
		for (TempAttrEntry entry : toRevert) {
			revertAttribute(entry);
		}
		RollHistory.clear();
	}

	private static void tick(MinecraftServer server) {
		List<TempAttrEntry> expiredAttrs = new ArrayList<>();
		List<ActiveGravityWell> activeWells;
		List<ScheduledAction> readyActions = new ArrayList<>();
		List<ActiveAnomaly> activeAnomalies;
		List<MobDeathWatch> mobWatches;
		List<BlockBreakWatch> blockWatches;
		List<ProximityMine> mines;
		List<TimedChallengeEntry> challenges;

		synchronized (ActiveChaosManager.class) {
			Iterator<TempAttrEntry> attrIt = TEMP_ATTRIBUTES.iterator();
			while (attrIt.hasNext()) {
				TempAttrEntry entry = attrIt.next();
				entry.remainingTicks--;
				if (entry.remainingTicks <= 0) {
					expiredAttrs.add(entry);
					attrIt.remove();
				}
			}

			activeWells = new ArrayList<>(GRAVITY_WELLS);
			GRAVITY_WELLS.removeIf(w -> --w.remainingTicks <= 0);

			Iterator<ScheduledAction> actionIt = SCHEDULED_ACTIONS.iterator();
			while (actionIt.hasNext()) {
				ScheduledAction pending = actionIt.next();
				pending.remainingTicks--;
				if (pending.remainingTicks <= 0) {
					readyActions.add(pending);
					actionIt.remove();
				}
			}

			activeAnomalies = new ArrayList<>(ANOMALIES);
			ANOMALIES.removeIf(a -> --a.remainingTicks <= 0);

			mobWatches = new ArrayList<>(MOB_WATCHES);
			MOB_WATCHES.clear();

			blockWatches = new ArrayList<>(BLOCK_WATCHES);
			BLOCK_WATCHES.clear();

			mines = new ArrayList<>(PROXIMITY_MINES);
			PROXIMITY_MINES.clear();

			challenges = new ArrayList<>(TIMED_CHALLENGES);
			TIMED_CHALLENGES.clear();
		}

		for (TempAttrEntry entry : expiredAttrs) {
			revertAttribute(entry);
		}
		for (ActiveGravityWell well : activeWells) {
			if (!well.level.getServer().isStopped()) {
				tickGravityWell(well);
			}
		}
		for (ScheduledAction pending : readyActions) {
			runSafely(pending.level, pending.action);
		}
		for (ActiveAnomaly anomaly : activeAnomalies) {
			if (!anomaly.level.getServer().isStopped()) {
				tickAnomaly(anomaly);
			}
		}

		List<MobDeathWatch> keepMobWatches = new ArrayList<>();
		for (MobDeathWatch watch : mobWatches) {
			if (watch.level.getServer().isStopped()) {
				continue;
			}
			Entity target = watch.level.getEntity(watch.entityId);
			boolean triggered = target == null || !target.isAlive() || (target instanceof LivingEntity l && l.isDeadOrDying());
			if (triggered) {
				runSafely(watch.level, watch.onKilled);
			} else if (--watch.remainingTicks > 0) {
				keepMobWatches.add(watch);
			}
		}

		List<BlockBreakWatch> keepBlockWatches = new ArrayList<>();
		for (BlockBreakWatch watch : blockWatches) {
			if (watch.level.getServer().isStopped()) {
				continue;
			}
			if (!watch.level.isLoaded(watch.pos)) {
				if (--watch.remainingTicks > 0) {
					keepBlockWatches.add(watch);
				}
				continue;
			}
			BlockState state = watch.level.getBlockState(watch.pos);
			if (!state.is(watch.expectedBlock)) {
				runSafely(watch.level, watch.onBroken);
			} else if (--watch.remainingTicks <= 0) {
				if (watch.onExpired != null) {
					runSafely(watch.level, watch.onExpired);
				}
			} else {
				keepBlockWatches.add(watch);
			}
		}

		List<ProximityMine> keepMines = new ArrayList<>();
		for (ProximityMine mine : mines) {
			if (mine.level.getServer().isStopped()) {
				continue;
			}
			if (mine.remainingTicks % 6 == 0) {
				mine.level.sendParticles(mine.particle, mine.center.x, mine.center.y + 0.25, mine.center.z, 3, 0.25, 0.1, 0.25, 0.01);
			}
			double diameter = Math.max(1.0, Math.sqrt(mine.radiusSq) * 2.0);
			AABB box = AABB.ofSize(mine.center, diameter, diameter, diameter);
			boolean hit = !mine.level.getEntitiesOfClass(Player.class, box, p -> !p.isSpectator() && p.distanceToSqr(mine.center) <= mine.radiusSq).isEmpty();
			if (hit) {
				runSafely(mine.level, mine.onTriggered);
			} else if (--mine.remainingTicks > 0) {
				keepMines.add(mine);
			}
		}

		List<TimedChallengeEntry> keepChallenges = new ArrayList<>();
		for (TimedChallengeEntry ch : challenges) {
			if (ch.level.getServer().isStopped()) {
				continue;
			}
			if (ch.cancelIfBrokenPos != null
					&& ch.cancelBlock != null
					&& ch.level.isLoaded(ch.cancelIfBrokenPos)
					&& !ch.level.getBlockState(ch.cancelIfBrokenPos).is(ch.cancelBlock)) {
				// Resolved early (e.g. break_the_core block broken via watchBlockBreak).
				continue;
			}
			ch.remainingTicks--;
			if (ch.remainingTicks > 0) {
				if (ch.remainingTicks % 20 == 0) {
					int secsLeft = Math.max(1, ch.remainingTicks / 20);
					runSafely(ch.level, () -> ch.onSecond.accept(secsLeft));
				}
				keepChallenges.add(ch);
			} else {
				boolean passed = Boolean.TRUE.equals(ch.didPass.get());
				runSafely(ch.level, passed ? ch.onPass : ch.onFail);
			}
		}

		synchronized (ActiveChaosManager.class) {
			MOB_WATCHES.addAll(keepMobWatches);
			BLOCK_WATCHES.addAll(keepBlockWatches);
			PROXIMITY_MINES.addAll(keepMines);
			TIMED_CHALLENGES.addAll(keepChallenges);
		}
	}

	private static void tickAnomaly(ActiveAnomaly anomaly) {
		Entity entity = anomaly.level.getEntity(anomaly.playerId);
		if (!(entity instanceof Player player) || !player.isAlive()) {
			return;
		}
		switch (anomaly.kind) {
			case "midas_footsteps" -> {
				if (anomaly.remainingTicks % 2 == 0 && !anomaly.palette.isEmpty()) {
					BlockPos under = player.blockPosition().below();
					if (!anomaly.level.isInWorldBounds(under)) {
						return;
					}
					BlockState existing = anomaly.level.getBlockState(under);
					if (BlockTransmuteEffect.canSafelyTransmute(anomaly.level, under, existing, false)) {
						Block chosen = anomaly.palette.get(anomaly.level.getRandom().nextInt(anomaly.palette.size()));
						anomaly.level.setBlock(under, chosen.defaultBlockState(), Block.UPDATE_CLIENTS);
						anomaly.level.sendParticles(anomaly.particle, under.getX() + 0.5, under.getY() + 1.05, under.getZ() + 0.5, 4, 0.3, 0.05, 0.3, 0.02);
					}
				}
			}
			case "spring_trail" -> {
				if (anomaly.remainingTicks % 4 == 0) {
					anomaly.level.sendParticles(anomaly.particle, player.getX(), player.getY() + 0.2, player.getZ(), 4, 0.25, 0.1, 0.25, 0.02);
					if (player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() > 0.01) {
						player.setDeltaMovement(player.getDeltaMovement().x * 1.15, 0.38, player.getDeltaMovement().z * 1.15);
						player.syncVelocity = true;
					}
				}
			}
			case "item_magnet_storm" -> {
				if (anomaly.remainingTicks % 2 == 0) {
					Vec3 target = player.position().add(0.0, 0.8, 0.0);
					AABB box = AABB.ofSize(target, 20.0, 14.0, 20.0);
					for (ItemEntity item : anomaly.level.getEntitiesOfClass(ItemEntity.class, box)) {
						Vec3 pull = target.subtract(item.position()).normalize().scale(0.32);
						item.setDeltaMovement(item.getDeltaMovement().scale(0.6).add(pull));
						item.syncVelocity = true;
					}
					for (ExperienceOrb orb : anomaly.level.getEntitiesOfClass(ExperienceOrb.class, box)) {
						Vec3 pull = target.subtract(orb.position()).normalize().scale(0.35);
						orb.setDeltaMovement(orb.getDeltaMovement().scale(0.6).add(pull));
						orb.syncVelocity = true;
					}
				}
			}
			case "gravity_pulse" -> {
				if (anomaly.remainingTicks % 25 == 0) {
					boolean floatPhase = (anomaly.remainingTicks / 25) % 2 == 0;
					applyTemporaryAttribute(
							player,
							Attributes.GRAVITY,
							ProceduralLuckyBlocks.id("anomaly_gravity"),
							floatPhase ? -0.6 : 0.45,
							AttributeModifier.Operation.ADD_MULTIPLIED_BASE,
							24
					);
					anomaly.level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 8, 0.4, 0.4, 0.4, 0.04);
				}
			}
			default -> {
				// phantom_prank handled via scheduled cues
			}
		}
	}

	private static void revertAttribute(TempAttrEntry entry) {
		try {
			Entity found = entry.level.getEntity(entry.entityId);
			if (found == null) {
				// Fallback to the global player list so dimension changes don't strand temporary modifiers.
				found = entry.level.getServer().getPlayerList().getPlayer(entry.entityId);
			}
			if (found instanceof LivingEntity living) {
				AttributeInstance instance = living.getAttribute(entry.attribute);
				if (instance != null) {
					instance.removeModifier(entry.modifierId);
				}
			}
		} catch (Exception e) {
			ProceduralLuckyBlocks.LOGGER.warn("Failed reverting temporary attribute {}", entry.modifierId, e);
		}
	}

	private static void tickGravityWell(ActiveGravityWell well) {
		double r = well.radius;
		double rSq = r * r;
		AABB box = AABB.ofSize(well.center, r * 2.0, r * 2.0, r * 2.0);
		List<Entity> entities = well.level.getEntities((Entity) null, box, e -> !e.isSpectator() && e.distanceToSqr(well.center) <= rSq);

		for (Entity entity : entities) {
			Vec3 toCenter = well.center.subtract(entity.position());
			double dist = Math.max(0.4, toCenter.length());
			Vec3 dir = toCenter.scale(1.0 / dist);
			Vec3 delta = switch (well.mode) {
				case "anti_gravity" -> new Vec3(0.0, Math.max(0.06, well.strength * 0.65), 0.0);
				case "repulsor" -> dir.scale(-well.strength).add(0.0, well.strength * 0.25, 0.0);
				case "orbital_swirl" -> {
					Vec3 tangent = new Vec3(-dir.z, 0.0, dir.x);
					yield dir.scale(well.strength * 0.45).add(tangent.scale(well.strength * 1.15)).add(0.0, 0.04, 0.0);
				}
				default -> dir.scale(well.strength).add(0.0, 0.03, 0.0);
			};
			entity.setDeltaMovement(entity.getDeltaMovement().add(delta));
			entity.syncVelocity = true;
		}

		if (well.remainingTicks % 2 == 0) {
			well.level.sendParticles(
					well.particle,
					well.center.x,
					well.center.y + 0.5,
					well.center.z,
					6,
					r * 0.35,
					0.6,
					r * 0.35,
					0.04
			);
		}
	}

	private static void runSafely(ServerLevel level, Runnable action) {
		if (level.getServer().isStopped()) {
			return;
		}
		try {
			action.run();
		} catch (Exception e) {
			ProceduralLuckyBlocks.LOGGER.error("Failed executing scheduled chaos action", e);
		}
	}
}
