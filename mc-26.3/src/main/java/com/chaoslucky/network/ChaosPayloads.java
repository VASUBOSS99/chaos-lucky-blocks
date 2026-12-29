package com.chaoslucky.network;

import com.chaoslucky.ChaosLuckyMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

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

	public static void registerTypes() {
		PayloadTypeRegistry.serverboundPlay().register(FireGunPayload.ID, FireGunPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ReloadGunPayload.ID, ReloadGunPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(JetpackThrustPayload.ID, JetpackThrustPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(GunFeedbackPayload.ID, GunFeedbackPayload.CODEC);
	}
}
