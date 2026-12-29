package com.chaoslucky.outcome;

import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.util.ChaosUtil;
import com.chaoslucky.util.TelegraphScheduler;
import com.chaoslucky.util.TickBudgetedBlockQueue;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class ChaosOutcomes {
	private ChaosOutcomes() {}

	public static void registerAll() {
		OutcomeRegistry.register(new LuckyOutcome("chaos_fireworks_launcher", "Knockback Fireworks Launcher", OutcomeTier.CHAOS, 10, ChaosOutcomes::fireworksLauncher));
		OutcomeRegistry.register(new LuckyOutcome("chaos_slime_arena", "Bouncy Slime Arena", OutcomeTier.CHAOS, 9, ChaosOutcomes::slimeArena));
		OutcomeRegistry.register(new LuckyOutcome("chaos_rainbow_sheep_rain", "Rainbow Sheep Rain", OutcomeTier.CHAOS, 10, ChaosOutcomes::rainbowSheepRain));
		OutcomeRegistry.register(new LuckyOutcome("chaos_low_gravity_storm", "Moon Gravity Storm", OutcomeTier.CHAOS, 9, ChaosOutcomes::lowGravityStorm));
		OutcomeRegistry.register(new LuckyOutcome("chaos_speed_chaos", "Hyper Speed & Bonk Stick", OutcomeTier.CHAOS, 10, ChaosOutcomes::speedChaos));
		OutcomeRegistry.register(new LuckyOutcome("chaos_disco_beacon", "Disco Light Beacon", OutcomeTier.CHAOS, 8, ChaosOutcomes::discoBeacon));
		OutcomeRegistry.register(new LuckyOutcome("chaos_chicken_explosion", "Chicken Popcorn Burst", OutcomeTier.CHAOS, 10, ChaosOutcomes::chickenExplosion));
		OutcomeRegistry.register(new LuckyOutcome("chaos_swap_launch", "Skyward Bounce Wave", OutcomeTier.CHAOS, 9, ChaosOutcomes::skywardBounce));
		OutcomeRegistry.register(new LuckyOutcome("chaos_cake_party", "Surprise Cake Party", OutcomeTier.CHAOS, 10, ChaosOutcomes::cakeParty));
		OutcomeRegistry.register(new LuckyOutcome("chaos_bouncy_slime_mob_rain", "Bouncy Slime Shower", OutcomeTier.CHAOS, 8, ChaosOutcomes::slimeMobRain));
	}

	private static void announce(ServerPlayer player, String text) {
		ChaosUtil.sendActionBar(player, Component.literal("✦ CHAOS: " + text + " ✦").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
	}

	private static void fireworksLauncher(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Fireworks Launcher!");
		int[] colors = {0xFF3355, 0x33FFAA, 0x33AAFF, 0xFFDD22, 0xCC44FF};
		for (int i = 0; i < 6; i++) {
			final int idx = i;
			TelegraphScheduler.schedule(level, i * 4 + 1, () -> {
				double angle = (Math.PI * 2.0 * idx) / 6.0;
				Vec3 sp = c.add(Math.cos(angle) * 2.2, 0.5, Math.sin(angle) * 2.2);
				ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET);
				fw.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(
					new FireworkExplosion(FireworkExplosion.Shape.BURST, IntList.of(colors[idx % colors.length]), IntList.of(0xFFFFFF), true, false)
				)));
				level.addFreshEntity(new FireworkRocketEntity(level, sp.x, sp.y, sp.z, fw));
			});
		}
		ChaosUtil.setVelocity(player, new Vec3(0, 0.95, 0));
		ChaosUtil.playSound(level, c, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.AMBIENT, 1.2f, 1.1f);
	}

	private static void slimeArena(ServerLevel level, ServerPlayer player, BlockPos pos) {
		announce(player, "Bouncy Slime Arena!");
		BlockPos base = player.blockPosition().below();
		int ttl = ChaosLuckyConfig.get().temporaryBlockTtlTicks;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				boolean rim = Math.abs(dx) == 4 || Math.abs(dz) == 4;
				BlockPos bp = base.offset(dx, 0, dz);
				TickBudgetedBlockQueue.enqueueTemporary(level, bp, Blocks.SLIME_BLOCK.defaultBlockState(), ttl, false);
				if (rim && (dx + dz) % 2 == 0) {
					TickBudgetedBlockQueue.enqueueTemporary(level, bp.above(), Blocks.GLOWSTONE.defaultBlockState(), ttl, true);
				}
			}
		}
		ChaosUtil.setVelocity(player, new Vec3(0, 1.05, 0));
		ChaosUtil.playSound(level, Vec3.atCenterOf(pos), SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1.3f, 0.9f);
	}

	private static void rainbowSheepRain(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Rainbow Sheep Rain!");
		int count = Math.min(10, ChaosLuckyConfig.get().maxMobsPerOutcome);
		DyeColor[] dyes = DyeColor.values();
		var rng = level.getRandom();
		for (int i = 0; i < count; i++) {
			Sheep sheep = EntityTypes.SHEEP.create(level, EntitySpawnReason.EVENT);
			if (sheep == null) continue;
			sheep.setPos(c.x + (rng.nextDouble() - 0.5) * 6.0, c.y + 8.0 + i * 0.6, c.z + (rng.nextDouble() - 0.5) * 6.0);
			sheep.setColor(dyes[rng.nextInt(dyes.length)]);
			sheep.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
			sheep.setCustomName(Component.literal("jeb_").withStyle(ChatFormatting.LIGHT_PURPLE));
			level.addFreshEntity(sheep);
		}
		ChaosUtil.playSound(level, c, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.NEUTRAL, 1.0f, 1.3f);
	}

	private static void lowGravityStorm(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Moon Gravity Storm!");
		AABB box = AABB.ofSize(c, 16.0, 10.0, 16.0);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
			e.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 400, 3));
			e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 420, 0));
			e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 28, 1));
		}
		level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 1.0, c.z, 30, 3.0, 1.0, 3.0, 0.1);
		ChaosUtil.playSound(level, c, SoundEvents.BREEZE_WIND_CHARGE_BURST, SoundSource.AMBIENT, 1.1f, 0.7f);
	}

	private static void speedChaos(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Hyper Speed & Bonk Stick!");
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 320, 4));
		player.addEffect(new MobEffectInstance(MobEffects.HASTE, 320, 2));
		ItemStack stick = new ItemStack(Items.STICK);
		ChaosUtil.setDisplayName(stick, Component.literal("Chaos Bonk Stick").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
		ChaosUtil.enchant(level.registryAccess(), stick, Enchantments.KNOCKBACK, 5);
		ChaosUtil.spawnDrop(level, c, stick, new Vec3(0, 0.35, 0));
		ChaosUtil.playSound(level, c, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.8f);
	}

	private static void discoBeacon(ServerLevel level, ServerPlayer player, BlockPos pos) {
		announce(player, "Disco Light Beacon!");
		Block[] glass = {Blocks.STAINED_GLASS.magenta(), Blocks.STAINED_GLASS.cyan(), Blocks.STAINED_GLASS.yellow(), Blocks.STAINED_GLASS.lime()};
		int ttl = ChaosLuckyConfig.get().temporaryBlockTtlTicks * 2;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				TickBudgetedBlockQueue.enqueueTemporary(level, pos.offset(dx, -1, dz), Blocks.SEA_LANTERN.defaultBlockState(), ttl, false);
			}
		}
		for (int dy = 0; dy < 5; dy++) {
			TickBudgetedBlockQueue.enqueueTemporary(level, pos.offset(0, dy, 0), glass[dy % glass.length].defaultBlockState(), ttl, true);
		}
		ChaosUtil.playSound(level, Vec3.atCenterOf(pos), SoundEvents.NOTE_BLOCK_BELL, SoundSource.BLOCKS, 1.2f, 1.2f);
		level.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5, 28, 1.2, 2.0, 1.2, 0.15);
	}

	private static void chickenExplosion(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Chicken Popcorn!");
		int count = Math.min(10, ChaosLuckyConfig.get().maxMobsPerOutcome);
		var rng = level.getRandom();
		for (int i = 0; i < count; i++) {
			Chicken chicken = EntityTypes.CHICKEN.create(level, EntitySpawnReason.EVENT);
			if (chicken == null) continue;
			chicken.setPos(c.x, c.y + 0.6, c.z);
			double a = rng.nextDouble() * Math.PI * 2.0;
			ChaosUtil.setVelocity(chicken, new Vec3(Math.cos(a) * 0.45, 0.55 + rng.nextDouble() * 0.25, Math.sin(a) * 0.45));
			level.addFreshEntity(chicken);
		}
		level.sendParticles(ParticleTypes.POOF, c.x, c.y + 0.5, c.z, 24, 0.8, 0.8, 0.8, 0.15);
		ChaosUtil.playSound(level, c, SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 0.6f, 1.7f);
	}

	private static void skywardBounce(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Skyward Bounce Wave!");
		AABB box = AABB.ofSize(c, 16.0, 8.0, 16.0);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
			ChaosUtil.setVelocity(e, new Vec3((level.getRandom().nextDouble() - 0.5) * 0.6, 1.25, (level.getRandom().nextDouble() - 0.5) * 0.6));
			e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0));
		}
		level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
		ChaosUtil.playSound(level, c, SoundEvents.BREEZE_WIND_CHARGE_BURST, SoundSource.PLAYERS, 1.2f, 1.3f);
	}

	private static void cakeParty(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Cake Party!");
		TickBudgetedBlockQueue.enqueue(level, pos, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
		TickBudgetedBlockQueue.enqueue(level, pos.above(), Blocks.CAKE.defaultBlockState(), Block.UPDATE_CLIENTS);
		ChaosUtil.spawnDrop(level, c.add(0, 1.2, 0), new ItemStack(Items.GOLDEN_CARROT, 8), new Vec3(0.08, 0.3, 0));
		ChaosUtil.spawnDrop(level, c.add(0, 1.2, 0), new ItemStack(Items.COOKIE, 16), new Vec3(-0.08, 0.3, 0));
		ChaosUtil.playSound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.5f);
	}

	private static void slimeMobRain(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		announce(player, "Bouncy Slime Shower!");
		int count = Math.min(7, ChaosLuckyConfig.get().maxMobsPerOutcome);
		var rng = level.getRandom();
		for (int i = 0; i < count; i++) {
			Slime slime = EntityTypes.SLIME.create(level, EntitySpawnReason.EVENT);
			if (slime == null) continue;
			slime.setPos(c.x + (rng.nextDouble() - 0.5) * 5.0, c.y + 6.0 + i * 0.5, c.z + (rng.nextDouble() - 0.5) * 5.0);
			slime.setSize(i % 2 == 0 ? 1 : 2, true);
			level.addFreshEntity(slime);
		}
		ChaosUtil.playSound(level, c, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.0f, 1.3f);
	}
}
