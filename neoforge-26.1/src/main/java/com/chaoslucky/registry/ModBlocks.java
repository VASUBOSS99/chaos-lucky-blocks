package com.chaoslucky.registry;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.block.LuckyBlock;
import com.chaoslucky.block.LuckyBlockVariant;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ChaosLuckyMod.MOD_ID);

	public static final DeferredBlock<LuckyBlock> CHAOS_LUCKY_BLOCK = registerLucky(
		LuckyBlockVariant.CHAOS, MapColor.GOLD, SoundType.NETHER_GOLD_ORE, 9
	);
	public static final DeferredBlock<LuckyBlock> DEADLY_LUCKY_BLOCK = registerLucky(
		LuckyBlockVariant.DEADLY, MapColor.CRIMSON_NYLIUM, SoundType.GILDED_BLACKSTONE, 7
	);
	public static final DeferredBlock<LuckyBlock> JACKPOT_LUCKY_BLOCK = registerLucky(
		LuckyBlockVariant.JACKPOT, MapColor.EMERALD, SoundType.AMETHYST, 12
	);

	private ModBlocks() {}

	private static DeferredBlock<LuckyBlock> registerLucky(
		LuckyBlockVariant variant,
		MapColor mapColor,
		SoundType soundType,
		int light
	) {
		return BLOCKS.registerBlock(
			variant.id(),
			props -> new LuckyBlock(variant, props),
			() -> BlockBehaviour.Properties.of()
				.mapColor(mapColor)
				.strength(0.6f, 6.0f)
				.sound(soundType)
				.lightLevel(state -> light)
		);
	}
}
