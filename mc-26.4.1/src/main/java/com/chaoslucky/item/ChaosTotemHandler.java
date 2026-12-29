package com.chaoslucky.item;

import com.chaoslucky.registry.ModItems;
import com.chaoslucky.util.ChaosUtil;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ChaosTotemHandler {
	private ChaosTotemHandler() {}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
			if (!(entity instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
				return true;
			}
			ItemStack totem = findTotem(player);
			if (totem.isEmpty()) {
				return true;
			}
			totem.shrink(1);
			player.setHealth(6.0f);
			player.removeAllEffects();
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
			player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 3));
			player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 2));
			player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
			player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));

			Vec3 p = player.position();
			level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y + 1.0, p.z, 48, 0.8, 0.9, 0.8, 0.35);
			level.sendParticles(ParticleTypes.PORTAL, p.x, p.y + 1.0, p.z, 24, 1.0, 1.0, 1.0, 0.3);
			ChaosUtil.playSound(level, p, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.25f, 1.0f);
			ChaosUtil.sendTitle(
				player,
				Component.literal("CHAOS TOTEM!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
				Component.literal("Shockwave Revive!").withStyle(ChatFormatting.LIGHT_PURPLE),
				2, 24, 10
			);

			AABB blast = AABB.ofSize(p, 12.0, 6.0, 12.0);
			for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, blast, e -> e != player && e.isAlive())) {
				Vec3 dir = nearby.position().subtract(p);
				Vec3 horiz = dir.horizontalDistanceSqr() > 0.01 ? new Vec3(dir.x, 0, dir.z).normalize() : new Vec3(1, 0, 0);
				ChaosUtil.setVelocity(nearby, horiz.scale(1.6).add(0, 0.65, 0));
				nearby.hurtServer(level, level.damageSources().magic(), 6.0f);
			}
			return false;
		});
	}

	private static ItemStack findTotem(ServerPlayer player) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack st = player.getItemInHand(hand);
			if (st.is(ModItems.CHAOS_TOTEM)) {
				return st;
			}
		}
		return ItemStack.EMPTY;
	}
}
