package com.chaoslucky.registry;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.entity.ChaosGrenadeEntity;
import com.chaoslucky.entity.ChaosRocketEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
	public static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(ChaosLuckyMod.MOD_ID);

	public static final DeferredHolder<EntityType<?>, EntityType<ChaosRocketEntity>> CHAOS_ROCKET =
		ENTITY_TYPES.registerEntityType(
			"chaos_rocket",
			ChaosRocketEntity::new,
			MobCategory.MISC,
			builder -> builder.sized(0.35f, 0.35f).clientTrackingRange(64).updateInterval(2)
		);

	public static final DeferredHolder<EntityType<?>, EntityType<ChaosGrenadeEntity>> CHAOS_GRENADE =
		ENTITY_TYPES.registerEntityType(
			"chaos_grenade",
			ChaosGrenadeEntity::new,
			MobCategory.MISC,
			builder -> builder.sized(0.3f, 0.3f).clientTrackingRange(48).updateInterval(2)
		);

	private ModEntities() {}
}
