package com.chaoslucky.registry;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.entity.ChaosGrenadeEntity;
import com.chaoslucky.entity.ChaosRocketEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	public static final ResourceKey<EntityType<?>> CHAOS_ROCKET_KEY = key("chaos_rocket");
	public static final ResourceKey<EntityType<?>> CHAOS_GRENADE_KEY = key("chaos_grenade");

	public static final EntityType<ChaosRocketEntity> CHAOS_ROCKET = register(
		CHAOS_ROCKET_KEY,
		EntityType.Builder.<ChaosRocketEntity>of(ChaosRocketEntity::new, MobCategory.MISC)
			.sized(0.35f, 0.35f)
			.clientTrackingRange(64)
			.updateInterval(2)
	);

	public static final EntityType<ChaosGrenadeEntity> CHAOS_GRENADE = register(
		CHAOS_GRENADE_KEY,
		EntityType.Builder.<ChaosGrenadeEntity>of(ChaosGrenadeEntity::new, MobCategory.MISC)
			.sized(0.3f, 0.3f)
			.clientTrackingRange(48)
			.updateInterval(2)
	);

	private ModEntities() {}

	private static ResourceKey<EntityType<?>> key(String name) {
		return ResourceKey.create(Registries.ENTITY_TYPE, ChaosLuckyMod.id(name));
	}

	private static <T extends Entity> EntityType<T> register(ResourceKey<EntityType<?>> key, EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void initialize() {}
}
