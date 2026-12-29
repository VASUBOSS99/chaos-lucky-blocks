package com.chaoslucky.registry;

import com.chaoslucky.ChaosLuckyMod;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
	public static final ResourceKey<CreativeModeTab> CHAOS_TAB_KEY = ResourceKey.create(
		Registries.CREATIVE_MODE_TAB,
		ChaosLuckyMod.id("chaos_lucky_tab")
	);

	public static final CreativeModeTab CHAOS_TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		CHAOS_TAB_KEY,
		FabricCreativeModeTab.builder()
			.icon(() -> new ItemStack(ModItems.CHAOS_LUCKY_BLOCK))
			.title(Component.translatable("itemGroup.chaoslucky.chaos_lucky_tab"))
			.displayItems((params, output) -> {
				for (Item item : ModItems.getTabItems()) {
					output.accept(item);
				}
			})
			.build()
	);

	private ModCreativeTabs() {}

	public static void initialize() {}
}
