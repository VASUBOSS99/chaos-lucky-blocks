package com.chaoslucky.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class LuckyBlock extends Block {
	private final LuckyBlockVariant variant;

	public LuckyBlock(LuckyBlockVariant variant, BlockBehaviour.Properties properties) {
		super(properties);
		this.variant = variant;
	}

	public LuckyBlockVariant variant() {
		return variant;
	}
}
