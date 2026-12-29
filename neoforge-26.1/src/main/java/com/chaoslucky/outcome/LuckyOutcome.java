package com.chaoslucky.outcome;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public record LuckyOutcome(
	String id,
	String displayName,
	OutcomeTier tier,
	int defaultWeight,
	Action action
) {
	@FunctionalInterface
	public interface Action {
		void execute(ServerLevel level, ServerPlayer player, BlockPos pos);
	}
}
