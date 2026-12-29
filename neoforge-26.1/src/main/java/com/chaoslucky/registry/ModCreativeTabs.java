package com.chaoslucky.registry;

import com.chaoslucky.ChaosLuckyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
	public static final DeferredRegister<CreativeModeTab> TABS =
		DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChaosLuckyMod.MOD_ID);

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CHAOS_TAB = TABS.register(
		"chaos_lucky_tab",
		() -> CreativeModeTab.builder()
			.icon(() -> new ItemStack(ModItems.CHAOS_LUCKY_BLOCK.get()))
			.title(Component.translatable("itemGroup.chaoslucky.chaos_lucky_tab"))
			.displayItems((params, output) -> {
				for (DeferredItem<? extends Item> item : ModItems.getTabItems()) {
					output.accept(item.get());
				}
			})
			.build()
	);

	private ModCreativeTabs() {}
}
