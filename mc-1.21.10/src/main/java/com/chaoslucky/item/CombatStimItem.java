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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class CombatStimItem extends Item {
	public CombatStimItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			sp.heal(8.0f);
			sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
			sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0));
			sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
			sl.sendParticles(ParticleTypes.HEART, sp.getX(), sp.getY() + 1.1, sp.getZ(), 10, 0.4, 0.4, 0.4, 0.1);
			ChaosUtil.playSound(sl, sp.position(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.6f);
			ChaosUtil.sendActionBar(sp, Component.literal("STIM INJECTED! +8 HP / SPEED / STRENGTH").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
			if (!sp.isCreative()) {
				stack.shrink(1);
			}
			sp.getCooldowns().addCooldown(stack, 40);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.literal("Instant PvP heal (+8 HP) + Speed II + Strength").withStyle(ChatFormatting.LIGHT_PURPLE));
	}
}
