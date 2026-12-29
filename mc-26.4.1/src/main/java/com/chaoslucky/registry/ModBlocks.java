package com.chaoslucky.registry;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.block.LuckyBlock;
import com.chaoslucky.block.LuckyBlockVariant;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
	public static final ResourceKey<Block> CHAOS_LUCKY_BLOCK_KEY = key("chaos_lucky_block");
	public static final ResourceKey<Block> DEADLY_LUCKY_BLOCK_KEY = key("deadly_lucky_block");
	public static final ResourceKey<Block> JACKPOT_LUCKY_BLOCK_KEY = key("jackpot_lucky_block");

	public static final LuckyBlock CHAOS_LUCKY_BLOCK = registerLucky(
		CHAOS_LUCKY_BLOCK_KEY,
		LuckyBlockVariant.CHAOS,
		MapColor.GOLD,
		BlockSoundSets.NETHER_GOLD_ORE,
		9
	);
	public static final LuckyBlock DEADLY_LUCKY_BLOCK = registerLucky(
		DEADLY_LUCKY_BLOCK_KEY,
		LuckyBlockVariant.DEADLY,
		MapColor.CRIMSON_NYLIUM,
		BlockSoundSets.GILDED_BLACKSTONE,
		7
	);
	public static final LuckyBlock JACKPOT_LUCKY_BLOCK = registerLucky(
		JACKPOT_LUCKY_BLOCK_KEY,
		LuckyBlockVariant.JACKPOT,
		MapColor.EMERALD,
		BlockSoundSets.AMETHYST_BLOCK,
		12
	);

	private ModBlocks() {}

	private static ResourceKey<Block> key(String name) {
		return ResourceKey.create(Registries.BLOCK, ChaosLuckyMod.id(name));
	}

	private static LuckyBlock registerLucky(
		ResourceKey<Block> key,
		LuckyBlockVariant variant,
		MapColor mapColor,
		ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> soundSet,
		int light
	) {
		BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
			.setId(key)
			.mapColor(mapColor)
			.strength(0.6f, 6.0f)
			.sound(soundSet)
			.lightLevel(state -> light);
		LuckyBlock block = new LuckyBlock(variant, props);
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	public static void initialize() {}
}
