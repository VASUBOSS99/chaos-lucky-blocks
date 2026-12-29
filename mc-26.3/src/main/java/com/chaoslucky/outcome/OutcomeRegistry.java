package com.chaoslucky.outcome;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.block.LuckyBlockVariant;
import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.util.ChaosUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

public final class OutcomeRegistry {
	private static final Map<String, LuckyOutcome> OUTCOMES = new LinkedHashMap<>();
	private static final Random RANDOM = new Random();

	private OutcomeRegistry() {}

	public static void register(LuckyOutcome outcome) {
		if (OUTCOMES.containsKey(outcome.id())) {
			ChaosLuckyMod.LOGGER.warn("Overwriting duplicate lucky outcome id: {}", outcome.id());
		}
		OUTCOMES.put(outcome.id(), outcome);
	}

	public static void finalizeConfigDefaults() {
		Map<String, Integer> defaults = new LinkedHashMap<>();
		for (LuckyOutcome outcome : OUTCOMES.values()) {
			defaults.put(outcome.id(), outcome.defaultWeight());
		}
		ChaosLuckyConfig.get().syncOutcomeDefaults(defaults);
	}

	public static Optional<LuckyOutcome> get(String id) {
		return Optional.ofNullable(OUTCOMES.get(id));
	}

	public static Collection<LuckyOutcome> all() {
		return Collections.unmodifiableCollection(OUTCOMES.values());
	}

	public static List<String> allIds() {
		return new ArrayList<>(OUTCOMES.keySet());
	}

	public static LuckyOutcome roll(LuckyBlockVariant variant) {
		ChaosLuckyConfig cfg = ChaosLuckyConfig.get();
		double totalWeight = 0.0;
		List<LuckyOutcome> candidates = new ArrayList<>(OUTCOMES.size());
		List<Double> weights = new ArrayList<>(OUTCOMES.size());

		for (LuckyOutcome outcome : OUTCOMES.values()) {
			double w = cfg.getWeight(outcome.id(), outcome.defaultWeight())
				* cfg.getTierMultiplier(outcome.tier())
				* variant.biasFor(outcome.tier());
			if (w > 0.0) {
				candidates.add(outcome);
				weights.add(w);
				totalWeight += w;
			}
		}
		if (candidates.isEmpty() || totalWeight <= 0.0) {
			return OUTCOMES.values().iterator().next();
		}
		double roll = RANDOM.nextDouble() * totalWeight;
		double cursor = 0.0;
		for (int i = 0; i < candidates.size(); i++) {
			cursor += weights.get(i);
			if (roll <= cursor) {
				return candidates.get(i);
			}
		}
		return candidates.getLast();
	}

	public static void trigger(LuckyOutcome outcome, ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		level.sendParticles(ParticleTypes.ENCHANT, center.x, center.y, center.z, 18, 0.45, 0.45, 0.45, 0.25);
		ChaosUtil.playSound(level, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.15f);
		try {
			outcome.action().execute(level, player, pos);
		} catch (Exception e) {
			ChaosLuckyMod.LOGGER.error("Error executing lucky outcome '{}':", outcome.id(), e);
			player.sendSystemMessage(Component.literal("[Chaos Lucky] Outcome error: " + outcome.id()).withStyle(outcome.tier().color()));
		}
	}

	public static int size() {
		return OUTCOMES.size();
	}
}
