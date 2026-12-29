package com.chaoslucky.progress;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.config.ChaosLuckyConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class LuckyProgressData extends SavedData {
	public static final Codec<LuckyProgressData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("counts", Map.of()).forGetter(d -> d.counts),
		Codec.STRING.listOf().optionalFieldOf("claimed", List.of()).forGetter(d -> new ArrayList<>(d.claimed))
	).apply(instance, LuckyProgressData::new));

	public static final SavedDataType<LuckyProgressData> TYPE = new SavedDataType<>(
		ChaosLuckyMod.id("progress"),
		LuckyProgressData::new,
		CODEC,
		null
	);

	private final Map<String, Integer> counts;
	private final Set<String> claimed;

	public LuckyProgressData() {
		this.counts = new HashMap<>();
		this.claimed = new HashSet<>();
	}

	private LuckyProgressData(Map<String, Integer> counts, List<String> claimed) {
		this.counts = new HashMap<>(counts);
		this.claimed = new HashSet<>(claimed);
	}

	public static LuckyProgressData get(ServerLevel level) {
		ServerLevel overworld = level.getServer().overworld();
		return overworld.getDataStorage().computeIfAbsent(TYPE);
	}

	public int getCount(UUID uuid) {
		return counts.getOrDefault(uuid.toString(), 0);
	}

	public boolean isClaimed(UUID uuid) {
		return claimed.contains(uuid.toString());
	}

	/** Increments player count and returns true if this break hit the finale milestone for the first time. */
	public boolean incrementAndCheckMilestone(ServerPlayer player) {
		String key = player.getUUID().toString();
		int next = counts.getOrDefault(key, 0) + 1;
		counts.put(key, next);
		setDirty();
		int milestone = ChaosLuckyConfig.get().milestoneCount;
		if (next >= milestone && !claimed.contains(key)) {
			claimed.add(key);
			setDirty();
			return true;
		}
		return false;
	}

	public void reset(UUID uuid) {
		String key = uuid.toString();
		counts.remove(key);
		claimed.remove(key);
		setDirty();
	}

	public void setCount(UUID uuid, int count) {
		String key = uuid.toString();
		int clamped = Math.max(0, count);
		counts.put(key, clamped);
		if (clamped < ChaosLuckyConfig.get().milestoneCount) {
			claimed.remove(key);
		}
		setDirty();
	}
}
