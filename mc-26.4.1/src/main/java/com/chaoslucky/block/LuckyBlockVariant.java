package com.chaoslucky.block;

import com.chaoslucky.outcome.OutcomeTier;

import java.util.EnumMap;
import java.util.Map;

public enum LuckyBlockVariant {
	CHAOS("chaos_lucky_block", Map.of(
		OutcomeTier.JACKPOT, 1.0f,
		OutcomeTier.CHAOS, 1.0f,
		OutcomeTier.DANGEROUS, 1.0f,
		OutcomeTier.DEADLY, 0.9f
	)),
	DEADLY("deadly_lucky_block", Map.of(
		OutcomeTier.JACKPOT, 0.25f,
		OutcomeTier.CHAOS, 0.4f,
		OutcomeTier.DANGEROUS, 1.6f,
		OutcomeTier.DEADLY, 2.4f
	)),
	JACKPOT("jackpot_lucky_block", Map.of(
		OutcomeTier.JACKPOT, 2.8f,
		OutcomeTier.CHAOS, 1.4f,
		OutcomeTier.DANGEROUS, 0.35f,
		OutcomeTier.DEADLY, 0.15f
	));

	private final String id;
	private final EnumMap<OutcomeTier, Float> tierBiases;

	LuckyBlockVariant(String id, Map<OutcomeTier, Float> biases) {
		this.id = id;
		this.tierBiases = new EnumMap<>(biases);
	}

	public String id() {
		return id;
	}

	public float biasFor(OutcomeTier tier) {
		return tierBiases.getOrDefault(tier, 1.0f);
	}
}
