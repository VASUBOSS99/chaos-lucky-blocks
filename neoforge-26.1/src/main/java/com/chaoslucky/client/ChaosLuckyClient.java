package com.chaoslucky.client;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.item.GunItem;
import com.chaoslucky.network.ChaosPayloads;
import com.chaoslucky.registry.ModEntities;
import com.chaoslucky.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ChaosLuckyMod.MOD_ID, dist = Dist.CLIENT)
public class ChaosLuckyClient {
	private static KeyMapping reloadKey;
	private static int clientFireCooldown = 0;
	private static boolean wasUseDown = false;
	private static int airTicks = 0;

	public ChaosLuckyClient(IEventBus modEventBus) {
		modEventBus.addListener(this::registerRenderers);
		modEventBus.addListener(this::registerKeyMappings);
		modEventBus.addListener(this::registerClientPayloads);
		NeoForge.EVENT_BUS.addListener(this::onClientTick);
	}

	private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(ModEntities.CHAOS_ROCKET.get(), ThrownItemRenderer::new);
		event.registerEntityRenderer(ModEntities.CHAOS_GRENADE.get(), ThrownItemRenderer::new);
	}

	private void registerKeyMappings(RegisterKeyMappingsEvent event) {
		reloadKey = new KeyMapping("key.chaoslucky.reload", InputConstants.KEY_R, KeyMapping.Category.GAMEPLAY);
		event.register(reloadKey);
	}

	private void registerClientPayloads(RegisterClientPayloadHandlersEvent event) {
		event.register(ChaosPayloads.GunFeedbackPayload.ID, (payload, context) -> {
			var client = Minecraft.getInstance();
			var player = client.player;
			var level = client.level;
			if (player == null || level == null) return;

			player.setXRot(Math.max(-90.0f, player.getXRot() - payload.recoilPitch()));
			if (payload.hitEntity()) {
				player.playSound(SoundEvents.ARROW_HIT_PLAYER, 0.55f, 1.4f);
			}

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
	}

	private void onClientTick(ClientTickEvent.Post event) {
		var client = Minecraft.getInstance();
		var player = client.player;
		if (player == null || client.level == null) {
			clientFireCooldown = 0;
			wasUseDown = false;
			airTicks = 0;
			return;
		}
		if (clientFireCooldown > 0) clientFireCooldown--;

		while (reloadKey != null && reloadKey.consumeClick()) {
			if (player.getMainHandItem().getItem() instanceof GunItem) {
				ClientPacketDistributor.sendToServer(new ChaosPayloads.ReloadGunPayload());
			}
		}

		boolean inGame = client.screen == null;
		ItemStack main = player.getMainHandItem();
		boolean useDown = client.options.keyUse.isDown() && inGame;
		if (main.getItem() instanceof GunItem gun) {
			boolean shouldFire = gun.spec().autoFire() ? useDown : (useDown && !wasUseDown);
			if (shouldFire && clientFireCooldown <= 0) {
				ClientPacketDistributor.sendToServer(new ChaosPayloads.FireGunPayload(true));
				clientFireCooldown = gun.spec().fireCooldownTicks();
			}
		}
		wasUseDown = useDown;

		if (player.onGround()) {
			airTicks = 0;
		} else {
			airTicks++;
			if (airTicks >= 4
				&& client.options.keyJump.isDown()
				&& inGame
				&& !player.getAbilities().flying
				&& player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.JUMP_BOOTS.get())) {
				ClientPacketDistributor.sendToServer(new ChaosPayloads.JetpackThrustPayload());
			}
		}
	}
}
