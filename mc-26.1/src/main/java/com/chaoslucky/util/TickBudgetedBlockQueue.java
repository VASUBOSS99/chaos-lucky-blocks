package com.chaoslucky.util;

import com.chaoslucky.config.ChaosLuckyConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Main-thread tick-budgeted block mutation queue.
 * Prevents frame/TPS freezes during large traps, bunkers, pits, cages, and temporary frost.
 * Never touches worlds from background threads, skips unloaded chunks, and protects bedrock/portals.
 */
public final class TickBudgetedBlockQueue {
	public record BlockEdit(BlockPos pos, BlockState state, int flags, int restoreAfterTicks, boolean onlyReplaceAirOrSoft, Runnable afterPlace) {}
	private record TimedRestore(BlockPos pos, BlockState previousState, long restoreAtTick) {}

	private static final int MAX_PENDING_PER_LEVEL = 16000;
	private static final Map<ResourceKey<Level>, Deque<BlockEdit>> PENDING = new ConcurrentHashMap<>();
	private static final Map<ResourceKey<Level>, List<TimedRestore>> RESTORES = new ConcurrentHashMap<>();

	private TickBudgetedBlockQueue() {}

	public static void enqueue(ServerLevel level, BlockPos pos, BlockState state) {
		enqueue(level, pos, state, Block.UPDATE_CLIENTS, 0, false, null);
	}

	public static void enqueue(ServerLevel level, BlockPos pos, BlockState state, int flags) {
		enqueue(level, pos, state, flags, 0, false, null);
	}

	public static void enqueueTemporary(ServerLevel level, BlockPos pos, BlockState state, int restoreAfterTicks, boolean onlyReplaceSoft) {
		enqueue(level, pos, state, Block.UPDATE_CLIENTS, Math.max(20, restoreAfterTicks), onlyReplaceSoft, null);
	}

	public static void enqueue(ServerLevel level, BlockPos pos, BlockState state, int flags, int restoreAfterTicks, boolean onlyReplaceAirOrSoft, Runnable afterPlace) {
		Deque<BlockEdit> queue = PENDING.computeIfAbsent(level.dimension(), k -> new ArrayDeque<>());
		if (queue.size() >= MAX_PENDING_PER_LEVEL) {
			return;
		}
		queue.addLast(new BlockEdit(pos.immutable(), state, flags, restoreAfterTicks, onlyReplaceAirOrSoft, afterPlace));
	}

	public static void tickLevel(ServerLevel level) {
		ResourceKey<Level> dim = level.dimension();
		long gameTime = level.getGameTime();
		int budget = ChaosLuckyConfig.get().maxBlockEditsPerTick;
		int applied = 0;

		List<TimedRestore> restores = RESTORES.get(dim);
		if (restores != null && !restores.isEmpty()) {
			Iterator<TimedRestore> it = restores.iterator();
			while (it.hasNext() && applied < budget) {
				TimedRestore restore = it.next();
				if (gameTime < restore.restoreAtTick()) {
					continue;
				}
				it.remove();
				if (!level.isLoaded(restore.pos())) {
					continue;
				}
				BlockState current = level.getBlockState(restore.pos());
				if (isProtectedBlock(current)) {
					continue;
				}
				level.setBlock(restore.pos(), restore.previousState(), Block.UPDATE_CLIENTS);
				applied++;
			}
		}

		Deque<BlockEdit> queue = PENDING.get(dim);
		if (queue == null || queue.isEmpty()) {
			return;
		}

		while (applied < budget && !queue.isEmpty()) {
			BlockEdit edit = queue.pollFirst();
			BlockPos pos = edit.pos();
			if (!level.isLoaded(pos) || pos.getY() < level.getMinY() + 1 || pos.getY() >= level.getMaxY()) {
				continue;
			}
			BlockState existing = level.getBlockState(pos);
			if (isProtectedBlock(existing)) {
				continue;
			}
			if (edit.onlyReplaceAirOrSoft() && !existing.isAir() && !existing.canBeReplaced()) {
				continue;
			}
			if (edit.restoreAfterTicks() > 0) {
				RESTORES.computeIfAbsent(dim, k -> new ArrayList<>())
					.add(new TimedRestore(pos, existing, gameTime + edit.restoreAfterTicks()));
			}
			level.setBlock(pos, edit.state(), edit.flags());
			if (edit.afterPlace() != null) {
				edit.afterPlace().run();
			}
			applied++;
		}
	}

	public static boolean isProtectedBlock(BlockState state) {
		return state.is(Blocks.BEDROCK)
			|| state.is(Blocks.END_PORTAL)
			|| state.is(Blocks.END_PORTAL_FRAME)
			|| state.is(Blocks.NETHER_PORTAL)
			|| state.is(Blocks.COMMAND_BLOCK)
			|| state.is(Blocks.CHAIN_COMMAND_BLOCK)
			|| state.is(Blocks.REPEATING_COMMAND_BLOCK)
			|| state.is(Blocks.BARRIER);
	}

	public static void clearLevel(ResourceKey<Level> dim) {
		PENDING.remove(dim);
		RESTORES.remove(dim);
	}

	public static void clearAll(MinecraftServer server) {
		PENDING.clear();
		RESTORES.clear();
	}
}
