package com.chaoslucky.network;

import com.chaoslucky.ChaosLuckyMod;
import com.chaoslucky.item.GunItem;
import com.chaoslucky.item.GunStateManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ChaosPayloads {
	private ChaosPayloads() {}

	public record FireGunPayload(boolean mainHand) implements CustomPacketPayload {
		public static final Type<FireGunPayload> ID = new Type<>(ChaosLuckyMod.id("fire_gun"));
		public static final StreamCodec<RegistryFriendlyByteBuf, FireGunPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, FireGunPayload::mainHand,
			FireGunPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record ReloadGunPayload() implements CustomPacketPayload {
		public static final Type<ReloadGunPayload> ID = new Type<>(ChaosLuckyMod.id("reload_gun"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ReloadGunPayload> CODEC = StreamCodec.unit(new ReloadGunPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record JetpackThrustPayload() implements CustomPacketPayload {
		public static final Type<JetpackThrustPayload> ID = new Type<>(ChaosLuckyMod.id("jetpack_thrust"));
		public static final StreamCodec<RegistryFriendlyByteBuf, JetpackThrustPayload> CODEC = StreamCodec.unit(new JetpackThrustPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record GunFeedbackPayload(
		double startX, double startY, double startZ,
		double endX, double endY, double endZ,
		int colorRgb,
		float recoilPitch,
		boolean hitEntity
	) implements CustomPacketPayload {
		public static final Type<GunFeedbackPayload> ID = new Type<>(ChaosLuckyMod.id("gun_feedback"));
		public static final StreamCodec<RegistryFriendlyByteBuf, GunFeedbackPayload> CODEC = new StreamCodec<>() {
			@Override
			public GunFeedbackPayload decode(RegistryFriendlyByteBuf buf) {
				return new GunFeedbackPayload(
					buf.readDouble(), buf.readDouble(), buf.readDouble(),
					buf.readDouble(), buf.readDouble(), buf.readDouble(),
					buf.readInt(), buf.readFloat(), buf.readBoolean()
				);
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, GunFeedbackPayload payload) {
				buf.writeDouble(payload.startX);
				buf.writeDouble(payload.startY);
				buf.writeDouble(payload.startZ);
				buf.writeDouble(payload.endX);
				buf.writeDouble(payload.endY);
				buf.writeDouble(payload.endZ);
				buf.writeInt(payload.colorRgb);
				buf.writeFloat(payload.recoilPitch);
				buf.writeBoolean(payload.hitEntity);
			}
		};

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1");

		registrar.playToServer(FireGunPayload.ID, FireGunPayload.CODEC, (payload, context) -> {
			if (context.player() instanceof ServerPlayer sp) {
				InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
				ItemStack stack = sp.getItemInHand(hand);
				if (stack.getItem() instanceof GunItem gun) {
					gun.fireAuthoritative(sp, stack);
				}
			}
		});

		registrar.playToServer(ReloadGunPayload.ID, ReloadGunPayload.CODEC, (payload, context) -> {
			if (context.player() instanceof ServerPlayer sp) {
				ItemStack stack = sp.getMainHandItem();
				if (stack.getItem() instanceof GunItem gun) {
					GunStateManager.startReload(sp, stack, gun);
				}
			}
		});

		registrar.playToServer(JetpackThrustPayload.ID, JetpackThrustPayload.CODEC, (payload, context) -> {
			if (context.player() instanceof ServerPlayer sp) {
				GunStateManager.handleJetpackThrust(sp);
			}
		});

		// Client handler is registered separately on Dist.CLIENT via RegisterClientPayloadHandlersEvent
		registrar.playToClient(GunFeedbackPayload.ID, GunFeedbackPayload.CODEC);
	}
}
