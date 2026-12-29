package com.chaoslucky.item;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;

public record GunSpec(
	String id,
	String ammoName,
	Supplier<Item> ammoItem,
	float damage,
	double range,
	int fireCooldownTicks,
	int pellets,
	float spread,
	int magSize,
	int reloadTicks,
	float knockback,
	float recoilPitch,
	int tracerColorRgb,
	boolean autoFire,
	boolean piercing,
	boolean freezeEffect,
	boolean rocketProjectile,
	boolean energyRecharge
) {}
