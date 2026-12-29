package com.chaoslucky.item;

import com.chaoslucky.util.ChaosUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

public class KnockbackCannonItem extends Item {
	public KnockbackCannonItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			Vec3 eye = sp.getEyePosition();
			Vec3 look = sp.getLookAngle().normalize();
			Vec3 center = eye.add(look.scale(4.5));
			sl.sendParticles(ParticleTypes.SONIC_BOOM, eye.x + look.x * 2.5, eye.y + look.y * 2.5, eye.z + look.z * 2.5, 1, 0, 0, 0, 0);
			sl.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 18, 1.5, 1.0, 1.5, 0.25);
			ChaosUtil.playSound(sl, eye, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.15f, 1.45f);

			AABB box = new AABB(eye, eye.add(look.scale(10.0))).inflate(2.8);
			for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
				Vec3 toTarget = target.position().subtract(sp.position());
				double dist = Math.max(0.5, toTarget.length());
				if (dist > 11.0 || toTarget.normalize().dot(look) < 0.25) continue;
				ChaosUtil.setVelocity(target, look.scale(2.15).add(0, 0.72, 0));
				target.hurtServer(sl, sl.damageSources().playerAttack(sp), 3.0f);
			}
			// Slight fun recoil back for rocket-jump style utility
			ChaosUtil.addVelocity(sp, look.scale(-0.42).add(0, 0.12, 0));
			sp.getCooldowns().addCooldown(stack, 28);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.literal("Right-Click: Sonic blast sending enemies flying").withStyle(ChatFormatting.GREEN));
	}
}
