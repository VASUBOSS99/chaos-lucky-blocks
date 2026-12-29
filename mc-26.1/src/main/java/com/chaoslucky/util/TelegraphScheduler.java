package com.chaoslucky.util;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Main-thread delayed action & trap telegraph scheduler.
 * Gives every deadly trap a dramatic 0.5-1.5s sound + title + particle cue without blocking ticks.
 */
public final class TelegraphScheduler {
	private record ScheduledTask(long runAtTick, UUID ownerUuid, Runnable action) {}

	private static final int MAX_TASKS_PER_LEVEL = 256;
	private static final Map<ResourceKey<Level>, List<ScheduledTask>> TASKS = new ConcurrentHashMap<>();

	private TelegraphScheduler() {}

	public static void schedule(ServerLevel level, int delayTicks, Runnable action) {
		schedule(level, delayTicks, null, action);
	}

	public static void schedule(ServerLevel level, int delayTicks, UUID ownerUuid, Runnable action) {
		List<ScheduledTask> list = TASKS.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
		if (list.size() >= MAX_TASKS_PER_LEVEL) {
			return;
		}
		list.add(new ScheduledTask(level.getGameTime() + Math.max(1, delayTicks), ownerUuid, action));
	}

	public static void telegraphTrap(
		ServerLevel level,
		ServerPlayer player,
		Vec3 center,
		Component title,
		Component subtitle,
		SoundEvent cueSound,
		float pitch,
		ParticleOptions particle,
		int delayTicks,
		Runnable onTrigger
	) {
		ChaosUtil.sendTitle(player, title, subtitle, 3, Math.max(15, delayTicks), 6);
		ChaosUtil.playSound(level, center, cueSound, SoundSource.HOSTILE, 1.3f, pitch);
		level.sendParticles(particle, center.x, center.y + 1.0, center.z, 24, 0.9, 0.9, 0.9, 0.08);
		UUID playerId = player.getUUID();
		schedule(level, delayTicks, playerId, () -> {
			if (player.isRemoved()) return;
			onTrigger.run();
		});
	}

	public static void tickLevel(ServerLevel level) {
		List<ScheduledTask> list = TASKS.get(level.dimension());
		if (list == null || list.isEmpty()) {
			return;
		}
		long gameTime = level.getGameTime();
		List<Runnable> ready = null;
		Iterator<ScheduledTask> it = list.iterator();
		while (it.hasNext()) {
			ScheduledTask task = it.next();
			if (gameTime >= task.runAtTick()) {
				it.remove();
				if (ready == null) ready = new ArrayList<>();
				ready.add(task.action());
			}
		}
		if (ready != null) {
			for (Runnable r : ready) {
				r.run();
			}
		}
	}

	public static void clearLevel(ResourceKey<Level> dim) {
		TASKS.remove(dim);
	}

	public static void clearPlayer(UUID playerId) {
		for (List<ScheduledTask> list : TASKS.values()) {
			list.removeIf(task -> playerId.equals(task.ownerUuid()));
		}
	}

	public static void clearAll() {
		TASKS.clear();
	}
}
