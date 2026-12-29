package com.chaoslucky.client;

import com.chaoslucky.item.GunItem;
import com.chaoslucky.network.ChaosPayloads;
import com.chaoslucky.registry.ModEntities;
import com.chaoslucky.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class ChaosLuckyClient implements ClientModInitializer {
	private static KeyMapping reloadKey;
	private static int clientFireCooldown = 0;
	private static boolean wasUseDown = false;
	private static int airTicks = 0;

	@Override
	public void onInitializeClient() {
		// MC 26.4.1 vanilla client registries (replaces removed EntityRendererRegistry)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.CHAOS_ROCKET, ThrownItemRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.CHAOS_GRENADE, ThrownItemRenderer::new);

		reloadKey = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.chaoslucky.reload", InputConstants.KEY_R, KeyMapping.Category.GAMEPLAY),
			KeyMappingContext.IN_GAME
		);

		ClientPlayNetworking.registerGlobalReceiver(ChaosPayloads.GunFeedbackPayload.ID, (payload, context) -> {
			context.client().execute(() -> {
				var client = context.client();
				var player = client.player;
				var level = client.level;
				if (player == null || level == null) return;

				// Crisp instant recoil kick
				player.setXRot(Math.max(-90.0f, player.getXRot() - payload.recoilPitch()));

				// Subtle local hitmarker ping
				if (payload.hitEntity()) {
					player.playSound(SoundEvents.ARROW_HIT_PLAYER, 0.55f, 1.4f);
				}

				// Lightweight local tracer particles
				DustParticleOptions dust = new DustParticleOptions(payload.colorRgb(), 0.75f);
				double dx = payload.endX() - payload.startX();
				double dy = payload.endY() - payload.startY();
				double dz = payload.endZ() - payload.startZ();
				double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
				int steps = Math.clamp((int) (dist / 2.2), 2, 14);
				for (int i = 1; i <= steps; i++) {
					double t = (double) i / steps;
					level.addParticle(
						dust,
						payload.startX() + dx * t,
						payload.startY() + dy * t,
						payload.startZ() + dz * t,
						0, 0, 0
					);
				}
			});
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			var player = client.player;
			if (player == null || client.level == null) {
				clientFireCooldown = 0;
				wasUseDown = false;
				airTicks = 0;
				return;
			}
			if (clientFireCooldown > 0) clientFireCooldown--;

			// Reload key [R]
			while (reloadKey.consumeClick()) {
				if (player.getMainHandItem().getItem() instanceof GunItem) {
					ClientPlayNetworking.send(new ChaosPayloads.ReloadGunPayload());
				}
			}

			// Snappy gun fire trigger (supports both semi-auto tap and full-auto hold)
			boolean inGame = KeyMappingContext.IN_GAME.isActive(client);
			ItemStack main = player.getMainHandItem();
			boolean useDown = client.options.keyUse.isDown() && inGame;
			if (main.getItem() instanceof GunItem gun) {
				boolean shouldFire = gun.spec().autoFire() ? useDown : (useDown && !wasUseDown);
				if (shouldFire && clientFireCooldown <= 0) {
					ClientPlayNetworking.send(new ChaosPayloads.FireGunPayload(true));
					clientFireCooldown = gun.spec().fireCooldownTicks();
				}
			}
			wasUseDown = useDown;

			// Jetpack boots mid-air thrust when holding Space
			if (player.onGround()) {
				airTicks = 0;
			} else {
				airTicks++;
				if (airTicks >= 4
					&& client.options.keyJump.isDown()
					&& inGame
					&& !player.getAbilities().flying
					&& player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.JUMP_BOOTS)) {
					ClientPlayNetworking.send(new ChaosPayloads.JetpackThrustPayload());
				}
			}
		});
	}
}
