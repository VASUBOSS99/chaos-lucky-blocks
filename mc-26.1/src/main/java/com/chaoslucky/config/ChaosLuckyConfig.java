package com.chaoslucky.config;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.outcome.OutcomeTier;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class ChaosLuckyConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("chaoslucky.json");

	private static ChaosLuckyConfig INSTANCE = new ChaosLuckyConfig();

	public int maxBlockEditsPerTick = 160;
	public int milestoneCount = 25;
	/** "boss" spawns the Avatar of Chaos (guaranteed Blade of Chaos drop), "beam" delivers sword immediately, "both" spawns boss + bonus loot beam. */
	public String finaleMode = "boss";
	public boolean rpgBlockDamage = true;
	public boolean meteorBlockDamage = false;
	public boolean tntBlockDamage = true;
	public int maxMobsPerOutcome = 10;
	public int maxDropsPerOutcome = 16;
	public int temporaryBlockTtlTicks = 240;
	public int projectileTtlTicks = 160;
	public Map<String, Float> tierMultipliers = defaultTierMultipliers();
	public Map<String, Integer> outcomeWeights = new LinkedHashMap<>();
	public Set<String> disabledOutcomes = new LinkedHashSet<>();

	private static Map<String, Float> defaultTierMultipliers() {
		Map<String, Float> map = new LinkedHashMap<>();
		for (OutcomeTier tier : OutcomeTier.values()) {
			map.put(tier.name(), 1.0f);
		}
		return map;
	}

	public static ChaosLuckyConfig get() {
		return INSTANCE;
	}

	public static void load() {
		if (Files.exists(CONFIG_PATH)) {
			try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
				ChaosLuckyConfig loaded = GSON.fromJson(reader, ChaosLuckyConfig.class);
				if (loaded != null) {
					loaded.sanitize();
					INSTANCE = loaded;
					return;
				}
			} catch (Exception e) {
				ChaosLuckyMod.LOGGER.warn("Failed to read config/chaoslucky.json, recreating defaults: {}", e.getMessage());
			}
		}
		INSTANCE = new ChaosLuckyConfig();
		save();
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(INSTANCE, writer);
			}
		} catch (IOException e) {
			ChaosLuckyMod.LOGGER.error("Failed to save config/chaoslucky.json: {}", e.getMessage());
		}
	}

	public void syncOutcomeDefaults(Map<String, Integer> defaults) {
		boolean changed = false;
		if (outcomeWeights == null) {
			outcomeWeights = new LinkedHashMap<>();
			changed = true;
		}
		for (var entry : defaults.entrySet()) {
			if (!outcomeWeights.containsKey(entry.getKey())) {
				outcomeWeights.put(entry.getKey(), entry.getValue());
				changed = true;
			}
		}
		if (changed) {
			save();
		}
	}

	public void sanitize() {
		maxBlockEditsPerTick = Math.clamp(maxBlockEditsPerTick, 16, 1024);
		milestoneCount = Math.clamp(milestoneCount, 1, 10000);
		if (finaleMode == null || (!finaleMode.equals("boss") && !finaleMode.equals("beam") && !finaleMode.equals("both"))) {
			finaleMode = "boss";
		}
		maxMobsPerOutcome = Math.clamp(maxMobsPerOutcome, 1, 40);
		maxDropsPerOutcome = Math.clamp(maxDropsPerOutcome, 1, 64);
		temporaryBlockTtlTicks = Math.clamp(temporaryBlockTtlTicks, 40, 2400);
		projectileTtlTicks = Math.clamp(projectileTtlTicks, 20, 600);
		if (tierMultipliers == null) {
			tierMultipliers = defaultTierMultipliers();
		}
		if (outcomeWeights == null) {
			outcomeWeights = new LinkedHashMap<>();
		}
		if (disabledOutcomes == null) {
			disabledOutcomes = new LinkedHashSet<>();
		}
	}

	public float getTierMultiplier(OutcomeTier tier) {
		if (tierMultipliers == null) return 1.0f;
		return Math.max(0.0f, tierMultipliers.getOrDefault(tier.name(), 1.0f));
	}

	public int getWeight(String outcomeId, int fallback) {
		if (disabledOutcomes != null && disabledOutcomes.contains(outcomeId)) {
			return 0;
		}
		return Math.max(0, outcomeWeights.getOrDefault(outcomeId, fallback));
	}

	public EnumMap<OutcomeTier, Float> snapshotTierMultipliers() {
		EnumMap<OutcomeTier, Float> map = new EnumMap<>(OutcomeTier.class);
		for (OutcomeTier t : OutcomeTier.values()) {
			map.put(t, getTierMultiplier(t));
		}
		return map;
	}
}
