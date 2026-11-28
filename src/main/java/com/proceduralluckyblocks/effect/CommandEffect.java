package com.proceduralluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.phys.Vec3;

public record CommandEffect(
		String command,
		ProceduralAnchor anchor,
		BlockPos offset,
		boolean silent
) implements ProceduralEffect {
	public static final MapCodec<CommandEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.fieldOf("command").forGetter(CommandEffect::command),
			ProceduralAnchor.CODEC.optionalFieldOf("anchor", ProceduralAnchor.BLOCK).forGetter(CommandEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(CommandEffect::offset),
			Codec.BOOL.optionalFieldOf("silent", true).forGetter(CommandEffect::silent)
	).apply(instance, CommandEffect::new));

	@Override
	public MapCodec<? extends ProceduralEffect> codec() {
		return ModProceduralEffects.COMMAND;
	}

	@Override
	public void execute(ProceduralContext context) {
		MinecraftServer server = context.level().getServer();
		BlockPos target = anchor.resolve(context, offset);
		CommandSourceStack source = server.createCommandSourceStack()
				.withLevel(context.level())
				.withPosition(Vec3.atCenterOf(target))
				.withPermission(LevelBasedPermissionSet.GAMEMASTER);
		if (context.player() != null) {
			source = source.withEntity(context.player());
		}
		if (silent) {
			source = source.withSuppressedOutput();
		}
		server.getCommands().performPrefixedCommand(source, command);
	}
}
