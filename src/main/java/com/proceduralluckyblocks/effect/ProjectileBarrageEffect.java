package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.phys.Vec3;

public record ProjectileBarrageEffect(
		String projectileKind,
		String pattern,
		int count,
		double speed,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<ProjectileBarrageEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("projectile_kind", "wind_charge").forGetter(ProjectileBarrageEffect::projectileKind),
			Codec.STRING.optionalFieldOf("pattern", "ring_outward").forGetter(ProjectileBarrageEffect::pattern),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 8).forGetter(ProjectileBarrageEffect::count),
			Codec.doubleRange(0.2, 2.5).optionalFieldOf("speed", 0.85).forGetter(ProjectileBarrageEffect::speed),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(ProjectileBarrageEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ProjectileBarrageEffect::offset)
	).apply(instance, ProjectileBarrageEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.PROJECTILE_BARRAGE;
	}

	@Override
	public void execute(ProceduralContext context) {
		ServerLevel level = context.level();
		RandomSource random = context.random();
		BlockPos origin = anchor.resolve(context, offset);
		int total = Math.clamp(count, 1, 24);
		String kind = projectileKind.toLowerCase(Locale.ROOT);
		String mode = pattern.toLowerCase(Locale.ROOT);

		if ("evoker_fangs".equals(kind) || "evoker_fang_lines".equals(mode)) {
			spawnEvokerFangs(level, origin, total, context.player());
			return;
		}

		for (int i = 0; i < total; i++) {
			double angle = (2.0 * Math.PI * i) / total;
			double sx = origin.getX() + 0.5;
			double sy = origin.getY() + 1.1;
			double sz = origin.getZ() + 0.5;
			Vec3 vel;

			if ("sky_meteor".equals(mode)) {
				sx += (random.nextDouble() - 0.5) * 6.0;
				sz += (random.nextDouble() - 0.5) * 6.0;
				sy += 8.0;
				vel = new Vec3((random.nextDouble() - 0.5) * 0.25, -speed * 0.9, (random.nextDouble() - 0.5) * 0.25);
			} else if ("fountain_geyser".equals(mode)) {
				double spread = 0.25 + random.nextDouble() * 0.35;
				vel = new Vec3(Math.cos(angle) * spread * speed, 0.75 * speed, Math.sin(angle) * spread * speed);
			} else {
				vel = new Vec3(Math.cos(angle) * speed, 0.22 + random.nextDouble() * 0.2, Math.sin(angle) * speed);
			}

			Entity proj = createProjectile(level, kind, sx, sy, sz, vel, context);
			if (proj != null) {
				level.addFreshEntity(proj);
			}
		}
	}

	private static void spawnEvokerFangs(ServerLevel level, BlockPos origin, int total, LivingEntity owner) {
		int rings = Math.min(8, Math.max(3, total / 2));
		for (int i = 0; i < rings; i++) {
			double dist = 1.4 + i * 1.1;
			for (int arm = 0; arm < 4; arm++) {
				double angle = arm * (Math.PI / 2.0);
				double fx = origin.getX() + 0.5 + Math.cos(angle) * dist;
				double fz = origin.getZ() + 0.5 + Math.sin(angle) * dist;
				EvokerFangs fangs = new EvokerFangs(level, fx, origin.getY(), fz, (float) angle, i * 2, owner);
				level.addFreshEntity(fangs);
			}
		}
	}

	private static Entity createProjectile(
			ServerLevel level,
			String kind,
			double x,
			double y,
			double z,
			Vec3 vel,
			ProceduralContext context
	) {
		switch (kind) {
			case "shulker_bullet" -> {
				ShulkerBullet bullet = new ShulkerBullet(EntityTypes.SHULKER_BULLET, level);
				bullet.snapTo(x, y, z, 0.0F, 0.0F);
				bullet.setNoGravity(true);
				bullet.setDeltaMovement(vel.scale(0.45));
				bullet.syncVelocity = true;
				return bullet;
			}
			case "fireball" -> {
				return new SmallFireball(level, x, y, z, vel.scale(0.45));
			}
			case "arrow_fan" -> {
				Arrow arrow = new Arrow(level, x, y, z, new ItemStack(Items.ARROW), null);
				arrow.setDeltaMovement(vel);
				arrow.syncVelocity = true;
				return arrow;
			}
			case "snowball" -> {
				Snowball snowball = new Snowball(level, x, y, z, new ItemStack(Items.SNOWBALL));
				snowball.setDeltaMovement(vel);
				snowball.syncVelocity = true;
				return snowball;
			}
			case "xp_bottle" -> {
				ThrownExperienceBottle xp = new ThrownExperienceBottle(level, x, y, z, new ItemStack(Items.EXPERIENCE_BOTTLE));
				xp.setDeltaMovement(vel);
				xp.syncVelocity = true;
				return xp;
			}
			case "firework" -> {
				ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
				stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(
						FireworkExplosion.Shape.STAR,
						IntList.of(0x66E5FF, 0xFF55EE, 0xFFE055),
						IntList.of(0xFFFFFF),
						true,
						true
				))));
				FireworkRocketEntity fw = new FireworkRocketEntity(level, x, y, z, stack);
				fw.setDeltaMovement(vel.scale(0.35));
				fw.syncVelocity = true;
				return fw;
			}
			default -> {
				WindCharge charge = new WindCharge(level, x, y, z, vel.scale(0.5));
				charge.setDeltaMovement(vel);
				charge.syncVelocity = true;
				return charge;
			}
		}
	}
}
