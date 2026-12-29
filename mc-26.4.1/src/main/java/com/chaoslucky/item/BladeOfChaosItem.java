package com.chaoslucky.item;

import com.chaoslucky.util.ChaosUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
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

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class BladeOfChaosItem extends Item {
	private static final int DASH_COOLDOWN_TICKS = 80;   // 4s
	private static final int BURST_COOLDOWN_TICKS = 240; // 12s
	private static final int COMBO_WINDOW_TICKS = 80;    // 4s

	private static final Map<UUID, Long> DASH_READY = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> BURST_READY = new ConcurrentHashMap<>();
	private static final Map<UUID, ComboState> COMBOS = new ConcurrentHashMap<>();

	private record ComboState(int count, long expiresAtTick) {}

	public BladeOfChaosItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide() || !(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
			return InteractionResult.SUCCESS;
		}
		long now = sl.getGameTime();
		if (sp.isShiftKeyDown()) {
			return tryChaosBurst(sl, sp, now);
		}
		return tryDashSlash(sl, sp, now);
	}

	private InteractionResult tryDashSlash(ServerLevel level, ServerPlayer player, long now) {
		long readyAt = DASH_READY.getOrDefault(player.getUUID(), 0L);
		if (now < readyAt) {
			double rem = (readyAt - now) / 20.0;
			ChaosUtil.sendActionBar(player, Component.literal(String.format("Dash Slash: %.1fs", rem)).withStyle(ChatFormatting.RED));
			return InteractionResult.PASS;
		}
		DASH_READY.put(player.getUUID(), now + DASH_COOLDOWN_TICKS);

		Vec3 start = player.position().add(0, 1.0, 0);
		Vec3 look = player.getLookAngle().normalize();
		Vec3 dashVel = new Vec3(look.x, Math.max(0.14, look.y * 0.45 + 0.16), look.z).normalize().scale(1.85);
		ChaosUtil.setVelocity(player, dashVel);
		GunStateManager.protectFromFall(player, 45);

		ChaosUtil.playSound(level, start, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.25f, 0.7f);
		ChaosUtil.playSound(level, start, SoundEvents.BREEZE_WIND_CHARGE_BURST, SoundSource.PLAYERS, 0.9f, 1.35f);

		DustParticleOptions crimson = new DustParticleOptions(0xFF1166, 1.25f);
		Set<UUID> hitIds = new HashSet<>();
		for (int i = 1; i <= 7; i++) {
			Vec3 sample = start.add(look.scale(i * 1.1));
			level.sendParticles(crimson, sample.x, sample.y, sample.z, 3, 0.3, 0.25, 0.3, 0.02);
			if (i % 2 == 0) {
				level.sendParticles(ParticleTypes.SWEEP_ATTACK, sample.x, sample.y, sample.z, 1, 0, 0, 0, 0);
			}
			AABB slice = AABB.ofSize(sample, 2.8, 2.4, 2.8);
			for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, slice, e -> e != player && e.isAlive())) {
				if (!hitIds.add(target.getUUID())) continue;
				target.hurtServer(level, level.damageSources().playerAttack(player), 10.5f);
				ChaosUtil.addVelocity(target, look.scale(0.95).add(0, 0.36, 0));
			}
		}
		ChaosUtil.sendActionBar(player, Component.literal("DASH SLASH!  (4.0s cd)").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
		return InteractionResult.SUCCESS;
	}

	private InteractionResult tryChaosBurst(ServerLevel level, ServerPlayer player, long now) {
		long readyAt = BURST_READY.getOrDefault(player.getUUID(), 0L);
		if (now < readyAt) {
			double rem = (readyAt - now) / 20.0;
			ChaosUtil.sendActionBar(player, Component.literal(String.format("Chaos Burst: %.1fs", rem)).withStyle(ChatFormatting.RED));
			return InteractionResult.PASS;
		}
		BURST_READY.put(player.getUUID(), now + BURST_COOLDOWN_TICKS);

		Vec3 p = player.position();
		player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 2));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 1));

		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + 0.6, p.z, 1, 0, 0, 0, 0);
		level.sendParticles(ParticleTypes.PORTAL, p.x, p.y + 1.0, p.z, 36, 2.4, 0.8, 2.4, 0.4);
		ChaosUtil.playSound(level, p, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3f, 0.65f);
		ChaosUtil.playSound(level, p, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f, 1.1f);

		// Decorative ring lightning bolts (visual only so no unintended fires)
		for (int i = 0; i < 4; i++) {
			double angle = (Math.PI * 2.0 * i) / 4.0 + Math.PI / 4.0;
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setPos(p.x + Math.cos(angle) * 3.5, p.y, p.z + Math.sin(angle) * 3.5);
				bolt.setVisualOnly(true);
				level.addFreshEntity(bolt);
			}
		}

		AABB area = AABB.ofSize(p, 13.0, 6.0, 13.0);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive())) {
			Vec3 diff = target.position().subtract(p);
			Vec3 horiz = diff.horizontalDistanceSqr() > 0.01 ? new Vec3(diff.x, 0, diff.z).normalize() : new Vec3(1, 0, 0);
			ChaosUtil.setVelocity(target, horiz.scale(1.85).add(0, 0.72, 0));
			target.hurtServer(level, level.damageSources().playerAttack(player), 12.0f);
		}
		ChaosUtil.sendActionBar(player, Component.literal("CHAOS BURST!  (12.0s cd)").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
		return InteractionResult.SUCCESS;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (!(attacker instanceof ServerPlayer sp) || !(sp.level() instanceof ServerLevel sl)) {
			return;
		}
		long now = sl.getGameTime();
		ComboState prev = COMBOS.get(sp.getUUID());
		int nextCombo = (prev != null && now <= prev.expiresAtTick()) ? Math.min(4, prev.count() + 1) : 1;
		COMBOS.put(sp.getUUID(), new ComboState(nextCombo, now + COMBO_WINDOW_TICKS));

		// Bonus combo damage + subtle feedback
		if (nextCombo >= 2) {
			target.hurtServer(sl, sl.damageSources().magic(), nextCombo * 0.9f);
			ChaosUtil.sendActionBar(sp, Component.literal("COMBO x" + nextCombo + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		}
		sl.sendParticles(new DustParticleOptions(0xDD22FF, 1.0f), target.getX(), target.getY() + 1.0, target.getZ(), 6, 0.3, 0.3, 0.3, 0.04);
	}

	public static void onKillWithBlade(ServerPlayer player) {
		player.heal(4.0f);
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1));
		if (player.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 5, 0.3, 0.3, 0.3, 0.05);
		}
		ChaosUtil.sendActionBar(player, Component.literal("SIPHON! +4 HP & SPEED").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
	}

	public static void clearPlayer(UUID id) {
		DASH_READY.remove(id);
		BURST_READY.remove(id);
		COMBOS.remove(id);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.literal("End-Game PvP Finale Blade").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
		tooltip.accept(Component.literal("Right-Click: Dash Slash (4s cd)").withStyle(ChatFormatting.GOLD));
		tooltip.accept(Component.literal("Shift + Right-Click: Chaos Burst (12s cd)").withStyle(ChatFormatting.DARK_PURPLE));
		tooltip.accept(Component.literal("Passive: Hit Combo Bonus & Heal-on-Kill").withStyle(ChatFormatting.GREEN));
	}
}
