package com.chaoslucky.outcome;

import com.chaoslucky.boss.ChaosBossManager;
import com.chaoslucky.config.ChaosLuckyConfig;
import com.chaoslucky.util.ChaosUtil;
import com.chaoslucky.util.TelegraphScheduler;
import com.chaoslucky.util.TickBudgetedBlockQueue;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.spider.CaveSpider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class DangerousOutcomes {
	private DangerousOutcomes() {}

	public static void registerAll() {
		OutcomeRegistry.register(new LuckyOutcome("danger_armed_ambush", "Buffed Armed Mob Ambush", OutcomeTier.DANGEROUS, 9, DangerousOutcomes::armedAmbush));
		OutcomeRegistry.register(new LuckyOutcome("danger_lightning_ring", "Lightning Ring Storm", OutcomeTier.DANGEROUS, 9, DangerousOutcomes::lightningRing));
		OutcomeRegistry.register(new LuckyOutcome("danger_meteor_barrage", "Meteor Barrage", OutcomeTier.DANGEROUS, 8, DangerousOutcomes::meteorBarrage));
		OutcomeRegistry.register(new LuckyOutcome("danger_lava_moat", "Lava Moat Ring", OutcomeTier.DANGEROUS, 8, DangerousOutcomes::lavaMoat));
		OutcomeRegistry.register(new LuckyOutcome("danger_fake_trap_chest", "Fake Loot Trap Chest", OutcomeTier.DANGEROUS, 9, DangerousOutcomes::fakeTrapChest));
		OutcomeRegistry.register(new LuckyOutcome("danger_mini_boss", "Chaos Warden Knight Boss", OutcomeTier.DANGEROUS, 6, DangerousOutcomes::miniBoss));
		OutcomeRegistry.register(new LuckyOutcome("danger_wither_skeleton_pack", "Wither Raider Pack", OutcomeTier.DANGEROUS, 7, DangerousOutcomes::witherPack));
		OutcomeRegistry.register(new LuckyOutcome("danger_blaze_squad", "Blaze Marksmen Squad", OutcomeTier.DANGEROUS, 8, DangerousOutcomes::blazeSquad));
		OutcomeRegistry.register(new LuckyOutcome("danger_witch_coven", "Witch Coven Ambush", OutcomeTier.DANGEROUS, 8, DangerousOutcomes::witchCoven));
		OutcomeRegistry.register(new LuckyOutcome("danger_cobweb_spider_pit", "Cobweb Spider Trap", OutcomeTier.DANGEROUS, 9, DangerousOutcomes::spiderPit));
	}

	private static void warn(ServerPlayer player, String text) {
		ChaosUtil.sendTitle(player, Component.literal("⚠ DANGER ⚠").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
			Component.literal(text).withStyle(ChatFormatting.YELLOW), 2, 24, 6);
	}

	private static void armedAmbush(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Armed Ambush!");
		Vec3 c = player.position();
		int cap = Math.min(6, ChaosLuckyConfig.get().maxMobsPerOutcome);
		var reg = level.registryAccess();
		for (int i = 0; i < cap; i++) {
			double a = (Math.PI * 2.0 * i) / cap;
			double sx = c.x + Math.cos(a) * 4.5;
			double sz = c.z + Math.sin(a) * 4.5;
			if (i % 2 == 0) {
				Zombie z = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
				if (z == null) continue;
				z.setPos(sx, c.y + 0.5, sz);
				z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
				z.setItemSlot(EquipmentSlot.MAINHAND, ChaosUtil.enchant(reg, new ItemStack(Items.IRON_SWORD), Enchantments.SHARPNESS, 2));
				z.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 0));
				z.setTarget(player);
				level.addFreshEntity(z);
			} else {
				Skeleton s = EntityTypes.SKELETON.create(level, EntitySpawnReason.EVENT);
				if (s == null) continue;
				s.setPos(sx, c.y + 0.5, sz);
				s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
				s.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
				s.setTarget(player);
				level.addFreshEntity(s);
			}
		}
		ChaosUtil.playSound(level, c, SoundEvents.RAID_HORN, SoundSource.HOSTILE, 0.9f, 1.0f);
	}

	private static void lightningRing(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Lightning Ring!");
		Vec3 c = player.position();
		for (int i = 0; i < 6; i++) {
			final int idx = i;
			TelegraphScheduler.schedule(level, 12 + i * 5, player.getUUID(), () -> {
				double a = (Math.PI * 2.0 * idx) / 6.0;
				double r = 5.0 - idx * 0.4;
				Vec3 strike = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
				if (bolt != null) {
					bolt.setPos(strike.x, strike.y, strike.z);
					bolt.setVisualOnly(true);
					level.addFreshEntity(bolt);
				}
				ChaosUtil.playSound(level, strike, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 1.0f, 1.0f);
				level.sendParticles(ParticleTypes.FLAME, strike.x, strike.y + 0.5, strike.z, 8, 0.3, 0.5, 0.3, 0.05);
				if (player.position().distanceTo(strike) < 2.8) {
					player.hurtServer(level, level.damageSources().lightningBolt(), 4.5f);
				}
			});
		}
	}

	private static void meteorBarrage(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Meteor Barrage!");
		Vec3 c = player.position();
		boolean breakBlocks = ChaosLuckyConfig.get().meteorBlockDamage;
		var rng = level.getRandom();
		for (int i = 0; i < 5; i++) {
			double ox = (rng.nextDouble() - 0.5) * 9.0;
			double oz = (rng.nextDouble() - 0.5) * 9.0;
			Vec3 target = c.add(ox, 0, oz);
			TelegraphScheduler.schedule(level, 15 + i * 10, player.getUUID(), () -> {
				level.sendParticles(ParticleTypes.LARGE_SMOKE, target.x, target.y + 8.0, target.z, 12, 0.3, 3.0, 0.3, 0.02);
				level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 0.5, target.z, 1, 0, 0, 0, 0);
				level.explode(null, target.x, target.y + 0.2, target.z, breakBlocks ? 2.8f : 2.2f, false,
					breakBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
			});
		}
		ChaosUtil.playSound(level, c, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.3f, 0.5f);
	}

	private static void lavaMoat(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Lava Moat Ring!");
		BlockPos base = player.blockPosition().below();
		int ttl = ChaosLuckyConfig.get().temporaryBlockTtlTicks;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				int distSq = dx * dx + dz * dz;
				// Ring radius 3..4 with an escape stepping-stone bridge on +Z
				if (distSq >= 9 && distSq <= 17 && !(dx == 0 && dz > 0)) {
					TickBudgetedBlockQueue.enqueueTemporary(level, base.offset(dx, 0, dz), Blocks.LAVA.defaultBlockState(), ttl, false);
				}
			}
		}
		ChaosUtil.playSound(level, player.position(), SoundEvents.BUCKET_EMPTY_POWDER_SNOW, SoundSource.BLOCKS, 1.0f, 0.5f);
	}

	private static void fakeTrapChest(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Oooo... Free Loot?!");
		BlockPos chestPos = pos.above();
		TickBudgetedBlockQueue.enqueue(level, chestPos, Blocks.TRAPPED_CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
		ChaosUtil.sendActionBar(player, Component.literal("Wait... is that chest ticking?!").withStyle(ChatFormatting.RED));
		TelegraphScheduler.schedule(level, 26, player.getUUID(), () -> {
			Vec3 c = Vec3.atCenterOf(chestPos);
			ChaosUtil.playSound(level, c, SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1.3f, 1.1f);
			for (int i = 0; i < 4; i++) {
				double a = (Math.PI * 2.0 * i) / 4.0;
				PrimedTnt tnt = new PrimedTnt(level, c.x + Math.cos(a) * 1.4, c.y + 0.4, c.z + Math.sin(a) * 1.4, null);
				tnt.setFuse(32 + i * 4);
				level.addFreshEntity(tnt);
			}
		});
	}

	private static void miniBoss(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Chaos Warden Knight!");
		ChaosBossManager.spawnMiniBoss(level, player, player.position().add(player.getLookAngle().scale(4.5)).add(0, 0.5, 0));
	}

	private static void witherPack(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Wither Raider Pack!");
		Vec3 c = player.position();
		int cap = Math.min(4, ChaosLuckyConfig.get().maxMobsPerOutcome);
		for (int i = 0; i < cap; i++) {
			WitherSkeleton ws = EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.EVENT);
			if (ws == null) continue;
			double a = (Math.PI * 2.0 * i) / cap;
			ws.setPos(c.x + Math.cos(a) * 4.0, c.y + 0.5, c.z + Math.sin(a) * 4.0);
			ws.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
			ws.setTarget(player);
			level.addFreshEntity(ws);
		}
		player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
	}

	private static void blazeSquad(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Blaze Squad!");
		Vec3 c = player.position();
		int cap = Math.min(4, ChaosLuckyConfig.get().maxMobsPerOutcome);
		for (int i = 0; i < cap; i++) {
			Blaze blaze = EntityTypes.BLAZE.create(level, EntitySpawnReason.EVENT);
			if (blaze == null) continue;
			double a = (Math.PI * 2.0 * i) / cap;
			blaze.setPos(c.x + Math.cos(a) * 4.5, c.y + 2.5, c.z + Math.sin(a) * 4.5);
			blaze.setTarget(player);
			level.addFreshEntity(blaze);
		}
		ChaosUtil.playSound(level, c, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.1f, 0.9f);
	}

	private static void witchCoven(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Witch Coven!");
		Vec3 c = player.position();
		int witches = Math.min(3, ChaosLuckyConfig.get().maxMobsPerOutcome);
		for (int i = 0; i < witches; i++) {
			Witch witch = EntityTypes.WITCH.create(level, EntitySpawnReason.EVENT);
			if (witch == null) continue;
			double a = (Math.PI * 2.0 * i) / witches;
			witch.setPos(c.x + Math.cos(a) * 4.0, c.y + 0.5, c.z + Math.sin(a) * 4.0);
			witch.setTarget(player);
			level.addFreshEntity(witch);
		}
		for (int i = 0; i < 3; i++) {
			Bat bat = EntityTypes.BAT.create(level, EntitySpawnReason.EVENT);
			if (bat != null) {
				bat.setPos(c.x + (i - 1), c.y + 2.0, c.z);
				level.addFreshEntity(bat);
			}
		}
	}

	private static void spiderPit(ServerLevel level, ServerPlayer player, BlockPos pos) {
		warn(player, "Cobweb Spider Trap!");
		BlockPos base = player.blockPosition();
		int ttl = Math.min(180, ChaosLuckyConfig.get().temporaryBlockTtlTicks);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) + Math.abs(dz) <= 3) {
					TickBudgetedBlockQueue.enqueueTemporary(level, base.offset(dx, 0, dz), Blocks.COBWEB.defaultBlockState(), ttl, true);
				}
			}
		}
		int cap = Math.min(5, ChaosLuckyConfig.get().maxMobsPerOutcome);
		for (int i = 0; i < cap; i++) {
			CaveSpider sp = EntityTypes.CAVE_SPIDER.create(level, EntitySpawnReason.EVENT);
			if (sp == null) continue;
			double a = (Math.PI * 2.0 * i) / cap;
			sp.setPos(base.getX() + 0.5 + Math.cos(a) * 3.0, base.getY() + 0.5, base.getZ() + 0.5 + Math.sin(a) * 3.0);
			sp.setTarget(player);
			level.addFreshEntity(sp);
		}
	}
}
