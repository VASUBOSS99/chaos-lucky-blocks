package com.chaoslucky.registry;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.item.BladeOfChaosItem;
import com.chaoslucky.item.BonusPvpSwordItem;
import com.chaoslucky.item.CombatStimItem;
import com.chaoslucky.item.GrappleHookItem;
import com.chaoslucky.item.GrenadeItem;
import com.chaoslucky.item.GrenadeType;
import com.chaoslucky.item.GunItem;
import com.chaoslucky.item.GunSpec;
import com.chaoslucky.item.KnockbackCannonItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public final class ModItems {
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ChaosLuckyMod.MOD_ID);
	private static final List<DeferredItem<? extends Item>> TAB_ITEMS = new ArrayList<>();

	public static final ResourceKey<EquipmentAsset> JUMP_BOOTS_ASSET =
		ResourceKey.create(EquipmentAssets.ROOT_ID, ChaosLuckyMod.id("jump_boots"));

	public static final ArmorMaterial JUMP_BOOTS_MATERIAL = new ArmorMaterial(
		35,
		Map.of(
			ArmorType.HELMET, 2,
			ArmorType.CHESTPLATE, 6,
			ArmorType.LEGGINGS, 5,
			ArmorType.BOOTS, 3
		),
		18,
		SoundEvents.ARMOR_EQUIP_IRON,
		2.0f,
		0.05f,
		ItemTags.REPAIRS_IRON_ARMOR,
		JUMP_BOOTS_ASSET
	);

	// Lucky Blocks
	public static final DeferredItem<BlockItem> CHAOS_LUCKY_BLOCK = registerBlockItem("chaos_lucky_block", ModBlocks.CHAOS_LUCKY_BLOCK, Rarity.RARE);
	public static final DeferredItem<BlockItem> DEADLY_LUCKY_BLOCK = registerBlockItem("deadly_lucky_block", ModBlocks.DEADLY_LUCKY_BLOCK, Rarity.EPIC);
	public static final DeferredItem<BlockItem> JACKPOT_LUCKY_BLOCK = registerBlockItem("jackpot_lucky_block", ModBlocks.JACKPOT_LUCKY_BLOCK, Rarity.EPIC);

	// Ammo
	public static final DeferredItem<Item> LIGHT_AMMO = register("light_ammo", Item::new, () -> new Item.Properties().stacksTo(64).rarity(Rarity.COMMON));
	public static final DeferredItem<Item> SHOTGUN_SHELL = register("shotgun_shell", Item::new, () -> new Item.Properties().stacksTo(64).rarity(Rarity.COMMON));
	public static final DeferredItem<Item> ROCKET_AMMO = register("rocket_ammo", Item::new, () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
	public static final DeferredItem<Item> ENERGY_CELL = register("energy_cell", Item::new, () -> new Item.Properties().stacksTo(32).rarity(Rarity.RARE));

	// Guns
	public static final DeferredItem<GunItem> LUCKY_PISTOL = registerGun(new GunSpec(
		"lucky_pistol", "Light Ammo", ModItems.LIGHT_AMMO::get,
		7.5f, 48.0, 6, 1, 0.012f, 12, 22, 0.25f, 1.8f, 0xFFCC33,
		false, false, false, false, false
	), Rarity.UNCOMMON);

	public static final DeferredItem<GunItem> SCATTER_SHOTGUN = registerGun(new GunSpec(
		"scatter_shotgun", "Shotgun Shells", ModItems.SHOTGUN_SHELL::get,
		4.2f, 22.0, 16, 6, 0.088f, 6, 34, 1.05f, 4.4f, 0xFF8833,
		false, false, false, false, false
	), Rarity.RARE);

	public static final DeferredItem<GunItem> CHAOS_SMG = registerGun(new GunSpec(
		"chaos_smg", "Light Ammo", ModItems.LIGHT_AMMO::get,
		4.3f, 38.0, 2, 1, 0.044f, 30, 28, 0.16f, 0.85f, 0xCC44FF,
		true, false, false, false, false
	), Rarity.RARE);

	public static final DeferredItem<GunItem> RPG_LAUNCHER = registerGun(new GunSpec(
		"rpg_launcher", "Rockets", ModItems.ROCKET_AMMO::get,
		18.0f, 64.0, 28, 1, 0.0f, 2, 40, 1.5f, 5.5f, 0xFF3322,
		false, false, false, true, false
	), Rarity.EPIC);

	public static final DeferredItem<GunItem> PLASMA_RIFLE = registerGun(new GunSpec(
		"plasma_rifle", "Energy Cell", ModItems.ENERGY_CELL::get,
		11.5f, 64.0, 12, 1, 0.006f, 8, 30, 0.55f, 2.2f, 0x00EEFF,
		false, true, false, false, true
	), Rarity.EPIC);

	public static final DeferredItem<GunItem> FREEZE_RAY = registerGun(new GunSpec(
		"freeze_ray", "Energy Cell", ModItems.ENERGY_CELL::get,
		2.6f, 34.0, 3, 1, 0.025f, 40, 20, 0.12f, 0.4f, 0x77EEFF,
		true, false, true, false, true
	), Rarity.RARE);

	// Gadgets
	public static final DeferredItem<Item> GRAPPLE_HOOK = register("grapple_hook", GrappleHookItem::new,
		() -> new Item.Properties().stacksTo(1).component(DataComponents.UNBREAKABLE, Unit.INSTANCE).rarity(Rarity.RARE));
	public static final DeferredItem<Item> CLUSTER_GRENADE = register("cluster_grenade", props -> new GrenadeItem(GrenadeType.CLUSTER, props),
		() -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
	public static final DeferredItem<Item> VORTEX_GRENADE = register("vortex_grenade", props -> new GrenadeItem(GrenadeType.VORTEX, props),
		() -> new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
	public static final DeferredItem<Item> FREEZE_GRENADE = register("freeze_grenade", props -> new GrenadeItem(GrenadeType.FREEZE, props),
		() -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
	public static final DeferredItem<Item> BOUNCE_GRENADE = register("bounce_grenade", props -> new GrenadeItem(GrenadeType.BOUNCE, props),
		() -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
	public static final DeferredItem<Item> KNOCKBACK_CANNON = register("knockback_cannon", KnockbackCannonItem::new,
		() -> new Item.Properties().stacksTo(1).component(DataComponents.UNBREAKABLE, Unit.INSTANCE).rarity(Rarity.RARE));
	public static final DeferredItem<Item> JUMP_BOOTS = register("jump_boots", Item::new,
		() -> new Item.Properties().humanoidArmor(JUMP_BOOTS_MATERIAL, ArmorType.BOOTS)
			.component(DataComponents.UNBREAKABLE, Unit.INSTANCE).rarity(Rarity.EPIC));
	public static final DeferredItem<Item> CHAOS_TOTEM = register("chaos_totem", Item::new,
		() -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
	public static final DeferredItem<Item> COMBAT_STIM = register("combat_stim", CombatStimItem::new,
		() -> new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

	// Swords
	public static final DeferredItem<Item> BLADE_OF_CHAOS = register("blade_of_chaos", BladeOfChaosItem::new,
		() -> new Item.Properties().sword(ToolMaterial.NETHERITE, 6.0f, -2.0f)
			.fireResistant()
			.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
			.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
			.rarity(Rarity.EPIC));
	public static final DeferredItem<Item> FROSTFANG_KATANA = register("frostfang_katana", props -> new BonusPvpSwordItem(BonusPvpSwordItem.Kind.FROSTFANG, props),
		() -> new Item.Properties().sword(ToolMaterial.DIAMOND, 5.0f, -1.8f)
			.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
			.rarity(Rarity.EPIC));
	public static final DeferredItem<Item> THUNDER_EDGE = register("thunder_edge", props -> new BonusPvpSwordItem(BonusPvpSwordItem.Kind.THUNDER, props),
		() -> new Item.Properties().sword(ToolMaterial.DIAMOND, 6.0f, -2.1f)
			.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
			.rarity(Rarity.EPIC));

	private ModItems() {}

	private static <T extends Item> DeferredItem<T> register(String name, Function<Item.Properties, T> factory, Supplier<Item.Properties> props) {
		DeferredItem<T> item = ITEMS.registerItem(name, factory, props);
		TAB_ITEMS.add(item);
		return item;
	}

	private static DeferredItem<GunItem> registerGun(GunSpec spec, Rarity rarity) {
		return register(spec.id(), props -> new GunItem(spec, props),
			() -> new Item.Properties().stacksTo(1).component(DataComponents.UNBREAKABLE, Unit.INSTANCE).rarity(rarity));
	}

	private static DeferredItem<BlockItem> registerBlockItem(String name, DeferredBlock<?> block, Rarity rarity) {
		DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(name, block, () -> new Item.Properties().rarity(rarity));
		TAB_ITEMS.add(item);
		return item;
	}

	public static List<DeferredItem<? extends Item>> getTabItems() {
		return Collections.unmodifiableList(TAB_ITEMS);
	}
}
