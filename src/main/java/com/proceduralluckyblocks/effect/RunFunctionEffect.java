package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.phys.Vec3;

public record RunFunctionEffect(
		Identifier function,
		boolean tag,
		ProceduralAnchor anchor,
		BlockPos offset
) implements ProceduralEffect {
	public static final MapCodec<RunFunctionEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("function").forGetter(RunFunctionEffect::function),
			Codec.BOOL.optionalFieldOf("tag", false).forGetter(RunFunctionEffect::tag),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(RunFunctionEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(RunFunctionEffect::offset)
	).apply(instance, RunFunctionEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.RUN_FUNCTION;
	}

	@Override
	public void execute(ProceduralContext context) {
		MinecraftServer server = context.level().getServer();
		ServerFunctionManager functions = server.getFunctions();
		BlockPos origin = anchor.resolve(context, offset);

		CommandSourceStack source = server.createCommandSourceStack()
				.withSuppressedOutput()
				.withPermission(LevelBasedPermissionSet.GAMEMASTER)
				.withLevel(context.level())
				.withPosition(Vec3.atCenterOf(origin));
		if (context.player() != null) {
			source = source.withEntity(context.player());
		}

		if (tag) {
			for (CommandFunction<CommandSourceStack> entry : functions.getTag(function)) {
				functions.execute(entry, source);
			}
			return;
		}

		CommandSourceStack finalSource = source;
		functions.get(function).ifPresent(fn -> functions.execute(fn, finalSource));
	}
}
