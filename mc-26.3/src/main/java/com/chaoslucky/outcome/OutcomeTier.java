package com.chaoslucky.outcome;

import net.minecraft.ChatFormatting;

public enum OutcomeTier {
	JACKPOT("Super Nice / Jackpot", ChatFormatting.GREEN),
	CHAOS("Wild / Funny Chaos", ChatFormatting.LIGHT_PURPLE),
	DANGEROUS("Dangerous / High-Risk", ChatFormatting.GOLD),
	DEADLY("Deadly Trap", ChatFormatting.RED);

	private final String displayName;
	private final ChatFormatting color;

	OutcomeTier(String displayName, ChatFormatting color) {
		this.displayName = displayName;
		this.color = color;
	}

	public String displayName() {
		return displayName;
	}

	public ChatFormatting color() {
		return color;
	}
}
