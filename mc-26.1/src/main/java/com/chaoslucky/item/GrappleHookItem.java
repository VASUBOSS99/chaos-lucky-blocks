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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

public class GrappleHookItem extends Item {
	public GrappleHookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			Vec3 eye = sp.getEyePosition();
			Vec3 look = sp.getLookAngle().normalize();
			Vec3 end = eye.add(look.scale(34.0));
			BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
			Vec3 anchor = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(14.0));
			Vec3 pull = anchor.subtract(eye);
			double dist = Math.max(1.0, pull.length());
			double speed = Math.min(2.15, 0.95 + dist * 0.045);
			Vec3 vel = pull.normalize().scale(speed).add(0, 0.34, 0);

			ChaosUtil.setVelocity(sp, vel);
			GunStateManager.protectFromFall(sp, 70);

			int steps = Math.clamp((int) (dist / 1.8), 3, 18);
			for (int i = 1; i <= steps; i++) {
				double t = (double) i / steps;
				sl.sendParticles(ParticleTypes.CRIT, eye.x + pull.x * t, eye.y + pull.y * t, eye.z + pull.z * t, 1, 0, 0, 0, 0);
			}
			ChaosUtil.playSound(sl, sp.position(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.7f);
			ChaosUtil.sendActionBar(sp, Component.literal(hit.getType() == HitResult.Type.BLOCK ? "GRAPPLED!" : "DASH HOOK!").withStyle(ChatFormatting.GOLD));
			sp.getCooldowns().addCooldown(stack, 32);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.literal("Right-Click: Grapple/Dash to target & negate fall damage").withStyle(ChatFormatting.GOLD));
	}
}
