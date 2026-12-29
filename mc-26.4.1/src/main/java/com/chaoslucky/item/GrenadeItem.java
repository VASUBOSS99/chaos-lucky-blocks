package com.chaoslucky.item;

import com.chaoslucky.entity.ChaosGrenadeEntity;
import com.chaoslucky.util.ChaosUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

public class GrenadeItem extends Item {
	private final GrenadeType type;

	public GrenadeItem(GrenadeType type, Properties properties) {
		super(properties);
		this.type = type;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
			ChaosGrenadeEntity grenade = new ChaosGrenadeEntity(serverLevel, player, type, stack.copyWithCount(1), false);
			Vec3 look = player.getLookAngle().normalize();
			grenade.setPos(player.getX(), player.getEyeY() - 0.15, player.getZ());
			grenade.setDeltaMovement(look.scale(1.15).add(0, 0.18, 0));
			serverLevel.addFreshEntity(grenade);
			ChaosUtil.playSound(serverLevel, player.position(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.7f, 1.3f);
			if (!player.isCreative()) {
				stack.shrink(1);
			}
			player.getCooldowns().addCooldown(stack, 14);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		String desc = switch (type) {
			case CLUSTER -> "Splits into 4 explosive sub-munitions";
			case VORTEX -> "Pulls enemies inward, then bursts";
			case FREEZE -> "Freezes targets + temporary ice patch";
			case BOUNCE -> "Bounces 3x launching mobs skyward";
		};
		tooltip.accept(Component.literal(desc).withStyle(ChatFormatting.AQUA));
	}
}
