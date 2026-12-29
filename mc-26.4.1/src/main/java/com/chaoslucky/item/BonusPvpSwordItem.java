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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.function.Consumer;

public class BonusPvpSwordItem extends Item {
	public enum Kind {
		FROSTFANG,
		THUNDER
	}

	private final Kind kind;

	public BonusPvpSwordItem(Kind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level.isClientSide() || !(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
			return InteractionResult.SUCCESS;
		}
		if (kind == Kind.FROSTFANG) {
			Vec3 look = sp.getLookAngle().normalize();
			ChaosUtil.setVelocity(sp, look.scale(1.35).add(0, 0.25, 0));
			GunStateManager.protectFromFall(sp, 35);
			sl.sendParticles(ParticleTypes.SNOWFLAKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 24, 1.4, 0.6, 1.4, 0.08);
			ChaosUtil.playSound(sl, sp.position(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.9f, 1.5f);
			AABB freezeBox = AABB.ofSize(sp.position(), 7.0, 4.0, 7.0);
			for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, freezeBox, t -> t != sp && t.isAlive())) {
				e.setTicksFrozen(Math.min(260, e.getTicksFrozen() + 120));
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
				e.hurtServer(sl, sl.damageSources().freeze(), 5.0f);
			}
			ChaosUtil.sendActionBar(sp, Component.literal("ICE BLINK! (5s cd)").withStyle(ChatFormatting.AQUA));
			sp.getCooldowns().addCooldown(stack, 100);
		} else {
			Vec3 eye = sp.getEyePosition();
			Vec3 look = sp.getLookAngle().normalize();
			AABB box = new AABB(eye, eye.add(look.scale(14.0))).inflate(3.5);
			LivingEntity target = sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())
				.stream()
				.min(Comparator.comparingDouble(e -> e.distanceToSqr(sp)))
				.orElse(null);
			Vec3 strike = target != null ? target.position() : eye.add(look.scale(8.0));
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setPos(strike.x, strike.y, strike.z);
				bolt.setVisualOnly(true);
				sl.addFreshEntity(bolt);
			}
			ChaosUtil.playSound(sl, strike, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0f, 1.3f);
			for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(strike, 5.5, 4.0, 5.5), e -> e != sp && e.isAlive())) {
				e.hurtServer(sl, sl.damageSources().lightningBolt(), 8.5f);
				ChaosUtil.addVelocity(e, new Vec3(0, 0.55, 0));
			}
			ChaosUtil.sendActionBar(sp, Component.literal("CHAIN BOLT! (6s cd)").withStyle(ChatFormatting.YELLOW));
			sp.getCooldowns().addCooldown(stack, 120);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (kind == Kind.FROSTFANG) {
			target.setTicksFrozen(Math.min(240, target.getTicksFrozen() + 70));
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
		} else if (attacker.level() instanceof ServerLevel sl && sl.getRandom().nextFloat() < 0.25f) {
			sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.3, 0.4, 0.3, 0.12);
			target.hurtServer(sl, sl.damageSources().lightningBolt(), 2.5f);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		if (kind == Kind.FROSTFANG) {
			tooltip.accept(Component.literal("Right-Click: Ice Blink frost dash (5s cd)").withStyle(ChatFormatting.AQUA));
		} else {
			tooltip.accept(Component.literal("Right-Click: Chain Bolt lightning strike (6s cd)").withStyle(ChatFormatting.YELLOW));
		}
	}
}
